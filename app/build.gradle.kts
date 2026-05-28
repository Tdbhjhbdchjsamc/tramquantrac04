plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.tramquantrac"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.tramquantrac"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.database)
    implementation(libs.material)
    // ... các thư viện libs.xxx hiện tại của bạn giữ nguyên ...

    // 1. Firebase Auth (Bắt buộc phải có để LoginActivity hoạt động)
    implementation("com.google.firebase:firebase-auth:23.0.0")
    // Thư viện Firebase Cloud Messaging để nhận thông báo đẩy
    implementation("com.google.firebase:firebase-messaging:23.4.1")

    // 2. Nhận diện Sinh trắc học (Face ID/Vân tay)
    implementation("androidx.biometric:biometric:1.1.0")

    // 3. Thanh điều hướng 5 Tab (Bottom Navigation)
    implementation("androidx.navigation:navigation-fragment:2.7.7")
    implementation("androidx.navigation:navigation-ui:2.7.7")

    // 4. Trợ lý ảo Gemini AI (Dành riêng cho Java)
    implementation("com.google.ai.client.generativeai:generativeai:0.7.0")
    implementation("com.google.guava:guava:31.0.1-android")

    // 5. Vẽ biểu đồ môi trường
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}