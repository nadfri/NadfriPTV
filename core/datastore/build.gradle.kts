plugins {
    alias(libs.plugins.nadfriptv.android.library)
    alias(libs.plugins.nadfriptv.hilt)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
}
