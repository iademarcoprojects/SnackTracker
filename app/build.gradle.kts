import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Every GitHub Actions run gets a higher run number, so every build installs
// over the previous one. Local builds fall back to 1.
val runNumber: Int = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

// The release signing key. It is committed on purpose (see README) and must
// NEVER be regenerated or replaced: a different key makes Android refuse to
// update the installed app, and the only way out is uninstalling, which
// deletes all logged data.
val releaseKeystore = rootProject.file("keystore/release.jks")

android {
    namespace = "com.foodtracker"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.foodtracker"
        minSdk = 29
        targetSdk = 36
        versionCode = runNumber
        versionName = "0.1.$runNumber"
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystore
            storePassword = "foodtracker-store"
            keyAlias = "foodtracker"
            keyPassword = "foodtracker-store"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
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

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// Fail loudly, before anything is built, instead of ever producing an APK
// signed with some other key.
gradle.taskGraph.whenReady {
    val wantsRelease = allTasks.any { it.project == project && it.name.contains("Release") }
    if (wantsRelease && !releaseKeystore.exists()) {
        throw GradleException(
            "keystore/release.jks is missing. Restore it from the repository history or from " +
                "the owner's Google Drive copy. Do NOT generate a new key: Android would refuse " +
                "to update the installed app, and uninstalling deletes all logged data."
        )
    }
}

dependencies {
    implementation(project(":core"))

    val composeBom = platform("androidx.compose:compose-bom:2025.06.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    val lifecycle = "2.8.7"
    implementation("androidx.lifecycle:lifecycle-runtime-compose:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycle")

    val room = "2.7.1"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    implementation("androidx.datastore:datastore-preferences:1.1.4")

    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    testImplementation("junit:junit:4.13.2")
}
