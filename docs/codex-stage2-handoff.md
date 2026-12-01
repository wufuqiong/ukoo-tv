# Codex 交接任务：Stage 2 基础能力验证

状态：待执行（NOT RUN）。本任务针对 main 基线 994caff3b1269fbf11afffc3313ea78c97750acd 及后续交接提交。正式 App 仍为 0.7.0（versionCode 9）。

## 1. 目标与范围

这不是用户验收，也不是新一轮 UI 测试。由 Codex 在既有 Mac mini 环境完成编译、数据接口预检及必要的 Android 9 真机开发者实验，输出能够决定下一阶段架构的证据。优先回答：

- 0.7.0 主应用和两个诊断 APK 能否完整编译，测试及 Lint 是否通过？
- 360 公开影视索引是否实际返回可解析的优酷影视链接？目录是否仍被拒绝？
- X5 SDK 能否在该电视上真正加载 X5 内核，而不是回退到系统内核？
- 同一个本地 H.264 测试片在两个内核中能否解码、显示完整画面、响应遥控器？优酷公开页面分别能否正常渲染？
- 下一轮应保留系统内核、继续评估 X5，还是暂时停止该技术路线？

用户已要求把需要硬件执行的任务交给 Codex。开发者可以先执行不涉及设备安装的全部任务；诊断 APK 安装、第三方 SDK 初始化及下载仍须符合设备所有者许可和 SDK 安全审查要求。不得要求所有者反复安装正式 App 或进行全量验收。

先读 AGENTS.md、docs/foundation-stage2.md、docs/upstream-parity-review.md、docs/test-report.md。本文件优先于旧版 next-step.md 中的全面复测指令。

## 2. Task A — 环境与源码基线（P0）

使用 AGENTS.md 中既有 Mac mini、工作目录和 JDK/SDK 配置，不重新配置签名，不使用模拟器。

```sh
cd /Users/four/Workspace/Tools/ukoo-tv
git status --short
git fetch origin
git switch main
git merge --ff-only origin/main
git rev-parse HEAD

export JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/amazon-corretto-17.jdk/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
java -version
python3 --version
cd android/x5
bash gradlew --version
bash gradlew projects --console=plain
bash gradlew -PengineProbe=true projects --console=plain
```

若工作区有未提交修改、分支有分叉或环境不一致，先保留现场，不执行 reset --hard、clean -fd 或强制推送。普通构建应仅包含 :ukoo；开启参数后应另外包含 :engineprobe。记录实际 commit、工具版本和退出码。环境异常则修复明确的环境问题或标记 BLOCKED。

## 3. Task B — 编译、单测、Lint（P0，可在无电视时完成）

在 android/x5 分别执行以下命令，记录各条真实退出码及 JUnit XML 中测试数、失败、错误、跳过，记录 Lint 错误及警告内容。不要用旧版本结果冒充当前结果。

```sh
bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug :ukoo:lintDebug --rerun-tasks --stacktrace --console=plain
bash gradlew -PengineProbe=true :engineprobe:verifyTbsJar --stacktrace --console=plain
bash gradlew -PengineProbe=true :engineprobe:testSystemDebugUnitTest :engineprobe:assembleSystemDebug :engineprobe:lintSystemDebug --rerun-tasks --stacktrace --console=plain
bash gradlew -PengineProbe=true :engineprobe:testX5DebugUnitTest :engineprobe:assembleX5Debug :engineprobe:lintX5Debug --rerun-tasks --stacktrace --console=plain
```

重点核对新增 MetadataSearchTest 是否真正执行（JVM org.json 测试依赖不应进入生产 APK），两个 ProbePolicyTest 变体以及 X5 API 签名是否可以由 Android 编译器接受。发现编译或测试问题可以直接做最小修复，增加必要回归测试后重新执行对应任务；不得通过删除测试、忽略错误或放宽安全配置使构建通过。

记录实际生成的 APK 路径（预期为 ukoo/build/outputs/apk/debug/ukoo-debug.apk、engineprobe/build/outputs/apk/system/debug/engineprobe-system-debug.apk、engineprobe/build/outputs/apk/x5/debug/engineprobe-x5-debug.apk；以实际产物为准）。

