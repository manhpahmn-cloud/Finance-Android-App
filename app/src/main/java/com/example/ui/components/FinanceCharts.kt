package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryBreakdownItem
import com.example.data.model.MonthlyCashFlowPoint
import com.example.ui.theme.FinanceTheme
import com.example.util.Formatters

@Composable
fun CashFlowBarChart(
    data: List<MonthlyCashFlowPoint>,
    modifier: Modifier = Modifier
) {
    val financeColors = FinanceTheme.colors
    val progress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    val maxValue = remember(data) {
        data.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1_000_000L) ?: 1_000_000L
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dòng tiền 3 tháng",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(color = financeColors.income, label = "Thu nhập")
                LegendDot(color = financeColors.expense, label = "Chi tiêu")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (data.all { it.income == 0L && it.expense == 0L }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Chưa có dữ liệu dòng tiền",
                    style = MaterialTheme.typography.bodyMedium,
                    color = financeColors.subtleText
                )
            }
            return
        }

        val gridColor = financeColors.cardBorder
        val incomeColor = financeColors.income
        val expenseColor = financeColors.expense

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .height(146.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = Formatters.formatCompactVnd(maxValue),
                    style = MaterialTheme.typography.labelSmall,
                    color = financeColors.subtleText,
                    maxLines = 1
                )
                Text(
                    text = Formatters.formatCompactVnd(maxValue / 2),
                    style = MaterialTheme.typography.labelSmall,
                    color = financeColors.subtleText,
                    maxLines = 1
                )
                Text(
                    text = "0₫",
                    style = MaterialTheme.typography.labelSmall,
                    color = financeColors.subtleText,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(146.dp)
            ) {
                val w = size.width
                val h = size.height
                val gridLines = listOf(0f, 0.5f, 1f)
                gridLines.forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val groupCount = data.size.coerceAtLeast(1)
                val groupWidth = w / groupCount
                val barWidth = (groupWidth * 0.24f).coerceAtMost(24.dp.toPx())
                val gap = 6.dp.toPx()

                data.forEachIndexed { index, point ->
                    val centerX = groupWidth * index + groupWidth / 2f
                    val incRatio = (point.income.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) * progress.value
                    val expRatio = (point.expense.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) * progress.value

                    val incH = (h * incRatio).coerceAtLeast(if (point.income > 0) 4.dp.toPx() else 0f)
                    val expH = (h * expRatio).coerceAtLeast(if (point.expense > 0) 4.dp.toPx() else 0f)

                    if (incH > 0f) {
                        drawRoundRect(
                            color = incomeColor,
                            topLeft = Offset(centerX - barWidth - gap / 2f, h - incH),
                            size = Size(barWidth, incH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                    if (expH > 0f) {
                        drawRoundRect(
                            color = expenseColor,
                            topLeft = Offset(centerX + gap / 2f, h - expH),
                            size = Size(barWidth, expH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 54.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            data.forEach { point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = financeColors.subtleText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FinanceTheme.colors.subtleText
        )
    }
}

@Composable
fun ExpenseDonutChart(
    items: List<CategoryBreakdownItem>,
    totalExpense: Long,
    modifier: Modifier = Modifier
) {
    val financeColors = FinanceTheme.colors
    val progress = remember { Animatable(0f) }
    var selectedCategoryName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(items) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
    }

    val selectedItem = remember(items, selectedCategoryName) {
        items.firstOrNull { it.category.displayName == selectedCategoryName }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Cơ cấu chi tiêu tháng này",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (items.isEmpty() || totalExpense <= 0L) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Chưa có khoản chi nào trong tháng này",
                    style = MaterialTheme.typography.bodyMedium,
                    color = financeColors.subtleText
                )
            }
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = financeColors.cardBorder
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 22.dp.toPx()
                    val diameter = minOf(size.width, size.height) - strokeWidth
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    var startAngle = -90f
                    items.forEach { item ->
                        val rawSweep = (item.percentage * 360f * progress.value)
                        val sweep = (rawSweep - if (items.size > 1) 3f else 0f).coerceAtLeast(0.8f)
                        val isHighlighted = selectedCategoryName == null ||
                            selectedCategoryName == item.category.displayName
                        drawArc(
                            color = item.category.color.copy(alpha = if (isHighlighted) 1f else 0.28f),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (selectedCategoryName == item.category.displayName) strokeWidth + 4.dp.toPx() else strokeWidth,
                                cap = StrokeCap.Butt
                            )
                        )
                        startAngle += rawSweep
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = selectedItem?.category?.displayName ?: "Tổng chi",
                        style = MaterialTheme.typography.labelSmall,
                        color = financeColors.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Text(
                        text = Formatters.formatCompactVnd(selectedItem?.amount ?: totalExpense),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.take(5).forEach { item ->
                    val isSelected = selectedCategoryName == item.category.displayName
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedCategoryName = if (isSelected) null else item.category.displayName
                            },
                        color = if (isSelected) item.category.color.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(item.category.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.category.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${(item.percentage * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.subtleText
                            )
                        }
                    }
                }
            }
        }
    }
}
