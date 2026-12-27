import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val releasePropsFile = file("${System.getProperty("user.home")}/.android/loom-keystore.properties")
val releaseProps = Properties().apply {
    if (releasePropsFile.exists()) {
        releasePropsFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.chevi.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.chevi.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "1.0.0"

        buildConfigField("String", "DEFAULT_PROXY_URL", "\"https://api.chevi.app/v1/messages\"")
        buildConfigField("String", "DEFAULT_MODEL", "\"claude-haiku-4-5-20251001\"")
    }

    signingConfigs {
        create("release") {
            val storePath = System.getenv("LOOM_STORE_FILE") ?: releaseProps.getProperty("storeFile", "")
            if (storePath.isNotBlank()) {
                storeFile = file(storePath)
                storePassword = System.getenv("LOOM_STORE_PASS") ?: releaseProps.getProperty("storePassword", "")
                keyAlias = System.getenv("LOOM_KEY_ALIAS") ?: releaseProps.getProperty("keyAlias", "loom")
                keyPassword = System.getenv("LOOM_KEY_PASS") ?: releaseProps.getProperty("keyPassword", "")
            }
        }
    }

    buildTypes {
        release {
            isDebuggable = false
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val relSigning = signingConfigs.getByName("release")
            if (relSigning.storeFile != null) {
                signingConfig = relSigning
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.media:media:1.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.security:security-crypto:1.0.0")

    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
