# Stage 2 基础能力验证结果

- 日期：2026-12-01（UTC+8）。
- 同步的远端 `main`：`9e913ee03b1857f7f4a37a66350efed68672908b`。正式 App 使用该基线构建。两个实验 APK 使用修复提交 `55f87cf00eca4bfcec4fd1be574a51a5708dde77`，该提交仅改实验包横幅和构建产物忽略规则。
- Mac mini arm64 / macOS 27.2.1；Corretto 17.0.21.1；Python 3.9.6；Gradle 8.7 / AGP 8.6.0；Android SDK 34 / Build Tools 34.0.0 / Platform Tools 37.0.3（ADB 1.0.41）。
- Sony BRAVIA 4K GB（KD-55X7000D），Android 9 / API 28，系统集成 ABI 为 `armeabi-v7a,armeabi`，逻辑显示 1920×1080，System WebView 为 `com.google.android.webview` 66.0.3359.158。ADB 从 Mac mini 连接到一台已授权设备。

## A–D 环境、构建、数据源与 X5 预检

| 任务 | 状态 | 执行命令和证据 | 实际现象与结论 |
|---|---|---|---|
| A 环境 | **PASS** | `git pull --ff-only origin main`、`java -version`、`python3 --version`、`bash gradlew --version` 及两次 `projects` 均退出 0 | 快进到交接 SHA，起始工作区干净。默认只包含 `:ukoo`，设置 `-PengineProbe=true` 后同时包含 `:engineprobe`。 |
| B 正式 App | **PASS** | `:ukoo:testDebugUnitTest :ukoo:assembleDebug :ukoo:lintDebug` 退出 0，47 个任务实际执行 | JUnit 26 项通过（含 4 项 MetadataSearchTest），0 失败、0 错误、0 跳过。Lint 0 错误、22 警告。 |
| B System Probe | **FAIL → PASS** | `:engineprobe:testSystemDebugUnitTest :engineprobe:assembleSystemDebug :engineprobe:lintSystemDebug` 首次退出 1，修复后退出 0，47 个任务实际执行 | 共享 Manifest 缺少 TV 横幅，Lint 报 `MissingTvBanner`。补齐 320×180 实验横幅后，ProbePolicyTest 2 项通过，0 失败、0 错误、0 跳过。Lint 0 错误、11 警告。 |
| B X5 Probe | **FAIL → PASS** | `:engineprobe:verifyTbsJar` 两次退出 0。`:engineprobe:testX5DebugUnitTest :engineprobe:assembleX5Debug :engineprobe:lintX5Debug` 首次退出 1，修复后退出 0，48 个任务实际执行 | Android 编译器接受遗留 JAR 的 TBS API 引用。Lint 首次因同一横幅问题失败。修复后 ProbePolicyTest 2 项通过，0 失败、0 错误、0 跳过。Lint 0 错误、11 警告。 |
| C Python fixture | **PASS** | `python3 tools/check-foundations.py --self-test` 退出 0 | 10 项断言通过。 |
| C 360 真实搜索 | **FAIL**（样例无可用链接） | `python3 tools/check-foundations.py --search` 退出 1 | 固定样例「三体」返回 HTTP 200，`rows=8`、`valid_youku=0`、`status=EMPTY`。按脚本读取到行数组，未取得符合现有规则的优酷链接；该样例无法支撑正式 App 实际搜索。未保存响应原文，也未复试其他样例。 |
| C 分类目录 | **BLOCKED**（历史） | 0.6.1 六类 HTTP 403；0.6.2 真机六类无卡片 | 依交接要求本轮不执行 `--catalog`。没有可用目录的新证据。 |
| D X5 二进制来源与运行许可 | **BLOCKED**（初始化） | 本地 Git 历史、JAR 清单、`jarsigner -verify`、腾讯 API 和隐私说明 | 固定哈希一致。旧 JAR 的厂商来源、适用许可及该电视可获得的 32 位内核下载均未得到核实，未进入电视上的 X5 安装或初始化同意步骤。 |

