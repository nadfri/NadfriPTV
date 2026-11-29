package io.github.nadfri.nadfriptv.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** Shared Android + Kotlin setup for application, library and test modules. */
internal fun Project.configureKotlinAndroid(android: CommonExtension) {
    android.compileSdk = AndroidSdk.COMPILE
    android.compileSdkMinor = AndroidSdk.COMPILE_MINOR
    android.defaultConfig.minSdk = AndroidSdk.MIN
    android.defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    android.compileOptions.sourceCompatibility = AndroidSdk.JAVA
    android.compileOptions.targetCompatibility = AndroidSdk.JAVA
    android.lint.apply {
        warningsAsErrors = true
        abortOnError = true
        checkDependencies = false
        // Version bumps are a deliberate choice (see AGENTS.md), not a build failure.
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable", "OldTargetApi")
    }
    android.testOptions.unitTests.isIncludeAndroidResources = true
    allowModulesWithoutTests()
    configureKotlin()
}

internal fun Project.configureKotlinJvm() {
    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = AndroidSdk.JAVA
        targetCompatibility = AndroidSdk.JAVA
    }
    allowModulesWithoutTests()
    configureKotlin()
}

private fun Project.configureKotlin() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(AndroidSdk.JVM_TARGET)
            allWarningsAsErrors.set(true)
            freeCompilerArgs.add("-Xconsistent-data-class-copy-visibility")
        }
    }
}

/** Most modules are still empty (plan step 1); an empty module must not fail the test command. */
private fun Project.allowModulesWithoutTests() {
    tasks.withType<Test>().configureEach {
        failOnNoDiscoveredTests.set(false)
    }
}
