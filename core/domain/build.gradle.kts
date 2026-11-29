plugins {
    alias(libs.plugins.nadfriptv.jvm.library)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
}
