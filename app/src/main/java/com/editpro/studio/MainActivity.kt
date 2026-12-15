package com.editpro.studio

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.editpro.studio.mcp.AgentHost
import com.editpro.studio.mcp.McpService
import com.editpro.studio.media.MediaBitmapCache
import com.editpro.studio.model.AssetKind
import com.editpro.studio.model.MediaAsset
import com.editpro.studio.model.ProjectSerializer
import com.editpro.studio.model.TimelineTrack
import com.editpro.studio.model.WorkspaceMode
import com.editpro.studio.model.formatFileSize
import com.editpro.studio.model.formatTimecode
import com.editpro.studio.ui.AgentAccessDialog
import com.editpro.studio.ui.AgentChatDialog
import com.editpro.studio.ui.AlertSheetDialog
import com.editpro.studio.ui.AppWordmark
import com.editpro.studio.ui.ClipMenuSettingsDialog
import com.editpro.studio.ui.ConfirmDialog
import com.editpro.studio.ui.EditProStudioTheme
import com.editpro.studio.ui.EditingToolsDialog
import com.editpro.studio.ui.ExportVideoDialog
import com.editpro.studio.ui.InspectorActionButton
import com.editpro.studio.ui.InspectorPanel
import com.editpro.studio.ui.LocalEditProPalette
import com.editpro.studio.ui.MobilePane
import com.editpro.studio.ui.MobilePaneSwitcher
import com.editpro.studio.ui.PresetPacksHubDialog
import com.editpro.studio.ui.PreviewCenterPanel
import com.editpro.studio.ui.ProjectHomeScreen
import com.editpro.studio.ui.ShortcutsDialog
import com.editpro.studio.ui.SmileIconButton
import com.editpro.studio.ui.SmileIconType
import com.editpro.studio.ui.SmileVectorIcon
import com.editpro.studio.ui.SolidColorClipDialog
import com.editpro.studio.ui.TimelineDropGeometry
import com.editpro.studio.ui.TimelinePanel
import com.editpro.studio.ui.rememberIsCompact
import com.editpro.studio.viewmodel.EditProViewModel
import com.editpro.studio.viewmodel.EditorUiState
import com.editpro.studio.viewmodel.PendingConfirm
import java.io.File
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val viewModel: EditProViewModel by lazy { AgentHost.ensure(application) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (viewModel.uiState.value.mcpAutoStart) {
            runCatching { McpService.start(this) }
        }
        setContent {
            val state by viewModel.uiState.collectAsState()
            EditProStudioTheme(isLight = state.isLightTheme) {
                val palette = LocalEditProPalette.current
                SideEffect {
                    val barColor = palette.panel.toArgb()
                    @Suppress("DEPRECATION")
                    window.statusBarColor = barColor
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = palette.timelineBg.toArgb()
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = state.isLightTheme
                    controller.isAppearanceLightNavigationBars = state.isLightTheme
                }
                EditProWorkspaceScreen(viewModel = viewModel, state = state)
            }
        }
    }
}

