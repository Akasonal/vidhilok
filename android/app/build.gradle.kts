import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// Release signing key: kept outside the repo (see keystore.properties, gitignored).
// Without that file, release builds are left unsigned and debug builds are unaffected.
val keystoreProps = Properties().also { props ->
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { props.load(it) }
}

android {
    namespace = "com.vidhilok.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.vidhilok.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 17
        versionName = "0.14.0"
        buildConfigField("String", "API_BASE_URL", "\"https://vidhilok-api.vidhilok-server.workers.dev\"")
        // Where the app looks for its own updates (public GitHub releases, tag vX.Y.Z with one .apk).
        buildConfigField("String", "RELEASES_REPO", "\"Akasonal/vidhilok\"")
    }

    androidResources {
        // Builds the per-app language list (Maithili, Hindi, English) from our string folders.
        generateLocaleConfig = true
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // A fast build for trying updates on the phone: signed like release, but without R8 and
        // resource shrinking (a bigger APK, built in a few minutes). The full release is for final deployment.
        create("quick") {
            initWith(getByName("release"))
            isMinifyEnabled = false
            isShrinkResources = false
            matchingFallbacks += listOf("release")
        }
    }

    lint {
        // Lint's release checks took most of a quick build's time (6 of 7 minutes when little had changed).
        // assembleQuick leaves them out; assembleRelease still runs them. By hand: gradlew :app:lintVitalRelease
        checkReleaseBuilds = gradle.startParameter.taskNames.none { it.endsWith("assembleQuick") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:network"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:home"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)

    debugImplementation(libs.compose.ui.tooling)
}
