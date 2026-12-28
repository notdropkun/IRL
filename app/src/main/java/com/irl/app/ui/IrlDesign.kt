package com.irl.app.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.irl.app.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val LunarSilver = Color(0xFFD2DCE6)
internal val CoolSilver = Color(0xFF8FA3B8)
internal val Mint = LunarSilver
internal val Sage = CoolSilver
private val Ink = Color(0xFF0E1318)
private val Paper = Color(0xFFF1F4F8)

@Immutable
internal data class IrlColors(
    val background: Color,
    val ambient: Color,
    val glass: Color,
    val rim: Color,
    val highlight: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accentText: Color,
    val action: Color,
    val onAction: Color,
    val mutedFill: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroInk: Color,
    val heroSecondary: Color,
    val heroTrack: Color,
    val heroProgress: Color,
)

internal val LocalIrlColors = staticCompositionLocalOf<IrlColors> { error("IRL theme is missing") }
internal val irlColors: IrlColors @Composable get() = LocalIrlColors.current
internal val LocalIrlMotion = staticCompositionLocalOf { true }

private val Light = IrlColors(
    background = Paper,
    ambient = Color(0xFFDCE4EE),
    glass = Color(0x99F3F6FA),
    rim = Color(0xFFBDC9D7),
    highlight = Color.White,
    primaryText = Color(0xFF151C24),
    secondaryText = Color(0xFF53606E),
    accentText = Color(0xFF314254),
    action = Color(0xFF2B3A4A),
    onAction = Color(0xFFF6F9FC),
    mutedFill = Color(0xFFE3EAF2),
    heroStart = Color(0xFFF8FAFD),
    heroEnd = Color(0xFFE4ECF4),
    heroInk = Color(0xFF141B22),
    heroSecondary = Color(0xFF4A5867),
    heroTrack = Color(0xFFC7D3DF),
    heroProgress = Color(0xFF314254),
)

private val Dark = IrlColors(
    background = Ink,
    ambient = Color(0xFF283543),
    glass = Color(0x6E121921),
    rim = Color(0xFF3E4E5E),
    highlight = Color(0xFFE6EEF6),
    primaryText = Color(0xFFF3F6FA),
    secondaryText = Color(0xFFAAB6C4),
    accentText = LunarSilver,
    action = LunarSilver,
    onAction = Color(0xFF131A22),
    mutedFill = Color(0xFF25323F),
    heroStart = Color(0xFF222E3A),
    heroEnd = Color(0xFF141C24),
    heroInk = Color(0xFFF4F8FC),
    heroSecondary = Color(0xFFB6C3D0),
    heroTrack = Color(0xFF334252),
    heroProgress = LunarSilver,
)

internal fun softGlassColors(dark: Boolean): IrlColors = if (dark) {
    Dark.copy(
        background = Color(0xFF172722), ambient = Color(0xFF3A5041), glass = Color(0xE8263E35),
        rim = Color(0xFF47695A), highlight = Color(0xFF63887A), mutedFill = Color(0xFF30483E),
        heroStart = Color(0xFF31574C), heroEnd = Color(0xFF23342E),
    )
} else {
    Light.copy(
        ambient = Color(0xFFEAF5E9), glass = Color(0xEFEDFAF0),
        heroStart = Color(0xFFECF6EB), heroEnd = Color(0xFFCCE9DE),
    )
}

@OptIn(ExperimentalTextApi::class)
private val Inter = FontFamily(
    Font(R.font.irl_inter, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.irl_inter, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
)

@OptIn(ExperimentalTextApi::class)
internal val SpaceGroteskFont = FontFamily(
    Font(R.font.irl_space_grotesk, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.irl_space_grotesk, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.irl_space_grotesk, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

@OptIn(ExperimentalTextApi::class)
internal val ManropeFont = FontFamily(
    Font(R.font.irl_manrope, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.irl_manrope, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.irl_manrope, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
)

@OptIn(ExperimentalTextApi::class)
internal val IrlDisplayTitle = TextStyle(
    fontFamily = FontFamily(
        Font(
            R.font.irl_bricolage_grotesque,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(800), FontVariation.opticalSizing(30.sp)),
        ),
    ),
    fontWeight = FontWeight.ExtraBold,
    fontSize = 30.sp,
    lineHeight = 34.sp,
    letterSpacing = 0.sp,
)

private val IrlTypography = Typography(
    displayLarge = TextStyle(fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 58.sp, lineHeight = 64.sp, letterSpacing = (-3.2).sp),
    headlineLarge = TextStyle(fontFamily = SpaceGroteskFont, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-1.4).sp),
    headlineMedium = TextStyle(fontFamily = SpaceGroteskFont, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-.6).sp),
    titleLarge = TextStyle(fontFamily = SpaceGroteskFont, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-.3).sp),
    titleMedium = TextStyle(fontFamily = SpaceGroteskFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = ManropeFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = ManropeFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = ManropeFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = SpaceGroteskFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = SpaceGroteskFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = .12.sp),
)

