plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
}

kotlin {
    jvmToolchain(17)
}

java {
    disableAutoTargetJvm()
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    api(libs.gruvi.db)
    api(libs.coroutines.core)
    implementation(libs.serialization.json)
    implementation(libs.room.runtime)
    implementation(libs.sqlite.bundled)
    ksp(libs.room.compiler)
    implementation(libs.jna)
    implementation(libs.dbus.core)
    implementation(libs.dbus.unix)
    testImplementation(libs.junit4)
    testImplementation(libs.coroutines.test)
}

tasks.test {
    javaLauncher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(providers.gradleProperty("testjdk").getOrElse("27").toInt()))
        },
    )
    systemProperty("live", providers.gradleProperty("live").getOrElse(""))
    testLogging {
        showStandardStreams = true
        events("passed", "failed", "skipped")
    }
}
