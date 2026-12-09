plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }

android {
    namespace = "com.zlt.s50pro"
    compileSdk = 35
    defaultConfig { applicationId = "com.zlt.s50pro"; minSdk = 24; targetSdk = 35; versionCode = 1; versionName = "1.0" }
    signingConfigs { create("release") {
        val keyFile = System.getenv("KEYSTORE_FILE") ?: "${'$'}rootDir/app/release.jks"
        storeFile = file(keyFile); storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "android123"
        keyAlias = System.getenv("KEY_ALIAS") ?: "zlts50"; keyPassword = System.getenv("KEY_PASSWORD") ?: "android123"
    } }
    buildTypes { release { isMinifyEnabled = false; signingConfig = signingConfigs.getByName("release") } }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui"); implementation("androidx.compose.ui:ui-graphics"); implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.3.1"); implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
