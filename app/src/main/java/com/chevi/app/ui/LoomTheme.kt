package com.chevi.app.ui

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chevi.app.service.VoicePhase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object LoomPalette {
    val AbyssalBg = Color(0xFF05070B)
    val CardMatte = Color(0xFF0D121D)
    val CardElevated = Color(0xFF141C2B)
    val CardGlass = Color(0xC20D121D)
    val CardGlassHigh = Color(0xD4141C2B)
    val DockGlass = Color(0xDB0A0E17)
    val NavObsidian = Color(0xFF090D15)
    val SheetObsidian = Color(0xFF0A111A)
    val FollowUpSurface = Color(0xFF191219)

    val Gold = Color(0xFFE9C77B)
    val GoldBright = Color(0xFFF6DCA0)
    val GoldMuted = Color(0xFFC9A968)
    val GoldLabel = Color(0xFFC9A968)
    val Aqua = Color(0xFF5EEAD4)
    val AquaDeep = Color(0xFF0F766E)
    val Iris = Color(0xFFA78BFA)
    val Coral = Color(0xFFFB7185)
    val Emerald = Color(0xFF4ADE80)
    val IndigoDeep = Color(0xFF1E294A)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val Hairline = Color(0x16FFFFFF)
    val SpecularPeak = Color(0x3DFFFFFF)
    val SpecularMid = Color(0x14FFFFFF)
    val SpecularFade = Color(0x05FFFFFF)
    val VoidVignette = Color(0xAA020306)

    // Matte classroom chalkboard Z-axis tokens
    val ChalkBg = Color(0xFF091310)
    val ChalkBgEdge = Color(0xFF050B09)
    val ChalkTray = Color(0xFF101D19)
    val ChalkCodeBg = Color(0xFF040908)
    val ChalkRimGold = Color(0x66E9C77B)
    val ChalkRimSage = Color(0x2E5EEAD4)
    val ChalkText = Color(0xFFF3F6F4)
    val ChalkTextMuted = Color(0xFF9FB0A9)
    val ChalkDustGrain = Color(0x09FFFFFF)
    val ChalkGoldAccent = Color(0xFFF2D28B)
    val ChalkMintAccent = Color(0xFF7BE8BE)
    val ChalkDivider = Color(0x16D1FAE5)
}

object LoomBrushes {
    val GoldText = Brush.linearGradient(
        listOf(Color(0xFFFFF1C9), LoomPalette.GoldBright, LoomPalette.GoldMuted),
    )
    val StudioTitle = Brush.linearGradient(
        listOf(LoomPalette.TextPrimary, LoomPalette.Aqua),
    )
    val PrimaryCta = Brush.horizontalGradient(
        listOf(Color(0xFFF9E2AA), LoomPalette.Gold, LoomPalette.Aqua),
    )
    val DangerCta = Brush.horizontalGradient(
        listOf(Color(0xFFFB7185), Color(0xFFE11D48)),
    )
}

object LoomMotion {
    val PressSpring = spring<Float>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
    val PillExpand = spring<IntSize>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
    val TabCrossfade = tween<Float>(durationMillis = 190, easing = FastOutSlowInEasing)
}

val LoomTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp,
        color = LoomPalette.TextPrimary,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
        color = LoomPalette.TextPrimary,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        color = LoomPalette.TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = LoomPalette.TextPrimary,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp,
        color = LoomPalette.GoldLabel,
    ),
)

/**
 * Tactile spring scale bound to a shared MutableInteractionSource.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource? = null,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = LoomMotion.PressSpring,
        label = "press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Combined pressable modifier that guarantees scale physics, optional haptics,
 * and clickable handling always share ONE MutableInteractionSource.
 */
fun Modifier.loomPressable(
    onClick: () -> Unit,
    pressedScale: Float = 0.96f,
    haptic: Boolean = true,
    enabled: Boolean = true,
): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = LoomMotion.PressSpring,
        label = "loom_press",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = src,
            indication = null,
            enabled = enabled,
            role = Role.Button,
        ) {
            if (haptic) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

private fun createGrainBitmap(width: Int = 128, height: Int = 128): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(width * height)
    var seed = 0x5A3C9E21L
    for (i in pixels.indices) {
        seed = (seed * 6364136223846793005L + 1442695040888963407L)
        val n = ((seed ushr 32) and 0xFF).toInt()
        val alpha = 7 + (n % 10)
        val lum = if ((n and 1) == 0) 0xFF else 0x00
        pixels[i] = (alpha shl 24) or (lum shl 16) or (lum shl 8) or lum
    }
    bmp.setPixels(pixels, 0, width, 0, 0, width, height)
    return bmp
}

