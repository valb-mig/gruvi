package gruvi.ui.kit

import androidx.compose.ui.graphics.painter.BitmapPainter
import org.jetbrains.compose.resources.decodeToImageBitmap

fun bitmap(path: String): BitmapPainter =
    BitmapPainter(
        Kit::class.java
            .getResourceAsStream(path)!!
            .use { it.readBytes() }
            .decodeToImageBitmap(),
    )

val logo: BitmapPainter by lazy { bitmap("/icon.png") }
