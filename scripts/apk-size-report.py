#!/usr/bin/env python3
"""Report APK payloads and verify supported, feature-complete release packages."""
import argparse
import json
from collections import Counter
from pathlib import Path
from zipfile import ZipFile


SUPPORTED_ABIS = frozenset({'arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64'})
# The corresponding Picnic/SIKE classes and loaders are removed by release R8.
# Keep all other BouncyCastle resources: PDFBox uses its security provider.
UNUSED_CRYPTO_TABLES = frozenset({
    'org/bouncycastle/pqc/crypto/picnic/lowmc.properties',
    *[f'org/bouncycastle/pqc/crypto/sike/p{size}.properties' for size in (434, 503, 610, 751)],
})


def category(name):
    if name.endswith('.dex'):
        return 'DEX code'
    if name.startswith('lib/') and name.endswith('/libmlkit_google_ocr_pipeline.so'):
        return 'Offline OCR native engine'
    if name.startswith('assets/mlkit-google-ocr-models/'):
        return 'Offline OCR models'
    if name.startswith(('assets/com/tom_roush/pdfbox/', 'assets/com/tom_roush/fontbox/')):
        return 'PDFBox fonts and encodings'
    if name in UNUSED_CRYPTO_TABLES:
        return 'Unused crypto parameter data'
    if '/drawable/kigali_' in name:
        return 'Photography'
    if name.startswith('assets/engine/'):
        return 'Retired processing runtime'
    if name.startswith('assets/composeResources/'):
        return 'Shared UI and data assets'
    if name.startswith('lib/'):
        return 'Other native libraries'
    return 'Android resources and metadata'


def inspect(path, verify=False, expected_abi=None):
    with ZipFile(path) as archive:
        entries = archive.infolist()
        groups = Counter()
        native = Counter()
        for entry in entries:
            groups[category(entry.filename)] += entry.compress_size
            parts = entry.filename.split('/')
            if len(parts) == 3 and parts[0] == 'lib' and parts[2].endswith('.so'):
                native[parts[1]] += entry.compress_size
        if expected_abi is not None:
            assert set(native) == {expected_abi}, f'Expected only {expected_abi}, found native ABIs {sorted(native)}'
        if verify:
            names = set(archive.namelist())
            assert not any(n.endswith(('.js', '.mjs', '.wasm')) for n in names), 'JavaScript/WebAssembly runtime assets packaged'
            assert not any('/engine/' in n for n in names), 'Retired processing engine packaged'
            assert any(n.startswith('assets/mlkit-google-ocr-models/') for n in names), 'Bundled offline OCR model missing'
            assert native, 'Bundled offline OCR native engine missing'
            for abi in native:
                assert f'lib/{abi}/libmlkit_google_ocr_pipeline.so' in names, f'Bundled offline OCR native engine missing for {abi}'
            assert not names.intersection(UNUSED_CRYPTO_TABLES), 'Unused Picnic/SIKE parameter tables packaged'
            photos = {n.rsplit('/', 1)[-1] for n in names if '/drawable/kigali_' in n}
            assert photos == {'kigali_assets_36653828.jpg'}, 'Unused photos packaged or active photos missing'
            for name in names:
                if name.endswith('.dex'):
                    assert b'androidx/compose/ui/tooling/ComposeViewAdapter' not in archive.read(name), 'Developer UI tooling packaged in release'
        return {
            'apk': str(path), 'bytes': path.stat().st_size,
            'compressed_groups': dict(groups.most_common()),
            'native_compressed_bytes_by_abi': dict(sorted(native.items())),
            'largest_entries': [{'path': e.filename, 'compressed': e.compress_size, 'uncompressed': e.file_size}
                                for e in sorted(entries, key=lambda e: e.compress_size, reverse=True)[:20]],
        }


def release_splits(metadata_path):
    """Use AGP's current outputs, never a glob that can include stale universal APKs."""
    metadata = json.loads(metadata_path.read_text())
    assert metadata.get('variantName') == 'release', 'Expected release APK metadata'
    assert metadata.get('artifactType', {}).get('type') == 'APK', 'Expected APK metadata'
    outputs = {}
    for element in metadata.get('elements', []):
        filters = element.get('filters', [])
        assert len(filters) == 1 and filters[0].get('filterType') == 'ABI', 'Expected exactly one ABI filter per APK'
        abi = filters[0].get('value')
        assert abi in SUPPORTED_ABIS and abi not in outputs, 'Unknown or duplicate ABI output'
        name = element.get('outputFile', '')
        assert name and Path(name).name == name and name.endswith('.apk'), 'Invalid APK output filename'
        path = metadata_path.parent / name
        assert path.is_file(), f'Missing APK output: {name}'
        outputs[abi] = path
    assert set(outputs) == SUPPORTED_ABIS, f'Expected all supported ABIs, found {sorted(outputs)}'
    return [(path, abi) for abi, path in sorted(outputs.items())]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apks', nargs='*', type=Path)
    parser.add_argument('--split-metadata', type=Path, help='Verify every ABI output listed in AGP release output-metadata.json')
    parser.add_argument('--expected-abi', choices=sorted(SUPPORTED_ABIS), help='Require exactly this native ABI in each positional APK')
    parser.add_argument('--verify-release', action='store_true')
    parser.add_argument('--max-mib', type=float)
    parser.add_argument('--json', type=Path)
    args = parser.parse_args()
    if args.split_metadata:
        if args.apks or args.expected_abi:
            parser.error('--split-metadata cannot be combined with positional APKs or --expected-abi')
        packages = release_splits(args.split_metadata)
    else:
        if not args.apks:
            parser.error('provide APKs or --split-metadata')
        packages = [(path, args.expected_abi) for path in args.apks]
    reports = [inspect(path, args.verify_release, abi) for path, abi in packages]
    for report in reports:
        size = report['bytes'] / 1048576
        print(f"{report['apk']}: {size:.2f} MiB")
        print(f"  Native ABIs: {', '.join(report['native_compressed_bytes_by_abi']) or 'none'}")
        for name, count in report['compressed_groups'].items():
            print(f'  {name}: {count / 1048576:.2f} MiB')
        if args.max_mib is not None:
            assert size <= args.max_mib, f'APK exceeds {args.max_mib} MiB budget'
    if args.json:
        args.json.write_text(json.dumps(reports, indent=2) + '\n')


if __name__ == '__main__':
    main()
