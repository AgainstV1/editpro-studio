package com.editpro.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun rememberIsCompact(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp < 600 || configuration.screenHeightDp < 480
}

@Composable
fun rememberDialogMaxHeight(): Dp = LocalConfiguration.current.screenHeightDp.dp * 0.86f

enum class MobilePane(val label: String) {
    Library("Media"),
    Preview("Preview"),
    Inspector("Inspector")
}

@Composable
fun MobilePaneSwitcher(
    active: MobilePane,
    onSelect: (MobilePane) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditProPalette.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(palette.panel)
            .border(0.5.dp, palette.line)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        MobilePane.entries.forEach { pane ->
            val selected = pane == active
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) palette.accent else Color.Transparent)
                    .clickable { onSelect(pane) }
            ) {
                Text(
                    text = pane.label,
                    color = if (selected) palette.accentContent else palette.muted,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}
