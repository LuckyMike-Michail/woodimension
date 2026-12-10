import com.android.build.api.artifact.SingleArtifact
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.baselineprofile)
}

/** App version shown to users; also used in the APK file names (Woodimension-<version>.apk). */
val appVersionName = "1.6.0"

// ---- Release signing ----------------------------------------------------------------------
// Read from keystore.properties in the project root (git-ignored). Any value that's missing
// there, or the whole file, falls back to an environment variable:
//   WOODIMENSION_STORE_FILE, WOODIMENSION_STORE_PASSWORD, WOODIMENSION_KEY_ALIAS, WOODIMENSION_KEY_PASSWORD
// Without all four, any build that would package a release APK stops with an error (it never
// produces an unsigned release).
val keystoreProperties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("keystore.properties"))
        .asText.orNull?.let { load(it.reader()) }
}

fun signingValue(property: String, environmentVariable: String): String? =
    keystoreProperties.getProperty(property)?.trim()?.takeIf { it.isNotEmpty() }
        ?: providers.environmentVariable(environmentVariable).orNull?.trim()?.takeIf { it.isNotEmpty() }

val releaseStoreFile = signingValue("storeFile", "WOODIMENSION_STORE_FILE")
val releaseStorePassword = signingValue("storePassword", "WOODIMENSION_STORE_PASSWORD")
val releaseKeyAlias = signingValue("keyAlias", "WOODIMENSION_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "WOODIMENSION_KEY_PASSWORD")
val hasReleaseSigning = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).all { it != null }
if (!hasReleaseSigning) {
    logger.warn("Woodimension: release signing is not configured; any build that packages a release APK will stop.")
    // Checks the tasks that will actually run, not just the command typed, so `assemble` or
    // `build` can't quietly produce an unsigned release either. Packaging tasks are named
    // package<Variant>, and every release variant's name ends in "Release" (release,
    // nonMinifiedRelease, benchmarkRelease).
    gradle.taskGraph.whenReady {
        val releasePackaging = allTasks.filter { task ->
            task.project == project && task.name.startsWith("package") && task.name.endsWith("Release")
        }
        if (releasePackaging.isNotEmpty()) {
            throw GradleException(
                "Woodimension release signing is required (for ${releasePackaging.joinToString { it.name }}). " +
                    "Configure keystore.properties or the WOODIMENSION_* variables before building a release.",
            )
        }
    }
}

// ---- The real Firebase project (release builds) ------------------------------------------
val firebaseProperties = Properties().apply {
    providers.fileContents(layout.projectDirectory.file("firebase.properties"))
        .asText.orNull?.let { load(it.reader()) }
}
fun firebaseValue(key: String): String = firebaseProperties.getProperty(key)?.trim().orEmpty()

