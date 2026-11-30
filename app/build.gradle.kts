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
        versionName = "3.8.2"
    }

    // One fixed key for every build, so a new APK always updates the installed one in place.
    signingConfigs {
        create("noir") {
            // CI injects the private release key through environment variables (GitHub secrets).
            val keyFromEnv = System.getenv("NOIR_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
            if (keyFromEnv != null) {
                storeFile = keyFromEnv
                storePassword = System.getenv("NOIR_KEY_PASSWORD")
                keyAlias = "noir"
                keyPassword = System.getenv("NOIR_KEY_PASSWORD")
            } else {
                // Legacy key, used only until the private key secrets are configured.
                storeFile = file("noir-release.jks")
                storePassword = "noirmusic"
                keyAlias = "noir"
                keyPassword = "noirmusic"
            }
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("noir") }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("noir")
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
