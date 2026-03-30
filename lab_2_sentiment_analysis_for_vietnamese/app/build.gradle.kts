import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

val envFileProperties = Properties().apply {
    val envFile = rootProject.file(".env")
    if (envFile.exists()) {
        envFile.inputStream().use { load(it) }
    }
}

fun firstNonBlank(vararg values: String?): String =
    values.firstOrNull { !it.isNullOrBlank() } ?: ""

val groqApiKey = firstNonBlank(
    localProperties.getProperty("API_GROQ"),
    localProperties.getProperty("GROQ_API_KEY"),
    envFileProperties.getProperty("API_GROQ"),
    envFileProperties.getProperty("GROQ_API_KEY"),
    providers.environmentVariable("API_GROQ").orNull,
    providers.environmentVariable("GROQ_API_KEY").orNull
)
val escapedGroqApiKey = groqApiKey.replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.example.lab_01_ex2"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.lab_01_ex2"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "API_GROQ", "\"$escapedGroqApiKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }


    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity)
    implementation(libs.okhttp)
    implementation(libs.material)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}