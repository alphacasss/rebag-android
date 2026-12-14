plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

import java.io.FileInputStream
import java.util.Properties

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties()
keystoreProps.load(FileInputStream(keystorePropsFile))

android {
    namespace = "id.cctv.rebag"
    compileSdk = 36

    defaultConfig {
        applicationId = "id.cctv.rebag"
        minSdk = 24
        targetSdk = 34
        versionCode = 38
        versionName = "38.0"
        // Mendukung vector drawable untuk launcher icon
        vectorDrawables.useSupportLibrary = true
    }

    // Release memakai private keystore (lihat keystore.properties, gitignored).
    // Jangan hilangkan keystore.properties / keystore/release.keystore —
    // tanpa kunci ini update OTA berikutnya tidak bisa ditandatangani.
    signingConfigs {
        create("release") {
            storeFile = rootProject.file(
                keystoreProps.getProperty("storeFile") ?: "keystore/release.keystore"
            )
            storePassword = keystoreProps.getProperty("storePassword") ?: ""
            keyAlias = keystoreProps.getProperty("keyAlias") ?: "release"
            keyPassword = keystoreProps.getProperty("keyPassword") ?: ""
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        // Universal APK: semua ABI (auto-included by default)
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/INDEX.LIST"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE"
            excludes += "/META-INF/LICENSE.txt"
            excludes += "/META-INF/NOTICE"
            excludes += "/META-INF/NOTICE.txt"
        }
    }

    applicationVariants.all {
        val versi = versionName ?: "1.0"
        outputs.all {
            (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl)
                .outputFileName = "RebagHarian-v$versi.apk"
        }
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.core:core-ktx:1.13.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")

    implementation("com.google.android.gms:play-services-auth:21.6.0")
    implementation("com.google.api-client:google-api-client-android:2.8.0")
    implementation("com.google.http-client:google-http-client-android:1.47.0")
    implementation("com.google.apis:google-api-services-sheets:v4-rev20250603-2.0.0")
}
