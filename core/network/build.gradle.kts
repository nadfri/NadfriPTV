plugins {
    alias(libs.plugins.nadfriptv.android.library)
    alias(libs.plugins.nadfriptv.hilt)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(projects.core.model)
    api(projects.core.common)
    // OkHttp alone (no Retrofit): a handful of GET calls whose bodies are decoded as streams.
    api(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.turbine)
    // The XMLTV reader uses Android's pull parser.
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