@Composable
internal fun IrlTheme(settings: UiSettings, content: @Composable () -> Unit) {
    val dark = when (settings.appearance) {
        "Light" -> false
        "Dark" -> true
        else -> isSystemInDarkTheme()
    }
    val base = if (dark) Dark else Light
    val finish = if (settings.twilightEnabled) {
        if (dark) base.copy(
            ambient = Color(0xFF302C40), glass = Color(0xED262332), rim = Color(0xFF51495E),
            heroStart = Color(0xFF39344E), heroEnd = Color(0xFF272937),
        ) else base.copy(
            ambient = Color(0xFFE5DFF0), glass = Color(0xDFFAF8FF), rim = Color(0xFFDAD5E8),
            heroStart = Color(0xFFF1EDF9), heroEnd = Color(0xFFDEDCEB),
        )
    } else if (settings.cosmeticThemeEnabled) {
        softGlassColors(dark)
    } else base
    val colors = if (settings.irisEnabled) {
        val accent = if (dark) Color(0xFFD6C4FB) else Color(0xFF584179)
        finish.copy(action = accent, accentText = accent, heroProgress = accent,
            onAction = if (dark) Color(0xFF30243F) else Color.White)
    } else finish
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    val window = LocalActivity.current?.window
    SideEffect {
        if (window != null) {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(
        LocalIrlColors provides colors,
        LocalContentColor provides colors.primaryText,
        LocalIrlMotion provides (!settings.reducedMotion && ValueAnimator.areAnimatorsEnabled()),
        LocalRioCosmetic provides settings.selectedRioCosmetic,
    ) {
        MaterialTheme(
            colorScheme = scheme.copy(
                background = colors.background,
                onBackground = colors.primaryText,
                surface = colors.background,
                onSurface = colors.primaryText,
                onSurfaceVariant = colors.secondaryText,
                surfaceVariant = colors.mutedFill,
                surfaceContainerHigh = if (dark) Color(0xFF1D232A) else Color(0xFFEFF3F7),
                primary = colors.action,
                onPrimary = colors.onAction,
                secondaryContainer = colors.mutedFill,
                onSecondaryContainer = colors.accentText,
                outline = colors.rim,
            ),
            typography = IrlTypography,
            content = content,
        )
    }
}

@Composable
internal fun IrlBackdrop(content: @Composable BoxScope.() -> Unit) {
    val colors = irlColors
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.radialGradient(
                listOf(colors.ambient, colors.background),
                center = Offset(size.width * .86f, size.height * .05f),
                radius = size.maxDimension * .63f,
            ))
        }
        content()
    }
}

internal val GlassShape = RoundedCornerShape(24.dp)

internal fun Modifier.glassSurface(
    colors: IrlColors, shape: Shape = GlassShape,
    elevation: Dp = 0.dp,
    fill: Brush = Brush.verticalGradient(listOf(colors.glass, colors.glass.copy(alpha = (colors.glass.alpha * 0.85f).coerceAtLeast(0.36f)))),
): Modifier = shadow(elevation, shape, clip = false)
    .clip(shape).background(fill)
    .drawWithCache {
        val reflection = Brush.radialGradient(
            listOf(colors.highlight.copy(alpha = .05f), Color.Transparent),
            center = Offset(size.width * .83f, 0f), radius = size.maxDimension.coerceAtLeast(1f) * .52f,
        )
        onDrawBehind { drawRect(reflection) }
    }
    .border(0.75.dp, Brush.verticalGradient(listOf(colors.highlight.copy(alpha = .28f), colors.rim.copy(alpha = .22f))), shape)