@Composable
fun EditProWorkspaceScreen(
    viewModel: EditProViewModel,
    state: EditorUiState
) {
    val palette = LocalEditProPalette.current
    val context = LocalContext.current

    var projectNameFocused by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    val anyTextFieldFocused = projectNameFocused || searchFocused

    val hostActivity = context as? Activity
    var immersive by remember { mutableStateOf(false) }

    var dragAsset by remember { mutableStateOf<MediaAsset?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var timelineGeometry by remember { mutableStateOf<TimelineDropGeometry?>(null) }
    var showAgentAccess by remember { mutableStateOf(false) }

    val isCompact = rememberIsCompact()
    var mobilePane by remember { mutableStateOf(MobilePane.Preview) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importMediaUris(uris)
    }

    val openProjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val read = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }
            val text = read.getOrNull()
            when {
                read.isFailure -> viewModel.showAlert(
                    "Open Failed",
                    "The project file could not be read. ${read.exceptionOrNull()?.message ?: ""}".trim()
                )
                text.isNullOrBlank() -> viewModel.showAlert(
                    "Open Failed",
                    "The selected file is empty or unreadable."
                )
                else -> viewModel.openProjectJson(text)
            }
        }
    }

    val saveProjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val failure = runCatching {
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Could not open file for writing.")
                stream.bufferedWriter().use { writer ->
                    writer.write(viewModel.exportProjectJson())
                    writer.flush()
                }
            }.exceptionOrNull()
            if (failure == null) {
                viewModel.recordRecentProject()
                viewModel.showToast("Saved ${uri.lastPathSegment ?: "project"}")
            } else {
                viewModel.showAlert(
                    "Save Failed",
                    failure.message ?: "Could not save the project."
                )
            }
        }
    }

    val importSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text.isNullOrBlank()) {
                viewModel.showAlert("Import Failed", "The subtitle file could not be read.")
            } else {
                viewModel.importSrtContent(text)
            }
        }
    }

    val exportPresetBundleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val failure = runCatching {
                val json = ProjectSerializer.exportPresetBundleJson(
                    customStyles = state.customStylePresets,
                    customMotions = state.customMotionPresets,
                    customEquipment = state.customEquipmentRigs,
                    customAudioGear = state.customAudioGear
                )
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Could not open file for writing.")
                stream.bufferedWriter().use { it.write(json) }
            }.exceptionOrNull()
            if (failure == null) {
                viewModel.showToast("Preset bundle exported")
            } else {
                viewModel.showAlert("Export Failed", failure.message ?: "Unknown error.")
            }
        }
    }

    val requestNewProject: () -> Unit = {
        if (viewModel.hasWorkToDiscard()) viewModel.requestConfirm(PendingConfirm.NEW_PROJECT)
        else viewModel.startNewProject()
    }
    val requestOpenProject: () -> Unit = {
        if (viewModel.hasWorkToDiscard()) viewModel.requestConfirm(PendingConfirm.OPEN_PROJECT)
        else openProjectLauncher.launch(arrayOf("*/*"))
    }
    val requestImportMedia: () -> Unit = {
        mediaPickerLauncher.launch(arrayOf("video/*", "audio/*", "image/*"))
    }

    fun dropAsset(asset: MediaAsset) {
        val natural = if (asset.kind == AssetKind.AUDIO) TimelineTrack.AUDIO else TimelineTrack.VIDEO
        val geom = timelineGeometry
        val pos = dragPosition
        val target = if (geom == null) natural else {
            val relY = (pos.y - geom.tracksTopY) + geom.vScrollPx
            val index = if (geom.trackHeightsPx.isNotEmpty()) {
                var acc = 0f
                var found = -1
                for ((idx, h) in geom.trackHeightsPx.withIndex()) {
                    if (relY >= acc && relY < acc + h) {
                        found = idx
                        break
                    }
                    acc += h
                }
                found
            } else {
                (relY / geom.rowHeightPx).toInt()
            }
            val track = TimelineTrack.entries.getOrNull(index)
            when {
                track == null || track == TimelineTrack.TEXT -> natural
                track.isAudio != (asset.kind == AssetKind.AUDIO) -> natural
                else -> track
            }
        }
        val at = if (geom != null && geom.pxPerSecond > 0f) {
            ((pos.x - geom.contentStartX) / geom.pxPerSecond).toDouble().coerceAtLeast(0.0)
        } else 0.0
        viewModel.addAssetToTimeline(asset, target, at)
    }

    val toggleFullscreen: () -> Unit = {
        immersive = !immersive
        hostActivity?.let { act ->
            val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (immersive) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val rootFocus = remember { FocusRequester() }
    val anyDialogOpen = state.showExportModal || state.showToolsModal || state.showSolidModal ||
        state.showPresetsModal || state.showShortcutsModal || state.showClipMenuModal || showAgentAccess ||
        state.showAgentChat || state.pendingConfirm != null || state.alertTitle != null

    LaunchedEffect(state.showHome, anyDialogOpen) {
        if (!state.showHome && !anyDialogOpen) {
            runCatching { rootFocus.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(palette.bg)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (anyTextFieldFocused || state.showHome) return@onPreviewKeyEvent false
                val ctrl = ev.isCtrlPressed || ev.isMetaPressed
                val alt = ev.isAltPressed
                val shift = ev.isShiftPressed

                if ((alt && !ctrl && ev.key == Key.L) || (ctrl && shift && ev.key == Key.L)) {
                    viewModel.toggleLightTheme()
                    return@onPreviewKeyEvent true
                }
                if (alt && !ctrl) {
                    when (ev.key) {
                        Key.One -> { viewModel.setWorkspaceMode(WorkspaceMode.EDIT); return@onPreviewKeyEvent true }
                        Key.Two -> { viewModel.setWorkspaceMode(WorkspaceMode.COLOR); return@onPreviewKeyEvent true }
                        Key.Three -> { viewModel.setWorkspaceMode(WorkspaceMode.MOTION); return@onPreviewKeyEvent true }
                        Key.Four -> { viewModel.setWorkspaceMode(WorkspaceMode.MUSIC); return@onPreviewKeyEvent true }
                        Key.S -> { viewModel.toggleScopesPinned(); return@onPreviewKeyEvent true }
                        Key.F -> { viewModel.toggleScrubFollow(); return@onPreviewKeyEvent true }
                        else -> Unit
                    }
                }
                if (ctrl && alt) {
                    when (ev.key) {
                        Key.P -> { viewModel.setShowPresetsModal(true); return@onPreviewKeyEvent true }
                        Key.F -> { viewModel.toggleAutoFitTimeline(); return@onPreviewKeyEvent true }
                        Key.C -> { viewModel.toggleCompactTimeline(); return@onPreviewKeyEvent true }
                        Key.S -> { viewModel.toggleMagneticSnap(); return@onPreviewKeyEvent true }
                        Key.G -> { viewModel.toggleFollowPlayhead(); return@onPreviewKeyEvent true }
                        else -> Unit
                    }
                }
                if (ctrl && !alt) {
                    when (ev.key) {
                        Key.N -> { requestNewProject(); return@onPreviewKeyEvent true }
                        Key.S -> {
                            saveProjectLauncher.launch("${sanitizeFileName(state.projectName)}.filmcraft")
                            return@onPreviewKeyEvent true
                        }
                        Key.O -> { requestOpenProject(); return@onPreviewKeyEvent true }
                        Key.E -> { viewModel.setShowExportModal(true); return@onPreviewKeyEvent true }
                        Key.K -> { viewModel.setShowToolsModal(true); return@onPreviewKeyEvent true }
                        Key.I -> { requestImportMedia(); return@onPreviewKeyEvent true }
                        else -> Unit
                    }
                }

                when (ev.key) {
                    Key.Spacebar -> { viewModel.togglePlayPause(); true }
                    Key.S -> if (!ctrl && !alt) { viewModel.splitAtPlayhead(); true } else false
                    Key.V -> if (!ctrl && !alt) { viewModel.addAssetByKindToTimeline(AssetKind.VIDEO); true } else false
                    Key.A -> if (!ctrl && !alt) { viewModel.addAssetByKindToTimeline(AssetKind.AUDIO); true } else false
                    Key.I -> if (!ctrl && !alt) { viewModel.addAssetByKindToTimeline(AssetKind.IMAGE); true } else false
                    Key.Delete, Key.Backspace -> {
                        if (shift) viewModel.rippleDeleteSelectedClip() else viewModel.deleteSelectedClips()
                        true
                    }
                    Key.Z -> if (ctrl) { if (shift) viewModel.redo() else viewModel.undo(); true } else false
                    Key.D -> if (ctrl) { viewModel.duplicateSelectedClips(); true } else false
                    Key.M -> if (ctrl) { viewModel.addMarkerAtPlayhead(); true } else false
                    Key.T -> if (!ctrl && !alt) { viewModel.addBlankTextClip(); true } else false
                    Key.Backslash -> { viewModel.toggleGradeSplitWipe(); true }
                    Key.MoveHome -> { viewModel.seekTo(0.0); true }
                    Key.MoveEnd -> { viewModel.seekTo(state.durationSec); true }
                    Key.DirectionLeft -> { viewModel.seekTo(state.playheadSec - 0.1); true }
                    Key.DirectionRight -> { viewModel.seekTo(state.playheadSec + 0.1); true }
                    else -> false
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopHeaderBar(
                state = state,
                onProjectNameChange = viewModel::setProjectName,
                onProjectNameFocusChange = { projectNameFocused = it },
                onSelectMode = viewModel::setWorkspaceMode,
                onToggleTheme = viewModel::toggleLightTheme,
                onNewProject = requestNewProject,
                onLoadDemoReel = {
                    if (viewModel.hasWorkToDiscard()) viewModel.requestConfirm(PendingConfirm.DEMO_REEL)
                    else viewModel.loadProDemoReel()
                },
                onOpenPresets = { viewModel.setShowPresetsModal(true) },
                onOpenTools = { viewModel.setShowToolsModal(true) },
                onSaveProject = { saveProjectLauncher.launch("${sanitizeFileName(state.projectName)}.filmcraft") },
                onOpenProject = requestOpenProject,
                onOpenExport = { viewModel.setShowExportModal(true) },
                compact = isCompact
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isCompact) {
                    MobilePaneSwitcher(active = mobilePane, onSelect = { mobilePane = it })
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (!isCompact || mobilePane == MobilePane.Library) {
                        MediaLibraryPanel(
                            state = state,
                            onImportClick = requestImportMedia,
                            onDemoClick = viewModel::loadProDemoReel,
                            onSearchChange = viewModel::setAssetSearchQuery,
                            onSearchFocusChange = { searchFocused = it },
                            onFilterChange = viewModel::setMediaFilter,
                            onSelectAsset = viewModel::selectAsset,
                            onAddAssetToTimeline = { asset -> viewModel.addAssetToTimeline(asset) },
                            onToggleFavorite = viewModel::toggleAssetFavorite,
                            onAssetDragStart = { asset, pos ->
                                dragAsset = asset
                                dragPosition = pos
                            },
                            onAssetDragMove = { pos -> dragPosition = pos },
                            onAssetDragEnd = {
                                val dropped = dragAsset
                                dragAsset = null
                                if (dropped != null) dropAsset(dropped)
                            },
                            modifier = if (isCompact) Modifier.fillMaxSize() else Modifier.width(state.leftPanelWidthDp.dp)
                        )
                    }

                    if (!isCompact) {
                        VerticalSplitter { deltaDp -> viewModel.resizePanels(leftDeltaDp = deltaDp) }
                    }

                    if (!isCompact || mobilePane == MobilePane.Preview) {
                        PreviewCenterPanel(
                            state = state,
                            onPlayPause = viewModel::togglePlayPause,
                            onSeek = viewModel::seekTo,
                            onUpdateSelectedClip = viewModel::updateSelectedClip,
                            onSnapHistory = viewModel::snapHistory,
                            onToggleScopes = viewModel::toggleScopesPinned,
                            onSelectScopeMode = viewModel::setScopesMode,
                            onToggleGradeSplit = viewModel::toggleGradeSplitWipe,
                            onGradeSplitChange = viewModel::setGradeSplitPercent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!isCompact) {
                        VerticalSplitter { deltaDp -> viewModel.resizePanels(rightDeltaDp = -deltaDp) }
                    }

                    if (!isCompact || mobilePane == MobilePane.Inspector) {
                        InspectorPanel(
                            state = state,
                            onSelectTab = viewModel::setInspectorTab,
                            onSnapHistory = viewModel::snapHistory,
                            onUpdateClip = viewModel::updateSelectedClip,
                            onResetClip = viewModel::resetSelectedClipEffectsAndTransform,
                            onResetColor = viewModel::resetSelectedClipColor,
                            onResetTransform = viewModel::resetSelectedClipTransform,
                            onApplyLook = viewModel::applyLookPreset,
                            onApplyMotion = viewModel::applyMotionPreset,
                            onApplyEquipmentRig = viewModel::applyEquipmentRig,
                            onApplyAudioGear = viewModel::applyAudioGearPreset,
                            onAddKeyframe = viewModel::addOrUpdateKeyframeAtPlayhead,
                            onRemoveKeyframe = viewModel::removeKeyframeAtIndex,
                            onClearKeyframes = viewModel::clearKeyframesOnSelectedClip,
                            onSaveMotionPreset = viewModel::saveCurrentClipAsMotionPreset,
                            onAddVolumePoint = viewModel::addVolumeAutomationPointAtPlayhead,
                            onUpdateVolumePoint = viewModel::updateVolumeAutomationPoint,
                            onRemoveVolumePoint = viewModel::removeVolumeAutomationPoint,
                            onClearVolumePoints = viewModel::clearVolumeAutomation,
                            onDetectBeats = viewModel::detectBeatsOnSelectedClip,
                            onToggleGradeSplit = viewModel::toggleGradeSplitWipe,
                            onCopyAttrs = viewModel::copySelectedClipAttributes,
                            onPasteAttrs = viewModel::pasteClipAttributesToSelected,
                            onDuplicateClip = viewModel::duplicateSelectedClips,
                            onFreezeFrame = viewModel::createFreezeFrameFromSelectedClip,
                            onRunHealthScan = viewModel::runProjectHealthScan,
                            onToggleSafeGuides = viewModel::toggleSafeGuides,
                            modifier = if (isCompact) Modifier.fillMaxSize() else Modifier.width(state.rightPanelWidthDp.dp)
                        )
                    }
                }
            }

            // Horizontal Timeline Splitter
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(palette.bg)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            viewModel.resizePanels(timelineDeltaDp = -dragAmount.y / density)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.line)
                )
            }

            TimelinePanel(
                state = state,
                onAddText = viewModel::addBlankTextClip,
                onSplit = viewModel::splitAtPlayhead,
                onDelete = viewModel::deleteSelectedClips,
                onRippleDelete = viewModel::rippleDeleteSelectedClip,
                onDuplicate = viewModel::duplicateSelectedClips,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onToggleFollow = viewModel::toggleFollowPlayhead,
                onZoomChange = viewModel::setTimelineZoom,
                onSeek = viewModel::seekTo,
                onSelectClip = viewModel::selectClip,
                onMoveOrTrimClip = viewModel::moveOrTrimClip,
                onSnapHistory = viewModel::snapHistory,
                onUpdateSelectedClip = viewModel::updateSelectedClip,
                onToggleTrackLock = viewModel::toggleTrackLock,
                onToggleTrackHidden = viewModel::toggleTrackHidden,
                onToggleTrackMute = viewModel::toggleTrackMute,
                onToggleTrackSolo = viewModel::toggleTrackSolo,
                onAddKeyframeAtPlayhead = viewModel::addOrUpdateKeyframeAtPlayhead,
                onCopyClipProps = viewModel::copySelectedClipAttributes,
                onPasteClipProps = viewModel::pasteClipAttributesToSelected,
                onResetClipProps = viewModel::resetSelectedClipEffectsAndTransform,
                onSetWorkspaceMode = viewModel::setWorkspaceMode,
                onApplyEquipmentRig = viewModel::applyEquipmentRig,
                onApplyAudioGear = viewModel::applyAudioGearPreset,
                onDetectBeats = viewModel::detectBeatsOnSelectedClip,
                onOpenPresetHub = { viewModel.setShowPresetsModal(true) },
                onToggleGradeSplit = viewModel::toggleGradeSplitWipe,
                onGeometry = { timelineGeometry = it },
                modifier = Modifier.height(state.timelineHeightDp.dp)
            )
        }

        // Asset drag ghost
        dragAsset?.let { dragged ->
            Box(
                modifier = Modifier
                    .offset { IntOffset(dragPosition.x.roundToInt(), dragPosition.y.roundToInt()) }
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accent)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = dragged.name,
                    color = palette.accentContent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Modals
        if (state.showExportModal) {
            ExportVideoDialog(
                state = state,
                onDismiss = { viewModel.setShowExportModal(false) },
                onUpdateSettings = viewModel::updateExportSettings,
                onStartExport = viewModel::startExportNow,
                onQueueExport = viewModel::queueCurrentExport,
                onRunQueue = viewModel::runRenderQueue,
                onOpenExport = { path -> openExportedFile(context, path) },
                onShareExport = { path -> shareExportedFile(context, path) },
                onCancelExport = viewModel::cancelExport
            )
        }

        if (state.showToolsModal) {
            EditingToolsDialog(
                state = state,
                onDismiss = { viewModel.setShowToolsModal(false) },
                onOpenPresets = { viewModel.setShowPresetsModal(true) },
                onSetRangeIn = { viewModel.setExportRangePointAtPlayhead(true) },
                onSetRangeOut = { viewModel.setExportRangePointAtPlayhead(false) },
                onAddMarker = { viewModel.addMarkerAtPlayhead() },
                onOpenSolidModal = { viewModel.setShowSolidModal(true) },
                onImportSrtClick = { importSrtLauncher.launch(arrayOf("*/*")) },
                onDuplicate = viewModel::duplicateSelectedClips,
                onRippleDelete = viewModel::rippleDeleteSelectedClip,
                onMoveToPlayhead = viewModel::moveSelectedClipToPlayhead,
                onNudgeBack = { viewModel.nudgeSelectedClip(-0.5) },
                onNudgeForward = { viewModel.nudgeSelectedClip(0.5) },
                onPrevMarker = { viewModel.jumpToMarker(-1) },
                onNextMarker = { viewModel.jumpToMarker(1) },
                onToggleSafeGuides = viewModel::toggleSafeGuides,
                onToggleChecker = viewModel::toggleCheckerboard,
                onHealthScan = viewModel::runProjectHealthScan,
                onSelectNext = { viewModel.selectAdjacentClip(1) },
                onSelectPrev = { viewModel.selectAdjacentClip(-1) },
                onClearTimeline = viewModel::clearTimeline,
                onToggleSnap = viewModel::toggleMagneticSnap,
                onToggleAutoFit = viewModel::toggleAutoFitTimeline,
                onToggleCompact = viewModel::toggleCompactTimeline,
                onOpenShortcuts = { viewModel.setShowShortcutsModal(true) },
                onToggleFullscreen = toggleFullscreen,
                onOpenClipMenu = { viewModel.setShowClipMenuModal(true) },
                onToggleScrubFollow = viewModel::toggleScrubFollow,
                onOpenAgentAccess = { showAgentAccess = true },
                onOpenAgentChat = { viewModel.setShowAgentChat(true) }
            )
        }

        if (state.showShortcutsModal) {
            ShortcutsDialog(onDismiss = { viewModel.setShowShortcutsModal(false) })
        }

        if (state.showClipMenuModal) {
            ClipMenuSettingsDialog(
                state = state,
                onToggle = viewModel::toggleClipMenuItem,
                onMove = viewModel::moveClipMenuItem,
                onReset = viewModel::resetClipMenu,
                onDismiss = { viewModel.setShowClipMenuModal(false) }
            )
        }

        if (showAgentAccess) {
            AgentAccessDialog(
                state = state,
                onStart = { viewModel.setAgentAccessEnabled(true) },
                onStop = { viewModel.setAgentAccessEnabled(false) },
                onRegenerate = { viewModel.regenerateMcpToken() },
                onDismiss = { showAgentAccess = false }
            )
        }

        if (state.showAgentChat) {
            AgentChatDialog(
                state = state,
                onSend = viewModel::sendAgentMessage,
                onStop = viewModel::stopAgent,
                onClear = viewModel::clearAgentChat,
                onSetBaseUrl = viewModel::setAgentBaseUrl,
                onSetModel = viewModel::setAgentModel,
                onSaveKey = viewModel::saveAgentKey,
                onClearKey = viewModel::clearAgentKey,
                onDismiss = { viewModel.setShowAgentChat(false) }
            )
        }

        if (state.showSolidModal) {
            SolidColorClipDialog(
                onDismiss = { viewModel.setShowSolidModal(false) },
                onCreate = viewModel::addSolidColorClip
            )
        }

        if (state.showPresetsModal) {
            PresetPacksHubDialog(
                state = state,
                onDismiss = { viewModel.setShowPresetsModal(false) },
                onSaveStylePreset = viewModel::saveCurrentClipAsStylePreset,
                onSaveEquipmentRig = viewModel::saveCurrentClipAsEquipmentRig,
                onLoadExpansionPack = viewModel::loadBuiltinExpansionPack,
                onHotImportJson = viewModel::hotImportPresetBundleJson,
                onApplyMotion = viewModel::applyMotionPreset,
                onApplyEquipmentRig = viewModel::applyEquipmentRig,
                onApplyAudioGear = viewModel::applyAudioGearPreset,
                onExportBundleClick = { exportPresetBundleLauncher.launch("EditPro_Preset_Bundle.json") }
            )
        }

        if (state.alertTitle != null && state.alertMessage != null) {
            AlertSheetDialog(
                title = state.alertTitle,
                message = state.alertMessage,
                onDismiss = viewModel::dismissAlert
            )
        }

        state.pendingConfirm?.let { action ->
            ConfirmDialog(
                title = when (action) {
                    PendingConfirm.NEW_PROJECT -> "New Project"
                    PendingConfirm.OPEN_PROJECT -> "Open Project"
                    PendingConfirm.DEMO_REEL -> "Load Demo Reel"
                },
                message = "Replace the current timeline? Imported media stays in your library.",
                confirmLabel = when (action) {
                    PendingConfirm.NEW_PROJECT -> "Start New"
                    PendingConfirm.OPEN_PROJECT -> "Open Project"
                    PendingConfirm.DEMO_REEL -> "Load Demo"
                },
                onConfirm = {
                    viewModel.clearConfirm()
                    when (action) {
                        PendingConfirm.NEW_PROJECT -> viewModel.startNewProject()
                        PendingConfirm.OPEN_PROJECT -> openProjectLauncher.launch(arrayOf("*/*"))
                        PendingConfirm.DEMO_REEL -> viewModel.loadProDemoReel()
                    }
                },
                onDismiss = viewModel::clearConfirm
            )
        }

        // Toast Pill
        state.toastMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (palette.isLight) Color(0xEB18191D) else Color(0xF025272F))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(text = msg, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }
        }

        if (state.showHome) {
            ProjectHomeScreen(
                state = state,
                onNewProject = requestNewProject,
                onOpenProject = requestOpenProject,
                onContinue = { viewModel.setShowHome(false) },
                onRemoveRecent = viewModel::removeRecentProject
            )
        }
    }
}

