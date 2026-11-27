// Records Woodimension's baseline profile: which code to compile ahead of time so the first
// frames of each screen are fast. It drives the DEMO app (com.woodimension.app.demo) on a
// connected phone through real journeys. Run: ./gradlew :app:generateDemoBaselineProfile
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.woodimension.baselineprofile"
    compileSdk = 37

    defaultConfig {
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // The app the recorder drives: always the demo app.
        testInstrumentationRunnerArguments["targetAppId"] = "com.woodimension.app.demo"
    }

    targetProjectPath = ":app"

    // Matches the app's demo build type, so the profile can be recorded on the demo app
    // (com.woodimension.app.demo). Never record against release: that would install over
    // the real Woodimension app on the phone.
    buildTypes {
        create("demo") {
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

baselineProfile {
    useConnectedDevices = true
}

// Safety: only the recorder's demo variants exist. Release and debug variants are switched off,
// so recording can never install anything over the real Woodimension app (or the debug app).
androidComponents {
    beforeVariants { variant ->
        if (variant.buildType?.contains("demo", ignoreCase = true) != true) variant.enable = false
    }
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
