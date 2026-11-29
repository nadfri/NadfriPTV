plugins {
    alias(libs.plugins.nadfriptv.android.application)
    alias(libs.plugins.nadfriptv.android.compose)
    alias(libs.plugins.nadfriptv.hilt)
}

android {
    defaultConfig {
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures {
        buildConfig = true
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Release-like build signed with the debug key, used by :benchmark.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            isDebuggable = false
        }
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.data)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
}

dependencies {
    testImplementation(libs.junit4)
    testImplementation(libs.truth)
}
