# BUILD.md — 构建说明与产物

## 1. 环境要求

| 组件 | 版本 / 路径（本机实测） |
|---|---|
| JDK | 17.0.11（`C:\Program Files\Java\jdk-17`） |
| Android SDK | `C:\newclash\android-sdk`（Platform 35、Build-Tools 35.0.0、Platform-Tools） |
| Gradle | Wrapper 8.14.3（仓库自带，无需本机安装） |
| AGP | 8.9.2 |
| Kotlin | 2.2.21（含 `org.jetbrains.kotlin.plugin.compose`） |
| compileSdk / minSdk / targetSdk | 35 / 26 / 35 |

依赖仓库：Google Maven、Maven Central、JitPack（libsu）、阿里云镜像（可选加速）。

## 2. 构建命令（仓库根目录）

```powershell
$env:JAVA_HOME   = 'C:\Program Files\Java\jdk-17'
$env:ANDROID_HOME = 'C:\newclash\android-sdk'
$env:ANDROID_SDK_ROOT = 'C:\newclash\android-sdk'

# 正式构建（release，使用正式发布密钥签名；需要先配置 keystore.properties 或 RELEASE_* 环境变量）
.\gradlew.bat :app:assembleX86Release :app:assembleArm64Release

# 调试构建（x86_64 与 arm64-v8a，debug 签名）
.\gradlew.bat :app:assembleX86Debug :app:assembleArm64Debug

# 从零构建（清理中间产物）
.\gradlew.bat clean :app:assembleX86Release :app:assembleArm64Release

# JVM 单测（两个 flavor 代码相同，跑一个即可）
.\gradlew.bat :app:testX86DebugUnitTest

# 验证用探针应用（普通应用视角，单独 APK，不影响主 APK）
.\gradlew.bat :probe:assembleDebug
```

构建成功输出（本机实测）：

```
BUILD SUCCESSFUL
```

## 3. 产物

已按 ABI 拆分，每个 APK 只含一个 mihomo 内核：

| 项目 | x86_64 | arm64-v8a |
|---|---|---|
| 路径 | `app\build\outputs\apk\x86\release\app-x86-release.apk` | `app\build\outputs\apk\arm64\release\app-arm64-release.apk` |
| 大小 | 39,251,129 字节（37.43 MiB） | 37,660,201 字节（35.92 MiB） |
| SHA-256 | `e56edb45f95655bd7c825dc41dd9e0bdbfeeed33c466f1edaec2702aac785b25` | `df36310df8f99b9944c49ef8cf28b44d5b10a4bfa734f79aa0ca450666191f63` |
| 版本 | versionCode 7 / versionName 1.0.1-stable | versionCode 7 / versionName 1.0.1-stable |
| 签名 | 发布密钥（CN=excellen114514） | 发布密钥（CN=excellen114514） |

> 上表大小与 SHA-256 为 1.0.1-stable 本机构建值；CI 重新打包得到的 APK 哈希可能不同。
> debug 构建仍输出到 `app\build\outputs\apk\<abi>\debug\app-<abi>-debug.apk`，使用 debug 签名。
| ABI | `x86_64` | `arm64-v8a` |
| 内置资源 | `geoip.metadb` / `geosite.dat` | `geoip.metadb` / `geosite.dat` |

APK 内的内核（`aapt dump badging` 的 `native-code` 也分别只有对应 ABI）：

```
x86_64 APK:
  lib/x86_64/libmihomo.so              68,731,248 bytes
  lib/x86_64/libandroidx.graphics.path.so

arm64-v8a APK:
  lib/arm64-v8a/libmihomo.so           64,007,896 bytes
  lib/arm64-v8a/libandroidx.graphics.path.so
```

> MuMu 使用 x86_64 包，arm64 真机使用 arm64-v8a 包。两个 APK 使用同一包名，不能同时安装；
> 覆盖安装时请确认签名一致。

验证探针（可选，单独安装）：

| 项目 | 值 |
|---|---|
| 路径 | `probe\build\outputs\apk\debug\probe-debug.apk` |
| 大小 | 20,697 字节 |
| SHA-256 | `EC12BB4553BFB467DECD941B97BBF3B4ED0D14FE99A3CDD6695B7C76BBED2D6D` |
| 包名 | `com.roottun.probe`（普通应用权限，不含 root） |

## 4. 关键构建配置

`app/build.gradle.kts` 中与本项目强相关的部分：

```kotlin
defaultConfig {
    applicationId = "com.roottun.clash"
    minSdk = 26
    targetSdk = 35
}

flavorDimensions += "abi"
productFlavors {
    create("x86") {
        dimension = "abi"
        ndk { abiFilters += "x86_64" }
    }
    create("arm64") {
        dimension = "abi"
        ndk { abiFilters += "arm64-v8a" }
    }
}

packaging {
    // mihomo 以可执行 ELF 形式随包，需保持“安装时解压到 nativeLibraryDir”
    jniLibs { useLegacyPackaging = true }
}
```

