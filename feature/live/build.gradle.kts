plugins {
    alias(libs.plugins.nadfriptv.android.feature)
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.data)
    implementation(projects.core.common)
    implementation(projects.core.ui)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
}