@Composable
private fun VerticalSplitter(onDragDeltaDp: (Float) -> Unit) {
    val palette = LocalEditProPalette.current
    val latestOnDrag by rememberUpdatedState(onDragDeltaDp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(6.dp)
            .fillMaxHeight()
            .background(palette.bg)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    latestOnDrag(dragAmount.x / density)
                }
            }
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(palette.line)
        )
    }
}

@Composable
private fun TopHeaderBar(
    state: EditorUiState,
    onProjectNameChange: (String) -> Unit,
    onProjectNameFocusChange: (Boolean) -> Unit,
    onSelectMode: (WorkspaceMode) -> Unit,
    onToggleTheme: () -> Unit,
    onNewProject: () -> Unit,
    onLoadDemoReel: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenTools: () -> Unit,
    onSaveProject: () -> Unit,
    onOpenProject: () -> Unit,
    onOpenExport: () -> Unit,
    compact: Boolean = false
) {
    val palette = LocalEditProPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(palette.panel)
            .border(0.5.dp, palette.line)
            .then(if (compact) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = if (compact) 8.dp else 14.dp)
    ) {
        if (!compact) AppWordmark(title = "Edit Pro")

        BasicTextField(
            value = state.projectName,
            onValueChange = onProjectNameChange,
            singleLine = true,
            textStyle = TextStyle(
                color = palette.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier
                .onFocusChanged { onProjectNameFocusChange(it.isFocused) }
                .width(if (compact) 128.dp else 164.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.controlBg)
                .border(0.75.dp, palette.line, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )

        // Workspace Mode Switcher
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(palette.controlBg)
                .border(0.75.dp, palette.line, RoundedCornerShape(9.dp))
                .padding(2.dp)
        ) {
            WorkspaceMode.entries.forEach { mode ->
                val active = state.workspaceMode == mode
                val iconType = when (mode) {
                    WorkspaceMode.EDIT -> SmileIconType.MODE_EDIT
                    WorkspaceMode.COLOR -> SmileIconType.MODE_COLOR
                    WorkspaceMode.MOTION -> SmileIconType.MODE_MOTION
                    WorkspaceMode.MUSIC -> SmileIconType.MODE_MUSIC
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (active) palette.activeControlBg else Color.Transparent)
                        .border(
                            width = if (active) 0.5.dp else 0.dp,
                            color = if (active) palette.line else Color.Transparent,
                            shape = RoundedCornerShape(7.dp)
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    SmileVectorIcon(
                        type = iconType,
                        tint = if (active) palette.accent else palette.muted
                    )
                    Text(
                        text = mode.label,
                        color = if (active) palette.text else palette.muted,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        if (!compact) Spacer(modifier = Modifier.weight(1f))

        SmileIconButton(icon = SmileIconType.DEMO, accessibleLabel = "Demo", label = "Demo", onClick = onLoadDemoReel)
        SmileIconButton(icon = SmileIconType.NEW_PROJ, accessibleLabel = "New", label = "New", onClick = onNewProject)
        SmileIconButton(icon = SmileIconType.PRESETS, accessibleLabel = "Presets", label = "Presets", onClick = onOpenPresets)
        SmileIconButton(icon = SmileIconType.TOOLS, accessibleLabel = "Tools", label = "Tools", onClick = onOpenTools)
        SmileIconButton(icon = SmileIconType.SAVE_PROJ, accessibleLabel = "Save", onClick = onSaveProject)
        SmileIconButton(icon = SmileIconType.OPEN_PROJ, accessibleLabel = "Open", onClick = onOpenProject)
        SmileIconButton(icon = SmileIconType.THEME_TOGGLE, accessibleLabel = "Toggle Theme", onClick = onToggleTheme)
        SmileIconButton(icon = SmileIconType.EXPORT_VID, accessibleLabel = "Export", label = "Export", isPrimary = true, onClick = onOpenExport)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaLibraryPanel(
    state: EditorUiState,
    onImportClick: () -> Unit,
    onDemoClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    onFilterChange: (String) -> Unit,
    onSelectAsset: (String) -> Unit,
    onAddAssetToTimeline: (MediaAsset) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAssetDragStart: (MediaAsset, Offset) -> Unit,
    onAssetDragMove: (Offset) -> Unit,
    onAssetDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditProPalette.current
    val filteredAssets = remember(state.assets, state.mediaFilter, state.activeBin, state.assetSearchQuery) {
        state.assets.filter { a ->
            val matchesKind = state.mediaFilter == "all" ||
                a.kind.id == state.mediaFilter ||
                (state.mediaFilter == "image" && a.kind == AssetKind.COLOR)
            val matchesBin = state.activeBin == "all" ||
                (state.activeBin == "Favorites" && a.favorite) ||
                a.bin == state.activeBin
            val matchesQuery = state.assetSearchQuery.isBlank() ||
                a.name.contains(state.assetSearchQuery.trim(), ignoreCase = true)
            matchesKind && matchesBin && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(palette.panel)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = "MEDIA",
                color = palette.muted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp
            )
            SmileIconButton(
                icon = SmileIconType.IMPORT_MEDIA,
                accessibleLabel = "Import Media",
                label = "Import",
                isPrimary = true,
                onClick = onImportClick
            )
        }

        BasicTextField(
            value = state.assetSearchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier.onFocusChanged { onSearchFocusChange(it.isFocused) },
            decorationBox = { inner ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.controlBg)
                        .border(0.75.dp, palette.line, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp)
                ) {
                    if (state.assetSearchQuery.isEmpty()) {
                        Text("Search media…", color = palette.muted, fontSize = 12.sp)
                    }
                    inner()
                }
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter Tabs
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(palette.controlBg)
                .border(0.5.dp, palette.line, RoundedCornerShape(9.dp))
                .padding(2.dp)
        ) {
            listOf("all" to "All", "video" to "Video", "audio" to "Audio", "image" to "Images").forEach { (key, label) ->
                val active = state.mediaFilter == key
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (active) palette.activeControlBg else Color.Transparent)
                        .border(
                            width = if (active) 0.5.dp else 0.dp,
                            color = if (active) palette.line else Color.Transparent,
                            shape = RoundedCornerShape(7.dp)
                        )
                        .clickable { onFilterChange(key) }
                ) {
                    Text(
                        text = label,
                        color = if (active) palette.text else palette.muted,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredAssets.isEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = if (state.assets.isEmpty()) "No media yet" else "No matching media",
                    color = palette.muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                if (state.assets.isEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    InspectorActionButton(
                        text = "Load Demo Reel",
                        isPrimary = true,
                        onClick = onDemoClick
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                items(filteredAssets, key = { it.id }) { asset ->
                    MediaAssetTile(
                        asset = asset,
                        selected = asset.id == state.selectedAssetId,
                        onSelect = { onSelectAsset(asset.id) },
                        onDoubleClick = { onAddAssetToTimeline(asset) },
                        onToggleFavorite = { onToggleFavorite(asset.id) },
                        onDragStart = { pos -> onAssetDragStart(asset, pos) },
                        onDragMove = onAssetDragMove,
                        onDragEnd = onAssetDragEnd
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaAssetTile(
    asset: MediaAsset,
    selected: Boolean,
    onSelect: () -> Unit,
    onDoubleClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val palette = LocalEditProPalette.current
    var tileOrigin by remember { mutableStateOf(Offset.Zero) }
    val latestOrigin by rememberUpdatedState(tileOrigin)
    val latestDragStart by rememberUpdatedState(onDragStart)
    val latestDragMove by rememberUpdatedState(onDragMove)
    val latestDragEnd by rememberUpdatedState(onDragEnd)

    val thumbPath = when (asset.kind) {
        AssetKind.IMAGE -> asset.localPath
        AssetKind.VIDEO -> asset.filmstripPaths.firstOrNull()
        else -> null
    }
    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = thumbPath) {
        value = MediaBitmapCache.loadImage(thumbPath, maxDim = 320)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { tileOrigin = it.positionInRoot() }
            .combinedClickable(
                onClick = onSelect,
                onDoubleClick = onDoubleClick
            )
            .pointerInput(asset.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset -> latestDragStart(latestOrigin + offset) },
                    onDrag = { change, _ ->
                        change.consume()
                        latestDragMove(latestOrigin + change.position)
                    },
                    onDragEnd = { latestDragEnd() },
                    onDragCancel = { latestDragEnd() }
                )
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (asset.kind == AssetKind.COLOR) {
                        try { Color(android.graphics.Color.parseColor(asset.colorHex ?: "#3B82F6")) }
                        catch (_: Exception) { Color(0xFF111216) }
                    } else Color(0xFF111216)
                )
                .border(
                    width = if (selected) 2.dp else 0.75.dp,
                    color = if (selected) palette.accent else palette.line,
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb!!,
                    contentDescription = asset.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (asset.kind == AssetKind.VIDEO) {
                    Text(
                        text = "▶",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color(0x99000000), RoundedCornerShape(99.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = asset.kind.label,
                    color = Color(0xFF9CA3AF),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = asset.name,
                color = palette.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (asset.favorite) "★" else "☆",
                color = if (asset.favorite) Color(0xFFFACC15) else palette.muted,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable(onClick = onToggleFavorite)
                    .padding(horizontal = 4.dp)
            )
        }
        Text(
            text = buildString {
                append("${asset.kind.id.uppercase()} · ${formatTimecode(asset.durationSec)} · ${formatFileSize(asset.sizeBytes)}")
                if (asset.localPath == null) append(" · Offline")
            },
            color = if (asset.localPath == null) palette.orange else palette.muted,
            fontSize = 9.5.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun sanitizeFileName(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_', '.')
    return cleaned.take(60).ifEmpty { "Untitled_Project" }
}

private fun exportedFileUri(context: Context, path: String): Uri? {
    val file = File(path)
    if (!file.exists()) return null
    return try {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    }
}

private fun openExportedFile(context: Context, path: String) {
    val uri = exportedFileUri(context, path)
    if (uri == null) {
        Toast.makeText(context, "Exported file not found.", Toast.LENGTH_LONG).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "video/mp4")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No video player available.", Toast.LENGTH_LONG).show()
    }
}

private fun shareExportedFile(context: Context, path: String) {
    val uri = exportedFileUri(context, path)
    if (uri == null) {
        Toast.makeText(context, "Exported file not found.", Toast.LENGTH_LONG).show()
        return
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share video"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No share target available.", Toast.LENGTH_LONG).show()
    }
}