android {
    namespace = "com.woodimension.app"
    compileSdk = 37
    // The photo-check model is memory-mapped from the APK, so it must be stored uncompressed.
    androidResources { noCompress += "tflite" }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "com.woodimension.app"
        minSdk = 26
        targetSdk = 36
        // Raise versionCode by 1 for every APK you publish, or phones won't install it as an update.
        versionCode = 41
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Woodimension's real Firebase project, for RELEASE builds only (debug always uses the local emulators).
        // Public identifiers, not secrets, but kept out of the public repository: app/firebase.properties is git-ignored.
        // Blank means "no online service": release then behaves exactly as before.
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${firebaseValue("projectId")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${firebaseValue("appId")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${firebaseValue("apiKey")}\"")
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            // R8 optimises and shrinks the code. Compose runs noticeably faster with it (fewer
            // slow frames on tab switches and scrolling), and the APK gets smaller.
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
        // Release-optimised build WITH the demonstration codes, for testing on a phone
        // (smooth like release, but registration still works). Signed with the debug key and
        // installs alongside the others as "com.woodimension.app.demo". Never publish it.
        create("demo") {
            initWith(getByName("release"))
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    // Demonstration codes are compiled into debug and demo builds only, never release. The
    // baseline profile plugin adds "nonMinified…" and "benchmark…" copies of the demo and
    // release build types; they get the same code as the build type they copy.
    // Room's migration tests read the exported schemas.
    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")
    sourceSets.configureEach {
        when (name) {
            "debug", "demo", "nonMinifiedDemo", "benchmarkDemo" -> kotlin.srcDir("src/demoData/java")
            "nonMinifiedRelease", "benchmarkRelease" -> kotlin.srcDir("src/release/java")
        }
        // Firebase (the online backend) is compiled into DEBUG builds (local emulators) and RELEASE builds
        // (the real project, only if app/firebase.properties is filled in). DEMO builds get a stub with no Firebase
        // code at all, so a demo build can never reach real customer data. See docs/BACKEND_ARCHITECTURE.md.
        when (name) {
            // Online code: debug (local emulators) and release (the real project, once configured).
            "debug", "release", "nonMinifiedRelease", "benchmarkRelease" -> kotlin.srcDir("src/cloud/java")
            // Demo builds contain no Firebase at all.
            "demo", "nonMinifiedDemo", "benchmarkDemo" -> kotlin.srcDir("src/noCloud/java")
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

    // The AR renderer's native code: compressed inside the APK (Android unpacks it once, at install), and only for
    // phones (64- and 32-bit ARM) and today's 64-bit emulators. The old 32-bit x86 emulator type is left out.
    defaultConfig {
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }
    packaging {
        jniLibs { useLegacyPackaging = true }
    }
}

// After assembleRelease / assembleDemo, put a copy of the APK named for sharing in
// app/build/outputs/woodimension/: Woodimension-0.1.3.apk (release) and Woodimension-0.1.3-demo.apk (demo).
androidComponents {
    onVariants { variant ->
        val suffix = when (variant.buildType) {
            "release" -> ""
            "demo" -> "-demo"
            else -> return@onVariants
        }
        val variantName = variant.name.replaceFirstChar { it.uppercase() }
        val apkName = "Woodimension-$appVersionName$suffix.apk"
        val copyApk = tasks.register<Copy>("copy${variantName}NamedApk") {
            description = "Copies the $variantName APK as $apkName."
            from(variant.artifacts.get(SingleArtifact.APK)) { include("*.apk") }
            into(layout.buildDirectory.dir("outputs/woodimension"))
            rename { apkName }
        }
        tasks.matching { it.name == "assemble$variantName" }.configureEach { finalizedBy(copyApk) }
    }
}

kotlin {
    compilerOptions {
        // Material 3 Expressive pieces (loading indicators) and a few layout/animation
        // APIs are still marked experimental. Opting in here keeps screens tidy.
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "androidx.compose.animation.ExperimentalAnimationApi",
        )
    }
}

// Baseline profile: recorded by :baselineprofile driving the DEMO app (its own package and
// sample data, never the real app) with `./gradlew :app:generateDemoBaselineProfile`. The
// result is merged into src/main, so every build (release included) ships it.
baselineProfile {
    mergeIntoMain = true
    // Only record when asked, not on every build.
    automaticGenerationDuringBuild = false
    // Recorded on the demo variant only; mergeIntoMain makes release ship the same profile.
    variants {
        create("demo") {
            from(project(":baselineprofile"))
        }
    }
}

ksp {
    arg("room.generateKotlin", "true")
    // Exported database schemas (one JSON file per version). Commit this folder.
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Room's migration test helper reads schemas with kotlinx.serialization 1.8; another test library
// pins 1.7.3, which crashes it. Align the versions for device tests only; the app is unaffected.
configurations.matching { it.name.contains("AndroidTest") }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlinx" && requested.name.startsWith("kotlinx-serialization")) useVersion("1.8.1")
    }
}

dependencies {
    implementation(libs.zxing.core)
    implementation(libs.litert)
    // Woodimension for Wear OS: pairing and sending the watch its copy over Wear OS's own phone–watch link.
    implementation(libs.play.services.wearable)
    // AR 1: see your design in your room, at real size (camera only while that screen is open; nothing leaves the phone).
    implementation(libs.sceneview.ar)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.window)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.graphics.shapes)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    // The online backend's shared rules and names, and (debug builds only) the Firebase SDKs.
    implementation(project(":shared"))
    implementation(project(":designkit"))
    // Firebase goes to debug and release builds only (not `implementation`): demo builds must not contain it. The
    // baseline-profile build types add their configurations later, so these are declared as they appear.

    // Installs the baseline profile on phones that sideload the APK (e.g. from GitHub).
    implementation(libs.androidx.profileinstaller)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)

    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

val cloudConfigurations = setOf("debugImplementation", "releaseImplementation", "nonMinifiedReleaseImplementation", "benchmarkReleaseImplementation")
configurations.configureEach {
    val configuration = name
    if (configuration in cloudConfigurations) {
        project.dependencies.add(configuration, project.dependencies.platform(libs.firebase.bom.get()))
        project.dependencies.addProvider(configuration, libs.firebase.auth)
        project.dependencies.addProvider(configuration, libs.firebase.firestore)
        project.dependencies.addProvider(configuration, libs.firebase.functions)
        project.dependencies.addProvider(configuration, libs.firebase.messaging)
    }
}
