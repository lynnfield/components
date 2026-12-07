@file:OptIn(ExperimentalWasmDsl::class)

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("maven-publish")
    id("com.vanniktech.maven.publish")
}

// AGP 9 refuses com.android.library next to Kotlin Multiplatform unless the build sets
// android.builtInKotlin=false and android.newDsl=false (see gradle.properties). Gradle's
// accessor generation for precompiled script plugins applies the plugins{} block to a
// synthetic project that doesn't see those properties, so the Android plugin is applied here.
apply(plugin = "com.android.library")

group = "com.genovich.components"

kotlin {
    js(IR) {
        browser()
    }
    wasmJs {
        browser()
    }
    androidTarget {
        publishLibraryVariants("release", "debug")

        @Suppress("OPT_IN_USAGE") compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    jvm()
}

configure<com.android.build.api.dsl.LibraryExtension> {
    namespace = "com.genovich.arch"
    compileSdk = 36
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    defaultConfig {
        minSdk = 23
    }
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    pom {
        name.set(project.name)
        description.set("A description of what my library does.")
        inceptionYear.set("2020")
        url.set("https://github.com/lynnfield/components/")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set("genovich")
                name.set("Vladimir Genovihc")
                url.set("https://github.com/lynnfield/")
            }
        }
        scm {
            url.set("https://github.com/lynnfield/components/")
            connection.set("scm:git:git://github.com/lynnfield/components.git")
            developerConnection.set("scm:git:ssh://git@github.com/lynnfield/components.git")
        }
    }
}