package com.editpro.studio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.editpro.studio.model.AssetKind
import com.editpro.studio.model.ClipMenuAction
import com.editpro.studio.model.ResolvedClip
import com.editpro.studio.model.TimelineClip
import com.editpro.studio.model.TimelineMarker
import com.editpro.studio.model.TimelineTrack
import com.editpro.studio.model.TrackState
import com.editpro.studio.model.WorkspaceMode
import com.editpro.studio.model.formatTimecode
import com.editpro.studio.viewmodel.EditorUiState
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

fun niceTimelineStep(raw: Double): Double {
    val v = max(0.05, raw)
    val p = 10.0.pow(floor(log10(v)))
    val n = v / p
    val stepFactor = when {
        n <= 1.0 -> 1.0
        n <= 2.0 -> 2.0
        n <= 5.0 -> 5.0
        else -> 10.0
    }
    return stepFactor * p
}

data class TimelineDropGeometry(
    val contentStartX: Float,
    val tracksTopY: Float,
    val rowHeightPx: Float,
    val pxPerSecond: Float,
    val trackHeightsPx: List<Float> = emptyList(),
    val vScrollPx: Float = 0f
)

@Composable
fun TimelinePanel(
    state: EditorUiState,
    onAddText: () -> Unit,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onRippleDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleFollow: () -> Unit,
    onZoomChange: (Double) -> Unit,
    onSeek: (Double) -> Unit,
    onSelectClip: (String?, Boolean) -> Unit,
    onMoveOrTrimClip: (String, TimelineTrack?, Double?, Double?, Double?, Double) -> Unit,
    onSnapHistory: () -> Unit,
    onUpdateSelectedClip: ((TimelineClip) -> TimelineClip) -> Unit,
    onToggleTrackLock: (TimelineTrack) -> Unit,
    onToggleTrackHidden: (TimelineTrack) -> Unit,
    onToggleTrackMute: (TimelineTrack) -> Unit,
    onToggleTrackSolo: (TimelineTrack) -> Unit,
    onAddKeyframeAtPlayhead: () -> Unit,
    onCopyClipProps: () -> Unit,
    onPasteClipProps: () -> Unit,
    onResetClipProps: () -> Unit,
    onSetWorkspaceMode: (WorkspaceMode) -> Unit,
    onApplyEquipmentRig: (String) -> Unit,
    onApplyAudioGear: (String) -> Unit,
    onDetectBeats: () -> Unit,
    onOpenPresetHub: () -> Unit,
    onToggleGradeSplit: () -> Unit,
    onGeometry: (TimelineDropGeometry) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalEditProPalette.current
    val density = LocalDensity.current
    val compact = rememberIsCompact()
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestPlayhead by rememberUpdatedState(state.playheadSec)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.timelineBg)
    ) {
        // Timeline Toolbar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(palette.panel)
                .border(0.5.dp, palette.line)
                .then(if (compact) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 10.dp)
        ) {
            SmileIconButton(icon = SmileIconType.ADD_TEXT, accessibleLabel = "Add Text", shortcutBadge = "T", onClick = onAddText)
            SmileIconButton(icon = SmileIconType.SPLIT, accessibleLabel = "Split", shortcutBadge = "S", onClick = onSplit)
            SmileIconButton(icon = SmileIconType.TRASH, accessibleLabel = "Delete", isDanger = true, onClick = onDelete)
            SmileIconButton(icon = SmileIconType.UNDO, accessibleLabel = "Undo", enabled = state.canUndo, onClick = onUndo)
            SmileIconButton(icon = SmileIconType.REDO, accessibleLabel = "Redo", enabled = state.canRedo, onClick = onRedo)

            Spacer(modifier = Modifier.width(4.dp))

            DraggableTimecode(
                seconds = state.playheadSec,
                onDelta = { delta -> latestOnSeek((latestPlayhead + delta).coerceAtLeast(0.0)) },
                secondsPerDp = 0.05,
                color = palette.text,
                fontSize = 12.sp,
                background = palette.controlBg
            )
            Text(
                text = "/ ${formatTimecode(state.durationSec)}",
                color = palette.muted,
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(start = 2.dp)
            )

            if (!compact) Spacer(modifier = Modifier.weight(1f))

            Slider(
                value = state.timelineZoomPxPerSec.toFloat().coerceIn(5f, 180f),
                onValueChange = { onZoomChange(it.toDouble()) },
                valueRange = 5f..180f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.line
                ),
                modifier = Modifier.width(96.dp)
            )

            SmileIconButton(
                icon = SmileIconType.FOLLOW,
                accessibleLabel = "Follow Playhead",
                shortcutBadge = "F",
                isActive = state.timelineFollowPlayhead,
                onClick = onToggleFollow
            )
        }

        // Scrollable Multi-Track Area
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val viewportWidthDp = maxWidth
            val trackHeaderWidthDp = 82.dp
            val totalDur = max(10.0, state.durationSec + 5.0)
            val effectiveScaleDpPerSec = if (state.timelineAutoFit) {
                val availDp = max(180f, (viewportWidthDp - trackHeaderWidthDp).value)
                (availDp / totalDur).coerceIn(4.0, 180.0)
            } else {
                state.timelineZoomPxPerSec.coerceIn(4.0, 180.0)
            }

            val contentWidthDp = maxOf(viewportWidthDp - trackHeaderWidthDp, (totalDur * effectiveScaleDpPerSec).dp)
            val hScroll = rememberScrollState()
            val headerVScroll = rememberScrollState()
            val lanesVScroll = rememberScrollState()
            val rowHeightDp = if (state.timelineCompact) 42.dp else 54.dp

            LaunchedEffect(lanesVScroll.value) {
                if (headerVScroll.value != lanesVScroll.value) {
                    headerVScroll.scrollTo(lanesVScroll.value)
                }
            }
            LaunchedEffect(headerVScroll.value) {
                if (lanesVScroll.value != headerVScroll.value) {
                    lanesVScroll.scrollTo(headerVScroll.value)
                }
            }

            // Auto-follow playhead when enabled
            val playheadPx = with(density) { (state.playheadSec * effectiveScaleDpPerSec).dp.toPx() }
            val laneViewportPx = with(density) { (viewportWidthDp - trackHeaderWidthDp).toPx() }.coerceAtLeast(1f)
            LaunchedEffect(state.playheadSec, state.timelineFollowPlayhead, state.isPlaying) {
                if (state.timelineFollowPlayhead && hScroll.maxValue > 0) {
                    val leftEdge = hScroll.value.toFloat()
                    val rightEdge = leftEdge + laneViewportPx
                    if (playheadPx < leftEdge + 24f || playheadPx > rightEdge - 48f) {
                        val target = (playheadPx - laneViewportPx * 0.3f).roundToInt().coerceIn(0, hScroll.maxValue)
                        hScroll.scrollTo(target)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                // Sticky Left Track Header Column
                Column(
                    modifier = Modifier
                        .width(trackHeaderWidthDp)
                        .fillMaxHeight()
                        .background(palette.panel)
                        .border(0.5.dp, palette.line)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .background(palette.rulerBg)
                            .border(0.5.dp, palette.line)
                    ) {
                        Text(
                            "TRACKS",
                            color = palette.muted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Column(modifier = Modifier.verticalScroll(headerVScroll)) {
                        TimelineTrack.entries.forEach { track ->
                            val ts = state.trackStates[track] ?: TrackState()
                            val trackHeight = if (state.workspaceMode == WorkspaceMode.MUSIC && track.isAudio && !state.timelineCompact) {
                                66.dp
                            } else rowHeightDp

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(trackHeight)
                                    .border(0.5.dp, palette.line)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = track.label,
                                    color = if (ts.hidden) palette.muted.copy(alpha = 0.45f) else palette.text.copy(alpha = 0.85f),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    TrackMiniToggle("L", ts.locked) { onToggleTrackLock(track) }
                                    TrackMiniToggle("H", ts.hidden) { onToggleTrackHidden(track) }
                                    if (track.isAudio) {
                                        TrackMiniToggle("M", ts.muted) { onToggleTrackMute(track) }
                                        TrackMiniToggle("S", ts.solo) { onToggleTrackSolo(track) }
                                    }
                                }
                            }
                        }
                    }
                }

                // Horizontally Scrollable Ruler + Track Lanes + Playhead
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(hScroll)
                        .then(
                            if (state.scrubFollow) {
                                Modifier.pointerInput(state.scrubFollow, effectiveScaleDpPerSec) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.type == PointerEventType.Move &&
                                                !event.buttons.isPrimaryPressed
                                            ) {
                                                val x = event.changes.firstOrNull()?.position?.x
                                                if (x != null) {
                                                    val sec = ((x + hScroll.value) / density.density) /
                                                        effectiveScaleDpPerSec
                                                    latestOnSeek(max(0.0, sec))
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    val localDensity = LocalDensity.current
                    val trackHeightsPx = TimelineTrack.entries.map { track ->
                        val hDp = if (state.workspaceMode == WorkspaceMode.MUSIC && track.isAudio && !state.timelineCompact) {
                            66.dp
                        } else rowHeightDp
                        with(localDensity) { hDp.toPx() }
                    }
                    Column(
                        modifier = Modifier
                            .width(contentWidthDp)
                            .onGloballyPositioned { coords ->
                                val origin = coords.positionInRoot()
                                onGeometry(
                                    TimelineDropGeometry(
                                        contentStartX = origin.x,
                                        tracksTopY = origin.y + with(localDensity) { 26.dp.toPx() },
                                        rowHeightPx = with(localDensity) { rowHeightDp.toPx() },
                                        pxPerSecond = (effectiveScaleDpPerSec * localDensity.density).toFloat(),
                                        trackHeightsPx = trackHeightsPx,
                                        vScrollPx = lanesVScroll.value.toFloat()
                                    )
                                )
                            }
                    ) {
                        TimelineRuler(
                            totalDurationSec = totalDur,
                            scaleDpPerSec = effectiveScaleDpPerSec,
                            markers = state.markers,
                            onSeek = onSeek,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )

                        Column(modifier = Modifier.verticalScroll(lanesVScroll)) {
                            TimelineTrack.entries.forEach { track ->
                                val ts = state.trackStates[track] ?: TrackState()
                                val trackHeight = if (state.workspaceMode == WorkspaceMode.MUSIC && track.isAudio && !state.timelineCompact) {
                                    66.dp
                                } else rowHeightDp
                                val trackClips = state.resolvedClips.filter { it.clip.track == track }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(trackHeight)
                                        .background(
                                            if (ts.locked) palette.panel.copy(alpha = 0.4f)
                                            else Color.Transparent
                                        )
                                        .border(0.5.dp, palette.line)
                                        .pointerInput(effectiveScaleDpPerSec) {
                                            detectTapGestures { offset ->
                                                val sec = (offset.x / density.density) / effectiveScaleDpPerSec
                                                latestOnSeek(max(0.0, sec))
                                            }
                                        }
                                ) {
                                    for (rc in trackClips) {
                                        TimelineClipBlock(
                                            resolved = rc,
                                            state = state,
                                            scaleDpPerSec = effectiveScaleDpPerSec,
                                            trackHeightDp = trackHeight.value,
                                            onSelect = { additive -> onSelectClip(rc.clip.id, additive) },
                                            onSnapHistory = onSnapHistory,
                                            onMoveOrTrim = { newStart, newIn, newOut ->
                                                onMoveOrTrimClip(
                                                    rc.clip.id,
                                                    rc.clip.track,
                                                    newStart,
                                                    newIn,
                                                    newOut,
                                                    effectiveScaleDpPerSec
                                                )
                                            },
                                            onUpdateSelectedClip = onUpdateSelectedClip,
                                            onSplit = onSplit,
                                            onAddKeyframe = onAddKeyframeAtPlayhead,
                                            onDuplicate = onDuplicate,
                                            onRippleDelete = onRippleDelete,
                                            onDelete = onDelete,
                                            onCopyProps = onCopyClipProps,
                                            onPasteProps = onPasteClipProps,
                                            onResetProps = onResetClipProps,
                                            onSetWorkspaceMode = onSetWorkspaceMode,
                                            onApplyEquipmentRig = onApplyEquipmentRig,
                                            onApplyAudioGear = onApplyAudioGear,
                                            onDetectBeats = onDetectBeats,
                                            onOpenPresetHub = onOpenPresetHub,
                                            onToggleGradeSplit = onToggleGradeSplit
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Playhead Needle + Cap
                    val playheadOffsetDp = (state.playheadSec * effectiveScaleDpPerSec).dp
                    Canvas(
                        modifier = Modifier
                            .offset(x = playheadOffsetDp)
                            .width(2.dp)
                            .fillMaxHeight()
                    ) {
                        val needle = Color(0xFFEF4444)
                        drawLine(needle, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1.75.dp.toPx())
                        val cap = Path().apply {
                            moveTo(-5.dp.toPx(), 0f)
                            lineTo(5.dp.toPx(), 0f)
                            lineTo(0f, 7.dp.toPx())
                            close()
                        }
                        drawPath(cap, needle)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackMiniToggle(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = LocalEditProPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 16.dp, height = 15.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) palette.accent else palette.controlBg)
            .border(0.5.dp, if (active) palette.accent else palette.line, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (active) palette.accentContent else palette.muted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TimelineRuler(
    totalDurationSec: Double,
    scaleDpPerSec: Double,
    markers: List<TimelineMarker>,
    onSeek: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditProPalette.current
    val density = LocalDensity.current
    val tickStep = niceTimelineStep(82.0 / max(0.1, scaleDpPerSec))
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestScale by rememberUpdatedState(scaleDpPerSec)

    Box(
        modifier = modifier
            .background(palette.rulerBg)
            .border(0.5.dp, palette.line)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val sec = (offset.x / density.density) / latestScale
                    latestOnSeek(max(0.0, sec))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val sec = (offset.x / density.density) / latestScale
                        latestOnSeek(max(0.0, sec))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val sec = (change.position.x / density.density) / latestScale
                        latestOnSeek(max(0.0, sec))
                    }
                )
            }
    ) {
        // Major and minor ruler ticks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minorStep = tickStep / 4.0
            var t = 0.0
            var idx = 0
            while (t <= totalDurationSec + minorStep * 0.1) {
                val x = (t * scaleDpPerSec).dp.toPx()
                val isMajor = idx % 4 == 0
                val tickH = if (isMajor) 8.dp.toPx() else 4.dp.toPx()
                drawLine(
                    color = palette.muted.copy(alpha = if (isMajor) 0.45f else 0.22f),
                    start = Offset(x, size.height - tickH),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                t += minorStep
                idx++
            }
        }

        var t = 0.0
        while (t <= totalDurationSec + tickStep * 0.01) {
            val leftDp = (t * scaleDpPerSec).dp
            Text(
                text = formatTimecode(t).take(5),
                color = palette.muted,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.offset(x = leftDp + 3.dp, y = 3.dp)
            )
            t += tickStep
        }

        // Marker Pins
        for (m in markers) {
            val leftDp = (m.time * scaleDpPerSec).dp
            Text(
                text = "▼",
                color = palette.orange,
                fontSize = 9.sp,
                modifier = Modifier
                    .offset(x = leftDp - 4.dp, y = 0.dp)
                    .clickable { latestOnSeek(m.time) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineClipBlock(
    resolved: ResolvedClip,
    state: EditorUiState,
    scaleDpPerSec: Double,
    trackHeightDp: Float,
    onSelect: (Boolean) -> Unit,
    onSnapHistory: () -> Unit,
    onMoveOrTrim: (Double?, Double?, Double?) -> Unit,
    onUpdateSelectedClip: ((TimelineClip) -> TimelineClip) -> Unit,
    onSplit: () -> Unit,
    onAddKeyframe: () -> Unit,
    onDuplicate: () -> Unit,
    onRippleDelete: () -> Unit,
    onDelete: () -> Unit,
    onCopyProps: () -> Unit,
    onPasteProps: () -> Unit,
    onResetProps: () -> Unit,
    onSetWorkspaceMode: (WorkspaceMode) -> Unit,
    onApplyEquipmentRig: (String) -> Unit,
    onApplyAudioGear: (String) -> Unit,
    onDetectBeats: () -> Unit,
    onOpenPresetHub: () -> Unit,
    onToggleGradeSplit: () -> Unit
) {
    val palette = LocalEditProPalette.current
    val density = LocalDensity.current
    val c = resolved.clip
    val asset = c.assetId?.let { state.assetsById[it] }
    val isPrimarySelected = c.id == state.selectedClipId
    val isMultiSelected = c.id in state.selectedClipIds && !isPrimarySelected
    var showContextMenu by remember { mutableStateOf(false) }

    val latestResolved by rememberUpdatedState(resolved)
    val latestScale by rememberUpdatedState(scaleDpPerSec)
    val latestSelect by rememberUpdatedState(onSelect)
    val latestSnap by rememberUpdatedState(onSnapHistory)
    val latestMoveOrTrim by rememberUpdatedState(onMoveOrTrim)

    fun runClipMenuAction(action: ClipMenuAction) {
        when (action) {
            ClipMenuAction.SPLIT -> onSplit()
            ClipMenuAction.KEYFRAME -> onAddKeyframe()
            ClipMenuAction.DUPLICATE -> onDuplicate()
            ClipMenuAction.COPY_PROPS -> onCopyProps()
            ClipMenuAction.PASTE_PROPS -> onPasteProps()
            ClipMenuAction.RESET_PROPS -> onResetProps()
            ClipMenuAction.RIPPLE_DELETE -> onRippleDelete()
            ClipMenuAction.DELETE -> onDelete()
            ClipMenuAction.DETECT_BEATS -> onDetectBeats()
            ClipMenuAction.PRESET_HUB -> onOpenPresetHub()
            ClipMenuAction.GRADE_SPLIT -> onToggleGradeSplit()
            ClipMenuAction.MODE_EDIT -> onSetWorkspaceMode(WorkspaceMode.EDIT)
            ClipMenuAction.MODE_COLOR -> onSetWorkspaceMode(WorkspaceMode.COLOR)
            ClipMenuAction.MODE_MOTION -> onSetWorkspaceMode(WorkspaceMode.MOTION)
            ClipMenuAction.MODE_MUSIC -> onSetWorkspaceMode(WorkspaceMode.MUSIC)
            ClipMenuAction.RIG_ARRI -> onApplyEquipmentRig("ARRI Alexa Mini LF · Cooke S4 35mm")
            ClipMenuAction.RIG_RED -> onApplyEquipmentRig("RED V-Raptor 8K · Atlas Orion 2x Anamorphic")
            ClipMenuAction.AUDIO_SSL -> onApplyAudioGear("SSL 4000G Master Bus Glue")
        }
    }

    val bgColor = when {
        asset?.kind == AssetKind.COLOR -> try {
            Color(android.graphics.Color.parseColor(asset.colorHex ?: "#3B82F6"))
        } catch (_: Exception) {
            palette.clipVideo
        }
        asset?.kind == AssetKind.AUDIO || c.track.isAudio -> palette.clipAudio
        asset?.kind == AssetKind.IMAGE -> palette.clipImage
        c.track == TimelineTrack.TEXT -> palette.clipText
        else -> palette.clipVideo
    }

    val leftDp = (resolved.start * scaleDpPerSec).dp
    val widthDp = max(42.0, resolved.duration * scaleDpPerSec - 3.0).dp
    val blockHeightDp = (trackHeightDp - 10f).dp

    Box(
        modifier = Modifier
            .offset(x = leftDp, y = 5.dp)
            .width(widthDp)
            .height(blockHeightDp)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(
                width = if (isPrimarySelected || isMultiSelected) 1.75.dp else 0.75.dp,
                color = when {
                    isPrimarySelected -> Color.White
                    isMultiSelected -> Color(0xFFFACC15)
                    else -> Color.White.copy(alpha = 0.22f)
                },
                shape = RoundedCornerShape(6.dp)
            )
            .combinedClickable(
                onClick = { onSelect(false) },
                onLongClick = {
                    onSelect(false)
                    showContextMenu = true
                }
            )
            .pointerInput(c.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            latestSelect(false)
                            showContextMenu = true
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .pointerInput(c.id) {
                var accumDxPx = 0f
                var dragInitialStart = 0.0
                detectDragGestures(
                    onDragStart = {
                        latestSelect(false)
                        latestSnap()
                        accumDxPx = 0f
                        dragInitialStart = latestResolved.start
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumDxPx += dragAmount.x
                        val deltaSec = (accumDxPx / density.density) / latestScale
                        latestMoveOrTrim(max(0.0, dragInitialStart + deltaSec), null, null)
                    }
                )
            }
    ) {
        // Audio Waveform
        if (asset?.kind == AssetKind.AUDIO || c.track.isAudio) {
            val peaks = asset?.waveformPeaks ?: emptyList()
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
                val mid = size.height / 2f
                val count = max(1, peaks.size)
                val barW = max(1f, (size.width / count) * 0.6f)
                peaks.forEachIndexed { idx, peak ->
                    val amp = max(2f, peak * mid * 0.85f)
                    val x = idx * (size.width / count)
                    drawRect(
                        color = Color(0x99A7F3D0),
                        topLeft = Offset(x, mid - amp),
                        size = Size(barW, amp * 2f)
                    )
                }
            }
        }

        // Transition Cues
        if (c.transition != "none") {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))))
            )
        }
        if (c.transitionOut != "none") {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFFDE68A))))
            )
        }

        // Clip Title & Duration Label
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 3.dp)
        ) {
            Text(
                text = c.text.takeIf { it.isNotBlank() } ?: asset?.name ?: c.label,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatTimecode(resolved.duration)}${if (c.speed != 1.0) " · ${c.speed}×" else ""}",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }

        // Keyframe & Volume Dots
        if (c.keyframes.isNotEmpty() || c.volumeKeyframes.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dur = max(0.1, resolved.duration)
                c.keyframes.forEach { kf ->
                    val x = ((kf.time / dur).coerceIn(0.02, 0.98) * size.width).toFloat()
                    drawCircle(Color(0xFFFACC15), radius = 3.dp.toPx(), center = Offset(x, size.height - 5.dp.toPx()))
                }
                c.volumeKeyframes.forEach { vp ->
                    val x = ((vp.time / dur).coerceIn(0.02, 0.98) * size.width).toFloat()
                    drawCircle(Color(0xFF38BDF8), radius = 3.dp.toPx(), center = Offset(x, size.height - 5.dp.toPx()))
                }
            }
        }

        // Left Trim Handle
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(10.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = if (isPrimarySelected) 0.28f else 0.14f))
                .pointerInput(c.id) {
                    var accumPx = 0f
                    var initialIn = 0.0
                    var initialOut = 0.0
                    var initialStart = 0.0
                    var clipSpeed = 1.0
                    detectDragGestures(
                        onDragStart = {
                            latestSnap()
                            accumPx = 0f
                            val snap = latestResolved
                            initialIn = snap.clip.trimIn
                            initialOut = snap.clip.trimOut
                            initialStart = snap.start
                            clipSpeed = snap.clip.speed.coerceIn(0.25, 4.0)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            accumPx += dragAmount.x
                            val deltaTimelineSec = (accumPx / density.density) / latestScale
                            val deltaSourceSec = deltaTimelineSec * clipSpeed
                            val nextIn = (initialIn + deltaSourceSec).coerceIn(0.0, max(0.0, initialOut - 0.1 * clipSpeed))
                            val nextStart = max(0.0, initialStart + (nextIn - initialIn) / clipSpeed)
                            latestMoveOrTrim(nextStart, nextIn, initialOut)
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .height(14.dp)
                    .background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(99.dp))
            )
        }

        // Right Trim Handle
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(10.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = if (isPrimarySelected) 0.28f else 0.14f))
                .pointerInput(c.id) {
                    var accumPx = 0f
                    var initialIn = 0.0
                    var initialOut = 0.0
                    var clipSpeed = 1.0
                    detectDragGestures(
                        onDragStart = {
                            latestSnap()
                            accumPx = 0f
                            val snap = latestResolved
                            initialIn = snap.clip.trimIn
                            initialOut = snap.clip.trimOut
                            clipSpeed = snap.clip.speed.coerceIn(0.25, 4.0)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            accumPx += dragAmount.x
                            val deltaTimelineSec = (accumPx / density.density) / latestScale
                            val nextOut = max(initialIn + 0.1 * clipSpeed, initialOut + deltaTimelineSec * clipSpeed)
                            latestMoveOrTrim(null, initialIn, nextOut)
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .height(14.dp)
                    .background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(99.dp))
            )
        }

        // Clip Context Menu
        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
            modifier = Modifier
                .widthIn(min = 232.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.panel2)
                .border(0.75.dp, palette.line, RoundedCornerShape(10.dp))
        ) {
            val actions = state.clipMenuOrder.mapNotNull { ClipMenuAction.fromId(it) }
            var lastGroup: Int? = null
            actions.forEach { action ->
                if (lastGroup != null && action.group != lastGroup) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(0.75.dp)
                            .background(palette.line)
                    )
                }
                lastGroup = action.group
                ClipMenuItemRow(
                    label = action.label,
                    shortcut = action.shortcut,
                    destructive = action.destructive
                ) {
                    showContextMenu = false
                    runClipMenuAction(action)
                }
            }
            if (actions.isEmpty()) {
                ClipMenuItemRow("No actions enabled", null, false) { showContextMenu = false }
            }
        }
    }
}

@Composable
private fun ClipMenuItemRow(
    label: String,
    shortcut: String?,
    destructive: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalEditProPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = if (destructive) palette.red else palette.text,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!shortcut.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(20.dp))
            Text(
                text = shortcut,
                color = palette.muted,
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
