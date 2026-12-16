plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

val isJitPack = System.getenv("JITPACK") == "true"

group = if (isJitPack) {
    System.getenv("GROUP") ?: "com.github.and2long"
} else {
    "tech.and2long.productpulse"
}
version = if (isJitPack) {
    System.getenv("VERSION") ?: "1.1.0"
} else {
    "1.1.0"
}

android {
    namespace = "tech.and2long.productpulse.sdk"
    compileSdk = 35
    defaultConfig { minSdk = 23 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    publishing { singleVariant("release") { withSourcesJar() } }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

afterEvaluate {
    publishing {
        publications {
            register<MavenPublication>("release") {
                from(components["release"])
                groupId = project.group.toString()
                artifactId = if (isJitPack) "productpulse-android-sdk" else "productpulse-sdk"
                version = project.version.toString()
            }
        }
    }
}
