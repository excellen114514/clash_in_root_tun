import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ---------------------------------------------------------------- release signing
// 正式签名材料不进入仓库：
// - 本地：仓库根目录的 keystore.properties（已 gitignore），键为 storeFile/storePassword/keyAlias/keyPassword；
// - CI：环境变量 RELEASE_STORE_FILE / RELEASE_STORE_PASSWORD / RELEASE_KEY_ALIAS / RELEASE_KEY_PASSWORD
//   （由 GitHub Actions secrets 注入）。
// 两者都没有时 release 构建回退到 debug 签名，仅供测试，并在配置阶段给出警告。
val signingProperties = rootProject.file("keystore.properties")
    .takeIf { it.isFile }
    ?.let { file -> Properties().apply { file.inputStream().use { load(it) } } }
    ?: Properties()

fun signingValue(envName: String, key: String): String? =
    System.getenv(envName)?.takeIf { it.isNotBlank() }
        ?: signingProperties.getProperty(key)?.takeIf { it.isNotBlank() }

val releaseStorePath = signingValue("RELEASE_STORE_FILE", "storeFile")
val releaseStoreFile = releaseStorePath?.let { path ->
    rootProject.file(path).takeIf { it.isFile } ?: file(path).takeIf { it.isFile }
}
val releaseStorePassword = signingValue("RELEASE_STORE_PASSWORD", "storePassword")
val releaseKeyAlias = signingValue("RELEASE_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = signingValue("RELEASE_KEY_PASSWORD", "keyPassword")
val hasReleaseSigning = releaseStoreFile != null && releaseStorePassword != null &&
    releaseKeyAlias != null && releaseKeyPassword != null
if (!hasReleaseSigning) {
    logger.warn(
        "未配置正式签名（keystore.properties 或 RELEASE_* 环境变量）；" +
            "release 构建将回退到 debug 签名，仅供测试，请勿用于正式分发",
    )
}

android {
    namespace = "com.roottun.clash"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.roottun.clash"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "1.0.1-stable"
    }

    // 每个 APK 只携带一个 ABI 对应的 mihomo 内核，避免 universal APK 同时打包两份内核。
    flavorDimensions += "abi"

    productFlavors {
        create("x86") {
            dimension = "abi"
            ndk {
                abiFilters += "x86_64"
            }
        }
        create("arm64") {
            dimension = "abi"
            ndk {
                abiFilters += "arm64-v8a"
            }
        }
    }

    signingConfigs {
        // Debug builds are signed with the debug key. The release build uses the release key
        // when signing material is provided, otherwise it falls back to debug (test only).
        getByName("debug")
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        aidl = true
    }

    packaging {
        // mihomo is shipped as an executable ELF named libmihomo.so. Legacy packaging keeps it
        // as an extracted, readable file inside the APK's nativeLibraryDir, which the app then
        // copies to its private directory and executes through `su`.
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/licenses/**",
            )
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.addAll(
            "-Xjvm-default=all",
            // The whole UI layer is built on Material 3 Expressive APIs (still experimental upstream).
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            // Variable-font axis settings on Font(resId, ...).
            "-opt-in=androidx.compose.ui.text.ExperimentalTextApi",
        )
    }
}

dependencies {
    // Material 3 Expressive components (MaterialShapes / MotionScheme / SplitButton / ButtonGroup /
    // FloatingToolbar / WavyProgressIndicator / LoadingIndicator / SegmentedListItem) only ship in
    // material3 1.5.x. The 1.5.0 stable line requires compileSdk 37 + AGP 9.1, which this project
    // does not target, so we pin the newest Expressive-capable pair that still builds against
    // compileSdk 35 / AGP 8.9. Versions are explicit instead of BOM-driven because no released BOM
    // maps to this pair.
    val composeVersion = "1.11.0-beta02"

    implementation("org.yaml:snakeyaml:2.2")
    testImplementation("junit:junit:4.13.2")
    // Real org.json implementation for JVM unit tests (android.jar only ships stubs).
    testImplementation("org.json:json:20240303")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")

    implementation("androidx.compose.material3:material3:1.5.0-alpha18")
    implementation("androidx.compose.ui:ui:$composeVersion")
    implementation("androidx.compose.ui:ui-graphics:$composeVersion")
    implementation("androidx.compose.ui:ui-text:$composeVersion")
    implementation("androidx.compose.ui:ui-tooling-preview:$composeVersion")
    implementation("androidx.compose.foundation:foundation:$composeVersion")
    implementation("androidx.compose.animation:animation:$composeVersion")
    implementation("androidx.compose.runtime:runtime:$composeVersion")
    // Shape morphing (MaterialShapes -> RoundedPolygon / Morph) is exposed through material3.
    implementation("androidx.graphics:graphics-shapes:1.0.1")
    // material3 1.5 no longer pulls in the icon set; the UI uses the frozen core icon artifact.
    implementation("androidx.compose.material:material-icons-core:1.7.8")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Root shell (libsu core): the only privileged command channel for TUN/routing.
    // JitPack coordinates: com.github.<owner>.<repo>:<module>:<version>
    implementation("com.github.topjohnwu.libsu:core:5.2.2")

    // Shizuku: app-list fallback via a root/shell UserService. Shizuku cannot
    // replace root for TUN because ADB shell lacks CAP_NET_ADMIN and /dev/tun access.
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    // MaterialKolor's Material 3 color engine (SPEC_2025 dynamic schemes).
    implementation("com.materialkolor:material-color-utilities:4.0.5")

    debugImplementation("androidx.compose.ui:ui-tooling:$composeVersion")
}
