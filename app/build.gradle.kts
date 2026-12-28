import java.util.Properties
import org.gradle.api.GradleException

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val keystorePropertiesFile = listOfNotNull(
    System.getenv("RELEASE_KEYSTORE_PROPERTIES")?.takeIf { it.isNotBlank() }?.let { file(it) },
    rootProject.file("keystore.properties"),
    file("${System.getProperty("user.home")}/.pickupcode-signing/keystore.properties")
).firstOrNull { it.exists() }
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile != null) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val requireReleaseSigning = project.findProperty("requireReleaseSigning")
    ?.toString()
    ?.equals("true", ignoreCase = true) == true

android {
    namespace = "io.github.mashirojkb.pickupcode"
    compileSdk = 37
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "io.github.mashirojkb.pickupcode"
        minSdk = 29
        targetSdk = 36
        versionCode = 119
        versionName = "4.0.4"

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
        // 注意：RapidOCR4J 构造时无条件初始化 TextClassifier（即便 useCls=false），
        // 因此不能排除 cls_infer.onnx，否则引擎初始化必抛 FileNotFoundException
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~"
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

    signingConfigs {
        create("release") {
            val path = keystoreProperties.getProperty("storeFile")
                ?: System.getenv("RELEASE_STORE_FILE")
            val storePwd = keystoreProperties.getProperty("storePassword")
                ?: System.getenv("RELEASE_STORE_PASSWORD")
            val alias = keystoreProperties.getProperty("keyAlias")
                ?: System.getenv("RELEASE_KEY_ALIAS")
            val keyPwd = keystoreProperties.getProperty("keyPassword")
                ?: System.getenv("RELEASE_KEY_PASSWORD")
            if (!path.isNullOrBlank() && !storePwd.isNullOrBlank() && !alias.isNullOrBlank() && !keyPwd.isNullOrBlank()) {
                storeFile = file(path)
                storePassword = storePwd
                keyAlias = alias
                keyPassword = keyPwd
            }
        }
    }

    buildTypes {
        release {
            val releaseConfig = signingConfigs.getByName("release")
            val hasFormalKeystore = releaseConfig.storeFile?.exists() == true &&
                !releaseConfig.storePassword.isNullOrBlank() &&
                !releaseConfig.keyAlias.isNullOrBlank() &&
                !releaseConfig.keyPassword.isNullOrBlank()
            signingConfig = when {
                hasFormalKeystore -> releaseConfig
                requireReleaseSigning -> throw GradleException(
                    "正式签名未配置或 keystore 文件不存在（需要 keystore.properties 或 RELEASE_STORE_* 环境变量），已中止构建以防误签 debug 证书。"
                )
                else -> {
                    logger.warn("未检测到 keystore.properties / RELEASE_STORE_* 正式签名配置，已自动回退 debug 签名（仅适用于外部本地调试编译）。")
                    signingConfigs.getByName("debug")
                }
            }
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
        val suffix = if (edition == "lite") "_lite" else ""
        val verName = android.defaultConfig.versionName ?: "4.0.0"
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

    // 成熟开源滚轮选择器库（zj565061763/compose-wheel-picker：滞留阈值与打烊前提醒双滚轮）
    implementation(libs.wheelpicker.compose)

    // 成熟开源拖拽排序库（Calvin-LL/Reorderable：零边界裁剪 + 长列表边缘自动滚动 + 丝滑让位动画）
    implementation(libs.reorderable.compose)

    // Offline On-Device OCR (仅 full 渠道打包 RapidOCR PP-OCRv4 / ONNX Runtime / OpenCV)
    "fullImplementation"(libs.rapidocr.android)
    "fullImplementation"(libs.onnxruntime.android)
    "fullImplementation"(libs.opencv.android)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.org.json)
}
