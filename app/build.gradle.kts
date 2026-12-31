import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val targetAbis = (providers.gradleProperty("targetAbis").orNull ?: "arm64-v8a")
    .split(",")
    .map { it.trim() }
    .filter { it.isNotEmpty() }

android {
    namespace = "com.edvan.falat"
    compileSdk = 35
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.edvan.falat"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "1.2.2"

        ndk {
            abiFilters.clear()
            abiFilters.addAll(targetAbis)
        }

        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DANDROID_STL=c++_static",
                    "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON",
                    "-DTRANSCRIBE_BUILD_SHARED=OFF",
                    "-DTRANSCRIBE_BUILD_TESTS=OFF",
                    "-DTRANSCRIBE_BUILD_EXAMPLES=OFF",
                    "-DTRANSCRIBE_BUILD_TOOLS=OFF",
                    "-DTRANSCRIBE_INSTALL=OFF",
                    "-DTRANSCRIBE_USE_OPENMP=OFF",
                    "-DGGML_CPU_KLEIDIAI=OFF",
                )
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.31.6"
        }
    }

    val keystoreEnvPath = System.getenv("FALAT_KEYSTORE")
    val keystoreEnvPropsFile = System.getenv("FALAT_KEYSTORE_ENV")?.let(::file)
    signingConfigs {
        if (!keystoreEnvPath.isNullOrBlank() && file(keystoreEnvPath).exists()) {
            val props = Properties()
            if (keystoreEnvPropsFile != null && keystoreEnvPropsFile.exists()) {
                FileInputStream(keystoreEnvPropsFile).use { props.load(it) }
            }
            create("release") {
                storeFile = file(keystoreEnvPath)
                storePassword = System.getenv("FALAT_STORE_PASSWORD")
                    ?: props.getProperty("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("FALAT_KEY_ALIAS")
                    ?: props.getProperty("KEY_ALIAS", "falat")
                keyPassword = System.getenv("FALAT_KEY_PASSWORD")
                    ?: props.getProperty("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress += "gguf"
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += listOf("META-INF/{AL2.0,LGPL2.1}")
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "2048m"
            }
        }
    }

    lint {
        disable += listOf(
            "NullSafeMutableLiveData",
            "FrequentlyChangingValue",
            "RememberInComposition",
            "AutoboxingStateCreation",
            "AutoboxingStateValueProperty"
        )
        abortOnError = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.savedstate.ktx)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
