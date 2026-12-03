# Stockfish 19 升级验证

日期：2026-10-10。APP 0.1.7 / versionCode 8。

## 变更

- 官方 sf_19 tag 原始源码及配套 nn-1a298aa575a0.nnue；来源与完整 SHA-256 见 third_party/README.md。
- 重编译 arm64-v8a 与 x86_64，NDK r28 / Android API 26 / 静态 libc++ / PIE / 16 KB LOAD 对齐。未修改上游引擎算法。
- 更新界面版本、许可证 NOTICE、AUTHORS 和说明。
- 保留最终 bestmove 提示，玩家回合 Skill 20 / 3000ms；电脑回合 Skill 0、5、10 / 700ms。

## 验证结果

- `bash scripts/build_stockfish.sh`：两个架构成功；官方 make net 校验成功。
- 新增 UCI 身份断言：旧安装包实际返回 Stockfish 17.1 时失败；新包返回 Stockfish 19 后通过。
- `./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest`：BUILD SUCCESSFUL，55 项单元测试全通过，Lint 0 errors / 12 既有 warnings。
- 指定 Android 14 arm64-v8a 模拟器 ChessContent_API34 / emulator-5554，`adb shell am instrument -w -e class com.chesslearning.GameUiTest com.chesslearning.test/androidx.test.runner.AndroidJUnitRunner`：OK (4 tests)，59.43 秒。覆盖提示 / 落子 / 悔棋 / 回看 / 活动重建 / 返回继续 / 执黑重开 / 故障状态 / 引擎身份 / WDL / 一步将杀 / 取消；move 与分析 bestMove 一致。
- 已查看截图 docs/screenshots/stockfish19/hint.png：e2e4 建议与蓝框一致，评分 +0.35、25 层、WDL 正常。单次样本不作为性能提升结论。
- llvm-readelf 验证两个 ABI 全部 LOAD Align 0x4000。APK apksigner verify 通过，aapt 确认 0.1.7 / versionCode 8 / minSdk 26。
- 独立只读审查未发现集成或许可证阻断；按反馈更新 README 的 APK 大小和安装路径。

## 交付及边界

- dist/chess-learning-v0.1.7-stockfish19-debug.apk，约 163 MiB；对应源码 dist/chess-learning-v0.1.7-stockfish19-source.tar.gz；均附 SHA-256。
- 当前工作区既有课程扩展一起包含在该包，未回退或重写课程逻辑。源码包包括 APP、引擎、NNUE、两个 ABI 二进制和构建脚本。
- 本次验证模拟器，不代表实体设备已更新。x86_64 已编译及 ELF 检查，未运行该 ABI；未验证 Android 8 实机。有限搜索不保证数学最优。
