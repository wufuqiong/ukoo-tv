# Ukoo TV 开发说明

- 在 Mac mini（`192.168.71.144`，SSH 用户 `four`）上开发、构建和运行测试。仓库位于 `/Users/four/Workspace/Tools/ukoo-tv`，工作分支为 `main`。
- 接手时读完 `docs/next-step.md`、`docs/design-doc.md`、`docs/phase-1-build.md` 和 `docs/phase-2-device-test.md`。按 ENV-SETUP、BUILD、TEST 的顺序执行，实际结果记录在 `docs/test-report.md`。
- 从 `android/x5` 运行 Gradle Wrapper，构建模块为 `:ukoo`。使用 JDK 17、Android SDK Platform 34、Build Tools 34.0.0 和 Platform Tools。在该机设置 `JAVA_HOME=$HOME/Library/Java/JavaVirtualMachines/amazon-corretto-17.jdk/Contents/Home`、`ANDROID_HOME=$HOME/Library/Android/sdk`，并把 `$JAVA_HOME/bin`、`$ANDROID_HOME/platform-tools` 和 `$ANDROID_HOME/cmdline-tools/latest/bin` 加入 `PATH`。
- 只在索尼 Android TV / Google TV 真机上做设备验收。APK 通过构建及安全基线检查后再安装。由电视所有者操作官方账号登录。可播放内容由优酷根据实际账号和设备授权。
- 以构建或实测结果为依据做最小修复。Android 9 索尼电视已验证基础播放。与所有者单独确认 TV UI 更新范围，更新后再按 `docs/next-step.md` 补测。不要提交 APK、本地 SDK 配置、签名密钥或含敏感信息的日志。

- 所有者要求电视 UI 优化完成后统一真机测试；当前 UI 版本 0.7.2，见 docs/native-tv-ui.md。不要要求逐个小版本安装测试。保留原系统 WebView 播放和安全边界。

- 0.6.1 Final Review 已完成，先阅读 docs/final-review.md；下一步在既有 Mac mini 上执行完整 Gradle 单测、APK 编译、Lint、APK 安全检查和统一真机验收。只修复实测或构建发现的问题，不提前扩展功能。36 项独立 Java 断言和 6 项 JS guard 场景通过，不代表 Android 构建通过。

- 最新 0.6.2 根据 0.6.1 真机反馈修复；先读 docs/device-fixes-0.6.2.md 和 docs/test-report.md 最新章节。按该文档执行针对性复测，不重做已失败的仅宽视口方案，不绕过优酷验证。实际代码与设备结果分开记录。

- 0.7.0 起暂停面向所有者的完整真机验收。先读 docs/upstream-parity-review.md；解决目录、搜索、官方登录和基础播放器的可用性门槛，再进入统一验收。构建/离线逻辑测试可先执行，不能用测试通过或菜单存在代替真实功能可用。不得绕过服务拒绝、验证或会员权限。

- Stage 2: docs/foundation-stage2.md describes optional isolated :engineprobe system/X5 diagnostics and public-data preflight. Production remains 0.7.0; do not add the experimental SDK to :ukoo or install probes without preflight/review and permission. No new owner-led acceptance until actual foundation gates pass.

- 当前 Codex 执行入口：[docs/codex-stage2-handoff.md](docs/codex-stage2-handoff.md)。先完成 Mac mini 编译、离线/网络预检；真机只执行通过安全门槛且经许可的独立诊断实验。结果写入 docs/foundation-stage2-results.md，并追加 docs/test-report.md；不做完整用户验收，不修改正式应用数据。

- 当前 0.7.1 基础修复和 Codex 执行任务：[docs/foundation-stage3-handoff.md](docs/foundation-stage3-handoff.md)。以 Stage 2 实测为依据，保留系统 WebView，暂停遗留 X5，停止自动请求拒绝目录。只执行本文件规定的开发者级验证，结果写 docs/foundation-stage3-results.md；未通过 P0 不进行完整用户验收。

- 最新优先任务 0.7.2：[docs/foundation-stage4-handoff.md](docs/foundation-stage4-handoff.md)。基于 Stage 3 真实裁切测量，自动适屏/沉浸播放/基本控制及手动影视链接保存；停止重复数据源试验，保留官方服务阻塞。Codex 仅执行 G01–G08 开发者验证，结果写 foundation-stage4-results.md。不要启动全量用户验收。
