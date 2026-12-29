package com.z22zzw.dailycheckin.ui.checkin

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.z22zzw.dailycheckin.ui.theme.*

@Composable
fun DawnProgress(done: Int, total: Int) {
    val progress by animateFloatAsState(
        targetValue = if (total == 0) 0f else done.toFloat() / total,
        label = "今日打卡进度"
    )
    Surface(color = Pine, contentColor = Color.White, shape = MaterialTheme.shapes.large) {
        Box(Modifier.fillMaxWidth().heightIn(min = 170.dp)) {
            Landscape(progress, Modifier.matchParentSize())
            Column(
                Modifier.align(Alignment.CenterStart).fillMaxWidth(.68f)
                    .padding(start = 22.dp, top = 20.dp, bottom = 28.dp)
                    .semantics(mergeDescendants = true) {
                        if (total > 0) stateDescription = "已完成 $done 项，共 $total 项"
                    },
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (total == 0) {
                    Text("今日清单", style = MaterialTheme.typography.labelLarge, color = Leaf)
                    Text("从一件事开始", style = MaterialTheme.typography.titleLarge)
                    Text("点选下方建议即可编辑", style = MaterialTheme.typography.bodySmall, color = Leaf)
                } else {
                    Text("今日进度", style = MaterialTheme.typography.labelLarge, color = Leaf)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$done", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 44.sp, lineHeight = 52.sp))
                        Text(" / $total", Modifier.padding(bottom = 5.dp), style = MaterialTheme.typography.titleLarge, color = Leaf)
                    }
                    Text(
                        if (done == total) "今天全部完成" else "还有 ${total - done} 项待打卡",
                        style = MaterialTheme.typography.bodyMedium, color = Leaf
                    )
                }
            }
        }
    }
}

@Composable
private fun Landscape(progress: Float, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sun = Offset(w * .79f, h * .39f)
        val radius = minOf(w * .11f, 42.dp.toPx())
        drawRect(Brush.linearGradient(listOf(Pine, Color(0xFF236459)), Offset.Zero, Offset(w, h)))
        drawCircle(GoldenHour.copy(alpha = .09f), radius * 1.55f, sun)
        drawCircle(GoldenHour.copy(alpha = .28f), radius, sun, style = Stroke(4.dp.toPx()))
        drawArc(GoldenHour, -90f, progress * 360f, false,
            topLeft = sun - Offset(radius, radius), size = Size(radius * 2, radius * 2),
            style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFE4A0), GoldenHour),
            startY = sun.y - radius, endY = sun.y + radius), radius * .73f, sun)
        val distant = Path().apply {
            moveTo(w * .3f, h)
            cubicTo(w * .54f, h * .85f, w * .56f, h * .5f, w * .84f, h * .68f)
            lineTo(w, h * .53f)
            lineTo(w, h)
            close()
        }
        drawPath(distant, Color(0xFF669C7F))
        val ridge = Path().apply {
            moveTo(0f, h)
            cubicTo(w * .41f, h * .9f, w * .63f, h * .97f, w, h * .5f)
            lineTo(w, h)
            close()
        }
        drawPath(ridge, Color(0xFF38816A))
        val near = Path().apply {
            moveTo(0f, h * .87f)
            quadraticTo(w * .38f, h * .77f, w * .67f, h)
            lineTo(0f, h)
            close()
        }
        drawPath(near, Color(0xFF195749))
        listOf(.68f to .84f, .73f to .81f, .92f to .69f, .97f to .65f).forEachIndexed { i, (x, y) ->
            val height = (if (i % 2 == 0) 24 else 15).dp.toPx()
            val tree = Path().apply {
                moveTo(w * x, h * y - height)
                lineTo(w * x + height * .29f, h * y)
                lineTo(w * x - height * .29f, h * y)
                close()
            }
            drawPath(tree, Pine)
            drawLine(Pine, Offset(w * x, h * y), Offset(w * x, h * y + height * .2f), 1.6.dp.toPx())
        }
    }
}
