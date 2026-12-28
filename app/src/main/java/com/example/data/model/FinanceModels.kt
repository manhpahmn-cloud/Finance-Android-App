package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatEducation
import com.example.ui.theme.CatEntertainment
import com.example.ui.theme.CatFood
import com.example.ui.theme.CatHealth
import com.example.ui.theme.CatHousing
import com.example.ui.theme.CatInvest
import com.example.ui.theme.CatOther
import com.example.ui.theme.CatSalary
import com.example.ui.theme.CatShopping
import com.example.ui.theme.CatTransport

enum class TransactionType(val key: String, val label: String) {
    EXPENSE("EXPENSE", "Chi tiêu"),
    INCOME("INCOME", "Thu nhập");

    companion object {
        fun fromKey(key: String): TransactionType =
            if (key.equals("INCOME", ignoreCase = true)) INCOME else EXPENSE
    }
}

enum class FinanceCategory(
    val displayName: String,
    val icon: ImageVector,
    val color: Color,
    val defaultType: TransactionType
) {
    FOOD("Ăn uống", Icons.Rounded.Restaurant, CatFood, TransactionType.EXPENSE),
    TRANSPORT("Di chuyển", Icons.Rounded.DirectionsCar, CatTransport, TransactionType.EXPENSE),
    HOUSING("Nhà cửa & Hóa đơn", Icons.Rounded.Home, CatHousing, TransactionType.EXPENSE),
    SHOPPING("Mua sắm", Icons.Rounded.ShoppingBag, CatShopping, TransactionType.EXPENSE),
    ENTERTAINMENT("Giải trí", Icons.Rounded.SportsEsports, CatEntertainment, TransactionType.EXPENSE),
    HEALTH("Sức khỏe", Icons.Rounded.LocalHospital, CatHealth, TransactionType.EXPENSE),
    EDUCATION("Giáo dục", Icons.Rounded.School, CatEducation, TransactionType.EXPENSE),
    SALARY("Lương & Thưởng", Icons.Rounded.Payments, CatSalary, TransactionType.INCOME),
    INVESTMENT("Đầu tư", Icons.Rounded.TrendingUp, CatInvest, TransactionType.INCOME),
    OTHER("Khác", Icons.Rounded.ReceiptLong, CatOther, TransactionType.EXPENSE);

    companion object {
        fun fromDisplayName(name: String): FinanceCategory =
            entries.firstOrNull {
                it.displayName.equals(name.trim(), ignoreCase = true) ||
                    it.name.equals(name.trim(), ignoreCase = true)
            } ?: OTHER

        val expenseCategories = listOf(FOOD, TRANSPORT, HOUSING, SHOPPING, ENTERTAINMENT, HEALTH, EDUCATION, OTHER)
        val incomeCategories = listOf(SALARY, INVESTMENT, OTHER)
        val allNames = entries.map { it.displayName }
    }
}

enum class PaymentMethod(
    val displayName: String,
    val icon: ImageVector
) {
    CASH("Tiền mặt", Icons.Rounded.AccountBalanceWallet),
    BANK_TRANSFER("Chuyển khoản", Icons.Rounded.AccountBalance),
    CREDIT_CARD("Thẻ tín dụng", Icons.Rounded.CreditCard),
    E_WALLET("Ví điện tử", Icons.Rounded.PhoneAndroid);

    companion object {
        fun fromDisplayName(name: String): PaymentMethod =
            entries.firstOrNull {
                it.displayName.equals(name.trim(), ignoreCase = true)
            } ?: when {
                name.contains("momo", true) || name.contains("zalopay", true) ||
                    name.contains("vnpay", true) || name.contains("ví", true) -> E_WALLET
                name.contains("thẻ", true) || name.contains("visa", true) ||
                    name.contains("master", true) || name.contains("credit", true) -> CREDIT_CARD
                name.contains("chuyển", true) || name.contains("bank", true) ||
                    name.contains("ngân hàng", true) -> BANK_TRANSFER
                else -> CASH
            }

        val allNames = entries.map { it.displayName }
    }
}

data class MonthlyCashFlowPoint(
    val label: String,
    val income: Long,
    val expense: Long
)

data class CategoryBreakdownItem(
    val category: FinanceCategory,
    val amount: Long,
    val percentage: Float
)

data class ParsedTransactionDraft(
    val id: String,
    val title: String,
    val amount: Long,
    val type: TransactionType,
    val category: FinanceCategory,
    val paymentMethod: PaymentMethod,
    val dateMillis: Long,
    val selected: Boolean = true
)

data class AiHealthReport(
    val score: Int,
    val statusLabel: String,
    val headline: String,
    val summary: String,
    val anomalies: List<String>,
    val tips: List<String>,
    val generatedAtMillis: Long = System.currentTimeMillis()
)

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

enum class AiProviderPriority(val key: String, val label: String) {
    GEMINI_FIRST("GEMINI_FIRST", "Ưu tiên Gemini"),
    BACKUP_FIRST("BACKUP_FIRST", "Ưu tiên API dự phòng");

    companion object {
        fun fromKey(key: String?): AiProviderPriority =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GEMINI_FIRST
    }
}

data class AiSettings(
    val geminiApiKey: String = "",
    val geminiModelsCsv: String = DEFAULT_GEMINI_MODELS_CSV,
    val backupBaseUrl: String = DEFAULT_BACKUP_BASE_URL,
    val backupApiKey: String = "",
    val backupModel: String = DEFAULT_BACKUP_MODEL,
    val priority: AiProviderPriority = AiProviderPriority.GEMINI_FIRST
) {
    val hasGeminiApiKey: Boolean get() = geminiApiKey.isNotBlank()
    val hasBackupProvider: Boolean
        get() = backupBaseUrl.isNotBlank() && backupApiKey.isNotBlank() && backupModel.isNotBlank()

    val geminiModelChain: List<String>
        get() = geminiModelsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .ifEmpty { DEFAULT_GEMINI_MODELS }

    companion object {
        val DEFAULT_GEMINI_MODELS = listOf(
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite"
        )
        const val DEFAULT_GEMINI_MODELS_CSV = "gemini-2.5-flash, gemini-2.0-flash, gemini-2.0-flash-lite"
        const val GROQ_BASE_URL = "https://api.groq.com/openai/v1"
        const val GROQ_DEFAULT_MODEL = "llama-3.3-70b-versatile"
        const val OPENROUTER_BASE_URL = "https://openrouter.ai/api/v1"
        const val OPENROUTER_DEFAULT_MODEL = "google/gemini-2.5-flash"
        const val DEFAULT_BACKUP_BASE_URL = GROQ_BASE_URL
        const val DEFAULT_BACKUP_MODEL = GROQ_DEFAULT_MODEL
    }
}
