import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Release signing reads the keystore location and credentials from a local,
// never-committed `app/keystore.properties` (format: app/keystore.properties.example).
// When it is absent (fresh checkout, unit-test runs) the release build type falls
// back to the debug key so the project still configures and assembles.
val keystorePropertiesFile = file("keystore.properties")
val releaseSigningProps: Properties? = if (keystorePropertiesFile.exists()) {
    Properties().apply { keystorePropertiesFile.inputStream().use { load(it) } }
} else {
    null
}

android {
    namespace = "eu.monniot.sudoku"
    compileSdk {
        version = release(37)
    }
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "eu.monniot.sudoku"
        minSdk = 36
        targetSdk = 36
        versionName = rootProject.extra["appVersion"] as String
        // Derived from versionName (buildSrc/src/main/kotlin/VersionCode.kt) so it
        // increases with every release, which in-place APK updates require.
        versionCode = versionCodeFor(versionName!!)
    }

    signingConfigs {
        // Only registered when keystore.properties is present, so a missing file
        // never breaks configuration.
        if (releaseSigningProps != null) {
            create("release") {
                fun prop(key: String) = releaseSigningProps.getProperty(key)
                    ?: error("keystore.properties is missing required key '$key'")
                storeFile = file(prop("storeFile"))
                storePassword = prop("storePassword")
                keyAlias = prop("keyAlias")
                keyPassword = prop("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = if (releaseSigningProps != null) {
                signingConfigs.getByName("release")
            } else {
                logger.warn(
                    "app/keystore.properties not found — release build will be signed " +
                        "with the DEBUG key. Do not distribute this APK."
                )
                signingConfigs.getByName("debug")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests {
            // Robolectric needs the merged resources and manifest to start MainActivity.
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

// Robolectric's Android 16 (SDK 36) sandbox only runs on Java 21 or newer.
tasks.withType<Test>().configureEach {
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
