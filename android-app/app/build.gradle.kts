plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mlbb.assistant"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    buildFeatures {
        buildConfig = true  // Necessário para BuildConfig.DEBUG no Android Gradle Plugin 8+
    }

    defaultConfig {
        applicationId = "com.mlbb.assistant"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        minSdk = 29
        targetSdk = 35
        versionCode = 19
        versionName = "0.18.0-validation"
        val source = providers.gradleProperty("mlbbCommit").orElse("desconhecido").get()
        require(source == "desconhecido" || source.matches(Regex("[a-f0-9]{7,40}")))
        buildConfigField("String", "SOURCE_REVISION", "\"$source\"")
        buildConfigField("String", "DEFAULT_API_URL", "\"https://mlbb-assistant-vision.onrender.com\"")
        manifestPlaceholders["cleartextTraffic"] = "false"
    }

    flavorDimensions += "edition"
    productFlavors {
        create("base") {
            dimension = "edition"
            buildConfigField("boolean", "CLOUD_AVAILABLE", "false")
            manifestPlaceholders["appEdition"] = "MLBB Assistant Base"
        }
        create("ia") {
            dimension = "edition"
            applicationIdSuffix = ".ia"
            buildConfigField("boolean", "CLOUD_AVAILABLE", "true")
            manifestPlaceholders["appEdition"] = "MLBB Assistant IA"
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".validation"
        }
        getByName("release") {
            isMinifyEnabled = false
            manifestPlaceholders["cleartextTraffic"] = "false" // Release exige HTTPS
        }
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
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    androidTestImplementation("junit:junit:4.13.2")
    testImplementation("junit:junit:4.13.2")
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
