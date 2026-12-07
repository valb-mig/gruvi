plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

java {
    disableAutoTargetJvm()
}

dependencies {
    api(project(":domain"))
    api(libs.innertubex)
    api(libs.ktor.core)
    api(libs.ktor.okhttp)
    implementation(libs.ktor.negotiation)
    implementation(libs.ktor.json)
    implementation(libs.serialization.json)
    implementation(libs.zxing)
    testImplementation(libs.junit4)
    testImplementation(libs.coroutines.test)
}

tasks.test {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(27)) })
    systemProperty("live", providers.gradleProperty("live").getOrElse(""))
    testLogging {
        showStandardStreams = true
        events("passed", "failed", "skipped")
    }
}