逐个执行 shasum -a 256、SDK Build Tools 34.0.0 的 apksigner verify --verbose --print-certs、aapt dump badging / permissions / xmltree APK AndroidManifest.xml，检查最终合并 Manifest、DEX 及依赖。主 App 仍为 com.ukoo.tv，签名与历史一致；两个实验包分别是 com.ukoo.probe.system、com.ukoo.probe.x5；仅 INTERNET 权限、禁止明文、关闭备份，组件只有预期 Activity，无旧更新器、局域网服务或额外 exported 入口。确认 System Probe 和主 APK 没有 TBS 类；X5 Probe 使用预期继承 JAR。不要提交 APK、签名密钥、原始日志。

## 4. Task C — 数据源预检（P0，不需要电视）

从仓库根目录执行：

```sh
python3 tools/check-foundations.py --self-test
python3 tools/check-foundations.py --search
```

搜索只使用脚本内固定公开样例，记录每条输出的 HTTP 状态、rows、valid_youku 及返回码。若结果 PASS，确认实际响应的结构及字段与 MetadataSearch.java 一致；使用脱敏、最小化的合成样例扩展 Java 测试，不能把整个真实响应提交。搜索 PASS 仅表示样例元数据可用，不证明链接可播放。

目录已有六类 HTTP 403 的真实证据。本任务默认保留 BLOCKED 状态，不自动重新请求。只有确认提供方允许且确有必要的情况下，才显式执行一次：

```sh
python3 tools/check-foundations.py --catalog
```

脚本遇首个非 PASS 停止。若遇拒绝、验证、429，停止该路线；不轮换 IP、UA、代理、账号或重复挑战；不使用假数据冒充成功。网络失败与服务拒绝分开记录。若无法访问，继续执行独立的编译和离线内核检查，不把所有任务一起标成阻塞。

## 5. Task D — X5 实验安全及可行性门槛（P0）

先核对 JAR Git blob 为 465ea1be808f34ce2e77aff90794840003b904b3，记录实际 SDK 来源及文件 SHA-256。检查现有 SDK 的使用许可、维护状态、隐私要求、初始化下载来源及 ABI 支持，参阅 vendor 文档链接（foundation-stage2.md）。JAR 是 2023 年遗留 SDK，存在不确定性；方法签名检查不是安全审计。若无法确认可接受的来源、风险及授权，X5 真机初始化标记 BLOCKED，仍可完成 System Probe。

不得新增宽泛权限、关闭 TLS、改写身份、读取/迁移正式 App Cookie 或引入远程脚本。无需输入任何优酷账号；实验 APK 明确关闭 Cookie，不作为登录功能验证。禁止使用正式 App 的登录信息或私有数据进行实验。

## 6. Task E — 真机开发者级诊断（P0，仅在 Task B 安全门槛通过且所有者许可后）

使用已有 Android 9 Sony KD-55X7000D（历史 BRAVIA_ATV2_CN）和既有授权 ADB 连接。先执行 adb devices -l 并选择实际设备；不要假设序列号，不公开设备序列号。读取实际 Android API、ABI、渲染尺寸、当前 WebView provider/version：

```sh
adb -s "$SERIAL" shell getprop ro.build.version.sdk
adb -s "$SERIAL" shell getprop ro.product.cpu.abilist
adb -s "$SERIAL" shell wm size
adb -s "$SERIAL" shell dumpsys webviewupdate
```

保留正式 com.ukoo.tv，不覆盖安装、不清除数据。仅安装本轮诊断 APK，在安全门槛通过后运行对应 Activity。例如（路径以实际产物为准）：

```sh
adb -s "$SERIAL" install -r engineprobe/build/outputs/apk/system/debug/engineprobe-system-debug.apk
adb -s "$SERIAL" shell am start -W -n com.ukoo.probe.system/com.ukoo.probe.ProbeActivity
```

X5 同理使用 com.ukoo.probe.x5 与 x5 APK；必须完成 Task D。由设备所有者在知情情况下确认 X5 初始化同意框，Codex 不代为同意。如果没有许可、无法通过 ADB 控制或观察，记录 BLOCKED/NOT RUN，不要求所有者执行整轮测试。

每个内核分别执行下列最小验证。可以使用 ADB 方向键/OK、截图和本地可访问性树判断普通界面状态；避免采集含账号、验证内容或完整私有 URL 的页面。对实际网页无法用自动化确认的项如实记录。

