package com.chevi.app.ui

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.chevi.app.service.VoicePhase
import kotlin.math.PI
import kotlin.math.sin

/**
 * Interactive acoustic orb displaying Loom's interwoven voice filament rings,
 * specular glass crescent, organic spring amplitude response, and real-time haptics.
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
        else -> 0.14f
    }
    val smoothLevel by animateFloatAsState(
        targetValue = targetLevel,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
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

    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val tapScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = LoomMotion.PressSpring,
        label = "orbTap",
    )
    val haptics = LocalHapticFeedback.current
    val path1 = remember { Path() }
    val path2 = remember { Path() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(156.dp)
            .graphicsLayer {
                scaleX = tapScale
                scaleY = tapScale
            }
            .clickable(
                interactionSource = src,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
    ) {
        Canvas(modifier = Modifier.size(156.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.34f

            // Ambient bloom halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = if (active) 0.34f else 0.16f),
                        secondaryGlow.copy(alpha = if (active) 0.13f else 0.05f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.50f * breathe,
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.50f * breathe,
            )

            // Outer rotating specular ring (dp-scaled for 3x/4x OLED sharpness)
            rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.90f),
                            Color.Transparent,
                            secondaryGlow.copy(alpha = 0.70f),
                            Color.Transparent,
                            primaryGlow.copy(alpha = 0.90f),
                        ),
                        center = Offset(cx, cy),
                    ),
                    center = Offset(cx, cy),
                    radius = baseR * (1.16f + 0.10f * smoothLevel),
                    style = Stroke(width = if (active) 2.2.dp.toPx() else 1.5.dp.toPx()),
                )
            }

            // Inner obsidian core disk
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1E293D), Color(0xFF080C14)),
                    center = Offset(cx, cy - baseR * 0.28f),
                    radius = baseR * 1.18f,
                ),
                center = Offset(cx, cy),
                radius = baseR,
            )
            // Directional glass rim
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.03f)),
                    start = Offset(cx - baseR, cy - baseR),
                    end = Offset(cx + baseR, cy + baseR),
                ),
                center = Offset(cx, cy),
                radius = baseR,
                style = Stroke(width = 1.dp.toPx()),
            )
            // Top-hemisphere specular glass crescent
            drawArc(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                    startY = cy - baseR * 0.92f,
                    endY = cy - baseR * 0.15f,
                ),
                startAngle = -155f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - baseR * 0.84f, cy - baseR * 0.84f),
                size = Size(baseR * 1.68f, baseR * 1.68f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )

            // Interwoven Loom acoustic twin sine waves (reused Path objects — zero GC churn)
            val waveWidth = baseR * 1.28f
            val startX = cx - waveWidth / 2f
            val maxAmp = baseR * (0.14f + 0.34f * smoothLevel)
            val steps = 32

            path1.reset()
            path2.reset()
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
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
            )
            drawPath(
                path = path2,
                brush = Brush.horizontalGradient(listOf(LoomPalette.Aqua, LoomPalette.GoldBright)),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
            )

            // Central luminous filament pillar
            val pillarW = 2.6.dp.toPx()
            val barH = baseR * (0.36f + 0.50f * smoothLevel)
            drawRoundRect(
                color = Color.White.copy(alpha = if (active) 0.94f else 0.58f),
                topLeft = Offset(cx - pillarW / 2f, cy - barH / 2f),
                size = Size(pillarW, barH),
                cornerRadius = CornerRadius(pillarW, pillarW),
            )
        }
    }
}
