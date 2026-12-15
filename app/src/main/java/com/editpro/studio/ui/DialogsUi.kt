package com.editpro.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.editpro.studio.model.ClipMenuAction
import com.editpro.studio.model.ExportSettings
import com.editpro.studio.model.PresetCatalog
import com.editpro.studio.model.formatFileSize
import com.editpro.studio.model.formatTimecode
import com.editpro.studio.viewmodel.EditorUiState
import kotlin.math.roundToInt

@Composable
fun ExportVideoDialog(
    state: EditorUiState,
    onDismiss: () -> Unit,
    onUpdateSettings: ((ExportSettings) -> ExportSettings) -> Unit,
    onStartExport: () -> Unit,
    onQueueExport: () -> Unit,
    onRunQueue: () -> Unit,
    onOpenExport: (String) -> Unit = {},
    onShareExport: (String) -> Unit = {},
    onCancelExport: () -> Unit = {}
) {
    val palette = LocalEditProPalette.current
    val es = state.exportSettings
    var showOptions by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text("Export Video", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

            val exportedPath = state.lastExportedFilePath
            val exportedInfo = remember(exportedPath) {
                exportedPath?.let { p ->
                    val f = java.io.File(p)
                    if (f.exists()) f.name to f.length() else null
                }
            }
            val justFinished = !state.isExporting && state.exportProgressPct >= 100 &&
                exportedPath != null && exportedInfo != null

            if (!justFinished) {
                val aspectLabel = when (es.aspect) {
                    "portrait" -> "9:16"
                    "square" -> "1:1"
                    "classic" -> "4:3"
                    else -> "16:9"
                }
                val resLabel = when (es.resolution) {
                    "854x480" -> "480p"
                    "1920x1080" -> "1080p"
                    else -> "720p"
                }
                Text(
                    "$resLabel · ${es.fps} fps · $aspectLabel · ${formatTimecode(state.durationSec)}",
                    color = palette.muted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )

                if (showOptions) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SectionHeader("ASPECT RATIO")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("landscape" to "16:9", "portrait" to "9:16", "square" to "1:1", "classic" to "4:3").forEach { (id, lbl) ->
                                InspectorChip(lbl, selected = es.aspect == id) {
                                    onUpdateSettings { it.copy(aspect = id) }
                                }
                            }
                        }
                        SectionHeader("RESOLUTION")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("854x480" to "480p", "1280x720" to "720p", "1920x1080" to "1080p").forEach { (res, lbl) ->
                                InspectorChip(lbl, selected = es.resolution == res) {
                                    onUpdateSettings { it.copy(resolution = res) }
                                }
                            }
                        }
                        SectionHeader("FRAME RATE")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(24, 25, 30, 60).forEach { fps ->
                                InspectorChip("${fps}fps", selected = es.fps == fps) {
                                    onUpdateSettings { it.copy(fps = fps) }
                                }
                            }
                        }
                        InspectorSlider("Quality (CRF)", "${es.crf}", es.crf.toFloat(), 18f..32f) { v ->
                            onUpdateSettings { it.copy(crf = v.roundToInt()) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = es.androidLowRamGuard,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(androidLowRamGuard = v) } }
                            )
                            Text("Low-memory guard", color = palette.text, fontSize = 11.5.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            InspectorActionButton("Add to Queue", modifier = Modifier.weight(1f), onClick = onQueueExport)
                            InspectorActionButton("Run Queue (${state.renderQueue.size})", modifier = Modifier.weight(1f), onClick = onRunQueue)
                        }
                    }
                }

                if (state.isExporting) {
                    LinearProgressIndicator(
                        progress = { (state.exportProgressPct / 100f).coerceIn(0f, 1f) },
                        color = palette.accent,
                        trackColor = palette.controlBg,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp))
                    )
                    Text(state.exportStatusText, color = palette.muted, fontSize = 11.sp, maxLines = 2)
                } else if (state.exportStatusText.isNotBlank() && state.exportStatusText != "Ready to export") {
                    val isError = state.exportStatusText.startsWith("Export failed", ignoreCase = true) ||
                        state.exportStatusText.contains("cancelled", ignoreCase = true)
                    Text(
                        text = state.exportStatusText,
                        color = if (isError) palette.red else palette.muted,
                        fontSize = 11.sp,
                        maxLines = 3
                    )
                }
            }

            if (justFinished && exportedPath != null && exportedInfo != null) {
                val galleryAdded = state.exportStatusText.contains("Added to Photos", ignoreCase = true)
                Text(
                    text = if (galleryAdded) "Saved to Photos" else "Export complete",
                    color = palette.green,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${exportedInfo.first} · ${formatFileSize(exportedInfo.second)}",
                    color = palette.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!galleryAdded && state.exportStatusText.isNotBlank()) {
                    Text(
                        text = state.exportStatusText,
                        color = palette.muted,
                        fontSize = 10.5.sp,
                        maxLines = 2
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    InspectorActionButton("Close", modifier = Modifier.weight(1f), onClick = onDismiss)
                    InspectorActionButton("Open", modifier = Modifier.weight(1f)) {
                        onOpenExport(exportedPath)
                    }
                    InspectorActionButton("Share", isPrimary = true, modifier = Modifier.weight(1f)) {
                        onShareExport(exportedPath)
                    }
                }
            }

            if (!justFinished) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (state.isExporting) {
                        InspectorActionButton(
                            text = "Cancel Export",
                            modifier = Modifier.weight(1f),
                            onClick = onCancelExport
                        )
                    } else {
                        InspectorActionButton(
                            text = if (showOptions) "Hide Options" else "Options",
                            modifier = Modifier.weight(1f)
                        ) { showOptions = !showOptions }
                        InspectorActionButton(
                            text = "Export",
                            isPrimary = true,
                            modifier = Modifier.weight(1f),
                            onClick = onStartExport
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditingToolsDialog(
    state: EditorUiState,
    onDismiss: () -> Unit,
    onOpenPresets: () -> Unit,
    onSetRangeIn: () -> Unit,
    onSetRangeOut: () -> Unit,
    onAddMarker: () -> Unit,
    onOpenSolidModal: () -> Unit,
    onImportSrtClick: () -> Unit,
    onDuplicate: () -> Unit,
    onRippleDelete: () -> Unit,
    onMoveToPlayhead: () -> Unit,
    onNudgeBack: () -> Unit,
    onNudgeForward: () -> Unit,
    onPrevMarker: () -> Unit,
    onNextMarker: () -> Unit,
    onToggleSafeGuides: () -> Unit,
    onToggleChecker: () -> Unit,
    onHealthScan: () -> Unit,
    onSelectNext: () -> Unit,
    onSelectPrev: () -> Unit,
    onClearTimeline: () -> Unit,
    onToggleSnap: () -> Unit,
    onToggleAutoFit: () -> Unit,
    onToggleCompact: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onOpenClipMenu: () -> Unit,
    onToggleScrubFollow: () -> Unit,
    onOpenAgentAccess: () -> Unit,
    onOpenAgentChat: () -> Unit
) {
    val palette = LocalEditProPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = minOf(560.dp, rememberDialogMaxHeight()))
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tools", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("✕", color = palette.muted, modifier = Modifier.clickable(onClick = onDismiss).padding(6.dp))
            }

            SectionHeader("STUDIO")
            InspectorActionButton("AI Assistant", isPrimary = true) {
                onDismiss(); onOpenAgentChat()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Preset Packs", modifier = Modifier.weight(1f)) {
                    onDismiss(); onOpenPresets()
                }
                InspectorActionButton("Shortcuts", modifier = Modifier.weight(1f)) {
                    onDismiss(); onOpenShortcuts()
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Full Screen", modifier = Modifier.weight(1f)) {
                    onDismiss(); onToggleFullscreen()
                }
                InspectorActionButton("Clip Menu", modifier = Modifier.weight(1f)) {
                    onDismiss(); onOpenClipMenu()
                }
            }
            InspectorActionButton(
                if (state.mcpRunning) "MCP Server: Running" else "MCP Server"
            ) { onDismiss(); onOpenAgentAccess() }

            SectionHeader("TIMELINE")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("+ Solid Colour", modifier = Modifier.weight(1f)) { onDismiss(); onOpenSolidModal() }
                InspectorActionButton("Import SRT", modifier = Modifier.weight(1f)) { onDismiss(); onImportSrtClick() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Add Marker", modifier = Modifier.weight(1f)) { onDismiss(); onAddMarker() }
                InspectorActionButton("Move to Playhead", modifier = Modifier.weight(1f)) { onDismiss(); onMoveToPlayhead() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Set Export In", modifier = Modifier.weight(1f)) { onDismiss(); onSetRangeIn() }
                InspectorActionButton("Set Export Out", modifier = Modifier.weight(1f)) { onDismiss(); onSetRangeOut() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Duplicate", modifier = Modifier.weight(1f)) { onDismiss(); onDuplicate() }
                InspectorActionButton("Ripple Delete", modifier = Modifier.weight(1f)) { onDismiss(); onRippleDelete() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Nudge −0.5s", modifier = Modifier.weight(1f)) { onNudgeBack() }
                InspectorActionButton("Nudge +0.5s", modifier = Modifier.weight(1f)) { onNudgeForward() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Prev Marker", modifier = Modifier.weight(1f)) { onPrevMarker() }
                InspectorActionButton("Next Marker", modifier = Modifier.weight(1f)) { onNextMarker() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Prev Clip", modifier = Modifier.weight(1f)) { onSelectPrev() }
                InspectorActionButton("Next Clip", modifier = Modifier.weight(1f)) { onSelectNext() }
            }

            SectionHeader("PREFERENCES")
            InspectorActionButton("Cursor Scrub: ${if (state.scrubFollow) "On" else "Off"}", onClick = onToggleScrubFollow)
            InspectorActionButton("Magnetic Snapping: ${if (state.magneticSnap) "On" else "Off"}", onClick = onToggleSnap)
            InspectorActionButton("Auto-Fit Timeline: ${if (state.timelineAutoFit) "On" else "Off"}", onClick = onToggleAutoFit)
            InspectorActionButton("Compact Rows: ${if (state.timelineCompact) "On" else "Off"}", onClick = onToggleCompact)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Safe Guides", modifier = Modifier.weight(1f), onClick = onToggleSafeGuides)
                InspectorActionButton("Checkerboard", modifier = Modifier.weight(1f), onClick = onToggleChecker)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Health Scan", modifier = Modifier.weight(1f)) { onDismiss(); onHealthScan() }
                InspectorActionButton("Clear Timeline", modifier = Modifier.weight(1f)) { onDismiss(); onClearTimeline() }
            }
        }
    }
}

@Composable
fun SolidColorClipDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Double) -> Unit
) {
    val palette = LocalEditProPalette.current
    var name by remember { mutableStateOf("Solid #3B82F6") }
    var hex by remember { mutableStateOf("#3B82F6") }
    var durText by remember { mutableStateOf("5.0") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text("Solid Colour Clip", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("#3B82F6", "#EF4444", "#22C55E", "#F59E0B", "#A855F7", "#111216").forEach { colHex ->
                    val col = Color(android.graphics.Color.parseColor(colHex))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(if (hex == colHex) 2.dp else 0.75.dp, Color.White, CircleShape)
                            .clickable {
                                hex = colHex
                                name = "Solid $colHex"
                            }
                    )
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Clip name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = durText, onValueChange = { durText = it }, label = { Text("Duration (s)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                InspectorActionButton("Cancel", modifier = Modifier.width(88.dp), onClick = onDismiss)
                Spacer(modifier = Modifier.width(8.dp))
                InspectorActionButton("Add Clip", isPrimary = true, modifier = Modifier.width(120.dp)) {
                    onCreate(name, hex, durText.toDoubleOrNull() ?: 5.0)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PresetPacksHubDialog(
    state: EditorUiState,
    onDismiss: () -> Unit,
    onSaveStylePreset: (String) -> Unit,
    onSaveEquipmentRig: (String) -> Unit,
    onLoadExpansionPack: () -> Unit,
    onHotImportJson: (String) -> Unit,
    onApplyMotion: (String) -> Unit,
    onApplyEquipmentRig: (String) -> Unit,
    onApplyAudioGear: (String) -> Unit,
    onExportBundleClick: () -> Unit
) {
    val palette = LocalEditProPalette.current
    var pasteJson by remember { mutableStateOf("") }
    var newPresetName by remember { mutableStateOf("Custom Look") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = minOf(580.dp, rememberDialogMaxHeight()))
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Preset Packs", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Import, export, and apply looks, motions, rigs, and audio presets.",
                color = palette.muted,
                fontSize = 11.5.sp
            )

            OutlinedTextField(
                value = newPresetName,
                onValueChange = { newPresetName = it },
                label = { Text("Preset name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Save Look", modifier = Modifier.weight(1f)) { onSaveStylePreset(newPresetName) }
                InspectorActionButton("Save Rig", modifier = Modifier.weight(1f)) { onSaveEquipmentRig(newPresetName) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InspectorActionButton("Load Expansion Pack", isPrimary = true, modifier = Modifier.weight(1f), onClick = onLoadExpansionPack)
                InspectorActionButton("Export Bundle", modifier = Modifier.weight(1f), onClick = onExportBundleClick)
            }

            OutlinedTextField(
                value = pasteJson,
                onValueChange = { pasteJson = it },
                label = { Text("Paste preset JSON") },
                modifier = Modifier.fillMaxWidth()
            )
            if (pasteJson.isNotBlank()) {
                InspectorActionButton("Import JSON", isPrimary = true) {
                    onHotImportJson(pasteJson)
                    pasteJson = ""
                }
            }

            PresetCatalog.motionCollections.forEach { (groupName, motions) ->
                SectionHeader("$groupName (${motions.size})")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    motions.forEach { m ->
                        InspectorChip(m, selected = false) { onApplyMotion(m) }
                    }
                }
            }

            SectionHeader("CAMERA RIGS (${state.allEquipmentRigs.size})")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                state.allEquipmentRigs.keys.forEach { rName ->
                    InspectorChip(rName, selected = false) { onApplyEquipmentRig(rName) }
                }
            }

            SectionHeader("AUDIO MASTERING (${state.allAudioGear.size})")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                state.allAudioGear.keys.forEach { aName ->
                    InspectorChip(aName, selected = false) { onApplyAudioGear(aName) }
                }
            }

            InspectorActionButton("Done", isPrimary = true, onClick = onDismiss)
        }
    }
}

@Composable
fun AlertSheetDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    val palette = LocalEditProPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text(title, color = palette.text, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
            Text(message, color = palette.muted, fontSize = 12.5.sp)
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                InspectorActionButton("OK", isPrimary = true, modifier = Modifier.width(88.dp), onClick = onDismiss)
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalEditProPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text(title, color = palette.text, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
            Text(message, color = palette.muted, fontSize = 12.5.sp)
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                InspectorActionButton("Cancel", modifier = Modifier.width(92.dp), onClick = onDismiss)
                Spacer(modifier = Modifier.width(8.dp))
                InspectorActionButton(confirmLabel, isPrimary = true, modifier = Modifier.width(132.dp), onClick = onConfirm)
            }
        }
    }
}

