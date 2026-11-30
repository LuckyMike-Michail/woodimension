import com.android.build.api.artifact.SingleArtifact
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.baselineprofile)
}

/** App version shown to users; also used in the APK file names (Woodimension-<version>.apk). */
val appVersionName = "0.3.3"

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

android {
    namespace = "com.woodimension.app"
    compileSdk = 37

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
        versionCode = 14
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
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

    // Installs the baseline profile on phones that sideload the APK (e.g. from GitHub).
    implementation(libs.androidx.profileinstaller)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)

    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
