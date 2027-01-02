# Rime Breakout 3D

<p align="center">
  <img src="logo.png" alt="Rime Breakout 3D 游戏商标" width="180" height="180">
</p>
<p align="center">
  <img src="engine_logo.png" alt="Rime Physics Engine 引擎标识" width="240">
</p>

> **游戏商标 / 启动图标**：[`app/src/main/assets/game_logo.svg`](app/src/main/assets/game_logo.svg)（512×512 SVG，深色砖块 + 蓝色球体 + 橙色挡板 + 右下角 RIME 引擎徽记，浅灰圆角底；README 高清展示 [`logo.png`](logo.png)），v5.0 起同时作为 Android 启动图标（mdpi / hdpi / xhdpi / xxhdpi / xxxhdpi 全密度）；右下角常驻引擎标识原件为 `rime-logo-dark.svg`，README 展示 [`engine_logo.png`](engine_logo.png)。

使用 [Rime Physics Engine](https://github.com/WHTZwsh/rime-physics-engine) 开发的 Android 3D 打砖块游戏。球体在真实重力下沿桌面滚动，与砖块、运动学挡板、侧壁及后壁发生带库仑摩擦、恢复系数与角动量传递的碰撞；引擎内部以 120 Hz 子步 + 顺序冲量求解。渲染支持 **OpenGL ES 3.0** 与 **Vulkan 1.0** 两套后端，可在游戏设置中即时切换。v2.0 起支持**扩展模组**，模组可改写场景、玩法、计分、HUD 与设置界面；v2.1 起支持在设置中直接**导入模组包**，并新增**积分跳字**与图标式设置按钮；v2.2 增加跳字圆体与可调配描边样式、优化连击机制并提升 Vulkan 渲染性能；v2.3 改为打包圆润字体文件（真正生效）并加入实时预览，Vulkan 改为实例化批量绘制大幅消除卡顿；v2.4 修复积分跳字文字偏右与首帧错位问题；v3.0 将 UI 重做为标准原生 Material Design 3（MD3 / Material You）风格并模块化拆分，同时为 GLES 路径引入实例化合批、消除每帧 Java 分配；v3.1 修复 GLES 3.0 实例化建模消失、按钮黄色轮廓与设置弹窗错位问题；v3.2 同步 Rime Physics Engine 0.3.0（连续碰撞检测、静/动摩擦分离与滚动阻力、距离关节）；v3.3 / v3.4 新增挡板滑动残影与程序化无尽关卡，修复「关于」页「检测新版本」按钮被裁剪隐藏的问题、恢复并增强进入游戏自动检测更新，并新增 GitHub API 限流时的网页自动回退；**v4.0 使用 Rust 重写游戏核心（物理状态机、无尽关卡生成、挡板残影、粒子特效与场景打包），物理求解直接在 Rust 内部调用 Rime Physics Engine 0.4.0 实例，不再逐次跨 JNI 操作物理刚体**；v4.1 同步 Rime Physics Engine 0.4.0，`RimeWorld` 新增运行时休眠 / 热启动开关，关闭休眠时立即唤醒已休眠刚体；v4.2 同步 Rime Physics Engine 0.5.0（经典物理定律套件），并按 Clean Material 3 重构全部界面；**v4.3 同步 Rime Physics Engine 0.6.0（射线投射 / 点查询 / 传感器刚体 / 碰撞过滤），移除全部内置模组（仅保留 zip / 目录导入），新增界面主题系统（Hyper UI / Clean Material 3 / Inked comic panels 三种风格 + 5 种主题色）、进入游戏时检测更新开关，并更新光影模型；v4.4 修复主题切换：重做三套风格预览缩略图绘制、修复强调色对比色计算（onFor 两分支同色导致按钮文字发黑）、主题切换改为先断开旧面板引用再同步重建（不再依赖 dismiss 异步回调时序，修复切换后设置面板无法打开/界面打不开）；**v4.5 按三套设计规范重做界面并修复点击无响应：上网研究 Hyper UI（Tailwind 组件风格）、Clean Material 3（浅色 Material You）与 Inked comic panels（印刷漫画）的视觉规范，重写 Theme/Md3/SettingsUi 全部令牌与组件（M3 按 accent 生成粉调表面与胶囊控件；Comic 新闻纸网点 + 3px 墨线 + 硬阴影 + 红/黄/蓝油墨 + 方形 Segmented/Switch；Hyper 白卡片 1px 灰边 8px 圆角），风格卡片改为两列网格；主题切换改为同一 Dialog 内重建内容（不再 dismiss/show，post 到下一帧），并用 Robolectric 原生渲染逐项验证点击 / 触摸分发 / 重新打开；**v4.6 将设置入口改为右上角纯三横杠菜单（无背景形状），并新增「灵动视效」开关，开启后启用弹性按压、卡片交错入场、对话框弹出回弹、开关弹性过渡与 HUD 脉冲动效；**v4.7 修复 UI 与灵动视效的动画状态竞态、触摸监听覆盖、主题连点闪白、HUD 高频抖动与菜单按下对比度问题，重写动效生命周期管理并扩充 12 项自动化回归测试；v4.8 将设置面板改为左右双栏（左侧分类列表、右侧选项内容），并在游戏界面右下角常驻显示引擎 logo +「RIME / 霜砖 · BREAKOUT」字样（无关闭按钮、无设置开关、触摸穿透）；**v4.9 将右下角常驻标识替换为资料库原版 `rime-logo-dark.svg`（RIME 双菱形图形 + RIME 字样 + PHYSICS ENGINE），并以独立顶层面板窗口（`TYPE_APPLICATION_PANEL`）挂载，层级高于 Activity 与所有应用内 Dialog 及其变暗遮罩，应用打开即常驻且不被任何界面覆盖遮挡；v4.10 将标识缩小至 108dp 宽并移除全部底衬/卡片，改为透明背景直接显示原版 logo；**v4.11 修复横屏小高度下「外观与显示」双栏设置的内容裁剪/穿模：MaxHeightScrollView 与新增的 MaxHeightLinearLayout 同时尊重父级 AT_MOST 高度上限，左右两栏共用同一滚动上限并可独立滚动，对话框总高、顶栏与底部「关于 / 关闭」操作栏在横屏下完整显示；**v4.12 修复「外观与显示」三张风格预览缩略图左上角/左下角被卡片大圆角轮廓裁切（穿模）的问题：风格选项卡片圆角按 Hyper 10dp / MD3 16dp / Comic 2dp 收敛，卡片内边距增至 6dp，预览缩略图自身改为圆角裁剪且四周留白，三风格 × 竖/横屏下预览图完整显示；**v5.0 启用资料库提供的官方游戏商标 SVG（砖块 / 蓝球 / 橙色挡板 + RIME 徽记），将其设为 Android 启动图标（全密度 mipmap）并在本 README 顶部展示；**v5.1 修复长时游玩闪退风险与 Comic 细节，并把「关于」与检测更新并入设置左侧列表（右侧上方官方 logo+字样、下方关于内容与检测更新入口）；**v5.2 解决 logo 模糊（右下角引擎标识改为原版 SVG 矢量 `rime_logo.xml`、关于页官方商标改用 1024×1024 高清 PNG），在「画面」设置新增显示帧率、帧率上限（30 / 45 / 60 / 不限）与渲染清晰度（流畅 / 均衡 / 高清 / 超清），并接入帧槽节流、低辉光着色器短路、跳字 ticker 节流与无三角函数背景抖动哈希以改善卡顿；**v5.3 修复右下角引擎标识被屏幕边缘裁切（`Gravity.BOTTOM|END` 窗口 x/y 内缩方向修正、移除 `FLAG_LAYOUT_NO_LIMITS`）、积分跳字字体/描边颜色 chip 换行裁切（改为等分单行布局）与帧率调节精度/线程安全（帧槽容差与相位对齐、跨线程同步、HUD 初始占位文本）；**v5.4 修复球在墙角/挡板夹缝中偶尔卡住（低速与非有限速度主动救援 + 连续位移停滞检测，自动朝砖块场重新发射且不扣生命），将灵敏度上限由 2.5× 提升至 4.0×，在「操控」新增 6 色挡板颜色自定义（持久化并联动 GLES/Vulkan 挡板本体、点光源与残影），将挡板残影改为 10 时间片按扫过距离拉伸、继承挡板色与二次衰减的真实运动模糊，README 顶部展示游戏商标与引擎标识图片，并全仓修复 `clampf` 非有限输入、NaN 灵敏度、`VulkanView` 线程重启竞态、`UpdateChecker` 资源关闭与版本解析溢出等隐患；**v5.5 同步 Rime Physics Engine 0.7.1（真实世界物理套件 + 全语言绑定，并修复 Java `RimeWorld.wrap(long)` 所有权包装），将设置中的模组分区改为可折叠卡片（全部展开/收起、重载、卸载、按设置分组、choice 自动换行），模组加载器升级为 API v2（清单 v2 / JSON、依赖拓扑排序、冲突与循环检测、版本约束、资产打包、热重载、卸载、诊断报告与折叠持久化），并大幅扩充 `game` / `scene` / `mod` 脚本接口与内置函数；**v5.6 修复设置中开关按钮在按压与切换动画期间的渲染异常（越界灰黑按压圈、轨道激活色缩成竖条、边框闪烁与瞬间跳位）：三套风格统一改为圆角轨道路径裁剪 + 整体色彩插值、M3 state layer 限制在轨道内且绘制于 thumb 下方、改用 210ms 平滑减速插值且不再依赖「灵动视效」开关，并让整行点击均可切换开关；**v5.7 进一步按原生 Material 3 规范打磨开关细节：开态轨道去除多余描边、仅关态保留 1dp outline 并随过渡淡出，thumb 增加 1dp elevation 柔和阴影、40dp 规范态层裁剪在 View 内，三套风格 View 均扩展至 48dp 最小触摸目标，Hyper 轨道补淡描边、Comic 轨道与硬阴影居中，设置开关行新增整行 ripple 反馈；**v5.8 同步 Rime Physics Engine 0.8.0（移动实体动作优化器 + 5 个新增物理定律，C ABI 140 个导出函数，全语言绑定与 Android 双 ABI 同步），`ModManifest.CURRENT_ENGINE` 升至 `0.8.0`；**v5.9 在「外观与显示」新增「应用图标」设置项，可在深色 / 浅色两套启动图标间切换并持久化（通过 `activity-alias` 与 `setComponentEnabledSetting` 实现原生图标切换，默认深色）；**v5.10 默认启动图标改为亮色（浅色）图标，优化「关于」页面文案与排版并使其随当前语言切换（中 / 英），语言设置新增「跟随系统」选项（`0 中文 / 1 English / 2 跟随系统`，持久化并识别系统语言）；**v5.11 在「操控」新增「球体外观」自定义：形状（球体 / 立方体 / 八面体 / 圆环）、8 种颜色与 0.16–0.42 球体大小滑块，半径变化同步更新物理球体形状 / 质量 / 转动惯量与碰撞 AABB 且保留当前关卡进度，形状与颜色经场景尾部设置槽同时驱动 GLES 3.0 与 Vulkan 后端（碰撞仍按球体计算）；**v5.12 将可调球体形状扩展至 10 种：新增圆柱体、圆锥体、胶囊体、星形（星形八面体）、正二十面体与钻石（双锥），GLES 3.0 与 Vulkan 1.0 同步新增程序化网格（外接半径统一 0.5），设置中的形状选择改为三列换行网格并按英文词长自适应字号（含漫画主题大写与字距），形状编号夹紧上限同步提升至 9**；**v6.0 全面适配 Rime Physics Engine 1.0.1，调用引擎全部核心接口与功能**：10 种球体形状改为真实物理形状（球 `Sphere`、立方体 `Box`、八面体 / 圆锥 / 星形 / 二十面体 / 钻石为 `ConvexHull` 点集资产、圆柱 `Cylinder`、胶囊 `Capsule`、圆环为 12 球 `Compound` 复合体），质量 / 转动惯量由引擎按真实形状计算；新增「物理」设置分类（三角网格地面 `TriangleMesh` + BVH、连续碰撞检测 CCD、接触岛屿并行求解、`raycast` 瞄准辅助线、`debug_lines` 物理调视线框），Rust 核心自动在发球 / 过关时保存引擎快照 v4 检查点（含形状资产）供模组回退；`com.rime.physics` 绑定与引擎 1.0.1 的 177 个 C ABI / 全部 JNI 入口同步，`ModManifest.CURRENT_ENGINE = "1.0.1"`，模组 `game.*` 新增引擎 1.0 接口（圆柱 / 胶囊 / 凸包刚体、铰链 / 滑动 / 固定 / 球窝 / 弹簧关节、`raycast` / `raycastAll` / `pointQuery` / `overlapSphere` / `overlapAabb`、材质 / CCD / 过滤 / 传感器、并行、重定位、调视线框、检查点回退），物理围墙加高避免非球体被砖块弹起后越墙飞出，APK 为 v6.0（versionCode 48）**；**v6.1 同步 Rime Physics Engine 1.1.0（全形状族 CCD：扫掠球目标端扩展至三角网格 / 凸包 / 复合体，`com.rime.physics` 绑定与 Android 双 ABI `librime_jni.so` 同步，`ModManifest.CURRENT_ENGINE = "1.1.0"`，新增 `tests/v61_tests.rs` 2 项回归，APK 为 v6.1 / versionCode 49）**；**v6.2 修复球体手感与适配 120FPS：球体锁高（重力缩放为 0、每帧固定高度与零垂直速度，不再被撞飞）、球体去旋转（角速度归零、姿态固定，发射后不再自转）、侧撞不再瞬移（救援只改速度不搬位置），帧率设置新增 120 档并按显示刷新率申请高刷模式，帧槽容差随帧间隔动态收缩（120fps 下 2.78ms），新增 `tests/v62_tests.rs` 4 项回归（Rust 25 项），APK 为 v6.2 / versionCode 50**；**v6.3 图标与渲染修复：应用图标改为自适应矢量图标（mipmap-anydpi-v26 + VectorDrawable 前景，任意分辨率清晰）并重绘全密度 PNG；球体改为物理滚动旋转（按位移与半径积分姿态四元数，发射移动即滚转、静止不空转）；Vulkan 修复交换链每帧重建与呈现模式导致的严重卡顿/抽帧（FIFO 呈现、按请求尺寸判定重建、忽略 SUBOPTIMAL、复用行缓冲）并改进帧调度精度；新增内置「插帧」开关（60Hz 固定步长模拟 + 渲染插值，位置线性插值 + 姿态球面插值），新增 `tests/v63_tests.rs` 2 项回归（Rust 28 项），APK 为 v6.3 / versionCode 51**；**v6.4 新增「滑块长度」与「发光强度」两个调节项：「操控」分区新增滑块长度滑条（挡板半宽 0.55–1.55，步进 0.05，默认 0.95），实时更新挡板运动学刚体的碰撞盒 / 质量惯量 / AABB，并按 `limit = TABLE_HALF_X - halfX - 0.15` 同步触摸映射、最大位移、越界回收、残影宽度与关卡重载，经场景尾 `TAIL_PADDLE_HALF_X`（第 16 槽）同时驱动 GLES 3.0 与 Vulkan 1.0 挡板网格；「画面」分区新增发光强度滑条（0%–200%，步进 10%，默认 100%），场景尾 `TAIL_GLOW` 由开关量改为连续强度（受动态光影开关门控），GLES 点光源 / 自发光与 Vulkan `setLighting` 连续缩放，场景打包 `FLOATS` 扩至 4084，新增 `tests/v64_tests.rs` 4 项回归（Rust 32 项），APK 为 v6.4 / versionCode 52**；**v6.5 新增「抗锯齿」开关与「抗锯齿强度」调节（2× / 4× / 8× MSAA）：GLES 3.0 路径经多重采样渲染缓冲 + `glBlitFramebuffer` 解析到默认帧缓冲，Vulkan 1.0 路径在渲染通道中启用多重采样颜色 / 深度附件并自动解析到交换链图像（离线 / 离屏路径同样支持），强度变化按设备能力自动回退到支持的采样数，设置持久化到 `antialias` / `aa_samples`，APK 为 v6.5 / versionCode 53**；**v6.6 界面流畅化与插帧、模型分类与反光强度：设置刷新与语言重建合并到 VSync 帧执行，HUD 缩放与积分跳字改用帧率无关指数插值，新增「界面插帧」开关（默认开，`ui_interp`），关闭后走原动画路径；设置侧栏新增「模型 / MODEL」分类，集中管理球体外观（形状 / 颜色 / 大小）与滑块（长度 / 挡板颜色），「操控」保留灵敏度；「画面」新增反光强度滑条（0%–200%，步进 10%，默认 100%，`specular`），经 `GameCore` / `GameSession` / `Scene.TAIL_SPECULAR=17` / Rust C ABI 贯通，GLES 三套着色器与 Vulkan 三套着色器的 `uSpecScale` / `cam.lInfo.z` 统一乘到高光与点光镜面反射；新增 `tests/v66_tests.rs` 1 项回归（Rust 33 项），APK 为 v6.6 / versionCode 54**；**v6.7 修复球体偶尔突然变向并升级模组加载器至 API v3：`regulate_ball` 取消每帧硬性夹紧速度分量，改为每帧限速渐进转向（≤约 2°/帧），停滞救援由 0.32 s 提高到 0.55 s 且位移门槛收紧，救援保留当前朝上方向与横向分量不再固定改写角度；模组清单支持 `api_version = 3`、`permissions`、`homepage`、`license`，新增帧末派发的模组事件总线 `mod.broadcast` / `mod.send`（队列上限 64、每帧 16 条、禁止覆盖内置 hook 名）与 `mod.mods()`，场景新增 `scene.paddleHalfX / specular / ballRadius / ballShape / ballR / ballG / ballB` 字段，`CURRENT_GAME` 升至 `6.7` 并兼容 v1 / v2 模组；新增 Rust 球方向单元测试 4 项（Rust 37 项）与桌面 `mod loader v3 OK`，APK 为 v6.7 / versionCode 56**。

![opengl preview](screenshot_preview.png)

![vulkan preview](screenshot_vulkan_preview.png)

## 下载

- **APK（Android 7.0+，arm64-v8a / x86_64）**：[Releases · v6.7](https://github.com/WHTZwsh/rime-breakout-3d/releases/download/v6.7/RimeBreakout3D.apk)（SHA-256：`a6931b11eb09982b28d51d31686b13afd60f5a602c2379da77c952b7e9b3bde3`）
- **源码归档**：[RimeBreakout3D-v6.7-source.zip](https://github.com/WHTZwsh/rime-breakout-3d/releases/download/v6.7/RimeBreakout3D-v6.7-source.zip)
- 全部版本见 [Releases](https://github.com/WHTZwsh/rime-breakout-3d/releases)。

> 两张图分别是 OpenGL 与 Vulkan 渲染路径在离屏软件渲染器（Mesa llvmpipe / lavapipe）下用同一相机、网格与着色器逻辑生成的场景预览，用于核对构图、配色与两套后端一致性；真机画面另有顶部 HUD、右上角三横杠菜单、右下角常驻引擎标识与模组绘制的场景表面。

## 功能

- **物理**：Rime Physics Engine **1.1.0**（Rust 核心 + JNI；**v6.1 同步 1.1.0 全形状族 CCD**：扫掠球目标端从球 / 盒 / 胶囊 / 圆柱扩展到静态三角网格（BVH + 凸距离黄金分割/二分）、凸包（GJK 距离最小化）与复合体（逐部件分发），恢复扫掠 AABB 预筛与碰撞过滤，C ABI 177 个导出函数与 `rime_abi_version() = 10` 不变；游戏 `ModManifest.CURRENT_ENGINE` 升至 `1.1.0`，Android 双 ABI `librime_jni.so` 同步重建，现有玩法与参数不变；**v6.0 全面适配 1.0.1**：同步引擎 1.0 的 GJK/EPA 通用凸体窄相、完整形状族（圆柱 / 凸包 / 三角网格 + BVH / 复合体）、凸体-网格解析碰撞、铰链与滑动关节（限位 / 马达）、接触岛屿确定性并行、快照 v4（形状资产序列化）、`debug_lines` 调试线框、`rebase` 原点重定位与 177 个 C ABI / JNI 入口；游戏核心按所选渲染形状为球体构造真实物理形状并重算质量 / 转动惯量，物理围墙上沿加高到 8 m 避免非球体被砖块弹起后越墙飞出；新增「物理」设置分类暴露引擎 1.0 开关，模组脚本可通过 `game.*` 调用引擎全部核心接口；**v5.8 同步 0.8.0**：新增移动实体动作优化器（CFL 自适应子步、解析粘性积分、隐式二次阻力稳定、动能感知休眠、速度上限与非有限值守卫）与 5 个物理定律——欧拉刚体旋转方程/角动量守恒（RK4 姿态积分）、伯努利压差升力、理想气体状态方程温度修正空气密度、牛顿冷却定律、斯特藩-玻尔兹曼热辐射定律，全部暴露到 Java `RimeNative` / `RimeWorld` 与 Android 双 ABI `librime_jni.so`；0.8.0 的 C ABI 共 140 个导出函数，默认关闭/为 0，现有玩法行为不变；**v5.5 同步 0.7.1**：完整暴露 0.7.0 真实世界物理套件——12 种材料预设、Stribeck 摩擦曲线、塑性冲击恢复阈值与高速恢复衰减、风场与指数大气密度、Stokes 粘滞与自旋阻尼、马格努斯效应、流体流动/粘滞/可选附加质量、旋转参考系科里奥利/离心力、弹簧-阻尼关节与固定子步，以及 Java `RimeWorld.wrap(long)` 非拥有指针包装修复；v4.3 同步 0.6.0：射线投射 / 点查询 / 传感器刚体 / 碰撞过滤（group/mask）/ AABB 查询等新 API 全部暴露到 Java 绑定，并修复 step 后 AABB 滞后、槽位复用事件丢失等缺陷；v4.2 同步 0.5.0 经典物理定律套件——万有引力、库仑力 / 洛伦兹力、二次空气阻力、阿基米德浮力，默认关闭；v4.1 起 `RimeWorld` 暴露 `isSleepEnabled / setWarmStartEnabled / isWarmStartEnabled`，关闭休眠立即唤醒全部休眠动态刚体）。真实重力 `(0, -9.81, 0)` m/s²、球体 / 盒体碰撞、库仑摩擦、恢复系数、角动量与滚动、休眠与接触事件、热启动（Warm Starting 接触缓存，8 层堆叠稳定不塌陷）、动态刚体拒绝非正密度；v3.2 同步引擎 0.3.0 新增的三类算法并通过全部 Java 绑定暴露：连续碰撞检测（CCD / TOI 子步切分，防高速隧穿）、静 / 动摩擦分离与滚动阻力、距离关节（刚性 / 柔度 + 阻尼）。游戏现有物理参数与玩法保持不变，新能力可供模组与后续关卡按需调用。
- **关卡自动生成 · 无尽模式（v3.3）**：从第 1 关起全部由 `LevelGenerator` 按关卡号确定性程序化生成，不再有固定关卡表上限，可无限通关递进。内置 8 种图案母版循环演化（经典阵列、棋盘星阵、菱形棱镜、对称要塞、正弦光波、环形回廊、箭雨斜列、星云簇团），并随关卡数叠加旋转 / 镜像 / 错位扰动、行数扩展（最多 5 行）、多血量砖块比例与 HSV 平滑配色，保证相邻关卡布局不同、同一关卡重复进入完全一致；球速随关卡平滑递进。
- **双渲染后端**：
  - OpenGL ES 3.0（GLSurfaceView + 内嵌 GLSL 着色器；v3.0 起使用 VAO/VBO/IBO 与 `glDrawElementsInstanced` 实例化合批，不支持实例化时回退逐对象绘制）
  - Vulkan 1.0（原生 C++：`VK_KHR_android_surface` + swapchain + 深度缓冲 + 背景 / 物体 / 地面 / 模组表面 4 条图形管线；128 字节 push constants 逐物体变换，288 字节相机 / 光源 UBO（viewProj、eye、6 盏点光源位置 / 颜色与强度）；背景改为 64 字节 push constants（渐变、辉光、暗角与色调），无纹理采样；SPIR-V 着色器；swapchain 使用 `VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR` 与 SurfaceView 横屏尺寸，避免 Android 预旋转导致的 90° 画面旋转）
  - 设置中切换后立即重建游戏视图，`GameSession` 保留当前关卡、分数、生命、球与挡板状态；设备不支持 Vulkan（`FEATURE_VULKAN_HARDWARE_VERSION`）或初始化 / 连续渲染失败时自动回退 OpenGL 并记住选择。
- **设置（右上角纯三横杠菜单，无任何背景 / 圆形底；v4.8 起左右双栏：左侧分类列表、右侧对应选项内容，底部仅「关闭」；v5.1 起「关于」并入左侧第 7 个分类，适配 360 dp 高度的手机）**：
  - **外观与显示 / APPEARANCE & DISPLAY（v4.3）**：
    - 风格 / Personality：**Hyper UI**（锐利高对比、小圆角扁平卡片、大写分组标题、描边 chip）、**Clean Material 3**（原生 M3 深色基线：无描边 tonal 卡片 16dp、28dp 对话框、M3 Switch / Slider、四类按钮）、**Inked comic panels**（纸底暖色、粗墨描边、右下硬阴影、手绘分镜式预览）三选一，卡片式选择器带程序化预览缩略图与选中角标。
    - 主题色 / Accent：酒红 / 靛蓝 / 橄榄金 / 青绿 / 墨 5 个色圆，选中带对勾；主色实时作用于按钮、chip、开关、滑块与涟漪。
    - 切换即时重建全部界面（设置面板、HUD 胶囊、三横杠菜单、对话框）并持久化。
    - **灵动视效 / Lively motion（v4.6，v4.7 修复）**：开关（默认关，保存在 `rime_ui_theme` 的 `lively_motion`），开启后统一启用弹性按压反馈（chip / 按钮 / 开关 / 强调色点 / 关闭图标 / 三横杠菜单）、对话框弹性弹出、开关弹性过渡、HUD 数值与跳字弹性脉冲；切换主题 / 强调色时仅做无延迟轻量过渡（不重播整页交错入场，避免闪白与点击失灵）；关闭时立即取消全部动画并归位，点击与触摸分发不受影响。
  - **画面 / DISPLAY**：
    - 渲染器：OpenGL / Vulkan，持久化。
    - 动态光影：开 / 关（默认开），持久化；控制球、挡板与粒子点光源的漫反射与高光。
    - **发光强度 / Glow intensity（v6.4）**：0%–200%（步进 10%，默认 100%，持久化到 `glow`）滑块，关闭动态光影时场景发光为 0；生效时经场景尾 `TAIL_GLOW` 连续缩放 GLES 3.0 的点光源 / 自发光与 Vulkan `setLighting` 光源强度。
    - 挡板滑动残影：开 / 关（默认开），持久化（v3.3）；挡板快速滑动时按历史位置插值生成最多 6 层渐变透明拖影（速度门控，慢速或静止不出现），通过场景透明表面通道同时作用于 GLES 与 Vulkan。
    - **显示帧率 / Show FPS（v5.2）**：开关（默认关，持久化），开启后右上角三横杠菜单左侧显示 `N FPS` 胶囊，每 0.5 秒按实际渲染帧数刷新，三风格自动适配配色。
    - **帧率上限 / FPS limit（v5.2）**：30 / 45 / 60 / 不限四档（默认 60，持久化），GLES 与 Vulkan 渲染线程共用帧槽节流；Vulkan 用定时休眠替代忙等，低帧率档位可显著降低 GPU / CPU 负载与发热。
    - **渲染清晰度 / Render quality（v5.2）**：流畅 / 均衡 / 高清 / 超清四档（默认高清，持久化），按 0.65× / 0.80× / 1.00× / 1.25× 设置 `SurfaceView` 固定渲染缓冲尺寸并由系统拉伸到全屏；「流畅 / 均衡」可明显提升低端设备帧率，「超清」为超采样会增加 GPU 负载。
    - **反光强度 / Specular intensity（v6.6）**：0%–200%（步进 10%，默认 100%，持久化到 `specular`）滑块，经场景尾 `TAIL_SPECULAR`（第 17 槽）缩放 GLES 3.0 与 Vulkan 1.0 全部着色器的高光与点光镜面反射项。
    - **界面插帧 / UI interpolation（v6.6）**：开关（默认开，持久化到 `ui_interp`）；开启后 HUD 脉冲、积分跳字位置 / 透明度 / 缩放与弹字入场由对齐 VSync 的指数插值驱动，关闭后使用原有动画。
    - **抗锯齿 / Anti-aliasing（v6.5）**：开关（默认关，持久化到 `antialias`）；开启后 GLES 3.0 与 Vulkan 1.0 使用多重采样（MSAA）渲染，关闭时零额外开销。
    - **抗锯齿强度 / AA strength（v6.5）**：2× / 4× / 8× 三档（默认 4×，持久化到 `aa_samples`），按设备支持的采样数自动回退（GLES 查询 `GL_MAX_SAMPLES`，Vulkan 查询 `framebufferColorSampleCounts` / `framebufferDepthSampleCounts`）；GLES 渲染到多重采样 FBO 后 `glBlitFramebuffer` 解析，Vulkan 通过多重采样颜色 / 深度附件与子通道 resolve 输出到交换链。
  - **物理 / PHYSICS（v6.0）**：
    - **三角网格地面 / Triangle mesh floor**：桌面地面从盒体改为引擎 1.0 的静态三角网格（`add_mesh_asset` + `add_mesh`，BVH 加速 + 解析凸体-三角形碰撞，CCW 朝上为正面），球体与任意形状在地面上走网格窄相；关闭时回到经典盒体地面（默认关，保持原有手感与确定性轨迹）。
    - **连续碰撞检测 / Continuous collision**：为球体形状开启引擎 CCD（球体扫掠 + TOI 子步切分，目标端支持球 / 盒 / 胶囊 / 圆柱），防止高速穿墙；非球体形状自动跳过（引擎 CCD 源仅支持球体）。
    - **岛屿并行求解 / Island parallel solver**：开启引擎 `set_parallel`，接触流形 ≥ 512 时按接触岛屿（并查集连通分量）分发速度 / 位置求解，与串行逐位一致（游戏场景规模小于阈值时无额外线程开销）。
    - **瞄准辅助线 / Aim guide**：READY 状态用引擎 `raycast` 从球心向砖块场发射并计算至多 3 次反弹的轨迹，把采样点以发光球面（场景 surface 通道）绘制在 GLES 与 Vulkan 两条路径上；发球后自动隐藏。
    - **物理调视线框 / Physics debug wireframe**：开启后每帧调用引擎 `debug_lines`（全部刚体 AABB 12 边、球 / 胶囊轴线、接触法线），把每段线段渲染为细长方块叠加在场景上（GLES 与 Vulkan 各自实现，Vulkan 通过新增的 `lines` 参数在 `record_scene` 中绘制）。
  - **操控 / CONTROLS**：灵敏度 `0.5×–4.0×`（步进 0.1，默认 1.0×），持久化；触摸映射与挡板最大速度同步缩放。
  - **模型 / MODEL（v6.6）**：集中管理挡板颜色（6 色）、球体外观（10 种形状、8 种颜色、大小 0.16–0.42，v6.0 起形状即真实物理碰撞形状）、**滑块长度 / Paddle length（v6.4）**：挡板半宽 0.55–1.55（步进 0.05，默认 0.95，显示总宽两位小数，持久化到 `paddle_half_x`），实时改写挡板运动学刚体碰撞盒 / 惯量 / AABB，活动范围 `limit = TABLE_HALF_X - halfX - 0.15` 并同步触摸映射、越界回收、残影宽度与关卡重载，经场景尾 `TAIL_PADDLE_HALF_X` 同时作用于 GLES 3.0 与 Vulkan 1.0 挡板绘制。
  - **积分跳字 / SCORE POPUPS（v2.4 修正）**：修复跳字文字未居中导致整体偏右约半个字宽、边缘被裁剪的问题（`ScorePopupView` 两个 Paint 均设 `Align.CENTER`），并移除首帧手动 `layout()` 与 `setX/setY` 叠加造成的错位跳闪，`style()` 同步测量保证定位尺寸始终与当前字体 / 描边一致；v2.3 起字体改为**打包在 APK 内的三款开源圆润 TTF**（`Varela Round` 圆润、`Lilita One` 胖圆、`Chango` 卡通，OFL 许可，许可证附于 `assets/fonts/OFL-LICENSES.txt`），不再依赖系统 `sans-serif-rounded` 字体族（部分 ROM 无此字体会静默回退导致切换无效）；采用 `ScorePopupView` 双 Paint 真描边（先画圆角描边轮廓再填字色，非模糊阴影）；分区顶部提供 **`+120` 实时预览**，调字体 / 描边粗细（0–12，步进 0.1，默认 4dp，0 关闭）/ 描边颜色（深蓝、黑、青、粉、金）立即可见，所有设置持久化。
  - **模组 / MODS（v5.5 排版与加载器重构，v6.7 升级 API v3）**：顶部为「导入模组 (.zip) / 全部展开（全部收起）/ 重载」三按钮行，下面是 `模组 API v3 · N 个模组 · 加载 X ms` 摘要；每个模组为**可折叠卡片**（点击 ▸/▾ 或标题即可收起/展开，折叠状态持久化到 `mod_prefs.txt`），收起时只显示名称、版本 / 作者 / 分类与独立开关，展开后显示清单文件（`mod.txt` / `mod.json`）、API 版本、加载阶段与耗时、按 `group` 分组的设置项（开关、滑块、选项、文本框、按钮，选项 chip 自动换行不裁切）、错误/警告诊断以及「卸载模组」按钮；开关与设置即时生效并持久化，热重载无需重启。
  - **通用 / GENERAL**：语言 English / 中文，默认 **English**；HUD、状态提示、设置界面即时切换并持久化。**进入游戏时检测更新 / Check for updates on launch（v4.3）**：开关（默认开），关闭后启动与回前台不再自动请求 GitHub，仅保留「关于」页手动检测。
  - **关于（v5.1 并入设置左侧列表第 7 项，v5.2 商标高清化）**：右侧上方居中显示官方游戏商标 `game_logo_hd`（1024×1024 高清 PNG，避免 mipmap 放大模糊）+「RIME BREAKOUT 3D」字样与「霜砖 · 3D 打砖块」副标题；下方卡片依次为当前版本、制作者与开源说明、实时更新检测状态（正在检测 / 已是最新版本 v… / 发现新版本 v… / 检测失败原因）、「检测新版本 / Check for updates」按钮，以及 Release / 引擎仓库入口链接。点击左侧「关于」或更新提示中的关于入口均直达该分区，不再使用底部「关于」按钮或独立关于弹窗。
  - **自动检测更新（v3.3 恢复并增强）**：进入游戏 `onCreate` 自动检测，启动时给出「正在检测新版本…」轻提示；发现新版本弹出更新对话框；已是最新时提示「已是最新版本 vX.Y.Z」；网络失败时提示可在「设置 → 关于」重试（不弹打断式对话框）。若结果返回时已有其它弹窗打开，结果暂存并在弹窗全部关闭后自动补弹；回到前台距上次自动检测超过 3 分钟自动补检一次。**GitHub API 限流自动回退（v3.4）**：GitHub 未认证 API 对每出口 IP 限 60 次/小时，超限返回 403（旧版遇到 403 完全静默，表现为「自动检测没了」）；v3.4 在 API 非 200 / 解析失败时自动回退请求 `https://github.com/.../releases/latest` 网页 302 跳转地址（不占 API 限额），从最终 `.../releases/tag/vX.Y.Z` 解析版本与 release/apk 链接。
  - 弹窗打开期间物理暂停，关闭恢复。
  - v2.0 移除了 v1.9 的自定义背景图片功能（设置项、文件选择器、JPEG 持久化与 GL / Vulkan 背景纹理采样全部删除）；背景由模组化的场景参数控制。
- **扩展模组**：
  - **v4.3 起不再内置任何模组**（极光竞技场 / 连击霓虹已移除，改为文档示例），模组列表初始为空；模组系统本身保留并可加载外部模组。
  - 外部模组放在应用内部目录 `files/rime/mods/<id>/`（`mod.txt` + 可选 `mod.js`、`state.txt`），启动时自动加载；也可在设置中导入 `.zip` 模组包（见下文「导入模组包」）。格式错误或脚本异常的模组被隔离为失败状态，不影响游戏与其他模组。模组开关与设置保存在 `files/rime/mod_prefs.txt`，`mod.get / mod.set` 数据保存在各自 `state.txt`。
  - 模组拥有高权限：可修改球速 / 发射方向 / 挡板 / 分数 / 生命 / 关卡 / 砖块 / 状态机，可替换 HUD 与状态文本，可拦截钩子，可在场景中添加最多 96 个自定义 3D 表面（方块 / 球 / 平面 / 圆盘）与改写背景、辉光、暗角。仅应安装可信来源的模组。
- **更新检测**：
  - 启动进入游戏时异步请求 `https://api.github.com/repos/WHTZwsh/rime-breakout-3d/releases/latest`，解析 `tag_name` 与当前 `versionName` 比较（`major.minor.patch` 数值比较）；有更高版本时弹出「发现新版本 vX，是否跳转更新？」对话框，「前往更新 / Update」跳转对应 Release 页面，「稍后 / Later」关闭；无新版本或网络失败时启动流程保持静默。
  - 关于页手动检测使用同一逻辑，结果始终提示：发现新版本（前往更新 / 稍后）、已是最新版本（确定）、检测失败请检查网络（确定）。
  - 依赖 `android.permission.INTERNET`；使用 `HttpURLConnection`（连接 / 读取超时 6 秒，`User-Agent: RimeBreakout3D-Android`），在后台线程执行，不阻塞渲染与物理；弹窗打开期间物理暂停。
- **玩法**：3 条命；砖块 1–3 点耐久；每次命中 +10，击碎额外 `40 × 最大耐久`，模组倍率同步作用于两项；**积分跳字**：球击中砖块时在被撞砖块旁弹出本次得分增量（如 `+20`），击碎时显示含击碎奖励的总增量并以更大字号与金色高亮，文字随上浮淡出，使用打包圆润 TTF 与独立描边轮廓（仅跳字描边）；OpenGL 与 Vulkan 后端共用同一世界坐标投影；逐关增加排数至 5 排并提高球速（`8.0 + 0.7 × (关卡 − 1)` m/s，上限 12 m/s）；球出界扣命，清空砖块过关；GAME OVER 后点击重开。
- **砖块随机颜色与空位**：
  - 原有阵型规则不变（9 列、行数 `min(3 + 关卡 − 1, 5)`、末行两侧留空、第 3 关起倒数第二行两侧留空），在此基础上每关随机挑选 `3 + ((关卡 − 1) mod 3)` 个有效位置（3 / 4 / 5 个）替换为空，且每个被选中的行最多 1 个空位；第 1 关原 25 块 → 22 块，第 2 关 30 块，第 3 关 36 块。
  - 每块砖的颜色在关卡加载时随机生成：HSV 色相均匀随机，饱和度 `0.68–0.95`，明度 `0.88–1.0`，独立于耐久；随机种子由关卡号与固定常量派生（`0x5EED ^ (关卡 × 0x9E3779B97F4A7C15)`），同一关卡每次进入的布局与颜色完全一致，不同关卡不同。
  - 耐久不再靠色相区分，改为亮度与自发光：`v = 0.72 + 0.14 × (hp − 1)`，`emissive = 0.24 + 0.16 × (hp − 1)`；OpenGL 与 Vulkan 两套后端使用同一公式。
  - 粒子颜色取被击中 / 击碎砖块自身的随机颜色；`GameSession` 场景数据含结构区（2512 float）与模组扩展区（`SURFACES_COUNT/SURFACES_OFF` 96×16 表面缓冲 + 16 float tail），`SCENE_FLOATS = 4080`。
- **表现**：程序化网格（立方体 / 球 / 地面 / 圆盘），网格地面着色器、聚光与边缘光、球体双色极冠贴图、软阴影圆盘、砖块击碎粒子（两套后端一致）；**动态光影**：球体（青白）、挡板（暖橙）与最多 4 个最大粒子组成最多 6 盏点光源，线性衰减后平方衰减并叠加高光，同时照亮地面与物体；**悬浮平台**：地面改为 10.8 × 13.2 m 的网格平台，边缘羽化透明并带青色描边光；**模组表面**：GLES 与 Vulkan 共用同一场景布局，支持盒子 / 球 / 平面 / 圆盘，带自发光、高光、边缘光与透明度，受场景辉光强度调制。

## 界面主题系统、双栏设置与灵动视效（v5.2）

设置 →「外观与显示」可在三种完整界面主题间切换，并各配 5 个强调色（酒红 / 靛蓝 / 橄榄金 / 青绿 / 墨）。三套风格按各自设计规范实现（v4.5 参考公开设计资料重写，原生 Android View，无第三方依赖）：

- **Clean Material 3（Classic，默认）**：浅色 Material You。以当前 accent 为种子生成整套粉调 tonal 表面（SURFACE / surface-container 五级）、20dp 圆角 tonal 卡片、无边框；选项卡片为两列网格（缩略图 + 名称/副标题），选中态 2dp accent 描边 + 左上角圆形对勾；选项 chip / Segmented 为胶囊（选中 accent 填底白字、未选浅粉底）；M3 Switch（52×32 轨道 + 160ms 动画）、4dp 轨道 + 20dp 圆形滑块；HUD 为 tonal 胶囊。
- **Inked comic panels（Manga）**：印刷漫画。新闻纸背景带灰色网点（`PaperDrawable`）+ 3px 墨线边框 + 右下 6dp 硬阴影；选项卡/按钮/chip 均为直角方框 + 2-3px 墨线 + 硬阴影；选项卡选中态为 accent 粗描边 + 左上角红底白勾方章；标题与分区头采用 `//` 红色双斜线 + 粗体大写/窄体展示字体 + 墨线横线；强调色为方形墨线色块（墨色为斜切半黑/半纸）；Switch 为方形墨线开关（带勾）；HUD 为纸底描边硬阴影字框；缩略图复刻参考图（方格纸 + 墨线分镜 + 砖红方块 + 红 /// 笔触）。
- **Hyper UI**：Tailwind CSS 组件风格。gray-50 背景、白色卡片 + 1px `#E5E7EB` 边框 + 12dp 圆角；按钮 `rounded-lg` 实心 accent / 白底描边；chip 小圆角 8dp；Tailwind 风格开关（44×24，灰/accen 轨道 + 白色滑块）；浅灰分隔线分区标题；HUD 为白底细边胶囊；缩略图为白卡片 + accent 按钮条。

每套风格均有独立强调色矩阵（Hyper: Tailwind-600；M3: 低饱和 tonal spot；Comic: 油墨红/蓝/琥珀/钢蓝/墨），`Theme.contrastOn` 按亮度自动选深/白前景。v4.5 起切换风格/强调色只在同一 Dialog 内重建内容（不关闭重开），并在下一帧执行，修复按钮点击无响应与界面打不开。

**灵动视效（v4.6 引入，v4.7 重写动效引擎）**：「外观与显示」内的独立开关，关闭时全部界面保持零动画静态；开启后由 `ui/Motion.java` 统一驱动弹性动效——按钮 / chip / 开关 / 强调色点 / 关闭图标 / 三横杠菜单通过 `dispatchTouchEvent` 注入按压回弹（不占用 `setOnTouchListener`，不覆盖控件或业务触摸监听），对话框从 0.96 缩放温和弹出，Switch 210ms 平滑过渡且结束精确归位，48dp 触摸热区 + M3 40dp 规范态层与 thumb 1dp elevation（开关自身的滑动与按压态层为常驻基础交互，关闭灵动视效时同样平滑可用），HUD 数值变化与积分跳字带弹性脉冲（240ms 节流，避免高频得分持续抖动），开启瞬间给菜单与 HUD 一次可见反馈。对话框首次打开只播整体弹出；主题 / 强调色切换时先取消旧视图树动画，再以无延迟、起始 alpha 0.82 的轻量过渡重建内容，杜绝连点闪白与 `alpha=0` 点击失灵。所有动画属性限幅，结束、取消、视图 detach 或关闭开关时均强制写回最终态（alpha=1、scale=1、translationY=0），并合并连续的主题重建请求。

**右上角设置入口（v4.6 引入，v4.7 修复）**：`MenuView` 只绘制三条等宽圆头横线（取与 HUD 一致的高对比浅色令牌并带轻投影，保证深色 3D 场景上可读），不设置任何背景、圆底或边框；48dp 触摸热区，按下时略微提亮而非变暗（此前用主色导致深色场景上按下瞬间不可读），灵动视效开启时按下轻微收拢并弹性回弹，关闭或 detach 时立即归位。

**左右双栏设置（v4.8，v4.11 修复横屏裁剪，v4.12 修复预览缩略图圆角裁切，v5.1 并入「关于」并修复 Comic 细节）**：设置面板改为左右两块——左侧约 36% 为 7 项分类导航列表（外观与显示 / 画面 / 操控 / 通用 / 积分跳字 / 模组 / 关于），右侧约 64% 显示当前分类的选项内容并独立滚动；三套风格各自适配导航项选中态（M3 tonal 容器、Hyper 浅灰描边、Comic 墨线硬阴影），切换分类即时渲染，语言切换同步刷新两侧文字。v4.11 起左侧分类列表也置于限高滚动容器，左右两栏共用同一滚动上限，外壳 `MaxHeightLinearLayout` 与滚动容器 `MaxHeightScrollView` 均取父级高度约束与自身上限的较小值，横屏（如 1600×900）下三风格预览卡片不再被视口裁断，底部「关闭」按钮完整可见。v4.12 进一步修正风格选项卡片圆角与内边距，并为 `StylePreviewView` 设置独立圆角裁剪，三张风格预览缩略图不再被卡片轮廓切出弧形缺口。v5.1 起 Comic 左栏背景透明共享外壳纸张网点、隐藏选中竖条并使用半透明墨色硬阴影，消除角部黑块与底纹断层；「关于」与检测更新统一放在左侧列表第 7 项的右侧内容区（上方官方 logo+字样、下方关于内容与检测更新）。

**右下角常驻原版引擎标识（v4.9，v5.2 矢量高清化）**：由 `ui/BrandWatermark.java` 绘制，采用资料库原版 `rime-logo-dark.svg`（640×240）呈现 RIME 双菱形图形 + 青蓝方点 `#45C2F5` +「RIME」白字 `#F2F5F8` 与「PHYSICS ENGINE」`#94A3B8` 字样；**v5.2 起以 `res/drawable/rime_logo.xml` Android VectorDrawable 直接按 108dp 目标尺寸光栅化**（原 SVG `<text>` 经 `fontTools` 转为矢量路径，彻底消除小字缩小模糊），`assets/rime_logo.png`（1280×480）仅作兼容回退。v4.10 起缩小至 108dp 宽（按 640:240 等比，窄屏按屏宽 30% 收敛），**透明背景、无卡片或底衬**，直接透出下层画面。标识通过 `WindowManager` 以 `TYPE_APPLICATION_PANEL` 挂载为独立顶层面板（onCreate 阶段 DecorView 未 attach 时先挂载到内容根，onResume 升级为顶层面板且移除临时视图），窗口层级高于 Activity 与所有应用内 Dialog 及其 `FLAG_DIM_BEHIND` 变暗遮罩，因此**设置、关于、提示与弹窗均无法覆盖遮挡它**；同时 `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE` + `dispatchTouchEvent` 返回 false，完全穿透触摸与焦点。无关闭按钮、无设置开关、不受主题 / 强调色 / 灵动视效影响、不参与动画，退出时 `detach()` 清理窗口；资产不可用时回退自绘矢量 RIME 标识，保证始终可见。

## 操作

- **拖动**：挡板横向跟随手指移动。默认 1.0× 灵敏度时最大速度 28 m/s（`14 + 14 × 灵敏度`，范围 21–49 m/s），比 v1.1 的 16 m/s 更跟手。
- **点击**：READY 状态发球；GAME OVER 后点击重开。
- **右上角三横杠菜单（无背景）**：打开设置。

## 灵敏度与街机规则

- 触摸映射：`worldX = (2 × 屏幕横向比例 − 1) × 4.35 × 灵敏度`，再钳制到 `±2.9`。
- 挡板是运动学刚体，最大跟随速度 `14 + 14 × 灵敏度` m/s；碰撞仍由引擎按真实物理计算。
- 每帧对球施加沿速度方向的中心冲量，把速度稳定在关卡目标值，并保证 `|vx| ≥ 0.18 v`、`|vz| ≥ 0.30 v`，避免纯横向 / 纯纵向死循环。
- 材质：球 restitution 0.05、friction 0.03；砖块 restitution 1.0、friction 0.15；侧壁 / 后壁 restitution 1.0；挡板 restitution 1.0、friction 0.7；桌面 friction 0.01。恢复系数混合取 `max`，摩擦混合取 `√(μA μB)`。

## 模组格式（v5.5 · API v3）

模组是纯文本、无第三方依赖的声明 + 脚本形式，运行时位于 `com.rimebreakout.mod`。v5.5 起清单支持 **v2 KV 与 `mod.json` JSON**、依赖拓扑与版本约束、资产打包、热重载与卸载；旧版 `mod.txt` 清单保持完全兼容。

### 导入模组包（v5.5 增强）

在 **设置 → 模组 / MODS** 顶部点击 **导入模组 (.zip)**，用系统文件选择器选择一个 zip 包即可安装；导入成功后模组立即加载、自动启用并出现在列表里，无需重启。

模组包是一个普通 `.zip` 文件，内部为以下两种布局之一：

```
# 布局 A：根目录直接放文件
my_mod.zip
├── mod.txt
└── mod.js

# 布局 B：单一子目录（便于打包）
my_mod.zip
└── my_mod/
    ├── mod.txt
    └── mod.js
```

- 必需 `mod.txt` 或 `mod.json`（清单，必须能通过解析且 `id` 合法）；`mod.js` 可选（缺失则视为空脚本）；v5.5 起支持 `assets/*` 文本资源（最多 16 个文件、单文件 64 KB，可在脚本中通过 `mod.asset(name)` / `mod.assets()` 读取）。其他文件不会写入应用目录。
- 只接受最浅层且唯一的清单文件（多个候选会报错）；`../`、绝对路径、`__MACOSX/`、`._*` 等路径会被忽略，不会写到目标目录之外；若清单声明 `api_version` / `engine_version` / `game_version` 不满足当前版本则拒绝导入。
- 限制：zip 最大 2 MB、最多 64 个条目、单文件最大 256 KB、读取总量最大 1 MB。
- 导入前会用与启动时相同的清单解析器和脚本编译器校验；缺清单、非法 id、脚本语法错误都会拒绝导入并弹出错误原因，不会改动已安装模组（v4.3 起无内置模组，同 id 导入按覆盖更新处理）。
- 同 `id` 再次导入视为更新：替换 `mods/<id>/` 下的 `mod.txt` 与 `mod.js`（旧的 `state.txt` 一并移除），已保存的设置值在键名仍存在时继续沿用。
- 导入后的模组存放在 `files/rime/mods/<id>/`，与手动放置目录等价。

### 目录与文件

```
files/rime/
├── mod_prefs.txt                 模组开关与设置值（自动生成）
└── mods/
    └── <id>/
        ├── mod.txt               清单（必需）
        ├── mod.js                脚本（可选）
        └── state.txt             mod.get / mod.set 持久化数据（自动生成）
```

### 清单 `mod.txt`

顶层字段：

| 字段 | 说明 |
| --- | --- |
| `id` | 必填，`a-z` / `0-9` / `_`，最长 32；决定目录与状态键 |
| `name` / `name_en` | 中 / 英文显示名（可只写其一） |
| `version` | 版本字符串 |
| `author` | 作者 |
| `description` / `description_en` | 中 / 英文说明 |
| `priority` | 设置列表排序值，越小越靠前（不改变钩子执行顺序） |
| `format` / `api_version` | 清单格式与模组 API 版本（当前 `3`；旧清单缺省按 `1` 兼容，支持 `1..3`） |
| `engine_version` / `game_version` | 最低引擎 / 游戏版本约束（如 `>= 0.8.0`、`^5.5`；支持 `>= > <= < = != ^`） |
| `requires` / `load_after` | 依赖模组列表（缺失依赖拒绝加载）/ 建议加载顺序；加载器按 Kahn 拓扑排序，循环依赖拒绝 |
| `conflicts` | 互斥模组列表，冲突时拒绝加载并给出诊断 |
| `category` / `tags` / `assets` | 分类、标签与资产清单（用于设置界面分组展示与资源校验） |

语法：`key = value`、`key { ... }`；`#` 与 `//` 为行注释；字符串用双引号；支持数字、`true/false`、`null`、数组 `[ ... ]` 与裸值集合 `{ a, b }`。**值按单个 token 读取，含空格或特殊字符的文本必须加引号**。v5.5 起也可使用等价的 `mod.json`（UTF-8 JSON 对象，字段与 KV 一致）。

`declare { ... }` 块声明设置项与静态文本：

```
declare {
  settings.toggle#enabled { label = 启用 label_en = "Enable" default = true }
  settings.slider#gain { label = 强度 min = 0 max = 4 step = 0.5 default = 1 }
  settings.choice#palette {
    label = 配色
    options = ["极光青", "暮光紫"]
    options_en = ["Aurora Teal", "Twilight Violet"]
    default = 0
  }
  settings.text#tag { label = 标签 default = "RIME" }
  settings.button#reset { label = 重置 }
  hud--默认 HUD 文本
  status--默认状态文本
}
```

- 设置项类型：`toggle`、`slider`（`min/max/step/default`，越界钳制并按 `step` 对齐）、`choice`（`options` 显示文本，`options_en` 英文显示，`option_values` 可选实际值，否则用显示文本；`default` 可为索引或值）、`text`、`button`（点击触发 `settings_<key>` 钩子）、`label`（仅展示）。
- 每种设置都可用 `label_en` / `description` / `description_en` 本地化。
- `hud--文本`、`status--文本` 为静态 HUD / 状态文本，脚本未覆盖时生效。
- `hooks { ... }` 可声明钩子默认属性（可选，保留给高级脚本动作使用）。

### 脚本 `mod.js`

自研词法与树遍历解释器（单步上限 20000，防止死循环）。支持：

- 钩子 `on 名称(参数...) { ... }`，最多 3 个参数；函数 `fn 名称(参数...) { ... }`；动作块 `action "名称" { ... }`。
- 变量 `let x = ...` / `x = ...` / `x += ...`（`set` 可显式声明），`if / else / while / break / continue / return`。
- 表达式：算术、比较、`&& || !`、字符串拼接、数组索引、成员与方法调用；内置 `PI`、`tick`（`scene` 钩子的 60 Hz 帧计数秒）、`setting("key", 默认值)`、`min/max/abs/floor/ceil/round/sqrt/sin/cos/tan/atan2/pow/sign/clamp/len/str/num/if/random/call`。
- 属性赋值：`scene.bgTopR = ...`、`game.score = ...`、`act.text = ...`（`act."text"` 亦可）。

### 钩子

| 钩子 | 参数 / 触发 | 返回值或效果 |
| --- | --- | --- |
| `load_level` | `(level)` 关卡加载前 | 无 |
| `level_start` | `(level)` 关卡开始 | 返回 ≥1 的整数可强制改关 |
| `level_ready` | `(level)` 砖块生成完毕 | 无（连击清零等） |
| `update` | `(dt, targetX, action)` 每帧 | 返回真则跳过内置更新（需自行移动球） |
| `tick` | `(dt)` 每帧（非暂停模拟时间） | 只执行钩子、不影响物理返回值；适合计时逻辑 |
| `pre_physics` | `(dt, targetX, launch)` 物理步进前 | 无 |
| `paddle` | `(dt, targetX, vx)` | 返回标量为挡板目标位移，或 `[位移, 新速度]` |
| `launch` | `(speed, vx, vz)` 发球 | 返回标量新速度（按原方向缩放），或 `[新速度, 新vx, 新vz]` |
| `launch_pos` | `()` | 返回 `[x, y, z]` 指定发球位置 |
| `ball` | `(vx, vy, vz)` 每帧球速调整前 | 返回 `[vx, vy, vz]` 覆盖球速；命中后跳过内置限速 |
| `brick_hit` | `(col, row, hp)` 命中砖块 | 返回 ≥1 的得分倍率（默认 1） |
| `brick_broken` | `(col, row, maxHp)` 击碎砖块 | 无 |
| `restart` | `()` GAME OVER 点击重开 | 返回 `[score, lives, level]` 自定义重开状态 |
| `scene` | `()` 每帧打包场景后 | 用 `scene.*` 改写背景 / 表面 |
| `hud` | `()` 取 HUD 文本 | 设置 `act.text` 覆盖 HUD；返回文本字符串亦可 |
| `status` | `()` 取状态提示 | 设置 `act.text` 覆盖状态文本 |
| `mod_enabled` / `mod_disabled` | 模组开关 | 初始化 / 清理 |
| `settings_changed` / `settings_<key>` | 任意设置变更 / 指定设置变更 | 响应设置 |

### 模组 API

- `game`（v5.5 大幅扩充）：读 `score/lives/level/state/paddleX/remaining/total/ballX/ballY/ballZ/bricks/time（累计模拟秒数）/ballLost（累计掉球次数）/patternId/sensitivity/language/paddleMaxSpeed/hudLeft/progress/ballSpeed/ballVx/ballVy/ballVz/engineVersion`；写 `game.score/game.lives/game.level/game.state/game.paddleX`；调用 `velocity()`, `setVelocity(x,y,z)`, `setBall(x,y,z)`, `ballSpeed()`, `setBallSpeed(v)`, `scaleBallSpeed(k)`, `addScore(n)`, `setScore(n)`, `addLives(n)`, `setLives(n)`, `setState(n)`, `setPaddle(x)`, `setSensitivity(v)`, `setGravity(x,y,z)`, `gravity()`, `brick(i)`, `setBrick(i,x,y,z,hp[,r,g,b])`, `setBrickColor(i,r,g,b)`, `setBrickHp(i,hp)`, `aliveBricks()`, `spawn(...)`, `clearParticles()`, `nextLevel()`, `isPlaying()`, `isReady()`, `isGameOver()`, `isLevelClear()`, `restart()`, `loadLevel(lv)`。
- `scene`：读写 `bgTopR/G/B`、`bgBottomR/G/B`、`glow`、`vignette`、`ballX/Y/Z`、`ballQw/Qx/Qy/Qz`、`paddleX`、`glowTintR/G/B`；读 `brickCount`、`particleCount`、`surfaceCount`、`tick`。
  - `scene.addSurface(shape, x, y, z, sx, sy, sz, r, g, b, emissive, spec, rim, alpha[, pattern])`，`shape`：`0` 盒、`1` 球、`2` 平面、`3` 圆盘；最多 96 个。
  - `scene.setSurface(index, x, y, z, sx, sy, sz, r, g, b, emissive, spec, rim, alpha)`、`scene.surface(index)`（返回字段表）、`scene.clearSurfaces()`；v5.5 新增 `setBall(...)`, `setPaddleX(x)`, `addBrick(...)`, `brick(i)`, `setBrick(...)`, `clearBricks()`, `addParticle(...)`, `particle(i)`, `setParticle(...)`, `clearParticles()`, `setGlowTint(r,g,b)`, `reset()`。
- `mod` / `state`：`mod.set(key, value)`、`mod.get(key, default)`（写入 `state.txt`，重启保留）；**v6.7 / API v3 新增**：清单字段 `permissions`（`events` / `scene` / `physics` / `state` / `settings` / `hud` / `store`）、`homepage`（http/https URL）、`license`；事件总线 `mod.broadcast(event, a, b, c)`（广播给其他已启用模组）、`mod.send(targetId, event, a, b, c)`（定向发送），事件在渲染帧末统一派发到目标模组同名 `on event(a, b, c)` 回调（队列上限 64 / 每帧最多 16 条，事件名须为标识符且不能是内置 hook 名）；`mod.mods()` 返回当前启用的模组 id 列表；场景对象新增可读写 v6 字段 `scene.paddleHalfX`、`scene.specular`、`scene.ballRadius`、`scene.ballShape`、`scene.ballR/G/B`；`mod.toast(text)` 弹出提示；v5.5 新增宿主接口 `mod.asset(name)`, `mod.assets()`, `mod.setting(key[,default])`, `mod.set_setting(key,value)`, `mod.log/warn/error(text)`, `mod.now()`, `mod.millis()`, `mod.random([max])`, `mod.random_int(min,max)`, `mod.id/name/version/enabled()`, `mod.api_version/engine_version/game_version()`, `mod.has_mod(id)`, `mod.mod_enabled(id)`, `mod.mod_version(id)`, `mod.reload()`；脚本全局新增数学/字符串/随机函数 `lerp`, `smoothstep`, `exp`, `log`, `log10`, `asin`, `acos`, `atan`, `sinh`, `cosh`, `tanh`, `deg`, `rad`, `hypot`, `dist2`, `dist3`, `upper`, `lower`, `trim`, `contains`, `starts`, `ends`, `substr`, `replace`, `split`, `random_range`, `random_int`, `asset`, `api_version`，并支持单引号字符串字面量。
- `act`：`hud` / `status` 钩子中的 `act.text`；`hud` 中写 `act."leftText" = ...` 可在**屏幕左侧垂直居中**显示独立提示（不覆盖顶部比分 HUD）；也支持 `act.set(key, value)`、`act.add(...)`、`act.mul(...)`、`act.toggle()`。

### 最小示例

`files/rime/mods/demo/mod.txt`：

```
id = demo
name = "演示模组"
name_en = "Demo Mod"
version = 1.0
author = "Player"

declare {
  settings.toggle#enabled { label = 启用 label_en = "Enable" default = true }
  settings.slider#gain { label = 光强 min = 0 max = 3 step = 0.1 default = 1 }
}
```

`files/rime/mods/demo/mod.js`：

```
on launch(speed) {
    if (!setting("enabled", 1)) { return speed; }
    return speed * 1.25;
}

on scene() {
    if (!setting("enabled", 1)) { return; }
    scene.glow = setting("gain", 1);
    scene.bgTopR = 0.02;
    scene.bgTopB = 0.10;
    a = tick * 0.6;
    scene.addSurface(1, cos(a) * 3, 2, -5, 0.18, 0.18, 0.18, 0.2, 0.8, 1, 1.6, 0.3, 0, 1);
}

on hud() {
    act.text = "SCORE " + game.score + "   DEMO";
}
```

## 工程结构

```
RimeBreakout3D/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── assets/github_icon.png
│   ├── java/com/rime/physics/          Rime 引擎 Java 绑定（JNI）
│   ├── java/com/rimebreakout/
│   │   ├── GameCore.java               纯 Java 物理世界、关卡、计分、状态机、积分跳字事件（不依赖 Android）
│   │   ├── GameSession.java            共享会话：输入、暂停、粒子、跳字快照、HUD 节流、场景打包（不依赖 Android）
│   │   ├── Hooks.java                  模组钩子桥（未加载模组时为空操作）
│   │   ├── GameRenderer.java           GLES 3.0 实例化渲染器（背景 / 表面，含逐对象回退）
│   │   ├── MenuView.java               右上角纯三横杠设置入口（无背景 + 灵动手风琴收拢）
│   │   ├── ScorePopupView.java         积分跳字绘制与设置预览（打包字体 + 双 Paint 描边）
│   │   ├── VulkanView.java             SurfaceView + 渲染线程
│   │   ├── VulkanNative.java           Vulkan JNI 声明
│   │   ├── Mesh.java                   GL 程序化网格（含实例化绘制）
│   │   ├── UpdateChecker.java          GitHub Release 更新检测
│   │   ├── ui/                         主题化界面模块：Theme / Md3 / Motion / SettingsUi / HudLayer / Dialogs / BrandWatermark
│   │   ├── mod/                        模组运行时：ModManifest / Script / ScriptApi / Scene / MiniJson / ModRuntime
│   │   └── MainActivity.java           生命周期、输入、渲染器安装、模组导入与 UI 模块协调
│   ├── cpp/
│   │   ├── vulkan_renderer.cpp         Vulkan 渲染器（Android swapchain / 离屏测试双路径）
│   │   ├── vk_shaders.h                内嵌 SPIR-V 数组（自动生成）
│   │   └── shaders/*.vert|frag         Vulkan GLSL 450 源码（obj/floor/bg/surf）
│   └── res/                            图标与字符串
├── tools/gen_vk_shaders.py             SPIR-V → C 头文件
├── test/                               桌面 JVM 自动化测试（GameCore / GameSession / 模组 / 更新检测）
├── build.sh                            手工构建链（无需 Gradle）
├── screenshot_preview.png              OpenGL 路径预览
└── screenshot_vulkan_preview.png       Vulkan 路径预览
```

## 构建

依赖：

- Android SDK：platform `android-34`、build-tools `34.0.0`
- Android NDK r26（API 24；提供 `libvulkan.so`、`libandroid.so` 桩库与 clang++）
- JDK 11+、Python 3
- 引擎侧 Android JNI 库：`librime_jni.so`（由 Rime Physics Engine 的 `make android` 生成）

引擎与游戏放在同级目录，或通过 `RIME_ENGINE_DIR` 指定引擎路径：

```bash
git clone https://github.com/WHTZwsh/rime-physics-engine.git
git clone https://github.com/WHTZwsh/rime-breakout-3d.git
cd rime-physics-engine
export ANDROID_NDK_HOME=/path/to/android-ndk
rustup target add aarch64-linux-android x86_64-linux-android
make android                      # 生成 build/android/<abi>/librime_jni.so
cd ../rime-breakout-3d
export ANDROID_HOME=/path/to/android-sdk
./build.sh                        # 生成 RimeBreakout3D.apk
```

`build.sh` 的流程：`javac`（Java 8 字节码）→ `d8` → `aapt2 compile/link`（含 assets）→ NDK clang++ 编译 `libgame_vk.so`（`arm64-v8a`、`x86_64`，`-static-libstdc++`）→ 合并 `classes.dex` 与 4 个 `.so` → `zipalign` → `apksigner`。首次构建会在 `build/` 生成自签名 keystore（`rimebreakout`），不会提交到仓库。

### Vulkan 着色器重新生成（可选）

仓库已包含生成的 `vk_shaders.h`，普通构建不需要 `glslang`。在仓库根目录执行：

```bash
cd app/src/main/cpp/shaders
for f in obj.vert obj.frag floor.frag bg.vert bg.frag surf.vert surf.frag; do
  glslangValidator -V --target-env vulkan1.0 "$f" -o "$f.spv"
  spirv-val "$f.spv"
done
cd ../../../..
python3 tools/gen_vk_shaders.py
```

### 桌面 Vulkan 离屏验证（可选）

`vulkan_renderer.cpp` 在定义 `VK_OFFSCREEN_TEST` 时会编译为桌面程序（不依赖 Android / JNI），用同一套管线把示例场景渲染到离屏图像并写出 PPM：

```bash
g++ -O2 -std=c++17 -DVK_OFFSCREEN_TEST app/src/main/cpp/vulkan_renderer.cpp -lvulkan -lm -o build/vk_offscreen
VK_ICD_FILENAMES=/usr/share/vulkan/icd.d/lvp_icd.json ./build/vk_offscreen out.ppm 1600 720
```


## Rust 核心架构（v4.0 重构）

v4.0 将游戏的核心计算与状态推进全部用 **Rust** 实现，打包为 `lib/<abi>/librime_game.so`（支持 `arm64-v8a` 与 `x86_64`）；Android 界面层（Clean Material 3 设置/关于/更新弹窗、系统 zip 文件选择器、触摸输入、SharedPreferences 持久化）、渲染后端（Java GLES 3.0 与 C++ Vulkan 1.0）以及模组脚本解释器外壳保留原生实现，确保**功能零缺失、模组 100% 兼容**。

```
┌────────────────────────── Android 应用层（Java 保留） ──────────────────────────┐
│ MainActivity · SettingsUi / Dialogs / Md3（Clean M3 界面、关于页检测按钮、自动更新回退）│
│ ModRuntime / Script / ScriptApi（模组 zip 导入、自研脚本解释器、模组设置项）        │
│ GameRenderer（GLES 3.0 实例化） · libgame_vk.so（Vulkan 1.0 C++ 渲染）             │
└───────────────────────────────┬───────────────────────────────────────────────┘
                                │ Java 薄门面（GameCore / GameSession 保留 public 字段与方法签名）
                                │ 每帧 1~3 次批量 JNI（数组拷贝，非逐刚体往返）
┌───────────────────────────────▼───────────────────────────────────────────────┐
│ core-rs（Rust crate：rime-game-core，0 第三方 crate，仅 path 依赖 rime 0.6.0）     │
│ src/core.rs       GameCore 完整状态机：READY/PLAYING/LEVEL_CLEAR/GAME_OVER、发球、 │
│                   球速约束、掉球扣命、砖块伤害计分、跳字生成、重开与无尽关卡切换      │
│ src/level_gen.rs  8 母版无尽程序化关卡生成（经典阵列/棋盘星阵/菱形棱镜/对称要塞/     │
│                   正弦光波/环形回廊/箭雨斜列/星云簇团），直接在 rime::World 建刚体   │
│ src/session.rs    挡板残影（48 点环形缓冲 + 插值 + 速度门控）、粒子池与砖块破坏检测、│
│                   跳字老化、Scene 浮点布局打包（4080 floats）                       │
│ src/rng.rs        逐位复刻 java.util.Random（48 位 LCG），保证布局/发球/粒子确定性   │
│ src/hooks.rs      HookBridge 抽象（NullHooks 零开销路径 / JNI 模组回调路径）         │
│ src/ffi.rs        Rust C ABI 导出与模组 hook 桥（Rust 内 hook 位掩码短路）           │
│ src/jni_exports.rs 30+ 个 #[no_mangle] JNI 导出符号                               │
│ csrc/shim.c       JNI 数组 pin/拷贝与 UTF-16 字符串桥（编译器保证 JNIEnv 布局正确）  │
└───────────────────────────────┬───────────────────────────────────────────────┘
                                │ 直接 Rust 方法调用（0 次 JNI，零逐帧刚体 JNI 分配）
                   ┌────────────▼─────────────┐
                   │ Rime Physics Engine 0.6.0 │
                   │ rime::World（Box 拥有）    │
                   └───────────────────────────┘
```

### 关键设计

- **物理零 JNI 闭环**：Rust `GameCore` 直接持有并驱动 `Box<rime::World>`（120 Hz 子步、`step`、速度/位置/角速度读写、事件遍历全部在 Rust 内部直接调用方法完成），消除了旧 Java 版每帧十几次 `RimeWorld` JNI 调用与 `RimeContact` 临时对象分配。
- **共享物理世界指针**：Rust 物理世界地址通过 `rg_core_world` 暴露给 Java，`RimeWorld.wrap(ptr)` 以**非拥有所有权**方式包装同一个 `rime::World`，使模组脚本 `game.setVelocity / setBall / setPaddle` 直接操作同一个物理世界，且无双重释放风险。
- **模组 hook 位掩码过滤 + 语义完整桥接**：Java 在 `attachMods` / `onModsChanged` 时把当前模组注册的 hook 编译成 16 位 `u64` 掩码写入 Rust。未注册对应 hook 时 `dispatch` 在 Rust 内直接短路返回（0 JNI 开销）；已注册 hook 才通过 `shim.c` 回调 Java `Hooks.dispatch`，模组脚本对 `score / lives / state / paddleX` 的修改与 `setBrick` 脏标记回写 Rust，模组脚本内 `loadLevel` 走延迟重载通道避免可变借用重入 UB。
- **行为逐位对齐验证**：`java.util.Random` 48 位 LCG 精确复刻，桌面 `RimeGameTest`（未改一行断言）全过，通关时间 `108.3s`、得分 `2950`、剩余生命 `3` 以及 `LongRun` `307.3s` 到第 6 关 `8550` 分均与原 Java 内核**逐位一致**。
- **桌面与 Android 同源运行**：`librime_game.so` 在桌面 Linux JVM（测试用）与 Android `arm64-v8a` / `x86_64` 上使用同一套 Rust 源码编译。

### 构建与测试命令

```bash
# 构建 APK（build.sh 会自动交叉编译 core-rs 双 ABI 并打包进 lib/<abi>/librime_game.so）
./build.sh

# Rust 核心单元测试（核心状态机、关卡确定性、残影门控、无尽 32 关）
cd core-rs && cargo test --release && cd ..

# 桌面 JVM 全量回归（需先编译 Linux 版 librime_game.so：cd core-rs && cargo build --release）
javac -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_HOME/platforms/android-34/android.jar"   -d /tmp/rime_test_classes $(find app/src/main/java -name '*.java') test/RimeGameTest.java test/LongRun.java test/Debug.java
java -Djava.library.path="$PWD/core-rs/target/release:$PWD/../rime-physics-engine/build/lib"   -cp /tmp/rime_test_classes RimeGameTest
```

---

## APK 信息（v6.7）

| 项 | 值 |
| --- | --- |
| 包名 / 应用名 | `com.rimebreakout` / Rime Breakout 3D |
| versionCode / versionName | 56 / 6.7 |
| minSdk / targetSdk | 24（Android 7.0）/ 34 |
| ABI | `arm64-v8a`、`x86_64` |
| 文件大小 | 2,985,019 字节（约 2.85 MB） |
| 商标 / 启动图标 | `assets/game_logo.svg`；`mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_light.png`（默认）与 `ic_launcher_dark.png`（48 / 72 / 96 / 192 / 256 px），设置中可切换，原始图标源文件见 `icons/` |
| APK SHA-256 | `a6931b11eb09982b28d51d31686b13afd60f5a602c2379da77c952b7e9b3bde3` |
| 签名 | APK Signature Scheme v2 + v3；自签名证书 `CN=Rime Breakout 3D`，证书 SHA-256 `b48aa00d3a40a33a81124fdeefaa7ff5e523b66264460c3eb4178df4359e50ab` |
| 原生库 | `librime_game.so`（v6.7 Rust 游戏核心，含引擎 1.1.0 物理内核）745,776 / 892,688 字节；`librime_jni.so`（引擎 1.1.0，177 个 C ABI / 176 个 JNI native 入口）1,708,336 / 1,827,880 字节；`libgame_vk.so` 375,672 / 373,168 字节（arm64-v8a / x86_64） |
| 原生库依赖 | `librime_game.so` 仅需 `libc.so`、`libm.so`、`libdl.so`；其余库需 `liblog.so`，Vulkan 库另需 `libvulkan.so`、`libandroid.so`（均为系统库，无 `libc++_shared.so`） |
| 清单属性 | `android:extractNativeLibs="true"`；权限仅 `android.permission.INTERNET`；默认启用 `.LauncherLight`（亮色图标），`.LauncherDark` 默认禁用，二者均指向 `.MainActivity` |

APK 不提交到 Git 仓库，已作为 [v6.7 Release](https://github.com/WHTZwsh/rime-breakout-3d/releases/tag/v6.7) 附件发布（`RimeBreakout3D.apk`），也可按上文 `./build.sh` 自行生成。

## 验证情况

已执行并通过：

- **v6.7 球体方向平滑修复与模组加载器 API v3（versionCode 56 / versionName 6.7）**：① **球方向**：`core-rs/src/core.rs` 的 `regulate_ball(dt)` 改为按当前方向角与合法区间 `[asin(0.16), acos(0.32)]` 做每帧限角速率转向（常规 2.0 rad/s、近水平 4.2 rad/s），不再每帧硬性夹紧分量；`check_stagnation` 触发阈值 0.32 s → 0.55 s、位移比例 0.22 → 0.16；`rescue_ball` 速度足够时保留朝上方向与横向分量，仅归一化速度并保证 `|vz| ≥ 0.32`，零速才使用位置偏置发射；② **球方向自检**：新增 `v67_ball_direction_tests` 4 项单元测试（水平/垂直方向渐进转正且单帧 ≤2.1°、合法方向不变、停滞救援不早于 0.45 s 触发、救援保持朝上方向）；③ **模组加载器 API v3**：`ModManifest` 升至 `API_VERSION = 3`、`CURRENT_GAME = "6.7"`，新增 `permissions` / `homepage` / `license` 解析与校验（`PERMISSIONS`: events / scene / physics / state / settings / hud / store）；`ModRuntime` 新增事件队列 `dispatchEvents()`（每帧最多 16 条、队列上限 64、重入保护、事件名与保留 hook 校验）与 `hostCall` 的 `broadcast` / `send` / `mods`，渲染场景末尾自动派发；`ScriptApi` 场景新增 `paddleHalfX / specular / ballRadius / ballShape / ballR / ballG / ballB` 读写；④ **自检**：`core-rs` Rust **37 项**（含 4 项新单元测试）全部通过；桌面 `RimeGameTest` 全量通过（新增 `mod loader v3 OK: events queue, direct send, scene v6 fields, perms, api=3 game=6.7`）；APK 2,985,019 字节，SHA-256 `a6931b11eb09982b28d51d31686b13afd60f5a602c2379da77c952b7e9b3bde3`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 56 / versionName 6.7）通过。
- **v6.6.1 界面显示异常修复（versionCode 55 / versionName 6.6.1）**：① 修复 `Md3.styleChip` 把同一 `Drawable` 实例共享给多个 TextView 导致胶囊背景错位 / 拉伸与文字脱位，改为缓存 `ConstantState` 并按控件克隆（`newDrawable().mutate()`）；② 切换设置分区后立即与下一帧各复位一次右侧滚动，避免顶部标题残留裁切；③ `core-rs` Rust 33 项与桌面 `RimeGameTest` 全量通过，APK 2,980,923 字节，SHA-256 `757bbe790c4c825dbf8497312bef5c80f58037b165195137e0ab7e1ba3094aca`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 55 / versionName 6.6.1）通过。
- **v6.6 界面流畅化与插帧、模型分类与反光强度（versionCode 54 / versionName 6.6）**：① **UI 插帧与流畅化**：新增 `UiInterpolator`（对齐 VSync、按真实帧间隔做指数平滑与 smoothstep 混合、同帧刷新合并），`HudLayer` 的 HUD 缩放与积分跳字位置 / 透明度 / 缩放走插值路径，关闭开关时退回原动画；`SettingsUi` / `Md3.styleChip` 缓存状态减少重建与重复创建背景；② **模型分类**：「模型 / MODEL」分区集中挡板颜色、球体形状 / 颜色 / 大小、滑块长度；「操控」保留灵敏度；③ **反光强度**：`GameCore.SPEC_MIN/MAX/DEFAULT` 与 `clampSpecular`，`GameSession.specular` 与 `TAIL_SPECULAR=17`，`types.rs` / `session.rs` / `ffi.rs` / `jni_exports.rs` / `shim.c` 贯通，GLES 与 Vulkan 着色器统一乘反光系数，`RIME_SPECULAR` 离屏调试支持；④ **自检**：`core-rs` Rust **33 项**全部通过（新增 `tests/v66_tests.rs`），桌面 `RimeGameTest` 全量通过并输出 `specular OK: range 0.0..2.0 default=1.0`，APK 2,980,923 字节，SHA-256 `a0accca6c774e5914bf526676e7950fc926af2a1f0551e3eef80e3251741ea7a`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 54 / versionName 6.6）通过。
- **v6.5 抗锯齿开关与强度调节（versionCode 53 / versionName 6.5）**：① **GLES 3.0**：`GameRenderer` 按 `session.antialias` / `aaSamples` 创建多重采样颜色 + 深度渲染缓冲 FBO（`glRenderbufferStorageMultisample`），整帧绘制后 `glBlitFramebuffer` 解析到默认帧缓冲，采样数越界时按 `GL_MAX_SAMPLES` 自动回退，窗口尺寸变化与关闭开关时销毁重建；② **Vulkan 1.0**：`vulkan_renderer.cpp` 的渲染通道新增多重采样颜色 / 深度附件与 `pResolveAttachments`，管线 `rasterizationSamples` 跟随采样数，交换链与离屏路径均建立多重采样目标并把结果解析到交换链 / 离屏图像，`pick_samples()` 查询设备采样位掩码自动回退，JNI `VulkanNative.create(surface, samples)` 传入请求采样数；`VulkanView` 在设置变化时重建原生上下文；③ **设置界面**：「画面」新增「抗锯齿」开关与「抗锯齿强度」滑条（2× / 4× / 8×，默认 4×），中英文与三套主题适配，持久化 `antialias` / `aa_samples`；④ **自检**：`core-rs` Rust 32 项全部通过，桌面 `RimeGameTest` 全量通过（新增 `antialias OK: levels 2/4/8 default=4`），Vulkan 离屏（lavapipe）`RIME_MSAA` 1× / 2× / 4× / 8× 渲染与球体边缘对比通过（设备仅支持 1×/4× 时自动回退，4× 输出较 1× 平滑且无报错），APK 2,980,923 字节，SHA-256 `f33f710288b70a2259e9796c45f519f0a74bf788ea93962a825e129be433efca`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 53 / versionName 6.5）通过。
- **v6.4 滑块长度与发光强度调节（versionCode 52 / versionName 6.4）**：① **滑块长度**：Rust `types.rs` 新增 `PADDLE_HALF_X_MIN/MAX`（0.55 / 1.55）与 `paddle_limit_for()`，`GameCore` / `Checkpoint` 新增 `paddle_half_x`，`set_paddle_half_x()` 若在 `1e-4` 内不变则跳过，否则改写挡板 `Shape::Box{half}` 并 `update_inertia()/update_aabb()`，当前位置越界时夹回新 limit 并清零速度（READY 状态重新持球），`map_touch` / `move_paddle_and_step` 改用动态 `paddle_limit()`，关卡重载 `add_box` 使用当前长度；`Session` 场景尾部预留 20 槽，新增 `TAIL_PADDLE_HALF_X = 16` 与残影宽度 `paddle_half_x*2 + sweep`；② **发光强度**：`Session::glow`（0–2，默认 1）经 `set_glow()` 过滤非有限值并夹紧，`TAIL_GLOW` 改为 `lighting ? glow : 0`；GLES 读取场景尾连续值缩放点光源与自发光，Vulkan `setLighting` 由布尔门控改为浮点强度、`vulkan_renderer.cpp` 的 `SCENE_FLOATS = SCENE_TAIL + 20` 并从 `tail[16]` 读取挡板半宽；③ **桥接**：新增 C ABI `rg_session_set_glow` / `rg_session_set_paddle_half_x`、shim 实现与 JNI `nativeSessionSetGlow` / `nativeSessionSetPaddleHalfX`，Java `GameSession` 增加 volatile 字段与 `flushPending()` 下发，`MainActivity` 持久化 `glow` / `paddle_half_x`；`Scene.FLOATS` 升至 4084；④ **设置界面**：「画面」新增发光强度滑条（0%–200%，步进 10%），「操控」新增滑块长度滑条（半宽 0.55–1.55，步进 0.05，显示总宽），中英文与三套主题适配；⑤ **自检**：`core-rs` Rust **32 项**全部通过（新增 `tests/v64_tests.rs` 4 项：挡板刚体 / 活动范围 / 场景尾槽与越界夹回、加长挡板实际拦截更宽球路、发光缩放与动态光影门控、关卡重载保留长度且残影覆盖挡板），桌面 `RimeGameTest` 全量通过并输出 `paddle length + glow OK: width tail=3.10 limit=2.30 glow=1.60 sceneFloats=4084`（`ballY=[0.260, 0.260]`、`rime version 1.1.0`），Vulkan 离屏（lavapipe）短挡板 / 长挡板 / 高发光三帧目检通过，`llvm-nm -D` 确认新 JNI 符号导出，APK 2,976,827 字节，SHA-256 `63fecb52ab83c5c799a748f58faa45a531fc18348d3969d71c98d1ccec4f9d01`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 52 / versionName 6.4）通过。
- **v6.3 图标清晰化、物理滚转、Vulkan 流畅度与插帧（versionCode 51 / versionName 6.3）**：① **自适应矢量图标**：新增 `mipmap-anydpi-v26/ic_launcher_light|dark.xml` 自适应图标与 `drawable/ic_launcher_foreground_light|dark.xml` VectorDrawable（108dp 画布、内容缩放至安全区，任意分辨率与圆形/方形遮罩均清晰），并按标准密度重绘全密度 PNG 作为 Android 7.x 回退；② **物理滚转**：移除此前每帧清零姿态的做法，按水平速度 `ω = (vz/r, 0, -vx/r)` 用四元数微分积分 `ball_rot`（单位化，静止不转、移动与位移/半径一致，碰撞变向随即滚转），引擎刚体仍保持锁高与零内力，10 种形状均生效；③ **Vulkan 卡顿/抽帧修复**：交换链改用 FIFO 呈现避免 MAILBOX 丢帧，`create_swapchain` 优先采用 `caps.currentExtent`、按请求尺寸 `reqWidth/reqHeight` 判定重建（避免反复 `vkDeviceWaitIdle` 重建整条交换链），忽略 `VK_SUBOPTIMAL_KHR`，JNI 行缓冲复用消除每帧分配；④ **帧调度**：Vulkan 自驱动线程改为「粗睡 + 最后 1.5ms 让出/自旋」减少唤醒抖动，帧槽迟到超过容差时重置相位，120fps 帧槽容差 2.78ms；⑤ **插帧开关**：设置「外观与显示」新增「插帧 / Frame interpolation」开关（偏好键 `frame_interp`），开启后 Rust Session 以固定 60Hz 步长推进模拟（累加器最多补 4 步）并缓存前后帧状态，`pack_scene` 对球位置 / 挡板位置做线性插值、对球姿态做四元数球面插值（大跳变如换关自动吸附），渲染帧率可高于模拟帧率；⑥ **自检**：`core-rs` Rust **28 项**（新增 `tests/v63_tests.rs` 2 项 + `v62_tests.rs` 滚转断言：插帧子帧位置介于 60Hz 步进之间、挡板平滑、游戏正常得分、关闭后恢复直通、滚动角速度与位移/半径一致）全部通过；桌面 `RimeGameTest` 全量通过（`ballY=[0.260, 0.260]`、`rime version 1.1.0`），Java 侧插帧桥接与 120Hz 帧槽调度经独立校验通过；Vulkan 离屏渲染（lavapipe）通过；APK 2,972,731 字节，SHA-256 `6c19a63f8095af4a552beb9f35288070a712cf8b4869768e369998017812620e`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 51 / versionName 6.3，自适应矢量图标）通过。
- **v6.2 球体手感修复与 120FPS 适配（versionCode 50 / versionName 6.2）**：① 球体锁高——`gravity_scale = 0`，每帧 `lock_ball_pose()` 将球体固定在 `ball_half_y`、垂直速度与角速度归零、姿态置为单位四元数，碰撞不再把球撞飞，`set_ball_shape / set_ball_radius / launch / rescue` 全部同步锁高；② 球体去旋转——发射、救援与每帧更新均清除角速度与力矩，`ball_rot` 全程保持 `(1,0,0,0)`，不再持续自转；③ 侧撞瞬移修复——`rescue_ball()` 不再改写球的位置（仅将速度重新导向砖块场），同时移除会引发竖直飞出/夹缝的旋转与重力分量，实测 10 种形状 × 10 关卡 × 30 秒 120Hz 模拟无单帧位移跳变、高度偏差为 0；④ 120FPS 适配——设置帧率档位新增 `120`（30 / 45 / 60 / 120 / 不限），`MainActivity` 按显示支持模式申请最高刷新率并调用 `Surface.setFrameRate`（Android 11+）同步 GLES / Vulkan 视图；`GameSession` 帧槽容差由固定 6ms 改为 `min(6ms, 间隔/3)`（120fps 为 2.78ms），Vulkan 自驱动线程按完整帧间隔等待，消除高刷下提前放行与速度漂移；⑤ **自检**：`core-rs` Rust **25 项**（新增 `tests/v62_tests.rs` 4 项：60/120fps 下 10 形状 × 900 帧高度恒定 / 零角速度 / 单帧位移约束、方块侧面反弹不瞬移、60fps 与 120fps 轨迹一致、120fps 确定性回放）全部通过；桌面 `RimeGameTest` 全量通过（`ballY=[0.260, 0.260]`、`rime version 1.1.0`）；APK 2,972,373 字节，SHA-256 `81188d2092956d4b83eef301161ad7d3425335446389c4d2689b9c01561f6fbb`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 50 / versionName 6.2）通过。
- **v6.1 同步 Rime Physics Engine 1.1.0（versionCode 49 / versionName 6.1）**：① `com.rime.physics` 五类 Java 绑定与引擎 1.1.0 完全一致；`ModManifest.CURRENT_ENGINE` 升至 `1.1.0`；`core-rs` 升版 `6.1.0` 并链接引擎 `1.1.0`；② Android 双 ABI `librime_jni.so` 与 `librime_game.so` 重新构建打包，启用 CCD 时球体对三角网格地面 / 凸包 / 复合体目标不再隧穿，现有物理参数与玩法保持不变；③ **自检**：引擎 `make test`（Rust 128 项 + C / C++ / Python / Java）、`make lua`、`make java`、`make android` 全部通过；`core-rs` Rust **21 项**（新增 `tests/v61_tests.rs` 2 项：引擎 1.1.0 三角网格 / 凸包 / 复合全形状族 CCD 防隧穿、10 形状在网格地面 + CCD 下 180 帧稳定有限）全部通过；桌面 `RimeGameTest` 全量通过并输出 `rime version 1.1.0`；APK 2,972,373 字节，SHA-256 `ec3d09194e7276df9c30942fd9fcfa03d2be288f6afb676016539f88f041738a`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 49 / versionName 6.1）与 JNI 符号核验通过。
- **v6.0 全面适配 Rime Physics Engine 1.0.1（versionCode 48 / versionName 6.0）**：① **真实形状物理**：`core-rs/src/core.rs` 新增 `make_ball_shape()`，按渲染网格同一几何尺寸（网格外接 0.5，按 2r 缩放）为 10 种球体形状构造引擎形状——球 `Sphere`、立方体 `Box(half=r)`、八面体凸包、圆环 12 球 `Compound`（主半径 0.6r / 球半径 0.4r，`half=(r,0.4r,r)`）、圆柱 `Cylinder(0.7r, 0.71r)`、圆锥凸包（底半径 0.8r / 高 1.6r）、胶囊 `Capsule(0.64r, 0.36r)`、星形凸包（八面体基座 ±0.6r + 8 尖刺至 r）、二十面体凸包、钻石凸包（腰半径 0.76r / 顶底 ±r）；`GameCore::set_ball_shape()` 与 `set_ball_radius()` 运行时重建形状、按引擎 `Shape::volume()/inertia_diag()` 重算质量与惯量、自适应 `ball_half_y` 持球 / 救援高度且保留进度；② **三角网格地面与开关**：`build_floor()` 以 2 三角形静态网格（CCW 朝上）代替盒地面，`set_mesh_floor()` 运行时替换并保持关卡进度；`set_ball_ccd()` 为球体启用引擎 CCD；`set_parallel()` 切换接触岛屿并行；默认全部沿用经典配置（网格地面 / CCD / 并行默认关），物理围墙高度加高到 8 m 防止非球体被砖块弹起后越墙飞出；③ **快照检查点**：`GameCore::save_checkpoint()/restore_checkpoint()` 用引擎快照 v4（含凸包 / 网格 BVH / 复合资产）保存与恢复完整玩法状态，`launch_ball()` / `load_level()` 自动保存，模组 `game.checkpoint()` / `game.rewind()` 可回退（hook 内调用延迟到本次 `update` 结束执行，避免重入）；④ **瞄准辅助线**：`Session::append_overlays()` 在 READY 状态调用引擎 `raycast` 计算至多 3 次反弹的轨迹并写入最多 14 个发光球面，`GameSession.packScene()` 在模组表面与残影后叠加，GLES / Vulkan 自动渲染；⑤ **调试线框**：`rg_session_debug_lines` 输出引擎 `debug_lines`，GLES（`GameRenderer.drawDebugLines`）与 Vulkan（`vulkan_renderer.cpp` 新增 `lines/lineCount` 参数与逐线段旋转矩阵细长方体绘制，`VulkanNative.render` 签名同步）双后端叠加显示；⑥ **Java / JNI 绑定同步**：`com.rime.physics` 五类与引擎 1.0.1 完全一致（`RimeWorld` 新增圆柱 / 凸包 / 网格 / 复合 / 铰链 / 滑动 / 并行 / 重定位 / debugLines），`GameCore` 新增检查点 / 重定位 native 桥（`nativeCheckpointSave/Restore/Rebase`），`GameSession` 新增 5 个物理开关与 `debugLines()`；⑦ **设置与界面**：新增左侧「物理 / PHYSICS」分类（网格地面 / CCD / 并行 / 瞄准辅助线 / 调视线框 5 个开关，中英文三主题适配并持久化到 `rime_breakout` 首选项）；⑧ **模组 API**：`ScriptApi.engineCall()` 新增 40+ 引擎接口——`addBox/addSphere/addCylinder/addCapsule/addHullBox/removeBody`、刚体位置 / 速度 / 旋转读写、`applyImpulse/applyForce`、`raycast/raycastAll/pointQuery/overlapSphere/overlapAabb`、`addHinge/configureHinge/removeHinge`、`addSlider/configureSlider/removeSlider`、`addFixed/addBallSocket/addSpring`、`setCcd/setSensor/setFilter/setMaterial`、摩擦 / 恢复 / 阻尼 / 重力缩放 / 电荷、`setParallel/rebase/setFieldCutoff/setWind/setAirDensity/setMagnusEnabled/setMotionOptimization/setFixedSubsteps`、`debugLines/checkpoint/rewind` 以及 `abiVersion/bodyCount/contactCount/eventCount/hingeCount/sliderCount/jointCount/springCount/rigidCount/memoryUsage/lastStepDtClamped` 属性；`ModManifest.CURRENT_ENGINE` 升至 `1.0.1`；⑨ **引擎修复**：发现并修复 1.0.0 中复合形状对静态三角网格的窄相分发缺陷（先命中网格分支导致环状复合体穿过网格），引擎升至 **1.0.1** 并新增 `tests/compound_mesh_v101.rs`（Rust 122 项）；⑩ **自检**：引擎 `make test`（Rust 122 项 + C / C++ / Python / Java）、`make lua`、`make android` 全部通过；`core-rs` Rust **19 项**（新增 `tests/v6_tests.rs` 7 项：10 形状物理映射 / 全程游玩有限且可得分、网格与盒地面中途互换、6 种新形状检查点逐位回放、CCD / 并行开关、瞄准辅助线 raycast 输出、debug_lines 合法性、快照形状恢复）全部通过；桌面 `RimeGameTest` 全量（含新增 `testV6`：开关 JNI、debugLines=1968、10 形状稳定、检查点逐位回退、模组脚本调用引擎 1.0 接口建铰链 / 圆柱 / 凸包并 raycast / overlap）通过并输出 `rime version 1.0.1`；Vulkan 离屏编译与渲染通过；APK 2,947,797 字节，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 48 / versionName 6.0）与 JNI 符号核验通过。
- **v5.12 球体形状扩展至 10 种**：① 新增 6 种形状：圆柱体（半径 0.35 / 半高 0.355）、圆锥体（底半径 0.40 / 高 0.80）、胶囊体（半径 0.32 / 柱半高 0.18 / 总高 1.0）、星形（星形八面体：八面体基座 0.30 + 8 个尖刺至 0.5）、正二十面体（12 顶点 20 平面三角面）与钻石（8 边双锥、腰半径 0.38），外接半径统一 0.5；② GLES 3.0 `Mesh` 新增 `cylinder(28)` / `cone(28)` / `capsule(28, 8)` / `star()` / `icosahedron()` / `diamond(8)` 及通用 `Builder`（顶点数组自动扩容、平面三角法线统一朝外校正），`GameRenderer.ballMeshes` 扩展为 10 项；Vulkan 同步新增 `build_cylinder / build_cone / build_capsule / build_star / build_icosahedron / build_diamond`、对应 `Mesh` 字段与销毁调用，绘制选择链扩展至 `ballShape == 9`（碰撞仍按球体计算）；③ 设置「形状」改为三列等宽换行网格（3+3+3+1），中英文形状名称各 10 项；英文按名称长度自适应字号（Icosahedron 8.0 / Octahedron 8.5 / Cylinder 9.0），漫画主题英文使用 0.01em 字距避免大写长词截断；④ Rust `BALL_SHAPES` 与 Java `GameCore.BALL_SHAPES` 均提升至 10，形状编号夹紧到 0–9；⑤ **自检**：Rust 全量 **12 项**通过（`v511_tests` 增补上限 9 的夹紧断言）、Robolectric 新增 `V512ShapesTest` 5 项（十形状常量与夹紧、6 个新网格顶点/法线/索引合法性、二十面体 20 面 / 12 唯一顶点 / 平面法线朝外、三主题中英文控件交互、渲染与核心接线；全量 **58 项**通过）、桌面 `RimeGameTest` 通过、Java→JNI→Rust 桥接输出 `BALL BRIDGE OK`（形状 99 夹紧至 9）、Vulkan 离屏渲染 10 种形状 PNG 目检、窄屏 411dp / 宽屏 1600dp 与三套主题中英文设置界面截图目检无截断；APK 2,251,477 字节，SHA-256 `472bc1ad89678ef096d4435a1932dd703f5f5882865f5b6598cbceb4abddbfc9`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 47 / versionName 5.12，默认图标 `ic_launcher_light`）与新增 JNI 导出符号核验通过。
- **v5.11 球体外观自定义（形状 / 颜色 / 大小）**：① Rust 核心 `GameCore::set_ball_radius()` 将半径夹紧在 0.16–0.42 并运行时替换 `Shape::Sphere`、重算质量 / 转动惯量 / AABB、同步持球与救援高度且不重置关卡与得分，`Session` 新增 `ball_shape` / `ball_color` 并通过 scene 尾部预留槽位（1 半径、2 形状、10/11/15 RGB）下发；新增 `rg_session_set_ball_radius/shape/color` → C shim → JNI 桥接（`nativeSessionSetBallRadius/Shape/Color`）；② 设置「操控」新增「球体外观」区：4 种形状（球体 / 立方体 / 八面体 / 圆环）、8 种颜色（冰白 / 青 / 粉 / 金 / 绿 / 紫 / 橙 / 红）与 0.16–0.42 大小滑块（步进 0.01，实时显示数值），完整中英文文案与 Hyper / Material 3 / Manga 三套主题样式，偏好持久化 `ball_shape` / `ball_color` / `ball_radius`；③ GLES 3.0 新增 `Mesh.octahedron()`（8 面独立法线）与 `Mesh.torus(36, 18)` 网格并按所选形状、半径（含阴影）与颜色绘制；Vulkan 后端同步实现 `build_octahedron` / `build_torus` 网格生成与销毁，并从场景尾部读取半径 / 形状 / 颜色渲染；物理碰撞始终按球体计算；④ **自检**：Rust 新增 `v511_tests` 2 项（全量 **12 项**通过）、Robolectric 新增 `V511BallAppearanceTest` 5 项（常量夹紧、三主题球体控件交互、中英文切换、两套形状网格顶点/法线合法性、渲染与桥接接线；全量 **53 项**通过）、桌面 `RimeGameTest` 通过、Java→JNI→Rust 端到端桥接验证输出 `BALL BRIDGE OK`、Vulkan 离屏渲染四种形状 × 颜色 × 半径 PNG 目检、三主题设置界面截图目检无裁切；APK 2,239,189 字节，SHA-256 `34a6dc7d04355446d73e8201fef85ececeac1a168d9ad0b235ad31895b8a9377`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 46 / versionName 5.11）与新增 JNI 导出符号核验通过。
- **v5.10 默认亮色图标、关于页多语言与语言跟随系统**：① 默认启动图标改为亮色 `ic_launcher_light`（`application` 图标与 `.LauncherLight` 别名默认启用，`.LauncherDark` 默认禁用，`app_icon` 默认值为 1），设置中的应用图标选项改为亮色在前；② 「关于」页面文案重写为分段结构并按当前语言显示（`ABOUT_TEXT_ZH` / `ABOUT_TEXT_EN`，切换语言时经 `updateLanguage()` 即时刷新正文与副标题）；③ 语言设置新增「跟随系统」：`lang_setting` 持久化 `0 中文 / 1 English / 2 跟随系统`，`resolveLang()` 按系统 Locale 语言解析（`zh` 开头为中文，其余英文），旧版本保存的 `lang` 值自动迁移为固定语言；④ **自检**：新增 `V59SystemLangTest` 4 项（三态解析、三语言 chip 交互、关于页中英即时切换、MainActivity 接线），Robolectric 全量 **50 项**通过；APK 2,230,997 字节，SHA-256 `827170a00d738af19a0406386fe704982765ce58287a0e56ef82942ada2b5e23`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 45 / versionName 5.10，默认图标 `ic_launcher_light`）通过。
- **v5.9 应用图标可切换**：① 将资料库提供的 `rime-breakout-icon.svg`（深色）与 `rime-breakout-icon-light.png`（浅色，1024×1024）生成 5 档密度 mipmap（`ic_launcher_dark` / `ic_launcher_light`，48 / 72 / 96 / 192 / 256 px），原图保存在 `icons/`；② `AndroidManifest.xml` 将启动入口改为 `.LauncherDark`（默认启用）与 `.LauncherLight`（默认禁用）两个 `activity-alias`，`targetActivity` 均为 `.MainActivity`；③ `MainActivity` 读取并持久化 `app_icon` 偏好，调用 `PackageManager.setComponentEnabledSetting(..., DONT_KILL_APP)` 同步组件状态，启动时再校准一次；④ 设置「外观与显示」新增「应用图标」选项（深色 / 浅色，带图标预览与选中角标，中英文文案与三套 UI 风格一致）。**自检**：新增 `V59AppIconTest` 3 项（Manifest 别名 / 图标资源 / 中英文与三风格交互），Robolectric 全量 **46 项**、`core-rs` Rust **10 项**与桌面 `RimeGameTest` 全部通过；APK 2,230,997 字节，SHA-256 `686f657022f8f0e8ae431fc77cafa37a4b6c276c4154f6447eb75c714343f961`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 44 / versionName 5.9）通过。
- **v5.8 同步 Rime Physics Engine 0.8.0**：① `RimeNative.java` / `RimeWorld.java` 与引擎 0.8.0 完全同步（新增 27 个 native 入口与对应封装：动作优化、欧拉角动量、伯努利、理想气体、牛顿冷却、斯特藩-玻尔兹曼热辐射与刚体热学字段），`ModManifest.CURRENT_ENGINE` 升至 `0.8.0`，`core-rs` 升版 `5.8.0` 并通过路径依赖编译引擎 0.8.0 物理核心；② Android 双 ABI `librime_jni.so`（各 140 个 JNI native 入口，内部链接 140 个 C ABI 函数）与 `librime_game.so` 重新构建打包，游戏现有物理参数与玩法保持不变，新能力可供模组与后续关卡按需调用；③ **自检**：引擎 0.8.0 `make test`（Rust 63 项 + C / C++ / Python / Java）、`make lua` 与 `make android` 全部通过；游戏 `core-rs` Rust 10 项、Robolectric **43 项**（含 `V55ModSettingsUiTest.engine070IsSynced` 断言更新为 `0.8.0`）与桌面 `RimeGameTest` 全量通过并输出 `rime version 0.8.0`；APK 2,164,594 字节，SHA-256 `8ea787df93b7a12463ed04298064b6c6527971bcea4f6eab14eb8519fe90baae`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 43 / versionName 5.8）通过。
- **v5.7 开关细节规范化打磨**：① M3 开态轨道去除多余 1.2dp 描边（消除 thumb 周围偏厚的深棕环），关态保留 1dp `outline` 描边并按 `1 - t` 平滑淡出；② M3 thumb 按规范增加 1dp elevation 柔和阴影，态层改为以 thumb 为中心的 40dp 圆、12% 强调色并裁剪在 View 边界内；③ 三套风格 View 尺寸扩展至 48dp 最小触摸目标（M3 56×48 / Hyper 52×48 / Comic 60×48，视觉轨道尺寸不变且 Comic 阴影整体居中），Hyper 轨道补 1dp 淡描边；④ `Md3.rowToggle()` 增加整行 ripple 按压反馈；⑤ **自检**：`V56SwitchTest` 新增 48dp 热区与整行 ripple 断言，Robolectric 全量 **43 项**通过、三风格 × 开/关/4 档过渡/按压共 30 张像素与「画面」分区截图核验通过；APK 2,135,922 字节，SHA-256 `5b0fc624caee8b482f0cd0015b36f8f32d411908561b6aef6ff1757cd333a8a8`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 42 / versionName 5.7）通过。

- **v5.6 开关按钮按压与过渡渲染修复**：① `Md3.Switch` 用圆角轨道 `Path` 裁剪替代按宽度直接绘制固定圆角矩形，消除动画中途轨道激活色缩成细长竖条的畸变；② M3 / Hyper 的按压态层限制在轨道路径内且绘制于 thumb 下方，并以强调色低透明替代黑色脏圆，不再越界或把 thumb 染灰；③ 轨道与 thumb 颜色全程平滑插值、描边始终保留，消除中途边框闪失与颜色硬跳变；④ 动画改用 210ms `DecelerateInterpolator` 且不受「灵动视效」开关抑制，新增 `Md3.rowToggle()` 使设置开关整行可点；⑤ **自检**：新增 `V56SwitchTest` 2 项（三风格 × 开/关/4 档中间态 × 按压/非按压共 30 张像素断言无越界 + 整行点击/单击不重复/真实 MotionEvent 缩放归位）通过，Robolectric 全量 **43 项**通过，Rust 与桌面回归通过；APK 2,135,922 字节，SHA-256 `a2e078fcf28135d9321fe678c9c4cedcf131473747097e6ca8166a2a088ec49e`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 41 / versionName 5.6）通过。

- **v5.5 引擎 0.7.1 同步、模组加载器 API v2 与可折叠模组设置**：① 同步 Rime Physics Engine **0.7.1** 的 `RimeNative.java` / `RimeWorld.java` / `RimeSpringInfo.java` 与 arm64-v8a / x86_64 `librime_jni.so`（各 113 个 `rime_` 导出符号），`RimeWorld.version()` 实测 `0.7.1`，`RimeWorld.wrap(long)` 非拥有所有权包装与 `close()` 所有权判定避免双重释放；② `ModManifest` 升级至 `FORMAT = 2` / `API_VERSION = 2`，支持 `mod.txt` KV 与 `mod.json` JSON、裸值集合 `{ a, b }`、语义版本约束（`>= > <= < = != ^`）、`requires / conflicts / load_after / category / tags / assets`；③ `ModRuntime` 实质重构：清单/API/版本门槛校验、Kahn 依赖拓扑排序、循环与冲突检测、zip `assets/*` 资源加载（最多 16 文件 / 64 KB）、`reload()` 热重载、`uninstall(id)` 卸载、`loadReport()` 诊断报告、`isFolded/setFolded` 折叠持久化与扩展 `hostCall`；④ 设置「模组」分区改为可折叠卡片 + 全部展开/收起 + 重载 + 卸载，设置项按 `group` 分组、choice chip 自动换行（顺带修复 `Md3.chip()` 忽略 `text` 参数的长期缺陷）；⑤ `Script` / `ScriptApi` 扩充 `game.*` / `scene.*` / `mod.*` 与 30+ 全局函数，修复 `spawn` / `clearParticles` 空桩与 `addSurface` 参数边界（`>= 15`），支持单引号字符串；⑥ **自检**：引擎 0.7.1 `make test`（Rust 53 项 + C / C++ / Python / Java）、`make lua` 与 `make android` 全部通过；游戏 `core-rs` Rust 10 项通过、Robolectric **40 项**（含 `V55ModLoaderTest` 6 项与 `V55ModSettingsUiTest` 2 项）全部通过、桌面 `RimeGameTest` 全量通过并输出 `rime version 0.7.1`、三风格 × 折叠/展开共 6 张视觉截图核验无裁切/穿模；APK 2,135,922 字节，SHA-256 `1d741f29f977624b8168b0194b1345bb85bcb176512940478126fea30304627d`，`zipalign -c -p 4`、`apksigner verify`（v2/v3）、`aapt dump badging`（versionCode 40 / versionName 5.5）通过。
- **v5.4 反停滞救援、灵敏度 4.0×、挡板配色与真实残影**：① Rust `GameCore` 新增 `check_stagnation()` / `rescue_ball()`：`regulate_ball()` 对低速（< 0.25× 目标速度）或非有限速度不再直接返回而是触发救援，连续位移低于预期 22% 累计超过 0.32s 时判定墙角/夹缝停滞，自动把球移回场内并朝砖块场发射，**不扣生命**；② Rust 与 Java 同步 `SENS_MAX = 4.0`（`paddle_max_speed() = 14 + 14×sensitivity`），`clampf()` 与 `set_sensitivity()` 处理非有限输入；③ 新增 6 色挡板颜色预设（青 / 白 / 粉 / 金 / 绿 / 紫），持久化在 SharedPreferences，经 `GameSession.flushPending()` 传入 Rust `Session::set_paddle_color()`，scene layout `10/11/12` 通道驱动 GLES 与 Vulkan 挡板本体、点光源与残影；④ 残影改为 10 个时间片、按采样窗口内挡板扫过距离拉伸宽度、继承挡板色随年龄暗化、alpha 二次衰减与速度强度调制；⑤ 全仓检索修复 `VulkanView` 渲染线程重启竞态、`UpdateChecker.readAll()` 资源关闭与 `parseVersion()` 数值溢出、Hyper UI 白色挡板颜色 pill 淡边框；⑥ README 顶部新增 `logo.png`（游戏商标）与 `engine_logo.png`（引擎标识）图片展示；⑦ **自检**：`core-rs` Rust **10 项**（含新增 `v54_tests.rs` 3 项）、Robolectric UI 回归 **32 项**（含 `V54PaddleColorTest` 2 项）、桌面 `RimeGameTest` 全量（残影 `maxGhosts=10 alpha=[0.004, 0.300]`，通关至 3 关、game over / restart 正常）与三风格视觉截图全部通过；APK 2,103,154 字节，SHA-256 `b54dc6036ab9731bd528e8c2889b325b42d6a9dcc5dd702b7a0beb34cda848e0`，`zipalign -c -p 4` 与 APK v2/v3 签名校验通过。
- **v5.1 长时稳定性、Comic 细节与关于页重构**：① `GameSession` 将所有 native Session 调用收敛到渲染线程，UI 线程仅写 volatile 意图字段（触摸 / 暂停 / 光影 / 残影 / 语言 / 灵敏度 / HUD 刷新），由 `flushPending()` 在 `tick()` 中统一应用，消除 UI 线程与 GLES / Vulkan 渲染线程对同一 Rust `Session` 的无锁并发调用；`GameCore.bricks` / `scorePopups` 补 `synchronized`；`core-rs/src/ffi.rs` 对 `cap <= 0` 与短 buffer 做边界防御；`GameRenderer.onDrawFrame()` 增加 Java 单帧异常兜底，`MainActivity.onDestroy()` 暂停渲染视图并幂等释放 `session.dispose()`；② Comic 风格改为半透明墨色硬阴影（`0x99141414`）、左栏背景透明共享外壳纸张网点、隐藏左栏选中竖条，消除角部黑块与底纹断层；③ 「关于」从底部按钮 / 独立弹窗迁至设置左侧第 7 个分类 `SECTION_ABOUT`，右侧上方官方 logo + 字样、下方版本 / 说明 / 检测新版本 / 状态 / 入口链接，新增 `showAboutSection()` 与 `refreshAboutStatus()`；④ 新增 `core-rs/tests/stability_tests.rs`（模拟 10 分钟 36,000 帧 Session 更新与 packScene / appendTrail / particles 全 finite 有界 + FFI 边界回归），Rust 共 **7 项**全部通过；Robolectric **23 项 UI 回归**（含新增 `AboutAndPolishTest` 3 项）全部通过；APK v2/v3 签名、`zipalign -c -p 4`、`aapt dump badging`（versionCode 36 / versionName 5.1）通过。
- **v5.0 游戏商标与启动图标上线**：资料库 SVG 商标（512×512，砖块 + 蓝球 + 橙色挡板 + RIME 徽记）保存为 `app/src/main/assets/game_logo.svg` 并在本 README 顶部居中展示；通过 `cairosvg` 渲染 48 / 72 / 96 / 192 / 256 px 五档 `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png` 并替换 `@mipmap/ic_launcher`，APK 内 SVG 字节与源完全一致、五档图标像素与源图逐像素一致；`aapt dump badging` 确认 160/240/320/480/640 五档 `application-icon` 齐全；20 项 UI 回归与 5 项 Rust 核心测试通过，APK v2/v3 签名、`zipalign -c -p 4`、`aapt dump badging`（versionCode 35 / versionName 5.0）通过。
- **v4.12 风格预览缩略图圆角裁切修复**：Robolectric 4.11.1（SDK 34 / 原生 Skia，竖屏 411dp×891dp 与横屏 800dp×450dp）共 **20 项 UI / 动效 / 双栏 / 标识测试**全部通过（`UiThemeTest` 7 项 + `MotionRegressionTest` 5 项 + `SplitPaneTest` 2 项 + `BrandWatermarkTest` 3 项 + `LandscapeSettingsTest` 3 项）——新增 `stylePreviewThumbnailsClearCardCorners`，对三风格 × 三张预览断言卡片内边距与 `Md3.optionCardRadiusDp()` 满足圆角安全不等式 `(R-P)²+(R-T)² ≤ R²` 且预览自身启用圆角裁剪；输出 `style_0/1/2.png`、`landscape_0/1/2.png` 逐张目检，Hyper / Classic / Manga 预览缩略图四角完整、无弧形缺口；`core-rs` 5 项 Rust 测试、APK v2/v3 签名、`zipalign -c -p 4`、`aapt dump badging`（versionCode 34 / versionName 4.12）通过。
- **v4.11 横屏「外观与显示」风格预览穿模修复**：Robolectric 4.11.1（SDK 34 / 原生 Skia，**横屏 800dp×450dp / 1600×900 @xhdpi** 布局回归）共 **19 项 UI / 动效 / 双栏 / 标识测试**全部通过（`UiThemeTest` 7 项 + `MotionRegressionTest` 5 项 + `SplitPaneTest` 2 项 + `BrandWatermarkTest` 3 项 + 新增 `LandscapeSettingsTest` 2 项）——① 三风格 × 全部分类下断言设置对话框总高 ≤ `screenH*0.94`、顶部标题栏与底部「关于 / 关闭」操作栏高度 > 0 且完整可见、左右双栏滚动上限一致，三张 UI 风格预览卡随右侧滚动展示不被窗口裁断；② 在横屏下实际点击 Hyper / Classic / Manga 风格卡并断言切换即时生效、布局与操作栏不塌缩；③ 输出 `/tmp/uitest/landscape_0.png`、`landscape_1.png`、`landscape_2.png` 目检通过；`core-rs` 5 项 Rust 测试、APK v2/v3 签名、`zipalign -c -p 4`、`aapt dump badging`（versionCode 33 / versionName 4.11）通过。
- **v4.10 缩小无背景原版 logo**：Robolectric 4.11.1（SDK 34 / 原生 Skia）17 项 UI / 动效 / 标识测试全部通过；`BrandWatermarkTest` 新增透明背景断言（白色根视图上右下角空白像素为纯白、`getBackground() == null`）、宽 ≤ 108dp 与 640×240 等比断言，渲染输出 `/tmp/uitest/watermark_new.png` 目检通过；`core-rs` 5 项 Rust 测试、APK v2/v3 签名、`zipalign -c -p 4`、`aapt dump badging`（versionCode 32 / versionName 4.10）通过。
- **v4.9 原版 logo 与顶层防遮挡**：Robolectric 4.11.1（SDK 34 / 原生 Skia）共 **17 项 UI / 动效 / 标识测试**全部通过（`UiThemeTest` 7 项 + `MotionRegressionTest` 5 项 + `SplitPaneTest` 2 项 + `BrandWatermarkTest` 3 项）——新增 `watermarkTopmostWindowNeverCoveredByDialogs` 断言顶层面板类型为 `TYPE_APPLICATION_PANEL`（高于所有 `TYPE_APPLICATION` Dialog）、含 `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE`、右下角重力、640×240 等比尺寸，且设置对话框打开期间水印窗口仍常驻；`watermarkRendersRealRimeLogo` 断言 1280×480 原版 logo 解码与 RIME 白字 / `#45C2F5` 蓝点 / `#94A3B8` 副标题像素渲染，并输出 `/tmp/uitest/watermark_new.png` 目检；`core-rs` 5 项 Rust 测试、引擎 17 项 Rust 测试、APK v2/v3 签名、`zipalign -c -p 4`、`aapt dump badging`（versionCode 31 / versionName 4.9）与 `assets/rime_logo.png`（24,049 字节）打包校验通过。
- **v4.8 双栏设置与右下角常驻标识**：Robolectric 4.11.1（SDK 34 / 原生 Skia）共 **16 项 UI / 动效 / 标识测试**全部通过（`UiThemeTest` 7 项 + `MotionRegressionTest` 5 项 + 新增 `SplitPaneTest` 2 项 + `BrandWatermarkTest` 2 项）——① 三风格 × 全部分类的左右双栏结构、左侧导航切换、右侧选项点击、语言切换与原生渲染目检；② 水印右下角锚定、logo 真实资产解码、品牌文字与 logo 像素渲染、不可点击 / 不可聚焦 / 触摸穿透、`dispatchTouchEvent` 返回 false、15 组风格 × 强调色 × 灵动开关切换后 alpha/scale/translation 不变、设置中无隐藏水印开关、资产缺失时矢量回退；③ `RimeGameTest`、APK v2/v3 签名、`zipalign -c -p 4`、`aapt dump badging`（versionCode 30 / versionName 4.8）及 `assets/rime_logo.png`（17,515 字节）打包校验通过。
- **v4.7 UI 与灵动视效修复**：Robolectric 4.11.1（SDK 34 / 原生 Skia）共 **12 项 UI / 动效测试**全部通过（`UiThemeTest` 7 项 + 新增 `MotionRegressionTest` 5 项）——① 连续 24 次快速切换风格 / 强调色，断言无视图 alpha 淡出、活跃动画有界、Dialog 始终打开、结束后全部归位且 OpenGL / Vulkan chip 仍可点击、关闭后 `ACTIVE` 清空；② 外部 `OnTouchListener` 与弹性按压共存不被覆盖，按下态与回弹正确；③ 灵动开启下经 Dialog shell 分发真实 `MotionEvent` 到 Vulkan chip 与「Lively motion」开关，点击生效且无残留缩放；④ HUD 高频 `postHud` 40 次脉冲节流（活跃动画 ≤ 3）且关闭后归位；⑤ 灵动开启时设置面板渲染与 15 组对比度、三风格 HUD + 三横杠菜单目检通过；`RimeGameTest` 全部通过；`apksigner verify`（v2 / v3）与 `aapt dump badging`（versionCode 29 / versionName 4.7）通过。
- **v4.6 三横杠菜单与灵动视效**：Robolectric 4.11.1（SDK 34 / 原生 Skia）扩展 `UiThemeTest` 7 项全部通过——① 三种风格下右上角 `MenuView` 渲染核对（纯三条横线、无背景、与 HUD 同色系、深色场景可读）；② 新增 `livelyMotionAndMenuTest`：灵动视效默认关、点击「Lively motion」开关后 `Theme.livelyMotion()` / `Md3.LIVELY` / `Motion.enabled()` 同步为开并持久化，动画结束后所有视图 alpha / scale / translationY 强制归位，开启状态下点击 Vulkan chip / 风格卡片 / 关闭灵动视效 / OpenGL chip 全部有效，且 `MenuView.getBackground() == null` 且点击正常；③ 原有三风格 × 5 强调色 15 组对比度、真实 MotionEvent 触摸分发、UI 流程与「关于 / 更新」对话框回归全部通过；`RimeGameTest` 全部通过；`apksigner verify`（v2 / v3）与 `aapt dump badging`（versionCode 28 / versionName 4.6）通过。
- **v4.5 三套界面重做与点击修复**：用 Robolectric 4.11.1（SDK 34，原生 Skia 渲染）编写界面测试 `UiThemeTest`——① 渲染三套风格完整设置面板与「关于」对话框核对视觉（两列选项卡片、预览缩略图、勾选角标、胶囊/方框控件、纸张网点与硬阴影）；② 实际点击风格卡片 / accent 色块 / Vulkan chip / 中文 chip / 开关 / 关闭按钮，断言 host 回调被触发且对话框保持同一实例并显示中；关闭后重新 `show()` 可再次打开，风格卡片继续可点；③ 向 shell 分发真实 MotionEvent DOWN/UP（点在卡片标题与 chip 上），验证触摸命中与冒泡有效；④ 三种风格 × 5 个强调色共 15 组，断言 ON_PRIMARY/PRIMARY、正文/卡片、chip、HUD、secondary container 等对比度 ≥ 3.0–4.5；⑤ HUD 与齿轮按钮在深色场景上渲染检查；全部通过。
- **v4.4 主题切换修复**：三套风格预览缩略图重写（Hyper UI 小圆角描边卡片 + 锐利实心按钮；Clean Material 3 大圆角无描边卡片 + 胶囊按钮 + 圆形开关；Inked comic panels 纸面粗描边 + 右下硬阴影 + 排线 + 粗描边按钮，选中卡片右上角 accent 圆底对勾）；修复 `Theme.onFor` 对比色两分支同为深色导致 accent 按钮文字发黑（改为亮度 > 0.42 深字、否则白字，勾选对勾同步）；`SettingsUi.reopen()` 先 `dialog = null` 断开引用、dismiss 旧面板、`closeDialogRefs()` 清理后再同步 `show()` 重建，`MainActivity.onThemeChanged` 改调 `reopen()`，不再依赖 `dismiss()` 的异步 OnDismiss 回调时序（修复切换后旧面板已关、新面板不显示/设置打不开）；`Md3.card()` 去掉会污染分区标题的大写化副作用；`RimeGameTest` 全部通过；APK `apksigner verify`（v2 / v3）、`zipalign -c -p 4`、`aapt2 dump badging`（versionCode 26 / versionName 4.4、仅 INTERNET 权限）。
- **v4.3 引擎 0.6.0 同步、主题系统与模组移除**：复制引擎 0.6.0 Java 绑定（保留 `RimeWorld.wrap` 非拥有句柄扩展），`RimeWorld` 新增 `setSensor/isSensor/setFilter/getFilterGroup/getFilterMask/getAabb/raycast/pointQuery`；`RimeWorld.version()` 返回 `0.6.0`；`RimeGameTest` 全部通过（模组测试改为磁盘安装方式验证外部模组加载、设置持久化与 zip 导入，断言内置模组列表为空）；`LongRun` 307.3 秒进入第 6 关 3 条命未丢；主题系统三风格 + 5 色 accent 桌面冒烟验证（令牌写入、卡片/圆点选择器、界面重建）；光影模型更新后 GLES 与 Vulkan 着色器一致（半球环境光 + 补光 + 双瓣高光 + 背景抖动），Vulkan SPIR-V 重新编译；APK `apksigner verify`（v2 / v3）、`zipalign -c -p 4`、`aapt2 dump badging`（versionCode 25 / versionName 4.3、仅 INTERNET 权限）。
- **v4.2 引擎同步、Clean Material 3 与回归**：复制引擎 0.5.0 Java 绑定（保留 `RimeWorld.wrap` 非拥有句柄扩展）；`RimeWorld.version()` 返回 `0.5.0`，69 个 JNI native 方法双 ABI 符号匹配；`RimeGameTest` 全部通过、`LongRun` 307.3 秒进入第 6 关 3 条命未丢；APK `apksigner verify`（v2 / v3）、`zipalign -c -p 4`、`aapt2 dump badging`（versionCode 24 / versionName 4.2、仅 INTERNET 权限）；APK 内两 ABI `librime_jni.so` SHA-256 与引擎 `build/android` 一致（arm64-v8a `ed9847bdaa573732fc029b29b430901a7e16d5bed7ea110fde6561dca4656f91`、x86_64 `447c10a4f8b0ae3e9c39bb5da2716e90bbb037c54fb314dda588a7d305d2be0f`）；UI 代码已切换为 M3 深色基线令牌与组件，旧青色 UI 令牌无残留（积分跳字描边可选色保留青色）。
- **v4.1 引擎同步与回归**：复制引擎 0.4.0 的 Java 绑定（保留游戏侧 `RimeWorld.wrap` 非拥有句柄扩展）；`RimeWorld.version()` 返回 `0.4.0`；`RimeGameTest` 全部通过；`LongRun` 307.3 秒进入第 6 关、3 条命未丢、无 NaN；APK `apksigner verify`（v2 / v3）、`zipalign -c -p 4`、`aapt2 dump badging`（versionCode 23 / versionName 4.1、仅 INTERNET 权限）；APK 内两种 ABI 的 `librime_jni.so` SHA-256 与引擎 `build/android` 产物一致（arm64-v8a `07f180a34c065f3a221d895a353003d07dfd7481bd97239ce8fef9926e1f1d9d`、x86_64 `4e17d94ec789dfcb3f147d840a2feb6e9536ef710aab97d70af491f5c33f37c6`）。
- **核心逻辑（桌面 JVM 调用引擎 Linux JNI）**：`test/RimeGameTest.java`
  - 设置：默认英文 HUD；中 / 英文案切换；`mapTouch`（2.0× 时 0.75 → 2.9；0.5× → 1.0875）；灵敏度钳制 0.5–2.5；挡板最大速度 28 / 49 m/s 与单帧位移 0.467 / 0.817 m。
  - 会话：HUD 回调推送；点击发球进入 PLAYING；`packScene` 中球位置 / 四元数 / 挡板 / 砖块 / 粒子计数与对象状态逐项一致；暂停期间球不动。
  - 会话扩展（v2.0）：`SCENE_FLOATS = 4080`；默认 tail（表面数 0、glow 1、bgTop / bgBottom / vignette / glowTint 默认值）；`setLighting(false)` 后 tail 的 glow 变 0。
  - 模组（v2.0 / v2.1）：清单解析（字段、声明、`settings.*#key`、数组选项、缺少 id 报错）；两个内置模组加载成功且各有 4 个设置项；滑块越界钳制到上限、3.33 按步长对齐到 3.0；选项非法值回退默认；极光模组 3 / 5 个粒子表面数量、暮光紫配色与默认配色背景色、暗角、辉光、表面字段合法、`aurora_on` 关闭后恢复默认天空、模组开关关闭 / 重新启用；**极光粒子始终位于场地上空安全范围（|x| ≤ 3.8、y 1.1–4.4、z −8.8 至 −1.6），透明度在 [0,1]，连续 240 帧内至少在随机位置重生一次（v2.1）**；连击模组 `brick_hit` 倍率 1 → 2、关闭后回到 1、左侧提示 `COMBO x2` 且主 HUD 保留比分、5 秒超时清零、掉球清零、自定义 `combo_window` 时限生效、禁用后不显示，以及 `HudSink` 三参回调推送侧边文本（v2.2）；外部模组目录加载（`my_mod`）、脚本语法错误模组（`bad_mod`）失败隔离、HUD 文本与开关、`launch` 返回值生效（8 → 12）；模组开关与设置（滑块 / 选项 / 开关 / 上限）重建运行时后仍从 `mod_prefs.txt` 恢复。
  - 模组导入（v2.1）：单子目录 zip 与根目录 zip 均导入成功并加载、HUD 脚本生效、导入设置生效；`../` 路径与 `__MACOSX` / `._*` / 额外文件不会落到目录外或写入目录；同 id 覆盖更新（版本 1.0 → 2.0、脚本替换）；缺 `mod.txt`、内置 id 冲突、脚本语法错误、多 `mod.txt`、空包、非法 id 全部拒绝，且失败导入不破坏已安装模组。
  - 积分跳字（v2.1）：命中 `+20`（倍率 2）与击碎 `+130`（含 `40 × maxHp` 奖励）的增量与分数变化一致；跳字位置贴合被撞砖块（y = 砖块 y + 0.55，x 轻微错开）；生命周期结束自动移除；重开关卡清空。
  - 粒子上限：整局游玩直到 GAME OVER 期间 `particles` 始终不超过 `MAX_PARTICLES`（256），打包粒子数与列表一致；超过上限时淘汰最旧粒子。
  - 物理引擎版本：`RimeWorld.version()` 返回 `0.6.0`，且 77 个 Java native 方法（含 CCD / 静摩擦 / 滚动阻力 / 距离关节、休眠 / 热启动开关、经典物理定律套件、射线投射 / 点查询 / 传感器 / 碰撞过滤）在两个 ABI 的 `librime_jni.so` 中符号全部匹配。
  - 更新检测：`UpdateChecker` 版本解析（`v1.15.2-beta` → 1.15.2）、多位数版本比较（1.10 > 1.9、2.0 > 1.99、1.5 == v1.5）、Release JSON 解析（tag / release 页面 / APK 资产 URL）、同版本不误报、异常 JSON 返回失败。
  - 砖块随机布局：第 1 关 22 块且 3 个空位（每行恰好 1 个），22 块颜色全部不同且各分量在 `[0,1]`；两次 `new GameCore()` 的坐标、耐久与 RGB 逐块完全一致；第 2 关 30 块、第 3 关 36 块；`packScene` 砖块 7 个 float 与对象逐项一致。
  - 关卡：AI 追球约 105.1 秒清完第 1–2 关进入第 3 关；长时测试（`test/LongRun.java`）307.3 秒进入第 6 关、3 条命未丢、无 NaN；漏球测试 3 条命依次丢失进入 GAME OVER，点击后分数 / 关卡 / 砖块 / 生命重置。
- **着色器**：5 个 GLSL ES 100 着色器与 7 个 Vulkan GLSL 450 着色器（`obj` / `floor` / `bg` / `surf`）通过 `glslangValidator` / `glslangValidator -V` 与 `spirv-val`。
- **Vulkan 渲染路径**：桌面 lavapipe 离屏渲染成功；默认无模组画面与 v1.9 默认画面逐字节一致；`sky` 参数写入 tail 后天空变为暮光紫；`surf` 参数绘制 4 个演示表面（盒子与球体）；`RIME_DUMP_SCENE` 校验场景尾与表面数据布局（base=2512、tail=4064、floats=4080）。
- **OpenGL 渲染路径**：与 Vulkan 使用同一份 `SCENE_FLOATS=4080` 场景数据；背景由 tail 的渐变 / 辉光 / 暗角参数驱动，表面按 shape 选择立方体 / 球 / 平面 / 圆盘并叠加自发光与场景辉光。
- **APK**：`apksigner verify`（v2/v3）、`zipalign -c -p 4`、`aapt2 dump badging`（versionCode 24 / versionName 4.2、仅 INTERNET 权限）、`readelf -d`（依赖仅系统库、无 `TEXTREL`）、JNI 符号（`create / render / destroy / setLighting`，已无 `setBackground`）与 50 个 Java native 方法逐项一致、`classes.dex` 不再包含内置模组（v4.3 起移除）、`GearView` / `ImportResult` / `ScorePopup` / `importZip`（v2.1）；APK 内 `lib/arm64-v8a/librime_jni.so` 与 `lib/x86_64/librime_jni.so` 的 SHA-256 与引擎 0.3.0 最新构建产物一致（`010c7ca6…` / `c010302a…`）。
- **Vulkan 性能与回归（v2.3 实例化重构）**：
  - **卡顿根因**：此前 Vulkan 所有物体（含不透明砖块、墙、粒子）都开启 `blendEnable=VK_TRUE` 使移动 GPU 无法做 early-z 遮挡剔除，且每帧约 300–430 次 `vkCmdDrawIndexed` 逐个推 push constants 与绑缓冲，驱动 CPU 开销极高。
  - **本次优化**：① 不透明物体管线（`objPipe` / `instPipe`）关闭混合恢复硬件 early-z（地面羽化与阴影、透明表面走独立 `instBlendPipe`）；② 新增实例化绘制（`inst.vert` / `inst.frag` + per-instance 顶点属性 `binding=1, inputRate=INSTANCE`，持久映射 40 KB 实例缓冲），把墙/描边 + 砖块 + 粒子 + 盒形不透明表面合并成 **1 次实例化 draw**，球体/平面/圆盘表面各自合并，透明表面分组实例化；默认场景 draw call 从 ~300 次降到 **约 6–8 次**（降幅 >95%）；③ 保留 v2.2 的相机 UBO 持久映射、绑定状态缓存、push 去重、`ONE_TIME_SUBMIT` 与 `MAILBOX` 优先。曾测试背面剔除，因程序化立方体绕序不统一会导致像素变化而放弃（画面保持原样）。
  - **实测数据（桌面 lavapipe/llvmpipe 离屏）**：压力场景（64 砖 + 256 粒子 + 96 表面）纯 CPU 命令录制平均耗时从 **95.8 µs/帧降至 3.4 µs/帧（降低约 96%）**；含软光栅整帧耗时从 **14.44 ms 降至 11.31 ms（提升约 22%）**。默认 1600×720 画面与优化前 345.6 万字节像素对比仅 8 个字节存在 1/255 的浮点舍入差异（视觉完全一致），带 4 个演示表面的 `surf` 场景同样最大差 1/255。
- **桌面回归**：`RimeGameTest` 全部通过（设置 / 粒子上限 / 会话 / 会话扩展 / 模组 / 积分跳字 / 模组导入 / 砖块布局 / 更新检测 / 通关 / GAME OVER / 重开）；`LongRun` 307.3 秒进入第 6 关、3 条命未丢、无 NaN；`Debug` 运行正常。**积分跳字屏幕投影用 16:9 相机参数核算**：砖块 (0, 0.97, −5.6) 投影到 (960, 400)，左右砖块均落在 1920×1080 可视区内；OpenGL 与 Vulkan 相机 / FOV / 纵横比参数一致，共用同一屏幕坐标公式。
- **v3.0 重构与性能验证**：
  - **UI 模块化与功能完整性**：`MainActivity` 由 1,630 行瘦身为协调器，界面拆分为 `ui/Md3`（MD3 主题令牌与组件工厂）、`ui/SettingsUi`（设置 / 模组设置 / 跳字预览）、`ui/HudLayer`（HUD / 连击 / 状态 / 跳字覆盖层）、`ui/Dialogs`（关于 / 更新）；静态核对 v2.4 全部 55 条中文 i18n 文案与 7 个 `SharedPreferences` 键无遗漏（MD3 Switch 的「已启用 / 已关闭」转为无障碍描述保留）。
  - **GLES 路径实例化**：上下文由 GLES 2.0 升至 3.0（minSdk 24 保证支持），新增 `INST_VS` / `INST_FS`（逐行复用 `OBJ_VS` / `OBJ_FS` 光照公式）、持久映射实例 VBO 与 `glDrawElementsInstanced`；墙、描边、砖块、挡板、粒子与不透明模组表面按形状合并为 ≤4 次实例化绘制，压力场景 draw call 从 **320+ 降至约 10（约 30 倍）**；不支持实例化时保留逐对象回退路径。
  - **每帧零分配**：`GameSession.updateEffects` 改为双缓冲 `float[7]` 状态池 + Map 交换，`snapshotPopups` 与粒子改为对象池，`GameRenderer.updateLights` 复用临时数组，`HudLayer` 复用 `popupSeen` 集合；桌面回归结果与重构前逐项一致（`packed=17`、分数 / 关卡 / 生命不变）。
  - **Vulkan 像素与基准**：`update_camera` 直接写入持久映射 UBO，省去栈临时拷贝；1600×720 离屏默认画面与 v2.4 逐字节一致（3,456,016 字节，0 差异）；CPU 录制 3.5 → 3.4 µs/帧，压力整帧 11.524 → 11.552 ms（噪声范围内，v2.4 已接近该优化路径上限）。
- **v3.1 修复验证**：
  - **GLES 3.0 建模消失**：用 Mesa surfaceless EGL + GLES 3.2 真驱动离屏渲染 1600×720（JNI 桥接 `android.opengl.GLES20/GLES30`），复现 v3.0 旧代码砖块区亮像素仅 14,896（仅地面、球与光晕，墙 / 砖块 / 挡板 / 灯带全部缺失）；修复后 `Mesh` 改为 GPU 常驻 VBO/IBO/VAO、分离 `vaoObj` 与 `vaoInst`，`drawInstanced` 仅以整数 byte offset 绑定实例属性，砖块区亮像素恢复至 **75,029**，`GL_ERROR_AFTER_DRAW=0x0`，墙、砖块、挡板、灯带、球、地面全部正常。
  - **黄色轮廓 / 方块**：`RimeTheme` / `RimeDialog` 改用 `@android:style/Theme.Material.NoActionBar` 系列并统一青色 `colorControlActivated` / `colorControlHighlight`、`defaultFocusHighlightEnabled=false`；`Md3` 波纹改为自定义青色 `RippleDrawable` 作为 `background` 并 `setForeground(null)`，`GearView` 齿轮绘制于波纹之上，`Switch` / `slider` / `editTextBg` 自绘避开系统黄色 accent。Robolectric `@GraphicsMode(NATIVE)` 像素统计：齿轮常态 / 按下态与 Filled·Tonal·Outlined Button、Chip、Switch 的黄色像素均为 **0**，所有 View 的 `foreground == null`。
  - **弹窗错位 / 显示不全**：`RimeDialog` 设 `windowMinWidthMajor/Minor=0%`；新增 `Md3.MaxHeightScrollView` 与 `Md3.finishDialog` 统一限高居中；`Md3.row` 改左侧标签 `weight=1`、右侧控件 `WRAP_CONTENT` 贴右，`Md3.Switch` 覆写 `onMeasure` 固定 44×32dp 触控区；关闭图标改自绘 `CloseIconView`。Robolectric 在 **1600×720 (density 2.0)** 与 **2400×1080 (density 3.0)** 下验证：设置弹窗宽度 1240 / 1860 px 与预期一致、总高不超屏、底部「关于 / 关闭」栏完整、6 个 Switch 全部右对齐、横向行子视图无重叠；关于与更新弹窗底部按钮完整可见。
  - **全量回归**：`RimeGameTest` 全部通过、`LongRun` 360.5 秒进入第 6 关 3 条命未丢、`Debug` 正常；APK `apksigner` v2/v3、`zipalign -c -p 4`、`aapt2 dump badging`（versionCode 22 / versionName 4.0）、`readelf -d`（仅系统库、无 `TEXTREL`）与引擎 0.3.0 JNI 哈希一致全部通过。

未执行：

- 未在真实 Android 设备或模拟器上安装运行；模组设置界面（含 360 dp 高度下的滚动布局）、右上角三横杠菜单、灵动视效真机帧率、模组导入系统文件选择器、积分跳字覆盖层与极光粒子在真机 GLES / Vulkan GPU 上的实际显示尚未实机确认。
- 未在真机上验证触摸手感、帧率与 GPU 兼容性；如 Vulkan 初始化失败会自动回退 OpenGL。v3.0 起的 MD3 设置界面、GLES 3.0 实例化路径、每帧零分配优化与 v3.1 的修复效果尚未实机实测，仅以 Mesa GLES 3.2 真驱动离屏渲染、Robolectric 真实布局与像素验证、draw call 核算、桌面回归与 Vulkan 离屏像素一致性验证。

## 更新记录

- **v5.4（versionCode 39）**：针对「球偶尔卡住、灵敏度上限、滑块颜色自定义、拖影太假、README 展示 logo、全仓找 bug」——① **反停滞救援**：`core-rs/src/core.rs` 的 `regulate_ball()` 对低速 / 非有限速度直接调用 `rescue_ball()`，并新增 `check_stagnation(dt)` 以连续位移与预期位移比识别墙角 / 挡板夹缝停滞，累计 0.32s 后重新发射朝砖块场飞行且不扣生命（新增 `rescue_count()` 供回归观察）；② **灵敏度上限 4.0×**：Rust `types.rs`、Java `GameCore` 与设置滑块同步从 2.5 提升至 4.0，挡板最大速度升至 70 m/s，`clampf()` 与 `set_sensitivity()` 全面防御 NaN / 非有限值；③ **挡板颜色自定义**：「操控」新增 6 色预设网格（青 / 白 / 粉 / 金 / 绿 / 紫），持久化到 SharedPreferences，经 `GameSession.flushPending()` 与 JNI `rg_session_set_paddle_color` 写入 Rust `Session::paddle_color`，以 scene layout `10/11/12` 联动 GLES 与 Vulkan 挡板本体、点光源与残影；④ **真实运动模糊**：残影由 6 个青色缩小盒体改为 10 个时间片采样，按窗口内挡板扫过距离拉伸宽度、继承挡板色并随年龄暗化、alpha 二次衰减并按速度强度调制；⑤ **README logo 展示**：新增 `logo.png`（512×512 游戏商标）与 `engine_logo.png`（680×280 原版引擎标识）并在标题下方居中展示；⑥ **全仓 bug 修复**：`VulkanView` 旧渲染线程重启竞态（`volatile thread` + 线程身份校验）、`UpdateChecker.readAll()` `try/finally` 关闭流与 `parseVersion()` 溢出保护、`SettingsUi.stylePaddlePill()` Hyper UI 白色 pill 淡边框；⑦ **自检**：Rust 10 项、Robolectric 32 项、桌面 `RimeGameTest` 与三风格视觉截图全部通过，APK 2,103,154 字节，SHA-256 `b54dc6036ab9731bd528e8c2889b325b42d6a9dcc5dd702b7a0beb34cda848e0`，`zipalign -c -p 4` 与 v2/v3 签名校验通过。
- **v5.3（versionCode 38）**：修复 v5.2 实机反馈的三项显示与调节问题——① **右下角 logo 裁切**：`BrandWatermark.attachTopmost()` 在 `Gravity.BOTTOM | Gravity.END` 下误把 `lp.x/lp.y` 设为 `-margin`（负值把窗口向右下推出屏幕 10dp，叠加 `FLAG_LAYOUT_NO_LIMITS` 导致「PHYSICS ENGINE」与 logo 下缘被裁），现改为 `+margin` 内缩并移除 `FLAG_LAYOUT_NO_LIMITS`，1600×720 下窗口落在 `(1364,619)-(1580,700)`，右边与底边各留 20px，完整矢量标识不被裁切；② **积分跳字颜色 / 字体选项**：`fontRow`、`colorRow` 原先被 `HorizontalScrollView` 包裹，子视图按 `UNSPECIFIED` 测量导致 weight 均分失效、chip 收缩到最小宽度，中文「深蓝」等换行 / 裁切，现统一改为 `evenChipRow()` 等分单行布局（强制 `setSingleLine(true)`、紧凑 padding 并预留 Comic 硬阴影），三风格下「深蓝 / 黑 / 青 / 粉 / 金」与「圆润 / 胖圆 / 卡通」均完整单行、点击回调生效；③ **帧率调节**：`lastRenderNano` 改为 `volatile` 并与 `setFpsLimit` / `frameWaitNanos` 统一同步，帧槽新增 6ms 容差与基于目标帧时刻的相位推进（`nextFrameSlotNanos`），修复 45fps 在 60Hz 屏退化为 30fps、60fps 在抖动下半帧率的问题，Vulkan 等待同步扣除容差消除唤醒后空转，FPS HUD 增加 `-- FPS` 初始占位文本；④ **自检**：Robolectric UI 回归 **29 项**、Rust 7 项、桌面 `RimeGameTest` 与三风格视觉截图全部通过，APK 2,099,058 字节，SHA-256 `bc598bf60891b8f6512b47db765d03fd8f3dc692fd5e294b72a87e699a8ec535`，`zipalign -c -p 4` 与 v2/v3 签名校验通过。
- **v5.2（versionCode 37）**：针对「logo 模糊、缺少帧率/清晰度设置、运行越来越卡」三项反馈——① **logo 矢量高清化**：从资料库原版 `rime-logo-dark.svg` 生成 `res/drawable/rime_logo.xml`（640×240 Android VectorDrawable，`fontTools` 把 `<text>` 转为矢量路径，与原 SVG 视觉对比 mean abs diff 0.391），`BrandWatermark` 改为优先加载矢量 Drawable 并按目标尺寸直接光栅化，PNG 保留回退；关于页官方商标新增 `res/drawable-nodpi/game_logo_hd.png`（1024×1024），替换会被 mipmap 密度缩小后放大的 `ic_launcher`。② **画面设置**：新增「显示帧率」开关（右上角 `N FPS` 胶囊）、「帧率上限」四档（30 / 45 / 60 / 不限）与「渲染清晰度」四档（流畅 / 均衡 / 高清 / 超清，对应 0.65× / 0.80× / 1.00× / 1.25× SurfaceView 渲染尺寸），全部持久化并在三套 UI 风格下适配。③ **性能优化**：`GameSession` 增加帧槽与帧率统计，`GameRenderer` / `VulkanView` 双后端接入帧率上限且 Vulkan 以 `Thread.sleep(frameWaitNanos)` 替代忙等；GLES `OBJ_FS` / `FLOOR_FS` / `INST_FS` 在 `uGlow <= 0.001` 时跳过 6 光源循环；`HudLayer.popupTicker` 无跳字时每 3 帧检查一次；背景抖动哈希移除 `sin`，GLES 与 Vulkan `bg.frag` 同步并重新生成 `vk_shaders.h`。Mesa surfaceless EGL 离屏基准无回退（1600×720 关光影 0.198 ms/帧 vs 旧版 0.241 ms/帧）；主要可控收益来自帧率上限、渲染清晰度、光照关闭短路与跳字节流。④ **验证**：Java 编译、Rust 7 项测试、桌面 `RimeGameTest`、Robolectric UI 回归 **27 项**全部通过；APK 2,099,058 字节，SHA-256 `422713b093f6aec3fd866cf8e4df6d9f657ff21f4380ee21cbfbe70e20bba6bc`，`zipalign -c -p 4` 与 v2/v3 签名校验通过。
- **v5.1（versionCode 36）**：修复长时游玩可能闪退的线程与 FFI 隐患，收尾 Comic 细节，并把「关于」与检测更新并入设置列表——① **稳定性**：`GameSession` 所有 native Session 调用统一收敛到渲染线程，UI 线程只更新 volatile 意图字段，由 `flushPending()` 在 `tick()` 中应用，消除 UI 线程与 GLES / Vulkan 渲染线程对同一 Rust `Session` 的无锁数据竞争；`GameCore` 的 `bricks` / `scorePopups` 共享集合补 `synchronized`；`core-rs/src/ffi.rs` 防御 `cap <= 0` 与短 buffer；`GameRenderer.onDrawFrame()` 增加单帧异常兜底；`MainActivity.onDestroy()` 暂停当前渲染视图并幂等释放 native Session；新增 `core-rs/tests/stability_tests.rs` 10 分钟长时模拟与 FFI 边界回归（Rust 7 项测试全通过）。② **Comic 细节**：`Md3.layeredBg()` 对 Comic 墨色阴影改为半透明 `0x99141414` 消除角部黑块，`navPanelBg()` 左栏透明共享外壳纸张网点、隐藏左栏选中竖条消除底纹断层。③ **关于页重构**：设置左侧新增第 7 个分类「关于」，右侧上方居中显示官方游戏商标 `ic_launcher` + 游戏名字样，下方为版本、简介、检测新版本按钮、更新状态与 Release / 引擎入口链接；移除底部「关于」按钮，生产入口统一走 `SettingsUi.showAboutSection()`，状态刷新同步到设置关于页；23 项 UI 回归与 7 项 Rust 测试全部通过；APK 2,066,134 字节，SHA-256 `f0d23680084777ff02cb5d1cd49b4990913ca979df72859b3cf7aaeb3de29766`。
- **v5.0（versionCode 35）**：采用资料库提供的官方游戏商标 SVG（`app/src/main/assets/game_logo.svg`，512×512：深色砖块 + 蓝色球体 + 橙色挡板 + 右下角 RIME 引擎徽记，浅灰圆角底）——① 设为 Android 启动图标，按 mdpi / hdpi / xhdpi / xxhdpi / xxxhdpi 五档渲染 `mipmap-*/ic_launcher.png`（48 / 72 / 96 / 192 / 256 px），`AndroidManifest.xml` 的 `@mipmap/ic_launcher` 自动覆盖全密度；② 在本 README 标题下方居中展示商标 SVG；③ 版本升至 **5.0 / versionCode 35**（`build.sh`、`core-rs` 5.0.0）；④ 20 项 UI 回归与 5 项 Rust 核心测试通过，APK 内商标与五档图标像素校验一致；APK 2,062,038 字节，SHA-256 `ef877474c5dabe2f312c86c4b67706f1c16612a827ab77438cc6044eda71973a`。
- **v4.12（versionCode 34）**：修复「外观与显示」三张风格预览缩略图左上角/左下角被卡片大圆角轮廓裁切（红圈所示穿模）的问题——① `Md3.optionCardBg()` 改用按风格收敛的 `optionCardRadiusDp()`（Hyper 10dp / MD3 16dp / Comic 2dp），不再对所有风格统一使用 20dp 大圆角；② `SettingsUi.buildAppearanceCard()` 将非 Comic 风格选项卡片内边距由 3dp 增至 6dp，使预览缩略图落在圆角安全区内；③ `Md3.StylePreviewView` 通过 `ViewOutlineProvider` 启用自身圆角裁剪，成为卡片内独立完整的圆角缩略图；④ 新增 `stylePreviewThumbnailsClearCardCorners` 几何安全断言，UI 自动化测试扩充至 **20 项**全部通过并目检竖/横屏三风格截图；APK 2,065,744 字节，SHA-256 `e7384202dbb6c3b71cbb29253e55a9b4fc3d093db339444c18fb6467a96b7ba3`。
- **v4.11（versionCode 33）**：修复横屏 / 小高度下「外观与显示」UI 风格预览卡片裁剪穿模与底部操作栏被挤出的问题——① `Md3.java` 新增 `boundedHeightSpec()`，使 `MaxHeightScrollView` 与新增的 `MaxHeightLinearLayout` 同时取父级 `AT_MOST/EXACTLY` 高度上限与自身 `maxHeightPx` 的较小值，不再无视对话框窗口约束；② `SettingsUi.java` 外壳改用 `MaxHeightLinearLayout` 限高 `screenH*0.94`，左侧分类列表也置于 `MaxHeightScrollView`，左右两栏共用同一 `maxScrollH`，`split` 与左右栏改 `WRAP_CONTENT` 权重并把详情 padding 移入 `detailContent`，底部「关于 / 关闭」栏不再被压到 0 高度；③ 新增 `LandscapeSettingsTest` 横屏专项回归，UI 自动化测试扩充至 **19 项**全部通过并目检横屏三风格渲染；APK 2,065,744 字节，SHA-256 `e55d057f3770f74f823c3a63fd0dabc24a67302cce5a6da1d50da82836d89215`。
- **v4.10（versionCode 32）**：右下角原版 RIME 标识缩小至 **108dp 宽**（640:240 等比，窄屏按屏宽 30% 收敛，实测 216×81 px @xhdpi），并**移除深蓝黑圆角底衬与内边距**，透明背景直接透出下层画面；顶层面板挂载、不可遮挡、不可关闭、触摸穿透策略保持不变；17 项 UI 自动化测试全部通过并新增无背景断言；APK 2,065,744 字节，SHA-256 `2a13e404c3f42651b829fd5b02210ab50dc2b4a6ab6fe7b6de2ef843e86e853e`。
- **v4.9（versionCode 31）**：将右下角常驻标识替换为资料库原版 `rime-logo-dark.svg`（RIME 双菱形图形 +「RIME」+「PHYSICS ENGINE」，1280×480 透明 PNG 打包为 `assets/rime_logo.png`，低对比深色圆角底衬），改为独立顶层面板窗口（`TYPE_APPLICATION_PANEL`，`FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE`）挂载，层级高于 Activity、全部应用内 Dialog 及其变暗遮罩，**不会被任何界面覆盖遮挡**；onCreate 先挂载内容根并在 onResume 升级为顶层面板，onDestroy `detach()`；资产缺失时回退自绘矢量 RIME 标识。UI 自动化测试扩充至 17 项全部通过；APK 2,065,744 字节，SHA-256 `b1892075f1d38722969fb3abad5b533b9fc0abf38b54dbfc7a82eec62da8693a`。
- **v4.8（versionCode 30）**：① 设置面板重构为**左右双栏**（左侧分类列表 + 右侧选项内容，右侧独立滚动，三风格导航选中态适配，适配窄栏 chip / 色点 / 行权重，修复分类名截断、Renderer 标签竖排、强调色点裁切等目检问题）；② 新增**右下角常驻引擎 logo + 字样**（`ui/BrandWatermark.java` + `assets/rime_logo.png`，取自引擎 rpk 品牌图形与「RIME / 霜砖 · BREAKOUT」字样，深蓝黑卡片 + 青色描边，常驻显示、无关闭入口、不受主题/动效影响、触摸穿透、资产缺失矢量回退）；③ 新增 `SplitPaneTest` 与 `BrandWatermarkTest`，UI 自动化测试扩充至 16 项全部通过；APK 2,057,552 字节，SHA-256 `fd006b00e160d4e1bbf7c395e9e79759e9611570cf22e584294a51bd9a1dc479`。
- **v4.7（versionCode 29）**：修复 UI 与灵动视效的 8 类缺陷——① 重写 `ui/Motion.java`：移除会抢占 `setOnTouchListener` 的 `attachPress`，改由 `Md3.PressTextView` / `Switch` / `CloseIconView` / `AccentDotView` / `MenuView` 在 `dispatchTouchEvent` 注入 `Motion.onTouch`，与控件和外部触摸监听共存；② 全部动画属性限幅，`onAnimationEnd` / `onAnimationCancel` / `settle` / `settleTree` / `cancelAll` 与 detach 监听强制归位，杜绝 `alpha=0`、缩放卡住和位移残留；③ 对话框首次打开只播整体弹性弹出，主题 / 强调色切换先取消旧视图树动画再做无延迟轻量过渡（起始 alpha 0.82），不再重播整页交错入场导致连点闪白 / 点击失灵；④ 合并 `MainActivity.onThemeChanged` 的连续重建请求，`applyLivelyMotion` 改为下一帧反馈并同步归位菜单与 HUD；⑤ `Md3.Switch` 动画结束精确写回目标态、从当前值连续过渡；⑥ `Motion.pulse` 加 240ms 节流，消除 HUD 高频得分抖动；⑦ `MenuView` 按下改为提亮而非变暗，收拢动画限幅且关闭 / detach 归位；⑧ `onDestroy` 统一清理动效。新增 `MotionRegressionTest` 5 项，与 `UiThemeTest` 合计 12 项全部通过；APK 2,037,006 字节，SHA-256 `97a95918b3209e92554ff6099a9b50b7c912189fca43ec7792605d2570d13e3b`。
- **v4.6（versionCode 28）**：① 设置入口由圆形齿轮改为**右上角纯三横杠菜单**（`MenuView`，无任何背景 / 圆底 / 边框，三条浅色圆头横线与 HUD 同色系并带轻投影，48dp 触摸热区，灵动视效开启时按下弹性收拢）；② 「外观与显示」新增**灵动视效 / Lively motion** 开关（默认关，持久化到 `rime_ui_theme`）：开启后统一启用 `ui/Motion.java` 弹性按压、设置分区与卡片交错入场、对话框弹性弹出、Switch 过冲过渡、HUD 数值与积分跳字弹性脉冲，关闭时立即取消全部动画并强制归位；③ 灵动视效开关打开瞬间给菜单与 HUD 一次可见反馈；④ Robolectric 7 项 UI 测试与 `RimeGameTest` 全部通过；APK 2,037,006 字节，SHA-256 `69f8f1470efeb8aac69b8a3e8ed97753f57dffa3f6989fd0af8b8d1aaab673f3`。
- **v4.5（versionCode 27）**：按公开设计规范重做三套界面主题并修复点击无响应——① 参考 Hyper UI（Tailwind 组件：灰底白卡 1px 灰边、8dp 圆角、实心 accent 按钮）、Clean Material 3（浅色 Material You：accent 种子生成粉调表面、20dp 圆角卡片、胶囊 chip/按钮、选项卡片 2dp accent 描边 + 圆形勾选角标）、Inked comic panels（印刷漫画：新闻纸 + 网点、3px 墨线、硬阴影、方形控件、红 // 分区头、方形墨线开关与 accent 色块、半黑墨色块、方格纸分镜缩略图）重写 Theme / Md3 / SettingsUi；② 风格卡片改为两列网格（此前三列导致缩略图与文字被截断）；③ 主题切换改为在同一 Dialog 内重建内容并 post 到下一帧（不再 dismiss + show），修复按钮点击无响应 / 界面打不开；④ 新增 Robolectric 渲染与点击/触摸分发/对比度测试全部通过；APK 2,032,910 字节，SHA-256 `dd408ad30b7b02394d3e525962176a83b7dbe78c228a4b3e965fe011131e99c7`。
- **v4.4（versionCode 26）**：修复 v4.3 主题切换的 bug——① 重写 `Md3.StylePreviewView`：三套风格预览图按各自视觉语言正确绘制（此前阴影用描边画笔、卡片填充与描边顺序错乱导致贴图错误）；② 修复 `Theme.onFor` 对比色计算两分支同为深色（accent 按钮 / 开关滑块文字对比错误），改为亮度 > 0.42 用深字、否则白字；③ 主题切换不再在点击回调里直接 `dismiss()` + `show()`（依赖 dismiss 异步回调时序，旧面板异步清理可能覆盖新面板状态导致 UI 打不开），新增 `SettingsUi.reopen()`：先置空引用、dismiss 旧面板、清理引用、再同步重建；④ `Md3.card()` 去掉大写化标题的副作用。APK 2,028,814 字节，SHA-256 `9fc162a6f49fc6161a0e4fe8e97396157a031f0e59d23d1c42abdd09bbd27d4d`。
- **v4.3（versionCode 25）**：同步 Rime Physics Engine **0.6.0**（射线投射 / 点查询 / 传感器刚体 / 碰撞过滤 / AABB 查询，JNI 绑定新增 8 个 native 方法；引擎侧修复 step 后 AABB 滞后、槽位复用事件丢失、TOI 空子步、关节热启动开关与 record_events 性能）；**移除全部内置模组**（极光竞技场 / 连击霓虹改为文档示例，模组系统保留）；新增**界面主题系统**（设置 →「外观与显示」：Hyper UI / Clean Material 3 / Inked comic panels 三种风格 + 5 种主题色，程序化预览卡片与勾选角标，切换即时重建并持久化）；设置新增**进入游戏时检测更新**开关（默认开）；光影模型更新（半球环境光、反向补光、双瓣高光，GLES 与 Vulkan 一致，背景加抖动去 banding）；APK 2,024,718 字节，SHA-256 `b6091c09e214723d633f427361afe960a171cd7a79abe6952dd78d64e4553119`。
- **v4.2（versionCode 24）**：同步 Rime Physics Engine 0.5.0（经典物理定律套件：万有引力、库仑力 / 洛伦兹力、二次空气阻力、阿基米德浮力，默认关闭，游戏物理参数与玩法不变）；Java 绑定新增对应 API，JNI 69 个 native 方法；按 **Clean Material 3** 重构全部界面（M3 深色基线色彩、无描边 tonal 卡片、filter chip 8dp 圆角、M3 Switch / Slider、四类按钮、28dp 对话框与右对齐操作按钮、Clean HUD 胶囊）；APK 2,008,334 字节，SHA-256 `9b7f9fd2fa038fd847163bbb932bd1e59615a1d147dc292bcfedc86032677dd9`。

- **v4.1（versionCode 23）**：同步 Rime Physics Engine 0.4.0。引擎 C ABI 新增 `rime_world_set_warm_start_enabled` / `rime_world_get_warm_start_enabled` / `rime_world_get_sleep_enabled`，`rime_world_set_sleep_enabled(w, 0)` 关闭休眠时立即唤醒全部休眠动态刚体；游戏 Java 绑定同步暴露 `isSleepEnabled / setWarmStartEnabled / isWarmStartEnabled`（JNI 53 个 native 方法），保留 `RimeWorld.wrap` 外部句柄不释放扩展；物理参数与玩法不变。APK versionCode 23 / versionName 4.1，`LongRun` 307.3 秒进入第 6 关 3 条命未丢，APK 内两 ABI `librime_jni.so` 与引擎 0.4.0 构建一致。

- **v4.0（versionCode 22）**：**使用 Rust 重构项目核心**。新增独立 Rust crate `core-rs`（`rime-game-core`，0 第三方 crate，path 依赖 `rime` 0.3.0），重写 `GameCore` 物理玩法状态机、`LevelGenerator` 无尽程序化关卡（下沉为 `level_gen.rs` 直接在建模物理世界中创建砖块）、`GameSession` 残影/粒子池/跳字老化/场景打包（`session.rs`）以及精确 `java.util.Random` 复刻（`rng.rs`），核心物理推进改为 Rust 内部直接调用 `rime::World`（消除原每帧十余次物理 JNI 与 `RimeContact` 临时分配）。Java `GameCore` / `GameSession` 改为薄门面，保留全部 public 字段与方法签名并按 `bodyId` 同步对象引用；模组 hook 采用 Rust 内 16 位掩码短路 + Java `Hooks`/`ModRuntime` 回调桥接，支持 `score/lives/state/paddleX/setBrick` 回写与 `loadLevel` 延迟重入保护；共享物理世界通过 `RimeWorld.wrap` 包装。`build.sh` 自动交叉编译 `arm64-v8a` / `x86_64` `librime_game.so` 并打包进 APK。性能：Java 门面整帧 `session.tick`（含物理子步、残影、粒子与字段同步）平均 **6.96 µs/帧**，`packScene` **4.16 µs/次**。验证：Rust 单测 5 项、原版未改断言的 `RimeGameTest`（通关 `108.3s`/`score=2950` 与 Java 版逐位一致）、`LongRun`（`307.3s` 第 6 关 `8550` 分一致）、Mesa GLES 3.2 离屏渲染（`GL_ERROR=0x0`、残影开/关像素差 4298）、Robolectric `UiVerifyTest`（3 项）与更新流程测试（3 项）全部通过；APK 双 ABI `librime_game.so` 31 个 JNI 导出符号完整匹配，依赖仅系统库、无 `TEXTREL`。

- **v3.5（versionCode 21）**：针对「关于界面检测新版本找不到、自动检测无感知」进一步把入口放到最显眼位置：① 关于弹窗顶部改为「关于」标题居左 + **实心主色（`BUTTON_FILLED`）46dp 高「检测新版本」按钮居右**同一行，完全不放进 `ScrollView` 也不挤在底栏；② 标题下方新增固定**更新状态行**（`MainActivity.updateStatus` + `Dialogs.refreshAboutStatus`），启动自动检测与手动点击均实时刷新为「正在检测新版本… / 已是最新版本 vX / 发现新版本 vX / 检测失败重试」，打开关于页即可直接看到刚才自动检测的结果；③ 启动与自动结果 Toast 延长至 `LENGTH_LONG`；④ `currentVersion()` 增加空值兜底；⑤ 包含 v3.4 的 API 403 限流自动回退网页解析。验证：真实中文 `MainActivity` 全流程 Robolectric 测试（点齿轮 → 点关于 → 核对按钮与标题同行且高度 92px → 点检测新版本确认状态变为正在检测）通过，`UiVerifyTest`（3 tests）与更新流程测试（2 tests）通过，`RimeGameTest` / `LongRun` 通过。

- **v3.4（versionCode 20）**：在 v3.3（挡板滑动残影、8 母版无尽程序化关卡、关于页固定「检测新版本」按钮与自动检测增强）基础上，根治自动检测因 GitHub API 限额静默失效的问题：实测环境触发 `api.github.com` **HTTP 403 rate limit exceeded**（共享出口 IP 未认证限额 60 次/小时），旧版遇到该错误完全静默、无重试。`UpdateChecker.check` 现保留 API 优先，非 200 / 超时 / 解析失败时自动回退 `checkViaWeb`（请求 `github.com/.../releases/latest` 网页 302 跳转地址，从最终 `/releases/tag/<tag>` URL 解析 `parseTagFromUrl`，生成 `releaseUrl` 与固定命名 APK 下载链接 `apkUrl`），全程不依赖 API 配额。单测补充 `parseTagFromUrl` / `webLatestUrl` 用例，真实网络下模拟 3.2 客户端成功解析出最新版并返回 `hasUpdate=true`；APK 重新通过签名、对齐、badging 与 Robolectric 布局/更新流程验证。

- **v3.3（versionCode 19）**：① **挡板滑动残影**：挡板快速滑动时按时间历史（48 点环形缓冲、跨空档保护、按速度门控）采样最多 6 层渐变半透明盒体表面，GLES（实例化 + 逐对象透明通道）与 Vulkan 共用同一 `Scene.SURFACES` 通道生效；设置 → 画面 新增「挡板滑动残影」开关（默认开启、持久化）。修复初版 `trailLevel` 只在 `packScene` 同步导致首批历史被误清空的问题。② **关卡自动生成 · 无尽模式**：新增 `LevelGenerator`，8 种图案母版（经典阵列、棋盘星阵、菱形棱镜、对称要塞、正弦光波、环形回廊、箭雨斜列、星云簇团）+ 镜像 / 行列翻转 / 散点扰动，第 1 关起程序化生成，关卡无限递进，砖块血量 / 行数 / 配色与球速随关卡提升；HUD 关卡显示与提示兼容无尽关卡。③ **修复「关于」页「检测新版本」消失**：根因是按钮位于 `boundedScroll` 内部，滚动区 `maxHeight = screenH*0.86 - dp(176)` 在 1600×720(density=2) 下仅 267px，而按钮范围 225–305px，文字中心 265 恰卡在裁剪线上，高分辨率 / 大字体下被完全藏入滚动区。现将按钮移至滚动区外固定全宽显示，并放宽滚动区限高至 `screenH*0.62`、正文内新增当前版本号。④ **恢复并增强进入游戏自动检测更新**：`onCreate` 自动检测带「正在检测新版本…」提示，有新版弹窗、已最新轻提示、失败提示去关于页重试；其它弹窗打开时结果暂存、关闭后自动补弹（`pendingAutoUpdate` + `flushPendingAutoUpdate`）；`onResume` 超过 3 分钟自动补检；手动检测关闭设置/关于弹窗避免叠窗，进行中手动点击会升级当前检测为手动结果弹窗。⑤ 验证：`RimeGameTest`（含前 32 关图案多样性与残影测试）/`LongRun`（307.3s 第 6 关满血）/`Debug` 通过；Mesa GLES 3.2 离屏残影开/关像素差异显著且 `GL_ERROR=0x0`；Robolectric `UiVerifyTest`（3 tests）与新增关于按钮三分辨率（1600×720@2x、2400×1080@3x、1280×720@1.5x）完整可见 + 点击回调 + 自动更新暂存补弹流程测试（2 tests）全部通过。

- **v3.2（versionCode 18）**：同步 [Rime Physics Engine 0.3.0](https://github.com/WHTZwsh/rime-physics-engine/releases/tag/v0.3.0)。① 引擎新增三类贴合真实物理的算法：**连续碰撞检测（CCD / TOI 子步切分，扫掠球对球体与旋转盒）**、**静 / 动摩擦分离与滚动阻力（Crr）**、**距离关节（刚性 / 柔度 + 阻尼）**；三者在引擎侧均默认关闭，保持旧场景行为不变。② Java 绑定同步新增 `RimeJoint` 与 12 个 native 方法（CCD / 静摩擦 / 滚动阻力 / 距离关节），50 个 JNI 符号与两个 ABI 的 `librime_jni.so` 逐项匹配；游戏现有物理参数与玩法不变，`RimeGameTest` 105.1 秒清完 1–2 关、`LongRun` 360.5 秒进入第 6 关均与 v3.1 逐位一致。③ 版本升至 3.2 / versionCode 18，APK 内两 ABI 的 `librime_jni.so` SHA-256 与引擎 0.3.0 构建产物已核对一致。
- **v3.1（versionCode 17）**：修复 v3.0 真机反馈的三类问题。① **建模无法正常显示**：GLES 3.0 实例化路径在绑定实例 VBO 时误用 `FloatBuffer` 版 `glVertexAttribPointer` 绑定顶点位置 / 法线，核心 profile 下 pointer 被解释为 VBO 内字节偏移，导致墙体、砖块、挡板与霓虹灯带全部未绘制；重写 `Mesh` 为 GPU 常驻 VBO/IBO/VAO，分离非实例化与实例化 VAO，实例属性仅用整数 byte offset 绑定，Mesa 真驱动离屏渲染砖块区亮像素由 14,896 恢复至 75,029。② **点击按键出现黄色轮廓 / 右上角黄色方块**：弃用 `Theme.Black` 与系统 `selectableItemBackground` 前景波纹，新增 Material 系 `RimeTheme` / `RimeDialog` 统一青色 accent 并关闭默认焦点高亮，所有波纹改为自定义青色 `RippleDrawable` 作为 `background` 且 `setForeground(null)`，齿轮、开关、滑块、输入框与关闭图标自绘，Robolectric 像素验证黄色像素为 0。③ **设置弹窗错位与显示不全**：`RimeDialog` 取消系统最小宽度，新增 `MaxHeightScrollView` 与 `finishDialog` 限高居中，设置行改左标签 / 右控件对齐并给 `Switch` 固定尺寸，1600×720 与 2400×1080 双分辨率布局验证通过。版本升至 3.1 / versionCode 17。
- **v3.0（versionCode 16）**：整体代码重构与 UI 重做。① UI 改为标准原生 **Material Design 3（MD3 / Material You）** 风格：深色表面容器层级（surface / surfaceContainer / surfaceContainerHigh）、1dp outline 描边、16/20/28dp 圆角、系统原生波纹 state layer、MD3 Switch / FilterChip / Filled·Tonal·OutlinedButton / 规范字号与 8dp 网格；设置页（画面 / 操控 / 通用 / 积分跳字 / 模组）、关于与更新弹窗、HUD 与齿轮按钮全部按该风格重做。② 代码模块化：`MainActivity` 从 1,630 行瘦身为生命周期与协调器，界面拆到 `ui/Md3`、`ui/SettingsUi`、`ui/HudLayer`、`ui/Dialogs`，全部既有功能、中英文案、设置持久化键与模组 API 契约保持不变。③ 流畅度工程优化：GLES 上下文升级至 3.0 并使用实例化批量绘制（压力场景 draw call 320+ → 约 10）、`GameSession` 与渲染/UI 层消除每帧临时对象分配（双缓冲状态池、粒子/跳字快照对象池、复用光照挑选数组与集合）、Vulkan UBO 直写持久映射内存；Vulkan 离屏默认画面与 v2.4 逐字节一致，回归与耐久测试通过。④ 版本升至 3.0 / versionCode 16。
- **v2.4（versionCode 15）**：修复积分跳字显示异常：`ScorePopupView` 的 `fill` / `stroke` 两个 Paint 默认 `Align.LEFT`，而 `onDraw` 以 View 中心 `cx` 作为文字起点，导致跳字相对投影锚点向右偏移约半个字宽并可能被右侧裁剪；现统一设为 `Align.CENTER`，文字与描边围绕锚点居中绘制，设置内 `+120` 预览同步居中。同时移除 `updatePopups()` 首帧手动 `tv.layout()` 与 `setX/setY` 叠加造成的二重偏移，`style()` 内同步 `measure()` 保证同帧定位尺寸正确。版本升至 2.4 / versionCode 15。
- **v2.3（versionCode 14）**：① 修复字体调节无效：v2.2 依赖系统 `sans-serif-rounded` 字体族，许多设备无该字体而静默回退默认字体；现打包三款开源圆润 TTF 到 `assets/fonts/`（`Varela Round` 圆润 / `Lilita One` 胖圆 / `Chango` 卡通，OFL 开源许可并附许可文本），通过 `Typeface.createFromAsset` 加载缓存；跳字改用 `ScorePopupView` 自绘（先 `STROKE` 画圆角描边轮廓再 `FILL` 填色，取代 `setShadowLayer`），设置内新增 `+120` 实时预览，修改字体 / 描边粗细 / 描边颜色即时可见。② Vulkan 实例化重构大幅解决卡顿：不透明物体关闭 blend 恢复 early-z 遮挡剔除（修复 v2.2 把全部物体设成 alpha 混合导致 GPU 片元翻倍的问题）；新增实例化渲染管线与持久映射实例顶点缓冲，把墙、砖块、粒子与表面按网格与透明状态合并为少量实例化 draw（默认约 6–8 次 draw call，原 300+ 次），纯 CPU 命令录制开销 95.8 µs → 3.4 µs；默认画面像素级验证一致（最大 1/255 舍入差）。③ 版本升至 2.3 / versionCode 14。
- **v2.2（versionCode 13）**：① 积分跳字字体改为圆润无衬线（默认 `sans-serif-rounded`，可在设置切换 Casual / 标准），只给跳字加描边（深色柔边描边），在设置新增「积分跳字 / SCORE POPUPS」分区调节字体、描边粗细（0–12）与描边颜色（深蓝 / 黑 / 青 / 粉 / 金），即时生效并持久化。② 连击机制优化：每次击砖累计连击，**5 秒内未击中砖块或球掉落下方出界（`ballLostCount` 增加）立即中断清零**，新增连击时限设置（默认 5 秒）；连击提示 `COMBO xN` 改为在**屏幕左侧垂直居中**独立显示，顶部比分 HUD 保持完整；实现上采用 `game.time` / `game.ballLost` 脚本属性与 `tick` 帧钩子、`act."leftText"` 输出，不影响物理更新。③ Vulkan 渲染性能优化：相机 Uniform Buffer 持久映射、`record_scene` 录制内管线 / 顶点缓冲 / 索引缓冲绑定状态缓存去重（大量连续立方体砖块与粒子只绑定一次缓冲）、push constants 数据相同跳过重复推送、`surf` 管线移出逐表面循环外只绑一次、粒子最大四光源挑选早退、命令缓冲使用 `VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT`、交换链在设备支持时优先 `MAILBOX` 呈现模式降低延迟与阻塞；默认离屏画面像素与 v2.1 完全一致。④ 桌面回归测试补充连击时限 / 掉球 / 自定义时限 / 侧边 HUD 回调测试；版本升至 2.2 / versionCode 13。
- **v2.1（versionCode 12）**：① 极光竞技场粒子改为在场地内随机位置生成并原地淡入淡出（每个粒子独立周期 1.5–2.9 秒，位置限制在砖块上方与墙体内侧安全范围），修复原轨道光环穿过砖块 / 墙壁的穿模问题；设置项更名为「粒子数量」。② 设置入口改为右上角自绘齿轮图标按钮（`GearView`，圆形底 + 按下高亮）。③ 新增积分跳字：`GameCore` 在每次命中砖块时记录本次得分增量（击碎含额外奖励），`GameSession` 提供线程安全快照并随帧老化；`MainActivity` 每帧把砖块世界坐标经与渲染端一致的相机投影转换为屏幕位置，在砖块旁显示 `+分数` 上浮淡出的文字（击碎时更大字号与金色高亮）。④ 新增模组导入：设置「模组」分区顶部「导入模组 (.zip)」按钮通过系统文件选择器选择 zip 包，`ModRuntime.importZip` 校验清单与脚本语法、限制包体积与文件数、忽略危险路径，安装到 `files/rime/mods/<id>/` 后立即加载并启用；支持更新同 id 模组，拒绝覆盖内置模组；README 增补模组包格式与安全限制。⑤ 回归测试新增积分跳字与模组导入测试，更新极光粒子断言；版本升至 2.1 / versionCode 12。
- **v2.0（versionCode 11）**：① 移除 v1.9 的自定义背景图片功能：删除 GLES / Vulkan 背景纹理采样与 `uploadBackground` / `upload_bg` / `setBackground` 原生接口、`backgroundPixels` 会话字段与设置中的选图 / 恢复默认 UI。② 新增扩展模组系统：设置中「模组 / MODS」分区列出模组，可独立开关并渲染每个模组自己的设置项（toggle / slider / choice / text / button / label，中英文案）；内置「极光竞技场」（动态背景 / 光环表面 / 配色与光强）与「连击霓虹」（连击倍率、HUD 提示、设置项）两个示例模组；外部模组自 `files/rime/mods/<id>/` 加载，使用自研 KV 清单（`mod.txt`）与自研脚本语言（`mod.js`），可修改游戏状态、拦截钩子、替换 HUD / 状态文本、改写场景背景与最多 96 个 3D 表面；错误模组隔离不影响游戏，开关 / 设置 / 状态持久化。③ OpenGL 与 Vulkan 渲染器统一读取 4080 float 场景布局的模组表面与背景 tail（Vulkan 新增 `surf` 管线与 64 字节背景 push constants，删除背景纹理管线）。④ 增强回归测试：模组清单 / 运行时 / 外部模组 / HUD / 连击 / 场景表面与开关，移除背景测试并改为 tail 默认值测试；重新验证 Vulkan 离屏渲染默认画面不变。
- **v1.9（versionCode 10）**：① 同步 Rime Physics Engine 0.2.0（热启动接触缓存、动态刚体非正密度拒绝），APK 内两 ABI `librime_jni.so` 与引擎 0.2.0 构建产物一致。② OpenGL / Vulkan 双后端新增动态光影：球体、挡板与最多 4 个最大粒子提供 6 盏点光源，带距离衰减与高光，可在设置中开关；地面改为边缘羽化并带描边的悬浮平台，使背景可见。③ 设置界面重构为分区卡片 + 可滚动内容，底部固定「关于 / 关闭」，小屏不再溢出；新增背景图片设置（v2.0 已移除）。④ 新增会话扩展回归测试（光影开关、背景像素状态与版本号）；OpenGL 与 Vulkan 预览图按新光照与平台重新生成。
- **v1.8（versionCode 9）**：修复粒子列表无限增长导致新击碎粒子被挤到打包范围之外、缓存与物理持续增长的问题；粒子超过上限 256 时淘汰最旧粒子，`packScene` 始终打包最新粒子。新增粒子上限回归测试。
- **v1.6（versionCode 7）**：砖块颜色改为每关随机（HSV 随机色相，同关卡固定种子可复现），耐久改以亮度 / 自发光区分；在原有阵型上每关随机将 3–5 个砖块替换为空（每行最多 1 个），第 1 关 25 → 22 块；Vulkan 场景砖块步长同步改为 7 float，粒子颜色取砖块自身颜色；重新生成两套渲染预览。
- **v1.5（versionCode 6）**：① 新增 GitHub 更新检测：进入游戏时异步检查 `WHTZwsh/rime-breakout-3d` 最新 Release，有新版本时弹出提示并可跳转 Release 页面；在设置 → 关于中新增「检测新版本」按钮，手动检测有更新时提示是否跳转、无更新时提示已是最新版本、网络失败时提示重试；新增 `UpdateChecker`（纯 Java，可桌面单测）与 `android.permission.INTERNET`。② 同步至引擎 0.1.1 最新构建：重新执行引擎 `make test`、`make android`，核对游戏内 Java 绑定与引擎源码一致，APK 内两种 ABI 的 `librime_jni.so` 哈希与引擎最新产物相同。
- **v1.4（versionCode 5）**：修复 v1.3 真机反馈的两个问题：① Vulkan 画面旋转 90° —— swapchain 原先使用 `preTransform = caps.currentTransform` 且直接采用 `caps.currentExtent`，在 Android 横屏下触发预旋转；现改为在支持时使用 `VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR` 并以 SurfaceView 实际横屏像素尺寸作为 extent，由系统按窗口方向合成。② 设置弹窗新增渲染器一栏后在 360 dp 高度的横屏手机上纵向溢出，底部 About / Close 行被裁掉导致「关于」入口不可见；现改为左右双列紧凑布局（左列语言 + 渲染器，右列灵敏度 + 说明），整体高度约 250 dp。功能与文案与 v1.3 相同。
- **v1.3（versionCode 4）**：设置新增渲染器选项（OpenGL / Vulkan，即时切换并保留游戏状态，不支持时自动回退 OpenGL）；默认语言改为 English；关于文案更新为「游戏本体已开源」并在 Close 右侧新增 GitHub 图标按钮（点击打开引擎仓库）；新增 Vulkan 原生渲染器（`libgame_vk.so`）、Vulkan SPIR-V 着色器与离屏验证路径；抽取 `GameSession` 使两套后端共享同一份游戏状态。
- **v1.2（versionCode 3）**：新增设置（语言 / 灵敏度 / 关于）；挡板最大速度由 16 m/s 提升到默认 28 m/s 并随灵敏度缩放；设置弹窗打开时暂停物理。
- **v1.1（versionCode 2）**：修复启动闪退 —— 旧 JNI 库动态依赖 `libc++_shared.so` 但 APK 未打包，改为 `-static-libstdc++` 静态链接并在清单声明 `extractNativeLibs="true"`。
- **v1.0（versionCode 1）**：首个构建。

## 已知限制

- Vulkan 路径未真机验证；部分厂商驱动对 push constant / 布局要求更严格，若出现异常会在连续 3 次渲染失败后自动回退 OpenGL。
- 仅横屏；仅响应主触摸点。
- 无音效、震动、排行榜；分数仅本地显示。
- 模组脚本为解释执行（单步上限 20000），复杂脚本可能影响帧率；模组拥有高权限，仅应安装可信模组；可在设置「模组」分区点击「导入模组 (.zip)」选择安装包，也可手动放入应用内部 `files/rime/mods/` 目录。
- 更新检测依赖 GitHub 公共 API（未认证请求每 IP 每小时 60 次），超时 6 秒；无网络或触发限流时启动检查静默跳过，手动检测提示失败。更新通过浏览器跳转 Release 页面，未实现应用内下载安装。
- 自签名证书，安装时系统会提示「未知来源应用」。
- 灵动视效、右下角常驻矢量标识与 v5.2 帧率 / 清晰度设置未在真实 Android 设备上实测帧率、触摸手感与显示位置，仅完成 Robolectric 原生 Skia 渲染、真实 MotionEvent 分发与 43 项自动化回归验证。

## 许可证

MIT，详见 [LICENSE](LICENSE)。

## 致谢

物理引擎：[Rime Physics Engine](https://github.com/WHTZwsh/rime-physics-engine)（MIT）。如果喜欢本项目，欢迎给引擎仓库点个 star。
