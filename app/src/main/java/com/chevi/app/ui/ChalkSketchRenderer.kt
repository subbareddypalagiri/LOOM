package com.chevi.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.chevi.app.learn.ChalkSketchSpec
import com.chevi.app.learn.SketchArrow
import com.chevi.app.learn.SketchBox
import com.chevi.app.learn.SketchKind
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val POINTER_TOKEN_REGEX = Regex("""\b(mid|l|r|left|right|low|high|ptr|head|tail|top)\b""")

/**
 * Genuine hand-drawn chalk style Blackboard Visual Sketch renderer.
 * Draws Memory Stack/Heap pointer curves, 2D Decision Diamonds & Branching Flowcharts,
 * Indexed Memory Cell Traces with pointer arrows, Teacher VS Split/Venn Diagrams,
 * Connected Node Graphs/Trees, and Serpentine Architecture Diagrams directly on Canvas.
 */
@Composable
fun ChalkSketchBoard(
    sketch: ChalkSketchSpec,
    modifier: Modifier = Modifier,
    highlightStepHint: Int = -1,
    interactiveTapFocus: Boolean = true,
) {
    if (!sketch.isNotEmpty) return

    var focusedBoxIdx by remember(sketch) { mutableIntStateOf(highlightStepHint) }
    val activeFocus = if (highlightStepHint >= 0) highlightStepHint else focusedBoxIdx

    val sketchBadge = when (sketch.kind) {
        SketchKind.MEMORY_MAP -> "MEMORY SKETCH"
        SketchKind.FLOW_BRANCH -> "FLOWCHART SKETCH"
        SketchKind.ARRAY_TRACE -> "CELL TRACE SKETCH"
        SketchKind.COMPARE_SPLIT -> "VS COMPARISON SKETCH"
        SketchKind.GRAPH_TREE -> "NODE SKETCH"
        SketchKind.FLOW_PIPELINE -> "ARCHITECTURE SKETCH"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF06100D))
            .border(1.dp, LoomPalette.ChalkGoldAccent.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
    ) {
        // Subtle chalkboard dot grid + corner chalk dust wash
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 20.dp.toPx()
            val dotColor = Color(0x0DFFFFFF)
            var x = step * 0.6f
            while (x < size.width) {
                var y = step * 0.6f
                while (y < size.height) {
                    drawCircle(color = dotColor, radius = 0.9.dp.toPx(), center = Offset(x, y))
                    y += step
                }
                x += step
            }
            // Inner chalk margin frame ticks at corners
            val m = 7.dp.toPx()
            val tick = 10.dp.toPx()
            val tickColor = LoomPalette.ChalkGoldAccent.copy(alpha = 0.22f)
            drawLine(tickColor, Offset(m, m), Offset(m + tick, m), strokeWidth = 1.2.dp.toPx())
            drawLine(tickColor, Offset(m, m), Offset(m, m + tick), strokeWidth = 1.2.dp.toPx())
            drawLine(tickColor, Offset(size.width - m, m), Offset(size.width - m - tick, m), strokeWidth = 1.2.dp.toPx())
            drawLine(tickColor, Offset(size.width - m, m), Offset(size.width - m, m + tick), strokeWidth = 1.2.dp.toPx())
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sketch.title.ifBlank { sketchBadge },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoomPalette.ChalkGoldAccent,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = LoomPalette.Aqua.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, LoomPalette.Aqua.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = sketchBadge,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.05.em,
                        color = LoomPalette.Aqua,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            when (sketch.kind) {
                SketchKind.MEMORY_MAP -> MemoryMapChalkSketch(
                    sketch = sketch,
                    focusedIdx = activeFocus,
                    onTapBox = { idx -> if (interactiveTapFocus) focusedBoxIdx = if (focusedBoxIdx == idx) -1 else idx },
                )

                SketchKind.FLOW_BRANCH -> FlowBranchChalkSketch(
                    sketch = sketch,
                    focusedIdx = activeFocus,
                    onTapBox = { idx -> if (interactiveTapFocus) focusedBoxIdx = if (focusedBoxIdx == idx) -1 else idx },
                )

                SketchKind.ARRAY_TRACE -> ArrayTraceChalkSketch(
                    sketch = sketch,
                    focusedIdx = activeFocus,
                    onTapBox = { idx -> if (interactiveTapFocus) focusedBoxIdx = if (focusedBoxIdx == idx) -1 else idx },
                )

                SketchKind.COMPARE_SPLIT -> CompareSplitChalkSketch(
                    sketch = sketch,
                    focusedIdx = activeFocus,
                    onTapBox = { idx -> if (interactiveTapFocus) focusedBoxIdx = if (focusedBoxIdx == idx) -1 else idx },
                )

                SketchKind.GRAPH_TREE -> GraphNodesChalkSketch(
                    sketch = sketch,
                    focusedIdx = activeFocus,
                    onTapBox = { idx -> if (interactiveTapFocus) focusedBoxIdx = if (focusedBoxIdx == idx) -1 else idx },
                )

                SketchKind.FLOW_PIPELINE -> SerpentinePipelineChalkSketch(
                    sketch = sketch,
                    focusedIdx = activeFocus,
                    onTapBox = { idx -> if (interactiveTapFocus) focusedBoxIdx = if (focusedBoxIdx == idx) -1 else idx },
                )
            }

            val selectedBox = activeFocus.takeIf { it in sketch.boxes.indices }?.let { sketch.boxes[it] }
            val bottomNote = if (selectedBox != null && selectedBox.detail.isNotBlank()) {
                "${selectedBox.label}: ${selectedBox.detail}"
            } else {
                sketch.footerNote
            }
            if (bottomNote.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (selectedBox != null) "Inspecting:" else "Chalk Takeaway:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomPalette.ChalkMintAccent,
                    )
                    Text(
                        text = bottomNote,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = LoomPalette.ChalkText.copy(alpha = 0.9f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoryMapChalkSketch(
    sketch: ChalkSketchSpec,
    focusedIdx: Int,
    onTapBox: (Int) -> Unit,
) {
    val indexedBoxes = sketch.boxes.mapIndexed { idx, box -> idx to box }
    val leftItems = indexedBoxes.filter { (_, b) -> b.zone == "left" || b.zone == "stack" }
        .ifEmpty { indexedBoxes.take((indexedBoxes.size + 1) / 2) }
    val leftIndices = leftItems.map { it.first }.toSet()
    val rightItems = indexedBoxes.filter { it.first !in leftIndices }

    val rowCount = maxOf(leftItems.size, rightItems.size).coerceAtLeast(1)
    val cardCenterY = remember(sketch.boxes) { mutableStateMapOf<Int, Float>() }
    var bridgeTopInRoot by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Middle curved Bezier pointer canvas overlay between Stack & Heap columns
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = sketch.leftHeader.ifBlank { "STACK FRAMES" },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.07.em,
                    color = LoomPalette.ChalkGoldAccent,
                )
                leftItems.forEach { (origIdx, box) ->
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            cardCenterY[origIdx] = coords.positionInRoot().y + coords.size.height / 2f
                        },
                    ) {
                        ChalkSketchNodeCard(
                            box = box,
                            accent = LoomPalette.ChalkGoldAccent,
                            highlighted = origIdx == focusedIdx || box.active,
                            onClick = { onTapBox(origIdx) },
                        )
                    }
                }
            }

            // Center pointer bridge Canvas drawing curved chalk Bezier arrows aligned to measured card centers
            val minCanvasHeight = (rowCount * 62 + 24).dp
            Canvas(
                modifier = Modifier
                    .width(56.dp)
                    .height(minCanvasHeight)
                    .onGloballyPositioned { coords ->
                        bridgeTopInRoot = coords.positionInRoot().y
                    },
            ) {
                val midX = size.width / 2f
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(midX, 16.dp.toPx()),
                    end = Offset(midX, size.height - 6.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                )

                val leftPosMap = leftItems.mapIndexed { pos, (idx, _) -> idx to pos }.toMap()
                val rightPosMap = rightItems.mapIndexed { pos, (idx, _) -> idx to pos }.toMap()
                val topOffset = 40.dp.toPx()
                val rowPitch = 58.dp.toPx()

                val arrowsToDraw = if (sketch.arrows.isNotEmpty()) {
                    sketch.arrows
                } else {
                    leftItems.zip(rightItems).map { (l, r) -> SketchArrow(l.first, r.first) }
                }

                arrowsToDraw.forEach { arrow ->
                    val lRow = leftPosMap[arrow.fromIndex]
                    val rRow = rightPosMap[arrow.toIndex]
                    if (lRow != null && rRow != null) {
                        val measuredY1 = cardCenterY[arrow.fromIndex]?.let { it - bridgeTopInRoot }
                        val measuredY2 = cardCenterY[arrow.toIndex]?.let { it - bridgeTopInRoot }
                        val y1 = measuredY1 ?: (topOffset + lRow * rowPitch)
                        val y2 = measuredY2 ?: (topOffset + rRow * rowPitch)
                        val isHot = arrow.fromIndex == focusedIdx || arrow.toIndex == focusedIdx
                        val strokeClr = if (isHot) LoomPalette.ChalkGoldAccent else LoomPalette.Aqua
                        drawCurvedChalkArrow(
                            start = Offset(2.dp.toPx(), y1),
                            end = Offset(size.width - 4.dp.toPx(), y2),
                            color = strokeClr,
                            dashed = arrow.dashed,
                            strokeDp = if (isHot) 2.4f else 1.8f,
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = sketch.rightHeader.ifBlank { "HEAP STORAGE" },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.07.em,
                    color = LoomPalette.Aqua,
                )
                rightItems.forEach { (origIdx, box) ->
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            cardCenterY[origIdx] = coords.positionInRoot().y + coords.size.height / 2f
                        },
                    ) {
                        ChalkSketchNodeCard(
                            box = box,
                            accent = LoomPalette.Aqua,
                            highlighted = origIdx == focusedIdx || box.active,
                            onClick = { onTapBox(origIdx) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowBranchChalkSketch(
    sketch: ChalkSketchSpec,
    focusedIdx: Int,
    onTapBox: (Int) -> Unit,
) {
    val startBox = sketch.boxes.getOrNull(0)
    val decisionBox = sketch.boxes.getOrNull(1)
    val trueBox = sketch.boxes.getOrNull(2)
    val falseBox = sketch.boxes.getOrNull(3)
    val mergeBox = sketch.boxes.getOrNull(4)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (startBox != null) {
            Box(modifier = Modifier.fillMaxWidth(0.72f)) {
                ChalkSketchNodeCard(
                    box = startBox,
                    accent = LoomPalette.ChalkGoldAccent,
                    highlighted = focusedIdx == 0 || startBox.active,
                    pillShape = true,
                    onClick = { onTapBox(0) },
                )
            }
            VerticalChalkArrow(color = LoomPalette.ChalkGoldAccent, label = "enters")
        }

        if (decisionBox != null) {
            // Drawn Diamond Decision Node on Canvas with Condition Text
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(68.dp)
                    .clickable { onTapBox(1) },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val path = Path().apply {
                        moveTo(cx, 3.dp.toPx())
                        lineTo(size.width - 6.dp.toPx(), cy)
                        lineTo(cx, size.height - 3.dp.toPx())
                        lineTo(6.dp.toPx(), cy)
                        close()
                    }
                    drawPath(path, color = LoomPalette.Gold.copy(alpha = if (focusedIdx == 1 || decisionBox.active) 0.18f else 0.10f), style = Fill)
                    drawPath(
                        path,
                        color = LoomPalette.GoldBright,
                        style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = decisionBox.label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoomPalette.GoldBright,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }

        if (trueBox != null || falseBox != null) {
            // Split branch connectors drawn on Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
            ) {
                val cx = size.width / 2f
                val leftX = size.width * 0.25f
                val rightX = size.width * 0.75f
                drawCurvedChalkArrow(
                    start = Offset(cx - 14.dp.toPx(), 2.dp.toPx()),
                    end = Offset(leftX, size.height - 3.dp.toPx()),
                    color = LoomPalette.Emerald,
                )
                drawCurvedChalkArrow(
                    start = Offset(cx + 14.dp.toPx(), 2.dp.toPx()),
                    end = Offset(rightX, size.height - 3.dp.toPx()),
                    color = LoomPalette.Coral,
                    dashed = true,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (trueBox != null) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("YES / TRUE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Emerald)
                        ChalkSketchNodeCard(
                            box = trueBox,
                            accent = LoomPalette.Emerald,
                            highlighted = focusedIdx == 2 || trueBox.active,
                            onClick = { onTapBox(2) },
                        )
                    }
                }
                if (falseBox != null) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("NO / ELSE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = LoomPalette.Coral)
                        ChalkSketchNodeCard(
                            box = falseBox,
                            accent = LoomPalette.Coral,
                            highlighted = focusedIdx == 3 || falseBox.active,
                            onClick = { onTapBox(3) },
                        )
                    }
                }
            }
        }

        if (mergeBox != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
            ) {
                val cx = size.width / 2f
                drawCurvedChalkArrow(Offset(size.width * 0.25f, 2.dp.toPx()), Offset(cx - 10.dp.toPx(), size.height - 2.dp.toPx()), LoomPalette.ChalkTextMuted)
                drawCurvedChalkArrow(Offset(size.width * 0.75f, 2.dp.toPx()), Offset(cx + 10.dp.toPx(), size.height - 2.dp.toPx()), LoomPalette.ChalkTextMuted)
            }
            Box(modifier = Modifier.fillMaxWidth(0.72f)) {
                ChalkSketchNodeCard(
                    box = mergeBox,
                    accent = LoomPalette.Aqua,
                    highlighted = focusedIdx == 4 || mergeBox.active,
                    pillShape = true,
                    onClick = { onTapBox(4) },
                )
            }
        }
    }
}

@Composable
private fun ArrayTraceChalkSketch(
    sketch: ChalkSketchSpec,
    focusedIdx: Int,
    onTapBox: (Int) -> Unit,
) {
    val cells = sketch.boxes.take(7)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        // Contiguous chalkboard memory tape
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.4.dp, LoomPalette.ChalkGoldAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
        ) {
            cells.forEachIndexed { idx, cell ->
                val isActive = idx == focusedIdx || cell.active
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .background(if (isActive) LoomPalette.Gold.copy(alpha = 0.16f) else Color(0xFF0A1814))
                        .clickable { onTapBox(idx) }
                        .padding(horizontal = 3.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = cell.label,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isActive) LoomPalette.GoldBright else LoomPalette.ChalkText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
                if (idx < cells.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.2.dp)
                            .height(54.dp)
                            .background(LoomPalette.ChalkGoldAccent.copy(alpha = 0.35f)),
                    )
                }
            }
        }

        // Index + Pointer indicators pointing UP to cells
        Row(modifier = Modifier.fillMaxWidth()) {
            cells.forEachIndexed { idx, cell ->
                val detailLow = cell.detail.lowercase()
                val isPointer = cell.active || idx == focusedIdx ||
                    POINTER_TOKEN_REGEX.containsMatchIn(detailLow)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isPointer) {
                        Text(
                            text = "↑",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoomPalette.Aqua,
                        )
                    } else {
                        Spacer(Modifier.height(14.dp))
                    }
                    Text(
                        text = cell.detail.ifBlank { "[$idx]" },
                        fontSize = 9.5.sp,
                        fontWeight = if (isPointer) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = FontFamily.Monospace,
                        color = if (isPointer) LoomPalette.Aqua else LoomPalette.ChalkTextMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareSplitChalkSketch(
    sketch: ChalkSketchSpec,
    focusedIdx: Int,
    onTapBox: (Int) -> Unit,
) {
    val indexed = sketch.boxes.mapIndexed { idx, b -> idx to b }
    val left = indexed.filter { (_, b) -> b.zone == "left" }.ifEmpty { indexed.take((indexed.size + 1) / 2) }
    val leftSet = left.map { it.first }.toSet()
    val right = indexed.filter { it.first !in leftSet }

    val showVenn = "join" in "${sketch.title} ${sketch.leftHeader} ${sketch.rightHeader}".lowercase()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        if (showVenn) {
            // Draw Venn circles side-by-side showing INNER vs LEFT overlap visually!
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                VennMiniCanvas(
                    label = sketch.leftHeader.ifBlank { "INNER" },
                    shadeLeftOnly = false,
                    modifier = Modifier.weight(1f).height(58.dp),
                )
                VennMiniCanvas(
                    label = sketch.rightHeader.ifBlank { "LEFT" },
                    shadeLeftOnly = true,
                    modifier = Modifier.weight(1f).height(58.dp),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = sketch.leftHeader.ifBlank { "LEFT SIDE" },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoomPalette.Coral,
                )
                left.forEach { (idx, b) ->
                    ChalkSketchNodeCard(
                        box = b,
                        accent = LoomPalette.Coral,
                        highlighted = idx == focusedIdx || b.active,
                        onClick = { onTapBox(idx) },
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = LoomPalette.Gold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LoomPalette.GoldBright.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = "VS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoomPalette.GoldBright,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(74.dp)
                        .background(LoomPalette.ChalkDivider),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = sketch.rightHeader.ifBlank { "RIGHT SIDE" },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoomPalette.Emerald,
                )
                right.forEach { (idx, b) ->
                    ChalkSketchNodeCard(
                        box = b,
                        accent = LoomPalette.Emerald,
                        highlighted = idx == focusedIdx || b.active,
                        onClick = { onTapBox(idx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VennMiniCanvas(
    label: String,
    shadeLeftOnly: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Canvas(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val r = minOf(size.height * 0.42f, size.width * 0.22f)
            val cy = size.height / 2f
            val c1 = Offset(size.width * 0.40f, cy)
            val c2 = Offset(size.width * 0.60f, cy)
            if (shadeLeftOnly) {
                drawCircle(color = LoomPalette.Emerald.copy(alpha = 0.26f), radius = r, center = c1)
            } else {
                drawCircle(color = LoomPalette.Aqua.copy(alpha = 0.22f), radius = r * 0.55f, center = Offset(size.width * 0.5f, cy))
            }
            drawCircle(color = LoomPalette.GoldBright, radius = r, center = c1, style = Stroke(width = 1.6.dp.toPx()))
            drawCircle(color = LoomPalette.Aqua, radius = r, center = c2, style = Stroke(width = 1.6.dp.toPx()))
        }
        Text(text = label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = LoomPalette.ChalkTextMuted)
    }
}

@Composable
private fun GraphNodesChalkSketch(
    sketch: ChalkSketchSpec,
    focusedIdx: Int,
    onTapBox: (Int) -> Unit,
) {
    val nodes = sketch.boxes.take(6)
    val isTreeLike = "tree" in sketch.title.lowercase() || "bst" in sketch.title.lowercase() || "heap" in sketch.title.lowercase()
    if (isTreeLike && nodes.size >= 3) {
        // Hierarchical Root -> Left / Right branches on Canvas
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth(0.55f)) {
                ChalkSketchNodeCard(
                    box = nodes[0],
                    accent = LoomPalette.GoldBright,
                    highlighted = focusedIdx == 0 || nodes[0].active,
                    pillShape = true,
                    onClick = { onTapBox(0) },
                )
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                val cx = size.width / 2f
                drawCurvedChalkArrow(Offset(cx - 8.dp.toPx(), 2.dp.toPx()), Offset(size.width * 0.25f, size.height - 2.dp.toPx()), LoomPalette.Aqua)
                drawCurvedChalkArrow(Offset(cx + 8.dp.toPx(), 2.dp.toPx()), Offset(size.width * 0.75f, size.height - 2.dp.toPx()), LoomPalette.Aqua)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    ChalkSketchNodeCard(nodes[1], LoomPalette.Aqua, focusedIdx == 1 || nodes[1].active, pillShape = true) { onTapBox(1) }
                }
                Box(modifier = Modifier.weight(1f)) {
                    ChalkSketchNodeCard(nodes[2], LoomPalette.Aqua, focusedIdx == 2 || nodes[2].active, pillShape = true) { onTapBox(2) }
                }
            }
            if (nodes.size > 3) {
                Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                    val extras = nodes.size - 3
                    for (i in 0 until extras) {
                        val startX = if (i < extras / 2.0) size.width * 0.25f else size.width * 0.75f
                        val endX = size.width * ((i + 0.5f) / extras.toFloat())
                        drawCurvedChalkArrow(
                            Offset(startX, 2.dp.toPx()),
                            Offset(endX, size.height - 2.dp.toPx()),
                            LoomPalette.ChalkMintAccent,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    nodes.drop(3).forEachIndexed { extraIdx, node ->
                        val orig = extraIdx + 3
                        Box(modifier = Modifier.weight(1f)) {
                            ChalkSketchNodeCard(node, LoomPalette.ChalkMintAccent, focusedIdx == orig || node.active) { onTapBox(orig) }
                        }
                    }
                }
            }
        }
    } else {
        // Linked node chain with 2-per-row stepped pointer arrows
        SerpentinePipelineChalkSketch(sketch, focusedIdx, onTapBox)
    }
}

@Composable
private fun SerpentinePipelineChalkSketch(
    sketch: ChalkSketchSpec,
    focusedIdx: Int,
    onTapBox: (Int) -> Unit,
) {
    val boxes = sketch.boxes.take(6)
    val rows = boxes.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
        rows.forEachIndexed { rowIdx, pair ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                pair.forEachIndexed { colIdx, box ->
                    val globalIdx = rowIdx * 2 + colIdx
                    val accent = when {
                        globalIdx == 0 -> LoomPalette.GoldBright
                        globalIdx == boxes.lastIndex -> LoomPalette.Emerald
                        else -> LoomPalette.Aqua
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        ChalkSketchNodeCard(
                            box = box,
                            accent = accent,
                            highlighted = globalIdx == focusedIdx || box.active,
                            stepBadge = "${globalIdx + 1}",
                            onClick = { onTapBox(globalIdx) },
                        )
                    }
                    if (colIdx < pair.lastIndex) {
                        HorizontalChalkArrow(color = LoomPalette.ChalkGoldAccent)
                    } else if (pair.size == 1 && rows.size > 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (rowIdx < rows.lastIndex) {
                // Curved S-connector arrow down from right edge to next row left edge
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                ) {
                    val rightX = size.width * 0.74f
                    val leftX = size.width * 0.24f
                    val midY = size.height / 2f
                    val p = Path().apply {
                        moveTo(rightX, 2.dp.toPx())
                        cubicTo(
                            rightX, midY + 4.dp.toPx(),
                            leftX, midY - 4.dp.toPx(),
                            leftX, size.height - 4.dp.toPx(),
                        )
                    }
                    drawPath(
                        path = p,
                        color = LoomPalette.Aqua.copy(alpha = 0.78f),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArrowHead(
                        from = Offset(leftX, midY),
                        tip = Offset(leftX, size.height - 2.dp.toPx()),
                        color = LoomPalette.Aqua,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChalkSketchNodeCard(
    box: SketchBox,
    accent: Color,
    highlighted: Boolean,
    pillShape: Boolean = false,
    stepBadge: String = "",
    onClick: () -> Unit,
) {
    val glowAlpha by animateFloatAsState(
        targetValue = if (highlighted) 0.19f else 0.06f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "node_glow",
    )
    val shape = if (pillShape) CircleShape else RoundedCornerShape(11.dp)
    Surface(
        shape = shape,
        color = accent.copy(alpha = glowAlpha),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = accent.copy(alpha = if (highlighted) 0.85f else 0.42f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale()
            .clickable { onClick() },
    ) {
        Column(
            horizontalAlignment = if (pillShape) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (stepBadge.isNotBlank()) {
                    Text(
                        text = stepBadge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoomPalette.AbyssalBg,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                Text(
                    text = box.label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoomPalette.ChalkText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (box.detail.isNotBlank()) {
                Text(
                    text = box.detail,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    color = LoomPalette.ChalkTextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun VerticalChalkArrow(
    color: Color,
    label: String = "",
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.padding(vertical = 2.dp),
    ) {
        Canvas(modifier = Modifier.size(width = 18.dp, height = 22.dp)) {
            val cx = size.width / 2f
            drawLine(color, Offset(cx, 2.dp.toPx()), Offset(cx, size.height - 4.dp.toPx()), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
            drawArrowHead(Offset(cx, 2.dp.toPx()), Offset(cx, size.height - 2.dp.toPx()), color)
        }
        if (label.isNotBlank()) {
            Text(text = label, fontSize = 9.sp, color = LoomPalette.ChalkTextMuted)
        }
    }
}

@Composable
private fun HorizontalChalkArrow(color: Color) {
    Canvas(modifier = Modifier.size(width = 24.dp, height = 16.dp)) {
        val cy = size.height / 2f
        drawLine(color, Offset(2.dp.toPx(), cy), Offset(size.width - 5.dp.toPx(), cy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawArrowHead(Offset(2.dp.toPx(), cy), Offset(size.width - 2.dp.toPx(), cy), color)
    }
}

private fun DrawScope.drawCurvedChalkArrow(
    start: Offset,
    end: Offset,
    color: Color,
    dashed: Boolean = false,
    strokeDp: Float = 1.8f,
) {
    val midX = (start.x + end.x) / 2f
    val path = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(
            midX, start.y,
            midX, end.y,
            end.x, end.y,
        )
    }
    drawPath(
        path = path,
        color = color.copy(alpha = 0.24f),
        style = Stroke(width = (strokeDp + 2.2f).dp.toPx(), cap = StrokeCap.Round),
    )
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeDp.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(9f, 7f)) else null,
        ),
    )
    drawArrowHead(
        from = Offset(midX, end.y),
        tip = end,
        color = color,
    )
}

private fun DrawScope.drawArrowHead(
    from: Offset,
    tip: Offset,
    color: Color,
) {
    val angle = atan2(tip.y - from.y, tip.x - from.x)
    val headLen = 6.5.dp.toPx()
    val spread = 0.52f
    val p1 = Offset(
        tip.x - headLen * cos(angle - spread),
        tip.y - headLen * sin(angle - spread),
    )
    val p2 = Offset(
        tip.x - headLen * cos(angle + spread),
        tip.y - headLen * sin(angle + spread),
    )
    val head = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(path = head, color = color, style = Fill)
}
