# 简易 · Jian Yi

《简易》是一款离线优先的 Android 易学学习工具。读《周易》时，可以按上下卦查到六十四卦的经文和释义。学排盘时，可以从一道例题出发，逐步核对取数、爻位和经文，把自己的解释和后来的观察一起存进卦例本。

**当前版本为 2.3.14「朱批经页版」，支持 Android 7.0（API 24）及以上。** [本版更新说明](docs/简易-2.3.14-更新说明.md) · [English](#english)

**[直接下载 Android 安装包（APK）](https://github.com/chushangweia-commits/jian-yi/releases/download/v2.3.14/jianyi-2.3.14.apk)** · [发布说明与校验信息](https://github.com/chushangweia-commits/jian-yi/releases/tag/v2.3.14)

![简易 2.3.14 的首页、起卦、五行相克、六十四卦和八字大运五个界面](docs/简易-2.3.14-界面预览.png)

## 可以用来学什么

| 想学的内容 | 在应用里可以怎样练 |
| --- | --- |
| 八卦与五行入门 | 在「学堂」从阴阳爻认起，辨别上卦、下卦和六个爻位。在五行图上切换相生、相克，沿箭头看木生火、木克土的方向。 |
| 六十四卦与经典阅读 | 在「读易」按上下卦、卦名或卦序找卦。先读卦辞看全卦，再从初爻往上逐条读爻辞，对照《彖》《象》和白话解析。原典书架还收有《说卦》《系辞》和《梅花易数》等材料。 |
| 梅花易数 | 用时间、两数、三数、测字或手动录入起卦，查看本卦、互卦、变卦和体用关系。21 节入门课各有一道课后题，另有 24 个自编教学案例和 20 则古籍案例，可对照题目复算。 |
| 六爻纳甲 | 模拟投钱或手动从下往上录入六爻。通过 9 个课程单元练习认动静、找卦宫、排六亲、定世应，再用静卦和多动爻案例核对自己的读盘顺序。 |
| 大衍筮法 | 跟着四十九策的演示，看三变如何得到一爻、十八变如何得到一卦。完成后可回看每一变的记录，找出动爻，再读对应爻辞。 |
| 八字与大运 | 从出生时间排出四柱，对照日主、月令、十神和藏干。沿时间轴选择一步大运，查看它的交运时间和排盘依据。已有四柱也可以手动录入，研读原局。 |

## 第一次打开，试着读懂「泰」和「否」

1. 打开底部的「读易」，上卦选**坤**，下卦选**乾**，打开第 11 卦「地天泰」。先看卦图，确认下方三爻为阳，再读《象》里的「天地交，泰」。
2. 把位置对调，上卦选**乾**，下卦选**坤**，打开第 12 卦「天地否」。对读「天地不交，否」一句，观察同样的乾、坤放在不同位置，经文如何描述它们的关系。
3. 想接着动手，可以到「学堂」打开梅花案例「观梅占」，先自己推上卦、下卦和动爻，再对照例解。把案例存进「卦例本」，写下哪一步与自己的推算不同，日后可以回来补记。

## 记录、备份与可选 AI

卦例本把当时的问题、排盘、个人分析和后续观察放在同一条记录里。你可以收藏案例，也可以导出 JSON 备份，再导入恢复。备份为明文文件，可能包含出生资料和 AI 对话，适合当作个人笔记保管。

读经、学堂练习、排盘和保存记录都可以离线使用。想问某个动爻怎样理解，或想围绕选中的某一步大运追问，可以自行配置 DeepSeek API Key。主动提交提问时，问题和相关卦盘或命盘资料会发送给 DeepSeek。个人 Key 在设备上加密保存，加密密钥由 Android Keystore 管理，导出的备份不含个人 Key。

## 开发与校验

项目采用原生 Java，应用 ID 为 `app.jianyi.yixue`，版本码为 `32`。首页入口是 `src/JianYiActivity.java` 和 `src/JianYiHome.java`。学习资料在 `assets/`，界面预览和交互原型在 `docs/`。

构建需要 Python 3.9+、JDK 21、Android SDK Platform 35，以及包含 AAPT2 和 D8 的 SDK Build-Tools。将 `JAVA_HOME` 指向 JDK，将 `ANDROID_HOME` 指向 Android SDK，然后在项目根目录运行以下命令。

```sh
python3 test.py
python3 build.py
```

`test.py` 运行 8 项离线回归，涵盖课程与排盘、卦例、八字、大运及备份等。构建脚本会重建 `build/` 并生成 `build/jianyi-fresh-unsigned.apk`。覆盖安装已有应用需使用原发布密钥签名。可用仓库中的 SHA-256 清单核对源码文件，用随附的发布校验记录核对 2.3.14 签名 APK 的摘要和签名证书指纹。[构建依赖](deps/README.md) · [源码校验清单](SHA256SUMS) · [签名 APK 校验记录](release/简易-2.3.14-朱批经页版.apk.verification.json)

## 许可与署名

版权所有 © 2026 浙江光米文化科技有限公司。项目以非商业学习许可提供源码，供个人学习、阅读和研究。商业部署、收费服务、再分发和课程集成等用途须依项目许可取得书面授权。古籍转录、现代解析和第三方组件各自适用随附的来源与许可说明。[项目许可](LICENSE-NONCOMMERCIAL.md) · [古籍转录署名](assets/CLASSICS-LICENSE.txt) · [融合资料说明](assets/INTEGRATION-CONTENT-NOTICE.txt)

## English

**Jian Yi** is an offline-first Android app for reading the *I Ching* and practising traditional Chinese methods of working with hexagrams. Select an upper and a lower trigram to find one of the 64 hexagrams, then read the judgment, individual lines and commentaries in Chinese. A simple first exercise is to swap Earth and Heaven and compare hexagrams 11 (*Tai*) and 12 (*Pi*).

The app includes 21 Plum Blossom Numerology lessons, worked examples, a nine-unit Six Lines course, a step-by-step yarrow-stalk simulation, and a Four Pillars chart with a luck-cycle timeline. Keep your workings and later observations together in a local notebook. Reading, calculations and notes work offline. Optional DeepSeek questions use a personal API key and send the question and relevant chart context to the provider.

Version 2.3.14 supports Android 7.0 and later. [Download the signed Android APK](https://github.com/chushangweia-commits/jian-yi/releases/download/v2.3.14/jianyi-2.3.14.apk).

To run the eight JVM checks and build an unsigned APK, use the commands above with JDK 21 and Android SDK Platform 35. The source is available under the project's non-commercial learning license. Bundled texts and libraries retain their respective terms. [Project license](LICENSE-NONCOMMERCIAL.md)
