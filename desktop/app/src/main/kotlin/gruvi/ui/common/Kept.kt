package gruvi.ui.common

import gruvi.ui.Shell
import gruvi.ui.res.R
import gruvi.ui.res.kept
import org.jetbrains.compose.resources.getString
import java.io.File

suspend fun kept(
    shell: Shell,
    f: File,
) {
    shell.note = getString(R.string.kept, f.parent.replace(System.getProperty("user.home"), "~"))
}
