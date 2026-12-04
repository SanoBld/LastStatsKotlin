import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val versionProps = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}
val appVersionName: String =
    providers.gradleProperty("versionName").orNull ?: versionProps.getProperty("VERSION_NAME")
val appVersionCode: Int =
    providers.gradleProperty("versionCode").orNull?.toInt() ?: versionProps.getProperty("VERSION_CODE").toInt()
val internalKeys: String =
    (providers.gradleProperty("LS_KEYS").orNull ?: System.getenv("LS_KEYS") ?: "")
        // A secret pasted with line breaks must not break the generated Kotlin file.
        .replace("\r", "").replace("\n", "")
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("$", "\\$")

val internalSecrets: String =
    (providers.gradleProperty("LS_SECRETS").orNull ?: System.getenv("LS_SECRETS") ?: "")
        // A secret pasted with line breaks must not break the generated Kotlin file.
        .replace("\r", "").replace("\n", "")
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("$", "\\$")

// Version and internal keys for every platform, written as a Kotlin file.
val buildKeysDir = layout.buildDirectory.dir("generated/buildkeys")
val generateBuildKeys = tasks.register("generateBuildKeys") {
    inputs.property("versionName", appVersionName)
    inputs.property("versionCode", appVersionCode)
    inputs.property("keys", internalKeys)
    inputs.property("secrets", internalSecrets)
    outputs.dir(buildKeysDir)
    doLast {
        val dir = buildKeysDir.get().asFile.resolve("com/sanobld/laststats/core")
        dir.mkdirs()
        dir.resolve("BuildKeys.kt").writeText(
            "package com.sanobld.laststats.core\n\n" +
                "object BuildKeys {\n" +
                "    const val VERSION_NAME = \"$appVersionName\"\n" +
                "    const val VERSION_CODE = $appVersionCode\n" +
                "    const val LS_KEYS = \"$internalKeys\"\n" +
                "    const val LS_SECRETS = \"$internalSecrets\"\n" +
                "}\n",
        )
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        // kotlinx-datetime 0.7 (needed by Material 3 1.9) moved Instant/Clock to kotlin.time.
        optIn.add("kotlin.time.ExperimentalTime")
    }

    android {
        namespace = "com.sanobld.laststats.shared"
        compileSdk {
            version = release(37) { minorApiLevel = 2 }
        }
        minSdk = 26
        // Needed so that the Compose resources are packaged in the Android library.
        androidResources.enable = true
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(files(buildKeysDir).builtBy(generateBuildKeys))
            dependencies {
                api(compose.runtime)
                api(compose.foundation)
                api(libs.compose.material3)
                api(compose.ui)
                api(compose.components.resources)
                api(compose.materialIconsExtended)
                api(libs.kotlinx.coroutines.core)
                api(libs.kotlinx.datetime)
                api(libs.material.kolor)
                // Material 3 Expressive shapes (RoundedPolygon, Morph), the same engine as MaterialShapes.
                implementation(libs.androidx.graphics.shapes)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.androidx.datastore.preferences)
                implementation(libs.okio)
                implementation(libs.ktor.client.core)
                api(libs.androidx.room.runtime)
                implementation(libs.androidx.sqlite.bundled)
            }
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        androidMain.dependencies {
            api(libs.androidx.appcompat)
            api(libs.androidx.core.ktx)
            api(libs.androidx.activity.compose)
            api(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.webkit)
            implementation(libs.media3.exoplayer)
            implementation(libs.media3.exoplayer.hls)
            implementation(libs.camerax.core)
            implementation(libs.camerax.camera2)
            implementation(libs.camerax.lifecycle)
            implementation(libs.camerax.view)
            implementation(libs.mlkit.barcode)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        val desktopMain by getting {
            dependencies {
                api(libs.kotlinx.coroutines.swing)
                implementation(libs.ktor.client.okhttp)
                implementation(libs.jlayer)
            }
        }
    }
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspDesktop", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

compose.resources {
    packageOfResClass = "com.sanobld.laststats.resources"
}
