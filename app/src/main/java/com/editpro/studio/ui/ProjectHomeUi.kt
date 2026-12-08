package com.editpro.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.editpro.studio.model.formatTimecode
import com.editpro.studio.viewmodel.EditorUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectHomeScreen(
    state: EditorUiState,
    onNewProject: () -> Unit,
    onOpenProject: () -> Unit,
    onContinue: () -> Unit,
    onRemoveRecent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditProPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(24.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(20.dp))
                .padding(28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppWordmark(title = "Edit Pro")
                Text(
                    text = "STUDIO",
                    color = palette.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Projects",
                    color = palette.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = "Start a new timeline or open a saved project.",
                    color = palette.muted,
                    fontSize = 12.5.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InspectorActionButton(
                    text = "New Project",
                    isPrimary = true,
                    modifier = Modifier.weight(1f),
                    onClick = onNewProject
                )
                InspectorActionButton(
                    text = "Open Project…",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenProject
                )
            }

            if (state.clips.isNotEmpty() || state.assets.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft)
                        .border(0.75.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onContinue)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.projectName.ifBlank { "Untitled Project" },
                            color = palette.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.clips.size} clips · ${formatTimecode(state.durationSec)}",
                            color = palette.muted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = "Resume →",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("RECENT")
                if (state.recentProjects.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceSubtle)
                            .border(0.75.dp, palette.line, RoundedCornerShape(12.dp))
                            .padding(vertical = 22.dp, horizontal = 16.dp)
                    ) {
                        Text(
                            text = "No recent projects yet",
                            color = palette.muted,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        state.recentProjects.forEach { rp ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surfaceSubtle)
                                    .border(0.75.dp, palette.line, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rp.name,
                                        color = palette.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${rp.clipCount} clips · ${formatTimecode(rp.durationSec)} · ${formatRecentTime(rp.savedAtEpochMs)}",
                                        color = palette.muted,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                InspectorActionButton(
                                    text = "Open",
                                    modifier = Modifier.width(74.dp),
                                    onClick = onOpenProject
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                InspectorActionButton(
                                    text = "Remove",
                                    modifier = Modifier.width(80.dp),
                                    onClick = { onRemoveRecent(rp.name) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            InspectorActionButton(text = "Open Editor", onClick = onContinue)
        }
    }
}

private fun formatRecentTime(epochMs: Long): String {
    if (epochMs <= 0L) return "earlier"
    val minutes = (System.currentTimeMillis() - epochMs) / 60_000L
    return when {
        minutes < 1L -> "just now"
        minutes < 60L -> "${minutes}m ago"
        minutes < 1_440L -> "${minutes / 60L}h ago"
        minutes < 10_080L -> "${minutes / 1_440L}d ago"
        else -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(epochMs))
    }
}
