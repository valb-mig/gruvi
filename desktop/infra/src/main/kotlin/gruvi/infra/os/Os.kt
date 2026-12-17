package gruvi.infra.os

object Os {
    val windows = System.getProperty("os.name").orEmpty().startsWith("Windows")
    val exe: String? = System.getProperty("jpackage.app-path") ?: ProcessHandle.current().info().command().orElse(null)
}
