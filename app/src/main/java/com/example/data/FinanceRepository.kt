package com.example.data

import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CachedHealthReportEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DemoDataProvider
import com.example.data.local.PendingNotificationEntity
import com.example.data.local.RecurringTransactionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ThemePreferences
import com.example.data.local.TransactionEntity
import com.example.data.model.AiHealthReport
import com.example.data.model.AiSettings
import com.example.util.BackupHelper
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import java.util.Calendar

class FinanceRepository(
    private val db: AppDatabase,
    private val themePreferences: ThemePreferences
) {
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetDao()
    private val goalDao = db.savingsGoalDao()
    private val chatDao = db.chatMessageDao()
    private val recurringDao = db.recurringTransactionDao()
    private val pendingNotifDao = db.pendingNotificationDao()
    private val cachedHealthDao = db.cachedHealthReportDao()

    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val goals: Flow<List<SavingsGoalEntity>> = goalDao.observeAll()
    val chatMessages: Flow<List<ChatMessageEntity>> = chatDao.observeAll()
    val recurringTransactions: Flow<List<RecurringTransactionEntity>> = recurringDao.observeAll()
    val pendingNotifications: Flow<List<PendingNotificationEntity>> = pendingNotifDao.observePending()
    val isDarkMode: Flow<Boolean> = themePreferences.isDarkMode
    val aiSettings: Flow<AiSettings> = themePreferences.aiSettings

    suspend fun ensureSeededOnFirstLaunch() {
        val initialized = themePreferences.isDemoInitialized.first()
        if (!initialized && transactionDao.count() == 0) {
            seedDemoDataInternal()
            themePreferences.markDemoInitialized()
        }
    }

    private suspend fun seedDemoDataInternal() {
        transactionDao.clearAll()
        budgetDao.clearAll()
        goalDao.clearAll()
        transactionDao.insertAll(DemoDataProvider.demoTransactions())
        budgetDao.insertAll(DemoDataProvider.demoBudgets())
        goalDao.insertAll(DemoDataProvider.demoGoals())
    }

    suspend fun resetDemoData() {
        seedDemoDataInternal()
        chatDao.clearAll()
        themePreferences.markDemoInitialized()
    }

    suspend fun clearAllData() {
        transactionDao.clearAll()
        budgetDao.clearAll()
        goalDao.clearAll()
        chatDao.clearAll()
        recurringDao.clearAll()
        pendingNotifDao.clearAll()
        cachedHealthDao.clearAll()
        themePreferences.markDemoInitialized()
    }

    suspend fun setDarkMode(enabled: Boolean) {
        themePreferences.setDarkMode(enabled)
    }

    suspend fun saveAiSettings(settings: AiSettings) {
        themePreferences.saveAiSettings(settings)
    }

    suspend fun addTransaction(tx: TransactionEntity): Long = transactionDao.insert(tx)

    suspend fun addTransactions(list: List<TransactionEntity>) = transactionDao.insertAll(list)

    suspend fun updateTransaction(tx: TransactionEntity) = transactionDao.update(tx)

    suspend fun deleteTransaction(tx: TransactionEntity) = transactionDao.delete(tx)

    suspend fun upsertBudget(category: String, limitAmount: Long, year: Int, monthZeroBased: Int) {
        val existing = budgetDao.findForCategoryMonth(category, year, monthZeroBased)
        if (existing != null) {
            budgetDao.insert(existing.copy(limitAmount = limitAmount))
        } else {
            budgetDao.insert(
                BudgetEntity(
                    category = category,
                    limitAmount = limitAmount,
                    year = year,
                    monthZeroBased = monthZeroBased
                )
            )
        }
    }

    suspend fun deleteBudget(budget: BudgetEntity) = budgetDao.delete(budget)

    suspend fun upsertGoal(goal: SavingsGoalEntity): Long = goalDao.insert(goal)

    suspend fun updateGoal(goal: SavingsGoalEntity) = goalDao.update(goal)

    suspend fun deleteGoal(goal: SavingsGoalEntity) = goalDao.delete(goal)

    suspend fun addChatMessage(role: String, text: String): Long =
        chatDao.insert(ChatMessageEntity(role = role, text = text))

    suspend fun clearChatHistory() = chatDao.clearAll()

    // Recurring transactions
    suspend fun addRecurring(item: RecurringTransactionEntity): Long = recurringDao.insert(item)

    suspend fun updateRecurring(item: RecurringTransactionEntity) = recurringDao.update(item)

    suspend fun deleteRecurring(item: RecurringTransactionEntity) = recurringDao.delete(item)

    suspend fun processDueRecurringTransactions(): Int {
        val (year, month) = Formatters.currentYearMonth()
        val ymKey = "%04d-%02d".format(year, month + 1)
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        var created = 0
        for (rec in recurringDao.getAllOnce()) {
            if (!rec.enabled) continue
            if (rec.lastGeneratedYearMonth == ymKey) continue
            val effectiveDay = rec.dayOfMonth.coerceIn(1, maxDay)
            if (effectiveDay <= today) {
                val txCal = Calendar.getInstance().apply {
                    set(year, month, effectiveDay, 9, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                transactionDao.insert(
                    TransactionEntity(
                        amount = rec.amount,
                        type = rec.type,
                        category = rec.category,
                        paymentMethod = rec.paymentMethod,
                        note = "${rec.title} (Định kỳ)",
                        dateMillis = txCal.timeInMillis
                    )
                )
                recurringDao.update(rec.copy(lastGeneratedYearMonth = ymKey))
                created++
            }
        }
        return created
    }

    // Pending bank notifications
    suspend fun confirmPendingNotification(item: PendingNotificationEntity) {
        transactionDao.insert(
            TransactionEntity(
                amount = item.amount,
                type = item.type,
                category = item.suggestedCategory,
                paymentMethod = item.suggestedPaymentMethod,
                note = "${item.appLabel}: ${item.rawText.take(60)}",
                dateMillis = item.timestamp
            )
        )
        pendingNotifDao.updateStatus(item.id, "SAVED")
    }

    suspend fun dismissPendingNotification(item: PendingNotificationEntity) {
        pendingNotifDao.updateStatus(item.id, "DISMISSED")
    }

    // Cached AI Health Reports
    suspend fun getCachedHealthReport(yearMonthKey: String): AiHealthReport? {
        val entity = cachedHealthDao.getByMonthKey(yearMonthKey) ?: return null
        val anomalies = runCatching {
            val arr = JSONArray(entity.anomaliesJson)
            buildList { for (i in 0 until arr.length()) add(arr.getString(i)) }
        }.getOrDefault(emptyList())
        val tips = runCatching {
            val arr = JSONArray(entity.tipsJson)
            buildList { for (i in 0 until arr.length()) add(arr.getString(i)) }
        }.getOrDefault(emptyList())
        return AiHealthReport(
            score = entity.score,
            statusLabel = entity.statusLabel,
            headline = entity.headline,
            summary = entity.summary,
            anomalies = anomalies,
            tips = tips,
            generatedAtMillis = entity.generatedAtMillis
        )
    }

    suspend fun saveCachedHealthReport(yearMonthKey: String, report: AiHealthReport) {
        cachedHealthDao.upsert(
            CachedHealthReportEntity(
                yearMonthKey = yearMonthKey,
                score = report.score,
                statusLabel = report.statusLabel,
                headline = report.headline,
                summary = report.summary,
                anomaliesJson = JSONArray(report.anomalies).toString(),
                tipsJson = JSONArray(report.tips).toString(),
                generatedAtMillis = report.generatedAtMillis
            )
        )
    }

    // Full JSON Backup / Restore
    suspend fun buildJsonBackup(): String {
        return BackupHelper.exportToJson(
            transactions = transactionDao.observeAll().first(),
            budgets = budgetDao.observeAll().first(),
            goals = goalDao.observeAll().first(),
            chatMessages = chatDao.observeAll().first(),
            recurringTransactions = recurringDao.getAllOnce()
        )
    }

    suspend fun restoreFromJsonBackup(jsonStr: String) {
        val payload = BackupHelper.importFromJson(jsonStr)
        transactionDao.clearAll()
        budgetDao.clearAll()
        goalDao.clearAll()
        chatDao.clearAll()
        recurringDao.clearAll()
        pendingNotifDao.clearAll()
        cachedHealthDao.clearAll()

        if (payload.transactions.isNotEmpty()) transactionDao.insertAll(payload.transactions)
        if (payload.budgets.isNotEmpty()) budgetDao.insertAll(payload.budgets)
        if (payload.goals.isNotEmpty()) goalDao.insertAll(payload.goals)
        if (payload.chatMessages.isNotEmpty()) chatDao.insertAll(payload.chatMessages)
        if (payload.recurringTransactions.isNotEmpty()) recurringDao.insertAll(payload.recurringTransactions)
        themePreferences.markDemoInitialized()
    }
}
