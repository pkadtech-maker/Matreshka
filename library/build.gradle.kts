plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "com.matreshka.library"
    compileSdk { version = release(37) }
    defaultConfig { minSdk = 26 }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
dependencies {
    api(platform(libs.androidx.compose.bom))
    api("androidx.compose.material3:material3")
    api("androidx.activity:activity-compose:1.8.0")
    api("androidx.compose.ui:ui")
}
