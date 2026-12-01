"""Package boundaries protect offline imports and catch universal/dead-resource regressions."""
import importlib.util
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('apk_size_report', ROOT / 'scripts/apk-size-report.py')
reporter = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(reporter)


class ApkSizeReportTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.directory = Path(self.temp.name)

    def entries(self, abis=('arm64-v8a',)):
        return {
            'classes.dex': b'Lapp/InvestmentScreen;',
            'assets/mlkit-google-ocr-models/synthetic-model.tflite': b'synthetic offline model',
            'assets/composeResources/test/drawable/kigali_assets_36653828.jpg': b'synthetic photo',
            **{f'lib/{abi}/libmlkit_google_ocr_pipeline.so': b'synthetic native OCR' for abi in abis},
        }

    def apk(self, entries=None, name='test.apk'):
        path = self.directory / name
        with ZipFile(path, 'w', compression=ZIP_DEFLATED) as archive:
            for key, value in (self.entries() if entries is None else entries).items():
                archive.writestr(key, value)
        return path

    def metadata(self, mutate=None):
        elements = []
        for abi in sorted(reporter.SUPPORTED_ABIS):
            apk = self.apk(self.entries((abi,)), name=f'test-{abi}.apk')
            elements.append({'filters': [{'filterType': 'ABI', 'value': abi}], 'outputFile': apk.name})
        value = {'artifactType': {'type': 'APK'}, 'variantName': 'release', 'elements': elements}
        if mutate:
            mutate(value)
        path = self.directory / 'output-metadata.json'
        path.write_text(json.dumps(value))
        return path

    def test_native_ocr_and_pdf_resources_have_distinct_categories(self):
        examples = {
            'classes2.dex': 'DEX code',
            'lib/arm64-v8a/libmlkit_google_ocr_pipeline.so': 'Offline OCR native engine',
            'lib/arm64-v8a/libandroidx.graphics.path.so': 'Other native libraries',
            'assets/mlkit-google-ocr-models/gocr/model.fb': 'Offline OCR models',
            'assets/com/tom_roush/pdfbox/resources/ttf/fallback.ttf': 'PDFBox fonts and encodings',
            'assets/com/tom_roush/fontbox/resources/cmap/Unicode-H': 'PDFBox fonts and encodings',
            'assets/composeResources/test/drawable/kigali_assets_36653828.jpg': 'Photography',
            'org/bouncycastle/pqc/crypto/picnic/lowmc.properties': 'Unused crypto parameter data',
        }
        for name, category in examples.items():
            with self.subTest(name=name):
                self.assertEqual(category, reporter.category(name))

    def test_release_reports_real_compressed_bytes_and_exact_native_abi(self):
        path = self.apk()
        result = reporter.inspect(path, verify=True, expected_abi='arm64-v8a')
        self.assertEqual(path.stat().st_size, result['bytes'])
        with ZipFile(path) as archive:
            native_bytes = archive.getinfo('lib/arm64-v8a/libmlkit_google_ocr_pipeline.so').compress_size
            total = sum(entry.compress_size for entry in archive.infolist())
        self.assertEqual({'arm64-v8a': native_bytes}, result['native_compressed_bytes_by_abi'])
        self.assertEqual(total, sum(result['compressed_groups'].values()))

    def test_abi_specific_distribution_rejects_missing_wrong_and_multiple_architectures(self):
        for abis in [(), ('x86',), ('arm64-v8a', 'armeabi-v7a')]:
            with self.subTest(abis=abis), self.assertRaisesRegex(AssertionError, 'Expected only arm64-v8a'):
                reporter.inspect(self.apk(self.entries(abis)), expected_abi='arm64-v8a')

    def test_release_preserves_offline_models_and_native_engine_for_every_included_abi(self):
        original = self.entries(('arm64-v8a', 'armeabi-v7a'))
        for missing in ['assets/mlkit-google-ocr-models/synthetic-model.tflite',
                        'lib/armeabi-v7a/libmlkit_google_ocr_pipeline.so']:
            entries = original.copy()
            del entries[missing]
            # Keep another native library: the engine must exist for that ABI too.
            entries['lib/armeabi-v7a/libandroidx.graphics.path.so'] = b'other native code'
            with self.subTest(missing=missing), self.assertRaisesRegex(AssertionError, 'offline OCR'):
                reporter.inspect(self.apk(entries), verify=True)
        with self.assertRaisesRegex(AssertionError, 'native engine missing'):
            reporter.inspect(self.apk(self.entries(())), verify=True)

    def test_release_rejects_only_the_proven_dead_crypto_tables(self):
        for table in reporter.UNUSED_CRYPTO_TABLES:
            with self.subTest(table=table), self.assertRaisesRegex(AssertionError, 'Picnic/SIKE'):
                reporter.inspect(self.apk(self.entries() | {table: b'leftover table'}), verify=True)
        entries = self.entries() | {'org/bouncycastle/crypto/retained-provider.properties': b'required crypto'}
        reporter.inspect(self.apk(entries), verify=True)
        # Debug auditing reports the tables, without requiring release stripping.
        debug = reporter.inspect(self.apk(self.entries() | {next(iter(reporter.UNUSED_CRYPTO_TABLES)): b'table'}))
        self.assertGreater(debug['compressed_groups']['Unused crypto parameter data'], 0)

    def test_legacy_runtime_preview_tooling_and_missing_photo_are_rejected(self):
        for name in ['assets/logic.js', 'assets/parser.mjs', 'assets/ocr.wasm', 'assets/engine/obsolete.dat']:
            with self.subTest(name=name), self.assertRaises(AssertionError):
                reporter.inspect(self.apk(self.entries() | {name: b'legacy runtime'}), verify=True)
        with self.assertRaisesRegex(AssertionError, 'Developer UI tooling'):
            reporter.inspect(self.apk(self.entries() | {'classes.dex': b'androidx/compose/ui/tooling/ComposeViewAdapter'}), verify=True)
        entries = {name: data for name, data in self.entries().items() if not name.endswith('.jpg')}
        with self.assertRaisesRegex(AssertionError, 'photos'):
            reporter.inspect(self.apk(entries), verify=True)

    def test_split_metadata_uses_current_outputs_and_ignores_stale_universal_file(self):
        metadata = self.metadata()
        self.apk(self.entries(tuple(reporter.SUPPORTED_ABIS)), name='stale-universal.apk')
        outputs = reporter.release_splits(metadata)
        self.assertEqual(set(reporter.SUPPORTED_ABIS), {abi for _, abi in outputs})
        self.assertEqual(4, len(outputs))
        self.assertNotIn('stale-universal.apk', {path.name for path, _ in outputs})
        for path, abi in outputs:
            reporter.inspect(path, verify=True, expected_abi=abi)

    def test_split_metadata_rejects_incomplete_ambiguous_or_unexpected_output_contracts(self):
        mutations = [
            lambda value: value.update(variantName='debug'),
            lambda value: value.update(artifactType={'type': 'BUNDLE'}),
            lambda value: value['elements'].pop(),
            lambda value: value['elements'].append(value['elements'][0].copy()),
            lambda value: value['elements'][0].update(filters=[]),
            lambda value: value['elements'][0].update(filters=[{'filterType': 'ABI', 'value': 'unknown'}]),
            lambda value: value['elements'][0].update(outputFile='../outside.apk'),
            lambda value: value['elements'][0].update(outputFile='missing.apk'),
        ]
        for mutate in mutations:
            with self.subTest(mutation=mutate), self.assertRaises(AssertionError):
                reporter.release_splits(self.metadata(mutate))

    def test_cli_writes_evidence_for_all_splits_and_enforces_the_size_budget(self):
        metadata = self.metadata()
        evidence = self.directory / 'sizes.json'
        command = [sys.executable, str(ROOT / 'scripts/apk-size-report.py'), '--split-metadata', str(metadata),
                   '--verify-release', '--max-mib', '30', '--json', str(evidence)]
        result = subprocess.run(command, capture_output=True, text=True)
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual(4, len(json.loads(evidence.read_text())))
        command[command.index('30')] = '0'
        result = subprocess.run(command, capture_output=True, text=True)
        self.assertNotEqual(0, result.returncode)
        self.assertIn('exceeds 0.0 MiB budget', result.stderr)
