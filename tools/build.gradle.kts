plugins {
    kotlin("jvm")
    application
}

group = "dev.w2in"
version = "0.1.0-beta.1"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":runtime-core"))
    implementation("org.json:json:20240303")
    implementation("net.i2p.crypto:eddsa:0.3.0")
}

application {
    mainClass.set("dev.w2in.tools.MainKt")
}

// Keep relative paths in the README and scripts anchored at the repository root,
// not at tools/.
tasks.withType<JavaExec>().configureEach {
    workingDir = rootProject.projectDir
}
