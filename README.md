# Root TUN Clash

本项目的最初开发思想来自 [De4869/tunclash](https://github.com/De4869/tunclash)，感谢原作者的开源工作。

> [!WARNING]
> 本项目处于开发阶段。功能、配置格式和稳定性都可能变化，尚未经过完整安全审计。
> 请勿用于生产环境或重要网络场景；发布构建使用项目自己的发布密钥签名，debug 构建使用 debug 签名，
> 两者签名不同、不能互相覆盖安装。

Root TUN Clash 是一个 Android 上的 root 级 TUN 透明代理客户端：通过 `su` 启动 mihomo
（Clash Meta）内核并创建 TUN 设备接管流量，不创建 `VpnService`，因此系统中不会出现
VPN 连接。

## 当前能力

- mihomo TUN 接管；root 检查、启动事务与失败回滚
- Clash YAML / base64 / 分享链接订阅；多 User-Agent 兼容
- 节点策略组读取、切换与测速
- 应用分流：系统应用列表、root / Shizuku 兜底列表、系统/用户标识与图标、白名单/黑名单、单应用三态
- Shizuku 实验：应用列表回退；TestNetworkManager 测试 TUN 创建/销毁（仅热点/网络共享测试，不接管本机应用）
- 主页面流量卡片；可在通知栏显示累计流量与速率
- 自定义 DNS：国内 / Google / Cloudflare 预设，或逐条填写 IP、DoH、DoT；始终保留国内兜底
- 设置页分为「风格化 / 配置功能」两个分区；风格化支持动态取色、深色模式、基准色、色彩对比度、圆角、卡片样式与减弱动态效果
- mihomo 官方稳定版检查、SHA-256 校验、下次启动切换与旧版回退
- 日志控制台、级别过滤与日志导出

> Shizuku 相关配置默认隐藏，连续点击设置页「关于」卡片 5 次后显示；再次点击「隐藏实验功能」可收起。

TUN 接口（`net0`）仍可被系统枚举；本项目不承诺接口级完全隐藏。

## 界面：Material 3 Expressive

整个界面（状态、订阅、节点、日志、设置、应用分流）统一使用 Material 3 Expressive 设计语言，
设计令牌与组件位于 `app/src/main/java/com/roottun/clash/ui/theme` 与 `ui/components`：

- **动效**：`MaterialExpressiveTheme` + `MotionScheme.expressive()`；位移 / 缩放 / 形状 / 布局变化
  使用空间弹簧，颜色 / 透明度 / 阴影使用效果弹簧，界面中不出现 tween 或固定时长动画。
  系统「减少动态效果」（动画缩放为 0）或设置页「减弱动态效果」开启时，自动切换为临界阻尼、
  无回弹的 `ReducedMotionScheme`。
- **排版**：内置 Roboto Flex 可变字体（`res/font/roboto_flex.ttf`，OFL 许可见
  `licenses/RobotoFlex-OFL.txt`），正文 `FlexText`，标题 / 关键操作 `FlexDisplay`；
  `…Emphasized` 样式只用于关键操作、标题、选中态与层级信息。
- **形状**：`ExpressiveShapes` 提供按钮、切换按钮、芯片、图标按钮、列表项、卡片、对话框、
  输入框、菜单、工具栏的形状令牌；按压 / 选中 / 展开时由组件自带的形变过渡，状态徽标等服务
  用 `MaterialShapes` 多边形形变（`PolygonMorphShape`）。
- **色彩**：只使用 `MaterialTheme.colorScheme` 角色（SPEC_2025 动态取色）；强调色用于主操作与
  关键状态，错误色只用于错误与破坏性操作。
- **组件**：分离按钮（主操作 + 关联菜单）、连接式按钮组、形变芯片、分段式列表
  （`SegmentedListItem` / `SegmentedButton`）、波浪形进度指示器、形变加载指示器、灵活悬浮工具栏、
  形变切换控件与带形状参数的菜单 / 表单元素。

组件清单与逐条规范对照见 [docs/DESIGN_M3_EXPRESSIVE.md](docs/DESIGN_M3_EXPRESSIVE.md)。

> 依赖说明：Expressive 组件需要 `androidx.compose.material3:material3:1.5.0-alpha18` 与
> `androidx.compose.*:1.11.0-beta02`（不随 BOM 发布；`material3` 1.5.0 稳定版要求 compileSdk 37 +
> AGP 9.1，本项目仍以 compileSdk 35 / AGP 8.9 构建）。版本在 `app/build.gradle.kts` 中显式固定。

## 环境

- Android 8.0+（minSdk 26），需要 root（`su`）
- JDK 17，Android SDK Platform 35 / Build-Tools 35.0.0
- 可选：已安装并运行的 Shizuku（应用列表回退 + TestNetwork TUN 实验；不能替代 root 做本机透明代理）
- 仓库内自带 `arm64-v8a` / `x86_64` 的 mihomo v1.19.34 与 geodata；构建时按 ABI 拆分，每个 APK 只包含一个内核

## 构建

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
./gradlew :app:assembleX86Release :app:assembleArm64Release
```

正式签名材料不进入仓库：本地放在仓库根目录的 `keystore.properties`（已 gitignore），CI 通过
`RELEASE_STORE_FILE` / `RELEASE_STORE_PASSWORD` / `RELEASE_KEY_ALIAS` / `RELEASE_KEY_PASSWORD`
环境变量（GitHub Actions secrets）注入；两者都没有时 release 构建会回退到 debug 签名并给出警告，
只适合测试。

产物：

- `app/build/outputs/apk/x86/release/app-x86-release.apk`
- `app/build/outputs/apk/arm64/release/app-arm64-release.apk`

调试构建使用 `:app:assembleX86Debug :app:assembleArm64Debug`（产物在 `.../debug/` 下，debug 签名）。
请安装与设备 ABI 匹配的 APK；两个包使用同一包名，不能同时安装。Windows 与详细说明见
[BUILD.md](BUILD.md)。

## CI 与 Release

- [`.github/workflows/android.yml`](.github/workflows/android.yml)：推送 `main` 或手动触发时构建 x86_64 / arm64-v8a 两个 APK，并运行 JVM 单测。
- 构建成功后按 `versionName` 创建正式 release（`v1.0.1-stable` → 标签 `v1.0.1-stable`），附带
  `RootTunClash-<version>-x86_64.apk` 与 `RootTunClash-<version>-arm64-v8a.apk`；两个包由 release 构建产出，
  在仓库配置了发布签名 secrets 时使用发布密钥签名。
- Pull Request 只跑构建，不发布。

## 已知限制

- 白名单模式固定使用订阅中首个受支持的静态远端节点，暂不跟随策略组选择。
- 设备验收以 TCP 为主；UDP / QUIC 尚未做完整端到端覆盖。
- 未实现 TUN 接口级隐藏，目标应用仍可枚举 `net0`。
- Shizuku 可补充应用列表；其 `TestNetworkManager` 路径只能创建热点/网络共享测试 TUN，不接管本机应用流量。
  本机 TUN 透明代理仍需 root（或改用 VpnService，本项目不使用）；ADB shell 也无法直接执行 `ip rule`/`iptables`。
- MuMu Android 12 已实测可通过 Shizuku 创建/销毁 `testtun0`（`TestNetworkManager.createTunInterface`），但该镜像的
  `TetheringManager.setPreferTestNetworks` 不可用，因此热点上游链路未验证；不同 ROM 的 tethering 模块差异较大。
- 无 root 实机（Evolution X / Android 14）已验证：Shizuku shell（uid=2000）可创建/销毁测试 TUN，
  `setPreferTestNetworks` 可用；包可见性受限时 Shizuku 可补齐完整应用列表。

## 文档

- [完整 README 备份](README.full.md)
- [1.0.1 验收报告](docs/verification/v101-report.md)
- [构建说明](BUILD.md)
- [STEALTH.md](STEALTH.md)

## 状态

当前版本 `1.0.1-stable`（versionCode 7）。欢迎通过 issue 反馈问题；提交 PR 前请确保
`:app:testX86DebugUnitTest` 通过。

## 许可证

本项目使用 [MIT License](LICENSE)。
