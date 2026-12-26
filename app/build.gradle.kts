plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services") // Firebase plugin
}

android {
    namespace = "com.pamage.gunpaperscissors"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pamage.gunpaperscissors"
        minSdk = 25
        targetSdk = 36
        versionCode = 9
        versionName = "1.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["adMobApplicationId"] =
            "ca-app-pub-3940256099942544~3347511713"
    }

    val admobDisabled = providers.environmentVariable("ADMOB_DISABLED")
        .orNull
        ?.toBooleanStrictOrNull()
        ?: false

    buildTypes {
        debug {
            buildConfigField("boolean", "DEBUG_TOOLS", "true")
            buildConfigField("boolean", "ADMOB_DISABLED", admobDisabled.toString())
            buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "BRAND_NAME", "\"Sonapyx\"")
        }
        release {
            isMinifyEnabled = false
            manifestPlaceholders["adMobApplicationId"] =
                "ca-app-pub-4608921511445440~1779251290"
            buildConfigField("boolean", "DEBUG_TOOLS", "false")
            buildConfigField("boolean", "ADMOB_DISABLED", admobDisabled.toString())
            buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-4608921511445440/6209450893\"")
            buildConfigField("String", "BRAND_NAME", "\"Pamage\"")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        create("qa") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            manifestPlaceholders["adMobApplicationId"] =
                "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("boolean", "DEBUG_TOOLS", "true")
            buildConfigField("boolean", "ADMOB_DISABLED", admobDisabled.toString())
            buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "BRAND_NAME", "\"Sonapyx\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

// Firebase Firestore (BoM)
implementation(platform("com.google.firebase:firebase-bom:32.2.0"))
implementation("com.google.firebase:firebase-firestore-ktx")
implementation("com.google.firebase:firebase-messaging")

implementation(libs.core)
implementation(libs.zxing.android.embedded)
implementation(libs.androidx.camera.core)
implementation(libs.androidx.camera.camera2)
implementation(libs.androidx.camera.lifecycle)
implementation(libs.androidx.camera.view)
implementation(libs.barcode.scanning)
implementation("com.google.android.gms:play-services-ads:24.7.0")

testImplementation(libs.junit)
androidTestImplementation(libs.androidx.junit)
androidTestImplementation(libs.androidx.espresso.core)
androidTestImplementation(platform(libs.androidx.compose.bom))
androidTestImplementation(libs.androidx.compose.ui.test.junit4)
debugImplementation(libs.androidx.compose.ui.tooling)
debugImplementation(libs.androidx.compose.ui.test.manifest)
}