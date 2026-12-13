import com.android.build.api.artifact.SingleArtifact
import java.util.Properties

// Woodimension for Wear OS: a small, read-only companion. It shows orders, the collection and news that the phone
// app sends over Wear OS's own phone–watch link once the two are paired with a code. It has no internet access of
// its own and no backend. Same application id and signing key as the phone app (Wear OS only links apps that match).
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/** Watch app version, used in the APK file name (Woodimension-Watch-<version>.apk). */
val watchVersionName = "0.5.6"

// Same release key as the phone app (root keystore.properties or the WOODIMENSION_* variables).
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
    logger.warn("Woodimension Watch: release signing is not configured; any build that packages a release APK will stop.")
    gradle.taskGraph.whenReady {
        val packaging = allTasks.filter { it.project == project && it.name.startsWith("package") && it.name.endsWith("Release") }
        if (packaging.isNotEmpty()) throw GradleException("Woodimension release signing is required (for ${packaging.joinToString { it.name }}).")
    }
}

android {
    namespace = "com.woodimension.wear"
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
        // Must match the phone app's id (and each build type's suffix) for the phone–watch link.
        applicationId = "com.woodimension.app"
        // Wear OS 3 and later.
        minSdk = 30
        targetSdk = 36
        versionCode = 15
        versionName = watchVersionName
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
        // Pairs with the demo phone app (com.woodimension.app.demo), which is signed with the debug key too.
        create("demo") {
            initWith(getByName("release"))
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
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

// Named copies for sharing: wear/build/outputs/woodimension/Woodimension-Watch-0.1.0(-demo).apk
androidComponents {
    onVariants { variant ->
        val suffix = when (variant.buildType) {
            "release" -> ""
            "demo" -> "-demo"
            else -> return@onVariants
        }
        val variantName = variant.name.replaceFirstChar { it.uppercase() }
        val apkName = "Woodimension-Watch-$watchVersionName$suffix.apk"
        val copyApk = tasks.register<Copy>("copy${variantName}NamedApk") {
            from(variant.artifacts.get(SingleArtifact.APK)) { include("*.apk") }
            into(layout.buildDirectory.dir("outputs/woodimension"))
            rename { apkName }
        }
        tasks.matching { it.name == "assemble$variantName" }.configureEach { finalizedBy(copyApk) }
    }
}

dependencies {
    implementation(project(":shared"))
    // The design itself (shared with the phone app and Studio): the small engraving preview on an order.
    implementation(project(":designkit"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.navigation)
    implementation(libs.androidx.wear.tiles)
    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.material3)
    implementation(libs.androidx.wear.complications.source)
    implementation(libs.play.services.wearable)
    // "Open on phone": opens a Shop product or a design in the paired phone's Woodimension app.
    implementation(libs.androidx.wear.remote.interactions)
    // The pickup QR code, drawn on the watch (no camera, no internet).
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
