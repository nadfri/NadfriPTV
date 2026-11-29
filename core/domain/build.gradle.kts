plugins {
    alias(libs.plugins.nadfriptv.jvm.library)
    alias(libs.plugins.nadfriptv.coverage)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
}
