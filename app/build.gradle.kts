plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.arfa_zuha.phonecleaner.ms321"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.arfa_zuha.phonecleaner.ms321"
        minSdk = 24
        buildConfigField("String", "ADMOB_APP_ID", "\"ca-app-pub-8393457688147659~6995482245\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-8393457688147659/5382269245\"")
        buildConfigField("String", "ADMOB_NATIVE_ID", "\"ca-app-pub-8393457688147659/5682400578\"")
        buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-8393457688147659/4069936000\"")
        buildConfigField("String", "ADMOB_APP_OPEN_ID", "\"ca-app-pub-8393457688147659/4369318908\"")

        // App Open IDs
        buildConfigField("String", "ADMOB_APPOPEN_RESUME", "\"ca-app-pub-8393457688147659/4369318908\"")
        buildConfigField("String", "ADMOB_APPOPEN_SPLASH", "\"ca-app-pub-8393457688147659/4369318908\"")

        // Interstitial IDs
        buildConfigField("String", "ADMOB_INTER_SPLASH", "\"ca-app-pub-8393457688147659/5382269245\"")
        buildConfigField("String", "ADMOB_INTER_ONBOARDING", "\"ca-app-pub-8393457688147659/5382269245\"")
        buildConfigField("String", "ADMOB_INTER_HOME", "\"ca-app-pub-8393457688147659/5382269245\"")
        buildConfigField("String", "ADMOB_INTER_INAPP", "\"ca-app-pub-8393457688147659/5382269245\"")

        // Banner IDs
        buildConfigField("String", "ADMOB_BANNER_SPLASH", "\"ca-app-pub-8393457688147659/4069936000\"")
        buildConfigField("String", "ADMOB_BANNER_HOME", "\"ca-app-pub-8393457688147659/4069936000\"")
        buildConfigField("String", "ADMOB_BANNER_MEDIA", "\"ca-app-pub-8393457688147659/4069936000\"")

        // Native IDs
        buildConfigField("String", "ADMOB_NATIVE_SPLASH", "\"ca-app-pub-8393457688147659/5682400578\"")
        buildConfigField("String", "ADMOB_NATIVE_HOME", "\"ca-app-pub-8393457688147659/5682400578\"")
        buildConfigField("String", "ADMOB_NATIVE_SETTINGS", "\"ca-app-pub-8393457688147659/5682400578\"")
        buildConfigField("String", "ADMOB_NATIVE_ONBOARDING", "\"ca-app-pub-8393457688147659/5682400578\"")
        targetSdk = 37
        versionCode = 13
        versionName = "1.9"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    buildTypes {
        debug {
            // Google's official sample/test AdMob IDs. Debug builds must never request
            // production units (invalid traffic risk to the real AdMob account).
            // Debug ad-ID getters in SharedPreferenceUtils read these directly, ignoring Remote Config.
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_APP_ID", "\"ca-app-pub-3940256099942544~3347511713\"")

            // Generic test IDs
            buildConfigField("String", "ADMOB_APP_OPEN_ID", "\"ca-app-pub-3940256099942544/9257395921\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-3940256099942544/6300978111\"")
            buildConfigField("String", "ADMOB_NATIVE_ID", "\"ca-app-pub-3940256099942544/2247696110\"")

            // App Open test IDs
            buildConfigField("String", "ADMOB_APPOPEN_RESUME", "\"ca-app-pub-3940256099942544/9257395921\"")
            buildConfigField("String", "ADMOB_APPOPEN_SPLASH", "\"ca-app-pub-3940256099942544/9257395921\"")

            // Interstitial test IDs
            buildConfigField("String", "ADMOB_INTER_SPLASH", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "ADMOB_INTER_ONBOARDING", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "ADMOB_INTER_HOME", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "ADMOB_INTER_INAPP", "\"ca-app-pub-3940256099942544/1033173712\"")

            // Banner test IDs (fixed-size test unit; serves adaptive and MREC sizes too)
            buildConfigField("String", "ADMOB_BANNER_SPLASH", "\"ca-app-pub-3940256099942544/6300978111\"")
            buildConfigField("String", "ADMOB_BANNER_HOME", "\"ca-app-pub-3940256099942544/6300978111\"")
            buildConfigField("String", "ADMOB_BANNER_MEDIA", "\"ca-app-pub-3940256099942544/6300978111\"")

            // Native test IDs
            buildConfigField("String", "ADMOB_NATIVE_SPLASH", "\"ca-app-pub-3940256099942544/2247696110\"")
            buildConfigField("String", "ADMOB_NATIVE_HOME", "\"ca-app-pub-3940256099942544/2247696110\"")
            buildConfigField("String", "ADMOB_NATIVE_SETTINGS", "\"ca-app-pub-3940256099942544/2247696110\"")
            buildConfigField("String", "ADMOB_NATIVE_ONBOARDING", "\"ca-app-pub-3940256099942544/2247696110\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = "ca-app-pub-8393457688147659~6995482245"
            optimization {
                enable = false
            }
            buildConfigField("String", "ADMOB_APP_ID", "\"ca-app-pub-8393457688147659~6995482245\"")

            // Generic / Fallback Release IDs
            buildConfigField("String", "ADMOB_APP_OPEN_ID", "\"ca-app-pub-8393457688147659/4369318908\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-8393457688147659/5382269245\"")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-8393457688147659/4069936000\"")
            buildConfigField("String", "ADMOB_NATIVE_ID", "\"ca-app-pub-8393457688147659/5682400578\"")

            // ── App Open Release IDs ──
            buildConfigField("String", "ADMOB_APPOPEN_RESUME", "\"ca-app-pub-8393457688147659/4369318908\"")
            buildConfigField("String", "ADMOB_APPOPEN_SPLASH", "\"ca-app-pub-8393457688147659/4369318908\"")

            // ── Interstitial Release IDs ──
            buildConfigField("String", "ADMOB_INTER_SPLASH", "\"ca-app-pub-8393457688147659/5382269245\"")
            buildConfigField("String", "ADMOB_INTER_ONBOARDING", "\"ca-app-pub-8393457688147659/5382269245\"")
            buildConfigField("String", "ADMOB_INTER_HOME", "\"ca-app-pub-8393457688147659/5382269245\"")
            buildConfigField("String", "ADMOB_INTER_INAPP", "\"ca-app-pub-8393457688147659/5382269245\"")

            // ── Banner Release IDs ──
            buildConfigField("String", "ADMOB_BANNER_SPLASH", "\"ca-app-pub-8393457688147659/4069936000\"")
            buildConfigField("String", "ADMOB_BANNER_HOME", "\"ca-app-pub-8393457688147659/4069936000\"")
            buildConfigField("String", "ADMOB_BANNER_MEDIA", "\"ca-app-pub-8393457688147659/4069936000\"")

            // ── Native Release IDs ──
            buildConfigField("String", "ADMOB_NATIVE_SPLASH", "\"ca-app-pub-8393457688147659/5682400578\"")
            buildConfigField("String", "ADMOB_NATIVE_HOME", "\"ca-app-pub-8393457688147659/5682400578\"")
            buildConfigField("String", "ADMOB_NATIVE_SETTINGS", "\"ca-app-pub-8393457688147659/5682400578\"")
            buildConfigField("String", "ADMOB_NATIVE_ONBOARDING", "\"ca-app-pub-8393457688147659/5682400578\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
        viewBinding = true
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}


dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("io.coil-kt:coil-video:2.6.0")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.lifecycle:lifecycle-process:2.8.5")
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Production Google Play Services AdMob & Billing
    implementation("com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.6.0")
    implementation(libs.billing.ktx)
    implementation(libs.funsol.billing)
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation("com.google.firebase:firebase-config")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.1")

    // Firebase Google Analytics
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
}
configurations.configureEach {
    exclude(group = "com.google.android.gms", module = "play-services-ads")
    exclude(group = "com.google.android.gms", module = "play-services-ads-lite")
}
