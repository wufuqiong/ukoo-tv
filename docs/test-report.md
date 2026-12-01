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

## 0.6.1 — Final Review 后 Mac mini 构建和 Sony 真机复验

- 日期：2026-11-30 至 2026-12-01（UTC+8）
- 构建和测试源码：`f206aba987ee4b2f7bfa457a0cff358bff820ee0`（`main` 快进至远端最新提交）
- 工具：Mac mini / macOS 27.2.1（26B131）/ arm64；Corretto 17.0.21.1+2；Gradle 8.7 / AGP 8.6.0；Android Platform 34 rev. 3 / Build Tools 34.0.0 / Platform Tools 37.0.3 / ADB 1.0.41
- 设备：Sony BRAVIA 4K GB（所有者说明为同款 `KD-55X7000D`），国行 `BRAVIA_ATV2_CN`，Android 9 / API 28 / 672201，安全补丁 2022-01-05，WebView `com.google.android.webview` 66.0.3359.158。实测逻辑渲染尺寸 1920×1080。
- 历史 0.2.0 结果保留在上面。本节记录 0.6.1 的独立执行结果。

### 构建、单测及 APK 检查

| 检查 | 结果与证据 |
|---|---|
| `bash gradlew --version`、`bash gradlew projects --console=plain` | 退出 0，只有 `:ukoo` 模块 |
| `bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug :ukoo:lintDebug --rerun-tasks --stacktrace --console=plain` | 退出 0，47 项任务实际执行 |
| JUnit XML | 8 个测试类，**20 通过、0 失败、0 错误、0 跳过**。CatalogPolicy 4、EpisodeOrder 2、NavigationPolicy 2、Phase2Policy 2、PlayerPageGuard 2、PosterDiskCache 2、ResumePolicy 3、TvRoutes 3。 |
| Android Lint | **0 错误、21 警告**。12 项闲置资源、3 项文本拼接、2 项工具预览构造器、1 项 API 33+ 返回属性、1 项 TV 矢量横幅尺寸、1 项固定横屏、1 项 WebView JavaScript。两项构造器警告来自只以代码构造的视图。WebView JavaScript 用于官方页面与播放器，已复核安全限制。未抑制警告。 |
| APK | `android/x5/ukoo/build/outputs/apk/debug/ukoo-debug.apk`，164,943 字节，SHA-256 `09e3f9d86721fd09d3bc9558b5716647ad3bb794c9a4d33e0416704a48617354` |
| 签名 | `apksigner verify --verbose --print-certs` 退出 0，APK v2，单个现有 Android Debug RSA 2048 签名，证书 SHA-256 `76def85afe0e74b0543b7ca943aa16e089ac6947a816d29023f296bba61c213e`，与 0.2.0 一致 |
| Manifest / 权限 | `com.ukoo.tv`，0.6.1（7），min 28 / target 34 / compile 34。横屏 `MainActivity` 是唯一应用组件，包含 TV Launcher，触屏可选，仅请求 `INTERNET`。 |
| 安全 / 打包 | 明文和备份关闭，APK XML 使用系统 CA 并包含数据迁移排除规则。复核 WebView 的 TLS 错误取消、文件/内容访问关闭、禁止混合内容及调试。两个 DEX 含 144 个 Ukoo 类描述符，APK 未含旧 X5、更新器、LAN 服务或可执行资源。 |

构建另有 AGP / SDK XML v3 与 v4 的工具版本警告，以及 Java 弃用 API 编译提示。本轮构建未出现需要修正的编译错误。

### Sony 真机验收

