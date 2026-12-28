package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.data.model.AiHealthReport
import com.example.data.model.AiTaskState
import com.example.ui.components.AiHealthCheckCard
import com.example.ui.components.CashFlowBarChart
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.FintechCard
import com.example.ui.components.FintechGradientButton
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.StaggeredFadeSlideIn
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.FinanceTheme
import com.example.util.Formatters
import com.example.viewmodel.DashboardUiState

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    healthCheckState: AiTaskState<AiHealthReport>,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onSmartAiInputClick: () -> Unit,
    onAnalyzeHealthClick: () -> Unit,
    onViewAllTransactions: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val financeColors = FinanceTheme.colors
    val previewBg = if (LocalInspectionMode.current) painterResource(R.drawable.img_dashboard_hero_bg) else null
    var isBalanceHidden by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header bar + Month Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Tài Chính AI",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = state.currentMonthLabel.ifBlank { "Tổng quan tài chính" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = financeColors.subtleText
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleDarkMode,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Chuyển chế độ sáng/tối",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Cài đặt",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // Month navigation bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onPreviousMonth,
                            modifier = Modifier.size(36.dp).testTag("month_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Tháng trước"
                            )
                        }
                        Text(
                            text = state.currentMonthLabel.ifBlank { "Tháng hiện tại" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onNextMonth,
                            enabled = !state.isCurrentMonth,
                            modifier = Modifier.size(36.dp).testTag("month_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Tháng sau"
                            )
                        }
                    }
                }
            }
        }

        // Hero Balance Card with generated silk wave background
        item {
            val animatedBalance = remember { Animatable(0f) }
            LaunchedEffect(state.totalBalance) {
                animatedBalance.animateTo(
                    targetValue = state.totalBalance.toFloat(),
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
            StaggeredFadeSlideIn(delayMillis = 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_dashboard_hero_bg,
                    contentDescription = null,
                    placeholder = previewBg,
                    error = previewBg,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Black.copy(alpha = 0.48f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Tổng số dư",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            IconButton(
                                onClick = { isBalanceHidden = !isBalanceHidden },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toggle_balance_visibility")
                            ) {
                                Icon(
                                    imageVector = if (isBalanceHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isBalanceHidden) "Hiện số dư" else "Ẩn số dư",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Tiết kiệm ${"%.0f".format(state.savingsRatePercent.coerceAtLeast(-99f))}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = isBalanceHidden,
                        transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                        label = "balance_visibility"
                    ) { hidden ->
                        Text(
                            text = if (hidden) "•••••••• ₫" else Formatters.formatVnd(animatedBalance.value.toLong()),
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroCashPill(
                            label = "Thu nhập",
                            amount = if (isBalanceHidden) "••••••" else Formatters.formatVnd(state.monthlyIncome),
                            icon = Icons.Rounded.ArrowDownward,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.weight(1f)
                        )
                        HeroCashPill(
                            label = "Chi tiêu",
                            amount = if (isBalanceHidden) "••••••" else Formatters.formatVnd(state.monthlyExpense),
                            icon = Icons.Rounded.ArrowUpward,
                            tint = Color(0xFFFB7185),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FintechGradientButton(
                            text = "Giao dịch",
                            icon = Icons.Rounded.Add,
                            gradientColors = listOf(Color(0xFF10B981), Color(0xFF059669)),
                            height = 48.dp,
                            cornerRadius = 16.dp,
                            onClick = onAddTransactionClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_add_tx_button")
                        )
                        FintechGradientButton(
                            text = "Nhập bằng AI",
                            icon = Icons.Rounded.AutoAwesome,
                            gradientColors = listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)),
                            height = 48.dp,
                            cornerRadius = 16.dp,
                            onClick = onSmartAiInputClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_ai_input_button")
                        )
                    }
                }
            }
            }
        }

        // Secondary KPIs
        item {
            val expenseDiff = state.monthlyExpense - state.prevMonthExpense
            val diffLabel = when {
                state.prevMonthExpense <= 0L -> "Tháng đầu"
                expenseDiff > 0L -> "+${((expenseDiff * 100) / state.prevMonthExpense)}% so với T trước"
                else -> "${((expenseDiff * 100) / state.prevMonthExpense)}% so với T trước"
            }
            StaggeredFadeSlideIn(delayMillis = 70) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricMiniCard(
                    label = "Thặng dư tháng",
                    value = Formatters.formatCompactVnd(state.monthlyIncome - state.monthlyExpense),
                    icon = if (state.monthlyIncome >= state.monthlyExpense) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                    accentColor = if (state.monthlyIncome >= state.monthlyExpense) financeColors.income else financeColors.expense,
                    containerColor = if (state.monthlyIncome >= state.monthlyExpense) financeColors.incomeContainer else financeColors.expenseContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    label = diffLabel,
                    value = "${state.budgetAlertsCount} cảnh báo",
                    icon = Icons.Rounded.AutoAwesome,
                    accentColor = if (state.budgetAlertsCount > 0) financeColors.warning else financeColors.aiAccent,
                    containerColor = if (state.budgetAlertsCount > 0) financeColors.warningContainer else financeColors.aiContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            }
        }

        // Month-End Spending Forecast Banner
        if (state.isCurrentMonth && state.projectedMonthEndExpense > 0L) {
            item {
                val hasBudget = state.totalMonthlyBudgetLimit > 0L
                val overAmount = state.projectedMonthEndExpense - state.totalMonthlyBudgetLimit
                val isRisk = hasBudget && overAmount > 0L
                StaggeredFadeSlideIn(delayMillis = 100) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isRisk) financeColors.warningContainer else financeColors.incomeContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isRisk) Icons.Rounded.TrendingUp else Icons.Rounded.Savings,
                                contentDescription = null,
                                tint = if (isRisk) financeColors.warning else financeColors.income,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dự báo chi cuối tháng: ~${Formatters.formatCompactVnd(state.projectedMonthEndExpense)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRisk) financeColors.warning else financeColors.income
                                )
                                Text(
                                    text = when {
                                        isRisk -> "Vượt tổng ngân sách ~${Formatters.formatCompactVnd(overAmount)} nếu giữ nhịp chi hiện tại"
                                        hasBudget -> "Trong hạn mức tổng (${Formatters.formatCompactVnd(state.totalMonthlyBudgetLimit)})"
                                        else -> "Dựa trên tốc độ chi tiêu trung bình mỗi ngày tháng này"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Health Check Card
        item {
            StaggeredFadeSlideIn(delayMillis = 130) {
                AiHealthCheckCard(
                    state = healthCheckState,
                    onAnalyzeClick = onAnalyzeHealthClick
                )
            }
        }

        // Charts (responsive side-by-side on wide screens)
        item {
            StaggeredFadeSlideIn(delayMillis = 190) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth >= 680.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FintechCard(modifier = Modifier.weight(1f)) {
                            CashFlowBarChart(
                                data = state.cashFlowSeries,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        FintechCard(modifier = Modifier.weight(1f)) {
                            ExpenseDonutChart(
                                items = state.expenseBreakdown,
                                totalExpense = state.monthlyExpense,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        FintechCard {
                            CashFlowBarChart(
                                data = state.cashFlowSeries,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        FintechCard {
                            ExpenseDonutChart(
                                items = state.expenseBreakdown,
                                totalExpense = state.monthlyExpense,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
            }
        }

        // Recent Transactions Header + Card
        item {
            StaggeredFadeSlideIn(delayMillis = 250) {
            FintechCard {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Giao dịch gần đây",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = onViewAllTransactions,
                            modifier = Modifier.testTag("dashboard_view_all_tx_button")
                        ) {
                            Text("Xem tất cả")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (state.recentTransactions.isEmpty()) {
                        Text(
                            text = "Chưa có giao dịch nào. Hãy nhấn \"Giao dịch\" hoặc \"Nhập bằng AI\" để bắt đầu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = financeColors.subtleText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                        )
                    } else {
                        state.recentTransactions.forEachIndexed { index, tx ->
                            TransactionRowItem(
                                transaction = tx,
                                onClick = { onTransactionClick(tx) },
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            if (index < state.recentTransactions.lastIndex) {
                                HorizontalDivider(
                                    color = financeColors.cardBorder,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun HeroCashPill(
    label: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
                Text(
                    text = amount,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}
