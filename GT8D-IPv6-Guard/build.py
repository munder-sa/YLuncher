"""Build the GT8D System Guard APK with a local JDK and Android SDK."""

import argparse
import hashlib
import os
from pathlib import Path
import re
import runpy
import shutil
import subprocess
import sys
import tempfile
from zipfile import ZIP_DEFLATED, BadZipFile, ZipFile, ZipInfo


ROOT = Path(__file__).resolve().parent
HEIGHT_TOOL = ROOT.parent / "tools" / "gt8d-status-height"
PASSWORD_ENV = "GT8D_GUARD_KS_PASS"
EXE = ".exe" if os.name == "nt" else ""
BUILD_TOOLS_VERSIONS = ("36.0.0", "35.0.0")


class BuildError(Exception):
    pass


def require_file(path):
    if not path.is_file():
        raise BuildError(f"Required file not found: {path}")
    return path


def find_jdk(env):
    if env.get("JAVA_HOME"):
        jdk = Path(env["JAVA_HOME"])
    else:
        program_files = Path(env.get("ProgramFiles") or r"C:\Program Files")
        studio_jdk = program_files / "Android" / "Android Studio" / "jbr"
        if os.name == "nt" and (studio_jdk / "bin" / f"javac{EXE}").is_file():
            jdk = studio_jdk
        else:
            javac_on_path = shutil.which(f"javac{EXE}", path=env.get("PATH"))
            if not javac_on_path:
                raise BuildError("JDK 17 or later is required. Set JAVA_HOME or add javac to PATH.")
            jdk = Path(javac_on_path).resolve().parent.parent

    java = require_file(jdk / "bin" / f"java{EXE}").resolve()
    javac = require_file(jdk / "bin" / f"javac{EXE}").resolve()
    version = subprocess.run(
        [javac, "-version"], env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT
    )
    match = re.search(rb"(?m)^javac (\d+)\b", version.stdout)
    if version.returncode or not match or int(match[1]) < 17:
        raise BuildError(f"JDK 17 or later is required. Check the JDK at {jdk}.")
    return java, javac


def find_sdk(env, signed):
    configured = env.get("ANDROID_HOME") or env.get("ANDROID_SDK_ROOT")
    if configured:
        sdk = Path(configured)
    elif os.name == "nt":
        local_app_data = Path(env.get("LOCALAPPDATA") or Path.home() / "AppData" / "Local")
        sdk = local_app_data / "Android" / "Sdk"
    else:
        sdk = Path.home() / "Android" / "Sdk"

    android_jar = require_file(sdk / "platforms" / "android-35" / "android.jar").resolve()
    required_tools = [f"aapt2{EXE}", f"zipalign{EXE}", "lib/d8.jar"]
    if signed:
        required_tools.append("lib/apksigner.jar")
    for version in BUILD_TOOLS_VERSIONS:
        tools = sdk / "build-tools" / version
        if all((tools / name).is_file() for name in required_tools):
            return android_jar, tools.resolve()
    raise BuildError(f"Install Android Build Tools 36.0.0 or 35.0.0 under {sdk}.")


def run(stage, command, env, quiet=False):
    stream = subprocess.DEVNULL if quiet else None
    result = subprocess.run(command, env=env, stdout=stream, stderr=stream)
    if result.returncode:
        raise BuildError(f"{stage} failed (exit {result.returncode}).")


def stage_assets(directory):
    directory.mkdir()
    height_control = require_file(ROOT / "assets" / "height-control.sh").read_bytes()
    height_module = require_file(HEIGHT_TOOL / "height.py")
    apply_script = runpy.run_path(str(height_module)).get("APPLY_SCRIPT")
    if not isinstance(apply_script, str) or not apply_script or re.search(r"@[A-Z_]+@", apply_script):
        raise BuildError("height.py must provide the substituted APPLY_SCRIPT.")
    assets = {
        "height-control.sh": height_control,
        "apply-height.sh": apply_script.replace("\r\n", "\n").replace("\r", "\n").encode("ascii"),
    }
    for name, content in assets.items():
        (directory / name).write_bytes(content)
    return {f"assets/{name}": content for name, content in assets.items()}


def verify_contents(apk, expected):
    with ZipFile(apk) as package:
        if sorted(package.namelist()) != sorted(expected):
            raise BuildError("APK contains missing, duplicate or unexpected entries.")
        for name, content in expected.items():
            if package.read(name) != content:
                raise BuildError(f"APK content differs from the build input: {name}")


