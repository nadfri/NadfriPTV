plugins {
    alias(libs.plugins.nadfriptv.android.feature)
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.ui)
    implementation(projects.core.data)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
}
