import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing is intentionally not stored in the repository. Put the
// keystore outside the checkout and provide these values through environment
// variables or the git-ignored local.properties.
val signingProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingValue(name: String): String? =
    System.getenv(name) ?: signingProperties.getProperty(name)

val releaseStoreFile = signingValue("W2IN_RELEASE_STORE_FILE")
val releaseStorePassword = signingValue("W2IN_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = signingValue("W2IN_RELEASE_KEY_ALIAS")
val releaseKeyPassword = signingValue("W2IN_RELEASE_KEY_PASSWORD")
val releaseSigningReady = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

if (!releaseSigningReady) {
    logger.warn("W2IN release signing is not configured; :app:assembleRelease will be unsigned.")
}

android {
    namespace = "dev.w2in.reference"
    compileSdk = 34

    defaultConfig {
        applicationId = "dev.w2in.reference"
        minSdk = 28
        targetSdk = 34
        versionCode = 11
        versionName = "0.1.0-beta.9"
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

    signingConfigs {
        create("release") {
            if (releaseSigningReady) {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            if (releaseSigningReady) {
                signingConfig = signingConfigs.getByName("release")
            }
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
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("net.i2p.crypto:eddsa:0.3.0")
}
