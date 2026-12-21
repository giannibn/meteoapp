plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.meteo.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.meteo.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 11
        versionName = "3.5"
    }

    // Chiave di firma fissa (inclusa nel progetto): gli aggiornamenti si installano
    // sopra la versione precedente senza disinstallare. Uso personale.
    signingConfigs {
        create("meteo") {
            storeFile = file("meteoapp.keystore")
            storePassword = "meteoapp123"
            keyAlias = "meteoapp"
            keyPassword = "meteoapp123"
        }
    }
    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("meteo")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("meteo")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

// Tutte le librerie sono open source (Apache License 2.0).
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    // Rete
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
