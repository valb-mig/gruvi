package gruvi.app

import gruvi.infra.os.Os

object Again {
    fun spawn() {
        val h = ProcessHandle.current().info()
        val line = listOfNotNull(h.command().orElse(null)) + h.arguments().orElse(emptyArray())
        runCatching {
            ProcessBuilder(if (Os.windows) windows(line) else linux(line))
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start()
        }
    }

    private fun linux(line: List<String>): List<String> {
        val cmd = line.joinToString(" ") { "'" + it.replace("'", "'\\''") + "'" }
        return listOf("setsid", "-f", "sh", "-c", "sleep 1.5; exec $cmd")
    }

    private fun windows(line: List<String>): List<String> {
        val q = line.map { "'" + it.replace("'", "''") + "'" }
        val args = q.drop(1).takeIf { it.isNotEmpty() }?.joinToString(",", " -ArgumentList ").orEmpty()
        val script = "Start-Sleep -Milliseconds 1500; Start-Process ${q.first()}$args"
        return listOf("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command", script)
    }
}
