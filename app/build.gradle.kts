plugins {
    id("com.android.application")
}

// Signing for release builds: env variables or gradle.properties (no secrets in the repo).
//   SALAWAT_KEYSTORE, SALAWAT_KEYSTORE_PASSWORD, SALAWAT_KEY_ALIAS (default salawat), SALAWAT_KEY_PASSWORD (default = keystore password)
fun prop(name: String): String? = System.getenv(name) ?: (project.findProperty(name) as String?)
val ksPath = prop("SALAWAT_KEYSTORE")

android {
    namespace = "com.salawat.reminder"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.salawat.reminder"
        minSdk = 26
        targetSdk = 34
        versionCode = 101
        versionName = "1.18"
    }
    signingConfigs {
        if (ksPath != null) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = prop("SALAWAT_KEYSTORE_PASSWORD")
                keyAlias = prop("SALAWAT_KEY_ALIAS") ?: "salawat"
                keyPassword = prop("SALAWAT_KEY_PASSWORD") ?: prop("SALAWAT_KEYSTORE_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles("proguard-rules.pro")
            if (ksPath != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    lint { abortOnError = false; checkReleaseBuilds = false }
    androidResources { noCompress += listOf("mp3", "ttf") }
}
