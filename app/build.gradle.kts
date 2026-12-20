plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.cinetv.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.cinetv.app"
        minSdk = 22      // Fire OS 5 (Android 5.1)
        targetSdk = 34   // Fire OS 14
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        // "debug" se firma automáticamente con la clave de prueba del SDK.
        release {
            isMinifyEnabled = false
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
    implementation("androidx.annotation:annotation-experimental:1.4.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
    testImplementation("junit:junit:4.13.2")
}
