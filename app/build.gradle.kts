import com.android.build.api.variant.BuildConfigField
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("org.jetbrains.kotlin.plugin.parcelize") // the Samsung SDK needs it
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Samsung's SDK isn't in git, so builds without it (CI) leave out src/samsung and offer Health Connect only.
val samsungSdk = fileTree("libs") { include("samsung-health-data-api-*.aar") }

android {
    namespace = "com.wb.culinaryfit"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.wb.culinaryfit"
        minSdk = 29 // Samsung Health Data SDK needs Android 10+
        targetSdk = 37
        // CI passes these so each release installs over the last one.
        versionCode = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("versionName").orNull ?: "0.2.0"
    }

    // Release builds are signed with a fixed key (CI secrets), so updates install over the
    // previous version instead of needing an uninstall. Without the key, release is unsigned.
    val keystore = providers.environmentVariable("KEYSTORE_FILE").orNull
    signingConfigs {
        if (keystore != null) create("release") {
            storeFile = file(keystore)
            storePassword = providers.environmentVariable("KEYSTORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("KEY_PASSWORD").get()
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.findByName("release") }
    }

    if (!samsungSdk.isEmpty) sourceSets["main"].kotlin.directories.add("src/samsung/java")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }
    kotlin { jvmToolchain(25) }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

/** Config like Spring profiles: config/application.properties, overlaid by config/application-<profile>.properties. */
fun appConfig(profile: String?): Properties = Properties().apply {
    listOfNotNull("application", profile?.let { "application-$it" }).forEach { name ->
        file("config/$name.properties").reader().use(::load)
    }
}

// Release builds use the prod profile, everything else the base config.
androidComponents {
    onVariants { variant ->
        val profile = if (variant.buildType == "release") "prod" else null
        val config = providers.provider { appConfig(profile) }
        fun field(name: String, key: String, value: (String) -> String = { it }) =
            variant.buildConfigFields?.put(name, config.map {
                BuildConfigField("String", "\"${value(it.getProperty(key).trim())}\"", "$key from app/config")
            })
        field("SERVER_URL", "server.url") { it.trimEnd('/') }
        field("GOOGLE_WEB_CLIENT_ID", "google.web-client-id")
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.datastore.preferences)

    implementation(libs.compose.material.icons)
    implementation(libs.health.connect)
    implementation(libs.work.runtime)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services)
    implementation(libs.google.id)

    if (!samsungSdk.isEmpty) {
        implementation(samsungSdk)
        implementation(libs.gson) // the SDK's own dependency; an .aar file doesn't bring it along
    }

    testImplementation(libs.junit)
}
