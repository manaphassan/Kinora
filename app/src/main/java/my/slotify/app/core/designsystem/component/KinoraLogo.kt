package my.slotify.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import my.slotify.app.R
import my.slotify.app.core.designsystem.theme.LocalThemeIsDark
import my.slotify.app.core.designsystem.theme.SlotifyColors

@Composable
internal fun KinoraLogo(width: Dp) {
    val dark = LocalThemeIsDark.current
    val ivory = SlotifyColors.LightCanvasBase
    val evergreen = SlotifyColors.DefaultKpmSkyBlue
    BoxWithConstraints(Modifier.width(width)) {
        val compact = maxWidth < 96.dp
        val size = if (compact) minOf(32.dp, maxWidth) else maxWidth
        Icon(
            painter = painterResource(if (compact) R.drawable.kinora_symbol else R.drawable.kinora_logo),
            contentDescription = stringResource(R.string.app_name),
            tint = if (dark) ivory else evergreen,
            modifier = Modifier.size(size, if (compact) size else size * 0.4f)
                .background(if (dark) evergreen else ivory)
        )
    }
}
