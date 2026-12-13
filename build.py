#!/usr/bin/env python3
"""Build the JianYi release with the established clean identity."""
from pathlib import Path
import copy
import hashlib
import json
import os
import shutil
import struct
import subprocess
import sys
import zipfile

from tools.toolchain import LUNAR, android_jar, build_tools, jdk_programs

ROOT = Path(__file__).resolve().parent
JAVA, JAVAC = jdk_programs()
ANDROID_JAR = android_jar()
AAPT2, D8 = build_tools()
SOURCE = ROOT / "src"
ASSETS = ROOT / "assets"
SECRET_SCAN = ROOT / "tools/release-secret-scan.py"
BUILD = ROOT / "build"
STAGED_SOURCE = BUILD / "src/app/jianyi/yixue/runtime"
CLASSES = BUILD / "classes"
DEX = BUILD / "dex"
COMPILED_RES = BUILD / "compiled-res.zip"
BASE = BUILD / "base.apk"
UNSIGNED = BUILD / "jianyi-fresh-unsigned.apk"
JAR = BUILD / "jianyi-fresh-classes.jar"
OLD_NAMESPACE = "com.jianyi.yixue.app"
NEW_NAMESPACE = "app.jianyi.yixue.runtime"


def run(command):
    subprocess.run([str(value) for value in command], check=True)


def sha256(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


required_paths = [LUNAR, SECRET_SCAN]
missing = [str(path) for path in required_paths if not path.exists()]
if missing:
    raise SystemExit(
        "导出文件不完整：" + ", ".join(missing)
    )

run([sys.executable, SECRET_SCAN, "--source"])

if BUILD.exists():
    shutil.rmtree(BUILD)
STAGED_SOURCE.mkdir(parents=True)
CLASSES.mkdir()
DEX.mkdir()

sources = sorted(SOURCE.glob("*.java"))
if len(sources) != 53:
    raise SystemExit(f"Expected 53 reviewed Java sources, found {len(sources)}")
for source in sources:
    text = source.read_text(encoding="utf-8")
    if not text.startswith("package " + OLD_NAMESPACE + ";"):
        raise SystemExit("Unexpected source namespace: " + str(source))
    text = text.replace("package " + OLD_NAMESPACE + ";", "package " + NEW_NAMESPACE + ";", 1)
    text = text.replace("import static " + OLD_NAMESPACE + ".", "import static " + NEW_NAMESPACE + ".")
    text = text.replace('"guest_', '"jianyi_')
    (STAGED_SOURCE / source.name).write_text(text, encoding="utf-8")

run([JAVAC, "--release", "8", "-encoding", "UTF-8", "-cp",
     os.pathsep.join(map(str, (ANDROID_JAR, LUNAR))),
     "-d", CLASSES, *sorted(STAGED_SOURCE.glob("*.java"))])
with zipfile.ZipFile(JAR, "w", zipfile.ZIP_DEFLATED) as output:
    for path in sorted(CLASSES.rglob("*.class")):
        output.write(path, path.relative_to(CLASSES).as_posix())
run([JAVA, "-cp", D8, "com.android.tools.r8.D8",
     "--release", "--min-api", "24", "--lib", ANDROID_JAR,
     "--output", DEX, JAR, LUNAR])
if sorted(path.name for path in DEX.glob("classes*.dex")) != ["classes.dex"]:
    raise SystemExit("Fresh release must contain exactly one DEX")

run([AAPT2, "compile", "--dir", ROOT / "res", "-o", COMPILED_RES])
run([AAPT2, "link", "-o", BASE, "-I", ANDROID_JAR,
     "--manifest", ROOT / "AndroidManifest.xml", "--min-sdk-version", "24",
     "--target-sdk-version", "35", "--version-code", "37", "--version-name", "2.7.0",
     "--auto-add-overlay", "-R", COMPILED_RES])

with zipfile.ZipFile(BASE) as source, zipfile.ZipFile(UNSIGNED, "w") as output:
    for info in source.infolist():
        if info.filename.upper().startswith("META-INF/"):
            continue
        item = copy.copy(info)
        item.extra = b""
        if item.compress_type == zipfile.ZIP_STORED:
            start = output.fp.tell() + 30 + len(item.filename.encode("utf-8")) + 4
            padding = (-start) % 4
            item.extra = struct.pack("<HH", 0xD935, padding) + bytes(padding)
        output.writestr(item, source.read(info.filename))
    dex_info = zipfile.ZipInfo("classes.dex")
    dex_info.compress_type = zipfile.ZIP_STORED
    start = output.fp.tell() + 30 + len(dex_info.filename.encode("utf-8")) + 4
    padding = (-start) % 4
    dex_info.extra = struct.pack("<HH", 0xD935, padding) + bytes(padding)
    output.writestr(dex_info, (DEX / "classes.dex").read_bytes())
    excluded = {"private-api-bootstrap.json", "guests-activity-map.json"}
    for path in sorted(ASSETS.iterdir()):
        if path.is_file() and path.name not in excluded:
            output.write(path, "assets/appdata/" + path.name, compress_type=zipfile.ZIP_DEFLATED)

with zipfile.ZipFile(UNSIGNED) as apk:
    names = apk.namelist()
    if len(names) != len(set(names)):
        raise SystemExit("Duplicate ZIP entries")
    if apk.testzip() is not None:
        raise SystemExit("ZIP integrity failure")
    if [name for name in names if name.startswith("classes") and name.endswith(".dex")] != ["classes.dex"]:
        raise SystemExit("Unexpected DEX inventory")
    if any(name.startswith(("lib/", "assets/guest/", "META-INF/")) for name in names):
        raise SystemExit("Forbidden archive path")
    if any(".." in Path(name).parts or name.startswith("/") for name in names):
        raise SystemExit("Unsafe ZIP path")
    dex_bytes = apk.read("classes.dex")
    forbidden = [b"com/jianyi/yixue", b"com/idcsc/gwxzy_app", b"Personal APK Repair",
                 b"REPAIR", b"GuestMode", b"guest_visual", b"guest_meihua"]
    for marker in forbidden:
        if marker in dex_bytes:
            raise SystemExit("Forbidden DEX marker: " + marker.decode(errors="replace"))
    for required in [b"app/jianyi/yixue/runtime", b"FoundationPracticeActivity", b"TrigramGalleryActivity", b"LiuYaoEngine",
                     b"jy.pv1.2026.gm.7f4d2a9c61e8"]:
        if required not in dex_bytes:
            raise SystemExit("Missing DEX marker: " + required.decode())
    payload = b"".join(apk.read(name) for name in names)
    if b"sk-" in payload:
        raise SystemExit("Possible embedded API key")

report = {
    "application_id": "app.jianyi.yixue",
    "runtime_namespace": NEW_NAMESPACE,
    "version_code": 37,
    "version_name": "2.7.0",
    "sources": len(sources),
    "provenance_marker": "jy.pv1.2026.gm.7f4d2a9c61e8",
    "unsigned_apk": str(UNSIGNED),
    "unsigned_sha256": sha256(UNSIGNED),
}
(BUILD / "build-report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
run([sys.executable, SECRET_SCAN, "--apk", UNSIGNED])
print(json.dumps(report, ensure_ascii=False))
