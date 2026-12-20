import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.roottun.clash"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.roottun.clash"
        minSdk = 26
        targetSdk = 35
        versionCode = 6
        versionName = "1.0.0-stable"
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
        // Debug builds are signed with the debug key; the release build reuses it so the
        // acceptance APK can be installed directly. Replace for production distribution.
        getByName("debug")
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
            signingConfig = signingConfigs.getByName("debug")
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
