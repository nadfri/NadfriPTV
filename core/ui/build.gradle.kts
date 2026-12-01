plugins {
    alias(libs.plugins.nadfriptv.android.library)
    alias(libs.plugins.nadfriptv.android.compose)
}

/** Screen pieces shared by several features (the Films and Séries grids), which cannot depend on each other. */
dependencies {
    api(projects.core.designsystem)
    api(projects.core.model)
    api(projects.core.data)
    api(projects.core.common)
    implementation(projects.core.domain)
    api(libs.paging.compose)
    api(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    testImplementation(projects.core.testing)
    testImplementation(libs.turbine)
    testImplementation(libs.paging.testing)
}
