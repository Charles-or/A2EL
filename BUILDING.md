# A2EL 构建说明

## 环境

- JDK 17，Android SDK（platform android-37.1，build-tools 37.0.0）
- Gradle 9.9.2（wrapper 已包含），AGP 9.1.0，Kotlin 2.4.21（beta.5 起，为 Haze 2.1.0 升级）
- 本机：`source ~/Android/env.sh`（JAVA_HOME=~/workspace/tools/jdk17，ANDROID_HOME=~/Android/Sdk）
- 依赖：Google Maven / Maven Central（COUI `io.github.itoseo:coui:0.0.1-alpha17`，Haze `dev.chrisbanes.haze:haze-blur:2.1.0`）
- 磨砂玻璃（beta.5 路线A）：引入 Haze 2.1.0 做真实逐卡背景模糊。beta.2 时因 Haze 要求 Kotlin 2.4.21 + JetBrains Compose 1.12.2 与本工程 Kotlin 2.4.20 冲突回退；beta.5 把 Kotlin 升到 2.4.21 后实测可构建（Haze 的 JB Compose 1.12.2 在 Android 上委托 AndroidX Compose 1.12.1，与本工程 AndroidX Compose 1.13.0 解析共存，无重复类）。2.1.0 拆分 artifact：模糊效果在 `haze-blur`（传递引入 `haze` 核心），`haze-glass` 是液态玻璃容器系统、不适合卡片磨砂，未采用。实现：背景层 `hazeSource` 录制一次，卡片/悬浮底栏/导航轨用 `hazeBlur(HazeInput.Sources, HazeBlurStyle{ blurRadius 20dp + 实色 0.5 色调 + 噪点 0.12 })`；已去掉 beta.3 的整层背景模糊、10dp 重阴影与顶部高光带，浅色背景略升饱和度。体积较 beta.4 约 +0.1M
- 页面切换（beta.3）：`HorizontalPager`（rememberPagerState）承载三页，页面可手势滑动；悬浮胶囊底栏为自实现（COUI SegmentedControl 只有 Int selectedIndex、无连续进度，无法与 Pager 同步）：指示器位置由 `currentPage + currentPageOffsetFraction` 连续驱动，按住底栏拖动经 `pagerState.scrollBy(-delta)` 实时带动页面、松手吸附最近页、点按 `animateScrollToPage`
- 自适应分档（beta.3）：按可用宽度分 Compact(<600dp 单列+悬浮底栏) / Medium(600-840dp 主页左右两栏、卡片双列、内容限宽 760dp) / Expanded(≥840dp 左侧导航轨替代底栏、主页大环+右侧控制栏、内容限宽 980dp)；平板横版单独排版非拉宽
- COUI 实际使用组件：CouiTheme（darkTheme）、Switch + CouiSwitchDefaults.colors、SegmentedControl（深色模式三档滑动选择）、rememberCouiBackdrop + Modifier.couiBackdrop（背景源）。时长编辑已改数字输入，不再用 Slider
- 启动图标（beta.4 修复）：前景矢量里的圆一律用双半圆弧无歧义画法（直径两端点起笔，如 `M44,54 a10,10 0 1,0 20,0 a10,10 0 1,0 -20,0 Z`），不要用 `a…0.01,0` 近整圆弧简写（圆心有两种解析，启动器会把圆心解析到起点上方造成错位）。图标预览图必须由 APK 内矢量真实渲染：`python3 tools/render_icon_preview.py <apk> <out.png>`（脚本用 aapt2 dump 提取 APK 内 pathData 按 SVG 弧线公式渲染，禁止手绘冒充）
- 启动图标（beta.5 缩小）：整体图案以中心 (54,54) 等比缩至 0.78 倍（眼睛宽 56→43.68、虹膜 r10→7.8、瞳孔 r5→3.9、闪亮中心 (71,37)→(67.26,40.74) r6→4.68、描边 4.5→3.5），保持同心居中且在 66dp 安全区内
- 岛参数（beta.5）：smallIslandArea 补 `imageTextInfoLeft`（图标左 + textInfo.frontTitle=提示语，模板库结构；EMAS 指南示例仅 picInfo，故同时保留 picInfo 兜底）；诊断日志每次 showRest 打印 frontTitle/title/content/pic 摘要与自定义页双形态预览对照
- 底栏拖动（beta.6）：拖动放大倍数 = 页宽px / 单项宽px（`pagerState.layoutInfo.pageSize / (barWidthPx/3)`，栏宽由 onSizeChanged 实测），指示器与手指 1:1；松手速度 >900px/s 按方向翻页，否则吸附最近页。旧 1:1 喂 scrollBy 时指示器只跟 1/3，平板上滑满栏宽也翻不了一页。底栏尺寸：Medium（平板竖屏）高 42dp/限宽 360dp/底距 18dp，Compact 高 44dp/限宽 380dp/底距 14dp（均叠加 navigationBarsPadding），内容底部留白 96dp；Expanded 导航轨未改
- 底栏重设计+方向（beta.7）：beta.6 的 42dp×360dp 被真机评太扁太长且竖屏仍太靠下，改为居中胶囊高 52dp、Medium 限宽 310dp/底距 32dp、Compact 限宽 320dp/底距 26dp、字 14sp、指示器内边距 5dp，内容留白 Medium 124dp/Compact 116dp。方向符号修正：右滑去右页、下滑去下页（`scrollBy(+delta*factor)`，beta.6 的负号使指示器与手指反向）；速度吸附同步翻转（正速度去下一页）。导航轨同步改方向并补跟手放大（factor=页宽px/单项高px，项高由 LocalDensity 换算），尺寸未改
- 颜文字拓展（beta.7）：颜文字 14→42（新增 X岛/A岛揭示板经典 2ch 系 28 个，如 (´・ω・`)、(ﾟ∀ﾟ)、(´∀`)、(・∀・)、(´_ゝ`)、( ˘ω˘)ｽﾔｧ、_( :з」∠)_，长度约 ≤10 字以适配 20 字提示语上限），符号 16→32（新增 ✩☁❄☂♨❧◐◑●○◆◇♠♣♦❖）；面板 Column 限高 560dp + verticalScroll 防溢出
- 步进器+磁贴+开机自启（beta.8）：符号删 ❄（真机渲染为彩色 emoji，余 31 个）。时长输入改为一体胶囊步进器（48dp 高、单边框、分隔线、数字区 64dp、加减区各 44dp、单位定宽 36dp 使两行对齐；旧版圆按钮+独立框间距不对称且单位字宽致错位）。新增 QS Tile `TimerTileService`（BIND_QUICK_SETTINGS_TILE + ACTIVE_TILE，图标 ic_stat_eye，STATE_ACTIVE=计时中，点按 start/pause 与主页同语义，TimerEngine.start/pause/stop 调 requestListeningState 同步；设置页新卡用 StatusBarManager.requestAddTileService（API33+）一键添加，低版本提示手动编辑）。新增 Prefs.bootAutoStart（入备份 JSON）：设置页增强卡内开关，仅 rootEnhance 开时可用（关增强自动关并整行 alpha 0.4 门控，COUI Switch 无确认的 enabled 参数故用守卫实现）；BootReceiver 在 BOOT_COMPLETED 且双开关开时直接 TimerEngine.start（恢复语义、不清累计），开机不跑 su 检测避免授权框卡广播，root 可用性在开启增强时已检测。顺带 TimerService 前台通知小图标改 ic_stat_eye 与岛通知统一
- 底栏图标化+岛图标左位（beta.9）：底栏按真机参考图改图标上文字下（新增矢量 ic_nav_home/ic_nav_custom/ic_nav_settings，24dp 描边，cairosvg 渲染目检过；Image+ColorFilter.tint 按选中着色），高 54dp、限宽 288dp（原 52dp×320/310dp），指示器内边距 4dp，拖动逻辑不变，导航轨未改。岛：displayTitle 去掉 emoji 标题前缀（预览同源同步）；真机截图核实展开卡左侧位渲染的是通知小图标（ic_stat_eye 几何），故 Emoji 选择时小图标改 emoji 字形位图（透明底 emoji alpha，系统按 alpha 着色，状态栏同步剪影），相册/默认仍 ic_stat_eye + pic 左槽位；诊断日志 smallIcon=emoji-glyph/ic_stat_eye
- 岛小图标回退+发布准备（beta.10）：真机截图证实 emoji 字形小图标被系统单色着色成两块黑团（👀 剪影），观感奇怪，故小图标统一回 ic_stat_eye（emojiGlyphBitmap 已删），自定义 emoji/相册图只走 pic 左侧槽位，标题仍只显示提示语；自定义页提示文案与预览说明同步。发布准备：app/build.gradle.kts 接线 release signingConfig（读根目录 keystore.properties，gitignore 排除，缺失时 release 不签名）、BUILD_DATE 改构建时动态日期；.gitignore 补 .kotlin/*.apk/*.aab；README 补磁贴/开机自启/图标底栏；本地 git init 并暂存 36 个文件（未提交，待仓库信息确认）
- 展开态重设计（beta.11）：标准模板展开卡左侧为系统小图标位（只单色着色），彩色自定义图标无处可放，故改 DecoratedCustomViewStyle + RemoteViews 自定义视图（res/layout/notif_rest.xml 展开 56dp 圆形图标+两行字+进度条+跳过按钮、notif_rest_small.xml 收起 40dp；图标位图 circleCrop 圆形裁剪，与 islandIcon 同源；文字色 values/values-night 双套）。代价：去掉 ProgressStyle/Live Update 升格层（promoted 要求系统样式）。岛参数按 EMAS 官方示例补 islandFirstFloat=true，imageTextInfoLeft 内 textInfo 与 miui.focus.paramtextInfo 双写（官方示例用后者键名）。设置页：ON_RESUME 刷新权限状态（permTick + LifecycleEventObserver），新增「焦点通知（超级岛）」引导行（系统未允许时岛参数被忽略退化为普通通知，EMAS filterWhenNoPermission 说明）
- 岛按钮修复+暂停N分钟（beta.12）：真机证实 HyperOS 岛/焦点渲染绕过自定义视图，beta.11 把按钮只放自定义视图导致展开态无按钮、且展开只剩 baseInfo 两行。故恢复标准动作按钮（跳过休息+暂停N分钟并列，请求码 2002/2004），自定义视图内按钮移除防重复；bigIslandArea 补 actions 引用数组（{"action":"miui.focus.action_skip/pause"}，据 HyperIsland ToolKit SimpleActionRef 序列化），miui.focus.actions 字典补 action_pause；smallIslandArea 改左右分侧（A 区只放 pic、B 区 imageTextInfoRight type=2 放提示语）；诊断日志新增 island param json 全量输出。暂停N分钟：Prefs.pauseMinutes（默认 30，1-480）+ pausedUntilWallMs 墙钟恢复时刻；TimerEngine.pauseFor（休息中暂停视为休息完成、停 FGS、RTC 闹钟 1002 唤醒恢复）/resumeFromPause/onPauseResume，start/stop 清暂停态，reconcile 优先处理暂停（跨重启重排），开机自启不覆盖暂停；主页新增「暂停计时」卡（NumberInputRow 调时长+暂停按钮+倒计时/立即恢复），岛预览改双并列按钮与胶囊左右分侧
- 路线纠正（beta.13）：beta.12 真机证实带自定义视图时 HyperOS 只渲染 baseInfo 两行（图标/按钮全丢），且查证小米超级岛大岛渲染需开发者平台注册+证书指纹白名单+场景预审+正式包审核（IT之家/EMAS 官方流程），未注册应用只能走 Android 16 Live Update 原生路线（HyperOS 3.1+ 超级岛基于此，XBlocker 等开源实现同此路线）。故删除自定义视图（布局/颜色资源与 customIconBitmap 一并移除），恢复标准模板+ProgressStyle+promoted ongoing（beta.10 前已证可渲染芯片+进度+按钮），miui.focus.param 保留待授予后生效，诊断日志新增 promoted= 标记；岛预览改按真机渲染（青绿圆+深色眼睛芯片）；设置页新增「实时通知（Live Update）」权限行（canPostPromotedNotifications 检测，点开通知设置），焦点通知行改开通知设置页
- 右侧大图标位（beta.14）：Liu 2026-12-02 确认彩色自定义图标放右侧（最不麻烦的方案）。builder.setLargeIcon(islandIcon(ctx))（与岛 pic 同源四种选择，纯文字为 null 不设），展开态右侧渲染；左侧仍为系统单色芯片，岛 pic 槽位保留待小米授予后左侧生效。岛预览展开态右侧补 CustomIconPreview（与 islandIcon 同源），胶囊预览不变
- 暂停恢复改休息+超级岛联调预置（beta.15）：resumeFromPause 改为直接进休息阶段弹岛（不再恢复工作计时，主页按钮改「立即开始休息」、文案同步）；官方接入流程查证（dev.mi.com pId=2131/2132）：最低成本路径=注册小米开发者（1-3 工作日审核）→创建应用并上传包体→开通超级岛服务+配置指纹证书（正式+测试）→场景预审+正式方案审核→设备白名单联调（OAID，最多 10 台、30 天有效，白名单设备不校验本地构建权限）→提交正式包上线验证。清单预置 meta-data com.xiaomi.xms.APP_ID（占位 A2EL_APP_ID_TBD，注册后替换）与 BUILD_TYPE_DEBUG=true；岛参数已按官方模板（business/param_island/bigIslandArea/smallIslandArea 齐全），授予后大岛只显示 A 区自定义图标+提示语+actions 双按钮，无应用图标；未授予时 Live Update 兜底（芯片+右侧大图标）
- beta.15 重编（同版本号，Liu 2026-12-02 要求）：ProgressStyle 加 setProgressTrackerIcon（与岛 pic/大图标同源的自定义图标）+ setStyledByProgress(true)，让展开进度线带自定义图案；按钮轮廓为系统模板渲染、应用无法改样式。胶囊（Live Update 升格）左侧是系统小图标单色芯片，彩色自定义图在胶囊左只能经小米岛 smallIslandArea pic（已发送，授予后生效）；beta.11 的彩色胶囊是焦点通知 tickerPic 渲染，但那条路线展开只剩 baseInfo，故保留 Live Update 为主路线。重编前 version.properties 手动回退到 15 以保持 beta.15 版本号（构建后自动变 16）
- beta.15 重编2（同版本号，Liu 2026-12-02 澄清）：自定义图标要显示在胶囊左侧位（黄圈），非进度线。实现动态小图标 smallIconFor：emoji 用字形 alpha 剪影（emojiGlyphBitmap）、相册图用亮度转 alpha 剪影（gallerySilhouetteBitmap）、默认/纯文字用单色眼睛，失败回退眼睛；胶囊黑底呈白色剪影、展开芯片青绿底呈深色剪影，彩色原图仍在右侧大图标位+岛 pic。去掉跟踪图标，进度线改每秒推进：showRest 加 progressSec 参数，TimerService 新增 1 秒 restProgressRunnable（仅亮屏休息阶段）调 IslandNotifier.updateProgress。按钮轮廓仍为系统模板（应用无法改）。version.properties 再次回退 15
- 0.9.5-beta（Liu 2026-12-04，可能最后一个测试版；重编按截图反馈）：铃声改名通知音；预设音多元化八种（叮咚/水滴/风铃/木鱼/钢琴/鸟鸣/拨弦/颂钵，均≤1秒）；长提示语胶囊滚动（定宽窗口按显示宽度取字+ticker/shortCriticalText 同源，展开标题完整）
- 0.9.4-beta（Liu 2026-12-03 定版；重编按截图反馈）：休息开始/结束提醒反馈（振动 5 预设+自定义节奏文本，铃声内置短音预设 5 种≤1秒+系统选择器自定义，两时点各独立开关可同时开；feedbackStart/feedbackEnd）；卡改名「音效」，试震/试听改小按钮，删圆环内提示文字；重编2：铃声改 MediaPlayer+setPreferredDevice（连耳机只走耳机），预设音重合成更柔和（低频+余弦淡入）
- 0.9.3-beta（Liu 2026-12-03 主聊天需求；重编改交互）：主页未启动一次性本轮时长（计时器数字直接可编辑，Prefs.oneOffWorkSec 只作用本轮，advance/stop/resumeFromPause 清零，下一轮恢复自定义时长）
- 0.9.2-beta（Liu 2026-12-03 12:35 定版）：息屏过久弹岛询问（工作阶段息屏≥阈值默认1分钟且有累计时，亮屏弹岛问继续/重新计时，15秒超时默认继续；设置「息屏处理」卡可关+阈值1-30分钟；Prefs.longOffPrompt/longOffThresholdMin 含备份）
- 0.9.1-beta 重编2（同版本号，Liu 2026-12-03 11:40 定版）：小图标改实心环（外9.0/内5.0 evenOdd）+四角星放大1.1倍（半径4.18，圆心19.8,4.4）
- 0.9.1-beta 重编（同版本号，Liu 2026-12-03 11:26 定版）：小图标换圆环（圆心10.6,13.4 半径7.5 线宽3.0）+右上四角星（圆心20,4.6 半径3.8 不重叠），替代单独四角星（易与 Gemini 类 AI 图标混淆）；磁贴/胶囊/芯片/前台通知共用 ic_stat_eye 自动同步
- 0.9.1-beta（Liu 2026-12-03 11:05）：关于头像换 GitHub 实际头像（github.com/Charles-or.png 拉取 256px 存 drawable-nodpi）；横屏/中宽双列改顺序分列（前半左列后半右列，弃奇偶交错）；versionName 0.9.1-beta
- 0.9-beta（正式版类，Liu 2026-12-03 10:50 定版）：提示语预设「眨眨眼睛」→「闭上眼睛」；关于页加作者 Charles（头像 drawable-nodpi/author_avatar.jpg，点按打开 github.com/Charles-or）；去除调试功能（测试短间隔 testMode、诊断卡与 DiagLog 日志全删；测试弹岛保留，入口移到自定义页预览卡）；versionName 改 0.9-beta 走 release 构建（正式密钥未就绪时暂用 debug 密钥签 release 包，发版前换正式密钥）
- beta.17（收尾版，Liu 2026-12-03 00:41 定版灰线保留）：岛预览与真机对齐（内容行「剩余」同源、灰线、右侧图标圆角方形、胶囊白星无圆、删图标下独立剩余行）；设置权限行合并（焦点通知并入「岛式提醒（实时通知）」一行，平板不冗余）；设置/自定义解释文字精简（诊断、增强、测试间隔、Emoji/纯文字/相册提示改用户话术）；删冗余（IslandIconPreview 无用参数、smallIconName 变量内联）
- beta.16 重编4（同版本号，Liu 2026-12-03 00:24 选定方案D 四角星）：小图标换四角星实心矢量（闭眼微笑实心镂空小尺寸看不清弃用）；进度段色改 alpha=1（0x01000000，全透明被 HyperOS 回退系统粉色主题色，Liu 截图实测）
- beta.16 重编3（同版本号，Liu 2026-12-03 00:07 澄清不要大倒计时、保自定义图标、「剩余」小倒计时够了）：弃 MetricStyle，ProgressStyle 段色全透明保升格+右侧图标；内容行改「看向 6 米外 · 剩余 0:XX」由 TimerService 每秒重发走字（仅亮屏休息期）；预览按 Liu 定版效果（「剩余」在自定义图标正下方右对齐）；真机模板文字只能在内容行，故真机倒计时在内容行内走字，位置与预览不同已向 Liu 说明
- beta.16 重编2（同版本号，Liu 2026-12-02 22:08 澄清「剩余」行以自定义图标为基准右对齐、预览与真机保持一致、不用表头计时器）：预览「剩余」移入右侧图标列下方右缘对齐；真机改 MetricStyle 非关键指标（METRIC_INDEX_NONE，倒计时进正文区保大图标位，胶囊不显倒计时）；透明 ProgressStyle 方案弃用（未交付）
- beta.16 重编（同版本号，Liu 2026-12-02 21:57 反馈）：笑脸五官加粗（闭眼弧/微笑弧加宽加深，64px 渲染可辨）；MetricStyle 真机倒计时占右侧吞大图标，改回 ProgressStyle 且段色全透明（进度条不可见、保升格与右侧图标，进度静态 0）；预览删「剩余」行
- beta.16（Liu 2026-12-02 21:18 决定升版）：MetricStyle 删进度条 + 闭眼微笑脸小图标（方案14，evenOdd 镂空矢量，胶囊/展开/磁贴/前台通知共用）；构建指纹 9,425,266 字节 md5 2c05cf3b9225956bedae7cc2d22b6bf6，versionCode 16
- beta.15 重编3（同版本号，Liu 2026-12-02 要求删进度条+展开左应用图标右自定义）：ProgressStyle 换 MetricStyle（Metric.TimeDifference.forTimer 倒计时+FORMAT_CHRONOMETER，critical metric 供胶囊显示，系统自动走字），删除 TimerService 每秒进度 runnable 与 updateProgress；小图标固定 ic_stat_eye（展开左应用图标、胶囊同为眼睛轮廓，动态剪影函数删除）；右侧大图标位自定义原图不变；预览去进度线改倒计时文字。胶囊与展开左共用小图标位无法分离，彩色左置仍需小米岛授予（岛 pic 独立槽位）。MetricStyle 在 HyperOS 的胶囊/展开渲染待真机确认，若不升格则回退 ProgressStyle
- 岛图标位置（beta.6）：去掉 `setLargeIcon` 与 bigIslandArea B 区顶层 picInfo、smallIslandArea 顶层 picInfo（都会在展开卡右侧渲染）；自定义图标只进左侧槽位（imageTextInfoLeft.picInfo / tickerPic / aodPic）。小图标改单色矢量 `ic_stat_eye.xml`（白眼轮廓+虹膜点，透明底）并 `setColor(0xFF2E9E8B)`：通知小图标系统只取 alpha 着色，全彩 PNG 的 alpha 是整块圆角方形，真机上被染成黑方块（Pad 截图左上角）。textInfo/baseInfo/通知文案统一为标题+「看向 6 米外，放松 X 秒」；岛预览展开态按真机卡形状（左图标+两行字+进度线+整宽跳过按钮）
- 颜文字面板（beta.5）：自定义页提示语卡内「颜文字与符号预设」默认折叠，点开 Dialog 面板点选追加到提示语末尾（上限放宽至 20 字）
- 本机离线构建：`bash ~/workspace/tools/build_loop.sh ~/workspace/a2el :app:assembleDebug`（自动把缺失依赖下载到 localrepo）

## 命令

```bash
./gradlew assembleDebug    # 调试包（debug 签名，文件名 A2EL-0.1.0-beta.N-debug.apk）
./gradlew assembleRelease  # 正式包（需配置 release 签名，见下）
```

compileSdk 37.1，targetSdk 36（选用 36：Live Update 等 API 已完备且行为稳定，
更新的 API 在运行时按 SDK 版本门控），minSdk 31。

## 版本号规则

- `version.properties` 里的 `BUILD_NUMBER` 即构建号 N；`versionCode = N`
- 0.9-beta 起按正式版类管理：`versionName` 在 `app/build.gradle.kts` 手工定版（如 `0.9.1-beta`），release 构建无 `-debug` 后缀（debug 构建仍自动加 `-debug` 后缀）
- 0.1.0-beta.N-debug 为 0.9 之前的调试版规则，已停用（仅历史记录）
- 每次成功执行 assemble 后，构建脚本自动把 BUILD_NUMBER +1，下一次编译得到新版本号
- 设置页「关于」显示版本号 + 构建日期，方便确认没装错版

## 签名

- 首包用 debug 签名交付自测
- 正式 release 签名：用 `keytool -genkeypair -v -keystore a2el-release.keystore -alias a2el -keyalg RSA -keysize 2048 -validity 10000` 生成密钥
- 密钥文件与密码只放本机（`keystore.properties`），已在 `.gitignore` 排除，**不要提交到 git，不要外传**
- 在 `app/build.gradle.kts` 的 signingConfigs 中读取 keystore.properties 配置 release 签名

## 体积

debug 与 release 均开启 minify + 资源压缩。最终体积以构建报告为准。