每个 flavor 的 `abiFilters` 只有一个值，因此最终 APK 只携带对应 ABI 的 `libmihomo.so`。

清单中 `android:extractNativeLibs="true"` 与 `useLegacyPackaging = true` 配合，
保证 `applicationInfo.nativeLibraryDir/libmihomo.so` 是一个可读取、可复制的真实文件，
应用首次启动时再复制到 `files/clash/mihomo/mihomo` 并 `chmod 700` 后通过 `su` 执行。

## 5. 常见问题

| 现象 | 处理 |
|---|---|
| `Could not find com.github.topjohnwu.libsu:core` | 依赖必须来自 JitPack，`settings.gradle.kts` 已声明 `maven("https://jitpack.io")` |
| `Android Gradle plugin requires Java 17` | 设置 `JAVA_HOME` 指向 JDK 17 |
| 依赖下载慢 | `settings.gradle.kts` 已内置阿里云镜像，可继续前置 |
| 想减小 APK | 已按 ABI 拆分；不要再把两个内核放回同一 APK，按需构建 `assembleX86Release` 或 `assembleArm64Release` |
| Release 签名 | 在仓库根目录放 `keystore.properties`（或设置 `RELEASE_*` 环境变量，见第 9 节）；未配置时 release 构建回退 debug 签名并给出警告，仅供测试 |

## 6. 构建日志核对点

- `:app:compileX86DebugKotlin` / `:app:compileArm64DebugKotlin` 通过（无 `e:` 编译错误）；
- `:app:packageX86Debug` / `:app:packageArm64Debug` 通过；
- `stripX86DebugDebugSymbols` / `stripArm64DebugDebugSymbols` 会提示 `Unable to strip ... libmihomo.so`，这是**预期行为**
  （mihomo 是预编译 Go 二进制，不需要 strip，打包时按原样保留）；
- `processX86DebugMainManifest` / `processArm64DebugMainManifest` 可能提示
  `android:extractNativeLibs should not be specified ...`，属于 AGP 的建议性警告，不影响本项目的可执行内核策略。

## 7. Shizuku（可选，默认隐藏）

- 依赖：`dev.rikka.shizuku:api:13.1.5`、`dev.rikka.shizuku:provider:13.1.5`。
- Manifest 注册 `rikka.shizuku.ShizukuProvider`，authority 为 `${applicationId}.shizuku`。
- 通过 `ShizukuUserService`（AIDL）在 Shizuku 的 root/shell 进程里执行 `pm list packages`，用于包可见性受限时补充应用列表。
- 同一 UserService 还实现了 TestNetwork TUN 实验能力：在 shell/root 进程中取得系统上下文，反射调用隐藏的
  `android.net.TestNetworkManager.createTunInterface`，返回 `TestNetworkInterface` 的接口名和 `ParcelFileDescriptor`；
  设置页可创建/销毁测试 TUN。
- 该路径参考 Shizzi / HotspotXray：它们随后调用 `TetheringManager.setPreferTestNetworks(true)`，把 **热点/网络共享下游**
  流量送入测试 TUN。它不注册 VpnService，也不会接管本机应用。
- **本机 TUN 代理仍必须 root**：ADB shell 身份没有 `CAP_NET_ADMIN`，且 `/dev/tun` 是 `system:vpn` 0660；
  实测 `ip rule add` 为 `Operation not permitted`，`ip tuntap add` 为 `Permission denied`。
- TestNetworkManager 的构造/获取会创建 Handler，不能直接在 Binder 线程调用；实现中把系统服务获取与
  `createTunInterface` 放到带 Looper 的 `HandlerThread`，否则会得到
  `Can't create handler inside thread ... that has not called Looper.prepare()`。
- MuMu Android 12 实测：`TestNetworkManager 可用（API 32，uid=0）`，创建出 `testtun0` 并成功关闭；
  但该镜像 `TetheringManager.setPreferTestNetworks` 不可用，热点上游链路无法在 MuMu 验证。
- 实机（无 root）实测 2026-11-22，设备 `caeb031`（Redmi 23073RPBFG / Evolution X / Android 14 / SDK 34）：
  - Shizuku 13.6.0 以 **shell（uid=2000）** 运行，本应用授权后 `Shizuku UserService 已连接（uid=2000）`。
  - `TestNetworkManager 可用（API 34，uid=2000）；setPreferTestNetworks=可用`，具备 Shizzi/HotspotXray 的完整前提。
  - `创建测试 TUN` → `testtun0` / `testtun1` / `testtun2`（fd=58），`/sys/class/net` 可见；
    `销毁` 后接口消失，可重复创建。
  - 应用列表：正常时 PM 返回 648 个，Shizuku 交叉核对“没有发现额外应用”；
    临时模拟包可见性受限（仅本应用）后，`Shizuku 补充 648 个应用`，`Root`/`Shizuku` 徽标、
    工作模式、保存均正常，`@shizuku_list=true` 已持久化，重开列表自动走 Shizuku。
  - 无 root 启动代理会提示“未获得 Root 权限 … Shizuku 不能替代 root”，不崩溃。
