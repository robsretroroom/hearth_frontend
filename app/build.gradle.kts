plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// The Firelight kit, shared with Cauldron, Ember, Wildfire and Skewer: the submodule firelight_kit, at a fixed version
extra["firelightPackage"] = "app.hearth.home.ui.firelight"
apply(from = rootProject.file("firelight_kit/firelight.gradle"))

// The name of the update, shared by Hearth, Cauldron and Ember. It stays the same for 0.2.1, 0.2.2 and so on; 0.3 gets a new one.
// The build workflow reads it from this line for the release title.
val updateName = "Firelight"

/** Puts NOTICE.md, LICENSE, the other licences and CHANGELOG.md into the app: Licences and "What changed" always show the texts of this repository. */
abstract class CopyLicenceTexts : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val texts: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outDir: DirectoryProperty

    @TaskAction
    fun copyTexts() {
        val dir = outDir.get().asFile.resolve("licences")
        dir.deleteRecursively()
        dir.mkdirs()
        // a missing file stops the build: the app must not ship without its licence
        texts.files.forEach { it.copyTo(dir.resolve(it.name)) }
    }
}

androidComponents {
    onVariants { variant ->
        val task = tasks.register<CopyLicenceTexts>("copyLicenceTexts" + variant.name.replaceFirstChar { it.uppercase() }) {
            texts.from(rootProject.file("NOTICE.md"), rootProject.file("LICENSE"), rootProject.file("CHANGELOG.md"),
                rootProject.file("docs/FRAUNCES-OFL.txt"), rootProject.file("docs/licences/MPL-2.0.txt"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, CopyLicenceTexts::outDir)
    }
}

// The Firelight alpha: built with -Pfirelight=true (the workflow does that on the firelight-kit branch only). It is its own
// app, "Hearth Firelight alpha" 0.2.9.9 with the package app.hearth.home.firelight, so it installs beside the normal one, talks to the
// other Firelight alphas, and never updates itself from the normal releases.
val firelight = providers.gradleProperty("firelight").orNull == "true"

android {
    namespace = "app.hearth.home"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.hearth.home"
        minSdk = 31
        targetSdk = 35
        versionCode = (System.getenv("VERSION_CODE") ?: "60").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "0.3.0-rc33"
        if (firelight) {
            applicationIdSuffix = ".firelight"
            versionName = "0.2.9.9"
        }
        buildConfigField("boolean", "FIRELIGHT", "$firelight")
        manifestPlaceholders["appLabel"] = if (firelight) "Hearth Firelight alpha" else "@string/app_name"
        buildConfigField("String", "UPDATE_NAME", "\"$updateName\"")
        // "owner/repo" of the GitHub repository that hosts the releases. The release workflow sets it.
        buildConfigField("String", "GITHUB_REPO", "\"${System.getenv("GITHUB_REPOSITORY") ?: "OWNER/REPO"}\"")
    }

    // Hearth runs on Android 12 and newer: a call to anything newer stops the build instead of crashing on a device.
    lint {
        fatal += "NewApi"
    }

    // Two editions of the same app: "standard" has no Quick Access Menu, "qam" has it.
    flavorDimensions += "edition"
    productFlavors {
        create("standard") {
            dimension = "edition"
            buildConfigField("boolean", "QAM", "false")
        }
        create("qam") {
            dimension = "edition"
            buildConfigField("boolean", "QAM", "true")
        }
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_FILE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Without the release key (a normal push build) the APK is signed with the debug key, so it still installs.
            signingConfig = if (System.getenv("KEYSTORE_FILE") != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("roborazzi.test.record", "true")
            // the picture tests are dealt out to four classes, one for each core
            it.maxParallelForks = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
            it.maxHeapSize = "2g"
            // why a test failed stands in the log, whole
            it.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // pictures of the Firelight look, drawn by a test (FirelightShotsTest) so the alpha can be checked by eye
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.11.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.11.0")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
}
