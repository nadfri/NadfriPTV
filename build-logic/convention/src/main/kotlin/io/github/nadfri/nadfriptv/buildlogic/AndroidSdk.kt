package io.github.nadfri.nadfriptv.buildlogic

import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/** Single place for SDK levels and bytecode target. Change here, never in a module. */
internal object AndroidSdk {
    const val APPLICATION_ID = "io.github.nadfri.nadfriptv"
    const val COMPILE = 37

    // Compose 1.13 needs the 37.1+ platform (AAR metadata check).
    const val COMPILE_MINOR = 2
    const val TARGET = 37

    // Compose 1.13 (BOM 2026.11) requires API 24.
    const val MIN = 24
    val JAVA = JavaVersion.VERSION_17
    val JVM_TARGET = JvmTarget.JVM_17
}
