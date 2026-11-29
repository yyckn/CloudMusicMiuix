plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.hypermusic.miuix"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.hypermusic.miuix"
        minSdk = 33
        targetSdk = 36
        versionCode = 74
        versionName = "2.2.0-dev3"

        ndk {
            abiFilters += "arm64-v8a"
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = file("release-key.jks")
            storePassword = "cloudmusic123"
            keyAlias = "cloudmusic"
            keyPassword = "cloudmusic123"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
    packaging {
        jniLibs {
            // Compress native libraries in the APK. Android extracts them at install time.
            useLegacyPackaging = true
            excludes += setOf("**/libonnxruntime.so", "**/libonnxruntime4j_jni.so")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

configurations.configureEach {
    exclude(group = "top.yukonga.miuix.kmp", module = "miuix-ui")
    exclude(group = "top.yukonga.miuix.kmp", module = "miuix-ui-android")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(project(":miuix-controls"))
    implementation(libs.miuix.icons)
    implementation(libs.miuix.blur)
    implementation(libs.androidx.navigationevent)
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation("net.jthink:jaudiotagger:3.0.1")
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation:1.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.1")
    implementation("androidx.media:media:1.7.0")
    implementation("androidx.media2:media2-session:1.3.0")
    implementation("androidx.compose.material3:material3-window-size-class:1.3.1")
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.camera:camera-core:1.4.2")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("io.github.proify.lyricon:provider:0.1.70")
    // Locally maintained lyrics UI 2.0.0-rc.1; see third-party notice.
    implementation("com.mocharealm.gaze:capsule:2.1.1-patch2")
    implementation("androidx.compose.ui:ui:1.12.0")
    implementation(libs.accompanist.lyrics.core)
    // 端侧人声分离：ONNX Runtime + 任意长度 FFT。
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.31.0")
    implementation("com.github.wendykierp:JTransforms:3.1")
    val media3Version = "1.3.1"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-datasource-okhttp:$media3Version")
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
