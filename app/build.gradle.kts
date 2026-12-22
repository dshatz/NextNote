import com.github.triplet.gradle.androidpublisher.ReleaseStatus
import com.github.triplet.gradle.androidpublisher.ResolutionStrategy

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.kt)
    alias(libs.plugins.play.publisher)
}

android {
    namespace = "com.dshatz.nextnote"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.dshatz.nextnote"
        minSdk = 24
        targetSdk = 37
        versionCode = 1 // bumped automatically on publish, see play { resolutionStrategy }
        versionName = providers.environmentVariable("VERSION_NAME").orNull ?: "1.0"
    }

    signingConfigs {
        val keystorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.runtime)
}

// Gradle Play Publisher. Credentials come from the ANDROID_PUBLISHER_CREDENTIALS env var
// (service account JSON contents). Listing lives in src/main/play.
play {
    track.set("internal")
    defaultToAppBundles.set(true)
    // With credentials: auto-pick a versionCode above what is already on Play, so uploads never
    // conflict. Without them (local builds) skip it, because AUTO queries Play on every release build.
    resolutionStrategy.set(
        providers.environmentVariable("ANDROID_PUBLISHER_CREDENTIALS")
            .map { ResolutionStrategy.AUTO }
            .orElse(ResolutionStrategy.FAIL)
    )
    // Use -PplayReleaseStatus=DRAFT while the app has never been published.
    releaseStatus.set(
        providers.gradleProperty("playReleaseStatus")
            .map { ReleaseStatus.valueOf(it.uppercase()) }
            .orElse(ReleaseStatus.COMPLETED)
    )
}
