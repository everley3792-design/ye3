plugins {
    id("com.android.application")
}

android {
    namespace = "app.everley.lifaos.web"
    compileSdk = 36

    defaultConfig {
        // 與之後的原生版（app.everley.lifaos）不同 ID，兩個可以同時安裝
        applicationId = "app.everley.lifaos.web"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "4.0-web"
    }

    signingConfigs {
        // 固定的 debug 金鑰：之後每次 CI 編出的新版都能直接覆蓋安裝，不用先解除安裝
        getByName("debug") {
            storeFile = file("lifa-debug.keystore")
            storePassword = "android"
            keyAlias = "lifa"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
