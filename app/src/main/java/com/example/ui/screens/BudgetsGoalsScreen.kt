package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BudgetEntity
import com.example.data.local.RecurringTransactionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.model.FinanceCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.ui.components.FintechCard
import com.example.ui.components.FintechTintedButton
import com.example.ui.theme.FinanceTheme
import com.example.util.Formatters
import com.example.util.VndVisualTransformation
import com.example.viewmodel.BudgetProgressUi
import java.util.Calendar

@Composable
fun BudgetsGoalsScreen(
    budgets: List<BudgetProgressUi>,
    goals: List<SavingsGoalEntity>,
    recurringTransactions: List<RecurringTransactionEntity> = emptyList(),
    onUpsertBudget: (FinanceCategory, Long) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    onSaveGoal: (Long?, String, Long, Long, Long, String) -> Unit,
    onContributeGoal: (SavingsGoalEntity, Long) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onAddRecurring: (String, Long, TransactionType, FinanceCategory, PaymentMethod, Int) -> Unit = { _, _, _, _, _, _ -> },
    onToggleRecurring: (RecurringTransactionEntity) -> Unit = {},
    onDeleteRecurring: (RecurringTransactionEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val financeColors = FinanceTheme.colors
    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingBudgetCategory by remember { mutableStateOf(FinanceCategory.FOOD) }
    var editingBudgetLimit by remember { mutableStateOf("") }

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    var contributingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var showRecurringDialog by remember { mutableStateOf(false) }

    if (showRecurringDialog) {
        RecurringEditorDialog(
            onDismiss = { showRecurringDialog = false },
            onSave = { title, amt, type, cat, pm, day ->
                onAddRecurring(title, amt, type, cat, pm, day)
                showRecurringDialog = false
            }
        )
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            initialCategory = editingBudgetCategory,
            initialLimitText = editingBudgetLimit,
            onDismiss = { showBudgetDialog = false },
            onSave = { cat, amt ->
                onUpsertBudget(cat, amt)
                showBudgetDialog = false
            }
        )
    }

    if (showGoalDialog) {
        GoalEditorDialog(
            existing = editingGoal,
            onDismiss = { showGoalDialog = false },
            onSave = { id, name, target, current, deadline, iconKey ->
                onSaveGoal(id, name, target, current, deadline, iconKey)
                showGoalDialog = false
            }
        )
    }

    contributingGoal?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            onDismiss = { contributingGoal = null },
            onConfirm = { amount ->
                onContributeGoal(goal, amount)
                contributingGoal = null
            }
        )
    }

    val totalLimit = budgets.sumOf { it.budget.limitAmount }
    val totalSpent = budgets.sumOf { it.spentAmount }
    val totalSavedGoals = goals.sumOf { it.currentAmount }
    val totalTargetGoals = goals.sumOf { it.targetAmount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Ngân sách & Mục tiêu",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val (y, m) = Formatters.currentYearMonth()
                Text(
                    text = "Kiểm soát chi tiêu ${Formatters.formatMonthYear(y, m)} & tích lũy tương lai",
                    style = MaterialTheme.typography.bodyMedium,
                    color = financeColors.subtleText
                )
            }
        }

        // Overview KPIs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FintechCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Tổng hạn mức tháng",
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.subtleText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = Formatters.formatCompactVnd(totalLimit),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Đã dùng ${Formatters.formatCompactVnd(totalSpent)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.subtleText
                        )
                    }
                }
                FintechCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Đã tích lũy mục tiêu",
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.subtleText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = Formatters.formatCompactVnd(totalSavedGoals),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = financeColors.income
                        )
                        Text(
                            text = "/ ${Formatters.formatCompactVnd(totalTargetGoals)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.subtleText
                        )
                    }
                }
            }
        }

        // Budgets Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ngân sách danh mục",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = {
                        editingBudgetCategory = FinanceCategory.FOOD
                        editingBudgetLimit = ""
                        showBudgetDialog = true
                    },
                    modifier = Modifier.testTag("add_budget_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Thêm hạn mức")
                }
            }
        }

        if (budgets.isEmpty()) {
            item {
                FintechCard {
                    Text(
                        text = "Chưa có ngân sách nào. Hãy thêm hạn mức để nhận cảnh báo khi sắp vượt chi tiêu (Xanh <75%, Vàng 75-99%, Đỏ ≥100%).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = financeColors.subtleText,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    budgets.forEach { item ->
                        BudgetCard(
                            item = item,
                            onEdit = {
                                editingBudgetCategory = FinanceCategory.fromDisplayName(item.budget.category)
                                editingBudgetLimit = item.budget.limitAmount.toString()
                                showBudgetDialog = true
                            },
                            onDelete = { onDeleteBudget(item.budget) }
                        )
                    }
                }
            }
        }

        // Savings Goals Section Header
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Mục tiêu tiết kiệm",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = {
                        editingGoal = null
                        showGoalDialog = true
                    },
                    modifier = Modifier.testTag("add_goal_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tạo mục tiêu")
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                FintechCard {
                    Text(
                        text = "Chưa có mục tiêu tiết kiệm nào. Hãy tạo mục tiêu như Quỹ khẩn cấp, Du lịch hoặc Mua xe.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = financeColors.subtleText,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    goals.forEach { goal ->
                        GoalCard(
                            goal = goal,
                            onContribute = { contributingGoal = goal },
                            onEdit = {
                                editingGoal = goal
                                showGoalDialog = true
                            },
                            onDelete = { onDeleteGoal(goal) }
                        )
                    }
                }
            }
        }

        // Recurring Transactions Section Header
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Giao dịch định kỳ",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = { showRecurringDialog = true },
                    modifier = Modifier.testTag("add_recurring_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Thêm định kỳ")
                }
            }
        }

        if (recurringTransactions.isEmpty()) {
            item {
                FintechCard {
                    Text(
                        text = "Tự động ghi nhận lương, tiền thuê nhà, Internet, Netflix... đúng ngày hàng tháng mà không cần nhập tay.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = financeColors.subtleText,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recurringTransactions.forEach { rec ->
                        val isInc = rec.type == "INCOME"
                        FintechCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isInc) financeColors.incomeContainer else financeColors.aiContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Repeat,
                                        contentDescription = null,
                                        tint = if (isInc) financeColors.income else financeColors.aiAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Ngày ${rec.dayOfMonth} hàng tháng • ${Formatters.formatVnd(rec.amount, showSign = true, isIncome = isInc)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isInc) financeColors.income else financeColors.expense
                                    )
                                }
                                Switch(
                                    checked = rec.enabled,
                                    onCheckedChange = { onToggleRecurring(rec) }
                                )
                                IconButton(
                                    onClick = { onDeleteRecurring(rec) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Xóa giao dịch định kỳ",
                                        tint = financeColors.subtleText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun BudgetCard(
    item: BudgetProgressUi,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = FinanceTheme.colors
    val category = FinanceCategory.fromDisplayName(item.budget.category)
    val percentInt = (item.ratio * 100f).toInt()

    val (statusColor, statusBg, statusLabel) = when {
        item.ratio >= 1f -> Triple(financeColors.expense, financeColors.expenseContainer, "Vượt mức")
        item.ratio >= 0.75f -> Triple(financeColors.warning, financeColors.warningContainer, "Sắp chạm hạn mức")
        else -> Triple(financeColors.income, financeColors.incomeContainer, "An toàn")
    }

    FintechCard(onClick = onEdit) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(category.color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(category.icon, contentDescription = null, tint = category.color, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.ratio >= 0.75f) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = "$statusLabel • $percentInt%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Xóa ngân sách",
                        tint = financeColors.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val animatedRatio by animateFloatAsState(
                targetValue = item.ratio.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                label = "budget_progress"
            )
            LinearProgressIndicator(
                progress = { animatedRatio },
                color = statusColor,
                trackColor = statusBg,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            val cal = Calendar.getInstance()
            val daysRemaining = (cal.getActualMaximum(Calendar.DAY_OF_MONTH) - cal.get(Calendar.DAY_OF_MONTH) + 1).coerceAtLeast(1)
            val remainingAmount = item.budget.limitAmount - item.spentAmount
            val hintText = if (remainingAmount > 0L) {
                "Còn $daysRemaining ngày • Nên chi ≤ ${Formatters.formatCompactVnd(remainingAmount / daysRemaining)}/ngày"
            } else {
                "Đã vượt ${Formatters.formatCompactVnd(-remainingAmount)} • Còn $daysRemaining ngày"
            }
            Text(
                text = hintText,
                style = MaterialTheme.typography.labelSmall,
                color = if (remainingAmount > 0L) financeColors.subtleText else financeColors.expense
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Đã chi: ${Formatters.formatVnd(item.spentAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Hạn mức: ${Formatters.formatVnd(item.budget.limitAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun GoalCard(
    goal: SavingsGoalEntity,
    onContribute: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = FinanceTheme.colors
    val ratio = if (goal.targetAmount > 0L) (goal.currentAmount.toFloat() / goal.targetAmount.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (ratio * 100).toInt()
    val icon = goalIconForKey(goal.iconKey)

    FintechCard(onClick = onEdit) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(financeColors.incomeContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = financeColors.income, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Hạn hoàn thành: ${Formatters.formatDate(goal.deadlineMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = financeColors.subtleText
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Xóa mục tiêu",
                        tint = financeColors.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val animatedGoalRatio by animateFloatAsState(
                targetValue = ratio,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                label = "goal_progress"
            )
            LinearProgressIndicator(
                progress = { animatedGoalRatio },
                color = financeColors.income,
                trackColor = financeColors.incomeContainer,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val remainingGoal = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0L)
                    val daysLeft = ((goal.deadlineMillis - System.currentTimeMillis()) / (1000L * 60 * 60 * 24)).coerceAtLeast(1L)
                    val monthsLeft = (daysLeft / 30.0).coerceAtLeast(1.0)
                    val perMonthHint = if (remainingGoal > 0L) (remainingGoal / monthsLeft).toLong() else 0L

                    Text(
                        text = "${Formatters.formatVnd(goal.currentAmount)} / ${Formatters.formatVnd(goal.targetAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (remainingGoal > 0L) {
                            "Đạt $pct% • Gợi ý ~${Formatters.formatCompactVnd(perMonthHint)}/tháng"
                        } else {
                            "Đã hoàn thành mục tiêu ($pct%)!"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = financeColors.income
                    )
                }
                FintechTintedButton(
                    text = "Nạp tiền",
                    icon = Icons.Rounded.Add,
                    containerColor = financeColors.incomeContainer,
                    contentColor = financeColors.income,
                    cornerRadius = 12.dp,
                    onClick = onContribute
                )
            }
        }
    }
}

private fun goalIconForKey(key: String): ImageVector = when (key) {
    "shield" -> Icons.Rounded.Shield
    "flight" -> Icons.Rounded.Flight
    "car" -> Icons.Rounded.DirectionsCar
    "home" -> Icons.Rounded.Home
    else -> Icons.Rounded.Savings
}

@Composable
private fun BudgetEditorDialog(
    initialCategory: FinanceCategory,
    initialLimitText: String,
    onDismiss: () -> Unit,
    onSave: (FinanceCategory, Long) -> Unit
) {
    var selectedCat by remember { mutableStateOf(initialCategory) }
    var limitText by remember { mutableStateOf(initialLimitText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thiết lập ngân sách tháng") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Chọn danh mục chi tiêu", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinanceCategory.expenseCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { raw -> limitText = raw.filter { it.isDigit() } },
                    label = { Text("Hạn mức tháng (VND)") },
                    suffix = { Text("₫") },
                    visualTransformation = VndVisualTransformation(),
                    supportingText = {
                        val v = limitText.toLongOrNull() ?: 0L
                        if (v > 0L) Text(Formatters.formatVnd(v))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val v = limitText.toLongOrNull() ?: 0L
            Button(
                onClick = { if (v > 0L) onSave(selectedCat, v) },
                enabled = v > 0L
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorDialog(
    existing: SavingsGoalEntity?,
    onDismiss: () -> Unit,
    onSave: (Long?, String, Long, Long, Long, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var targetText by remember { mutableStateOf(existing?.targetAmount?.toString() ?: "") }
    var currentText by remember { mutableStateOf(existing?.currentAmount?.toString() ?: "0") }
    var deadlineMillis by remember {
        mutableLongStateOf(
            existing?.deadlineMillis ?: Calendar.getInstance().apply { add(Calendar.MONTH, 6) }.timeInMillis
        )
    }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: "savings") }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = deadlineMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { deadlineMillis = it }
                    showDatePicker = false
                }) { Text("Chọn") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Hủy") } }
        ) { DatePicker(state = state) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tạo mục tiêu tiết kiệm" else "Sửa mục tiêu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên mục tiêu") },
                    placeholder = { Text("Ví dụ: Mua xe máy, Du lịch") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { raw -> targetText = raw.filter { it.isDigit() } },
                    label = { Text("Số tiền mục tiêu (VND)") },
                    suffix = { Text("₫") },
                    visualTransformation = VndVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { raw -> currentText = raw.filter { it.isDigit() } },
                    label = { Text("Số tiền hiện có (VND)") },
                    suffix = { Text("₫") },
                    visualTransformation = VndVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hạn: ${Formatters.formatDate(deadlineMillis)}")
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "shield" to "Khẩn cấp",
                        "flight" to "Du lịch",
                        "car" to "Mua xe",
                        "home" to "Mua nhà",
                        "savings" to "Khác"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(label) },
                            leadingIcon = {
                                Icon(goalIconForKey(key), contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val target = targetText.toLongOrNull() ?: 0L
            val current = currentText.toLongOrNull() ?: 0L
            Button(
                onClick = {
                    if (name.isNotBlank() && target > 0L) {
                        onSave(existing?.id, name, target, current, deadlineMillis, iconKey)
                    }
                },
                enabled = name.isNotBlank() && target > 0L
            ) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
private fun RecurringEditorDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, TransactionType, FinanceCategory, PaymentMethod, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var dayText by remember { mutableStateOf("1") }
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedCategory by remember { mutableStateOf(FinanceCategory.HOUSING) }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.BANK_TRANSFER) }

    val availableCats = if (selectedType == TransactionType.INCOME) {
        FinanceCategory.incomeCategories
    } else {
        FinanceCategory.expenseCategories
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm giao dịch định kỳ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                val cats = if (type == TransactionType.INCOME) {
                                    FinanceCategory.incomeCategories
                                } else {
                                    FinanceCategory.expenseCategories
                                }
                                if (selectedCategory !in cats) selectedCategory = cats.first()
                            },
                            label = { Text(type.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên khoản định kỳ") },
                    placeholder = { Text("VD: Tiền thuê nhà, Lương, Spotify") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw -> amountText = raw.filter { it.isDigit() } },
                    label = { Text("Số tiền (VND)") },
                    suffix = { Text("₫") },
                    visualTransformation = VndVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dayText,
                    onValueChange = { raw -> dayText = raw.filter { it.isDigit() }.take(2) },
                    label = { Text("Ngày ghi nhận hàng tháng (1–31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCats.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = selectedPayment == pm,
                            onClick = { selectedPayment = pm },
                            label = { Text(pm.displayName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val amt = amountText.toLongOrNull() ?: 0L
            val day = dayText.toIntOrNull()?.coerceIn(1, 31) ?: 1
            Button(
                onClick = {
                    if (title.isNotBlank() && amt > 0L) {
                        onSave(title, amt, selectedType, selectedCategory, selectedPayment, day)
                    }
                },
                enabled = title.isNotBlank() && amt > 0L
            ) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
private fun ContributeGoalDialog(
    goal: SavingsGoalEntity,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var amountText by remember { mutableStateOf("1000000") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nạp vào ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw -> amountText = raw.filter { it.isDigit() } },
                    label = { Text("Số tiền muốn nạp (VND)") },
                    suffix = { Text("₫") },
                    visualTransformation = VndVisualTransformation(),
                    supportingText = {
                        val v = amountText.toLongOrNull() ?: 0L
                        if (v > 0L) Text(Formatters.formatVnd(v))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        100_000L to "+100k",
                        500_000L to "+500k",
                        1_000_000L to "+1tr",
                        2_000_000L to "+2tr",
                        5_000_000L to "+5tr"
                    ).forEach { (amt, label) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { amountText = amt.toString() },
                            shape = RoundedCornerShape(10.dp),
                            color = FinanceTheme.colors.incomeContainer
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = FinanceTheme.colors.income,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val v = amountText.toLongOrNull() ?: 0L
            Button(onClick = { if (v > 0L) onConfirm(v) }, enabled = v > 0L) {
                Text("Nạp ngay")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
