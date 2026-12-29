// File: app/build.gradle.kts
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "app.everley.lifaos"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.everley.lifaos"
        minSdk = 24
        targetSdk = 36
        versionCode = 64
        versionName = "26.11.0-kumo-preview"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        // 固定的 debug 金鑰（與網頁版同一把、可公開的拋棄式金鑰）：之後每次 CI 編出的新版都能直接覆蓋安裝，資料不會不見
        getByName("debug") {
            storeFile = file("lifa-debug.keystore")
            storePassword = "android"
            keyAlias = "lifa"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            // 不加 applicationIdSuffix：res/xml/shortcuts.xml 的 targetPackage 必須與實際套件名完全一致。
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // 沒有正式簽章時，release 先用 debug 金鑰簽，方便直接安裝測試。
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // minSdk 24 也能使用 java.time
        isCoreLibraryDesugaringEnabled = true
    }

    // 離線字典要能直接跳到某一塊，不再壓一次
    androidResources { noCompress += "bin" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // 只查會讓舊手機當機、權限漏寫、Compose 寫法有問題的項目（提交訊息寫 [lint] 時，開發分支會跑）
    lint {
        abortOnError = false
        checkReleaseBuilds = false
        textReport = true
        textOutput = layout.buildDirectory.file("lint.txt").get().asFile
        if (project.hasProperty("lifaLint")) checkOnly += setOf(
            "NewApi", "InlinedApi", "MissingPermission", "NotificationPermission", "ScheduleExactAlarm", "ExactAlarm",
            "ForegroundServicePermission", "ForegroundServiceType", "UnspecifiedRegisterReceiverFlag", "UnspecifiedImmutableFlag",
            "MutableImplicitPendingIntent", "UnsafeImplicitIntentLaunch", "QueryPermissionsNeeded", "Recycle", "WrongConstant", "StringFormatInvalid",
            "MissingSuperCall", "UnrememberedMutableState", "UnrememberedAnimatable", "RememberReturnType", "RememberInComposition",
            "ProduceStateDoesNotAssignValue", "CoroutineCreationDuringComposition", "FlowOperatorInvokedInComposition", "StateFlowValueCalledInComposition",
            "MultipleAwaitPointerEventScopes", "ReturnFromAwaitPointerEventScope", "SuspiciousModifierThen", "SuspiciousCompositionLocalModifierRead",
            "UnusedContentLambdaTargetStateParameter", "UnusedCrossfadeTargetStateParameter", "ModifierFactoryUnreferencedReceiver",
            "AutoboxingStateCreation", "UnnecessaryComposedModifier", "ComposableNaming", "LaunchDuringComposition", "OpaqueUnitKey",
        )
    }

    testOptions { unitTests { isIncludeAndroidResources = true } }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// AGP 9 內建 Kotlin：取代舊的 android.kotlinOptions {}
kotlin {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-opt-in=androidx.compose.animation.ExperimentalAnimationApi"
        )
    }
}

ksp {
    arg("room.generateKotlin", "true")
    arg("room.incremental", "true")
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.serialization.json)

    // 只給電腦上的測試用（tools 裡的說明），不會進 APK
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
}

tasks.withType<Test>().configureEach { maxHeapSize = "3g"; testLogging.showStandardStreams = true; systemProperty("shots", System.getenv("SHOTS") ?: "build/shots"); systemProperty("olddata", System.getenv("OLDDATA") ?: ""); outputs.upToDateWhen { false } }
