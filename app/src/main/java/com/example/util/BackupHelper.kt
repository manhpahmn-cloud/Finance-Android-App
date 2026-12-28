package com.example.util

import com.example.data.local.BudgetEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.RecurringTransactionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val goals: List<SavingsGoalEntity>,
    val chatMessages: List<ChatMessageEntity>,
    val recurringTransactions: List<RecurringTransactionEntity>
)

object BackupHelper {
    private const val BACKUP_VERSION = 2

    fun exportToJson(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        goals: List<SavingsGoalEntity>,
        chatMessages: List<ChatMessageEntity>,
        recurringTransactions: List<RecurringTransactionEntity>
    ): String {
        val root = JSONObject()
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val txArr = JSONArray()
        transactions.forEach { tx ->
            txArr.put(
                JSONObject()
                    .put("amount", tx.amount)
                    .put("type", tx.type)
                    .put("category", tx.category)
                    .put("paymentMethod", tx.paymentMethod)
                    .put("note", tx.note)
                    .put("dateMillis", tx.dateMillis)
                    .put("createdAt", tx.createdAt)
            )
        }
        root.put("transactions", txArr)

        val budgetArr = JSONArray()
        budgets.forEach { b ->
            budgetArr.put(
                JSONObject()
                    .put("category", b.category)
                    .put("limitAmount", b.limitAmount)
                    .put("year", b.year)
                    .put("monthZeroBased", b.monthZeroBased)
            )
        }
        root.put("budgets", budgetArr)

        val goalArr = JSONArray()
        goals.forEach { g ->
            goalArr.put(
                JSONObject()
                    .put("name", g.name)
                    .put("targetAmount", g.targetAmount)
                    .put("currentAmount", g.currentAmount)
                    .put("deadlineMillis", g.deadlineMillis)
                    .put("iconKey", g.iconKey)
            )
        }
        root.put("goals", goalArr)

        val chatArr = JSONArray()
        chatMessages.forEach { c ->
            chatArr.put(
                JSONObject()
                    .put("role", c.role)
                    .put("text", c.text)
                    .put("timestamp", c.timestamp)
            )
        }
        root.put("chatMessages", chatArr)

        val recArr = JSONArray()
        recurringTransactions.forEach { r ->
            recArr.put(
                JSONObject()
                    .put("title", r.title)
                    .put("amount", r.amount)
                    .put("type", r.type)
                    .put("category", r.category)
                    .put("paymentMethod", r.paymentMethod)
                    .put("dayOfMonth", r.dayOfMonth)
                    .put("lastGeneratedYearMonth", r.lastGeneratedYearMonth)
                    .put("enabled", r.enabled)
            )
        }
        root.put("recurringTransactions", recArr)

        return root.toString(2)
    }

    fun importFromJson(jsonStr: String): BackupPayload {
        val root = JSONObject(jsonStr)
        val transactions = buildList {
            val arr = root.optJSONArray("transactions") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    TransactionEntity(
                        amount = o.optLong("amount", 0L),
                        type = o.optString("type", "EXPENSE"),
                        category = o.optString("category", "Khác"),
                        paymentMethod = o.optString("paymentMethod", "Tiền mặt"),
                        note = o.optString("note", ""),
                        dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
        val budgets = buildList {
            val arr = root.optJSONArray("budgets") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    BudgetEntity(
                        category = o.optString("category", "Khác"),
                        limitAmount = o.optLong("limitAmount", 0L),
                        year = o.optInt("year", Formatters.currentYearMonth().first),
                        monthZeroBased = o.optInt("monthZeroBased", Formatters.currentYearMonth().second)
                    )
                )
            }
        }
        val goals = buildList {
            val arr = root.optJSONArray("goals") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SavingsGoalEntity(
                        name = o.optString("name", "Mục tiêu"),
                        targetAmount = o.optLong("targetAmount", 0L),
                        currentAmount = o.optLong("currentAmount", 0L),
                        deadlineMillis = o.optLong("deadlineMillis", System.currentTimeMillis()),
                        iconKey = o.optString("iconKey", "savings")
                    )
                )
            }
        }
        val chatMessages = buildList {
            val arr = root.optJSONArray("chatMessages") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    ChatMessageEntity(
                        role = o.optString("role", "user"),
                        text = o.optString("text", ""),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        }
        val recurringTransactions = buildList {
            val arr = root.optJSONArray("recurringTransactions") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    RecurringTransactionEntity(
                        title = o.optString("title", "Giao dịch định kỳ"),
                        amount = o.optLong("amount", 0L),
                        type = o.optString("type", "EXPENSE"),
                        category = o.optString("category", "Khác"),
                        paymentMethod = o.optString("paymentMethod", "Chuyển khoản"),
                        dayOfMonth = o.optInt("dayOfMonth", 1).coerceIn(1, 31),
                        lastGeneratedYearMonth = o.optString("lastGeneratedYearMonth", ""),
                        enabled = o.optBoolean("enabled", true)
                    )
                )
            }
        }
        return BackupPayload(
            transactions = transactions,
            budgets = budgets,
            goals = goals,
            chatMessages = chatMessages,
            recurringTransactions = recurringTransactions
        )
    }
}
