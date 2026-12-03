plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.cctv.rebag"
    compileSdk = 36

    defaultConfig {
        applicationId = "id.cctv.rebag"
        minSdk = 24
        targetSdk = 34
        versionCode = 10
        versionName = "10.0"
        // Mendukung vector drawable untuk launcher icon
        vectorDrawables.useSupportLibrary = true
    }

    // OTA hanya bisa mengganti aplikasi yang ditandatangani dengan kunci yang SAMA.
    // Aplikasi yang terpasang memakai debug key; memakai kunci lain menyebabkan
    // INSTALL_FAILED_UPDATE_INCOMPATIBLE. Jadi release memakai debug key yang sama.
    val otaKeystore = rootProject.file(
        System.getProperty("user.home") + "/.android/debug.keystore"
    )

    signingConfigs {
        create("release") {
            storeFile = otaKeystore
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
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
    implementation("androidx.core:core-ktx:1.13.1")
    testImplementation("junit:junit:4.13.2")

    implementation("com.google.android.gms:play-services-auth:21.6.0")
    implementation("com.google.api-client:google-api-client-android:2.8.0")
    implementation("com.google.http-client:google-http-client-android:1.47.0")
    implementation("com.google.apis:google-api-services-sheets:v4-rev20250603-2.0.0")
}
