import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The Maps API key is a secret: it comes from local.properties (developer
// machines) or the MAPS_API_KEY environment variable (CI), never from the
// repo. The app builds without a key; Street View simply will not load
// until a real key is supplied.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val mapsApiKey: String =
    localProperties.getProperty("MAPS_API_KEY")
        ?: System.getenv("MAPS_API_KEY")
        ?: ""

// Project signing key: CI (and release builds) provide the keystore via
// environment variables — see .github/workflows/android.yml and the repo
// secrets. Every build Brandon installs must carry this one signature:
// Android only allows in-place updates between same-signed APKs, and the
// Maps API key is restricted to this certificate's SHA-1. Local builds
// without these variables fall back to the standard Android debug key.
val keystorePath: String? = System.getenv("KEYSTORE_FILE")

android {
    namespace = "com.makoallc.whereonearth"
    compileSdk = 35

    signingConfigs {
        if (keystorePath != null) {
            create("projectKey") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    defaultConfig {
        applicationId = "com.makoallc.whereonearth"
        minSdk = 26
        targetSdk = 35
        // versionCode must increase with every release: the in-app updater
        // compares it against the latest GitHub release to decide whether
        // an update exists. Never reuse or decrease it.
        versionCode = 4
        versionName = "0.1.3"

        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
    }

    buildTypes {
        debug {
            // Signed with the project key when CI provides it, so test
            // builds are installable and updatable exactly like releases and
            // the Maps key restriction applies. Without it, debug key.
            if (keystorePath != null) {
                signingConfig = signingConfigs.getByName("projectKey")
            }
        }
        release {
            isMinifyEnabled = false
            if (keystorePath != null) {
                signingConfig = signingConfigs.getByName("projectKey")
            }
        }
    }
    buildFeatures {
        compose = true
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
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")

    // Maps + Street View (the game itself).
    implementation("com.google.android.gms:play-services-maps:19.0.0")

    // In-app updater downloads APKs itself (never DownloadManager).
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation("junit:junit:4.13.2")
}
