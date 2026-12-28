package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.BudgetEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.AiHealthReport
import com.example.data.model.FinanceCategory
import com.example.data.model.ParsedTransactionDraft
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiFinanceService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiFinanceService {

    private val parsedTransactionsSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Mô tả ngắn gọn giao dịch bằng tiếng Việt"),
                        "amount" to Schema.integer(description = "Số tiền VND dạng số nguyên dương (ví dụ: 65000)"),
                        "type" to Schema.enumeration(
                            values = listOf("EXPENSE", "INCOME"),
                            description = "EXPENSE cho chi tiêu, INCOME cho thu nhập"
                        ),
                        "category" to Schema.enumeration(
                            values = FinanceCategory.allNames,
                            description = "Danh mục tiếng Việt phù hợp nhất"
                        ),
                        "paymentMethod" to Schema.enumeration(
                            values = PaymentMethod.allNames,
                            description = "Phương thức thanh toán phù hợp nhất"
                        ),
                        "date" to Schema.string(description = "Ngày định dạng YYYY-MM-DD")
                    )
                ),
                description = "Danh sách giao dịch được trích xuất"
            )
        )
    )

    private val healthCheckSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Điểm sức khỏe tài chính từ 0 đến 100"),
            "statusLabel" to Schema.string(description = "Nhãn ngắn gọn: Tốt, Ổn định, Cần lưu ý, hoặc Cảnh báo"),
            "headline" to Schema.string(description = "Tiêu đề ngắn gọn nổi bật nhất bằng tiếng Việt"),
            "summary" to Schema.string(description = "Đánh giá tổng quan 2 câu ngắn gọn, dựa trên số liệu thực"),
            "anomalies" to Schema.array(
                items = Schema.string(),
                description = "Tối đa 3 điểm bất thường hoặc cảnh báo cụ thể kèm số liệu"
            ),
            "tips" to Schema.array(
                items = Schema.string(),
                description = "Tối đa 3 gợi ý hành động cụ thể, thiết thực để tối ưu chi tiêu"
            )
        )
    )

    private fun parseSystemInstruction(): Content = content {
        text(
            "Bạn là bộ máy trích xuất giao dịch tài chính cá nhân Việt Nam. " +
                "Hãy tách từng khoản thu/chi rõ ràng từ câu tiếng Việt hoặc ảnh hóa đơn. " +
                "Quy đổi đúng đơn vị: 'k'/'nghìn' = x1000, 'tr'/'triệu'/'củ' = x1000000. " +
                "Momo/ZaloPay/VNPay/ShopeePay -> 'Ví điện tử'. " +
                "Visa/Master/thẻ tín dụng -> 'Thẻ tín dụng'. " +
                "Bank/chuyển khoản/QR ngân hàng -> 'Chuyển khoản'. " +
                "Không rõ -> 'Tiền mặt'. " +
                "Trả về ngày YYYY-MM-DD chính xác theo ngày hôm nay nếu không ghi rõ."
        )
    }

    private fun parserConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = parsedTransactionsSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryParserModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = parserConfig(ThinkingLevel.LOW),
            systemInstruction = parseSystemInstruction()
        )
    }

    private val fallbackParserModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = parserConfig(ThinkingLevel.MINIMAL),
            systemInstruction = parseSystemInstruction()
        )
    }

    private fun healthConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = healthCheckSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun healthSystemInstruction(): Content = content {
        text(
            "Bạn là chuyên gia phân tích tài chính cá nhân Việt Nam. " +
                "Hãy phân tích dữ liệu giao dịch, ngân sách và mục tiêu tiết kiệm thực tế của người dùng " +
                "để đưa ra AI Health Check súc tích, chính xác, hữu ích bằng tiếng Việt. " +
                "Luôn định dạng số tiền theo kiểu Việt Nam như 1.500.000 ₫."
        )
    }

    private val primaryHealthModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = healthConfig(ThinkingLevel.LOW),
            systemInstruction = healthSystemInstruction()
        )
    }

    private val fallbackHealthModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = healthConfig(ThinkingLevel.MINIMAL),
            systemInstruction = healthSystemInstruction()
        )
    }

    private fun coachSystemInstruction(): Content = content {
        text(
            "Bạn là Trợ lý Tư vấn Tài chính Cá nhân (AI Financial Coach) thân thiện, chuyên nghiệp cho người dùng Việt Nam. " +
                "Luôn trả lời bằng tiếng Việt rõ ràng, súc tích, có cấu trúc gạch đầu dòng dễ đọc (không dùng bảng markdown phức tạp). " +
                "Mọi con số tiền tệ định dạng VND kiểu Việt Nam (ví dụ: 1.500.000 ₫). " +
                "Dựa trực tiếp vào dữ liệu tài chính thực tế được cung cấp trong mỗi câu hỏi để tính toán, cảnh báo ngân sách và đưa lời khuyên thực tế (quy tắc 50/30/20, quỹ khẩn cấp, cắt giảm khoản chi linh hoạt)."
        )
    }

    private fun coachConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = coachConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction()
        )
    }

    private val fallbackCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = coachConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction()
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun parseTransactionsFromText(input: String): List<ParsedTransactionDraft> {
        val todayIso = Formatters.formatIsoDate(System.currentTimeMillis())
        val prompt = """
            Hôm nay là ngày: $todayIso.
            Hãy phân tích và tách tất cả các giao dịch thu/chi trong câu sau:
            "$input"
        """.trimIndent()

        val jsonStr = runWithFallback(primaryParserModel, fallbackParserModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parseDraftsJson(jsonStr)
    }

    suspend fun parseTransactionsFromReceipt(bitmap: Bitmap, hint: String = ""): List<ParsedTransactionDraft> {
        val scaled = scaleBitmapDown(bitmap, maxDim = 1280)
        val todayIso = Formatters.formatIsoDate(System.currentTimeMillis())
        val prompt = content {
            image(scaled)
            text(
                buildString {
                    append("Hôm nay là ngày: $todayIso. ")
                    append("Hãy đọc ảnh hóa đơn/biên lai thanh toán này và trích xuất các giao dịch (tổng tiền hoặc từng nhóm mặt hàng chính hợp lý, tránh cộng trùng cả tổng lẫn từng món con). ")
                    if (hint.isNotBlank()) append("Ghi chú thêm của người dùng: $hint")
                }
            )
        }

        val jsonStr = runWithFallback(primaryParserModel, fallbackParserModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parseDraftsJson(jsonStr)
    }

    private fun parseDraftsJson(jsonStr: String): List<ParsedTransactionDraft> {
        if (jsonStr.isBlank()) throw IllegalStateException("AI trả về dữ liệu trống.")
        val root = JSONObject(jsonStr)
        val items = root.optJSONArray("items") ?: return emptyList()
        val result = mutableListOf<ParsedTransactionDraft>()
        for (i in 0 until items.length()) {
            val obj = items.getJSONObject(i)
            val amount = obj.optLong("amount", 0L).coerceAtLeast(0L)
            if (amount <= 0L) continue
            val title = obj.optString("title", "Giao dịch").ifBlank { "Giao dịch" }
            val type = TransactionType.fromKey(obj.optString("type", "EXPENSE"))
            val category = FinanceCategory.fromDisplayName(obj.optString("category", "Khác"))
            val payment = PaymentMethod.fromDisplayName(obj.optString("paymentMethod", "Tiền mặt"))
            val dateMillis = Formatters.parseIsoDateOrToday(obj.optString("date", ""))
            result.add(
                ParsedTransactionDraft(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    paymentMethod = payment,
                    dateMillis = dateMillis,
                    selected = true
                )
            )
        }
        return result
    }

    suspend fun generateHealthCheck(contextSummary: String): AiHealthReport {
        val prompt = """
            Dưới đây là tóm tắt tài chính cá nhân hiện tại của người dùng:
            $contextSummary
            
            Hãy tạo báo cáo AI Health Check đánh giá sức khỏe tài chính, phát hiện biến động chi tiêu bất thường so với tháng trước hoặc ngân sách, và đưa ra lời khuyên hành động thực tế.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryHealthModel, fallbackHealthModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("AI trả về báo cáo trống.")
        val root = JSONObject(jsonStr)
        val anomaliesArr = root.optJSONArray("anomalies")
        val tipsArr = root.optJSONArray("tips")
        val anomalies = buildList {
            if (anomaliesArr != null) {
                for (i in 0 until anomaliesArr.length()) {
                    add(anomaliesArr.getString(i))
                }
            }
        }
        val tips = buildList {
            if (tipsArr != null) {
                for (i in 0 until tipsArr.length()) {
                    add(tipsArr.getString(i))
                }
            }
        }
        return AiHealthReport(
            score = root.optInt("score", 75).coerceIn(0, 100),
            statusLabel = root.optString("statusLabel", "Ổn định"),
            headline = root.optString("headline", "Tổng quan tài chính của bạn"),
            summary = root.optString("summary", ""),
            anomalies = anomalies,
            tips = tips
        )
    }

    suspend fun sendCoachMessageStream(
        historyMessages: List<ChatMessageEntity>,
        financialContext: String,
        userMessage: String,
        onPartialUpdate: (String) -> Unit
    ): String {
        val recentHistory = historyMessages.takeLast(12).map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.text)
            }
        }
        val enrichedPrompt = """
            [DỮ LIỆU TÀI CHÍNH THỰC TẾ CỦA NGƯỜI DÙNG]
            $financialContext
            
            [CÂU HỎI CỦA NGƯỜI DÙNG]
            $userMessage
        """.trimIndent()

        return runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val chat = model.startChat(history = recentHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialUpdate(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val (newW, newH) = if (ratio > 1f) {
            maxDim to (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            (maxDim * ratio).toInt().coerceAtLeast(1) to maxDim
        }
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    companion object {
        fun buildFinancialContextSummary(
            transactions: List<TransactionEntity>,
            budgets: List<BudgetEntity>,
            goals: List<SavingsGoalEntity>
        ): String {
            val (curYear, curMonth) = Formatters.currentYearMonth()
            val (prevYear, prevMonth) = Formatters.previousYearMonth(curYear, curMonth)
            val (curStart, curEnd) = Formatters.monthRangeMillis(curYear, curMonth)
            val (prevStart, prevEnd) = Formatters.monthRangeMillis(prevYear, prevMonth)

            val curTx = transactions.filter { it.dateMillis in curStart..curEnd }
            val prevTx = transactions.filter { it.dateMillis in prevStart..prevEnd }

            val totalIncomeAll = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
            val totalExpenseAll = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val balance = totalIncomeAll - totalExpenseAll

            val curIncome = curTx.filter { it.type == "INCOME" }.sumOf { it.amount }
            val curExpense = curTx.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val prevIncome = prevTx.filter { it.type == "INCOME" }.sumOf { it.amount }
            val prevExpense = prevTx.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val savingsRate = if (curIncome > 0) ((curIncome - curExpense) * 100.0 / curIncome) else 0.0

            val curByCat = curTx.filter { it.type == "EXPENSE" }
                .groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
            val prevByCat = prevTx.filter { it.type == "EXPENSE" }
                .groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.amount } }

            return buildString {
                appendLine("Tháng hiện tại: ${Formatters.formatMonthYear(curYear, curMonth)}")
                appendLine("Tổng số dư tích lũy: ${Formatters.formatVnd(balance)}")
                appendLine("Thu nhập tháng này: ${Formatters.formatVnd(curIncome)} (tháng trước: ${Formatters.formatVnd(prevIncome)})")
                appendLine("Chi tiêu tháng này: ${Formatters.formatVnd(curExpense)} (tháng trước: ${Formatters.formatVnd(prevExpense)})")
                appendLine("Tỷ lệ tiết kiệm tháng này: ${"%.1f".format(savingsRate)}%")
                appendLine("Chi tiêu theo danh mục tháng này (so với tháng trước):")
                if (curByCat.isEmpty()) {
                    appendLine("- Chưa có chi tiêu tháng này")
                } else {
                    curByCat.entries.sortedByDescending { it.value }.forEach { (cat, amt) ->
                        val prevAmt = prevByCat[cat] ?: 0L
                        appendLine("- $cat: ${Formatters.formatVnd(amt)} (tháng trước: ${Formatters.formatVnd(prevAmt)})")
                    }
                }
                appendLine("Ngân sách tháng này:")
                if (budgets.isEmpty()) {
                    appendLine("- Chưa thiết lập ngân sách")
                } else {
                    budgets.filter { it.year == curYear && it.monthZeroBased == curMonth }.forEach { b ->
                        val spent = curByCat[b.category] ?: 0L
                        val pct = if (b.limitAmount > 0) (spent * 100 / b.limitAmount) else 0
                        appendLine("- ${b.category}: đã chi ${Formatters.formatVnd(spent)} / hạn mức ${Formatters.formatVnd(b.limitAmount)} ($pct%)")
                    }
                }
                appendLine("Mục tiêu tiết kiệm:")
                if (goals.isEmpty()) {
                    appendLine("- Chưa có mục tiêu tiết kiệm")
                } else {
                    goals.forEach { g ->
                        val pct = if (g.targetAmount > 0) (g.currentAmount * 100 / g.targetAmount) else 0
                        appendLine("- ${g.name}: ${Formatters.formatVnd(g.currentAmount)} / ${Formatters.formatVnd(g.targetAmount)} ($pct%), hạn ${Formatters.formatDate(g.deadlineMillis)}")
                    }
                }
                appendLine("10 giao dịch gần nhất:")
                transactions.take(10).forEach { tx ->
                    val sign = if (tx.type == "INCOME") "+" else "-"
                    appendLine("- ${Formatters.formatDate(tx.dateMillis)} | $sign${Formatters.formatVnd(tx.amount)} | ${tx.category} | ${tx.paymentMethod} | ${tx.note}")
                }
            }
        }
    }
}
