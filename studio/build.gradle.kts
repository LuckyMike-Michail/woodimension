import java.util.Properties

// Woodimension Studio: the owner's private administration app. Separate application id,
// icon, name and signing key from the customer app. Staff powers are never decided here:
// the backend's rules and Cloud Functions check every action (docs/BACKEND_ARCHITECTURE.md).
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// ---- Release signing ----------------------------------------------------------------------
// Read from studio/keystore.properties (git-ignored), or the WOODIMENSION_STUDIO_* variables.
val keystoreProperties = Properties().apply {
    providers.fileContents(layout.projectDirectory.file("keystore.properties"))
        .asText.orNull?.let { load(it.reader()) }
}
fun signingValue(key: String, env: String): String? =
    keystoreProperties.getProperty(key)?.takeIf { it.isNotBlank() } ?: System.getenv(env)?.takeIf { it.isNotBlank() }
val studioStoreFile = signingValue("storeFile", "WOODIMENSION_STUDIO_STORE_FILE")
val studioStorePassword = signingValue("storePassword", "WOODIMENSION_STUDIO_STORE_PASSWORD")
val studioKeyAlias = signingValue("keyAlias", "WOODIMENSION_STUDIO_KEY_ALIAS")
val studioKeyPassword = signingValue("keyPassword", "WOODIMENSION_STUDIO_KEY_PASSWORD")
val hasStudioSigning = listOf(studioStoreFile, studioStorePassword, studioKeyAlias, studioKeyPassword).all { it != null }
if (!hasStudioSigning) {
    logger.warn("Woodimension Studio: release signing is not configured; any build that packages a release APK will stop.")
    gradle.taskGraph.whenReady {
        val packaging = allTasks.filter { it.project == project && it.name.startsWith("package") && it.name.endsWith("Release") }
        if (packaging.isNotEmpty()) throw GradleException("Studio release signing is required (for ${packaging.joinToString { it.name }}).")
    }
}

// ---- The real Firebase project (release builds) ------------------------------------------
// Read from studio/firebase.properties (git-ignored). Missing or blank: the release build says "no
// backend is set up" and does not start Firebase at all.
val firebaseProperties = Properties().apply {
    providers.fileContents(layout.projectDirectory.file("firebase.properties"))
        .asText.orNull?.let { load(it.reader()) }
}
fun firebaseValue(key: String): String = firebaseProperties.getProperty(key)?.trim().orEmpty()

// Where the debug build's Firebase Emulator Suite is, as seen from the device. The Android
// emulator reaches the PC as 10.0.2.2; for a real phone run `adb reverse` for the emulator ports
// and pass -Pwoodimension.emulatorHost=127.0.0.1.
val emulatorHost = (findProperty("woodimension.emulatorHost") as String?) ?: "10.0.2.2"

android {
    namespace = "com.woodimension.studio"
    compileSdk = 37

    signingConfigs {
        if (hasStudioSigning) {
            create("release") {
                storeFile = file(studioStoreFile!!)
                storePassword = studioStorePassword
                keyAlias = studioKeyAlias
                keyPassword = studioKeyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "com.woodimension.studio"
        minSdk = 26
        targetSdk = 36
        // Studio has its own version line, separate from the customer app's. Not for release yet.
        versionCode = 23
        versionName = "0.10.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "EMULATOR_HOST", "\"$emulatorHost\"")
        // The owner's Google sign-in client id (public, not a secret). Blank until a Firebase
        // project exists; while blank, Google sign-in is hidden.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${firebaseValue("googleWebClientId")}\"")
        // Real Firebase project settings (public identifiers, not secrets). Blank until the owner
        // approves creating the project; while blank, release builds say the backend isn't set up.
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${firebaseValue("projectId")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${firebaseValue("appId")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${firebaseValue("apiKey")}\"")
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // Debug builds talk to the local emulators only.
            buildConfigField("boolean", "USE_EMULATOR", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("boolean", "USE_EMULATOR", "false")
            if (hasStudioSigning) signingConfig = signingConfigs.getByName("release")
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

dependencies {
    implementation(project(":shared"))
    // The design itself (shared with the customer app): for the engraving files.
    implementation(project(":designkit"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    // Organic Material 3 Expressive shapes (the customer app uses the same library).
    implementation(libs.androidx.graphics.shapes)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.functions)
    implementation(libs.firebase.storage)
    // App Check for staff calls (Phase 5). The debug provider: Studio is sideloaded, so Play Integrity can't vouch for it;
    // the owner registers this phone's secret once in the Firebase console instead (Settings > Security shows it).
    implementation(libs.firebase.appcheck.debug)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    // Scanning a customer's pickup QR code (Handovers). The scanner runs inside Google Play services, so Studio never
    // gets the camera or a picture: only the decoded text.
    implementation(libs.play.services.code.scanner)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
