plugins {
    alias(libs.plugins.nadfriptv.android.library)
    alias(libs.plugins.nadfriptv.android.compose)
}

dependencies {
    implementation(libs.coil.compose)
    // createBitmap for the backdrop veil; already in the app through core:data and core:player.
    implementation(libs.androidx.core.ktx)
}
