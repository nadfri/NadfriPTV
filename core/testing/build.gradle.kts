plugins {
    alias(libs.plugins.nadfriptv.android.library)
}

dependencies {
    api(projects.core.model)
    api(projects.core.common)
    // Fakes of the repositories that screens read, shared by the feature tests.
    api(projects.core.data)
    api(projects.core.player)
    api(libs.junit4)
    api(libs.truth)
    api(libs.turbine)
    api(libs.kotlinx.coroutines.test)
}
