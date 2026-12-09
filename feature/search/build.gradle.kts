plugins {
    alias(libs.plugins.nadfriptv.android.feature)
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.ui)
    implementation(projects.core.data)
    implementation(projects.core.common)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    // Back on the page (empties the field, closes a panel) and the voice search.
    implementation(libs.androidx.activity.compose)
}
