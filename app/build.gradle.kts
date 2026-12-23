import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.jetbrains.kotlin.serilization)
    alias(libs.plugins.google.ksp)
    alias(libs.plugins.compose.compiler)
    id("androidx.room")
}

val properties = Properties()
val localPropertiesFile = rootProject.file("local.properties")

if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { properties.load(it) }
}

/** A setting from local.properties, or from the environment on CI. */
fun setting(name: String): String? = properties.getProperty(name) ?: System.getenv(name)

android {
    namespace = "com.kvrae.easykitchen"
    compileSdk = 36

    defaultConfig {
        buildConfigField("String", "BASE_URL", "\"${setting("BASE_URL")}\"")
        buildConfigField("String", "BASE_URL_TEST", "\"${setting("BASE_URL_TEST")}\"")
        buildConfigField("String", "CHAT_BASE_URL", "\"${setting("CHAT_BASE_URL")}\"")

        // The AppGallery build turns this off: Google Sign-In needs Google services, which many Huawei phones lack.
        buildConfigField("boolean", "GOOGLE_SIGN_IN", "${setting("GOOGLE_SIGN_IN")?.toBooleanStrict() ?: true}")

        applicationId = "com.kvrae.easykitchen"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // Set by the release workflow; without it, release builds stay unsigned as before.
    val releaseKeystore = System.getenv("RELEASE_KEYSTORE_FILE")
    if (releaseKeystore != null) {
        signingConfigs.create("release") {
            storeFile = file(releaseKeystore)
            storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("RELEASE_KEY_ALIAS")
            keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    kotlinOptions {
        freeCompilerArgs = listOf("-XXLanguage:+WhenGuards")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    room {
        schemaDirectory("$projectDir/schemas")
    }
    lint {
        disable += setOf("NullSafeMutableLiveData", "RememberInComposition")
        // Keep lint from breaking the build on this known tooling bug.
        abortOnError = false
    }
}

dependencies {
    // Default App dependencies
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui.text.google.fonts)
    implementation(libs.androidx.compose.material.icons.extended)
    // Lottie
    implementation(libs.android.lottie.compose)
    // Navigation Compose
    implementation(libs.androidx.navigation.compose)
    // Coil
    implementation(libs.coil.kt)
    // Ktor
    implementation(libs.bundles.ktor)

    // Koin
    implementation(libs.koin.android.compose)
    // Room
    implementation(libs.bundles.room)
    implementation(libs.androidx.compose.material3)
    ksp(libs.androidx.room.compiler)
    // google auth
    implementation(libs.google.auth.service)
    // google location
    implementation(libs.google.location.service)
    // datastore
    implementation(libs.androidx.datastore.preferences)

    // Shimmer
    implementation(libs.valentinilk.shimmer)
    // Accompanist Swipe Refresh
    implementation(libs.google.accompanist.swiperefresher)
    // Accompanist Permissions
    implementation(libs.google.accompanist.permissions)

    // Gemini

    // Credential Manager and Google Identity
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.google.identity.googleid)

    // Compose Test dependencies
    testImplementation(libs.junit)

    // Testing dependencies
    testImplementation("io.mockk:mockk:1.13.5")
    testImplementation("io.ktor:ktor-client-mock:${libs.versions.ktor.version.get()}")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json:${libs.versions.serialization.version.get()}")

    //  AndroidX Test dependencies
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    // Debug dependencies
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
