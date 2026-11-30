plugins {
    alias(libs.plugins.nadfriptv.android.application)
    alias(libs.plugins.nadfriptv.android.compose)
    alias(libs.plugins.nadfriptv.hilt)
    alias(libs.plugins.kotlin.serialization)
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
    implementation(projects.core.datastore)
    implementation(projects.core.common)
    implementation(projects.feature.onboarding)
    implementation(projects.feature.home)
    implementation(projects.feature.live)
    implementation(projects.feature.epg)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.work)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
}

dependencies {
    testImplementation(libs.junit4)
    testImplementation(libs.truth)
}