@Composable
fun LoomAuroraBackdrop(
    isActive: Boolean,
    voicePhase: VoicePhase = VoicePhase.IDLE,
    isMuted: Boolean = false,
    content: @Composable () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "aurora")
    val theta by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aurora_theta",
    )
    val grainBrush = remember {
        ShaderBrush(
            ImageShader(
                createGrainBitmap(128, 128).asImageBitmap(),
                TileMode.Repeated,
                TileMode.Repeated,
            ),
        )
    }

    val targetPrimary = when {
        isMuted -> LoomPalette.Coral
        isActive || voicePhase == VoicePhase.LISTENING || voicePhase == VoicePhase.LIVE_CALL -> LoomPalette.Aqua
        voicePhase == VoicePhase.THINKING || voicePhase == VoicePhase.SPEAKING -> LoomPalette.GoldBright
        else -> LoomPalette.Aqua
    }
    val primaryColor by animateColorAsState(targetPrimary, tween(600), label = "aurora_primary")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LoomPalette.AbyssalBg),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val t = theta.toDouble()
            val primaryAlpha = if (isActive || isMuted) 0.16f else 0.08f
            val goldAlpha = if (isActive) 0.12f else 0.055f

            // Blob A — Primary Aqua/Phase harmonic
            val ax = w * (0.22f + 0.14f * cos(t).toFloat())
            val ay = h * (0.14f + 0.08f * sin(2.0 * t).toFloat())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = primaryAlpha), Color.Transparent),
                    center = Offset(ax, ay),
                    radius = w * 0.92f,
                ),
                center = Offset(ax, ay),
                radius = w * 0.92f,
            )

            // Blob B — Champagne Gold counter-harmonic
            val bx = w * (0.80f + 0.12f * sin(t + 1.4).toFloat())
            val by = h * (0.28f + 0.10f * cos(t).toFloat())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LoomPalette.Gold.copy(alpha = goldAlpha), Color.Transparent),
                    center = Offset(bx, by),
                    radius = w * 0.84f,
                ),
                center = Offset(bx, by),
                radius = w * 0.84f,
            )

            // Blob C — Deep Indigo horizon anchor behind the floating dock
            val cx = w * (0.50f + 0.16f * sin(t * 0.5).toFloat())
            val cy = h * (0.88f + 0.05f * cos(t).toFloat())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LoomPalette.IndigoDeep.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.96f,
                ),
                center = Offset(cx, cy),
                radius = w * 0.96f,
            )

            // Radial OLED vignette
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.45f to Color.Transparent,
                        1.0f to LoomPalette.VoidVignette,
                    ),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = max(w, h) * 0.82f,
                ),
            )

            // Ultra-subtle film grain eliminating 8-bit gradient banding
            drawRect(brush = grainBrush, alpha = 0.045f)
        }
        content()
    }
}

