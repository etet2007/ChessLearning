# Stockfish 19 升级计划

按用户已授权的升级请求直接执行，保留当前工程的课程及 bestmove / 3 秒分析改动。

1. 在 GameUiTest 的真实引擎测试中校验 UCI 身份 `id name Stockfish 19`，先在旧包观察失败。
2. 用官方 `sf_19` tag 的原始源码替换 third_party/stockfish，下载并校验官方 NNUE；用现有 NDK 脚本重建 arm64-v8a / x86_64 两个二进制。
3. 同步 GameScreen、README、third_party/README 和许可证 / AUTHORS 信息；APP 更新为 0.1.7（versionCode 8），保持接口与搜索参数。
4. 验证完整单元测试、Lint、APK 构建、16 KB ELF 对齐、APK 签名；在指定 Android 14 模拟器验证身份、WDL、一步杀、取消、提示和重开。交付新版 APK、对应源码及 SHA-256，记录未覆盖设备。

关注：新网络 Android 启动耗时及 12 秒 watchdog、UCI score/WDL 兼容、最终 bestmove 一致、低难度选项、两个 ABI 构建。
