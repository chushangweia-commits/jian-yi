"""Run the eight offline JVM regression checks from any working directory."""
import os
import subprocess
import tempfile

from tools.toolchain import JSON_JAR, LUNAR, ROOT, android_jar, jdk_programs


def main():
    java, javac = jdk_programs()
    # org.json must precede the Android compile-only stubs on the host JVM.
    libraries = [JSON_JAR, android_jar(), LUNAR]
    checks = sorted((ROOT / "tests").glob("*Check.java"))
    sources = sorted((ROOT / "src").glob("*.java"))
    with tempfile.TemporaryDirectory(prefix="jianyi-tests-") as tmp:
        classpath = os.pathsep.join(map(str, libraries))
        subprocess.run([javac, "--release", "8", "-encoding", "UTF-8", "-cp", classpath,
                        "-d", tmp, *sources, *checks], check=True, cwd=ROOT)
        for check in checks:
            subprocess.run([java, "-Dfile.encoding=UTF-8", "-cp", tmp + os.pathsep + classpath,
                            "com.jianyi.yixue.app." + check.stem], check=True, cwd=ROOT)
    print(f"{len(checks)} 项离线回归通过。")


if __name__ == "__main__":
    main()
