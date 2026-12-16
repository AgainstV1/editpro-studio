package com.editpro.studio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.editpro.studio.model.ClipFilters
import com.editpro.studio.model.InspectorTab
import com.editpro.studio.model.LookPreset
import com.editpro.studio.model.PresetCatalog
import com.editpro.studio.model.TimelineClip
import com.editpro.studio.model.TimelineEngine
import com.editpro.studio.model.TimelineTrack
import com.editpro.studio.model.formatFileSize
import com.editpro.studio.model.formatTimecode
import com.editpro.studio.viewmodel.EditorUiState
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InspectorPanel(
    state: EditorUiState,
    onSelectTab: (InspectorTab) -> Unit,
    onSnapHistory: () -> Unit,
    onUpdateClip: ((TimelineClip) -> TimelineClip) -> Unit,
    onResetClip: () -> Unit,
    onResetColor: () -> Unit,
    onResetTransform: () -> Unit,
    onApplyLook: (LookPreset) -> Unit,
    onApplyMotion: (String) -> Unit,
    onApplyEquipmentRig: (String) -> Unit,
    onApplyAudioGear: (String) -> Unit,
    onAddKeyframe: () -> Unit,
    onRemoveKeyframe: (Int) -> Unit,
    onClearKeyframes: () -> Unit,
    onSaveMotionPreset: (String) -> Unit,
    onAddVolumePoint: () -> Unit,
    onUpdateVolumePoint: (Int, Double) -> Unit,
    onRemoveVolumePoint: (Int) -> Unit,
    onClearVolumePoints: () -> Unit,
    onDetectBeats: () -> Unit,
    onToggleGradeSplit: () -> Unit,
    onCopyAttrs: () -> Unit,
    onPasteAttrs: () -> Unit,
    onDuplicateClip: () -> Unit,
    onFreezeFrame: () -> Unit,
    onRunHealthScan: () -> Unit,
    onToggleSafeGuides: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditProPalette.current
    val clip = state.selectedClip
    val scroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(palette.panel)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Panel Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Text(
                text = "INSPECTOR",
                color = palette.muted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp
            )
            SmileIconButton(
                icon = SmileIconType.RESET,
                accessibleLabel = "Reset",
                onClick = onResetClip
            )
        }

        if (clip == null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(scroll)
            ) {
                Text(
                    text = "Select a clip on the timeline to inspect and edit its properties.",
                    color = palette.muted,
                    fontSize = 12.sp
                )
                SectionHeader("PROJECT")
                InspectorActionButton("Health Scan", onClick = onRunHealthScan)
                InspectorActionButton("Safe-Area Guides", onClick = onToggleSafeGuides)
                val totalBytes = state.assets.sumOf { it.sizeBytes }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceSubtle)
                        .border(0.75.dp, palette.line, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${state.assets.size} assets · ${formatFileSize(totalBytes)}",
                        color = palette.text,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${state.clips.size} clips · ${formatTimecode(state.durationSec)}",
                        color = palette.muted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            return@Column
        }

        // 5-Tab Sticky Inspector Bar
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(palette.controlBg)
                .border(0.5.dp, palette.line, RoundedCornerShape(9.dp))
                .padding(2.dp)
        ) {
            InspectorTab.entries.forEach { tab ->
                val active = state.activeInspectorTab == tab
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (active) palette.activeControlBg else Color.Transparent)
                        .border(
                            width = if (active) 0.5.dp else 0.dp,
                            color = if (active) palette.line else Color.Transparent,
                            shape = RoundedCornerShape(7.dp)
                        )
                        .clickable { onSelectTab(tab) }
                ) {
                    Text(
                        text = tab.label,
                        color = if (active) palette.text else palette.muted,
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).verticalScroll(scroll)
        ) {
            val dur = TimelineEngine.clipDuration(clip, state.assetsById)

            when (state.activeInspectorTab) {
                InspectorTab.CLIP -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SectionHeader("${clip.track.label} · CLIP")
                        DraggableTimecode(
                            seconds = dur,
                            onDragStart = onSnapHistory,
                            onDelta = { delta ->
                                onUpdateClip { c ->
                                    val speed = c.speed.coerceIn(0.25, 4.0)
                                    c.copy(trimOut = (c.trimOut + delta * speed).coerceAtLeast(c.trimIn + 0.1))
                                }
                            },
                            secondsPerDp = 0.02,
                            color = palette.accent,
                            fontSize = 10.5.sp,
                            background = palette.accentSoft
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "START",
                            color = palette.muted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(44.dp)
                        )
                        DraggableTimecode(
                            seconds = clip.startAt,
                            onDragStart = onSnapHistory,
                            onDelta = { delta ->
                                onUpdateClip { c ->
                                    c.copy(startAt = (c.startAt + delta).coerceAtLeast(0.0))
                                }
                            },
                            secondsPerDp = 0.02,
                            color = palette.text,
                            fontSize = 11.sp,
                            background = palette.controlBg
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "END",
                            color = palette.muted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(30.dp)
                        )
                        DraggableTimecode(
                            seconds = clip.startAt + dur,
                            onDragStart = onSnapHistory,
                            onDelta = { delta ->
                                onUpdateClip { c ->
                                    val end = c.startAt + TimelineEngine.clipDuration(c, state.assetsById)
                                    val target = (end + delta).coerceAtLeast(c.startAt + 0.05)
                                    val speed = c.speed.coerceIn(0.25, 4.0)
                                    c.copy(trimOut = (c.trimOut + (target - end) * speed).coerceAtLeast(c.trimIn + 0.1))
                                }
                            },
                            secondsPerDp = 0.02,
                            color = palette.text,
                            fontSize = 11.sp,
                            background = palette.controlBg
                        )
                    }

                    OutlinedTextField(
                        value = clip.label,
                        onValueChange = { v -> onUpdateClip { it.copy(label = v) } },
                        label = { Text("Clip name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (clip.track == TimelineTrack.TEXT) {
                        OutlinedTextField(
                            value = clip.text,
                            onValueChange = { v -> onUpdateClip { it.copy(text = v) } },
                            label = { Text("Title text") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        InspectorSlider(
                            label = "Font Size",
                            valueText = "${clip.fontSize}px",
                            value = clip.fontSize.toFloat(),
                            range = 12f..140f,
                            onSnapHistory = onSnapHistory,
                            onValueChange = { v -> onUpdateClip { it.copy(fontSize = v.roundToInt()) } }
                        )
                        InspectorSlider(
                            label = "Outline Width",
                            valueText = "${clip.strokeWidth.roundToInt()}px",
                            value = clip.strokeWidth,
                            range = 0f..8f,
                            onSnapHistory = onSnapHistory,
                            onValueChange = { v -> onUpdateClip { it.copy(strokeWidth = v) } }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("top" to "Top", "center" to "Center", "bottom" to "Bottom").forEach { (pos, lbl) ->
                                InspectorActionButton(
                                    text = lbl,
                                    isPrimary = clip.verticalPosition == pos,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    onSnapHistory()
                                    onUpdateClip { it.copy(verticalPosition = pos) }
                                }
                            }
                        }
                    }

                    InspectorSlider(
                        label = "Trim In",
                        valueText = "${"%.2f".format(clip.trimIn)}s",
                        value = clip.trimIn.toFloat(),
                        range = 0f..max(0.2f, (clip.trimOut - 0.1).toFloat()),
                        onSnapHistory = onSnapHistory,
                        onValueChange = { v -> onUpdateClip { it.copy(trimIn = v.toDouble()) } }
                    )
                    InspectorSlider(
                        label = "Trim Out",
                        valueText = "${"%.2f".format(clip.trimOut)}s",
                        value = clip.trimOut.toFloat(),
                        range = (clip.trimIn + 0.1).toFloat()..max(10f, clip.trimOut.toFloat() + 10f),
                        onSnapHistory = onSnapHistory,
                        onValueChange = { v -> onUpdateClip { it.copy(trimOut = v.toDouble()) } }
                    )

                    SectionHeader("SPEED (${clip.speed}×)")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(0.25, 0.5, 0.75, 1.0, 1.25, 1.5, 2.0).forEach { sp ->
                            InspectorChip(
                                text = "${sp}×",
                                selected = clip.speed == sp,
                                onClick = { onSnapHistory(); onUpdateClip { it.copy(speed = sp) } }
                            )
                        }
                    }

                    SectionHeader("ACTIONS")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InspectorActionButton("Copy Props", modifier = Modifier.weight(1f), onClick = onCopyAttrs)
                        InspectorActionButton("Paste Props", modifier = Modifier.weight(1f), onClick = onPasteAttrs)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InspectorActionButton("Duplicate", modifier = Modifier.weight(1f), onClick = onDuplicateClip)
                        InspectorActionButton("Freeze Frame", modifier = Modifier.weight(1f), onClick = onFreezeFrame)
                    }
                }

                InspectorTab.LAYOUT -> {
                    SectionHeader("TRANSFORM")
                    InspectorSlider("Scale", "${clip.scale.roundToInt()}%", clip.scale.toFloat(), 10f..250f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(scale = v.toDouble()) }
                    }
                    InspectorSlider("Opacity", "${clip.opacity.roundToInt()}%", clip.opacity.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(opacity = v.toDouble()) }
                    }
                    InspectorSlider("Rotation", "${clip.rotation.roundToInt()}°", clip.rotation.toFloat(), -180f..180f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(rotation = v.toDouble()) }
                    }
                    InspectorSlider("Position X", "${clip.x.roundToInt()}%", clip.x.toFloat(), -100f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(x = v.toDouble()) }
                    }
                    InspectorSlider("Position Y", "${clip.y.roundToInt()}%", clip.y.toFloat(), -100f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(y = v.toDouble()) }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InspectorActionButton("Center", modifier = Modifier.weight(1f)) {
                            onSnapHistory()
                            onUpdateClip { it.copy(x = 0.0, y = 0.0) }
                        }
                        InspectorActionButton("Reset Transform", modifier = Modifier.weight(1f), onClick = onResetTransform)
                    }

                    SectionHeader("ORIENTATION & CORNERS")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clip.flipH, onCheckedChange = { v -> onSnapHistory(); onUpdateClip { it.copy(flipH = v) } })
                        Text("Flip H", color = palette.text, fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Checkbox(checked = clip.flipV, onCheckedChange = { v -> onSnapHistory(); onUpdateClip { it.copy(flipV = v) } })
                        Text("Flip V", color = palette.text, fontSize = 12.sp)
                    }
                    InspectorSlider("Corner Radius", "${clip.cornerRadius}px", clip.cornerRadius.toFloat(), 0f..80f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(cornerRadius = v.roundToInt()) }
                    }
                    SectionHeader("BLEND MODE")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("normal", "screen", "multiply", "overlay", "lighten").forEach { bm ->
                            InspectorChip(text = bm, selected = clip.blendMode == bm) {
                                onSnapHistory()
                                onUpdateClip { it.copy(blendMode = bm) }
                            }
                        }
                    }
                }

                InspectorTab.MOTION -> {
                    SectionHeader("VELOCITY CURVE · ${clip.curveName.uppercase()}")
                    BezierCurveEditorCard(
                        bezier = clip.bezier,
                        onSnapHistory = onSnapHistory,
                        onUpdateBezier = { nextBez, label ->
                            onUpdateClip { it.copy(bezier = nextBez, curveName = label) }
                        }
                    )

                    SectionHeader("CAMERA RIG & OPTICS")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        state.allEquipmentRigs.keys.take(8).forEach { eqName ->
                            InspectorChip(
                                text = eqName.substringBefore(" ·"),
                                selected = clip.equipmentName == eqName,
                                onClick = { onApplyEquipmentRig(eqName) }
                            )
                        }
                    }
                    val rig = clip.rig
                    InspectorSlider("Tilt X (Pitch)", "${rig.tiltX.roundToInt()}°", rig.tiltX.toFloat(), -60f..60f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(rig = it.rig.copy(tiltX = v.toDouble())) }
                    }
                    InspectorSlider("Swivel Y (Yaw)", "${rig.swivelY.roundToInt()}°", rig.swivelY.toFloat(), -60f..60f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(rig = it.rig.copy(swivelY = v.toDouble())) }
                    }
                    InspectorSlider("Shutter Angle · not rendered yet", "${rig.shutter.roundToInt()}°", rig.shutter.toFloat(), 0f..360f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(rig = it.rig.copy(shutter = v.toDouble())) }
                    }
                    InspectorSlider("Chromatic Aberration · not rendered yet", "${"%.1f".format(rig.aberration)}px", rig.aberration.toFloat(), 0f..12f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(rig = it.rig.copy(aberration = v.toDouble())) }
                    }
                    InspectorSlider("Anamorphic Squeeze", "${rig.anamorphic.roundToInt()}%", rig.anamorphic.toFloat(), 0f..35f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(rig = it.rig.copy(anamorphic = v.toDouble())) }
                    }

                    SectionHeader("MOTION PRESETS")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        PresetCatalog.allMotionNames.forEach { mName ->
                            InspectorChip(text = mName, selected = false) { onApplyMotion(mName) }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InspectorActionButton("◆ Add Keyframe", isPrimary = true, modifier = Modifier.weight(1f), onClick = onAddKeyframe)
                        InspectorActionButton("Clear All", modifier = Modifier.weight(1f), onClick = onClearKeyframes)
                    }
                    clip.keyframes.forEachIndexed { idx, kf ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(palette.surfaceSubtle)
                                .border(0.5.dp, palette.line, RoundedCornerShape(7.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text("◆ ${formatTimecode(kf.time)}", color = palette.orange, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                            Text("${kf.scale.roundToInt()}% · x${kf.x.roundToInt()} y${kf.y.roundToInt()}", color = palette.muted, fontSize = 10.sp)
                            Text("×", color = palette.red, modifier = Modifier.clickable { onRemoveKeyframe(idx) }.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }

                InspectorTab.FX -> {
                    SectionHeader("COLOR WHEELS · LIFT / GAMMA / GAIN")
                    ThreeWayColorWheelsCard(
                        filters = clip.filters,
                        onSnapHistory = onSnapHistory,
                        onUpdateFilters = { nf -> onUpdateClip { it.copy(filters = nf) } },
                        onToggleGradeSplit = onToggleGradeSplit
                    )

                    SectionHeader("LOOKS")
                    var search by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Filter looks…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        PresetCatalog.lookPresets
                            .filter { search.isBlank() || it.title.contains(search, ignoreCase = true) }
                            .forEach { preset ->
                                InspectorChip(text = preset.title, selected = false) { onApplyLook(preset) }
                            }
                    }

                    val f = clip.filters
                    SectionHeader("ADJUSTMENTS")
                    InspectorSlider("Brightness", "${f.brightness.roundToInt()}%", f.brightness.toFloat(), 0f..200f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(brightness = v.toDouble())) }
                    }
                    InspectorSlider("Contrast", "${f.contrast.roundToInt()}%", f.contrast.toFloat(), 0f..220f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(contrast = v.toDouble())) }
                    }
                    InspectorSlider("Saturation", "${f.saturation.roundToInt()}%", f.saturation.toFloat(), 0f..220f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(saturation = v.toDouble())) }
                    }
                    InspectorSlider("Blur · preview only", "${"%.1f".format(f.blur)}px", f.blur.toFloat(), 0f..20f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(blur = v.toDouble())) }
                    }
                    InspectorSlider("Temperature", "${f.temperature.roundToInt()}", f.temperature.toFloat(), -100f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(temperature = v.toDouble())) }
                    }
                    InspectorSlider("Tint", "${f.tint.roundToInt()}", f.tint.toFloat(), -100f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(tint = v.toDouble())) }
                    }
                    InspectorSlider("Sharpen", "${f.sharpen.roundToInt()}", f.sharpen.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(sharpen = v.toDouble())) }
                    }
                    InspectorSlider("Vignette", "${f.vignette.roundToInt()}", f.vignette.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(vignette = v.toDouble())) }
                    }
                    InspectorSlider("Hue Shift", "${f.hue.roundToInt()}°", f.hue.toFloat(), -180f..180f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(hue = v.toDouble())) }
                    }
                    InspectorSlider("Sepia", "${f.sepia.roundToInt()}%", f.sepia.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(sepia = v.toDouble())) }
                    }
                    InspectorSlider("Invert", "${f.invert.roundToInt()}%", f.invert.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(invert = v.toDouble())) }
                    }
                    InspectorSlider("Film Grain · preview only", "${f.grain.roundToInt()}", f.grain.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(filters = it.filters.copy(grain = v.toDouble())) }
                    }

                    InspectorActionButton("Reset Colour & Effects", onClick = onResetColor)
                }

                InspectorTab.AUDIO -> {
                    SectionHeader("TRANSITION & GAIN")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("none", "fade", "dissolve", "wipe", "slide", "zoom").forEach { tr ->
                            InspectorChip(text = tr, selected = clip.transition == tr) {
                                onSnapHistory()
                                onUpdateClip { it.copy(transition = tr) }
                            }
                        }
                    }
                    InspectorSlider("Transition Duration", "${"%.2f".format(clip.transitionDuration)}s", clip.transitionDuration.toFloat(), 0.1f..2.0f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(transitionDuration = v.toDouble()) }
                    }
                    InspectorSlider("Volume", "${clip.volume.roundToInt()}%", clip.volume.toFloat(), 0f..200f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(volume = v.toDouble()) }
                    }

                    SectionHeader("MASTERING & 5-BAND EQ · NOT RENDERED YET")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        state.allAudioGear.keys.take(8).forEach { gName ->
                            InspectorChip(
                                text = gName,
                                selected = clip.audioPresetName == gName,
                                onClick = { onApplyAudioGear(gName) }
                            )
                        }
                    }
                    FiveBandEqEditorCard(
                        eq = clip.audioEq,
                        onSnapHistory = onSnapHistory,
                        onUpdateBand = { bandIdx, db ->
                            val nextEq = clip.audioEq.toMutableList().apply { this[bandIdx] = db }
                            onUpdateClip { it.copy(audioEq = nextEq) }
                        }
                    )

                    InspectorSlider("Stereo Pan · not rendered yet", "${clip.audioPan.roundToInt()}", clip.audioPan.toFloat(), -100f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(audioPan = v.toDouble()) }
                    }
                    InspectorSlider("Compressor · not rendered yet", "${clip.audioComp.roundToInt()}%", clip.audioComp.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(audioComp = v.toDouble()) }
                    }
                    InspectorSlider("De-Esser · not rendered yet", "${clip.audioDeess.roundToInt()}%", clip.audioDeess.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(audioDeess = v.toDouble()) }
                    }
                    InspectorSlider("Reverb · not rendered yet", "${clip.audioReverb.roundToInt()}%", clip.audioReverb.toFloat(), 0f..100f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(audioReverb = v.toDouble()) }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InspectorActionButton("Detect Beats", isPrimary = true, modifier = Modifier.weight(1f), onClick = onDetectBeats)
                        InspectorActionButton("Reset EQ", modifier = Modifier.weight(1f)) {
                            onSnapHistory()
                            onUpdateClip { it.copy(audioEq = listOf(0.0, 0.0, 0.0, 0.0, 0.0), audioPan = 0.0, audioComp = 0.0, audioDeess = 0.0, audioReverb = 0.0) }
                        }
                    }

                    SectionHeader("FADES & AUTOMATION")
                    InspectorSlider("Fade In", "${"%.2f".format(clip.fadeInAudio)}s", clip.fadeInAudio.toFloat(), 0f..10f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(fadeInAudio = v.toDouble()) }
                    }
                    InspectorSlider("Fade Out", "${"%.2f".format(clip.fadeOutAudio)}s", clip.fadeOutAudio.toFloat(), 0f..10f, onSnapHistory) { v ->
                        onUpdateClip { it.copy(fadeOutAudio = v.toDouble()) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InspectorActionButton("+ Volume Point", modifier = Modifier.weight(1f), onClick = onAddVolumePoint)
                        InspectorActionButton("Clear Points", modifier = Modifier.weight(1f), onClick = onClearVolumePoints)
                    }
                    clip.volumeKeyframes.forEachIndexed { idx, vp ->
                        InspectorSlider(
                            label = "Point @ ${"%.2f".format(vp.time)}s",
                            valueText = "${vp.value.roundToInt()}%",
                            value = vp.value.toFloat(),
                            range = 0f..200f,
                            onSnapHistory = onSnapHistory,
                            onValueChange = { v -> onUpdateVolumePoint(idx, v.toDouble()) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreeWayColorWheelsCard(
    filters: ClipFilters,
    onSnapHistory: () -> Unit,
    onUpdateFilters: (ClipFilters) -> Unit,
    onToggleGradeSplit: () -> Unit
) {
    val palette = LocalEditProPalette.current
    val latestFilters by rememberUpdatedState(filters)
    val latestUpdate by rememberUpdatedState(onUpdateFilters)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceSubtle)
            .border(0.75.dp, palette.line, RoundedCornerShape(10.dp))
            .padding(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ColorWheelControl(
                title = "LIFT",
                rOffset = filters.liftR,
                gOffset = filters.liftG,
                bOffset = filters.liftB,
                luma = filters.liftY,
                onSnap = onSnapHistory,
                onChange = { r, g, b, y -> latestUpdate(latestFilters.copy(liftR = r, liftG = g, liftB = b, liftY = y)) },
                modifier = Modifier.weight(1f)
            )
            ColorWheelControl(
                title = "GAMMA",
                rOffset = filters.gammaR,
                gOffset = filters.gammaG,
                bOffset = filters.gammaB,
                luma = filters.gammaY,
                onSnap = onSnapHistory,
                onChange = { r, g, b, y -> latestUpdate(latestFilters.copy(gammaR = r, gammaG = g, gammaB = b, gammaY = y)) },
                modifier = Modifier.weight(1f)
            )
            ColorWheelControl(
                title = "GAIN",
                rOffset = filters.gainR,
                gOffset = filters.gainG,
                bOffset = filters.gainB,
                luma = filters.gainY,
                onSnap = onSnapHistory,
                onChange = { r, g, b, y -> latestUpdate(latestFilters.copy(gainR = r, gainG = g, gainB = b, gainY = y)) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            InspectorActionButton("Reset Wheels", modifier = Modifier.weight(1f)) {
                onSnapHistory()
                latestUpdate(
                    latestFilters.copy(
                        liftR = 0.0, liftG = 0.0, liftB = 0.0, liftY = 0.0,
                        gammaR = 0.0, gammaG = 0.0, gammaB = 0.0, gammaY = 0.0,
                        gainR = 0.0, gainG = 0.0, gainB = 0.0, gainY = 0.0
                    )
                )
            }
            InspectorActionButton("Split Wipe", modifier = Modifier.weight(1f), onClick = onToggleGradeSplit)
        }
    }
}

@Composable
private fun ColorWheelControl(
    title: String,
    rOffset: Double,
    gOffset: Double,
    bOffset: Double,
    luma: Double,
    onSnap: () -> Unit,
    onChange: (Double, Double, Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditProPalette.current
    val latestR by rememberUpdatedState(rOffset)
    val latestG by rememberUpdatedState(gOffset)
    val latestB by rememberUpdatedState(bOffset)
    val latestLuma by rememberUpdatedState(luma)
    val latestSnap by rememberUpdatedState(onSnap)
    val latestOnChange by rememberUpdatedState(onChange)
    var snappedLuma by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(title, color = palette.muted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Color(0xFF0E1014))
                .border(1.dp, palette.line, CircleShape)
                .pointerInput(title) {
                    detectDragGestures(
                        onDragStart = { latestSnap() },
                        onDrag = { change, _ ->
                            change.consume()
                            val nx = ((change.position.x / size.width - 0.5f) * 2f).coerceIn(-1f, 1f)
                            val ny = ((change.position.y / size.height - 0.5f) * 2f).coerceIn(-1f, 1f)
                            val nr = (nx * 35.0).roundToInt().toDouble()
                            val nb = (ny * 35.0).roundToInt().toDouble()
                            val ng = ((-nx - ny) * 18.0).roundToInt().toDouble()
                            latestOnChange(nr, ng, nb, latestLuma)
                        }
                    )
                }
        ) {
            val r = size.width / 2f
            for (angle in 0 until 360 step 10) {
                val rad = Math.toRadians(angle.toDouble())
                val col = Color.hsv(angle.toFloat(), 0.7f, 0.7f, 0.48f)
                drawLine(
                    color = col,
                    start = Offset(r, r),
                    end = Offset(r + (cos(rad) * r).toFloat(), r + (sin(rad) * r).toFloat()),
                    strokeWidth = 4.dp.toPx()
                )
            }
            drawLine(Color.White.copy(alpha = 0.22f), Offset(r, 4f), Offset(r, size.height - 4f), 1f)
            drawLine(Color.White.copy(alpha = 0.22f), Offset(4f, r), Offset(size.width - 4f, r), 1f)
            val px = r + (rOffset.toFloat() / 40f) * (r - 6f)
            val py = r + (bOffset.toFloat() / 40f) * (r - 6f)
            drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(px, py))
        }
        Slider(
            value = luma.toFloat(),
            onValueChange = { v ->
                if (!snappedLuma) {
                    latestSnap()
                    snappedLuma = true
                }
                latestOnChange(latestR, latestG, latestB, v.toDouble())
            },
            onValueChangeFinished = { snappedLuma = false },
            valueRange = -50f..50f,
            modifier = Modifier.height(22.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BezierCurveEditorCard(
    bezier: List<Double>,
    onSnapHistory: () -> Unit,
    onUpdateBezier: (List<Double>, String) -> Unit
) {
    val palette = LocalEditProPalette.current
    val pts = if (bezier.size == 4) bezier else listOf(0.42, 0.0, 0.58, 1.0)
    val latestPts by rememberUpdatedState(pts)
    val latestSnap by rememberUpdatedState(onSnapHistory)
    val latestUpdate by rememberUpdatedState(onUpdateBezier)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceSubtle)
            .border(0.75.dp, palette.line, RoundedCornerShape(10.dp))
            .padding(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B0F))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { latestSnap() }
                    ) { change, _ ->
                        change.consume()
                        val pad = 14f
                        val nx = ((change.position.x - pad) / max(1f, size.width - pad * 2f)).coerceIn(0.02f, 0.98f).toDouble()
                        val ny = (1f - (change.position.y - pad) / max(1f, size.height - pad * 2f)).coerceIn(-0.4f, 1.4f).toDouble()
                        val next = latestPts.toMutableList()
                        if (change.position.x < size.width / 2f) {
                            next[0] = (nx * 100.0).roundToInt() / 100.0
                            next[1] = (ny * 100.0).roundToInt() / 100.0
                        } else {
                            next[2] = (nx * 100.0).roundToInt() / 100.0
                            next[3] = (ny * 100.0).roundToInt() / 100.0
                        }
                        latestUpdate(next, "Custom Bezier")
                    }
                }
        ) {
            val pad = 14.dp.toPx()
            val w = size.width - pad * 2f
            val h = size.height - pad * 2f
            fun toX(v: Double) = pad + (v.toFloat() * w)
            fun toY(v: Double) = size.height - pad - (v.toFloat() * h)

            drawLine(Color(0x88A855F7), Offset(toX(0.0), toY(0.0)), Offset(toX(pts[0]), toY(pts[1])), 1.5.dp.toPx())
            drawLine(Color(0x88A855F7), Offset(toX(1.0), toY(1.0)), Offset(toX(pts[2]), toY(pts[3])), 1.5.dp.toPx())

            val path = Path().apply {
                moveTo(toX(0.0), toY(0.0))
                for (i in 1..40) {
                    val u = i / 40.0
                    val v = TimelineEngine.evalCubicBezier(u, pts[0], pts[1], pts[2], pts[3])
                    lineTo(toX(u), toY(v))
                }
            }
            drawPath(path, Color(0xFF3B82F6), style = Stroke(width = 2.dp.toPx()))
            drawCircle(Color(0xFFF59E0B), radius = 4.5.dp.toPx(), center = Offset(toX(pts[0]), toY(pts[1])))
            drawCircle(Color(0xFF38BDF8), radius = 4.5.dp.toPx(), center = Offset(toX(pts[2]), toY(pts[3])))
        }
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            PresetCatalog.bezierCurvePresets.forEach { (name, curve) ->
                InspectorChip(text = name, selected = false) {
                    latestSnap()
                    latestUpdate(curve, name)
                }
            }
        }
    }
}

