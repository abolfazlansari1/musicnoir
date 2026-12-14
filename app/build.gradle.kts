plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.noirmusic.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.noirmusic.app"
        minSdk = 26
        targetSdk = 35
        // CI run number keeps versionCode increasing so every build installs as an update.
        versionCode = (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0) + 100
        versionName = "3.21.0"
    }

    // Fixed release key: CI injects it through secrets (NOIR_KEYSTORE_B64 -> NOIR_KEYSTORE_FILE).
    // Every build signed with this key installs in place over the previous one.
    val releaseKeystore = System.getenv("NOIR_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
        ?: file("noir-release.jks").takeIf { it.exists() }
    if (releaseKeystore != null) {
        signingConfigs {
            create("noir") {
                storeFile = releaseKeystore
                storePassword = System.getenv("NOIR_KEY_PASSWORD") ?: "noirmusic"
                keyAlias = "noir"
                keyPassword = System.getenv("NOIR_KEY_PASSWORD") ?: "noirmusic"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseKeystore != null) signingConfig = signingConfigs.getByName("noir")
        }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.palette:palette-ktx:1.0.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    implementation("androidx.media3:media3-common:1.5.1")
    implementation("com.google.guava:guava:33.3.1-android")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
