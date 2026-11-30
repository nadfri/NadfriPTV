plugins {
    alias(libs.plugins.nadfriptv.android.library)
    alias(libs.plugins.nadfriptv.hilt)
}

dependencies {
    api(projects.core.model)
    api(projects.core.domain)
    implementation(projects.core.common)
    implementation(libs.androidx.core.ktx)
    // The relay to external players fetches streams with the app's one client (provided by core:network).
    implementation(libs.okhttp)
    // Media3: one ExoPlayer for every stream (HLS for providers that serve .m3u8, TS and MP4 built in).
    api(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
