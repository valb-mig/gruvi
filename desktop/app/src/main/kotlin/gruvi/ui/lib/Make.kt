package gruvi.ui.lib

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gruvi.infra.os.Dirs
import gruvi.lib.Playlist
import gruvi.track.Art
import gruvi.ui.LocalGraph
import gruvi.ui.kit.Action
import gruvi.ui.kit.Btn
import gruvi.ui.kit.Cover
import gruvi.ui.kit.Field
import gruvi.ui.kit.Icons
import gruvi.ui.kit.Kit
import gruvi.ui.kit.LocalSheets
import gruvi.ui.kit.Radius
import gruvi.ui.kit.Slate
import gruvi.ui.kit.Space
import gruvi.ui.kit.T
import gruvi.ui.kit.glass
import gruvi.ui.kit.rim
import gruvi.ui.kit.tap
import gruvi.ui.res.R
import gruvi.ui.res.cancel
import gruvi.ui.res.create
import gruvi.ui.res.list_name
import gruvi.ui.res.make_keys
import gruvi.ui.res.make_sub
import gruvi.ui.res.new_list
import gruvi.ui.res.photo_pick
import gruvi.ui.res.rename
import gruvi.ui.res.rename_keys
import gruvi.ui.res.save
import gruvi.ui.share.pick
import gruvi.util.soft
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Image
import java.io.File
import java.net.URI

private val FACE = 136.dp
private val face = RoundedCornerShape(Radius.l)

private val title
    @Composable get() = Kit.t.big.copy(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp)

private val stamp
    @Composable get() = Kit.t.big.copy(fontSize = 19.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)

@Composable
fun Make(
    seed: String = "",
    art: Art? = null,
    made: suspend (Playlist.Id) -> Unit = {},
    rename: ((String) -> Unit)? = null,
) {
    val g = LocalGraph.current
    val sheets = LocalSheets.current
    val ask = stringResource(R.string.photo_pick)
    val focus = remember { FocusRequester() }
    var name by remember { mutableStateOf(seed) }
    var photo by remember { mutableStateOf<ByteArray?>(null) }
    val pic = remember(photo) { photo?.let { soft { Image.makeFromEncoded(it).toComposeImageBitmap() } } }
    val fresh = rename == null
    val go = {
        val n = name.trim()
        if (n.isNotEmpty()) {
            if (rename != null) {
                rename(n)
            } else {
                val bytes = photo
                g.bg.launch {
                    val id = g.lib.make(n)
                    bytes?.let { g.lib.cover(id, it) }
                    made(id)
                }
            }
            sheets.close()
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.padding(horizontal = Space.xl, vertical = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            Box(Modifier.size(FACE).clip(face)) {
                when {
                    pic != null -> Image(pic, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    art != null -> Cover(art, FACE, round = Radius.l)
                    else -> {
                        Slate()
                        T(
                            name.trim().ifEmpty { stringResource(R.string.new_list) },
                            Modifier.align(Alignment.BottomStart).padding(Space.m),
                            style = stamp,
                            color = if (name.isBlank()) Kit.c.faint else Kit.c.text,
                            lines = 3,
                        )
                    }
                }
                if (fresh) {
                    Btn(Icons.Image, {
                        pick(ask, IMAGES, Dirs.user("PICTURES", "Pictures"))?.let { u -> photo = File(URI(u)).readBytes() }
                    }, Modifier.align(Alignment.TopEnd).padding(Space.s), 32.dp, 16.dp, bg = glass)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                T(
                    stringResource(if (fresh) R.string.new_list else R.string.rename),
                    style = Kit.t.sub.copy(fontWeight = FontWeight.SemiBold),
                    color = Kit.c.sub,
                )
                Field(
                    name,
                    { name = it },
                    stringResource(R.string.list_name),
                    Modifier.fillMaxWidth().drawBehind {
                        drawLine(rim, Offset(0f, size.height), Offset(size.width, size.height), 1.5.dp.toPx())
                    },
                    focus,
                    icon = false,
                    big = true,
                    style = title,
                    onDone = go,
                )
                if (fresh) T(stringResource(R.string.make_sub), style = Kit.t.sub, color = Kit.c.faint, lines = 2)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            T(
                stringResource(if (fresh) R.string.make_keys else R.string.rename_keys),
                Modifier.weight(1f),
                style = Kit.t.tiny,
                color = Kit.c.faint,
            )
            T(
                stringResource(R.string.cancel),
                Modifier.tap(press = 0.98f) { sheets.close() }.padding(horizontal = Space.l, vertical = Space.s),
                style = Kit.t.strong.copy(fontWeight = FontWeight.SemiBold),
                color = Kit.c.sub,
            )
            Action(stringResource(if (fresh) R.string.create else R.string.save), go, main = true)
        }
    }
}
