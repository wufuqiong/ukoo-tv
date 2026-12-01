# 0.7.1 Stage 3 基础功能开发者验证

- 验证日期为 2026-12-01（UTC+8）。
- 拉取的 `main` 基线为 `f6177186d228e4854cd813fbb352a4cab6baa1be`，工作区起始干净。本轮修复提交为 `a338e7c` 和 `e2d1cf72cf2e4b4f76ba73a23a68d3945833f129`，后者是最终构建源码。
- Mac mini arm64、macOS 27.2.1、Corretto 17.0.21.1、Gradle 8.7、AGP 8.6.0、Android SDK 34、Build Tools 34.0.0、Platform Tools 37.0.3、Python 3.9.6、Node v25.9.0。
- Sony BRAVIA 4K GB（KD-55X7000D）、Android 9 / API 28、32 位 ARM、逻辑尺寸 1920×1080、System WebView `com.google.android.webview` 66.0.3359.158。
- 只执行开发者验证。未请求被拒绝的目录接口，未构建或安装 X5，未使用模拟器。未清除电视应用数据，未输入账号或记录完整认证或媒体地址。

## 构建、离线测试和 APK

| 检查 | 状态与证据 |
|---|---|
| `bash gradlew :ukoo:testDebugUnitTest :ukoo:assembleDebug :ukoo:lintDebug --rerun-tasks --stacktrace --console=plain` | **FAIL → PASS**。首轮退出 1，新增 `MetadataSearchTest.laterDirectLink` 在 Android 测试编译时未声明 `JSONObject.put` 的 `JSONException`。补齐声明后重跑，最终退出 0，47 个任务实际执行。 |
| JUnit | **PASS**。10 个测试类，27 通过、0 失败、0 错误、0 跳过，包含 5 项 MetadataSearchTest。 |
| Lint | **PASS**。0 错误、22 警告。12 项闲置资源、3 项文本拼接、2 项预览构造器、各 1 项 API 属性、矢量横幅、固定横屏、WebView JavaScript 和依赖版本目录。 |
| Python 与 Node | **PASS**。`python3 tools/check-foundations.py --self-test` 退出 0，16 项断言通过。使用 Mac mini 已安装的 `/opt/homebrew/bin/node` 执行 `tools/test-public-links.js`，原有 12 项，补充路径断言后共 17 项通过，退出 0。另用 Java 编译生成实际适屏 JavaScript 并运行 3 项断言，覆盖 Sony 实测容器、较小网页视口和原生尺寸不可用。 |
| 最终 APK | **PASS**。`android/x5/ukoo/build/outputs/apk/debug/ukoo-debug.apk`，206219 字节，SHA-256 `a7b301f03cd61b16a2219f80454c3b6d28c10e303990b516252c4dd42efc0637`。APK v2 单签名，证书 SHA-256 `76def85afe0e74b0543b7ca943aa16e089ac6947a816d29023f296bba61c213e` 与历史相同。 |
| Manifest 和安全检查 | **PASS**。`com.ukoo.tv` 0.7.1（10），min 28 / target 34 / compile 34。只有 `MainActivity` 和 Leanback 入口，仅 INTERNET，禁用备份和明文，网络配置仅信任系统 CA，备份及设备迁移均含排除规则。两个 DEX 无 TBS、旧 utao、测试用 org.json 打包或原生库。运行时系统 WebView。 |
| 安装与启动 | **PASS**。`adb install -r` 从 0.6.2（8）覆盖安装，Leanback 返回 `Status: ok`，确认 0.7.1（10）。最终 APK 通过校验后覆盖安装，保留数据。 |

## 360 数据源预检

`python3 tools/check-foundations.py --search` 仅请求一次固定样例，退出 1，HTTP 200，脚本状态 `EMPTY`。本轮搜索可用性 **FAIL**。完整统计如下。

| 统计字段 | 数量 |
|---|---:|
| `rows` | 8 |
| `rows_with_playlinks` | 8 |
| `rows_with_youku` | 0 |
| `valid_youku` | 0 |
| `direct` | 0 |
| `official_other_path` | 0 |
| `non_official_host` | 0 |
| `non_https` | 0 |
| `malformed_or_empty` | 0 |
| `value_string` | 0 |
| `value_array` | 0 |
| `value_other` | 0 |

8 条记录均含 `playlinks`，均无 `youku` 字段。分类目录保留历史 HTTP 403 **BLOCKED**，本轮未执行 `--catalog`。

## 公开页面收录诊断与修复

