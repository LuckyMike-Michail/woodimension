// The design itself, shared by Woodimension and Woodimension Studio: what a Creative Studio design is (shapes,
// wood, text, fonts, sizes), where everything sits on the piece, and its outlines. The customer app draws its live
// preview from this; Studio makes the engraving files (an SVG for the laser and a PDF job sheet) from the very
// same geometry, so what's engraved is exactly what the customer designed.
//
// The files keep the customer app's package names (com.woodimension.app...), so moving them here changed no code.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.woodimension.designkit"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        create("demo") {
            matchingFallbacks += listOf("release")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.ui.graphics)
    api(libs.androidx.graphics.shapes)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    // Only for WebDesignDataGenerator (writes the website's copy of the design geometry; run on the emulator).
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    // Only for WebShapesGenerator (exports Material 3 Expressive's 35 shapes as SVG paths for the website).
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.material3)
}
