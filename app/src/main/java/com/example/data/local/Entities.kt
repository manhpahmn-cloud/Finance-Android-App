package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Long,
    val type: String, // "INCOME" or "EXPENSE"
    val category: String,
    val paymentMethod: String,
    val note: String,
    val dateMillis: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val limitAmount: Long,
    val year: Int,
    val monthZeroBased: Int
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Long,
    val currentAmount: Long,
    val deadlineMillis: Long,
    val iconKey: String = "savings"
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "recurring_transactions")
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val type: String, // "INCOME" or "EXPENSE"
    val category: String,
    val paymentMethod: String,
    val dayOfMonth: Int, // 1..31
    val lastGeneratedYearMonth: String = "", // e.g. "2026-12"
    val enabled: Boolean = true
)

@Entity(tableName = "pending_notifications")
data class PendingNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appLabel: String,
    val rawText: String,
    val amount: Long,
    val type: String, // "INCOME" or "EXPENSE"
    val suggestedCategory: String,
    val suggestedPaymentMethod: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "PENDING" // "PENDING", "SAVED", "DISMISSED"
)

@Entity(tableName = "cached_health_reports")
data class CachedHealthReportEntity(
    @PrimaryKey val yearMonthKey: String, // e.g. "2026-12"
    val score: Int,
    val statusLabel: String,
    val headline: String,
    val summary: String,
    val anomaliesJson: String,
    val tipsJson: String,
    val generatedAtMillis: Long = System.currentTimeMillis()
)
