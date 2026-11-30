# Ukoo TV Phase 1 / Phase 2 测试报告

- 日期：2026-11-30（UTC+8）
- 测试源码：`763d11086e03f46ba16f2cbd7bff25d34eebc3a8`，分支 `main`
- 初始基线：`394f61d92976de369680caeda3de8fe2278b0b04`
- Gate E 与 Gate B：**PASS**。Android 9 索尼电视基础功能已验证，详细功能验收安排在 TV UI 更新后。

## ENV-SETUP

在 [AGENTS.md](../AGENTS.md) 记录的 Mac mini 和现有仓库执行。初始工作树干净，`git pull --ff-only` 退出 0，已与远端同步。

| 项目 | 实测版本或结果 |
|---|---|
| 主机 | Mac mini，macOS 27.2.1（26B131），arm64 |
| JDK | Amazon Corretto 17.0.21.1+2-LTS |
| Android SDK 命令行工具 | sdkmanager 22.0 |
| Android SDK Platform | Android 34，修订版 3 |
| Build Tools | 34.0.0 |
| Platform Tools / ADB | 37.0.3-16887417 / 1.0.41 |
| Gradle Wrapper / AGP | 8.7 / 8.6.0 |
| `bash gradlew --version` | 退出 0，报告 Gradle 8.7 和 JDK 17 |
| `bash gradlew projects --console=plain` | 退出 0，根项目 `UkooTV` 只有 `:ukoo` |

