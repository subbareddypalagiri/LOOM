package com.chevi.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object LoomPalette {
    val AbyssalBg = Color(0xFF06080D)
    val CardMatte = Color(0xFF0E131D)
    val CardElevated = Color(0xFF151C2B)
    val NavObsidian = Color(0xFF0B0F17)

    val Gold = Color(0xFFE9C77B)
    val GoldBright = Color(0xFFF6DCA0)
    val GoldMuted = Color(0xFFB59656)
    val Aqua = Color(0xFF5EEAD4)
    val AquaDeep = Color(0xFF0F766E)
    val Coral = Color(0xFFFB7185)
    val Emerald = Color(0xFF4ADE80)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val Hairline = Color(0x14FFFFFF)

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

fun Modifier.pressScale(
    interactionSource: MutableInteractionSource? = null,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun LoomAuroraBackdrop(
    isActive: Boolean,
    content: @Composable () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "aurora")
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LoomPalette.AbyssalBg),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val aquaAlpha = if (isActive) 0.14f else 0.08f
            val goldAlpha = if (isActive) 0.11f else 0.06f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LoomPalette.Aqua.copy(alpha = aquaAlpha), Color.Transparent),
                    center = Offset(w * (0.22f + 0.08f * drift), h * 0.14f),
                    radius = w * 0.85f,
                ),
                center = Offset(w * (0.22f + 0.08f * drift), h * 0.14f),
                radius = w * 0.85f,
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LoomPalette.Gold.copy(alpha = goldAlpha), Color.Transparent),
                    center = Offset(w * (0.82f - 0.08f * drift), h * 0.24f),
                    radius = w * 0.78f,
                ),
                center = Offset(w * (0.82f - 0.08f * drift), h * 0.24f),
                radius = w * 0.78f,
            )
        }
        content()
    }
}

@Composable
fun LoomGlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    val rimColors = if (accentBorder) {
        listOf(
            LoomPalette.Gold.copy(alpha = 0.42f),
            LoomPalette.Aqua.copy(alpha = 0.18f),
            Color.White.copy(alpha = 0.04f),
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.02f),
        )
    }

    Surface(
        shape = shape,
        color = if (elevated) LoomPalette.CardElevated else LoomPalette.CardMatte,
        border = BorderStroke(1.dp, Brush.verticalGradient(rimColors)),
        tonalElevation = 0.dp,
        shadowElevation = if (elevated) 14.dp else 6.dp,
        modifier = modifier.fillMaxWidth(),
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
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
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
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(Brush.horizontalGradient(gradientColors))
            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content,
        )
    }
}