三个构建命令均使用 `--rerun-tasks --stacktrace --console=plain`；两个实验构建均启用 `-PengineProbe=true`。正式 App 的 Lint 警告是闲置资源 12、文本拼接 3、预览构造器 2，以及 API 属性、矢量横幅、固定横屏、WebView JavaScript、版本目录配置各 1。两个实验包各有文本拼接 6，以及固定横屏、WebView JavaScript、迁移规则、应用图标、图标密度目录各 1。实验电视为 API 28；实验包 Manifest 关闭备份，缺少 Android 12+ 迁移规则的 Lint 警告保留。

### APK 与依赖检查

分别运行 `shasum -a 256`、`apksigner verify --verbose --print-certs`、`aapt dump badging/permissions/xmltree`，并检查 APK 中的 DEX 与 ZIP 条目。下列路径相对于 `android/x5`。

| APK | 包名及版本 | 字节数 | SHA-256 |
|---|---|---:|---|
| `ukoo/build/outputs/apk/debug/ukoo-debug.apk` | `com.ukoo.tv` 0.7.0（9） | 206207 | `08a9eaeb8d8ca1c1d298459a4c61add9d917bf4b16aef3294e78fe86fcbcaa79` |
| `engineprobe/build/outputs/apk/system/debug/engineprobe-system-debug.apk` | `com.ukoo.probe.system` 0.1（1） | 51158 | `5d3eb34a3ce8cf6b7e56e51419ab7a511bfdedb56571fc80d3a17b387009c132` |
| `engineprobe/build/outputs/apk/x5/debug/engineprobe-x5-debug.apk` | `com.ukoo.probe.x5` 0.1（1） | 603088 | `87a09ad364c77f110052d2393d0c62ca9197e5430f9b06fd7af77ccb8a2bbfa3` |

三个 APK 的 v2 验签均通过，单一调试证书 SHA-256 为 `76def85afe0e74b0543b7ca943aa16e089ac6947a816d29023f296bba61c213e`，与前次正式 App 一致。三个包均为 min 28 / target 34 / compile 34，只有预期的 Leanback Activity，仅声明 INTERNET，禁止备份和明文，网络安全配置仅使用系统 CA。DEX 与包内容未见旧更新器、LAN 服务或旧 utao 类。正式 App 与 System Probe 无 TBS 类。正式 App 的运行时依赖报告为空，`org.json:json:20240303` 仅在单测配置中，未打进 APK。只有 X5 Probe 包含 TBS 类，三个包均无原生 `.so`。两个实验包都内置同一个合成样片。

### X5 预检依据

继承 JAR 在仓库中的最早记录是 `3e5be197eea43ad548336f4af92a397fcc611ced`。Git blob 为 `465ea1be808f34ce2e77aff90794840003b904b3`，文件 SHA-256 为 `d70f1544400885a889d8901cbd4d82538a93c6213ef3103d8a75e72fc29a121f`。JAR 无签名，文件名标记 44286，内部清单标记 `MQQ-44281-2-g0c4d4cd`，时间戳为 2023-02-10。未取得能核对该文件的厂商签名、哈希或该确切构建的维护状态、授权条款与 ARM 32 位内核分发证明。仓库 GPL 文件无法证明第三方二进制的授权。