@Composable
fun ClipMenuSettingsDialog(
    state: EditorUiState,
    onToggle: (String) -> Unit,
    onMove: (String, Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalEditProPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(18.dp)
        ) {
            Text("Clip Menu", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SectionHeader("ENABLED")
                state.clipMenuOrder.forEachIndexed { index, id ->
                    val action = ClipMenuAction.fromId(id) ?: return@forEachIndexed
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.controlBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = action.label,
                            color = palette.text,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (index > 0) MenuMiniButton("↑") { onMove(id, -1) }
                        if (index < state.clipMenuOrder.lastIndex) MenuMiniButton("↓") { onMove(id, 1) }
                        MenuMiniButton("✕") { onToggle(id) }
                    }
                }
                if (state.clipMenuOrder.isEmpty()) {
                    Text("No actions enabled.", color = palette.muted, fontSize = 11.5.sp)
                }

                SectionHeader("AVAILABLE")
                ClipMenuAction.entries.filter { it.id !in state.clipMenuOrder }.forEach { action ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = action.label,
                            color = palette.muted,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        MenuMiniButton("+") { onToggle(action.id) }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                InspectorActionButton("Reset Defaults", modifier = Modifier.weight(1f), onClick = onReset)
                InspectorActionButton("Done", isPrimary = true, modifier = Modifier.weight(1f), onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun MenuMiniButton(label: String, onClick: () -> Unit) {
    val palette = LocalEditProPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(palette.panel2)
            .border(0.5.dp, palette.line, RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Text(label, color = palette.text, fontSize = 11.5.sp)
    }
}

@Composable
fun AgentAccessDialog(
    state: EditorUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRegenerate: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalEditProPalette.current
    val clipboard = LocalClipboardManager.current
    val endpoint = "http://127.0.0.1:${state.mcpPort}/mcp"

    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text("MCP Server", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Local MCP endpoint for external AI tools.",
                color = palette.muted,
                fontSize = 11.5.sp
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (state.mcpRunning) palette.green else palette.muted)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (state.mcpRunning) "Running" else "Stopped",
                    color = if (state.mcpRunning) palette.green else palette.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            SectionHeader("ENDPOINT")
            Text(endpoint, color = palette.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)

            SectionHeader("TOKEN")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.mcpToken.ifBlank { "—" },
                    color = palette.accent,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f)
                )
                InspectorActionButton("Copy", modifier = Modifier.width(80.dp)) {
                    clipboard.setText(AnnotatedString(state.mcpToken))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (state.mcpRunning) {
                    InspectorActionButton("Stop", modifier = Modifier.weight(1f), onClick = onStop)
                } else {
                    InspectorActionButton("Start", isPrimary = true, modifier = Modifier.weight(1f), onClick = onStart)
                }
                InspectorActionButton("Regenerate", modifier = Modifier.weight(1f), onClick = onRegenerate)
            }

            if (state.mcpLog.isNotEmpty()) {
                SectionHeader("ACTIVITY")
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 120.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    state.mcpLog.forEach { line ->
                        Text(
                            text = line,
                            color = palette.muted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2
                        )
                    }
                }
            }

            InspectorActionButton("Done", onClick = onDismiss)
        }
    }
}

