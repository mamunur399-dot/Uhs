package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.InkDark

@Composable
fun SignatureDrawPad(
    onSignatureCommitted: (strokes: List<List<Offset>>, width: Float, height: Float) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedStrokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.sig_draw_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = {
                    completedStrokes.clear()
                    activeStroke = emptyList()
                    onClear()
                },
                modifier = Modifier.testTag("clear_signature_button")
            ) {
                Text(
                    text = stringResource(R.string.action_clear),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                .onSizeChanged { canvasSize = it }
                .testTag("signature_draw_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                activeStroke = listOf(offset)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val pos = Offset(
                                    change.position.x.coerceIn(0f, size.width.toFloat()),
                                    change.position.y.coerceIn(0f, size.height.toFloat())
                                )
                                activeStroke = activeStroke + pos
                            },
                            onDragEnd = {
                                if (activeStroke.isNotEmpty()) {
                                    completedStrokes.add(activeStroke)
                                    activeStroke = emptyList()
                                    if (canvasSize.width > 0 && canvasSize.height > 0) {
                                        onSignatureCommitted(
                                            completedStrokes.toList(),
                                            canvasSize.width.toFloat(),
                                            canvasSize.height.toFloat()
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                activeStroke = emptyList()
                            }
                        )
                    }
            ) {
                val strokeStyle = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                fun drawStrokeList(points: List<Offset>) {
                    if (points.isEmpty()) return
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        if (points.size == 1) {
                            lineTo(points.first().x + 0.5f, points.first().y + 0.5f)
                        } else {
                            for (i in 1 until points.size) {
                                lineTo(points[i].x, points[i].y)
                            }
                        }
                    }
                    drawPath(path = path, color = InkDark, style = strokeStyle)
                }
                completedStrokes.forEach { drawStrokeList(it) }
                drawStrokeList(activeStroke)
            }
        }
    }
}