- 该能力目前只做创建/销毁和兼容性探测，不把 TUN 接入代理；本地透明代理仍走 root。
- 未安装 Shizuku 或不想使用 Shizuku 时，保持 root 应用列表/系统列表即可，不影响代理启动。
- 无 root 提示文案已改为设备无关（Magisk / KernelSU / 模拟器开关），不再只针对 MuMu；
  日志中的 su 失败提示同步修改。
- 入口默认隐藏：设置页「配置功能」→ 连续点击「关于」卡片 5 次，写入
  `shizukuUnlocked=true` 后才显示 Shizuku 卡片与应用分流里的 Shizuku 开关；
  卡片内「隐藏实验功能」会写回 `false`。

## 8. 自定义 DNS 与设置分区

- 设置模型见 [AppSettings.kt](app/src/main/java/com/roottun/clash/core/AppSettings.kt)：
  `dnsPreset`（CN / GOOGLE / CLOUDFLARE / CUSTOM）、`customDns`（逗号或换行分隔）。
- [Dns.kt](app/src/main/java/com/roottun/clash/core/Dns.kt) 负责校验（IP、`https://`、`tls://`、主机名）与
  生成 `nameserver`；参考 tunclash，始终追加国内兜底 `https://dns.alidns.com/dns-query` / `223.5.5.5`。
- 生成配置同时写入 `default-nameserver` 与 `proxy-server-nameserver`（固定国内），
  避免自定义外网 DoH 在隧道建立前无法解析节点域名。
- 设置页分为「风格化 / 配置功能」：风格化为动态取色、深色模式、基准色、色彩对比度（SPEC_2025
  contrastLevel）、圆角（Shapes）与卡片样式（CompositionLocal `LocalCardStyle`）；
  配置功能为应用分流、DNS、网络与 TUN、订阅请求、内核更新、关于。

## 9. 正式签名（发布密钥）

`release` 构建在提供签名材料时使用项目自己的发布密钥签名；签名材料不入库（`keystore.properties`、
`*.jks`、`*.keystore`、`*.p12` 均在 `.gitignore` 中）。

### 9.1 生成本地发布密钥（只需一次）

```bash
keytool -genkeypair -v -keystore roottunclash-release.p12 -storetype PKCS12 \
  -alias roottunclash -keyalg RSA -keysize 4096 -sigalg SHA256withRSA -validity 10000 \
  -dname "CN=excellen114514, OU=RootTunClash, O=excellen114514, L=Beijing, ST=Beijing, C=CN, EMAILADDRESS=xiuxianing@foxmail.com"
```

- 当前项目的发布证书 SHA-256 指纹：`C0:45:F0:D1:A3:31:AF:34:F4:28:D2:B6:87:F2:34:B9:53:3B:89:68:B1:FC:7A:EA:D8:0E:A6:C8:17:62:15:DC`
- **务必离线备份密钥文件与口令**：丢失后无法再发布可覆盖安装的更新；泄露则任何人都能冒名发布。
- 已有的 debug 签名安装包与发布签名不能互相覆盖，换签名后需要先卸载旧包（会清空应用数据）。

### 9.2 本地构建

在仓库根目录创建 `keystore.properties`（已 gitignore）：

```properties
storeFile=C:/lennode/tunclash/release-signing/roottunclash-release.p12
storePassword=******
keyAlias=roottunclash
keyPassword=******
```

然后执行 `.\gradlew.bat :app:assembleX86Release :app:assembleArm64Release`，用 build-tools 的
`apksigner verify --print-certs` 核对签名者 DN 与 SHA-256 指纹。

### 9.3 CI / GitHub Release

CI 通过环境变量读取同一套材料（由仓库 Secrets 注入，不写入日志）：

| Secret | 含义 |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | `.p12` 密钥库文件的 base64（Linux/Mac：`base64 -w0 roottunclash-release.p12`；PowerShell：`[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\to\roottunclash-release.p12"))`） |
| `RELEASE_STORE_PASSWORD` | 密钥库口令 |
| `RELEASE_KEY_ALIAS` | 密钥别名（`roottunclash`） |
| `RELEASE_KEY_PASSWORD` | 密钥口令（PKCS12 通常与密钥库口令相同） |

工作流在构建前把密钥库解码到 runner 临时目录并导出 `RELEASE_STORE_FILE` 等变量；未配置这些 Secrets
的 PR 构建会回退 debug 签名（仅供测试），不会发布。