Mac mini 经 ADB 使用一致的签名从 0.2.0（versionCode 2）覆盖安装到 0.6.1（7）。`adb install -r` 返回 `Success`，Leanback 入口可解析，启动返回 `Status: ok`，前台 Activity 和版本均已核对。较早的 ADB transport 变为 `offline`，用 SSH 会话内单独的前台 ADB 服务恢复后继续。排查裁切时测试过仅启用 WebView 宽视口和适宽的候选版（SHA-256 `cb2f455e1c4099990342e8b6f1b7acce313be6935fc8cfcf5cef3083892f9f46`），全量重跑仍为 20 项通过、Lint 0 错误及 21 警告。候选版完成 APK 检查并覆盖安装后，所有者确认网页内和全屏仍裁切。已撤回这两行改动，对同一基线源码再次完整构建、验签并覆盖安装（164,947 字节，SHA-256 `099d74f04ec5f2854e05fe2cabf07c2f377720700e1122d77702f189572cddef`，同一证书）。[Android WebView 适宽设置说明](https://developer.android.com/reference/android/webkit/WebSettings#setLoadWithOverviewMode(boolean))

| 项目 | 状态 | 实测或缺口 |
|---|---|---|
| T01 安装、启动、原生首页 | **PASS** | 真机覆盖安装与 Leanback 启动通过。 |
| T01 六个原生标签、1080p 边距 | **PASS** | 真机画面及可访问性树包含首页、分类、搜索、收藏、账号、设置，检查了顶栏和分类页可见边距。 |
| T01 4K 独立渲染 | **NOT RUN** | 当前设备 ADB 渲染尺寸为 1920×1080。 |
| T02 官方 HTTPS 首页 | **PASS** | 从原生设置打开官方站，WebView 出现可识别的优酷品牌内容。 |
| T02 无效证书 | **NOT RUN** | 静态 TLS 取消逻辑及网络配置已检查，真机未制造无效证书。 |
| T03 遥控基础操作 | **PASS / FAIL** | ADB 在已启动的原生界面发送方向键，焦点从「首页」到「分类」，OK 进入分类。官方视频能被打开。网页登录的按住拖动超出现有遥控鼠标能力，详见 T05。 |
| 影视目录与六个分类 | **BLOCKED** | 六个分类均无原生卡片，均显示「影视目录暂不可用」及官方回退入口。Mac mini 以相同匿名参数及请求头访问公开目录入口，六项均返回 HTTP 403。保留现有官方回退和安全边界。 |
| 目录重试、官方回退 | **PASS / NOT RUN** | 真机点击「重试」后复现目录错误且回退入口仍在，点击回退打开 WebView。官方分类内的内容正确性和返回后的焦点恢复未确认。 |
| 目录滚动、分页及海报缓存 | **NOT RUN** | 原生目录没有可用数据，无法执行设备侧滚动、分页和缓存复验。缓存 JUnit 测试已通过。 |
| 原生搜索输入与一次提交 | **PASS** | 输入公开关键词 `CCTV`，只按一次搜索即打开官方搜索 WebView。 |
| 官方结果与原生映射 | **BLOCKED** | 官方搜索 WebView 显示「请验证后继续」，未返回可核对的结果。原生结果映射未执行。 |
| 详情、收藏、最近打开及返回焦点 | **NOT RUN** | 收藏和最近打开页面可显示；未取得原生影视卡片，未执行详情、收藏增删及返回焦点复验。 |
| T04 官方免费视频 | **PASS / FAIL** | 所有者确认官方免费片能播放，报告网页内和全屏均裁切、主观清晰度低。真机画面确认网页内播放器下缘超出可见区域。暂停、进度、音频及完整全屏操作未逐项确认。 |
| 播放控制面板、焦点、倍速、官方清晰度/字幕 | **NOT RUN** | 未验证焦点范围、倍速和官方清晰度及字幕入口。 |
| 原生选集、显式下一集及异常剧集回退 | **NOT RUN** | 未验证原生选集、明确后继和无法识别剧集时的官方回退。 |
| 单次连播、快速切换、后台停止与取消回归 | **NOT RUN** | 未验证播放中的快速切换、单次连播、切后台停止及相应取消条件。 |
| 正片进度、精确恢复、历史与完成项移除 | **NOT RUN** | 未验证正片进度记录、恢复、拒绝其他标题及完成项移除。 |
| T05 原生扫码入口 | **PASS** | 账号页显示「扫码登录」和「官方账号中心」。 |
| T05 真实官方扫码登录 | **BLOCKED** | 所有者点「扫码登录」后先看到「打不开网页」，随后进入优酷「滑动验证」。当前遥控鼠标只能点击，无法按住拖动。所有者使用实体鼠标，默认模式报 `WZHXt1`，开启登录兼容模式后重试报 `UJzqX1`。Mac mini 匿名访问官方账号入口返回 HTTP 200。两次均未通过滑动验证，扫码登录未完成。 |
| T06 退出重开、进程重启及电视重启后的会话 | **NOT RUN** | 扫码登录未完成，未验证官方会话。 |
| T07 已获授权 VIP 视频 | **NOT RUN** | 未验证官方登录及设备权益，未测试授权 VIP 片源。 |
| T08 清晰度、音频与解码诊断 | **BLOCKED / NOT RUN** | 在所播放免费片上，诊断显示「当前不是优酷播放页面」，未取得可信解码尺寸。官方清晰度菜单和音频专项未执行。 |
| T09 断网与恢复重试 | **NOT RUN** | 未做受控网络中断、恢复及重试。 |
| T10 连续 30–60 分钟、卡顿与内存快照 | **NOT RUN** | 未执行受控的 30–60 分钟计时播放或内存快照。 |
| T11 清除本地登录 | **NOT RUN** | 未执行涉及所有者会话的清除及重新登录测试。 |
| T12 登录兼容模式 | **PASS**（开启及复位） / **BLOCKED**（登录） | 经所有者同意，在电视上开启本次运行的登录兼容模式，并确认原生设置显示已开启。所有者用实体鼠标重试滑动验证，报 `UJzqX1`。通过 ADB 停止并重新启动应用后，确认原生设置显示「登录兼容模式：关」。 |

### 问题与结论

- 实际发现目录 HTTP 403、搜索需要提供方验证、播放裁切和主观低清晰度、播放诊断未识别当前页，以及遥控器无法拖动登录验证控件。宽视口候选处理经真机复测无效，已撤回。本轮没有经实测证实有效的应用代码修复。
- 构建、签名及静态安全检查通过。Android 9 电视基本启动、原生 UI 和官方免费片能播放；完整验收仍有失败和阻塞项。后续优先复验官方播放画面适配、服务验证和遥控交互，再补齐账号和播放器回归项目。

本次未执行模拟器测试，未收集二维码、凭据、登录地址或媒体地址。

## 0.6.2 — 修复候选与复测安排（未真机执行）
基于上述 0.6.1 实测反馈修改代码，详见 [device-fixes-0.6.2.md](device-fixes-0.6.2.md)。目录拒绝时停止重复请求、正常官方页面的手动影视收录、通用遥控拖动、官方首页登录入口、视频等比显示与恢复、实际解码尺寸及容器诊断、TLS 子资源区分。独立 Java 16 项断言通过；0.6.2 完整构建、Lint、设备复测均为 NOT RUN。此前 403、搜索/登录验证阻塞、裁切及低清晰度仍保留原始失败/阻塞状态，待复测确认；不将代码修改视为实际通过。

## 0.6.2 — Mac mini 构建及 Sony 真机复测

- 日期：2026-12-01（UTC+8）。源码：`b1fa9546d87d78c80309d24177f88c6355c6f7de`（远端 `main`）。
- 环境：Mac mini arm64、macOS 27.2.1、Corretto 17.0.21.1、Android SDK 34、Build Tools 34.0.0、Platform Tools 37.0.3。真机为 Sony BRAVIA 4K GB，Android 9 / API 28 / 672201，逻辑尺寸 1920×1080。
- 上一节记录修复候选提交时的状态。本节记录该版本在 Mac mini 和电视上的后续实际执行结果。

### 构建与 APK 检查

| 项目 | 状态与证据 |
|---|---|
| Gradle 单测、APK 和 Lint | **PASS**。从 `android/x5` 执行 `bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug :ukoo:lintDebug --rerun-tasks --stacktrace --console=plain`，47 项任务执行成功。 |
| JUnit | **PASS**。9 个测试类，22 通过、0 失败、0 错误、0 跳过。新增的 2 项覆盖等比尺寸计算与目录 HTTP 拒绝状态。 |
| Android Lint | **PASS**。0 错误、21 警告，与 0.6.1 的数量及类别一致。构建另有 SDK XML 版本兼容及 Java 弃用 API 提示。 |
| APK 与签名 | **PASS**。`android/x5/ukoo/build/outputs/apk/debug/ukoo-debug.apk`，189,091 字节，SHA-256 `ba6f0547df8d1ab4ad54165af06a1f17a7c1f84165d06be1b858d33043d1e944`。APK v2 验签通过，单一调试证书 SHA-256 `76def85afe0e74b0543b7ca943aa16e089ac6947a816d29023f296bba61c213e`，与 0.6.1 相同。 |
| Manifest 与安全基线 | **PASS**。`com.ukoo.tv` 0.6.2（8），min 28 / target 34 / compile 34，调试 APK。仅请求 INTERNET，只有 MainActivity 应用组件，具有 Leanback 入口，触屏可选。备份、设备迁移和明文流量受限，网络配置仅信任系统 CA。源码复核 WebView 取消 TLS 错误、关闭调试与文件/内容访问、禁止混合内容。设备无效证书测试 **NOT RUN**。 |

### Sony 真机

| 项目 | 状态与证据 |
|---|---|
| T01 覆盖安装与启动 | **PASS**。`adb install -r` 返回 Success，Leanback 启动返回 Status: ok，包管理器确认 0.6.2（8）。六个原生导航标签可见。 |
| T03 基础方向键和确认 | **PASS**。ADB 方向键和确认键进入分类，焦点在「分类」。实体遥控器的短按、长按拖动、释放与取消 **NOT RUN**。 |
| 首页、六个原生分类 | **PASS**（回退提示） / **BLOCKED**（目录）。首页显示一条原生目录不可用提示。六个分类均无原生卡片，均显示官方入口及重试。一次手动重试后再次看到「优酷暂未开放原生目录」和「打开优酷官方分类」。未采集电视 HTTP 请求计数。正常官方分类的卡片收录、详情和收藏 **NOT RUN**。 |
| 官方搜索及结果映射 | **NOT RUN**。本轮未完成一次可确认的搜索提交和结果检查。 |
| T02 官方首页 | **BLOCKED**。账号页的「从优酷首页登录」打开官方 WebView，所有者确认打开优酷首页时见到 `error:vHeF1`。未确认官方首页可正常浏览，错误码原因未知。 |
| T05 登录 | **PASS**（原生入口） / **BLOCKED**（首页路线） / **NOT RUN**（实际扫码）。账号页确认「扫码登录」与「从优酷首页登录」可见。首页路线在浏览阶段受阻，本轮无成功登录结果。 |
| T04 / T08 播放、适屏和画质 | **NOT RUN**。本轮未取得同一免费片的网页内及全屏画面对照、恢复原显示结果或实际解码尺寸。此前 0.6.1 的裁切与低画质反馈仍待复测。 |
| T06 / T07 会话与授权 VIP | **NOT RUN**。本轮未完成官方登录。 |
| 其他验收 | **NOT RUN**。4K 独立渲染、播放控制与进度、断网恢复、长时间播放、清除登录和兼容模式。 |

构建未发现需要修复的编译问题。本轮未使用模拟器，未采集账号、二维码、完整登录或媒体地址。

下一轮优先在同一条免费片上比较适屏前后和恢复原显示的效果，分别记录网页内、全屏以及解码尺寸。优酷官方验证通过后，再补测会话持久化和获授权的 VIP 播放。

## 0.7.0 — upstream parity source changes (NOT READY FOR DEVICE ACCEPTANCE)
Owner requested fixing basic capabilities before further testing. See [upstream-parity-review.md](upstream-parity-review.md) for comparison, code changes, 12 offline mock DOM assertions and unresolved foundation blockers. 0.7.0 build/device checks NOT RUN; 0.6.2 observed directory and login failures preserved. No new owner-led test requested.

## Stage 2 — foundation diagnostics (not production acceptance)
See [foundation-stage2.md](foundation-stage2.md). 14 independent Java probe-policy assertions and 10 Python fixture assertions passed. One direct 360 request unreachable in current environment; prior catalogue 403 and login block remain. No Android compile, APK install, X5 init, actual rendering/decoding or user test performed.

## Stage 2 — Mac mini 构建与 Sony 内核诊断

正式 0.7.0 和 System、X5 实验 APK 的构建、验签及 Lint 均通过。单测分别为 26、2、2 项，Lint 均为 0 错误。两个实验包首次因缺少 TV 横幅未通过 Lint，修复后重跑通过。未覆盖电视上的正式 App。

360 固定搜索返回 HTTP 200 和 8 条记录，0 条符合规则的优酷链接。目录保留历史 HTTP 403 阻塞。System WebView 66.0.3359.158 在索尼 Android 9 上解码并完整显示 160×90 的本地 H.264 样片，方向键和 OK 通过。本次公开首页可渲染，公开搜索受阻，公开账号入口未确认。实验包已卸载。X5 遗留 SDK 的来源和内核交付门槛未通过，未安装或初始化，未形成双内核实测对比。完整证据见 [Stage 2 基础能力验证结果](foundation-stage2-results.md)。

## 0.7.1 — Stage 2 实测后候选修复
详见 [foundation-stage3-handoff.md](foundation-stage3-handoff.md)。保留系统内核，取消原生目录自动请求，明确本地影视库与真实全站数据的区别；增强公开影视收录、索引结构诊断、官方登录入口及默认全屏。已执行 12 项公开链接模拟 DOM 断言通过。Android 构建、Python 新 fixture、真实网络及 0.7.1 真机均 NOT RUN。前次目录/登录阻塞仍有效。

## Stage 3 — 0.7.1 基础功能开发者验证

Mac mini 完成完整构建、签名与 APK 检查。修复单测编译异常后，JUnit 27 项通过，Lint 0 错误、22 警告。360 固定样例 HTTP 200，8 条记录均无 `youku` 字段。保留目录历史拒绝，本轮未重试。

Sony Android 9 上的优酷首页和电影频道可浏览，真实收录仍为 0 条，优酷官方搜索遇到滑动验证。一段公开优酷影片实际播放，解码尺寸 960×540。修复后的手动适屏将显示框缩到 846×476 CSS px，完整画面可见，并验证恢复原框尺寸和返回原生界面。默认网页内仍有裁切，网页全屏尝试失败，官方登录入口未确认可用。本轮未使用模拟器、未测试 X5 或开展全面验收。完整执行与阻塞见 [Stage 3 结果](foundation-stage3-results.md)。

## 0.7.2 — Stage 3 evidence-based fixes (candidate)
详见 [foundation-stage4-handoff.md](foundation-stage4-handoff.md)。保留 Codex 已实测有效的原生尺寸适屏计算，新增自动适屏和独立沉浸布局、非标准官方播放页基础控制、手动命名保存已知直达影视链接，停用 360 UI 入口。21 项实际提取 JS 模拟 DOM 断言通过；新增 JVM 测试、完整 Android 构建及新 APK 真机 NOT RUN。目录、全站搜索、登录和 VIP 仍未解决。
