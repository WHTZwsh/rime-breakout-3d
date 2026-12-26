# Rime Breakout 3D

使用 [Rime Physics Engine](https://github.com/WHTZwsh/rime-physics-engine) 开发的 Android 3D 打砖块游戏。球体在真实重力下沿桌面滚动，与砖块、运动学挡板、侧壁及后壁发生带库仑摩擦、恢复系数与角动量传递的碰撞；引擎内部以 120 Hz 子步 + 顺序冲量求解。渲染支持 **OpenGL ES 2.0** 与 **Vulkan 1.0** 两套后端，可在游戏设置中即时切换。

![opengl preview](screenshot_preview.png)

![vulkan preview](screenshot_vulkan_preview.png)

## 下载

- **APK（Android 7.0+，arm64-v8a / x86_64）**：[Releases · v1.9](https://github.com/WHTZwsh/rime-breakout-3d/releases/download/v1.9/RimeBreakout3D.apk)
- **源码归档**：[RimeBreakout3D-v1.9-source.zip](https://github.com/WHTZwsh/rime-breakout-3d/releases/download/v1.9/RimeBreakout3D-v1.9-source.zip)
- 全部版本见 [Releases](https://github.com/WHTZwsh/rime-breakout-3d/releases)。

> 两张图分别是 OpenGL 与 Vulkan 渲染路径在离屏软件渲染器（Mesa llvmpipe / lavapipe）下用同一相机、网格与着色器逻辑生成的场景预览，用于核对构图、配色与两套后端一致性；真机画面另有顶部 HUD 与右上角设置按钮。

## 功能

- **物理**：Rime Physics Engine 0.2.0（Rust 核心 + JNI）。真实重力 `(0, -9.81, 0)` m/s²、球体 / 盒体碰撞、库仑摩擦、恢复系数、角动量与滚动、休眠与接触事件、热启动（Warm Starting 接触缓存，8 层堆叠稳定不塌陷）；动态刚体拒绝非正密度。
- **双渲染后端**：
  - OpenGL ES 2.0（GLSurfaceView + 内嵌 GLSL ES 100 着色器）
  - Vulkan 1.0（原生 C++：`VK_KHR_android_surface` + swapchain + 深度缓冲 + 3 条图形管线；128 字节 push constants 逐物体变换，288 字节相机 / 光源 UBO（viewProj、eye、6 盏点光源位置 / 颜色与强度），binding 1 背景纹理 sampler；SPIR-V 着色器；swapchain 使用 `VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR` 与 SurfaceView 横屏尺寸，避免 Android 预旋转导致的 90° 画面旋转）
  - 设置中切换后立即重建游戏视图，`GameSession` 保留当前关卡、分数、生命、球与挡板状态；设备不支持 Vulkan（`FEATURE_VULKAN_HARDWARE_VERSION`）或初始化 / 连续渲染失败时自动回退 OpenGL 并记住选择。
- **设置（右上角按钮，分区卡片 + 可滚动内容，底部固定「关于 / 关闭」，适配 360 dp 高度的手机）**：
  - **画面 / DISPLAY**：
    - 渲染器：OpenGL / Vulkan，持久化。
    - 动态光影：开 / 关（默认开），持久化；控制球、挡板与粒子点光源的漫反射与高光。
    - 背景图片：显示当前为「默认 / 自定义」；「选择图片」调用系统文件选择器，图片缩放至最长边 1280 像素后保存为应用内部 JPEG（`files/bg_custom.jpg`）并持久化，读取失败自动回退默认；「恢复默认」清除自定义图片并恢复渐变背景。
  - **操控 / CONTROLS**：灵敏度 `0.5×–2.5×`（步进 0.1，默认 1.0×），持久化；触摸映射与挡板最大速度同步缩放。
  - **通用 / GENERAL**：语言 English / 中文，默认 **English**；HUD、状态提示、设置界面即时切换并持久化。
  - **关于**：显示制作者与开源说明，Close 右侧 GitHub 图标按钮（与整体 UI 同风格）点击跳转 https://github.com/WHTZwsh/rime-physics-engine ；新增「检测新版本 / Check for updates」按钮，请求 GitHub API 比较最新 Release 与当前版本，有新版本时提示是否跳转更新，没有时提示已是最新版本。
  - 弹窗打开期间物理暂停，关闭恢复。
- **更新检测**：
  - 启动进入游戏时异步请求 `https://api.github.com/repos/WHTZwsh/rime-breakout-3d/releases/latest`，解析 `tag_name` 与当前 `versionName` 比较（`major.minor.patch` 数值比较）；有更高版本时弹出「发现新版本 vX，是否跳转更新？」对话框，「前往更新 / Update」跳转对应 Release 页面，「稍后 / Later」关闭；无新版本或网络失败时启动流程保持静默。
  - 关于页手动检测使用同一逻辑，结果始终提示：发现新版本（前往更新 / 稍后）、已是最新版本（确定）、检测失败请检查网络（确定）。
  - 依赖新增 `android.permission.INTERNET`；使用 `HttpURLConnection`（连接 / 读取超时 6 秒，`User-Agent: RimeBreakout3D-Android`），在后台线程执行，不阻塞渲染与物理；弹窗打开期间物理暂停。
- **玩法**：3 条命；砖块 1–3 点耐久；每次命中 +10，击碎额外 `40 × 最大耐久`；逐关增加排数至 5 排并提高球速（`8.0 + 0.7 × (关卡 − 1)` m/s，上限 12 m/s）；球出界扣命，清空砖块过关；GAME OVER 后点击重开。
- **砖块随机颜色与空位**：
  - 原有阵型规则不变（9 列、行数 `min(3 + 关卡 − 1, 5)`、末行两侧留空、第 3 关起倒数第二行两侧留空），在此基础上每关随机挑选 `3 + ((关卡 − 1) mod 3)` 个有效位置（3 / 4 / 5 个）替换为空，且每个被选中的行最多 1 个空位；第 1 关原 25 块 → 22 块，第 2 关 30 块，第 3 关 36 块。
  - 每块砖的颜色在关卡加载时随机生成：HSV 色相均匀随机，饱和度 `0.68–0.95`，明度 `0.88–1.0`，独立于耐久；随机种子由关卡号与固定常量派生（`0x5EED ^ (关卡 × 0x9E3779B97F4A7C15)`），同一关卡每次进入的布局与颜色完全一致，不同关卡不同。
  - 耐久不再靠色相区分，改为亮度与自发光：`v = 0.72 + 0.14 × (hp − 1)`，`emissive = 0.24 + 0.16 × (hp − 1)`；OpenGL 与 Vulkan 两套后端使用同一公式。
  - 粒子颜色取被击中 / 击碎砖块自身的随机颜色；`GameSession` 的场景数据砖块步长由 4 个 float 变为 7 个 float（`x, y, z, hp, r, g, b`），`SCENE_FLOATS = 2512`。
- **表现**：程序化网格（立方体 / 球 / 地面 / 圆盘），网格地面着色器、聚光与边缘光、球体双色极冠贴图、软阴影圆盘、砖块击碎粒子（两套后端一致）；**动态光影**：球体（青白）、挡板（暖橙）与最多 4 个最大粒子组成最多 6 盏点光源，线性衰减后平方衰减并叠加高光，同时照亮地面与物体；**悬浮平台**：地面改为 10.8 × 13.2 m 的网格平台，边缘羽化透明并带青色描边光，背景渐变与自定义背景图片在平台四周可见（两套后端使用相同光照公式与平台尺寸）。

## 操作

- **拖动**：挡板横向跟随手指移动。默认 1.0× 灵敏度时最大速度 28 m/s（`14 + 14 × 灵敏度`，范围 21–49 m/s），比 v1.1 的 16 m/s 更跟手。
- **点击**：READY 状态发球；GAME OVER 后点击重开。
- **右上角按钮**：打开设置。

## 灵敏度与街机规则

- 触摸映射：`worldX = (2 × 屏幕横向比例 − 1) × 4.35 × 灵敏度`，再钳制到 `±2.9`。
- 挡板是运动学刚体，最大跟随速度 `14 + 14 × 灵敏度` m/s；碰撞仍由引擎按真实物理计算。
- 每帧对球施加沿速度方向的中心冲量，把速度稳定在关卡目标值，并保证 `|vx| ≥ 0.18 v`、`|vz| ≥ 0.30 v`，避免纯横向 / 纯纵向死循环。
- 材质：球 restitution 0.05、friction 0.03；砖块 restitution 1.0、friction 0.15；侧壁 / 后壁 restitution 1.0；挡板 restitution 1.0、friction 0.7；桌面 friction 0.01。恢复系数混合取 `max`，摩擦混合取 `√(μA μB)`。

## 工程结构

```
RimeBreakout3D/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── assets/github_icon.png
│   ├── java/com/rime/physics/          Rime 引擎 Java 绑定（JNI）
│   ├── java/com/rimebreakout/
│   │   ├── GameCore.java               纯 Java 物理世界、关卡、计分、状态机（不依赖 Android）
│   │   ├── GameSession.java            共享会话：输入、暂停、粒子、HUD 节流、Vulkan 场景打包（不依赖 Android）
│   │   ├── GameRenderer.java           OpenGL ES 2.0 渲染器
│   │   ├── VulkanView.java             SurfaceView + 渲染线程
│   │   ├── VulkanNative.java           Vulkan JNI 声明
│   │   ├── Mesh.java                   GL 程序化网格
│   │   └── MainActivity.java           界面、设置 / 关于弹窗、渲染器切换
│   ├── cpp/
│   │   ├── vulkan_renderer.cpp         Vulkan 渲染器（Android swapchain / 离屏测试双路径）
│   │   ├── vk_shaders.h                内嵌 SPIR-V 数组（自动生成）
│   │   └── shaders/*.vert|frag         Vulkan GLSL 450 源码
│   └── res/                            图标与字符串
├── tools/gen_vk_shaders.py             SPIR-V → C 头文件
├── test/                               桌面 JVM 自动化测试（GameCore / GameSession）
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
for f in obj.vert obj.frag floor.frag bg.vert bg.frag; do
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

## APK 信息（v1.9）

| 项 | 值 |
| --- | --- |
| 包名 / 应用名 | `com.rimebreakout` / Rime Breakout 3D |
| versionCode / versionName | 10 / 1.9 |
| minSdk / targetSdk | 24（Android 7.0）/ 34 |
| ABI | `arm64-v8a`、`x86_64` |
| 文件大小 | 1,332,033 字节（约 1.27 MB） |
| APK SHA-256 | `5eac1c02f7199db0d34c532434ffde982683cb7608ef8044ff456389c355e32c` |
| 签名 | APK Signature Scheme v2 + v3；自签名证书 `CN=Rime Breakout 3D`，证书 SHA-256 `b48aa00d3a40a33a81124fdeefaa7ff5e523b66264460c3eb4178df4359e50ab` |
| 原生库 | `librime_jni.so` 1,147,944 / 1,184,544 字节；`libgame_vk.so` 336,400 / 327,848 字节（arm64 / x86_64） |
| 原生库依赖 | `libc.so`、`libm.so`、`libdl.so`、`liblog.so`；Vulkan 库另需 `libvulkan.so`、`libandroid.so`（均为系统库，无 `libc++_shared.so`） |
| 清单属性 | `android:extractNativeLibs="true"`；权限仅 `android.permission.INTERNET` |

APK 不提交到 Git 仓库，已作为 [v1.9 Release](https://github.com/WHTZwsh/rime-breakout-3d/releases/tag/v1.9) 附件发布（`RimeBreakout3D.apk`），也可按上文 `./build.sh` 自行生成。

## 验证情况

已执行并通过：

- **核心逻辑（桌面 JVM 调用引擎 Linux JNI）**：`test/RimeGameTest.java`
  - 设置：默认英文 HUD；中 / 英文案切换；`mapTouch`（2.0× 时 0.75 → 2.9；0.5× → 1.0875）；灵敏度钳制 0.5–2.5；挡板最大速度 28 / 49 m/s 与单帧位移 0.467 / 0.817 m。
  - 会话：HUD 回调推送；点击发球进入 PLAYING；`packScene` 中球位置 / 四元数 / 挡板 / 25 块砖 / 粒子计数与对象状态逐项一致；暂停期间球不动。
  - 会话扩展（v1.9）：光影默认开启并可切换；背景像素缓冲区默认为空，设置后宽高 / 像素引用 / `backgroundVersion` 递增，长度不足自动归零，清除后恢复空状态。
  - 粒子上限：整局游玩直到 GAME OVER 期间 `particles` 始终不超过 `MAX_PARTICLES`（256），打包粒子数与列表一致；超过上限时淘汰最旧粒子。
  - 物理引擎版本：`RimeWorld.version()` 返回 `0.2.0`。
  - 更新检测：`UpdateChecker` 版本解析（`v1.15.2-beta` → 1.15.2）、多位数版本比较（1.10 > 1.9、2.0 > 1.99、1.5 == v1.5）、Release JSON 解析（tag / release 页面 / APK 资产 URL）、同版本不误报、异常 JSON 返回失败；另用真实 GitHub API 验证：当前 1.8 对最新 v1.8 返回已是最新、当前 1.7 返回可更新并指向 v1.8 Release 与 APK（v1.8 发布时验证）。
  - 砖块随机布局：第 1 关 22 块且 3 个空位（每行恰好 1 个），22 块颜色全部不同且各分量在 `[0,1]`；两次 `new GameCore()` 的坐标、耐久与 RGB 逐块完全一致；第 2 关 30 块、第 3 关 36 块；`packScene` 砖块 7 个 float 与对象逐项一致。
  - 关卡：AI 追球约 105.1 秒清完第 1–2 关进入第 3 关；长时测试（`test/LongRun.java`）360.5 秒进入第 6 关、3 条命未丢、无 NaN；漏球测试 3 条命依次丢失进入 GAME OVER，点击后分数 / 关卡 / 砖块 / 生命重置。
- **着色器**：5 个 GLSL ES 100 着色器（新增 6 盏点光源与背景纹理采样）通过 `glslangValidator`；5 个 Vulkan GLSL 450 着色器通过 `glslangValidator -V` 与 `spirv-val`。
- **Vulkan 渲染路径**：桌面 lavapipe 离屏渲染成功生成 `screenshot_vulkan_preview.png`（含球 / 挡板 / 粒子动态光影与悬浮平台边缘）；离屏对比开启 / 关闭光影的平均像素差 3.12（最大 175），证明点光源生效；额外上传 2×2 四色测试贴图验证背景纹理采样与朝向（左上红、右上绿、左下蓝、右下白，与图像坐标一致）。
- **OpenGL 渲染路径**：同一相机 / 网格 / 着色器与同一份场景数据在桌面软件 EGL 下渲染生成 `screenshot_preview.png`，与 Vulkan 预览构图、光影、平台边缘和配色一致。
- **APK**：`apksigner verify`（v2/v3）、`zipalign -c -p 4`、`aapt2 dump badging`（versionCode 10 / versionName 1.9、INTERNET 权限）、`readelf -d`（依赖仅系统库、无 `TEXTREL`）、JNI 符号（`create / render / destroy / setLighting / setBackground`）与 Java native 方法一致、`classes.dex` 内新文案与设置项字符串均已确认；APK 内 `lib/arm64-v8a/librime_jni.so` 与 `lib/x86_64/librime_jni.so` 的 SHA-256 与引擎 0.2.0 最新构建产物逐一相同（`a13cdf9f…` / `e43db79b…`），游戏内 Java 绑定与引擎 `bindings/java` 三个文件完全一致。
- **桌面回归**：`RimeGameTest` 全部通过（设置 / 粒子上限 / 会话 / 会话扩展 / 砖块布局 / 更新检测 / 通关 / GAME OVER / 重开）；`LongRun` 360.5 秒进入第 6 关、3 条命未丢、无 NaN。

未执行：

- 未在真实 Android 设备或模拟器上安装运行；v1.6 的随机砖块颜色、空位与两套渲染后端只完成了桌面单测、Android 编译与离屏渲染预览验证，尚未在真我 V11s（Android 11，Mali-G57）上确认真机 GPU 的 BRICK_STRIDE 7 场景数据与粒子颜色表现。
- v1.5 新增的启动更新检测、关于页「检测新版本」按钮与更新弹窗，以及 v1.4 修复的 Vulkan 画面旋转与设置弹窗裁剪，同样只经过编译、静态检查与桌面验证，尚未实机复测；关于弹窗新增一行后在 360 dp 高度真机上是否完整显示仍待确认。如 Vulkan 初始化失败会自动回退 OpenGL。
- 未在真机上验证触摸手感、帧率与 GPU 兼容性。

## 更新记录

- **v1.9（versionCode 10）**：① 同步 Rime Physics Engine 0.2.0（热启动接触缓存、动态刚体非正密度拒绝），APK 内两 ABI `librime_jni.so` 与引擎 0.2.0 构建产物一致。② OpenGL / Vulkan 双后端新增动态光影：球体、挡板与最多 4 个最大粒子提供 6 盏点光源，带距离衰减与高光，可在设置中开关；地面改为边缘羽化并带描边的悬浮平台，使背景渐变与自定义背景图片可见。③ 设置界面重构为「画面 / 操控 / 通用」分区卡片 + 可滚动内容，底部固定「关于 / 关闭」，小屏不再溢出；新增背景图片设置：系统文件选择器选图、最长边 1280 像素缩放、内部 JPEG 持久化、读取失败回退默认、可一键恢复默认。④ 新增会话扩展回归测试（光影开关、背景像素状态与版本号）；OpenGL 与 Vulkan 预览图按新光照与平台重新生成。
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
- 更新检测依赖 GitHub 公共 API（未认证请求每 IP 每小时 60 次），超时 6 秒；无网络或触发限流时启动检查静默跳过，手动检测提示失败。更新通过浏览器跳转 Release 页面，未实现应用内下载安装。
- 自签名证书，安装时系统会提示「未知来源应用」。

## 许可证

MIT，详见 [LICENSE](LICENSE)。

## 致谢

物理引擎：[Rime Physics Engine](https://github.com/WHTZwsh/rime-physics-engine)（MIT）。如果喜欢本项目，欢迎给引擎仓库点个 star。
