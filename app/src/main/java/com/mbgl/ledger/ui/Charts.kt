package com.mbgl.ledger.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mbgl.ledger.data.Money
import com.mbgl.ledger.data.Slice

/** 环形占比图，中心可放自定义内容。 */
@Composable
fun DonutChart(
    slices: List<Slice>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 16.dp,
    center: @Composable () -> Unit = {}
) {
    val total = slices.sumOf { it.amount }
    val track = AppColors.track
    val progress by animateFloatAsState(
        targetValue = if (total > 0L) 1f else 0f,
        animationSpec = tween(650),
        label = "donut"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val diameter = minOf(size.width, size.height) - stroke
            if (diameter <= 0f) return@Canvas
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            if (total <= 0L) {
                drawArc(
                    color = track,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
            } else {
                var start = -90f
                slices.forEach { slice ->
                    val sweep = 360f * (slice.amount.toFloat() / total) * progress
                    if (sweep > 0f) {
                        drawArc(
                            color = Color(slice.color),
                            startAngle = start,
                            sweepAngle = sweep - 1.5f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke)
                        )
                    }
                    start += sweep
                }
            }
        }
        center()
    }
}

/** 图例：颜色点 + 名称 + 金额 + 占比。 */
@Composable
fun DonutLegend(
    slices: List<Slice>,
    modifier: Modifier = Modifier,
    maxItems: Int = 6,
    decimals: Int = 2
) {
    val total = slices.sumOf { it.amount }
    val shown = slices.take(maxItems)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        shown.forEach { slice ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color(slice.color))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${slice.emoji} ${slice.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val percent = if (total <= 0L) 0 else (slice.amount * 100 / total).toInt()
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textTertiary,
                    modifier = Modifier.width(38.dp),
                    textAlign = TextAlign.End
                )
                Text(
                    text = Money.format(slice.amount, decimals),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(84.dp)
                )
            }
        }
        if (slices.size > maxItems) {
            Text(
                text = "其余 ${slices.size - maxItems} 个分类已隐藏",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.textTertiary
            )
        }
    }
}

/**
 * 分组柱状图：每组可含多条（例如支出 / 收入），底部带标签。
 */
@Composable
fun GroupedBarChart(
    groups: Int,
    values: (groupIndex: Int, seriesIndex: Int) -> Long,
    labels: List<String>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 130.dp,
    showLabels: Boolean = true
) {
    if (groups <= 0) return
    val seriesCount = colors.size.coerceAtLeast(1)
    var maxValue = 1L
    for (g in 0 until groups) {
        for (s in 0 until seriesCount) {
            val v = values(g, s)
            if (v > maxValue) maxValue = v
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val groupWidth = size.width / groups
            val barWidth = (groupWidth * 0.62f) / seriesCount
            for (g in 0 until groups) {
                for (s in 0 until seriesCount) {
                    val value = values(g, s).toFloat()
                    val barHeight = (value / maxValue) * (size.height - 2f)
                    val left = g * groupWidth + groupWidth * 0.19f + s * barWidth
                    if (barHeight > 0.5f) {
                        drawRoundRect(
                            color = colors[s],
                            topLeft = Offset(left + barWidth * 0.12f, size.height - barHeight),
                            size = Size(barWidth * 0.76f, barHeight),
                            cornerRadius = CornerRadius(barWidth * 0.38f, barWidth * 0.38f)
                        )
                    } else {
                        drawRoundRect(
                            color = colors[s].copy(alpha = 0.16f),
                            topLeft = Offset(left + barWidth * 0.12f, size.height - 3f),
                            size = Size(barWidth * 0.76f, 3f),
                            cornerRadius = CornerRadius(1.5f, 1.5f)
                        )
                    }
                }
            }
        }

        if (showLabels) {
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                labels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.textTertiary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** 图表图例。 */
@Composable
fun ChartLegend(items: List<Pair<String, Color>>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (name, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.textSecondary
                )
            }
        }
    }
}

/** 迷你横条，用于分类排行。 */
@Composable
fun RankRow(
    rank: Int,
    emoji: String,
    name: String,
    amountLabel: String,
    percent: Float,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$rank",
            fontSize = 11.sp,
            color = AppColors.textTertiary,
            modifier = Modifier.width(16.dp)
        )
        Text(text = emoji, fontSize = 15.sp)
        Column(modifier = Modifier
            .weight(1f)
            .padding(horizontal = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = amountLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.textSecondary
                )
            }
            Spacer(Modifier.height(4.dp))
            ProgressBar(percent = percent, color = color, height = 5.dp)
        }
    }
}
