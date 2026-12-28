package com.example.data

import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DemoDataProvider
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ThemePreferences
import com.example.data.local.TransactionEntity
import com.example.data.model.AiSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FinanceRepository(
    private val db: AppDatabase,
    private val themePreferences: ThemePreferences
) {
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetDao()
    private val goalDao = db.savingsGoalDao()
    private val chatDao = db.chatMessageDao()

    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val goals: Flow<List<SavingsGoalEntity>> = goalDao.observeAll()
    val chatMessages: Flow<List<ChatMessageEntity>> = chatDao.observeAll()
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
}
