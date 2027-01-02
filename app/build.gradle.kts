import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// A v0.2.0 tag builds version 0.2.0. Every other build is "build <run number>".
val releaseTag = System.getenv("GITHUB_REF_NAME")
    ?.takeIf { System.getenv("GITHUB_REF_TYPE") == "tag" && it.startsWith("v") }

android {
    namespace = "com.thangkieu.purrse"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.thangkieu.purrse"
        minSdk = 28
        targetSdk = 36
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = releaseTag?.removePrefix("v") ?: "build $versionCode"
    }

    // On GitHub the release APK and bundle are signed with the Purrse key, read from the environment.
    // Elsewhere, with no key set, they fall back to the debug key.
    val keyFile = System.getenv("PURRSE_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (keyFile != null) create("purrse") {
            storeFile = keyFile
            storePassword = System.getenv("PURRSE_KEYSTORE_PASSWORD")
            keyAlias = "purrse"
            keyPassword = System.getenv("PURRSE_KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("purrse") ?: signingConfigs.getByName("debug")
            isDebuggable = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.work.runtime)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.purr.covers)
    implementation(libs.purr.drive)

    testImplementation(libs.junit)
}

// Prints which Material 3 version was picked, so the build log says which Expressive APIs are in.
tasks.register("printMaterial3") {
    val cfg = configurations.named("releaseRuntimeClasspath")
    doLast {
        cfg.get().resolvedConfiguration.resolvedArtifacts
            .filter { it.moduleVersion.id.group == "androidx.compose.material3" }
            .forEach { println("Material 3: ${it.moduleVersion.id}") }
    }
}
