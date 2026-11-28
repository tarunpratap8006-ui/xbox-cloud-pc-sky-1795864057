plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sky.xboxcloudpc"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sky.xboxcloudpc"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0-sky"
    }

    signingConfigs {
        create("release") {
            val ks = rootProject.file("xboxsky.jks")
            if (ks.exists()) {
                storeFile = ks
                storePassword = System.getenv("KS_PASS") ?: "xboxsky123"
                keyAlias = "xboxsky"
                keyPassword = System.getenv("KS_PASS") ?: "xboxsky123"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val ks = rootProject.file("xboxsky.jks")
            if (ks.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
}
