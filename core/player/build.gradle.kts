plugins {
    alias(libs.plugins.nadfriptv.android.library)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
}
