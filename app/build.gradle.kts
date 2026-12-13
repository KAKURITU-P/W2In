plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.w2in.reference"
    compileSdk = 34

    defaultConfig {
        applicationId = "dev.w2in.reference"
        minSdk = 28
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0-beta.1"
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            // The reference APK is signed with the debug key until a release key is approved.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    packaging {
        resources.excludes += setOf("META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.kotlin_module")
    }

    // The JS SDK has a single source of truth under sdk/; it is served by the runtime
    // at /__w2in/sdk.js and is never part of a package.
    sourceSets.getByName("main").assets.srcDir(rootProject.file("sdk"))
}

dependencies {
    implementation(project(":runtime-core"))
    implementation(project(":transport-legacy"))
}
