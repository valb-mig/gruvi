package gruvi.tint

data class Tint(
    val tone: Int,
    val deep: Int,
    val light: Int,
) {
    companion object {
        fun of(px: IntArray): Tint? {
            val pts = px.filter { (it ushr 24) > 200 }.map(Lab::of).filter { it.l in 0.08..0.95 }
            if (pts.size < 16) return null
            val groups = groups(pts)
            val big = groups.filter { it.second >= pts.size * 0.06 }.ifEmpty { groups }
            val vivid = big.maxBy { it.first.c }.first
            val tone = if (vivid.c < 0.03) big.maxBy { it.second }.first else vivid
            val deep = groups.maxBy { it.second }.first
            return Tint(tone.fit(0.40, 0.55, 0.16).argb(), deep.fit(0.14, 0.20, 0.06).argb(), tone.fit(0.80, 0.88, 0.12).argb())
        }

        internal fun groups(pts: List<Lab>): List<Pair<Lab, Int>> {
            val sorted = pts.sortedBy { it.l }
            var centers = List(K) { sorted[(it * (sorted.size - 1)) / (K - 1)] }
            var owner = IntArray(pts.size)
            repeat(ROUNDS) {
                owner = IntArray(pts.size) { i -> centers.indices.minBy { far(pts[i], centers[it]) } }
                centers =
                    centers.indices.map { k ->
                        val mine = pts.filterIndexed { i, _ -> owner[i] == k }
                        if (mine.isEmpty()) {
                            centers[k]
                        } else {
                            Lab(
                                mine.sumOf { it.l } / mine.size, mine.sumOf { it.a } / mine.size,
                                mine.sumOf { it.b } / mine.size,
                            )
                        }
                    }
            }
            return centers.indices.map { k -> centers[k] to owner.count { it == k } }.filter { it.second > 0 }
        }

        private fun far(
            x: Lab,
            y: Lab,
        ): Double {
            val dl = x.l - y.l
            val da = x.a - y.a
            val db = x.b - y.b
            return dl * dl + da * da + db * db
        }

        private const val K = 6
        private const val ROUNDS = 8
    }
}
