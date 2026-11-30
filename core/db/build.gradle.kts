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
    api(project(":jvm"))
    api(libs.room.common)
}
