plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ktlint) apply false
}

subprojects {
    group = "gruvi"
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
}