腾讯官方 API 说明初始化可下载和预初始化内核，应用的 Wi-Fi 限制和隐私参数不能证明旧 SDK 的实际行为。官方隐私规则检索摘要确认网页引擎涉及终端个人信息处理。电视只报告 32 位 ARM ABI，APK 内无原生内核，因此无法从构建验证下载端提供兼容版本。阶段门槛未通过，未安装 X5 Probe，未运行初始化或已加载判定。 [腾讯文档中心](https://x5.tencent.com/docs.html) [QbSdk API](https://x5.tencent.com/docs/tbsapi/reference/com/tencent/smtt/sdk/QbSdk.html) [X5 网页引擎隐私规则](https://rule.tencent.com/rule/preview/1c4e2b4b-d0f6-4a75-a5c6-1cfce00a390d)

## E 真机开发者验证

仅安装通过检查的 System Probe，使用 ADB 控制并核对可访问性树和合成样片截图。正式 App 保持原有 0.6.2（8）。没有使用模拟器，也没有输入账号或执行完整用户验收。

| ID | System WebView | X5 |
|---|---|---|
| E01 启动与初始化 | **PASS**。安装命令返回 Success，安装前确认实验包不存在，Activity 启动返回 `Status: ok`。原生状态显示 `SYSTEM / 66.0.3359.158 / Android 28`，与 `dumpsys webviewupdate` 一致。 | **BLOCKED**。Task D 门槛未通过，未安装及初始化。无 `X5_CONFIRMED`、回调、extension 或 core 版本证据。 |
| E02 本地 HTML | **PASS**。`JS OK`，视口 928×429 CSS px，H.264 advertised 为 `probably`，MSE API 为 true、EME API 为 false。后续公开 HTTPS 首页诊断显示 EME API 为 true，仅记录 API 可见性。 | **NOT RUN**。 |
| E03 本地视频 | **PASS**。用 ADB 点击本地播放控件。诊断显示可见视频 1、解码 160×90。电视截图可见完整边框及红、绿、蓝、黄四个角标，样片无裁切。仅测试 2 秒无声的合成 H.264 样片。 | **NOT RUN**。 |
| E04 方向键与 OK | **PASS**。使用 ADB 方向键聚焦本地 HTML 控件并发送 OK，后续可访问性树确认焦点在 `OK event received`。返回行为见 E08。 | **NOT RUN**。 |
| E05 优酷公开首页 | **PASS**（本次页面样本）。可访问性树显示优酷及电视剧、电影、综艺、动漫导航。顶层未见 HTTP/TLS 错误状态，诊断未见验证提示。本次未确认首页视频播放。 | **NOT RUN**。 |
| E06 固定公开搜索 | **BLOCKED**。初次可见优酷、搜索关键词「三体」及分类文字，未确认实际结果。稍后为检查结果再打开同一个固定样例，页面命中验证或拒绝标记，随即停止。未保留提示原文，未确认 HTTP 状态或具体错误码。 | **NOT RUN**。 |
| E07 公开账号入口 | **FAIL**（公开入口未确认）。在发现搜索阻塞之前打开账号页，出现优酷导航，但可访问性树未发现可识别的登录或账号入口，也未见验证标记。没有继续交互。 | **NOT RUN**。 |
| E08 退出与清理 | **PASS**。Back 后实验 Activity 离开前台，停止实验进程并确认退出，卸载本轮安装包返回 Success。复查两个实验包均不存在、正式 App 仍为 0.6.2（8）。关闭本轮临时 ADB 服务。 | **NOT RUN**（未安装）；已确认 X5 包不存在。 |

一次 ADB 截图超时，另有间歇性可访问性树失败。恢复专用 ADB 连接后成功读到焦点状态并取得样片截图。没有采集账号、二维码、Cookie、设备序列号、完整认证或媒体地址，未提交截图或 APK。

## 技术路线结论

1. 继续保留正式 App 的 System WebView。真机证实它能解码和完整显示本地 H.264 样片，本次也能渲染优酷首页。老款 WebView 的优酷搜索、账号入口和服务视频能力仍待证实。
2. 暂停遗留 X5 的真机路线。只有具备可信的 SDK 来源、可审查的使用条件及支持该 ABI 的内核交付，才有依据另行评估。两种内核的实际解码和网页兼容性没有可比数据。
3. 保留独立的数据源阻塞。360 固定样例没有可用优酷链接，历史目录拒绝仍成立。下一步先确认可用且允许使用的搜索与目录来源，再规划正式 App 播放和账号验证。登录、会话及 VIP 本轮均为 **NOT RUN**。
