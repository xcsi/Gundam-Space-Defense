plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.gundam"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.gundam"
        minSdk = 24
        targetSdk = 37
        versionCode = 30
        versionName = "3.0"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.recyclerview)
    implementation(libs.fragment)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    testImplementation(libs.junit)
}
