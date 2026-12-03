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

android {
    namespace = "com.makoallc.whereonearth"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.makoallc.whereonearth"
        minSdk = 26
        targetSdk = 35
        // versionCode must increase with every release: the in-app updater
        // compares it against the latest GitHub release to decide whether
        // an update exists. Never reuse or decrease it.
        versionCode = 1
        versionName = "0.1.0"

        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
    }

    buildTypes {
        release {
            // Signing is configured at release time from the project
            // keystore (kept out of git). Debug builds use the standard
            // debug key so CI and contributors can always build.
            isMinifyEnabled = false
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
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")

    // Maps + Street View (the game itself).
    implementation("com.google.android.gms:play-services-maps:19.0.0")

    // In-app updater downloads APKs itself (never DownloadManager).
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation("junit:junit:4.13.2")
}
