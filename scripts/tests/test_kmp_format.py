"""Exercise formatter selection and artifact handling without Java, Gradle or network access."""
import contextlib
import hashlib
import importlib.util
import io
from pathlib import Path
import tempfile
import unittest
from unittest import mock


spec = importlib.util.spec_from_file_location(
    "kmp_formatter", Path(__file__).resolve().parents[1] / "format-kmp.py"
)
formatter = importlib.util.module_from_spec(spec)
spec.loader.exec_module(formatter)


class KmpFormatterWrapperTest(unittest.TestCase):
    def test_selection_covers_mobile_source_sets_and_build_scripts_but_not_generated_or_server_code(self):
        included = [
            "core/src/commonMain/kotlin/example/Domain.kt",
            "core/src/commonTest/kotlin/example/DomainTest.kt",
            "core/src/jvmMain/kotlin/example/Jvm.kt",
            "core/src/jvmShared/kotlin/example/SharedJvm.kt",
            "core/src/iosMain/kotlin/example/Native.kt",
            "core/src/androidHostTest/kotlin/example/HostTest.kt",
            "app/shared/src/commonMain/kotlin/example/FrenchStrings.kt",
            "app/shared/src/androidMain/kotlin/example/Android.kt",
            "app/shared/src/iosTest/kotlin/example/NativeTest.kt",
            "app/shared/src/androidDeviceTest/kotlin/example/DeviceTest.kt",
            "app/androidApp/src/main/kotlin/example/Host.kt",
            "app/androidApp/src/debug/kotlin/example/Debug.kt",
            "app/androidApp/src/androidTest/kotlin/example/UiTest.kt",
            "build.gradle.kts",
            "settings.gradle.kts",
            "core/build.gradle.kts",
            "app/shared/build.gradle.kts",
            "app/androidApp/build.gradle.kts",
        ]
        excluded = [
            "app/shared/src/commonMain/kotlin/example/LegalContent.generated.kt",
            "app/shared/src/commonMain/kotlin/example/InziraBrandGeometry.generated.kt",
            "app/shared/src/commonMain/kotlin/androidx/compose/material/icons/filled/Home.kt",
            "app/shared/src/commonMain/kotlin/androidx/compose/material/icons/outlined/Home.kt",
            "core/build/generated/example/Generated.kt",
            "server/src/main/kotlin/example/Server.kt",
            "server/build.gradle.kts",
            "app/iosApp/iosApp/Host.swift",
            "unrelated.gradle.kts",
        ]
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            for name in included + excluded:
                path = root / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text("// Synthetic source\n", encoding="utf-8")
            actual = [path.relative_to(root).as_posix() for path in formatter.sources(root)]
            self.assertEqual(sorted(included), actual)

    def test_checksum_rejects_an_unexpected_artifact(self):
        with tempfile.TemporaryDirectory() as directory:
            artifact = Path(directory) / "unexpected.jar"
            artifact.write_bytes(b"not the pinned formatter")
            with self.assertRaisesRegex(ValueError, "Formatter checksum mismatch"):
                formatter.verify_digest(artifact)

    def test_corrupted_existing_cache_is_rejected_without_downloading(self):
        with tempfile.TemporaryDirectory() as directory:
            cache = Path(directory)
            artifact = cache / ("ktfmt-" + formatter.VERSION + ".jar")
            artifact.write_bytes(b"corrupt existing cache")
            with mock.patch.object(formatter.urllib.request, "urlretrieve") as download:
                with self.assertRaisesRegex(ValueError, "Formatter checksum mismatch"):
                    formatter.verified_jar(cache)
                download.assert_not_called()
            self.assertEqual(b"corrupt existing cache", artifact.read_bytes())

    def test_download_is_validated_once_then_reused_from_the_cache(self):
        payload = b"synthetic pinned formatter"
        digest = hashlib.sha256(payload).hexdigest()

        def download(url, destination):
            self.assertEqual(formatter.URL, url)
            Path(destination).write_bytes(payload)

        with tempfile.TemporaryDirectory() as directory:
            cache = Path(directory) / "cache"
            with mock.patch.object(formatter, "SHA256", digest):
                with mock.patch.object(formatter.urllib.request, "urlretrieve", side_effect=download) as retrieve:
                    first = formatter.verified_jar(cache)
                    second = formatter.verified_jar(cache)
                    retrieve.assert_called_once()
            self.assertEqual(first, second)
            self.assertEqual(payload, first.read_bytes())
            self.assertEqual([first], list(cache.iterdir()))

    def test_partial_download_failure_leaves_no_temporary_artifact(self):
        def partial_download(url, destination):
            Path(destination).write_bytes(b"partial formatter")
            raise OSError("Synthetic download interruption")

        with tempfile.TemporaryDirectory() as directory:
            cache = Path(directory) / "cache"
            with mock.patch.object(formatter.urllib.request, "urlretrieve", side_effect=partial_download):
                with self.assertRaisesRegex(OSError, "Synthetic download interruption"):
                    formatter.verified_jar(cache)
            self.assertEqual([], list(cache.iterdir()))

    def test_download_with_a_bad_checksum_is_not_promoted_to_the_cache(self):
        def wrong_download(url, destination):
            Path(destination).write_bytes(b"unexpected artifact")

        with tempfile.TemporaryDirectory() as directory:
            cache = Path(directory) / "cache"
            with mock.patch.object(formatter.urllib.request, "urlretrieve", side_effect=wrong_download):
                with self.assertRaisesRegex(ValueError, "Formatter checksum mismatch"):
                    formatter.verified_jar(cache)
            self.assertEqual([], list(cache.iterdir()))

    def test_unsupported_paths_are_refused_before_download_or_tool_execution(self):
        root = formatter.ROOT
        paths = [
            root / "server/build.gradle.kts",
            root / "app/shared/src/commonMain/kotlin/example/LegalContent.generated.kt",
            root / "outside.kt",
        ]
        for path in paths:
            with self.subTest(path=path):
                errors = io.StringIO()
                with mock.patch.object(formatter.sys, "argv", ["format-kmp.py", "--write", str(path)]):
                    with mock.patch.object(formatter, "verified_jar") as artifact:
                        with mock.patch.object(formatter.subprocess, "run") as execute:
                            with contextlib.redirect_stderr(errors):
                                with self.assertRaises(SystemExit) as failure:
                                    formatter.main()
                            self.assertEqual(2, failure.exception.code)
                            artifact.assert_not_called()
                            execute.assert_not_called()
                self.assertIn("Only handwritten mobile Kotlin", errors.getvalue())


if __name__ == "__main__":
    unittest.main()
