// File: build.gradle.kts
// AGP 9.x 內建 Kotlin（Built-in Kotlin）：這裡「不」套用 org.jetbrains.kotlin.android 與 kotlin-kapt。
// 只宣告 Compose 編譯器外掛與 Serialization 外掛；它們的版本會讓 Gradle 自動把內建 KGP 對齊到同一版。
// 版本說明：kotlinx-serialization-json 1.13.0 以 Kotlin 2.4+ 編譯，AGP 9.1.1 預設的 KGP 2.2.10
// 讀不懂它的中繼資料，因此這裡把 KGP 明確釘在 2.4.10（官方「Migrate to built-in Kotlin」文件允許的做法）。
buildscript {
    dependencies {
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
