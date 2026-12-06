# 依赖

| 文件 | 用途 | SHA-256 |
| --- | --- | --- |
| lunar-1.7.7.jar | 农历与节气计算，打入 APK | `0c4c3a827333b3e2fd25b411e9067398f58aeb98b1e828e93ba25ba8b7051659` |
| json-20240303.jar | 在电脑上运行回归测试时提供 org.json | `3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed` |

原始 Maven 坐标为 `cn.6tail:lunar:1.7.7` 和 `org.json:json:20240303`。农历库的许可见 `assets/lunar-LICENSE.txt`。JSON 库附带的 Maven POM 将其列为 Public Domain。

原始 Mac 构建使用 Temurin 21.0.12.1、Platform 35、D8 9.5.26 与 AAPT2 2.20-eng.202612。比较构建结果时，可参照以下工具文件的 SHA-256。

| 工具 | SHA-256 |
| --- | --- |
| platform35/android.jar | `4566663c3876e022b4fa4ced8c8697c4ab1688267f090114fd92d027b32e619b` |
| r8-9.5.26.jar | `3502f087388ce95bbf5254555927f09385dc2636873964d0bd53f3eaf4fb49ad` |
| aapt2-real（macOS） | `5a06b9d0561bcdc88fb20acd676b740ab9159aae41c872685934b6cbd1b1cd28` |
