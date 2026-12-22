package btm.m.auraplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Compatibility sheet for v1.0.1 (main branch AuraActionSheet does not exist here).
@Composable
internal fun AuraActionSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    dismissEnabled: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    containerColor: Color = Color.Unspecified,
    initiallyExpanded: Boolean = false,
    contentPadding: PaddingValues? = null,
    spaceShortContent: Boolean = false,
    summary: String? = null,
    showCloseButton: Boolean = false,
    enableDropdownNavigation: Boolean = false,
    compactControls: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val light = MiuixTheme.colorScheme.surface.luminance() > .5f
    val surface = if (containerColor != Color.Unspecified) containerColor
        else if (light) Color(0xFFF5F5F5) else Color(0xFF202022)
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    OverlayBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        backgroundColor = Color.Transparent,
        modifier = Modifier.clip(shape).background(surface, shape),
        insideMargin = DpSize(0.dp, 0.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(contentPadding ?: PaddingValues(bottom = 12.dp))
        ) {
            if (title != null) {
                Text(
                    title,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            content()
        }
    }
}
