package com.editpro.studio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class EditProPalette(
    val isLight: Boolean,
    val bg: Color,
    val panel: Color,
    val panel2: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val cyan: Color,
    val orange: Color,
    val red: Color,
    val green: Color,
    val purple: Color,
    val controlBg: Color,
    val controlHover: Color,
    val clipVideo: Color,
    val clipAudio: Color,
    val clipImage: Color,
    val clipText: Color,
    val timelineBg: Color,
    val rulerBg: Color,
    val activeControlBg: Color = controlHover,
    val surfaceSubtle: Color = panel2,
    val stageBg: Color = bg,
    val accentSoft: Color = accent.copy(alpha = 0.16f),
    val accentContent: Color = Color.White
)

val DarkEditProPalette = EditProPalette(
    isLight = false,
    bg = Color(0xFF0D0E10),
    panel = Color(0xFF15161A),
    panel2 = Color(0xFF1D1F25),
    line = Color(0xFF272A32),
    text = Color(0xFFF3F4F6),
    muted = Color(0xFF8C92A0),
    accent = Color(0xFF3B82F6),
    cyan = Color(0xFF38BDF8),
    orange = Color(0xFFF59E0B),
    red = Color(0xFFEF4444),
    green = Color(0xFF22C55E),
    purple = Color(0xFFA855F7),
    controlBg = Color(0xFF1E2026),
    controlHover = Color(0xFF282B33),
    clipVideo = Color(0xFF2B5B8C),
    clipAudio = Color(0xFF236E5E),
    clipImage = Color(0xFF634896),
    clipText = Color(0xFF9C6B1E),
    timelineBg = Color(0xFF111215),
    rulerBg = Color(0xFF16181D),
    activeControlBg = Color(0xFF2B2F3A),
    surfaceSubtle = Color(0xFF101114),
    stageBg = Color(0xFF0A0B0D),
    accentSoft = Color(0x2B3B82F6),
    accentContent = Color(0xFFFFFFFF)
)

val LightEditProPalette = EditProPalette(
    isLight = true,
    bg = Color(0xFFF3F4F7),
    panel = Color(0xFFFFFFFF),
    panel2 = Color(0xFFF7F8FA),
    line = Color(0xFFE1E4EC),
    text = Color(0xFF121418),
    muted = Color(0xFF646C7A),
    accent = Color(0xFF2563EB),
    cyan = Color(0xFF0284C7),
    orange = Color(0xFFD97706),
    red = Color(0xFFDC2626),
    green = Color(0xFF16A34A),
    purple = Color(0xFF7C3AED),
    controlBg = Color(0xFFF0F2F6),
    controlHover = Color(0xFFE5E8F0),
    clipVideo = Color(0xFF31649A),
    clipAudio = Color(0xFF257363),
    clipImage = Color(0xFF6E4EA4),
    clipText = Color(0xFFA6721F),
    timelineBg = Color(0xFFF5F6F9),
    rulerBg = Color(0xFFECEEF3),
    activeControlBg = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF4F6FA),
    stageBg = Color(0xFFE6E9F0),
    accentSoft = Color(0x1F2563EB),
    accentContent = Color(0xFFFFFFFF)
)

val LocalEditProPalette = staticCompositionLocalOf { DarkEditProPalette }

