package gruvi.ui.kit

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import gruvi.app.R

@Composable
fun Logo(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.27f))) {
        Image(painterResource(R.mipmap.ic_launcher_bg), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Image(painterResource(R.mipmap.ic_launcher_fg), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
    }
}
