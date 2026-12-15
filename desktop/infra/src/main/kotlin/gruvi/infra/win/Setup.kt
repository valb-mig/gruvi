package gruvi.infra.win

object Setup {
    fun hook(args: Array<String>): Boolean {
        val h = args.firstOrNull { it.startsWith("--veloapp-") } ?: return false
        if (h == "--veloapp-uninstall") Scheme.unbind()
        return true
    }
}
