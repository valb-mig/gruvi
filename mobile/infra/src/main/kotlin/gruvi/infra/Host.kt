package gruvi.infra

import androidx.media3.common.util.UnstableApi
import gruvi.infra.media.Parts
import gruvi.jvm.backup.Backup
import gruvi.mix.Chef
import gruvi.mix.Mixes

@UnstableApi
interface Host {
    val parts: Parts
    val chef: Chef
    val mixes: Mixes
    val backup: Backup

    fun wall()
}
