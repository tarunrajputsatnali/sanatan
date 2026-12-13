plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
}

// Release signing: read from environment variables (GitHub Actions secrets) or from Gradle properties in
// ~/.gradle/gradle.properties on the developer's PC. The keystore and its passwords are never in this repository.
fun secret(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }

val releaseKeystore = secret("SANATAN_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }

// Every CI build gets a higher versionCode (Play Store needs this): the GitHub Actions run number plus an offset.
// Local builds use VERSION_CODE when set, otherwise 1 (do not upload local builds to Play without setting it).
val appVersionCode = (System.getenv("VERSION_CODE") ?: System.getenv("GITHUB_RUN_NUMBER")?.let { (it.toInt() + 100).toString() })
    ?.toIntOrNull() ?: 1
val appVersionName = (project.findProperty("sanatan.versionName") as String?) ?: "1.0.0"

android {
    namespace = "org.sanatan.app"
    compileSdk = 36

    defaultConfig {
        // The identity on Google Play; it can never change after the first upload. The code keeps its
        // original folder name (the namespace above), which users never see.
        applicationId = "com.calendarchrono.app"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Google sign-in for backup: the "Web application" OAuth client ID from Google Cloud Console. It is not
        // a secret, but it belongs to one package name and signing key, so it is given at build time. Blank
        // builds work as usual and say that sign-in is not set up.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${secret("SANATAN_GOOGLE_WEB_CLIENT_ID").orEmpty()}\"")
    }

    signingConfigs {
        if (releaseKeystore != null) create("release") {
            storeFile = releaseKeystore
            storePassword = secret("SANATAN_KEYSTORE_PASSWORD")
            keyAlias = secret("SANATAN_KEY_ALIAS") ?: "sanatan"
            keyPassword = secret("SANATAN_KEY_PASSWORD") ?: secret("SANATAN_KEYSTORE_PASSWORD")
        }
    }

    buildTypes {
        // -Puitest builds a separate ".preview" copy for the UI test, so it never touches the real app's data.
        debug { if (project.hasProperty("uitest")) applicationIdSuffix = ".preview" }
        release {
            if (project.hasProperty("uitest")) applicationIdSuffix = ".preview"
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // The permanent release key when it is available; otherwise (e.g. a pull request from a fork,
            // with no secrets) the debug key, so the APK still installs for testing. Never upload those to Play.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true; buildConfig = true }

    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        optIn.addAll("kotlin.time.ExperimentalTime", "androidx.compose.material3.ExperimentalMaterial3Api")
    }
}

dependencies {
    implementation(project(":core"))

    val composeBom = platform("androidx.compose:compose-bom:2025.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    // Optional Google sign-in and backup to the user's own Drive.
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.gms:play-services-auth:21.5.1")

    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
}
