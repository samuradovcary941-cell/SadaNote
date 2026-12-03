import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}

// Release signing. Secrets (SADA_KEYSTORE_FILE + passwords) win when set; otherwise the
// repository key in signing/ is used, so every APK has the same signature and installs as an
// update over the previous one.
val secretKeystore = System.getenv("SADA_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
val repoKeystore = rootProject.file("signing/sada-note.jks").takeIf { it.exists() }

android {
    namespace = "com.sada.note"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.sada.note"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 11
        versionName = "1.6.0"
    }

    signingConfigs {
        if (secretKeystore != null) {
            create("release") {
                storeFile = secretKeystore
                storePassword = System.getenv("SADA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SADA_KEY_ALIAS")
                keyPassword = System.getenv("SADA_KEY_PASSWORD")
            }
        } else if (repoKeystore != null) {
            create("release") {
                storeFile = repoKeystore
                storePassword = "sadanote"
                keyAlias = "sada"
                keyPassword = "sadanote"
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget = JvmTarget.fromTarget("17")
        }
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // FunPay module
    implementation(libs.okhttp)
    implementation(libs.jsoup)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.security.crypto)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
