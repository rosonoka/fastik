import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.google.ksp)
    alias(libs.plugins.google.hilt)
}

android {
    namespace = "ru.deltadelete.fastikvpn"
    compileSdk {
        version = release(37)
    }
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "ru.deltadelete.fastikvpn"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        localeFilters += listOf("en", "ru")
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }

    // сплиты, потому что все архитектуры в одном apk слишком жирно
    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            isUniversalApk = true
        }
    }
}


val downloadLibv2ray = tasks.register<DownloadAarTask>(
    "downloadLibv2ray"
) {
    description = "Получает libv2ray.aar"
    val version = libs.versions.xray.get()
    aarUrl.set("https://github.com/2dust/AndroidLibXrayLite/releases/download/v${version}/libv2ray.aar")
    outputFile.set(layout.buildDirectory.file("cached-aar/libv2ray-${version}.aar"))
}

val downloadLibv2raySources = tasks.register<DownloadAarTask>(
    "downloadLibv2raySources"
) {
    description = "Получает libv2ray-sources.jar"
    val version = libs.versions.xray.get()
    aarUrl.set("https://github.com/2dust/AndroidLibXrayLite/releases/download/v${version}/libv2ray-sources.jar")
    outputFile.set(layout.buildDirectory.file("cached-aar/libv2ray-sources-${version}.jar"))
}

dependencies {
    implementation(files(downloadLibv2ray.flatMap { it.outputFile }))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlin.reflect)
    implementation(libs.dagger.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.composeSettings.ui)
    implementation(libs.composeSettings.ui.extended)
    implementation(libs.composeSettings.ui.expressive)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.loggging)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    implementation(libs.navigation.reimagined)
    implementation(libs.navigation.reimagined.material3)
    implementation(libs.navigation.reimagined.hilt)

    implementation(libs.reorderable)

    ksp(libs.dagger.hilt.compiler)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

abstract class DownloadAarTask : DefaultTask() {
    @get:Input
    abstract val aarUrl: Property<String>
    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun download() {
        val target = outputFile.get().asFile
        target.parentFile.mkdirs()

        URI(aarUrl.get()).toURL().openStream().use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        println("Downloaded AAR to ${target.absolutePath}")
    }
}
