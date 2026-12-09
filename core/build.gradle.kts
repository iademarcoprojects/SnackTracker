import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin logic with no Android dependencies, so it can be unit-tested fast
// on any machine: day rollover, cell colors, graph label spacing, sample data.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
