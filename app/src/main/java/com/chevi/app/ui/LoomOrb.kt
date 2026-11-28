package com.chevi.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.chevi.app.service.VoicePhase
import kotlin.math.PI
import kotlin.math.sin

/**
 * Interactive acoustic orb displaying Loom's interwoven voice filament rings
 * and real-time audio reactivity across Live Call, Listening, Thinking, and Standby states.
 */
@Composable
fun LoomOrb(
    phase: VoicePhase,
    micRmsDb: Float,
    liveCallActive: Boolean,
    liveCallMuted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = liveCallActive || phase == VoicePhase.LISTENING || phase == VoicePhase.SPEAKING || phase == VoicePhase.THINKING
    val targetLevel = when {
        liveCallMuted -> 0.08f
        liveCallActive || phase == VoicePhase.LISTENING -> ((micRmsDb + 2f) / 10f).coerceIn(0.18f, 1.0f)
        phase == VoicePhase.SPEAKING || phase == VoicePhase.THINKING -> 0.58f
        else -> 0.12f
    }
    val smoothLevel by animateFloatAsState(
        targetValue = targetLevel,
        animationSpec = tween(140),
        label = "orbAmp",
    )

    val inf = rememberInfiniteTransition(label = "orbAnim")
    val phaseRad by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (active) 2400 else 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringSpin",
    )
    val breathe by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    val primaryGlow = when {
        liveCallMuted -> LoomPalette.Coral
        liveCallActive || phase == VoicePhase.LISTENING -> LoomPalette.Aqua
        phase == VoicePhase.SPEAKING || phase == VoicePhase.THINKING -> LoomPalette.Gold
        else -> LoomPalette.GoldMuted
    }
    val secondaryGlow = when {
        liveCallActive -> LoomPalette.GoldBright
        phase == VoicePhase.SPEAKING -> LoomPalette.Aqua
        else -> LoomPalette.Gold
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(148.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Canvas(modifier = Modifier.size(148.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.34f

            // Ambient bloom halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = if (active) 0.32f else 0.14f),
                        secondaryGlow.copy(alpha = if (active) 0.12f else 0.04f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.50f * breathe,
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.50f * breathe,
            )

            // Outer rotating specular ring
            rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.85f),
                            Color.Transparent,
                            secondaryGlow.copy(alpha = 0.65f),
                            Color.Transparent,
                            primaryGlow.copy(alpha = 0.85f),
                        ),
                        center = Offset(cx, cy),
                    ),
                    center = Offset(cx, cy),
                    radius = baseR * (1.16f + 0.10f * smoothLevel),
                    style = Stroke(width = if (active) 3.2f else 2.0f),
                )
            }

            // Inner obsidian core disk with specular rim
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1A2233), Color(0xFF0A0E16)),
                    center = Offset(cx, cy - baseR * 0.25f),
                    radius = baseR * 1.15f,
                ),
                center = Offset(cx, cy),
                radius = baseR,
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.03f)),
                ),
                center = Offset(cx, cy),
                radius = baseR,
                style = Stroke(width = 1.6f),
            )

            // Interwoven Loom acoustic twin sine waves across the orb core
            val waveWidth = baseR * 1.25f
            val startX = cx - waveWidth / 2f
            val maxAmp = baseR * (0.14f + 0.34f * smoothLevel)
            val steps = 28

            val path1 = Path()
            val path2 = Path()
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = startX + t * waveWidth
                val envelope = sin(t * PI).toFloat()
                val y1 = cy + sin((t * 2.4f * PI + phaseRad).toDouble()).toFloat() * maxAmp * envelope
                val y2 = cy - sin((t * 2.4f * PI - phaseRad * 0.9f).toDouble()).toFloat() * maxAmp * 0.85f * envelope
                if (i == 0) {
                    path1.moveTo(x, y1)
                    path2.moveTo(x, y2)
                } else {
                    path1.lineTo(x, y1)
                    path2.lineTo(x, y2)
                }
            }

            drawPath(
                path = path1,
                brush = Brush.horizontalGradient(listOf(LoomPalette.GoldBright, LoomPalette.Aqua)),
                style = Stroke(width = 4.2f, cap = StrokeCap.Round),
            )
            drawPath(
                path = path2,
                brush = Brush.horizontalGradient(listOf(LoomPalette.Aqua, LoomPalette.GoldBright)),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round),
            )

            // Subtle vertical central filament pillar
            val barH = baseR * (0.36f + 0.50f * smoothLevel)
            drawRoundRect(
                color = Color.White.copy(alpha = if (active) 0.92f else 0.55f),
                topLeft = Offset(cx - 2.2f, cy - barH / 2f),
                size = Size(4.4f, barH),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }
    }
}
