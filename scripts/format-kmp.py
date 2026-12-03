#!/usr/bin/env python3
"""Pinned, local-only Kotlin layout gate for all handwritten mobile source/test sets and Gradle scripts."""
import argparse
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
VERSION = "0.65"
SHA256 = "aba9753b6ab387926179ab7318ba8e0c33dad483ebc72f633e79522265b15214"
URL = f"https://github.com/Kotlin/ktfmt/releases/download/v{VERSION}/ktfmt-{VERSION}-with-dependencies.jar"
MODULES = ("core", "app/shared", "app/androidApp")


def included(path):
    """Generated legal content and reproducible third-party icon paths belong to their generators."""
    return not path.name.endswith(".generated.kt") and "/androidx/compose/material/icons/" not in path.as_posix()


def sources(root=ROOT):
    files = {
        path for module in MODULES
        for path in (root / module).glob("src/*/kotlin/**/*.kt")
        if included(path)
    }
    files.update(root / name for name in ("build.gradle.kts", "settings.gradle.kts"))
    files.update(root / module / "build.gradle.kts" for module in MODULES)
    return sorted(files)


def verified_jar(cache):
    jar = cache / f"ktfmt-{VERSION}.jar"
    if not jar.exists():
        cache.mkdir(parents=True, exist_ok=True)
        # A partial or unexpected download never replaces the pinned artifact.
        with tempfile.NamedTemporaryFile(dir=cache, delete=False) as pending:
            temporary = Path(pending.name)
        try:
            urllib.request.urlretrieve(URL, temporary)
            verify_digest(temporary)
            temporary.replace(jar)
        finally:
            temporary.unlink(missing_ok=True)
    verify_digest(jar)
    return jar


def verify_digest(path):
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    actual = digest.hexdigest()
    if actual != SHA256:
        raise ValueError(f"Formatter checksum mismatch: {path}")


def java_tool(name):
    java_home = os.environ.get("JAVA_HOME")
    executable = str(Path(java_home) / "bin" / name) if java_home else shutil.which(name)
    if not executable:
        raise ValueError("Set JAVA_HOME to the project's JDK 21 before running the formatter.")
    return executable


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--write", action="store_true", help="Apply guarded formatting to handwritten Kotlin")
    mode.add_argument("--check", action="store_true", help="Check only (the default)")
    mode.add_argument("--self-test", action="store_true", help="Verify the syntax/literal/staged-write guards")
    parser.add_argument("paths", nargs="*", type=Path, help="Optional project Kotlin files; default: all mobile sources")
    args = parser.parse_args()
    if args.self_test and args.paths:
        parser.error("The self-test does not take source paths.")
    allowed = set(sources())
    selected = sorted({path.resolve() for path in args.paths}) if args.paths else sorted(allowed)
    if any(path not in allowed for path in selected):
        parser.error("Only handwritten mobile Kotlin and the selected KMP Gradle scripts may be formatted.")
    cache = ROOT / ".gradle/kmp-format"
    jar = verified_jar(cache)
    classes = cache / "classes"
    classes.mkdir(exist_ok=True)
    subprocess.run([
        java_tool("javac"), "-cp", str(jar), "-d", str(classes),
        str(ROOT / "scripts/kotlin/FormatKmp.java"),
        str(ROOT / "scripts/kotlin/FormatKmpChecks.java"),
    ], check=True)
    classpath = os.pathsep.join((str(classes), str(jar)))
    if args.self_test:
        return subprocess.run([java_tool("java"), "-Xmx2g", "-cp", classpath, "FormatKmpChecks"]).returncode
    with tempfile.NamedTemporaryFile(mode="w", encoding="utf-8", dir=cache) as inputs:
        inputs.write("\n".join(str(path) for path in selected) + "\n")
        inputs.flush()
        return subprocess.run([
            java_tool("java"), "-Xmx2g", "-cp", classpath,
            "FormatKmp", "--write" if args.write else "--check", inputs.name,
        ]).returncode


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError, subprocess.CalledProcessError) as failure:
        print(f"KMP format: {failure}", file=sys.stderr)
        sys.exit(2)
