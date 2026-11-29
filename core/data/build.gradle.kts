plugins {
    alias(libs.plugins.nadfriptv.android.library)
    alias(libs.plugins.nadfriptv.hilt)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
}
