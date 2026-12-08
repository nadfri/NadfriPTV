plugins {
    alias(libs.plugins.nadfriptv.android.application)
    alias(libs.plugins.nadfriptv.android.compose)
    alias(libs.plugins.nadfriptv.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidx.baselineprofile)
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

// The Baseline Profile plugin adds a non-minified copy of release to record the profile; sign it like
// the benchmark build so it installs over it on the emulator.
android.buildTypes.matching { it.name == "nonMinifiedRelease" }.configureEach {
    signingConfig = android.signingConfigs.getByName("debug")
}

baselineProfile {
    // Profiles are recorded by hand on the TV emulator (see docs/PLAN.md), never during a normal build.
    automaticGenerationDuringBuild = false
    // One profile for every build type, benchmark included.
    mergeIntoMain = true
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.data)
    implementation(projects.core.ui)
    implementation(projects.core.datastore)
    implementation(projects.core.common)
    implementation(projects.feature.onboarding)
    implementation(projects.feature.home)
    implementation(projects.feature.live)
    implementation(projects.feature.epg)
    implementation(projects.feature.movies)
    implementation(projects.feature.series)
    implementation(projects.feature.favorites)
    implementation(projects.feature.search)
    implementation(projects.feature.player)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.work)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(projects.benchmark)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
    // Debug builds only: reports a player or screen kept in memory after it is closed.
    debugImplementation(libs.leakcanary.android)
}

// Benchmark builds only (`benchmark`, and `benchmarkRelease` that the Baseline Profile plugin adds): names
// every composable in a Perfetto trace, so a slow frame says where its time went.
configurations
    .matching { it.name == "benchmarkImplementation" || it.name == "benchmarkReleaseImplementation" }
    .configureEach {
        dependencies.addLater(project.dependencies.platform(libs.androidx.compose.bom))
        dependencies.addLater(libs.androidx.compose.runtime.tracing)
        dependencies.addLater(libs.androidx.tracing.perfetto)
    }

dependencies {
    testImplementation(libs.junit4)
    testImplementation(libs.truth)
    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
}
