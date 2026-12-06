plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
}

android {
    namespace = "com.challengeiberia.features.series"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:resources"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.common)
    implementation(libs.bundles.compose)
    implementation(libs.bundles.koin)

    // Network
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)

    // Local storage (favorites)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Images
    implementation(libs.coil.compose)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.bundles.test)
    androidTestImplementation(libs.bundles.androidTest)
}