@Composable
internal fun GlassCard(
    modifier: Modifier = Modifier,
    spacing: Dp = 11.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().glassSurface(irlColors).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

@Composable
internal fun pressScale(interaction: MutableInteractionSource) = animateFloatAsState(
    if (interaction.collectIsPressedAsState().value && LocalIrlMotion.current) .955f else 1f,
    if (LocalIrlMotion.current) spring(dampingRatio = .66f, stiffness = 580f) else snap(),
    label = "Press feedback",
)

@Composable
internal fun IrlButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    icon: IrlIcon? = null,
) {
    val colors = irlColors
    val foreground = when {
        !enabled -> colors.secondaryText
        filled -> colors.onAction
        else -> colors.accentText
    }
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val sounds = LocalIrlSounds.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    Row(
        modifier.heightIn(min = 48.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; shape = CircleShape; clip = true }
            .clip(CircleShape)
            .touchGlareAndElastic(colors.highlight, CircleShape, enabled = enabled)
            .background(if (filled && enabled) colors.action else colors.mutedFill)
            .clickable(interactionSource = interaction, indication = null,
                enabled = enabled, role = Role.Button, onClick = {
                    view.performLightClick(haptics)
                    sounds?.play(IrlSoundCue.CONFIRM)
                    onClick()
                })
            .padding(horizontal = 17.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) IrlGlyph(icon, foreground, Modifier.size(17.dp))
        Text(label, color = foreground, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun CircleButton(icon: IrlIcon, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val sounds = LocalIrlSounds.current
    Box(
        Modifier.size(48.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; shape = CircleShape; clip = true }
            .glassSurface(irlColors, CircleShape)
            .touchGlareAndElastic(irlColors.highlight, CircleShape)
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null,
                role = Role.Button, onClick = {
                    sounds?.play(IrlSoundCue.NAVIGATION)
                    onClick()
                }),
        contentAlignment = Alignment.Center,
    ) {
        IrlGlyph(icon, irlColors.primaryText, Modifier.size(22.dp))
    }
}

@Composable
internal fun PageTitle(
    title: String,
    description: String? = null,
    titleStyle: TextStyle = MaterialTheme.typography.headlineLarge,
    action: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                title, color = irlColors.primaryText, style = titleStyle,
                modifier = Modifier.semantics { heading() },
            )
            if (description != null) Text(description, color = irlColors.secondaryText, style = MaterialTheme.typography.bodyMedium)
        }
        action()
    }
}

internal enum class IrlIcon { Home, Task, Space, Reward, Settings, Plus, Back, Usage, Notification, Battery, Time, Arrow, Check, Close, Spark, Expand, Collapse, Share, Call, Message, Bolt, Play, Edit }

