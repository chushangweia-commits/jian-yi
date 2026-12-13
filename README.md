# 简易 · Jian Yi

在手机上读《周易》，从一幅画认出卦象，跟着《梅花易数》的古例亲手起一次卦。简易是一款离线优先的 Android 学习工具，集经典阅读、图解练习、排盘和卦例笔记于一体。

**[下载简易 2.7.0「观梅问易」正式签名 APK](https://github.com/chushangweia-commits/jian-yi/releases/download/v2.7.0/jianyi-2.7.0.apk)**　·　[版本说明与校验](https://github.com/chushangweia-commits/jian-yi/releases/tag/v2.7.0)　·　[English](#english)

支持 Android 7.0 及以上，安装包约 11.1 MiB。使用本项目同签名旧版的用户可以直接覆盖安装。升级前可在「卦例本 → 备份与恢复」导出重要记录。

| 跟着古例起卦 | 亲手改变一爻 | 对照八卦类象 |
| :---: | :---: | :---: |
| ![首页的观梅占，以两雀争枝为起点](docs/screenshots/2.7.0/home.jpg) | ![泽火革的初爻由阳变阴，变为泽山咸](docs/screenshots/2.7.0/change.jpg) | ![坎卦的类象、五行与后天方位图](docs/screenshots/2.7.0/trigrams.jpg) |

## 第一次打开，先试试「雪夜叩门」

1. 在首页选「夜叩门」，点「听门声」。停顿前后分别响了几声？静音时也可以看声纹。
2. 跟着画面取上卦、下卦，算出动爻。点中对应的一行，观察哪一笔变了，然后比较本卦与变卦的两幅图。
3. 再读「牡丹占」。两例同得天风姤，为什么一例变成巽，一例变成鼎？点右上角的书形图标，可以回到原文核对。

更喜欢从画面入手，可以玩 **64 道看图猜卦**，在「一爻之变」试遍 **384 种单爻变化**，或在「序卦串读」对读前后两卦。遇到陌生的词，打开「易学小辞典」查阅和收藏 32 个图解词条。[查看本版体验指南与取材说明](docs/观梅问易-2.7.0.md)

## 可以用来学什么

| 想学的内容 | 在应用里可以怎样练 |
| --- | --- |
| 八卦与五行入门 | 在「学堂」从阴阳爻认起，辨别上卦、下卦和六个爻位。在五行图上切换相生、相克，沿箭头看木生火、木克土的方向。 |
| 六十四卦与经典阅读 | 在「读易」按上下卦、卦名或卦序找卦。先读卦辞看全卦，再从初爻往上逐条读爻辞，对照《彖》《象》和白话解析。原典书架还收有《说卦》《系辞》和《梅花易数》等材料。 |
| 梅花易数 | 用时间、两数、三数、测字或手动录入起卦，查看本卦、互卦、变卦和体用关系。21 节课程各有一道课后题，另有 24 个自编教学案例和 20 则古籍案例，可对照题目复算。 |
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

项目采用原生 Java，应用 ID 为 `app.jianyi.yixue`，版本码为 `37`。首页入口是 `src/JianYiActivity.java` 和 `src/JianYiHome.java`。学习资料在 `assets/`，界面预览和交互原型在 `docs/`。

构建需要 Python 3.9+、JDK 17 或 21、Android SDK Platform 35，以及包含 AAPT2 和 D8 的 SDK Build-Tools。将 `JAVA_HOME` 指向 JDK，将 `ANDROID_HOME` 指向 Android SDK，然后在项目根目录运行以下命令。

```sh
python3 test.py
python3 build.py
```

`test.py` 运行 13 项离线回归，涵盖课程与排盘、卦例、八字、大运及备份等。构建脚本会重建 `build/` 并生成 `build/jianyi-fresh-unsigned.apk`。覆盖安装已有应用需使用原发布密钥签名。可用仓库中的 SHA-256 清单核对源码文件，用随附的发布校验记录核对 2.7.0 签名 APK 的摘要和签名证书指纹。[构建依赖](deps/README.md) · [源码校验清单](SHA256SUMS) · [签名 APK 校验记录](release/jianyi-2.7.0.apk.verification.json)

## 许可与署名

版权所有 © 2026 浙江光米文化科技有限公司。项目以非商业学习许可提供源码，供个人学习、阅读和研究。商业部署、收费服务、再分发和课程集成等用途须依项目许可取得书面授权。古籍转录、现代解析和第三方组件各自适用随附的来源与许可说明。[项目许可](LICENSE-NONCOMMERCIAL.md) · [古籍转录署名](assets/CLASSICS-LICENSE.txt) · [融合资料说明](assets/INTEGRATION-CONTENT-NOTICE.txt)

## English

**Jian Yi** is an offline-first Android app for reading the *I Ching* and practising traditional Chinese methods of working with hexagrams. Select an upper and a lower trigram to find one of the 64 hexagrams, then read the judgment, individual lines and commentaries in Chinese. A simple first exercise is to swap Earth and Heaven and compare hexagrams 11 (*Tai*) and 12 (*Pi*).

The app includes 21 Plum Blossom Numerology lessons, worked examples, a nine-unit Six Lines course, a step-by-step yarrow-stalk simulation, and a Four Pillars chart with a luck-cycle timeline. Keep your workings and later observations together in a local notebook. Reading, calculations and notes work offline. Optional DeepSeek questions use a personal API key and send the question and relevant chart context to the provider.

Version 2.7.0 adds three interactive stories, 64 illustrated quizzes, a line-by-line hexagram explorer and a searchable glossary. It supports Android 7.0 and later. [Download the signed Android APK](https://github.com/chushangweia-commits/jian-yi/releases/download/v2.7.0/jianyi-2.7.0.apk).

To run the 13 JVM checks and build an unsigned APK, use the commands above with JDK 17 or 21 and Android SDK Platform 35. The source is available under the project's non-commercial learning license. Bundled texts and libraries retain their respective terms. [Project license](LICENSE-NONCOMMERCIAL.md)
