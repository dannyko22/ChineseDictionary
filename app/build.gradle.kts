plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = buildMap<String, String> {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.readLines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && '=' in trimmed) {
                val (key, value) = trimmed.split("=", limit = 2)
                put(key.trim(), value.trim())
            }
        }
    }
}

android {
    namespace = "com.chinesedictionary.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.chinesedictionary.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 24
        versionName = "2.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getValue("storeFile"))
                storePassword = keystoreProperties.getValue("storePassword")
                keyAlias = keystoreProperties.getValue("keyAlias")
                keyPassword = keystoreProperties.getValue("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            // Use Google's official test Ad Unit IDs in debug builds to avoid AdMob policy issues
            resValue("string", "banner_ad_unit_id", "ca-app-pub-3940256099942544/6300978111")
            resValue("string", "admob_interstitial_id", "ca-app-pub-3940256099942544/1033173712")
        }
        release {
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Loaded from local gitignored keystore.properties (falls back to Google sample test IDs)
            manifestPlaceholders["admobAppId"] = keystoreProperties["admobAppId"]
                ?: "ca-app-pub-3940256099942544~3347511713"
            resValue(
                "string",
                "banner_ad_unit_id",
                keystoreProperties["admobBannerId"] ?: "ca-app-pub-3940256099942544/6300978111"
            )
            resValue(
                "string",
                "admob_interstitial_id",
                keystoreProperties["admobInterstitialId"] ?: "ca-app-pub-3940256099942544/1033173712"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.services.ads)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
