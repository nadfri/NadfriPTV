plugins {
    alias(libs.plugins.nadfriptv.android.library)
    alias(libs.plugins.nadfriptv.hilt)
}

dependencies {
    api(projects.core.model)
    api(libs.paging.common)
    implementation(projects.core.common)
    api(projects.core.domain)
    implementation(projects.core.network)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(libs.androidx.core.ktx)
    api(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    testImplementation(projects.core.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.androidx.datastore.preferences)
    testImplementation(libs.room.runtime)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.turbine)
    testImplementation(libs.paging.testing)
}