@Composable
fun ShortcutsDialog(onDismiss: () -> Unit) {
    val palette = LocalEditProPalette.current
    val entries = listOf(
        "Play / pause" to "Space",
        "Split at playhead" to "S",
        "Delete selected clips" to "Delete / Backspace",
        "Ripple delete" to "Shift+Delete",
        "Undo / redo" to "Ctrl+Z / Ctrl+Shift+Z",
        "Duplicate clip" to "Ctrl+D",
        "Add marker" to "Ctrl+M",
        "Add text clip" to "T",
        "Add video / audio / image" to "V / A / I",
        "Jump to start / end" to "Home / End",
        "Step 0.1s" to "Left / Right",
        "Toggle grade split" to "Backslash",
        "Auto-fit / compact / snap / follow" to "Ctrl+Alt+F / C / S / G",
        "New project" to "Ctrl+N",
        "Open project" to "Ctrl+O",
        "Save project" to "Ctrl+S",
        "Export video" to "Ctrl+E",
        "Import media" to "Ctrl+I",
        "Tools panel" to "Ctrl+K",
        "Preset packs" to "Ctrl+Alt+P",
        "Workspace modes" to "Alt+1 – Alt+4",
        "Toggle scopes" to "Alt+S",
        "Cursor scrub" to "Alt+F",
        "Light / dark theme" to "Alt+L",
        "Clip menu" to "Right-click / Long-press"
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.panel)
                .border(0.75.dp, palette.line, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text(
                "Shortcuts",
                color = palette.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = minOf(380.dp, rememberDialogMaxHeight()))
                    .verticalScroll(rememberScrollState())
            ) {
                entries.forEach { (label, keys) ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(palette.controlBg)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(label, color = palette.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(keys, color = palette.accent, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            InspectorActionButton("Done", isPrimary = true, onClick = onDismiss)
        }
    }
}
