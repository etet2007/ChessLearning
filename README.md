# 棋步练习 · ChessLearning

面向已掌握基本规则的国际象棋学习者，练习看清威胁、少送棋子、发现战术和收尾残局。Android 手机和平板均可使用，练习进度保存在设备上。

[项目主页](https://etet2007.github.io/ChessLearning/) · [下载 Android APK](https://github.com/etet2007/ChessLearning/releases/download/v0.1.7/chess-learning-v0.1.7-stockfish19-debug.apk) · [版本与校验文件](https://github.com/etet2007/ChessLearning/releases/tag/v0.1.7)

## 安装

v0.1.7 支持 Android 8.0 及以上，提供 arm64-v8a 与 x86_64 通用调试 APK，约 163 MiB。下载后打开 APK，按系统提示允许当前来源安装。已连接设备时也可使用 ADB。

```sh
adb install -r chess-learning-v0.1.7-stockfish19-debug.apk
```

## 内容

- 6 道诊断题和每天一组 6 道混合题。题库包含 78 个原创局面，覆盖落子安全、应对威胁、双攻、牵制、串击、闪击、开局与一步将杀。
- 8 个练习主题的知识卡、逐步棋盘示例和练习。答题过程中可以查看分步提示，错题可再练。
- 「开局与实战思考」含 29 课摘要、63 道原创自检和 5 组逐步棋盘示范。
- 后王将杀、车王将杀、王兵升变三个基础残局。
- 离线 Stockfish 19 人机对战，支持选边、调难度、悔棋、回看和继续上次对局。分析提供建议走法、评分及胜和负估计。

## 从源码构建

工程使用 Kotlin、Jetpack Compose 和 Chesslib。准备 JDK 17 及 Android SDK 35。Release 的完整源码包内含两个 ABI 的预编译引擎，解包即可使用。直接克隆仓库时，先按引擎构建说明生成二进制，或从完整源码包复制 `app/src/main/jniLibs/`。然后用 Android Studio 打开，或配置 `ANDROID_HOME` 后运行：

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

APK 输出为 `app/build/outputs/apk/debug/app-debug.apk`。Android 仪器测试可在已连接设备或模拟器上运行 `./gradlew connectedDebugAndroidTest`。

完整源码包包含两种 ABI 的引擎二进制、对应源码和 NNUE。引擎重建步骤见 [Stockfish 构建与来源](third_party/README.md)，模拟器覆盖范围见 [v0.1.7 验证记录](docs/stockfish19-validation.md)。

## 来源与许可

- Stockfish 19 按 GPLv3 或后续版本提供，许可和作者名单见 [Copying.txt](third_party/stockfish/Copying.txt) 和 [AUTHORS](third_party/stockfish/AUTHORS)。[版本发布页](https://github.com/etet2007/ChessLearning/releases/tag/v0.1.7) 同时提供 APK 和对应源码。
- Chesslib 使用 Apache 2.0。其余第三方依赖的许可和声明见 [应用内许可文件](app/src/main/assets/licenses)。
- 「开局与实战思考」的课程摘要在章节详情标示来源，自检、棋盘示范和练习为原创补充。