官方公开入口可能落在 `www.youku.com/ku/webhome`、`www.youku.com/ku/webmovie` 或电影频道根路径。原收录适配器遗漏这些路径。修复只识别具体公开页面，仍排除账号页和其他邻近路径，仍要求直达播放链接。离线新增 5 项路径断言。 [优酷首页](https://www.youku.com/ku/webhome) [优酷电影频道](https://movie.youku.com/)

修复后在电视同一页面仍收录 0 条。临时诊断版只在明确点击收录时计算链接分类，不读取 iframe 或记录链接内容。真机首页实际为 `www.youku.com` 根路径，76 个带 href 的链接，指向 `v.youku.com` 的 HTTPS 链接为 0。电影频道实际为 `movie.youku.com` 根路径，74 个带 href 的链接，指向播放域的 HTTPS 链接也为 0。两页均已加载，临时诊断未发现可供现有适配器收录的真实直达链接。诊断代码已撤去，重新执行完整 Gradle 和 APK 检查，再用无诊断代码的 APK 覆盖安装。

## F01–F08 真机结果

| 检查 | 状态 | 实际证据 |
|---|---|---|
| F01 启动与空库 | **PASS** | 六个原生标签可见。影视库无卡片，说明文字和「浏览优酷影视」「打开影视链接」入口可见。源码复核原生 UI 无旧目录 `.page()` 调用。本轮未作线上请求抓包。 |
| F02 官方浏览与返回 | **PASS**（首页和频道） / **NOT RUN**（历史及实体遥控完整回归） | 优酷品牌和分类可见。ADB 方向键进入网页焦点，点选「电影」后显示电影频道。Back 操作后仍可读到网页，未确认返回到指定历史条目。原生「返回影视」成功。 |
| F03 真实收录 | **BLOCKED** | 首页和电影频道均手动点过「收录影视」，两页均留在网页，保存 0 条。修复路径、复测与真机链接分类见上。没有生成卡片或海报。 |
| F04 本机影视库 | **NOT RUN**（真实数据） | F03 未取得真实影视，未验证真实卡片的重启持久化、去重、详情、收藏及清库。空库已在 F01 验证。 |
| F05 本机和官方搜索 | **PASS**（本机空结果） / **NOT RUN**（本机真实命中） / **BLOCKED**（官方搜索） | 用 ADB 提交本机查询 `CCTV`，显示「本机影视结果」和「暂无本地匹配」，卡片为 0。显式提交一次优酷官方搜索后，网页显示「请验证后继续」「滑动验证」，随即停止，未得到实际结果。 |
| F06 免费视频与显示 | **PASS**（在线观看视频、音频服务和手动适屏） / **FAIL**（默认网页内裁切及应用网页全屏） / **NOT RUN**（官方原生全屏容器和暂停、±10 秒效果） | 使用公开的优酷自制纪录短片，通过原生「打开影视链接」进入。ADB 点官方「播放」后取得可播放帧，音频服务报告本应用有已启动播放器。在此网页的播放工具中未显示暂停和 ±10 秒原生控制。应用「网页全屏」尝试后工具栏仍在，诊断为「全屏容器：未进入」。实际全屏画面和控件未能复验。显示数据见下。 |
| F07 官方登录入口 | **BLOCKED** | 账号页原生入口存在，官方账号中心打开优酷导航。执行「打开当前页登录入口」后，仍未观察到实际官方登录表单或可确认的登录界面。未输入账号或扫码。 |
| F08 退出视频 | **PASS** | 使用「返回影视」，网页退出、原生界面恢复。原播放测试中，音频服务的应用播放状态由已启动到无已启动播放器。用最终 APK 重复返回，原生界面恢复。 |

### 同一公开视频的适屏对照

系统根布局为 1920×1080，WebView 容器为 1920×952。官方页面报告视口 960×1746 CSS px，按该页宽度折算，实际能显示约 476 CSS px 高。初始截图可见视频下沿超出屏幕。原适屏操作把视频顶部从 88 移到 0 CSS px，显示框高度仍是 540，继续超出容器。

修复按实测原生 WebView 尺寸限制手动适屏的最大高度，保留原代码的视频尺寸比例和恢复流程。在最终 APK 上复测同一公开片段：

| 状态 | 解码尺寸 | CSS 显示框 | 显示框左上位置 | 实际观察 |
|---|---|---|---|---|
| 点击适屏之前 | 960×540 | 960×540 | 0, 88 | 网页内初始画面下沿裁切。 |
| 点击适屏之后 | 960×540 | 846×476 | 0, 0 | 截图可见底部画面和字幕，整幅视频落在可见区域内。 |
| 恢复原始显示 | 960×540 | 960×540 | 0, 0 | 恢复原显示框尺寸。页面滚动位置未恢复到 88 CSS px。 |

三次诊断均为 readyState 4、媒体错误 0。实际试听、其他比例影片、全屏控制、画质切换、登录会话与 VIP 均为 **NOT RUN**。

## 结论

手动适屏在此样片上消除了网页内裁切，保留 System WebView。默认全屏和网页播放器控制仍需基于实际可用的官方播放页复验。优酷公开页面和 360 样例仍缺可用的收录与索引数据，登录入口未确认可用。继续保留基础功能阻塞，暂不进入全面用户验收。