@Composable
fun LoomGlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val rimColors = if (accentBorder) {
        listOf(
            LoomPalette.GoldBright.copy(alpha = 0.52f),
            LoomPalette.Aqua.copy(alpha = 0.22f),
            LoomPalette.SpecularFade,
        )
    } else {
        listOf(
            LoomPalette.SpecularPeak,
            LoomPalette.SpecularMid,
            LoomPalette.SpecularFade,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (elevated) 16.dp else 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = if (accentBorder) LoomPalette.Gold.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.8f),
            )
            .clip(shape)
            .background(if (elevated) LoomPalette.CardGlassHigh else LoomPalette.CardGlass)
            .drawWithCache {
                val sheen = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (elevated) 0.075f else 0.045f),
                    0.30f to Color.Transparent,
                )
                val fresnel = Brush.linearGradient(
                    colors = rimColors,
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val crest = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.24f), Color.Transparent),
                )
                val strokePx = 1.dp.toPx()
                val radPx = 24.dp.toPx()
                val insetPx = 22.dp.toPx().coerceAtMost(size.width * 0.25f)
                onDrawBehind {
                    drawRect(brush = sheen)
                    drawRoundRect(
                        brush = fresnel,
                        cornerRadius = CornerRadius(radPx, radPx),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx),
                    )
                    drawLine(
                        brush = crest,
                        start = Offset(insetPx, strokePx),
                        end = Offset(size.width - insetPx, strokePx),
                        strokeWidth = strokePx,
                    )
                }
            },
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
fun LoomPillBadge(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .widthIn(max = 148.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(0.18f), Color.White.copy(0.05f))),
                CircleShape,
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.2.sp,
            color = LoomPalette.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun LoomPrimaryPillButton(
    onClick: () -> Unit,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.955f else 1f,
        animationSpec = LoomMotion.PressSpring,
        label = "cta_scale",
    )
    val haptics = LocalHapticFeedback.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (pressed) 0.90f else 1f
            }
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = gradientColors.first().copy(alpha = 0.35f),
                spotColor = gradientColors.last().copy(alpha = 0.35f),
            )
            .clip(CircleShape)
            .background(Brush.horizontalGradient(gradientColors))
            .drawWithCache {
                val topSheen = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.34f),
                    0.48f to Color.Transparent,
                )
                onDrawBehind { drawRect(brush = topSheen) }
            }
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .clickable(
                interactionSource = src,
                indication = null,
                role = Role.Button,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

@Composable
fun LoomSectionKicker(
    text: String,
    color: Color = LoomPalette.GoldLabel,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.4.sp,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun LoomStudioHeader(
    eyebrow: String,
    title: String,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LoomSectionKicker(text = eyebrow)
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.7).sp,
                    brush = LoomBrushes.StudioTitle,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

private data class DockTabSpec(
    val tabIndex: Int,
    val label: String,
    val icon: ImageVector,
)

private val LOOM_DOCK_TABS = listOf(
    DockTabSpec(0, "Home", Icons.Rounded.Home),
    DockTabSpec(1, "Learn", Icons.Rounded.AutoStories),
    DockTabSpec(5, "Prep", Icons.Rounded.WorkOutline),
    DockTabSpec(3, "Audio", Icons.Rounded.Headphones),
    DockTabSpec(2, "Tune", Icons.Rounded.Tune),
    DockTabSpec(4, "You", Icons.Rounded.Person),
)

/**
 * Signature floating Obsidian glass navigation dock with smart-label morphing pills,
 * diagonal Fresnel edge lighting, haptic tap feedback, and Live Call pulse badge.
 */
@Composable
fun LoomFloatingDock(
    selectedTab: Int,
    liveCallActive: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxWidth < 365.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 22.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black,
                    spotColor = Color(0xCC000000),
                )
                .clip(CircleShape)
                .background(LoomPalette.DockGlass)
                .drawWithCache {
                    val sheen = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.08f),
                        0.45f to Color.Transparent,
                    )
                    val fresnel = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.26f),
                            Color.White.copy(alpha = 0.09f),
                            Color.White.copy(alpha = 0.03f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                    val crest = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
                    )
                    val strokePx = 1.dp.toPx()
                    val r = size.height / 2f
                    onDrawBehind {
                        drawRect(brush = sheen)
                        drawRoundRect(
                            brush = fresnel,
                            cornerRadius = CornerRadius(r, r),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx),
                        )
                        drawLine(
                            brush = crest,
                            start = Offset(28.dp.toPx(), strokePx),
                            end = Offset(size.width - 28.dp.toPx(), strokePx),
                            strokeWidth = strokePx,
                        )
                    }
                }
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LOOM_DOCK_TABS.forEach { spec ->
                val selected = selectedTab == spec.tabIndex
                val iconTint by animateColorAsState(
                    if (selected) LoomPalette.GoldBright else Color(0xFF7B8BA3),
                    tween(180),
                    label = "dock_tint_${spec.tabIndex}",
                )
                val iconScale by animateFloatAsState(
                    if (selected) 1.04f else 1.0f,
                    LoomMotion.PressSpring,
                    label = "dock_scale_${spec.tabIndex}",
                )
                val src = remember { MutableInteractionSource() }
                val pressed by src.collectIsPressedAsState()
                val pressFactor by animateFloatAsState(
                    if (pressed) 0.90f else 1f,
                    LoomMotion.PressSpring,
                    label = "dock_press_${spec.tabIndex}",
                )

                Surface(
                    shape = CircleShape,
                    color = if (selected) LoomPalette.Gold.copy(alpha = 0.16f) else Color.Transparent,
                    border = if (selected) {
                        BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(LoomPalette.GoldBright.copy(alpha = 0.55f), LoomPalette.Aqua.copy(alpha = 0.16f)),
                            ),
                        )
                    } else null,
                    modifier = Modifier
                        .height(46.dp)
                        .graphicsLayer {
                            scaleX = pressFactor
                            scaleY = pressFactor
                        }
                        .animateContentSize(animationSpec = LoomMotion.PillExpand)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = src,
                            indication = null,
                            role = Role.Tab,
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(spec.tabIndex)
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(
                            horizontal = if (selected) {
                                if (compact) 11.dp else 14.dp
                            } else {
                                if (compact) 9.dp else 12.dp
                            },
                        ),
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = spec.label,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(if (selected) 20.dp else 22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                            )
                            if (spec.tabIndex == 0 && liveCallActive && !selected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(LoomPalette.Aqua),
                                )
                            }
                        }
                        if (selected) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = spec.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.1.sp,
                                color = LoomPalette.GoldBright,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
