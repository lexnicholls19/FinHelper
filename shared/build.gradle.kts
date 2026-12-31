import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

abstract class GenerateBuildInfoTask : DefaultTask() {
    @get:Input
    abstract val versionName: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val version = versionName.get()
        val destinationDir = outputDir.get().asFile.resolve("com/lexnicholls/finhelper/util")
        destinationDir.mkdirs()
        val infoFile = destinationDir.resolve("AppBuildInfo.kt")
        infoFile.writeText(
            """
            package com.lexnicholls.finhelper.util

            object AppBuildInfo {
                const val VERSION_NAME = "$version"
            }
            """.trimIndent() + "\n"
        )
    }
}

val generateBuildInfo = tasks.register("generateBuildInfo", GenerateBuildInfoTask::class.java) {
    versionName.set(project.property("finhelper.version") as String)
    outputDir.set(layout.buildDirectory.dir("generated/source/buildInfo/commonMain/kotlin"))
}

kotlin {
    jvm()
    android {
        namespace = "com.lexnicholls.finhelper.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.androidx.activity.compose)
            implementation("io.ktor:ktor-client-okhttp:3.0.3")
            implementation("com.google.android.gms:play-services-auth:21.3.0")
        }
        commonMain {
            kotlin.srcDir(layout.buildDirectory.dir("generated/supabaseConfig/kotlin"))
            kotlin.srcDir(generateBuildInfo)
            dependencies {
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.material3)
                implementation(libs.compose.ui)
                implementation(libs.compose.components.resources)
                implementation(libs.compose.uiToolingPreview)
                implementation(libs.androidx.lifecycle.viewmodelCompose)
                implementation(libs.androidx.lifecycle.runtimeCompose)

                // Supabase 3.2.2 (compatible con kotlinx-datetime 0.7+)
                api("io.github.jan-tennert.supabase:auth-kt:3.2.2")
                implementation("io.github.jan-tennert.supabase:postgrest-kt:3.2.2")
                implementation("io.github.jan-tennert.supabase:realtime-kt:3.2.2")
                implementation(libs.kotlinx.serialization.json)
            }
        }
        jvmMain.dependencies {
            implementation("io.ktor:ktor-client-okhttp:3.0.3")
            implementation("org.slf4j:slf4j-simple:2.0.16")
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

abstract class GenerateSupabaseConfigTask : DefaultTask() {
    @get:InputFile
    @get:Optional
    abstract val localPropertiesFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val props = Properties()
        val file = localPropertiesFile.orNull?.asFile
        if (file != null && file.exists()) {
            file.inputStream().use { stream ->
                props.load(stream)
            }
        }

        val propUrl = props.getProperty("SUPABASE_URL")
        val envUrl = System.getenv("SUPABASE_URL")
        val url = when {
            !propUrl.isNullOrBlank() -> propUrl
            !envUrl.isNullOrBlank() -> envUrl
            else -> "https://YOUR_SUPABASE_PROJECT_ID.supabase.co"
        }

        val propAnonKey = props.getProperty("SUPABASE_ANON_KEY")
        val envAnonKey = System.getenv("SUPABASE_ANON_KEY")
        val anonKey = when {
            !propAnonKey.isNullOrBlank() -> propAnonKey
            !envAnonKey.isNullOrBlank() -> envAnonKey
            else -> "YOUR_SUPABASE_ANON_KEY"
        }

        val destinationDir = outputDir.get().asFile.resolve("com/lexnicholls/finhelper")
        destinationDir.mkdirs()
        val configFile = destinationDir.resolve("SupabaseConfig.kt")
        configFile.writeText(
            """
            package com.lexnicholls.finhelper

            internal object SupabaseConfig {
                const val URL: String = "$url"
                const val ANON_KEY: String = "$anonKey"
            }
            """.trimIndent() + "\n"
        )
    }
}

val generateSupabaseConfig = tasks.register("generateSupabaseConfig", GenerateSupabaseConfigTask::class.java) {
    localPropertiesFile.set(project.rootDir.resolve("local.properties"))
    outputDir.set(layout.buildDirectory.dir("generated/supabaseConfig/kotlin"))
}

tasks.configureEach {
    if (name.startsWith("compile") || name.startsWith("generate") || name.startsWith("sourcesJar")) {
        if (name != "generateSupabaseConfig" && name != "generateBuildInfo") {
            dependsOn(generateSupabaseConfig)
            dependsOn(generateBuildInfo)
        }
    }
}