plugins {
    alias(libs.plugins.nadfriptv.android.library)
}

dependencies {
    api(projects.core.model)
    api(libs.junit4)
    api(libs.truth)
    api(libs.turbine)
    api(libs.kotlinx.coroutines.test)
}