def build(work, env, password, keystore):
    java, javac = find_jdk(env)
    android_jar, tools = find_sdk(env, signed=keystore is not None)
    java_command = [java, f"-Djava.io.tmpdir={work}"]
    classes = work / "classes"
    classes.mkdir()
    sources = sorted(path for path in (ROOT / "src").rglob("*.java") if path.is_file())
    if not sources:
        raise BuildError(f"No Java sources found under {ROOT / 'src'}.")
    sources.append(require_file(HEIGHT_TOOL / "Gt8dStatusHeight.java"))
    run(
        "javac",
        [javac, f"-J-Djava.io.tmpdir={work}", "-encoding", "UTF-8", "--release", "8",
         "-classpath", android_jar, "-d", classes, *sources],
        env,
    )

    classes_jar = work / "classes.jar"
    with ZipFile(classes_jar, "w") as archive:
        for class_file in sorted(classes.rglob("*.class")):
            entry = ZipInfo(class_file.relative_to(classes).as_posix())
            archive.writestr(entry, class_file.read_bytes(), compress_type=ZIP_DEFLATED)
    dex = work / "dex"
    dex.mkdir()
    run(
        "D8",
        [*java_command, "-cp", tools / "lib" / "d8.jar", "com.android.tools.r8.D8",
         "--lib", android_jar, "--min-api", "26", "--output", dex, classes_jar],
        env,
    )
    if sorted(path.name for path in dex.glob("*.dex")) != ["classes.dex"]:
        raise BuildError("D8 must produce exactly one DEX file, classes.dex.")

    assets_dir = work / "assets"
    expected = stage_assets(assets_dir)
    manifest = require_file(ROOT / "AndroidManifest.xml")
    linked = work / "linked.apk"
    run(
        "aapt2 link",
        [tools / f"aapt2{EXE}", "link", "-I", android_jar, "--manifest", manifest,
         "-A", assets_dir, "-o", linked],
        env,
    )
    with ZipFile(linked, "a") as package:
        expected["AndroidManifest.xml"] = package.read("AndroidManifest.xml")
        if "resources.arsc" in package.namelist():
            expected["resources.arsc"] = package.read("resources.arsc")
        expected["classes.dex"] = (dex / "classes.dex").read_bytes()
        package.writestr(ZipInfo("classes.dex"), expected["classes.dex"], compress_type=ZIP_DEFLATED)

    zipalign = tools / f"zipalign{EXE}"
    apk = work / "aligned.apk"
    run("zipalign", [zipalign, "4", linked, apk], env)
    if keystore is not None:
        signer = [*java_command, "-jar", tools / "lib" / "apksigner.jar"]
        signed = work / "signed.apk"
        run(
            "apksigner sign (check the existing keystore and its password)",
            [*signer, "sign", "--ks", keystore, "--ks-pass", f"env:{PASSWORD_ENV}",
             "--ks-key-alias", "guard", "--v1-signing-enabled", "false",
             "--v4-signing-enabled", "false", "--out", signed, apk],
            env | {PASSWORD_ENV: password},
            quiet=True,
        )
        run("apksigner verify", [*signer, "verify", "--verbose", signed], env)
        apk = signed

    run("zipalign check", [zipalign, "-c", "4", apk], env)
    verify_contents(apk, expected)
    return apk


def main():
    if sys.version_info < (3, 10):
        print("Python 3.10 or later is required.", file=sys.stderr)
        return 1

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--unsigned", action="store_true", help="Build an unsigned APK for inspection.")
    args = parser.parse_args()
    env = os.environ.copy()
    password = env.pop(PASSWORD_ENV, "")
    output_name = "GT8D-System-Guard-unsigned.apk" if args.unsigned else "GT8D-System-Guard.apk"
    output = ROOT / "build" / output_name
    published = False
    try:
        if os.path.lexists(output):
            raise BuildError(f"Output already exists. Move it aside before building: {output}")
        keystore = None
        if not args.unsigned:
            if not password:
                raise BuildError(f"Set {PASSWORD_ENV} for the existing guard-signing.p12.")
            keystore = require_file(ROOT / "guard-signing.p12")

        output.parent.mkdir(exist_ok=True)
        with tempfile.TemporaryDirectory(prefix="guard-", dir=output.parent) as directory:
            apk = build(Path(directory), env, password, keystore)
            digest = hashlib.sha256(apk.read_bytes()).hexdigest()
            try:
                # Publish the verified file atomically without replacing an existing output.
                os.link(apk, output)
            except FileExistsError as error:
                raise BuildError(f"Output appeared during the build and was preserved: {output}") from error
            published = True
    except (BuildError, OSError, BadZipFile, KeyError, UnicodeError) as error:
        print(f"Build failed: {error}", file=sys.stderr)
        if published:
            print(f"Verified APK was published before cleanup failed: {output}", file=sys.stderr)
        else:
            print("No new APK was published by this run.", file=sys.stderr)
        return 1

    print(f"APK: {output}")
    print(f"SHA-256: {digest}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