@Composable
fun EditProStudioTheme(
    isLight: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (isLight) LightEditProPalette else DarkEditProPalette
    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = palette.accent,
            background = palette.bg,
            surface = palette.panel,
            surfaceVariant = palette.panel2,
            outline = palette.line,
            onPrimary = palette.accentContent,
            onBackground = palette.text,
            onSurface = palette.text,
            onSurfaceVariant = palette.muted
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            background = palette.bg,
            surface = palette.panel,
            surfaceVariant = palette.panel2,
            outline = palette.line,
            onPrimary = palette.accentContent,
            onBackground = palette.text,
            onSurface = palette.text,
            onSurfaceVariant = palette.muted
        )
    }

    CompositionLocalProvider(LocalEditProPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

enum class SmileIconType {
    MODE_EDIT, MODE_COLOR, MODE_MOTION, MODE_MUSIC,
    NEW_PROJ, OPEN_PROJ, SAVE_PROJ, PRESETS, TOOLS, EXPORT_VID, IMPORT_MEDIA,
    ADD_TEXT, SPLIT, TRASH, UNDO, REDO, SHORTCUTS,
    ZOOM_OUT, ZOOM_IN, ZOOM_CLIP, FOLLOW, DEMO, SCOPES, SPLIT_WIPE, RESET,
    THEME_TOGGLE
}

@Composable
fun SmileVectorIcon(
    type: SmileIconType,
    tint: Color,
    modifier: Modifier = Modifier.size(15.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.105f).coerceAtLeast(1.25f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (type) {
            SmileIconType.MODE_EDIT -> {
                drawRoundRect(
                    tint,
                    Offset(w * 0.14f, h * 0.18f),
                    Size(w * 0.72f, h * 0.64f),
                    CornerRadius(w * 0.14f),
                    stroke
                )
                drawLine(tint, Offset(w * 0.42f, h * 0.18f), Offset(w * 0.42f, h * 0.82f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.42f, h * 0.50f), sw, StrokeCap.Round)
            }
            SmileIconType.MODE_COLOR -> {
                drawCircle(tint, radius = w * 0.23f, center = Offset(w * 0.50f, h * 0.34f), style = stroke)
                drawCircle(tint, radius = w * 0.23f, center = Offset(w * 0.34f, h * 0.62f), style = stroke)
                drawCircle(tint, radius = w * 0.23f, center = Offset(w * 0.66f, h * 0.62f), style = stroke)
            }
            SmileIconType.MODE_MOTION -> {
                val diamond = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.84f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.50f)
                    close()
                }
                drawPath(diamond, tint, style = stroke)
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.50f))
            }
            SmileIconType.MODE_MUSIC -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.40f), Offset(w * 0.20f, h * 0.60f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.40f, h * 0.22f), Offset(w * 0.40f, h * 0.78f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.60f, h * 0.30f), Offset(w * 0.60f, h * 0.70f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.80f, h * 0.42f), Offset(w * 0.80f, h * 0.58f), sw, StrokeCap.Round)
            }
            SmileIconType.NEW_PROJ, SmileIconType.IMPORT_MEDIA -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.80f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.80f, h * 0.50f), sw, StrokeCap.Round)
            }
            SmileIconType.OPEN_PROJ -> {
                val folder = Path().apply {
                    moveTo(w * 0.14f, h * 0.28f)
                    lineTo(w * 0.42f, h * 0.28f)
                    lineTo(w * 0.52f, h * 0.38f)
                    lineTo(w * 0.86f, h * 0.38f)
                    lineTo(w * 0.86f, h * 0.78f)
                    lineTo(w * 0.14f, h * 0.78f)
                    close()
                }
                drawPath(folder, tint, style = stroke)
            }
            SmileIconType.SAVE_PROJ -> {
                drawRoundRect(
                    tint,
                    Offset(w * 0.16f, h * 0.16f),
                    Size(w * 0.68f, h * 0.68f),
                    CornerRadius(w * 0.12f),
                    stroke
                )
                drawRect(tint, Offset(w * 0.32f, h * 0.16f), Size(w * 0.36f, h * 0.24f), style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.66f), Offset(w * 0.68f, h * 0.66f), sw, StrokeCap.Round)
            }
            SmileIconType.PRESETS -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f), stroke)
                drawRoundRect(tint, Offset(w * 0.56f, h * 0.16f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f), stroke)
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.56f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f), stroke)
                drawRoundRect(tint, Offset(w * 0.56f, h * 0.56f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f), stroke)
            }
            SmileIconType.TOOLS -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.30f), Offset(w * 0.84f, h * 0.30f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.38f, h * 0.30f))
                drawLine(tint, Offset(w * 0.16f, h * 0.70f), Offset(w * 0.84f, h * 0.70f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.64f, h * 0.70f))
            }
            SmileIconType.EXPORT_VID -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.64f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.36f), Offset(w * 0.50f, h * 0.18f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.36f), Offset(w * 0.50f, h * 0.18f), sw, StrokeCap.Round)
                val tray = Path().apply {
                    moveTo(w * 0.18f, h * 0.60f)
                    lineTo(w * 0.18f, h * 0.80f)
                    lineTo(w * 0.82f, h * 0.80f)
                    lineTo(w * 0.82f, h * 0.60f)
                }
                drawPath(tray, tint, style = stroke)
            }
            SmileIconType.ADD_TEXT -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.22f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.80f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.80f), Offset(w * 0.62f, h * 0.80f), sw, StrokeCap.Round)
            }
            SmileIconType.SPLIT -> {
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.30f, h * 0.30f), style = stroke)
                drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.30f, h * 0.70f), style = stroke)
                drawLine(tint, Offset(w * 0.40f, h * 0.36f), Offset(w * 0.82f, h * 0.70f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.40f, h * 0.64f), Offset(w * 0.82f, h * 0.30f), sw, StrokeCap.Round)
            }
            SmileIconType.TRASH -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), sw, StrokeCap.Round)
                drawRoundRect(tint, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.54f), CornerRadius(w * 0.08f), stroke)
                drawLine(tint, Offset(w * 0.44f, h * 0.44f), Offset(w * 0.44f, h * 0.68f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.56f, h * 0.44f), Offset(w * 0.56f, h * 0.68f), sw, StrokeCap.Round)
            }
            SmileIconType.UNDO -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.42f, h * 0.24f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.42f, h * 0.60f), sw, StrokeCap.Round)
                val arc = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.62f, h * 0.42f)
                    quadraticBezierTo(w * 0.82f, h * 0.42f, w * 0.82f, h * 0.60f)
                    quadraticBezierTo(w * 0.82f, h * 0.78f, w * 0.62f, h * 0.78f)
                    lineTo(w * 0.46f, h * 0.78f)
                }
                drawPath(arc, tint, style = stroke)
            }
            SmileIconType.REDO -> {
                drawLine(tint, Offset(w * 0.78f, h * 0.42f), Offset(w * 0.58f, h * 0.24f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.78f, h * 0.42f), Offset(w * 0.58f, h * 0.60f), sw, StrokeCap.Round)
                val arc = Path().apply {
                    moveTo(w * 0.76f, h * 0.42f)
                    lineTo(w * 0.38f, h * 0.42f)
                    quadraticBezierTo(w * 0.18f, h * 0.42f, w * 0.18f, h * 0.60f)
                    quadraticBezierTo(w * 0.18f, h * 0.78f, w * 0.38f, h * 0.78f)
                    lineTo(w * 0.54f, h * 0.78f)
                }
                drawPath(arc, tint, style = stroke)
            }
            SmileIconType.SHORTCUTS, SmileIconType.ZOOM_CLIP -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.52f), CornerRadius(w * 0.12f), stroke)
                drawLine(tint, Offset(w * 0.30f, h * 0.42f), Offset(w * 0.70f, h * 0.42f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.60f), Offset(w * 0.64f, h * 0.60f), sw, StrokeCap.Round)
            }
            SmileIconType.ZOOM_OUT -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.44f, h * 0.44f), style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.44f), Offset(w * 0.56f, h * 0.44f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.65f, h * 0.65f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
            }
            SmileIconType.ZOOM_IN -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.44f, h * 0.44f), style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.44f), Offset(w * 0.56f, h * 0.44f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.44f, h * 0.32f), Offset(w * 0.44f, h * 0.56f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.65f, h * 0.65f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
            }
            SmileIconType.FOLLOW -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.84f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.24f, h * 0.50f), Offset(w * 0.76f, h * 0.50f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            }
            SmileIconType.DEMO -> {
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                val tri = Path().apply {
                    moveTo(w * 0.42f, h * 0.34f)
                    lineTo(w * 0.68f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.66f)
                    close()
                }
                drawPath(tri, tint)
            }
            SmileIconType.SCOPES -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.64f), CornerRadius(w * 0.12f), stroke)
                val wave = Path().apply {
                    moveTo(w * 0.22f, h * 0.58f)
                    lineTo(w * 0.36f, h * 0.38f)
                    lineTo(w * 0.50f, h * 0.64f)
                    lineTo(w * 0.64f, h * 0.32f)
                    lineTo(w * 0.78f, h * 0.56f)
                }
                drawPath(wave, tint, style = stroke)
            }
            SmileIconType.SPLIT_WIPE -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.64f), CornerRadius(w * 0.12f), stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.86f), sw, StrokeCap.Round)
            }
            SmileIconType.RESET -> {
                drawArc(
                    color = tint,
                    startAngle = -55f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.64f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.66f, h * 0.18f), Offset(w * 0.82f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.82f, h * 0.26f), Offset(w * 0.74f, h * 0.42f), sw, StrokeCap.Round)
            }
            SmileIconType.THEME_TOGGLE -> {
                drawCircle(tint, radius = w * 0.32f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawArc(
                    color = tint,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.64f)
                )
            }
        }
    }
}

