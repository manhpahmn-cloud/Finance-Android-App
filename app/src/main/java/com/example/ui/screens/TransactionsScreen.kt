package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PendingNotificationEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.FinanceCategory
import com.example.ui.components.FintechCard
import com.example.ui.components.FintechTintedButton
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.FinanceTheme
import com.example.util.Formatters

private enum class DateFilter(val label: String) {
    ALL("Tất cả thời gian"),
    THIS_MONTH("Tháng này"),
    LAST_MONTH("Tháng trước")
}

private enum class TypeFilter(val label: String) {
    ALL("Tất cả"),
    EXPENSE("Chi tiêu"),
    INCOME("Thu nhập")
}

@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    pendingNotifications: List<PendingNotificationEntity> = emptyList(),
    onConfirmPending: (PendingNotificationEntity) -> Unit = {},
    onDismissPending: (PendingNotificationEntity) -> Unit = {},
    onConfirmAllPending: () -> Unit = {},
    onAddClick: () -> Unit,
    onSmartAiClick: () -> Unit,
    onExportCsv: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = FinanceTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf(TypeFilter.ALL) }
    var dateFilter by remember { mutableStateOf(DateFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<FinanceCategory?>(null) }

    val filteredList by remember(transactions, searchQuery, typeFilter, dateFilter, selectedCategory) {
        derivedStateOf {
            val (curY, curM) = Formatters.currentYearMonth()
            val (prevY, prevM) = Formatters.previousYearMonth(curY, curM)
            val (curStart, curEnd) = Formatters.monthRangeMillis(curY, curM)
            val (prevStart, prevEnd) = Formatters.monthRangeMillis(prevY, prevM)

            transactions.filter { tx ->
                val matchesType = when (typeFilter) {
                    TypeFilter.ALL -> true
                    TypeFilter.EXPENSE -> tx.type == "EXPENSE"
                    TypeFilter.INCOME -> tx.type == "INCOME"
                }
                val matchesDate = when (dateFilter) {
                    DateFilter.ALL -> true
                    DateFilter.THIS_MONTH -> tx.dateMillis in curStart..curEnd
                    DateFilter.LAST_MONTH -> tx.dateMillis in prevStart..prevEnd
                }
                val matchesCat = selectedCategory == null || tx.category == selectedCategory?.displayName
                val q = searchQuery.trim().lowercase()
                val matchesKeyword = q.isEmpty() ||
                    tx.note.lowercase().contains(q) ||
                    tx.category.lowercase().contains(q) ||
                    tx.paymentMethod.lowercase().contains(q)

                matchesType && matchesDate && matchesCat && matchesKeyword
            }
        }
    }

    val totalFilteredIncome = remember(filteredList) {
        filteredList.filter { it.type == "INCOME" }.sumOf { it.amount }
    }
    val totalFilteredExpense = remember(filteredList) {
        filteredList.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Giao dịch",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${filteredList.size} bản ghi",
                    style = MaterialTheme.typography.bodySmall,
                    color = financeColors.subtleText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onExportCsv,
                    modifier = Modifier.testTag("tx_export_csv_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = "Xuất CSV",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = onSmartAiClick,
                    modifier = Modifier.testTag("tx_ai_input_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Nhập liệu thông minh AI",
                        tint = financeColors.aiAccent
                    )
                }
                IconButton(
                    onClick = onAddClick,
                    modifier = Modifier.testTag("tx_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Thêm giao dịch",
                        tint = financeColors.income
                    )
                }
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Tìm ghi chú, danh mục, ví...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Xóa từ khóa")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("tx_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Type & Date filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TypeFilter.entries.forEach { tf ->
                FilterChip(
                    selected = typeFilter == tf,
                    onClick = { typeFilter = tf },
                    label = { Text(tf.label) }
                )
            }
            DateFilter.entries.forEach { df ->
                FilterChip(
                    selected = dateFilter == df,
                    onClick = { dateFilter = df },
                    label = { Text(df.label) }
                )
            }
        }

        // Category filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("Mọi danh mục") }
            )
            FinanceCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        selectedCategory = if (selectedCategory == cat) null else cat
                    },
                    label = { Text(cat.displayName) },
                    leadingIcon = {
                        Icon(
                            imageVector = cat.icon,
                            contentDescription = null,
                            tint = cat.color,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }

        // Pending Bank Notification Queue
        if (pendingNotifications.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = financeColors.aiContainer
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = financeColors.aiAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Từ thông báo (${pendingNotifications.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.aiAccent
                            )
                        }
                        TextButton(onClick = onConfirmAllPending) {
                            Text("Lưu tất cả")
                        }
                    }
                    pendingNotifications.take(3).forEach { pending ->
                        val isInc = pending.type == "INCOME"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${pending.appLabel} • ${pending.suggestedCategory}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = financeColors.subtleText
                                    )
                                    Text(
                                        text = Formatters.formatVnd(pending.amount, showSign = true, isIncome = isInc),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isInc) financeColors.income else financeColors.expense
                                    )
                                }
                                IconButton(
                                    onClick = { onDismissPending(pending) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Bỏ qua",
                                        tint = financeColors.subtleText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                FintechTintedButton(
                                    text = "Lưu",
                                    icon = Icons.Rounded.Check,
                                    containerColor = financeColors.incomeContainer,
                                    contentColor = financeColors.income,
                                    cornerRadius = 10.dp,
                                    onClick = { onConfirmPending(pending) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Summary Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = financeColors.incomeContainer
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = "Tổng thu",
                        style = MaterialTheme.typography.labelSmall,
                        color = financeColors.income
                    )
                    Text(
                        text = Formatters.formatVnd(totalFilteredIncome, showSign = true, isIncome = true),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = financeColors.income,
                        maxLines = 1
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = financeColors.expenseContainer
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = "Tổng chi",
                        style = MaterialTheme.typography.labelSmall,
                        color = financeColors.expense
                    )
                    Text(
                        text = Formatters.formatVnd(totalFilteredExpense, showSign = true, isIncome = false),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = financeColors.expense,
                        maxLines = 1
                    )
                }
            }
        }

        // Transaction List
        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = financeColors.subtleText,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Không tìm thấy giao dịch phù hợp",
                        style = MaterialTheme.typography.titleSmall,
                        color = financeColors.subtleText
                    )
                }
            }
        } else {
            val groupedByDay = remember(filteredList) {
                filteredList
                    .groupBy { Formatters.formatDate(it.dateMillis) }
                    .entries
                    .toList()
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groupedByDay.forEach { (dateKey, dayItems) ->
                    val firstMillis = dayItems.first().dateMillis
                    val relLabel = Formatters.formatRelativeDate(firstMillis)
                    val headerLabel = if (relLabel == "Hôm nay" || relLabel == "Hôm qua") {
                        "$relLabel • $dateKey"
                    } else {
                        dateKey
                    }
                    val dayIncome = dayItems.filter { it.type == "INCOME" }.sumOf { it.amount }
                    val dayExpense = dayItems.filter { it.type == "EXPENSE" }.sumOf { it.amount }

                    item(key = "day_group_$dateKey") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = headerLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = financeColors.subtleText
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (dayIncome > 0L) {
                                        Text(
                                            text = "+${Formatters.formatCompactVnd(dayIncome)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = financeColors.income
                                        )
                                    }
                                    if (dayExpense > 0L) {
                                        Text(
                                            text = "-${Formatters.formatCompactVnd(dayExpense)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = financeColors.expense
                                        )
                                    }
                                }
                            }
                            FintechCard {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    dayItems.forEachIndexed { index, tx ->
                                        TransactionRowItem(
                                            transaction = tx,
                                            onClick = { onTransactionClick(tx) },
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                        if (index < dayItems.lastIndex) {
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
    }
}
