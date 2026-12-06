"""Locate a standard Android SDK or the original JianYi toolchain."""
import os
from pathlib import Path
import shutil


ROOT = Path(__file__).resolve().parents[1]
LUNAR = ROOT / "deps/lunar-1.7.7.jar"
JSON_JAR = ROOT / "deps/json-20240303.jar"


def env_path(name):
    value = os.environ.get(name)
    return Path(value).expanduser().resolve() if value else None


def executable(name):
    return name + (".exe" if os.name == "nt" else "")


def require_file(path, hint):
    if not path or not path.is_file():
        raise SystemExit("缺少构建依赖。" + hint)
    return path


def jdk_programs():
    home = env_path("JAVA_HOME")
    original = env_path("JIANYI_ANDROID_TOOLS")
    if home:
        folder = home / "bin"
    elif original and (original / "jdk/jdk-21.0.12.1+1/Contents/Home/bin/javac").is_file():
        folder = original / "jdk/jdk-21.0.12.1+1/Contents/Home/bin"
    else:
        found = shutil.which("javac")
        if not found:
            raise SystemExit("请设置 JAVA_HOME，指向 JDK 21。")
        folder = Path(found).parent
    return tuple(require_file(folder / executable(name), "请设置 JAVA_HOME，指向 JDK 21。")
                 for name in ("java", "javac"))


def sdk_root():
    return env_path("ANDROID_HOME") or env_path("ANDROID_SDK_ROOT")


def android_jar():
    original = env_path("JIANYI_ANDROID_TOOLS")
    sdk = sdk_root()
    path = original / "platform35/android.jar" if original else sdk and sdk / "platforms/android-35/android.jar"
    return require_file(path, "请安装 Android SDK Platform 35，并设置 ANDROID_HOME。")


def build_tools():
    original = env_path("JIANYI_ANDROID_TOOLS")
    security = env_path("JIANYI_ANDROID_SECURITY")
    aapt = env_path("JIANYI_AAPT2") or (security and security / "build-tools/aapt2-real")
    d8 = (original / "r8-9.5.26.jar") if original else None
    sdk = sdk_root()
    if sdk and (not aapt or not d8):
        base = sdk / "build-tools"
        installs = [p for p in base.glob("*") if p.is_dir() and all(s.isdigit() for s in p.name.split("."))]
        for folder in sorted(installs, key=lambda p: tuple(map(int, p.name.split("."))), reverse=True):
            if (folder / executable("aapt2")).is_file() and (folder / "lib/d8.jar").is_file():
                aapt = aapt or folder / executable("aapt2")
                d8 = d8 or folder / "lib/d8.jar"
                break
    hint = "请安装 Android SDK Build-Tools 并设置 ANDROID_HOME，或按 README 使用原工具链。"
    return require_file(aapt, hint), require_file(d8, hint)
