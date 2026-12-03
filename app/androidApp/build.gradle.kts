import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices) apply false
}

if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")

// One checked-in version for both stores. Credentials are environment-only.
val releaseVersion =
    Properties().apply {
        rootProject.file("Version.xcconfig").inputStream().use { load(it) }
    }
val appVersionName = releaseVersion.getProperty("MARKETING_VERSION").trim()
val appVersionCode = releaseVersion.getProperty("CURRENT_PROJECT_VERSION").trim().toInt()

require(appVersionName.matches(Regex("[0-9]+\\.[0-9]+(?:\\.[0-9]+)?"))) { "Invalid MARKETING_VERSION" }

require(appVersionCode in 1..2_100_000_000) { "Invalid CURRENT_PROJECT_VERSION" }

val signingNames =
    listOf(
        "STRUCT_UPLOAD_STORE_FILE",
        "STRUCT_UPLOAD_STORE_PASSWORD",
        "STRUCT_UPLOAD_KEY_ALIAS",
        "STRUCT_UPLOAD_KEY_PASSWORD",
    )
val uploadSigning = signingNames.associateWith { providers.environmentVariable(it).orNull }
val hasUploadSigning = uploadSigning.values.all { !it.isNullOrBlank() }

require(uploadSigning.values.all { it.isNullOrBlank() } || hasUploadSigning) {
    "Supply all four STRUCT_UPLOAD_* signing variables, or none."
}

val requireReleaseSigning = providers.gradleProperty("requireReleaseSigning").map { it.toBooleanStrict() }.orElse(false)
val validateBetaSigning =
    tasks.register("validateBetaSigning") {
        doLast {
            check(hasUploadSigning) { "A beta artifact requires all four STRUCT_UPLOAD_* signing variables." }
        }
    }

tasks
    .matching { it.name == "preReleaseBuild" }
    .configureEach {
        if (requireReleaseSigning.get()) dependsOn(validateBetaSigning)
    }

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(project(":app:shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.appcompat)
    implementation(libs.compose.runtime)
    androidTestImplementation(libs.androidx.testExt.junit)
    androidTestImplementation(libs.ktor.client.mock)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestUtil(libs.androidx.test.orchestrator)
    androidTestImplementation(libs.compose.foundation)
    androidTestImplementation(libs.compose.material3)
    coreLibraryDesugaring(libs.android.desugar.jdk)

    // Capture-only exclusion is needed in both APK variants; unsupported devices use FLAG_SECURE.
    implementation(libs.hidden.api.bypass)
}

android {
    namespace = "dev.orestegabo.portfolio"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "dev.orestegabo.portfolio"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // Opt in for direct sharing; the normal Studio/debug build and universal APK stay available.
    // App Bundles retain every supported ABI and let Play select the device configuration.
    splits {
        abi {
            isEnable = providers.gradleProperty("splitApks").map(String::toBooleanStrict).getOrElse(false)
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            isUniversalApk = false
        }
    }
    testOptions {
        // Each method retains its full lifecycle scenario; a crash cannot abort later tests.
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (hasUploadSigning)
            create("upload") {
                storeFile = file(uploadSigning.getValue("STRUCT_UPLOAD_STORE_FILE")!!)
                storePassword = uploadSigning.getValue("STRUCT_UPLOAD_STORE_PASSWORD")
                keyAlias = uploadSigning.getValue("STRUCT_UPLOAD_KEY_ALIAS")
                keyPassword = uploadSigning.getValue("STRUCT_UPLOAD_KEY_PASSWORD")
            }
    }
    buildTypes {
        debug {
            val origin = providers.gradleProperty("developmentApiOrigin").orElse("").get()
            buildConfigField(
                "String",
                "DEVELOPMENT_API_ORIGIN",
                "\"${origin.replace("\\", "\\\\").replace("\"", "\\\"")}\"",
            )
        }
        release {
            if (hasUploadSigning) signingConfig = signingConfigs.getByName("upload")
            buildConfigField("String", "DEVELOPMENT_API_ORIGIN", "\"\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        // R8 removes these Picnic/SIKE algorithms and their loaders. Their large parameter
        // tables otherwise survive Java-resource merging. Keep PDFBox's used crypto intact.
        variant.packaging.resources.excludes.addAll(
            "org/bouncycastle/pqc/crypto/picnic/lowmc.properties",
            "org/bouncycastle/pqc/crypto/sike/p434.properties",
            "org/bouncycastle/pqc/crypto/sike/p503.properties",
            "org/bouncycastle/pqc/crypto/sike/p610.properties",
            "org/bouncycastle/pqc/crypto/sike/p751.properties",
        )
    }
}
