package gruvi.infra.os

object Os {
    val windows = System.getProperty("os.name").orEmpty().startsWith("Windows")
}