@Composable
fun SmileIconButton(
    icon: SmileIconType,
    accessibleLabel: String,
    shortcutBadge: String? = null,
    label: String? = null,
    isPrimary: Boolean = false,
    isDanger: Boolean = false,
    isActive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditProPalette.current
    val compact = rememberIsCompact()
    val touchMin = if (compact) 40.dp else 30.dp

    val bgColor = when {
        !enabled -> palette.controlBg.copy(alpha = 0.45f)
        isPrimary -> palette.accent
        isActive -> palette.accentSoft
        else -> palette.controlBg
    }
    val borderColor = when {
        !enabled -> palette.line.copy(alpha = 0.5f)
        isPrimary -> palette.accent
        isActive -> palette.accent.copy(alpha = 0.7f)
        isDanger -> palette.red.copy(alpha = 0.35f)
        else -> palette.line
    }
    val contentColor = when {
        !enabled -> palette.muted.copy(alpha = 0.45f)
        isPrimary -> palette.accentContent
        isDanger -> palette.red
        isActive -> palette.accent
        else -> palette.text
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = touchMin)
            .widthIn(min = if (compact) 40.dp else 30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(width = 0.75.dp, color = borderColor, shape = RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (label.isNullOrBlank()) 8.dp else 10.dp, vertical = 5.dp)
            .semantics { contentDescription = accessibleLabel }
    ) {
        SmileVectorIcon(type = icon, tint = contentColor)
        if (!label.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 11.5.sp,
                fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
        if (!shortcutBadge.isNullOrEmpty()) {
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = shortcutBadge,
                color = contentColor.copy(alpha = 0.65f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(contentColor.copy(alpha = 0.10f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
fun AppWordmark(title: String = "Edit Pro") {
    val palette = LocalEditProPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.accent)
        ) {
            Canvas(modifier = Modifier.size(12.dp)) {
                val p = Path().apply {
                    moveTo(size.width * 0.28f, size.height * 0.18f)
                    lineTo(size.width * 0.84f, size.height * 0.50f)
                    lineTo(size.width * 0.28f, size.height * 0.82f)
                    close()
                }
                drawPath(p, Color.White)
            }
        }
        Text(
            text = title,
            color = palette.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp
        )
    }
}
