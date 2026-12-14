import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.lifexp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.lifexp"
        // 26 so java.time (LocalDate etc.) works without desugaring
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

// Poppins (OFL licence) is fetched once into res/font on the first build, so no font files need
// to be copied in by hand. After that it is skipped.
val downloadFonts by tasks.registering {
    val fontDir = layout.projectDirectory.dir("src/main/res/font").asFile
    val base = "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins"
    val files = mapOf(
        "poppins_regular.ttf" to "Poppins-Regular.ttf",
        "poppins_medium.ttf" to "Poppins-Medium.ttf",
        "poppins_bold.ttf" to "Poppins-Bold.ttf"
    )
    doLast {
        fontDir.mkdirs()
        files.forEach { (local, remote) ->
            val target = File(fontDir, local)
            if (!target.exists() || target.length() < 10_000L) {
                URI("$base/$remote").toURL().openStream().use { input ->
                    target.outputStream().use { out -> input.copyTo(out) }
                }
            }
        }
    }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(downloadFonts) }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Room (offline database)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