@Composable
private fun FiveBandEqEditorCard(
    eq: List<Double>,
    onSnapHistory: () -> Unit,
    onUpdateBand: (Int, Double) -> Unit
) {
    val palette = LocalEditProPalette.current
    val bands = if (eq.size == 5) eq else listOf(0.0, 0.0, 0.0, 0.0, 0.0)
    val labels = listOf("60Hz", "250Hz", "1kHz", "4kHz", "12kHz")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceSubtle)
            .border(0.75.dp, palette.line, RoundedCornerShape(10.dp))
            .padding(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B0F))
        ) {
            val mid = size.height / 2f
            drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, mid), Offset(size.width, mid), 1f)
            val path = Path()
            val pts = bands.mapIndexed { i, db ->
                val x = 18f + i * ((size.width - 36f) / 4f)
                val y = mid - (db.toFloat() / 12f) * (mid - 10f)
                Offset(x, y)
            }
            path.moveTo(0f, pts.first().y)
            pts.forEach { p -> path.lineTo(p.x, p.y) }
            path.lineTo(size.width, pts.last().y)
            drawPath(path, Color(0xFF22C55E), style = Stroke(width = 2.dp.toPx()))
            pts.forEach { p ->
                drawCircle(Color(0xFF38BDF8), radius = 3.8.dp.toPx(), center = p)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        labels.forEachIndexed { idx, freq ->
            val v = bands[idx]
            InspectorSlider(
                label = "$freq Band",
                valueText = "${if (v > 0) "+" else ""}${"%.1f".format(v)} dB",
                value = v.toFloat(),
                range = -12f..12f,
                onSnapHistory = onSnapHistory,
                onValueChange = { nv -> onUpdateBand(idx, ((nv * 2f).roundToInt() / 2.0)) }
            )
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    val palette = LocalEditProPalette.current
    Text(
        text = title,
        color = palette.muted,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
fun InspectorSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onSnapHistory: (() -> Unit)? = null,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalEditProPalette.current
    var snappedInGesture by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = label, color = palette.text, fontSize = 11.5.sp)
            Text(text = valueText, color = palette.muted, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = { next ->
                if (!snappedInGesture) {
                    onSnapHistory?.invoke()
                    snappedInGesture = true
                }
                onValueChange(next)
            },
            onValueChangeFinished = { snappedInGesture = false },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.line
            ),
            modifier = Modifier.height(24.dp)
        )
    }
}

@Composable
fun InspectorChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalEditProPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (selected) palette.accent else palette.controlBg)
            .border(0.75.dp, if (selected) palette.accent else palette.line, RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (selected) palette.accentContent else palette.text,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun InspectorActionButton(
    text: String,
    isPrimary: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit
) {
    val palette = LocalEditProPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isPrimary) palette.accent else palette.controlBg)
            .border(0.75.dp, if (isPrimary) palette.accent else palette.line, RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            color = if (isPrimary) palette.accentContent else palette.text,
            fontSize = 11.5.sp,
            fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
