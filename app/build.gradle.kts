plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.iicebearz.pointerstudio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.iicebearz.pointerstudio"
        minSdk = 27
        targetSdk = 35
        versionCode = 100
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true; buildConfig = true }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Tanda tangan rilis: isi lewat env di CI (lihat .github/workflows/build.yml). Tanpa itu APK rilis tidak bertanda.
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.appcompat) // locale per-app (AppCompatDelegate.setApplicationLocales) di API 27–35
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.coroutines.android)
    compileOnly(libs.libxposed.api) // API modern 102; disediakan framework saat runtime

    androidTestImplementation(libs.test.ext)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.junit)
    androidTestImplementation("androidx.test:core:1.6.1")
}

// Core Rust -> jniLibs. Butuh: rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android; cargo install cargo-ndk.
// Lewati dengan -PskipRust bila .so sudah ada.
val cargoNdk = tasks.register<Exec>("cargoNdk") {
    onlyIf { !project.hasProperty("skipRust") }
    workingDir = rootProject.file("core-rust")
    commandLine(
        "cargo", "ndk", "-t", "arm64-v8a", "-t", "armeabi-v7a", "-t", "x86_64",
        "-o", file("src/main/jniLibs").absolutePath, "build", "--release"
    )
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(cargoNdk) }
