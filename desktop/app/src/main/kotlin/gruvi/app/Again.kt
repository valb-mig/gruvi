package gruvi.app

object Again {
    fun spawn() {
        val h = ProcessHandle.current().info()
        val line =
            (listOfNotNull(h.command().orElse(null)) + h.arguments().orElse(emptyArray()))
                .joinToString(" ") { "'" + it.replace("'", "'\\''") + "'" }
        ProcessBuilder("setsid", "-f", "sh", "-c", "sleep 1.5; exec $line")
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
    }
}
