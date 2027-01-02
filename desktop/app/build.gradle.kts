import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.cmp)
}

val local =
    Properties().apply {
        rootProject
            .file("local.properties")
            .takeIf { it.exists() }
            ?.reader()
            ?.use(::load)
    }
val lastfm = System.getenv("LASTFM_KEY") ?: local.getProperty("lastfm.key").orEmpty()
val discord = providers.gradleProperty("discord").getOrElse("")
val runtime = providers.environmentVariable("GRUVI_JDK").getOrElse("/usr/lib/jvm/java-27-openjdk")
val windows = providers.systemProperty("os.name").get().startsWith("Windows")
val vm =
    listOf(
        "-Xms32m",
        "-Xmx512m",
        "-XX:MaxNewSize=32m",
        "-XX:MinHeapFreeRatio=10",
        "-XX:MaxHeapFreeRatio=30",
        "-XX:-ShrinkHeapInSteps",
        "-XX:+UseSerialGC",
        "-Dsun.java2d.uiScale.enabled=true",
        "--enable-native-access=ALL-UNNAMED",
    )

kotlin {
    jvmToolchain(17)
}

java {
    disableAutoTargetJvm()
}

val meta by tasks.registering {
    val out = layout.buildDirectory.dir("meta")
    val v = version.toString()
    val key = lastfm
    val app = discord
    inputs.property("v", v)
    inputs.property("key", key)
    inputs.property("app", app)
    outputs.dir(out)
    doLast {
        val f = out.get().file("gruvi/app/Build.kt").asFile
        f.parentFile.mkdirs()
        val fields = mapOf("VERSION" to v, "LASTFM" to key, "DISCORD" to app)
        val body = fields.entries.joinToString("") { (k, x) -> "    const val $k = \"$x\"\n" }
        f.writeText("package gruvi.app\n\nobject Build {\n$body}\n")
    }
}

sourceSets.main {
    kotlin.srcDir(meta)
}

compose.resources {
    packageOfResClass = "gruvi.ui.res"
    nameOfResClass = "R"
    publicResClass = false
    generateResClass = always
}

dependencies {
    implementation(project(":infra"))
    implementation(compose.desktop.currentOs)
    implementation(libs.cmp.foundation)
    implementation(libs.cmp.ui)
    implementation(libs.cmp.resources)
    implementation(libs.coroutines.swing)
    implementation(libs.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.coil.okhttp)
    implementation(libs.tray)
    testImplementation(libs.junit4)
}

tasks.test {
    javaLauncher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(providers.gradleProperty("testjdk").getOrElse("27").toInt()))
        },
    )
    systemProperty("shot", providers.gradleProperty("shot").getOrElse(""))
    systemProperty("pages", providers.gradleProperty("pages").getOrElse("home"))
    systemProperty("play", providers.gradleProperty("play").getOrElse(""))
    systemProperty("query", providers.gradleProperty("query").getOrElse(""))
    systemProperty("seek", providers.gradleProperty("seek").getOrElse(""))
    systemProperty("height", providers.gradleProperty("height").getOrElse(""))
    systemProperty("mouse", providers.gradleProperty("mouse").getOrElse(""))
    systemProperty("click", providers.gradleProperty("click").getOrElse(""))
    systemProperty("flash", providers.gradleProperty("flash").getOrElse(""))
    systemProperty("bar", providers.gradleProperty("bar").getOrElse(""))
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    testLogging {
        showStandardStreams = true
        events("passed", "failed", "skipped")
    }
}

compose.desktop {
    application {
        mainClass = "gruvi.app.MainKt"
        javaHome = runtime
        jvmArgs += vm
        if (!windows) jvmArgs += listOf("--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED", "-XX:TrimNativeHeapInterval=30000")
        nativeDistributions {
            targetFormats(TargetFormat.AppImage, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "gruvi"
            packageVersion = version.toString()
            description = "Player de YouTube Music"
            vendor = "gruvi"
            licenseFile.set(rootProject.file("../LICENSE"))
            appResourcesRootDir.set(layout.buildDirectory.dir("native"))
            modules(
                "java.instrument",
                "java.management",
                "java.naming",
                "java.sql",
                "jdk.crypto.ec",
                "jdk.httpserver",
                "jdk.localedata",
                "jdk.net",
                "jdk.security.auth",
                "jdk.unsupported",
            )
            linux {
                iconFile.set(project.file("icon.png"))
                shortcut = true
                menuGroup = "AudioVideo;Audio;Player"
                appCategory = "sound"
                debMaintainer = "valb-mig <valb-mig@users.noreply.github.com>"
                rpmLicenseType = "GPL-3.0-or-later"
            }
            windows {
                iconFile.set(project.file("icon.ico"))
            }
        }
        buildTypes.release.proguard {
            isEnabled.set(false)
        }
    }
}

val skia =
    configurations.runtimeClasspath.get().copyRecursive().apply {
        dependencies.add(project.dependencies.create("org.jetbrains.compose.desktop:desktop-jvm-windows-x64:${libs.versions.cmp.get()}"))
    }

val launcher =
    tasks.register("launcher") {
        val out = layout.buildDirectory.file("launcher/gruvi.cmd")
        val line = vm.joinToString(" ")
        inputs.property("line", line)
        outputs.file(out)
        doLast {
            val cmd =
                listOf(
                    "@echo off",
                    "set java=%~dp0..\\jre\\bin\\java.exe",
                    "if not exist \"%java%\" set java=java",
                    "\"%java%\" $line \"-Dcompose.application.resources.dir=%~dp0native\" -cp \"%~dp0lib\\*\" gruvi.app.MainKt %*",
                )
            out.get().asFile.writeText(cmd.joinToString("\r\n", postfix = "\r\n"))
        }
    }

tasks.register<Sync>("windows") {
    into(providers.gradleProperty("into").orElse(layout.buildDirectory.dir("windows").map { it.asFile.path }))
    from(launcher)
    into("lib") {
        from(tasks.jar)
        from(skia)
    }
    into("native") { from(layout.buildDirectory.dir("native/windows-x64")) }
}
