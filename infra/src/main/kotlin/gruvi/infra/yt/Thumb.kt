package gruvi.infra.yt

object Thumb {
    private val google = Regex("=(w\\d+-h\\d+|s\\d+)[^/]*$")
    private val ytimg = Regex("/(default|mqdefault|hqdefault|sddefault|maxresdefault|hq720)\\.(jpg|webp).*$")

    fun at(url: String, px: Int): String =
        when {
            google.containsMatchIn(url) -> url.replace(google, "=w$px-h$px-l90-rj")
            ytimg.containsMatchIn(url) -> url.replace(ytimg, if (px <= 320) "/mqdefault.jpg" else "/hqdefault.jpg")
            else -> url
        }
}
