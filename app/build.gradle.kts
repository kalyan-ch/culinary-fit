import com.android.build.api.variant.BuildConfigField
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.wb.culinaryfit"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.wb.culinaryfit"
        minSdk = 29 // Samsung Health Data SDK needs Android 10+
        targetSdk = 37
        // CI passes these so each release installs over the last one.
        versionCode = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("versionName").orNull ?: "0.1.0"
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

/**
 * Config like Spring profiles: config/application.properties, overlaid by
 * config/application-<profile>.properties, with ${VAR} filled from the environment.
 */
fun appConfig(profile: String?): Properties = Properties().apply {
    listOfNotNull("application", profile?.let { "application-$it" }).forEach { name ->
        file("config/$name.properties").reader().use(::load)
    }
    stringPropertyNames().forEach { key ->
        setProperty(key, Regex("""\$\{(\w+)}""").replace(getProperty(key)) {
            val name = it.groupValues[1]
            System.getenv(name)?.takeIf(String::isNotBlank)
                ?: error("$name is not set; config/application-$profile.properties needs it")
        })
    }
}

// Release builds use the prod profile, everything else the base config. Resolved lazily, so only a
// build that generates the release BuildConfig needs the prod variables.
androidComponents {
    onVariants { variant ->
        val profile = if (variant.buildType == "release") "prod" else null
        variant.buildConfigFields?.put("SERVER_URL", providers.provider {
            val url = appConfig(profile).getProperty("server.url").trim().trimEnd('/')
            BuildConfigField("String", "\"$url\"", "server.url from app/config")
        })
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

    testImplementation(libs.junit)
}
