package gruvi.eq

enum class Preset(
    val curve: Curve,
) {
    Flat(Curve.Flat),
    Bass(Curve.of(6, 3, 0, 0, 0)),
    Voice(Curve.of(-2, 0, 3, 4, 1)),
    Treble(Curve.of(0, 0, 0, 3, 6)),
}
