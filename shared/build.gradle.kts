// Plain Kotlin shared by Woodimension, Woodimension Studio and (as a contract) Woodimension Web:
// the order status rules, staff access check, backend collection names, cloud configuration and
// the NFC passport tag format. The tag writer (nfc/) is the one piece of Android code here.
// Apart from that, no Android or Firebase types in here, so the rest is unit tested on the JVM.
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.woodimension.shared"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    // The app's demo build type has its own name; fall back to this module's release code.
    buildTypes {
        create("demo") {
            matchingFallbacks += listOf("release")
        }
    }

    // Tests read the backend's order status spec, so Kotlin and the Cloud Functions can't drift apart.
    sourceSets.getByName("test").resources.srcDir(rootProject.file("backend/spec"))

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
