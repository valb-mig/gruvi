import java.util.Properties

plugins {
    alias(libs.plugins.android.app)
    alias(libs.plugins.kotlin.compose)
}

val local = Properties().apply { rootProject.file("local.properties").takeIf { it.exists() }?.reader()?.use(::load) }
val semver = version.toString()
val code = semver.split(".").map(String::toInt).let { (a, b, c) -> a * 10000 + b * 100 + c }
val keys = Properties().apply { rootProject.file("keystore.properties").takeIf { it.exists() }?.reader()?.use(::load) }
val keystore: String? = System.getenv("GRUVI_KEYSTORE") ?: keys.getProperty("store")
val lastfm = System.getenv("LASTFM_KEY") ?: local.getProperty("lastfm.key").orEmpty()

android {
    namespace = "gruvi.app"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "app.gruvi"
        minSdk = 34
        targetSdk = 36
        versionCode = code
        versionName = semver
        buildConfigField("String", "LASTFM", "\"$lastfm\"")
    }
    signingConfigs {
        create("release") {
            if (keystore != null) {
                storeFile = file(keystore)
                storePassword = System.getenv("GRUVI_KEYSTORE_PASSWORD") ?: keys.getProperty("storePassword")
                keyAlias = System.getenv("GRUVI_KEY_ALIAS") ?: keys.getProperty("alias")
                keyPassword = System.getenv("GRUVI_KEY_PASSWORD") ?: keys.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "rules.pro")
            signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("app/stability.conf"))
}

dependencies {
    implementation(project(":infra"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.preview)
    debugImplementation(libs.compose.tooling)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.core.ktx)
    implementation(libs.nav3.runtime)
    implementation(libs.nav3.ui)
    implementation(libs.coil.compose)
    implementation(libs.coil.okhttp)
    implementation(libs.glance.appwidget)
    implementation(libs.profileinstaller)
}
