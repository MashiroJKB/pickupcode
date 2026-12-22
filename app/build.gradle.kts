plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "io.github.mashirojkb.pickupcode"
    compileSdk = 37
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "io.github.mashirojkb.pickupcode"
        minSdk = 29
        targetSdk = 36
        versionCode = 112
        versionName = "3.8.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    androidResources {
        localeFilters += listOf("zh", "zh-rCN", "zh-rTW", "en")
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~:!*cls_infer.onnx"
    }

    flavorDimensions += "edition"
    productFlavors {
        create("full") {
            dimension = "edition"
        }
        create("lite") {
            dimension = "edition"
        }
    }

    buildTypes {
        release {
            // 使用一致的签名配置以便直接覆盖安装升级，同时开启 R8 编译优化实现满帧 120Hz 流畅度
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            vcsInfo {
                include = false
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        aidl = false
        shaders = false
        resValues = false
    }

    packaging {
        jniLibs {
            // 压缩打包原生 .so（ONNX Runtime + OpenCV），显著减小 APK 体积且兼容 16 KB 设备安装时解压加载
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf(
                "DebugProbesKt.bin",
                "META-INF/*.kotlin_module",
                "/META-INF/{AL2.0,LGPL2.1}"
            )
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

androidComponents {
    onVariants { variant ->
        check(variant.applicationId.get() == "io.github.mashirojkb.pickupcode") {
            "禁止修改 applicationId 或为 flavor 添加 applicationIdSuffix！"
        }
        val edition = variant.flavorName.orEmpty().ifBlank { "full" }
        val suffix = if (edition == "lite") "-lite" else ""
        val verName = android.defaultConfig.versionName ?: "3.8.3"
        val isRelease = variant.buildType == "release"
        variant.outputs.forEach { output ->
            val impl = output as? com.android.build.api.variant.impl.VariantOutputImpl
            if (impl != null) {
                impl.outputFileName.set(
                    if (isRelease) "pickupcode-v$verName$suffix.apk"
                    else "pickupcode-v$verName$suffix-debug.apk"
                )
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    debugImplementation(libs.androidx.ui.tooling)

    // Room Local Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // DataStore Preferences
    implementation(libs.androidx.datastore.preferences)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // 纯本地离线二维码生成与图片解码（零权限、零联网）
    implementation(libs.zxing.core)

    // Offline On-Device OCR (仅 full 渠道打包 RapidOCR PP-OCRv4 / ONNX Runtime / OpenCV)
    "fullImplementation"(libs.rapidocr.android)
    "fullImplementation"(libs.onnxruntime.android)
    "fullImplementation"(libs.opencv.android)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.org.json)
}
