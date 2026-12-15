package gruvi.infra.os

import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File
import javax.imageio.ImageIO

object Clip {
    fun text(s: String): Boolean = put { StringSelection(s) }

    fun image(png: ByteArray): Boolean = put { Item(DataFlavor.imageFlavor, ImageIO.read(png.inputStream())!!) }

    fun file(f: File): Boolean = put { Item(DataFlavor.javaFileListFlavor, listOf(f)) }

    private fun put(item: () -> Transferable): Boolean =
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(item(), null)
            true
        }.getOrDefault(false)

    private class Item(
        private val flavor: DataFlavor,
        private val data: Any,
    ) : Transferable {
        override fun getTransferDataFlavors() = arrayOf(flavor)

        override fun isDataFlavorSupported(f: DataFlavor) = f == flavor

        override fun getTransferData(f: DataFlavor): Any = if (f == flavor) data else throw UnsupportedFlavorException(f)
    }
}
