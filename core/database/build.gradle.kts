plugins {
    alias(libs.plugins.nadfriptv.android.library)
    alias(libs.plugins.nadfriptv.android.room)
    alias(libs.plugins.nadfriptv.hilt)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    api(libs.room.paging)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.room.testing)
    testImplementation(libs.paging.testing)
}
