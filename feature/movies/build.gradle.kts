plugins {
    alias(libs.plugins.nadfriptv.android.feature)
}

dependencies {
    implementation(projects.core.ui)
    implementation(projects.core.player)
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.core.common)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
}