@Composable
internal fun IrlGlyph(icon: IrlIcon, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        val line = unit * 1.65f
        val outline = Stroke(width = line, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun point(x: Float, y: Float) = Offset(x * unit, y * unit)
        fun segment(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(color, point(x1, y1), point(x2, y2), line, StrokeCap.Round)
        }
        fun chain(vararg coordinates: Float, closed: Boolean = false) {
            val path = Path().apply {
                moveTo(coordinates[0] * unit, coordinates[1] * unit)
                for (index in 2 until coordinates.size step 2) {
                    lineTo(coordinates[index] * unit, coordinates[index + 1] * unit)
                }
                if (closed) close()
            }
            drawPath(path, color, style = outline)
        }
        when (icon) {
            IrlIcon.Call -> chain(5f, 3f, 9f, 3f, 11f, 8f, 8f, 10f, 10f, 13f, 14f, 16f,
                16f, 13f, 21f, 15f, 21f, 20f, 18f, 21f, 12f, 19f, 6f, 13f, 3f, 6f, closed = true)
            IrlIcon.Message -> {
                chain(4f, 4f, 20f, 4f, 20f, 17f, 10f, 17f, 4f, 21f, closed = true)
                segment(8f, 9f, 16f, 9f)
                segment(8f, 13f, 12f, 13f)
            }
            IrlIcon.Bolt -> chain(14f, 2f, 4f, 14f, 11f, 14f, 10f, 22f, 20f, 10f, 13f, 10f, closed = true)
            IrlIcon.Play -> {
                drawRoundRect(color, point(4f, 3f), Size(unit * 16, unit * 18), CornerRadius(unit * 4), style = outline)
                chain(10f, 8f, 16f, 12f, 10f, 16f, closed = true)
            }
            IrlIcon.Edit -> {
                chain(5f, 15f, 17f, 3f, 21f, 7f, 9f, 19f, 3f, 21f, closed = true)
                segment(14f, 6f, 18f, 10f)
            }
            IrlIcon.Home -> chain(3f, 10.5f, 12f, 3.2f, 21f, 10.5f, 20f, 20f, 15f, 20f, 15f, 15f, 9f, 15f, 9f, 20f, 4f, 20f, closed = true)
            IrlIcon.Task -> {
                drawRoundRect(color, point(4f, 4f), Size(unit * 16, unit * 16), CornerRadius(unit * 4), style = outline)
                chain(8f, 12f, 11f, 15f, 16f, 9f)
            }
            IrlIcon.Space -> {
                drawRoundRect(color, point(4f, 5f), Size(unit * 16, unit * 14), CornerRadius(unit * 3), style = outline)
                segment(10.5f, 5f, 10.5f, 19f)
                segment(10.5f, 12f, 20f, 12f)
            }
            IrlIcon.Reward -> chain(12f, 2.7f, 15.1f, 8.5f, 21.8f, 9.6f, 17.2f, 14.7f, 17.9f, 21f, 12f, 18.3f, 6.1f, 21f, 6.8f, 14.7f, 2.2f, 9.6f, 8.9f, 8.5f, closed = true)
            IrlIcon.Settings -> {
                drawCircle(color, unit * 3, point(12f, 12f), style = outline)
                for (index in 0 until 8) {
                    val angle = index * PI / 4
                    val x = cos(angle).toFloat()
                    val y = sin(angle).toFloat()
                    segment(12f + 7f * x, 12f + 7f * y, 12f + 9f * x, 12f + 9f * y)
                }
                drawCircle(color, unit * 7, point(12f, 12f), style = outline)
            }
            IrlIcon.Plus -> {
                segment(5f, 12f, 19f, 12f)
                segment(12f, 5f, 12f, 19f)
            }
            IrlIcon.Back -> {
                chain(11f, 5f, 4f, 12f, 11f, 19f)
                segment(4f, 12f, 20f, 12f)
            }
            IrlIcon.Usage -> {
                drawRoundRect(color, point(6f, 3f), Size(unit * 12, unit * 18), CornerRadius(unit * 3), style = outline)
                segment(10.5f, 17.5f, 13.5f, 17.5f)
            }
            IrlIcon.Notification -> {
                chain(4f, 16.5f, 6.5f, 13f, 6.5f, 9f, 7.5f, 6.4f, 10f, 4.8f, 14f, 4.8f, 16.5f, 6.4f, 17.5f, 9f, 17.5f, 13f, 20f, 16.5f, closed = true)
                chain(9.5f, 19.5f, 12f, 21f, 14.5f, 19.5f)
            }
            IrlIcon.Battery -> {
                drawRoundRect(color, point(3f, 7f), Size(unit * 16, unit * 10), CornerRadius(unit * 2.5f), style = outline)
                segment(21f, 10.5f, 21f, 13.5f)
                chain(11.5f, 9.5f, 9.5f, 12.3f, 12.5f, 12.3f, 10.5f, 14.7f)
            }
            IrlIcon.Time -> {
                drawCircle(color, unit * 8.5f, point(12f, 12f), style = outline)
                chain(12f, 6.5f, 12f, 12f, 15.7f, 14.2f)
            }
            IrlIcon.Arrow -> chain(9f, 5f, 16f, 12f, 9f, 19f)
            IrlIcon.Expand -> chain(5f, 9f, 12f, 16f, 19f, 9f)
            IrlIcon.Collapse -> chain(5f, 15f, 12f, 8f, 19f, 15f)
            IrlIcon.Check -> chain(5f, 12f, 10f, 17f, 19f, 7f)
            IrlIcon.Close -> {
                segment(7f, 7f, 17f, 17f)
                segment(17f, 7f, 7f, 17f)
            }
            IrlIcon.Spark -> chain(12f, 2.5f, 14.5f, 9.5f, 21.5f, 12f, 14.5f, 14.5f, 12f, 21.5f, 9.5f, 14.5f, 2.5f, 12f, 9.5f, 9.5f, closed = true)
            IrlIcon.Share -> {
                drawCircle(color, unit * 2.1f, point(18f, 5.4f), style = outline)
                drawCircle(color, unit * 2.1f, point(6f, 12f), style = outline)
                drawCircle(color, unit * 2.1f, point(18f, 18.6f), style = outline)
                segment(7.9f, 10.9f, 16.1f, 6.5f)
                segment(7.9f, 13.1f, 16.1f, 17.5f)
            }
        }
    }
}

internal fun DrawScope.drawTrackArc(color: Color, fraction: Float, stroke: Float) {
    drawArc(
        color = color,
        startAngle = -90f,
        sweepAngle = 360f * fraction,
        useCenter = false,
        topLeft = Offset(stroke, stroke),
        size = Size(size.width - stroke * 2, size.height - stroke * 2),
        style = Stroke(width = stroke, cap = StrokeCap.Round),
    )
}
