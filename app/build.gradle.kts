plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.zeidex.convert"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zeidex.convert"
        minSdk = 26
        targetSdk = 35
        // One source for the version: gradle.properties. BuildConfig.VERSION_NAME and
        // BuildConfig.VERSION_CODE are generated from these values, so the About row in
        // Settings, the update manifest check and the APK metadata cannot drift apart.
        versionCode = (project.findProperty("zeidex.versionCode") as String).toInt()
        versionName = project.findProperty("zeidex.versionName") as String

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            // No default password belongs in source control. A release build either receives
            // KEYSTORE_PATH/KEYSTORE_PASSWORD/KEY_ALIAS from the environment (CI secrets) or
            // it stays unsigned and the guard below refuses to package it.
            val keystorePath = System.getenv("KEYSTORE_PATH") ?: project.findProperty("KEYSTORE_PATH") as? String
            val keystorePassword = System.getenv("KEYSTORE_PASSWORD") ?: project.findProperty("KEYSTORE_PASSWORD") as? String
            val keyAlias = System.getenv("KEY_ALIAS") ?: project.findProperty("KEY_ALIAS") as? String ?: "zeidex"
            val keyPassword = System.getenv("KEY_PASSWORD") ?: project.findProperty("KEY_PASSWORD") as? String ?: keystorePassword

            val candidateFile = if (!keystorePath.isNullOrBlank()) {
                val f = File(keystorePath)
                when {
                    f.isAbsolute && f.exists() -> f
                    file(keystorePath).exists() -> file(keystorePath)
                    rootProject.file(keystorePath).exists() -> rootProject.file(keystorePath)
                    else -> null
                }
            } else {
                val defaultInApp = file("keystore/release.keystore")
                val defaultInRoot = rootProject.file("keystore/release.keystore")
                when {
                    defaultInApp.exists() -> defaultInApp
                    defaultInRoot.exists() -> defaultInRoot
                    else -> null
                }
            }

            if (candidateFile != null && !keystorePassword.isNullOrBlank()) {
                storeFile = candidateFile
                storePassword = keystorePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        release {
            val relConfig = signingConfigs.getByName("release")
            if (relConfig.storeFile?.exists() == true) {
                signingConfig = relConfig
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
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
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // A release must never be packaged unsigned: it cannot be installed, and one signed with a
    // fresh key cannot upgrade an existing install. Fail before the build spends minutes on it.
    tasks.whenTaskAdded {
        if (name == "assembleRelease" || name == "bundleRelease" || name == "packageRelease") {
            doFirst {
                val cfg = signingConfigs.getByName("release")
                check(cfg.storeFile?.exists() == true) {
                    "Refusing to package a release without the official keystore. Set " +
                        "KEYSTORE_PATH and KEYSTORE_PASSWORD (repository secrets); never commit one."
                }
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.zxing.core)
    implementation(libs.pdfbox.android)

    testImplementation(libs.junit)
    // Android's android.jar ships a stubbed org.json that throws "not mocked" in JVM tests.
    // The real implementation shadows it so manifest parsing is exercised, not skipped.
    testImplementation("org.json:json:20231013")

    debugImplementation(libs.androidx.ui.tooling)
}
