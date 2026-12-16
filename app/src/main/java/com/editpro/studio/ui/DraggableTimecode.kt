package com.editpro.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.editpro.studio.model.formatTimecode

@Composable
fun DraggableTimecode(
    seconds: Double,
    onDelta: (Double) -> Unit,
    modifier: Modifier = Modifier,
    secondsPerDp: Double = 0.02,
    color: Color = LocalEditProPalette.current.accent,
    fontSize: TextUnit = 12.sp,
    background: Color = Color.Transparent,
    enabled: Boolean = true,
    onDragStart: () -> Unit = {}
) {
    val palette = LocalEditProPalette.current
    var dragging by remember { mutableStateOf(false) }
    val latestOnDelta by rememberUpdatedState(onDelta)
    val latestSecPerDp by rememberUpdatedState(secondsPerDp)
    val latestOnDragStart by rememberUpdatedState(onDragStart)

    Text(
        text = formatTimecode(seconds),
        color = if (enabled) color else color.copy(alpha = 0.45f),
        fontSize = fontSize,
        fontFamily = FontFamily.Monospace,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (dragging) palette.accentSoft else background)
            .border(
                width = 0.75.dp,
                color = if (dragging) palette.accent else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragging = true
                                latestOnDragStart()
                            },
                            onDragEnd = { dragging = false },
                            onDragCancel = { dragging = false }
                        ) { change, dragAmount ->
                            change.consume()
                            val dp = dragAmount / density
                            if (dp != 0f) latestOnDelta(dp * latestSecPerDp)
                        }
                    }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 7.dp, vertical = 3.dp)
    )
}