| ID | 验证 | PASS 条件 / 记录内容 |
|---|---|---|
| E01 | 启动与初始化 | 无崩溃；System 显示实际 provider 版本；X5 显示 X5_CONFIRMED，记录 SDK 和 core 版本 |
| E02 | 本地 HTML 自检 | JS OK，记录 viewport、H264 advertised、MSE / EME API（不等于实际 DRM） |
| E03 | 本地视频 | 手动播放 2 秒无声 H.264 样片；诊断显示 160×90 解码；四角色块完整、无裁切 |
| E04 | 遥控器 | 方向键可选中本地测试按钮，OK 后显示 OK event received；返回和退出正常 |
| E05 | 优酷公开首页 | 正常页面可识别；记录 HTTP/TLS/错误码或验证提示；不要把页面完成回调当成功 |
| E06 | 固定公开搜索 | 正常显示结果才算 PASS；出现验证或拒绝则停止本次官方网页实验 |
| E07 | 公开账号入口 | 仅确认入口可显示；遇登录或验证停止，不扫码、不提交账号，不验证会话 |
| E08 | 退出及清理 | 诊断进程退出，不继续播放；按许可移除仅本轮创建的实验包；保留正式 App |

X5 初始化回调为 false、extension 缺失、core=0、超时或错误，一律不计为加载成功，不再尝试绕过或强制加载。若本地 data URI 视频失败，先检查样片读取和显示路径，不把它直接等同于 H.264 解码能力缺失。若实际优酷页面失败，不以切换浏览器反复尝试验证。截图仅限无个人信息的本地样片和普通公共页面，需要提交证据时先脱敏。两种内核都不修改电视系统固件、系统 WebView 或网络设置。本轮结束恢复先前使用状态，关闭不再需要的 ADB 调试。

## 7. 输出及 GitHub 提交

创建 docs/foundation-stage2-results.md，并在 docs/test-report.md 追加摘要（不覆盖历史失败记录）。使用如下结构，每项结果为 PASS / FAIL / BLOCKED / NOT RUN：

| 任务 | 状态 | 执行命令/证据 | 实际现象 | 根因或下一步 |
|---|---|---|---|---|
| A 环境 | NOT RUN | | | |
| B 主 App 构建 | NOT RUN | | | |
| B System Probe 构建 | NOT RUN | | | |
| B X5 Probe 构建 | NOT RUN | | | |
| C Python fixture | NOT RUN | | | |
| C 360 真实搜索 | NOT RUN | | | |
| C 分类目录 | BLOCKED（历史） | 0.6.1 HTTP 403 | 本轮未重试 | |
| D X5 安全与许可 | NOT RUN | | | |
| E01–E08 System | NOT RUN | | | |
| E01–E08 X5 | NOT RUN | | | |

每个 E 项单独列出，两个内核分别记录。补充日期、实际测试源码 SHA、修复 commit、工具版本、APK 哈希与包名、电视型号/API/ABI/内核版本、测试数量、Lint 结论、阻塞项。敏感日志只在本地查看，不提交账号、二维码、Cookie、私钥、设备序列号、完整媒体/认证地址。

如果需要修复，代码和报告分开提交。更新 main 前再次确认远端头，使用普通快进推送；若有并发更新，保留对方修改再处理，不强推。提交完成后将结果文档链接及最新 commit 交还。

## 8. 完成判定

本任务完成是指可执行的开发者验证已执行，阻塞项有证据且明确，不是指全部 PASS。优先给出技术路线结论：

- X5 安全和实际初始化通过、且对比有明显改善：提供正式集成的证据和最小改造建议；本轮不直接替换主 App 内核。
- X5 不可用或无改善：记录原因，保留系统 WebView，不做盲目重构。
- 目录/搜索继续不可用：保留独立 P0 阻塞，不能用主页回退、测试通过或模拟影视数据代替实际目录。
- 登录、会话和 VIP 播放本轮不进行，仍为未验证；需要后续明确授权且使用官方登录流程。
- 所有基础能力真正可用之前，不开展用户全面验收、不增加高级功能。

本任务未开始执行。所有命令和表格都是给 Codex 的任务说明，不是测试结果。