官方 Gradle 分发链接实际发生读取超时。将备用渠道的 8.7 压缩包按官方 SHA-256 核对后写入 Wrapper 缓存。首次 Gradle 依赖解析和 Lint 下载也出现长时间停滞。使用 Maven Central 元数据核对 Kotlin 和 Groovy 制品后补齐本机缓存，重跑通过。项目的 Wrapper、仓库配置和依赖版本保持原配置。[Gradle 8.7 官方 SHA-256](https://services.gradle.org/distributions/gradle-8.7-bin.zip.sha256)

SDK 安装仅接受所需包的许可证，`sdkmanager --list_installed` 已核对。AGP 8.6.0 在首次配置时报告 SDK 元数据 XML v3/v4 版本差异，Java 编译报告 `MainActivity` 使用已弃用 API。最终构建和 Lint 均正常退出。未安装模拟器。

## BUILD

命令均在 `android/x5` 执行。基线构建和单元测试退出 0。针对 Lint 发现的备份配置缺口完成修复后，重新执行以下命令。

| 命令 | 退出状态 | 结果 |
|---|---:|---|
| `bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug --rerun-tasks --stacktrace --console=plain` | 0 | 37 项任务实际执行，生成 APK |
| `bash gradlew :ukoo:lintDebug --console=plain` | 0 | 0 个错误，5 个警告 |
| `aapt dump badging`、`aapt dump permissions`、`aapt dump xmltree` | 0 | 核对包信息、权限和打包后的 XML |
| `apksigner verify --verbose --print-certs`、`shasum -a 256` | 0 | 验证 APK v2 签名并计算 SHA-256 |

JUnit 报告为 `android/x5/ukoo/build/reports/tests/testDebugUnitTest/index.html`，按实际生成的 JUnit XML 汇总如下。

| 测试类 | 总数 | 通过 | 失败 | 错误 | 跳过 |
|---|---:|---:|---:|---:|---:|
| `NavigationPolicyTest` | 2 | 2 | 0 | 0 | 0 |
| `Phase2PolicyTest` | 2 | 2 | 0 | 0 | 0 |
| **合计** | **4** | **4** | **0** | **0** | **0** |

### Lint 分诊

- `DataExtractionRules` 已修复。Android 12+ 的部分设备可能在 `allowBackup=false` 时仍执行设备迁移。提交 `763d110` 明确排除了云备份和设备迁移中的应用存储域，也为旧版 Android 设置 `fullBackupContent=false`。编译产物中已确认这些属性及规则。设备实际迁移行为未验证。[Android 12 备份与迁移变更](https://developer.android.com/about/versions/12/behavior-changes-12#backup-restore)
- `UnusedAttribute` 对应 API 33+ 的返回键回调标志。API 28–32 会忽略该属性，索尼遥控器 Back 行为仍由 T03 实测。
- `VectorRaster` 对应 320×180 dp 的 TV 横幅。需要在目标电视 launcher 中确认呈现。
- `DiscouragedApi` 对应固定横屏，符合当前 TV 产品要求。
- `SetJavaScriptEnabled` 对应优酷网页和官方播放器的脚本需求。源代码中保留 HTTPS 顶层导航策略、TLS 错误拒绝和禁止原生 JS 桥接。运行时页面行为见 T02。
- `SetTextI18n` 对应状态提示拼接，后续可由本地化工作处理。

### APK 核对

| 项目 | 值 |
|---|---|
| 路径（相对仓库根目录） | `android/x5/ukoo/build/outputs/apk/debug/ukoo-debug.apk` |
| 大小 | 49,111 字节 |
| APK SHA-256 | `ed04dcdfcb3d1853303ceede573d1d488b9235d1264beec9f44b504cc74f1429` |
| 签名 | APK Signature Scheme v2，单个 RSA 2048 位调试签名 |
| 签名 DN | `C=US, O=Android, CN=Android Debug` |
| 签名证书 SHA-256 | `76def85afe0e74b0543b7ca943aa16e089ac6947a816d29023f296bba61c213e` |
| 应用 ID / 版本 | `com.ukoo.tv` / `0.2.0`（versionCode 2） |
| SDK | min 28，compile 34，target 34 |
| TV 入口 | `MainActivity` 横屏，`LEANBACK_LAUNCHER`，触屏可选，APK 内有 TV 横幅 |
| 权限 | 仅 `android.permission.INTERNET` |
| 明文 / 备份 | `usesCleartextTraffic=false`，系统 CA 信任；`allowBackup=false`，旧版全量备份关闭，Android 12+ 两组存储排除规则均已打包 |
| 旧组件 | 已检查合并 Manifest、两个 DEX 和 ZIP 条目，未发现 X5、旧更新器、启动广播接收器或 LAN 服务 |

合并 Manifest 位于 `android/x5/ukoo/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`。Lint HTML 位于 `android/x5/ukoo/build/reports/lint-results-debug.html`。

## TEST — Sony 真机

| 项目 | 实测值 |
|---|---|
| 制造商及系统型号 | Sony，BRAVIA 4K GB |
| 零售型号 / 固件地区 | `KD-55X7000D`，索尼中国大陆固件（`CNA`），由电视内置系统信息确认 |
| 系统 | Android 8.0.0，API 26，构建 665201，Sony `PKG6.6520.0252CNA` |
| 安全补丁级别 | 2019-05-01 |
| WebView 提供方 | `com.google.android.webview` 61.0.3163.98 |
| ADB | Mac mini 经局域网连接，电视端确认授权 |

从 Mac mini 验证电视调试端口可达。默认后台 ADB 服务返回 `No route to host`，在 SSH 会话中以 `adb -P 5038 nodaemon server` 启动仅供本机使用的前台 ADB 服务后，连接成功。电视端确认授权后，用 `adb -P 5038 -s <SERIAL> shell getprop` 和 `dumpsys webviewupdate` 核对系统及 WebView。

已核对待安装 APK 的 SHA-256。从 `android/x5` 执行 `adb -P 5038 -s <SERIAL> install -r ukoo/build/outputs/apk/debug/ukoo-debug.apk`，退出 1。Android 包管理器报 `INSTALL_FAILED_OLDER_SDK: Requires newer sdk version #28 (current version is #26)`。安装后查询 `pm list packages com.ukoo.tv` 没有返回应用条目。测试连接已断开。

| ID | 结果 | 观察与复验步骤 |
|---|---|---|
| T01 | **FAIL** | 已执行标准 ADB 安装，API 26 的系统拒绝最低 API 28 的 APK。使用升级至 API 28+ 的同一电视或另一台符合要求的索尼电视重试，核对 TV launcher 图标、横屏启动及崩溃情况。 |
| T02 | **BLOCKED** | T01 未通过。安装后打开首页，确认官方 HTTPS 页面和 TLS 错误处理。 |
| T03 | **BLOCKED** | T01 未通过。用遥控器核对方向键、确认、光标、Back、重试。 |
| T04 | **BLOCKED** | T01 未通过。登录前选一条官方免费视频，核对音画、暂停、进度、全屏和返回。 |
| T05 | **BLOCKED** | T01–T04 待通过。由所有者在官方页面登录，按页面提示操作。 |
| T06 | **BLOCKED** | 等待官方登录。退出、重开并在重启后检查会话。 |
| T07 | **BLOCKED** | 等待官方登录和设备授权结果。用一条确认已获授权的 VIP 内容验证。 |
| T08 | **BLOCKED** | 等待可播放内容。检查官方清晰度菜单和能观察到的解码尺寸。 |
| T09 | **BLOCKED** | 等待设备安装。测试断网错误、恢复网络与重试。 |
| T10 | **BLOCKED** | 等待可播放内容。连续播放 30–60 分钟并记录卡顿、崩溃、内存。 |
| T11 | **BLOCKED** | 等待官方登录。所有者同意后验证清除本地登录及重新登录。 |
| T12 | **BLOCKED** | 等待官方登录流程。仅在确有需要且所有者同意时验证兼容模式和进程重启后的默认状态。 |

- **官方免费视频**：未执行，T04 阻塞。
- **官方登录**：未执行，T05 阻塞。
- **会话持久化**：未执行，T06 阻塞。
- **已授权 VIP 播放**：未执行，T07 阻塞。账号和设备的授权状态待验证。

**本机结论：** 环境、构建和静态检查通过。这台 Android 8 电视的安装及后续验证阻塞。未执行模拟器测试。

### 官方固件复验准备

Mac mini 下载的 `PKG6.7220` 国行固件 ZIP 大小与索尼公布的 1,399,717,895 字节一致，压缩包完整性检查通过。FAT32 / MBR U 盘按照该型号的官方目录布局准备。电视成功挂载 U 盘，并完整读取 1,399,480,202 字节的 `.pkg`。电视端 SHA-256 与下载原件一致（`4d86927115c7b613d32232bab327dcf11f5fed63c58bc98602853ff84bea59e2`）。清理 macOS 自动生成的附属文件后，固件目录内仅有官方 `.pkg`。换口、恢复官方目录并重新插入后，所有者仍未看到升级提示。所有者也报告在官方「系统软件更新」菜单选择在线更新后未见响应。

日志有 USB 挂载及 `MEDIA_MOUNTED` 记录，随后记录 `com.sony.dtv.systemupdate/.service.OtbAgentService` 无法启动，包管理器查询也未能解析该服务。该记录尚不足以判定 USB 更新未触发的根因。复核系统仍为 Android 8.0.0 / API 26 / 构建 665201，APK 安装阻塞依旧。随后在所有者手头已升级到 Android 9 的同款电视上复验，结果见下文。[索尼中国固件说明](https://service.sony.com.cn/content/casch/download/firm/00000026.html)

### Android 9 同款索尼复验

所有者提供另一台同批购入的索尼电视用于复验。该机 ADB 系统型号为 `BRAVIA 4K GB`，产品标识 `BRAVIA_ATV2_CN`，系统默认语言地区 `zh-CN`。经 ADB 确认 Android 9 / API 28 / 构建 672201，安全补丁 2022-01-05。当前有效 WebView 为 `com.google.android.webview` 66.0.3359.158。

安装前核对 APK SHA-256 与 Gate B 一致。`adb install -r` 成功，`cmd package resolve-activity` 解析到 `com.ukoo.tv/.MainActivity` 的 Leanback 入口。以该入口启动后 `am start -W` 返回 `Status: ok`，活动进入 resumed 状态。随后读取包管理器确认实际安装版本为 0.2.0（versionCode 2），应用拥有 INTERNET 权限，系统 crash 缓冲区中未见该应用条目。

| ID | 结果 | Android 9 设备实测 |
|---|---|---|
| T01 | **PASS** | 安装成功，经 Leanback 启动 Intent 打开应用。进程及前台 Activity 正常。 |
| T02 | **PASS**（首页） / **NOT RUN**（无效证书） | 官方优酷首页在 WebView 中显示，状态为「页面已加载」，可访问性树可见优酷品牌。已验证仓库导航策略单测，真机未主动制造无效证书。 |
| T03 | **PASS** | ADB 验证工具条方向键、确认键、进入鼠标模式、Back 及重试。所有者用电视操作官方页面并打开免费视频，确认基本遥控交互可用。 |
| T04 | **PASS** | 所有者在登录前确认一条官方免费视频可播放，画面、声音、暂停、进度操作、全屏和返回均正常。未记录片名或播放 URL。 |
| T05 | **BLOCKED** | 所有者报告当前电视 UI 中没有找到扫码登录入口。扫码是否由优酷官方页面在该设备提供仍待核对，未验证登录成功。 |
| T06 | **NOT RUN** | 等待登录通过后验证退出重开及重启后的会话。 |
| T07 | **NOT RUN** | 等待登录通过后验证明确获授权的 VIP 内容。 |
| T08–T12 | **NOT RUN** | 清晰度和诊断、断网恢复、长时间播放、清除登录及登录兼容模式留待 UI 更新后的真机复验。 |

### 本轮结论与复验安排

所有者确认基础功能达到本轮验证目标，并反馈当前体验与网页端优酷差别不大。先完成电视端 UI 更新，再在索尼真机上复验安装、遥控器导航和免费播放，并补测无效证书、官方扫码登录、会话保留、已授权 VIP 播放及 T08–T12。扫码登录仍为 T05 阻塞项，完整 Phase 2 验收待复验。本次交接记录 UI 更新的测试顺序，UI 开发另行开展。

## 未解决问题与下一阶段建议

1. 索尼中国的 `PKG6.7220.****CNA` 升级名单已确认包含 `KD-55X7000D`。所有者提供的同批购入参考电视画面显示 Android 9、内部构建 672201。按官方 USB 流程升级待测电视后，重新读取其 API 和 WebView 再从 T01 复验。[索尼中国 KD-55X7000D 固件升级](https://service.sony.com.cn/content/casch/download/firm/00000026.html)
2. 后续真机复验使用已验证基础功能的 Android 9 索尼电视，其 WebView 为 66.0.3359.158。原 Android 8 电视的安装及固件更新问题按上文记录。
3. UI 更新后，按 [设计文档](design-doc.md#qr-sign-in-acceptance-on-sony-tv) 和 [交接清单](next-step.md#4-test--sony-real-device-installation) 复验。T05 通过后检查会话持久化和已授权 VIP 内容。完成测试后，在电视上关闭 ADB 调试。
