package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FinanceRepository
import com.example.data.ai.GeminiFinanceService
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.PendingNotificationEntity
import com.example.data.local.RecurringTransactionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ThemePreferences
import com.example.data.local.TransactionEntity
import java.util.Calendar
import com.example.data.model.AiHealthReport
import com.example.data.model.AiSettings
import com.example.data.model.AiTaskState
import com.example.data.model.CategoryBreakdownItem
import com.example.data.model.FinanceCategory
import com.example.data.model.MonthlyCashFlowPoint
import com.example.data.model.ParsedTransactionDraft
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.util.Formatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "FinanceViewModel"

data class BudgetProgressUi(
    val budget: BudgetEntity,
    val spentAmount: Long,
    val ratio: Float
)

data class DashboardUiState(
    val totalBalance: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val prevMonthExpense: Long = 0L,
    val savingsRatePercent: Float = 0f,
    val currentMonthLabel: String = "",
    val selectedYear: Int = 0,
    val selectedMonthZeroBased: Int = 0,
    val isCurrentMonth: Boolean = true,
    val projectedMonthEndExpense: Long = 0L,
    val totalMonthlyBudgetLimit: Long = 0L,
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val cashFlowSeries: List<MonthlyCashFlowPoint> = emptyList(),
    val expenseBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val budgetAlertsCount: Int = 0
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FinanceRepository(
        db = AppDatabase.getInstance(application),
        themePreferences = ThemePreferences(application)
    )
    private val aiService = GeminiFinanceService()

    val isDarkMode: StateFlow<Boolean> = repository.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val aiSettings: StateFlow<AiSettings> = repository.aiSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiSettings())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<SavingsGoalEntity>> = repository.goals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringTransactions: StateFlow<List<RecurringTransactionEntity>> = repository.recurringTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingNotifications: StateFlow<List<PendingNotificationEntity>> = repository.pendingNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedYearMonth = MutableStateFlow(Formatters.currentYearMonth())
    val selectedYearMonth: StateFlow<Pair<Int, Int>> = _selectedYearMonth.asStateFlow()

    val dashboardState: StateFlow<DashboardUiState> = combine(
        transactions,
        budgets,
        _selectedYearMonth
    ) { txList, budgetList, selYM ->
        val (selYear, selMonth) = selYM
        val (nowYear, nowMonth) = Formatters.currentYearMonth()
        val isCurrentMonth = selYear == nowYear && selMonth == nowMonth

        val (prevYear, prevMonth) = Formatters.previousYearMonth(selYear, selMonth)
        val (curStart, curEnd) = Formatters.monthRangeMillis(selYear, selMonth)
        val (prevStart, prevEnd) = Formatters.monthRangeMillis(prevYear, prevMonth)

        val totalIncomeAll = txList.filter { it.type == "INCOME" }.sumOf { it.amount }
        val totalExpenseAll = txList.filter { it.type == "EXPENSE" }.sumOf { it.amount }

        val curMonthTx = txList.filter { it.dateMillis in curStart..curEnd }
        val prevMonthTx = txList.filter { it.type == "EXPENSE" && it.dateMillis in prevStart..prevEnd }

        val curIncome = curMonthTx.filter { it.type == "INCOME" }.sumOf { it.amount }
        val curExpense = curMonthTx.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val prevExpense = prevMonthTx.sumOf { it.amount }
        val savingsRate = if (curIncome > 0L) ((curIncome - curExpense).toFloat() / curIncome.toFloat()) * 100f else 0f

        val breakdown = curMonthTx.filter { it.type == "EXPENSE" }
            .groupBy { FinanceCategory.fromDisplayName(it.category) }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryBreakdownItem(
                    category = cat,
                    amount = sum,
                    percentage = if (curExpense > 0L) sum.toFloat() / curExpense.toFloat() else 0f
                )
            }
            .sortedByDescending { it.amount }

        val cashFlow = buildList {
            val (m3y, m3m) = Formatters.previousYearMonth(prevYear, prevMonth)
            val months = listOf(m3y to m3m, prevYear to prevMonth, selYear to selMonth)
            for ((y, m) in months) {
                val (s, e) = Formatters.monthRangeMillis(y, m)
                val inM = txList.filter { it.dateMillis in s..e }
                add(
                    MonthlyCashFlowPoint(
                        label = "T${m + 1}",
                        income = inM.filter { it.type == "INCOME" }.sumOf { it.amount },
                        expense = inM.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                    )
                )
            }
        }

        val spentByCategory = curMonthTx.filter { it.type == "EXPENSE" }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val monthBudgets = budgetList.filter { it.year == selYear && it.monthZeroBased == selMonth }
        val totalBudgetLimit = monthBudgets.sumOf { it.limitAmount }
        val alertCount = monthBudgets.count { b ->
            b.limitAmount > 0L && (spentByCategory[b.category] ?: 0L).toFloat() / b.limitAmount >= 0.75f
        }

        val projectedExpense = if (isCurrentMonth && curExpense > 0L) {
            val cal = Calendar.getInstance()
            val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            (curExpense.toDouble() / dayOfMonth.toDouble() * daysInMonth.toDouble()).toLong()
        } else {
            curExpense
        }

        DashboardUiState(
            totalBalance = totalIncomeAll - totalExpenseAll,
            monthlyIncome = curIncome,
            monthlyExpense = curExpense,
            prevMonthExpense = prevExpense,
            savingsRatePercent = savingsRate,
            currentMonthLabel = Formatters.formatMonthYear(selYear, selMonth),
            selectedYear = selYear,
            selectedMonthZeroBased = selMonth,
            isCurrentMonth = isCurrentMonth,
            projectedMonthEndExpense = projectedExpense,
            totalMonthlyBudgetLimit = totalBudgetLimit,
            recentTransactions = curMonthTx.take(6),
            cashFlowSeries = cashFlow,
            expenseBreakdown = breakdown,
            budgetAlertsCount = alertCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    val budgetProgressList: StateFlow<List<BudgetProgressUi>> = combine(budgets, transactions) { budgetList, txList ->
        val (curYear, curMonth) = Formatters.currentYearMonth()
        val (curStart, curEnd) = Formatters.monthRangeMillis(curYear, curMonth)
        val spentByCat = txList
            .filter { it.type == "EXPENSE" && it.dateMillis in curStart..curEnd }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        budgetList
            .filter { it.year == curYear && it.monthZeroBased == curMonth }
            .map { b ->
                val spent = spentByCat[b.category] ?: 0L
                val ratio = if (b.limitAmount > 0L) spent.toFloat() / b.limitAmount.toFloat() else 0f
                BudgetProgressUi(budget = b, spentAmount = spent, ratio = ratio)
            }
            .sortedByDescending { it.ratio }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _smartParseState = MutableStateFlow<AiTaskState<List<ParsedTransactionDraft>>>(AiTaskState.Idle)
    val smartParseState: StateFlow<AiTaskState<List<ParsedTransactionDraft>>> = _smartParseState.asStateFlow()

    private val _healthCheckState = MutableStateFlow<AiTaskState<AiHealthReport>>(AiTaskState.Idle)
    val healthCheckState: StateFlow<AiTaskState<AiHealthReport>> = _healthCheckState.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _userFeedbackMessage = MutableStateFlow<String?>(null)
    val userFeedbackMessage: StateFlow<String?> = _userFeedbackMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeededOnFirstLaunch()
            val generated = repository.processDueRecurringTransactions()
            if (generated > 0) {
                _userFeedbackMessage.value = "Đã tự động ghi $generated giao dịch định kỳ"
            }
            loadCachedHealthReport(_selectedYearMonth.value)
        }
    }

    private fun yearMonthKey(ym: Pair<Int, Int>): String = "%04d-%02d".format(ym.first, ym.second + 1)

    private fun loadCachedHealthReport(ym: Pair<Int, Int>) {
        viewModelScope.launch {
            val cached = repository.getCachedHealthReport(yearMonthKey(ym))
            _healthCheckState.value = if (cached != null) AiTaskState.Success(cached) else AiTaskState.Idle
        }
    }

    fun selectPreviousMonth() {
        val (y, m) = _selectedYearMonth.value
        val prev = Formatters.previousYearMonth(y, m)
        _selectedYearMonth.value = prev
        loadCachedHealthReport(prev)
    }

    fun selectNextMonth() {
        val (y, m) = _selectedYearMonth.value
        val (nowY, nowM) = Formatters.currentYearMonth()
        if (y == nowY && m == nowM) return
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
        }
        val next = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
        _selectedYearMonth.value = next
        loadCachedHealthReport(next)
    }

    fun clearFeedbackMessage() {
        _userFeedbackMessage.value = null
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.setDarkMode(!isDarkMode.value)
        }
    }

    fun saveAiSettings(settings: AiSettings) {
        viewModelScope.launch {
            repository.saveAiSettings(settings)
            _userFeedbackMessage.value = "Đã lưu cấu hình AI"
        }
    }

    fun addOrUpdateTransaction(
        existingId: Long?,
        amount: Long,
        type: TransactionType,
        category: FinanceCategory,
        paymentMethod: PaymentMethod,
        note: String,
        dateMillis: Long
    ) {
        viewModelScope.launch {
            val entity = TransactionEntity(
                id = existingId ?: 0L,
                amount = amount,
                type = type.key,
                category = category.displayName,
                paymentMethod = paymentMethod.displayName,
                note = note.trim().ifBlank { category.displayName },
                dateMillis = dateMillis
            )
            if (existingId != null && existingId > 0L) {
                repository.updateTransaction(entity)
                _userFeedbackMessage.value = "Đã cập nhật giao dịch"
            } else {
                repository.addTransaction(entity)
                _userFeedbackMessage.value = "Đã thêm giao dịch mới"
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _userFeedbackMessage.value = "Đã xóa giao dịch"
        }
    }

    fun saveParsedDrafts(drafts: List<ParsedTransactionDraft>) {
        val selected = drafts.filter { it.selected && it.amount > 0L }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val entities = selected.map { d ->
                TransactionEntity(
                    amount = d.amount,
                    type = d.type.key,
                    category = d.category.displayName,
                    paymentMethod = d.paymentMethod.displayName,
                    note = d.title.trim().ifBlank { d.category.displayName },
                    dateMillis = d.dateMillis
                )
            }
            repository.addTransactions(entities)
            _smartParseState.value = AiTaskState.Idle
            _userFeedbackMessage.value = "Đã lưu ${entities.size} giao dịch từ AI"
        }
    }

    fun toggleDraftSelection(id: String) {
        val current = _smartParseState.value
        if (current is AiTaskState.Success) {
            val updated = current.data.map { if (it.id == id) it.copy(selected = !it.selected) else it }
            _smartParseState.value = AiTaskState.Success(updated)
        }
    }

    fun updateDraft(updatedDraft: ParsedTransactionDraft) {
        val current = _smartParseState.value
        if (current is AiTaskState.Success) {
            val updated = current.data.map { if (it.id == updatedDraft.id) updatedDraft else it }
            _smartParseState.value = AiTaskState.Success(updated)
        }
    }

    fun resetSmartParseState() {
        _smartParseState.value = AiTaskState.Idle
    }

    fun parseTextWithAi(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _smartParseState.value = AiTaskState.Loading
            try {
                val parsed = aiService.parseTransactionsFromText(text, aiSettings.value)
                if (parsed.isEmpty()) {
                    _smartParseState.value = AiTaskState.Error("Không tìm thấy giao dịch rõ ràng trong nội dung. Hãy thử ghi rõ số tiền (ví dụ: 65k, 120.000).")
                } else {
                    _smartParseState.value = AiTaskState.Success(parsed)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart text parsing timed out", e)
                _smartParseState.value = AiTaskState.Error("Quá thời gian phản hồi từ AI. Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart text parsing failed", e)
                _smartParseState.value = AiTaskState.Error(e.localizedMessage ?: "Không thể phân tích nội dung bằng AI.")
            }
        }
    }

    fun parseReceiptWithAi(bitmap: Bitmap, hint: String = "") {
        viewModelScope.launch {
            _smartParseState.value = AiTaskState.Loading
            try {
                val parsed = aiService.parseTransactionsFromReceipt(bitmap, hint, aiSettings.value)
                if (parsed.isEmpty()) {
                    _smartParseState.value = AiTaskState.Error("Không đọc được giao dịch từ ảnh hóa đơn. Vui lòng chọn ảnh rõ nét hơn.")
                } else {
                    _smartParseState.value = AiTaskState.Success(parsed)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Receipt parsing timed out", e)
                _smartParseState.value = AiTaskState.Error("Quá thời gian quét hóa đơn. Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Receipt parsing failed", e)
                _smartParseState.value = AiTaskState.Error(e.localizedMessage ?: "Không thể quét hóa đơn bằng AI.")
            }
        }
    }

    fun generateAiHealthCheck() {
        viewModelScope.launch {
            _healthCheckState.value = AiTaskState.Loading
            try {
                val summary = GeminiFinanceService.buildFinancialContextSummary(
                    transactions = transactions.value,
                    budgets = budgets.value,
                    goals = goals.value
                )
                val report = aiService.generateHealthCheck(summary, aiSettings.value)
                repository.saveCachedHealthReport(yearMonthKey(_selectedYearMonth.value), report)
                _healthCheckState.value = AiTaskState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Health check timed out", e)
                _healthCheckState.value = AiTaskState.Error("Phân tích AI quá thời gian chờ. Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Health check failed", e)
                _healthCheckState.value = AiTaskState.Error(e.localizedMessage ?: "Không thể tạo phân tích AI.")
            }
        }
    }

    fun sendChatMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty() || _isChatSending.value) return
        viewModelScope.launch {
            _chatError.value = null
            _isChatSending.value = true
            _streamingReply.value = ""
            val historySnapshot = chatMessages.value.toList()
            val contextSummary = GeminiFinanceService.buildFinancialContextSummary(
                transactions = transactions.value,
                budgets = budgets.value,
                goals = goals.value
            )
            repository.addChatMessage("user", trimmed)
            try {
                val reply = aiService.sendCoachMessageStream(
                    historyMessages = historySnapshot,
                    financialContext = contextSummary,
                    userMessage = trimmed,
                    aiSettings = aiSettings.value,
                    onPartialUpdate = { partial ->
                        _streamingReply.value = partial
                    }
                )
                if (reply.isNotBlank()) {
                    repository.addChatMessage("model", reply)
                } else {
                    _chatError.value = "AI không trả về nội dung. Vui lòng thử lại."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI coach timed out", e)
                _chatError.value = "Trợ lý AI phản hồi quá lâu. Vui lòng thử lại."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI coach failed", e)
                _chatError.value = e.localizedMessage ?: "Lỗi kết nối tới trợ lý AI."
            } finally {
                _streamingReply.value = null
                _isChatSending.value = false
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _chatError.value = null
        }
    }

    fun upsertBudget(category: FinanceCategory, limitAmount: Long) {
        val (year, month) = Formatters.currentYearMonth()
        viewModelScope.launch {
            repository.upsertBudget(category.displayName, limitAmount, year, month)
            _userFeedbackMessage.value = "Đã lưu ngân sách ${category.displayName}"
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            _userFeedbackMessage.value = "Đã xóa ngân sách"
        }
    }

    fun saveGoal(
        existingId: Long?,
        name: String,
        targetAmount: Long,
        currentAmount: Long,
        deadlineMillis: Long,
        iconKey: String
    ) {
        viewModelScope.launch {
            val goal = SavingsGoalEntity(
                id = existingId ?: 0L,
                name = name.trim(),
                targetAmount = targetAmount,
                currentAmount = currentAmount.coerceAtLeast(0L),
                deadlineMillis = deadlineMillis,
                iconKey = iconKey
            )
            if (existingId != null && existingId > 0L) {
                repository.updateGoal(goal)
                _userFeedbackMessage.value = "Đã cập nhật mục tiêu"
            } else {
                repository.upsertGoal(goal)
                _userFeedbackMessage.value = "Đã tạo mục tiêu tiết kiệm"
            }
        }
    }

    fun contributeToGoal(goal: SavingsGoalEntity, addAmount: Long) {
        if (addAmount <= 0L) return
        viewModelScope.launch {
            repository.updateGoal(goal.copy(currentAmount = goal.currentAmount + addAmount))
            _userFeedbackMessage.value = "Đã nạp ${Formatters.formatVnd(addAmount)} vào ${goal.name}"
        }
    }

    fun deleteGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
            _userFeedbackMessage.value = "Đã xóa mục tiêu tiết kiệm"
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
            _healthCheckState.value = AiTaskState.Idle
            _smartParseState.value = AiTaskState.Idle
            _userFeedbackMessage.value = "Đã khôi phục dữ liệu mẫu Việt Nam"
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _healthCheckState.value = AiTaskState.Idle
            _smartParseState.value = AiTaskState.Idle
            _userFeedbackMessage.value = "Đã xóa toàn bộ dữ liệu"
        }
    }

    fun buildCsvExport(): String = Formatters.buildTransactionsCsv(transactions.value)

    // Recurring transactions actions
    fun addRecurringTransaction(
        title: String,
        amount: Long,
        type: TransactionType,
        category: FinanceCategory,
        paymentMethod: PaymentMethod,
        dayOfMonth: Int
    ) {
        viewModelScope.launch {
            repository.addRecurring(
                RecurringTransactionEntity(
                    title = title.trim().ifBlank { category.displayName },
                    amount = amount,
                    type = type.key,
                    category = category.displayName,
                    paymentMethod = paymentMethod.displayName,
                    dayOfMonth = dayOfMonth.coerceIn(1, 31),
                    lastGeneratedYearMonth = "",
                    enabled = true
                )
            )
            val generated = repository.processDueRecurringTransactions()
            _userFeedbackMessage.value = if (generated > 0) {
                "Đã thêm & tự ghi giao dịch định kỳ tháng này"
            } else {
                "Đã thêm giao dịch định kỳ"
            }
        }
    }

    fun toggleRecurringEnabled(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.updateRecurring(item.copy(enabled = !item.enabled))
        }
    }

    fun deleteRecurringTransaction(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.deleteRecurring(item)
            _userFeedbackMessage.value = "Đã xóa giao dịch định kỳ"
        }
    }

    // Pending bank notifications actions
    fun confirmPendingNotification(item: PendingNotificationEntity) {
        viewModelScope.launch {
            repository.confirmPendingNotification(item)
            _userFeedbackMessage.value = "Đã lưu giao dịch từ ${item.appLabel}"
        }
    }

    fun dismissPendingNotification(item: PendingNotificationEntity) {
        viewModelScope.launch {
            repository.dismissPendingNotification(item)
        }
    }

    fun confirmAllPendingNotifications() {
        val items = pendingNotifications.value
        if (items.isEmpty()) return
        viewModelScope.launch {
            items.forEach { repository.confirmPendingNotification(it) }
            _userFeedbackMessage.value = "Đã lưu ${items.size} giao dịch từ thông báo"
        }
    }

    // JSON Backup & Restore
    suspend fun buildJsonBackup(): String = repository.buildJsonBackup()

    fun restoreFromJsonBackup(jsonStr: String) {
        viewModelScope.launch {
            try {
                repository.restoreFromJsonBackup(jsonStr)
                loadCachedHealthReport(_selectedYearMonth.value)
                _userFeedbackMessage.value = "Đã khôi phục dữ liệu từ bản sao lưu JSON"
            } catch (e: Exception) {
                Log.e(TAG, "Backup restore failed", e)
                _userFeedbackMessage.value = "File sao lưu JSON không hợp lệ"
            }
        }
    }
}
