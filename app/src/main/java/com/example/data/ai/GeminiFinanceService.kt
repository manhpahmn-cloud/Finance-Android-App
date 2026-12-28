package com.example.data.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.data.local.BudgetEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.AiHealthReport
import com.example.data.model.AiProviderPriority
import com.example.data.model.AiSettings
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private const val TAG = "GeminiFinanceService"
private const val PRIMARY_FIREBASE_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_FIREBASE_MODEL = "gemini-3.5-flash-lite"
private const val MODEL_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val HTTP_CONNECT_TIMEOUT_MS = 15_000
private const val HTTP_READ_TIMEOUT_MS = 35_000
private const val RETRIES_PER_MODEL = 1
private const val RETRY_BASE_DELAY_MS = 1_200L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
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
    "temporarily",
    "try again",
)

private class HttpStatusException(val code: Int, message: String) : Exception("HTTP $code: $message")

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

    private fun parseSystemText(): String =
        "Bạn là bộ máy trích xuất giao dịch tài chính cá nhân Việt Nam. " +
            "Hãy tách từng khoản thu/chi rõ ràng từ câu tiếng Việt hoặc ảnh hóa đơn. " +
            "Quy đổi đúng đơn vị: 'k'/'nghìn' = x1000, 'tr'/'triệu'/'củ' = x1000000. " +
            "Momo/ZaloPay/VNPay/ShopeePay -> 'Ví điện tử'. " +
            "Visa/Master/thẻ tín dụng -> 'Thẻ tín dụng'. " +
            "Bank/chuyển khoản/QR ngân hàng -> 'Chuyển khoản'. " +
            "Không rõ -> 'Tiền mặt'. " +
            "Trả về ngày YYYY-MM-DD chính xác theo ngày hôm nay nếu không ghi rõ."

    private fun parseJsonInstructionSuffix(): String =
        " Chỉ trả về JSON hợp lệ theo đúng cấu trúc: " +
            "{\"items\":[{\"title\":\"...\",\"amount\":65000,\"type\":\"EXPENSE|INCOME\"," +
            "\"category\":\"${FinanceCategory.allNames.joinToString("|")}\"," +
            "\"paymentMethod\":\"${PaymentMethod.allNames.joinToString("|")}\"," +
            "\"date\":\"YYYY-MM-DD\"}]}"

    private fun healthSystemText(): String =
        "Bạn là chuyên gia phân tích tài chính cá nhân Việt Nam. " +
            "Hãy phân tích dữ liệu giao dịch, ngân sách và mục tiêu tiết kiệm thực tế của người dùng " +
            "để đưa ra AI Health Check súc tích, chính xác, hữu ích bằng tiếng Việt. " +
            "Luôn định dạng số tiền theo kiểu Việt Nam như 1.500.000 ₫."

    private fun healthJsonInstructionSuffix(): String =
        " Chỉ trả về JSON hợp lệ theo đúng cấu trúc: " +
            "{\"score\":75,\"statusLabel\":\"Tốt|Ổn định|Cần lưu ý|Cảnh báo\"," +
            "\"headline\":\"...\",\"summary\":\"...\",\"anomalies\":[\"...\"],\"tips\":[\"...\"]}"

    private fun coachSystemText(): String =
        "Bạn là Trợ lý Tư vấn Tài chính Cá nhân (AI Financial Coach) thân thiện, chuyên nghiệp cho người dùng Việt Nam. " +
            "Luôn trả lời bằng tiếng Việt rõ ràng, súc tích, có cấu trúc gạch đầu dòng dễ đọc (không dùng bảng markdown phức tạp). " +
            "Mọi con số tiền tệ định dạng VND kiểu Việt Nam (ví dụ: 1.500.000 ₫). " +
            "Dựa trực tiếp vào dữ liệu tài chính thực tế được cung cấp trong mỗi câu hỏi để tính toán, cảnh báo ngân sách và đưa lời khuyên thực tế (quy tắc 50/30/20, quỹ khẩn cấp, cắt giảm khoản chi linh hoạt). " +
            "ĐẶC BIỆT: Nếu người dùng đang kể rõ một khoản thu hoặc chi vừa thực hiện (ví dụ: 'tôi vừa đổ xăng 80k', 'mới ăn phở 55k', 'vừa nhận thưởng 2tr'), hãy trả lời ngắn gọn rồi nối thêm ĐÚNG MỘT dòng cuối cùng theo mẫu (không thêm gì sau dòng này): " +
            "[[CREATE_TX:{\"title\":\"mô tả ngắn\",\"amount\":80000,\"type\":\"EXPENSE\",\"category\":\"Di chuyển\",\"paymentMethod\":\"Tiền mặt\"}]] " +
            "(type là EXPENSE hoặc INCOME; category thuộc: ${FinanceCategory.allNames.joinToString(", ")}; paymentMethod thuộc: ${PaymentMethod.allNames.joinToString(", ")})."

    private fun parserConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = parsedTransactionsSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun healthConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = healthCheckSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun coachConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryParserModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_FIREBASE_MODEL,
            generationConfig = parserConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(parseSystemText()) }
        )
    }

    private val fallbackParserModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_FIREBASE_MODEL,
            generationConfig = parserConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(parseSystemText()) }
        )
    }

    private val primaryHealthModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_FIREBASE_MODEL,
            generationConfig = healthConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(healthSystemText()) }
        )
    }

    private val fallbackHealthModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_FIREBASE_MODEL,
            generationConfig = healthConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(healthSystemText()) }
        )
    }

    private val primaryCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_FIREBASE_MODEL,
            generationConfig = coachConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(coachSystemText()) }
        )
    }

    private val fallbackCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_FIREBASE_MODEL,
            generationConfig = coachConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(coachSystemText()) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is HttpStatusException) {
            return e.code in setOf(408, 429, 500, 502, 503, 504) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in e.message.orEmpty().lowercase() }
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        val msg = e.message.orEmpty().lowercase()
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in msg }
    }

    private suspend fun <T> runWithRetryAndFallback(
        label: String,
        candidates: List<Pair<String, suspend () -> T>>,
        retriesPerCandidate: Int = RETRIES_PER_MODEL
    ): T {
        var lastError: Exception? = null
        for ((index, candidate) in candidates.withIndex()) {
            val (name, call) = candidate
            val isLastCandidate = index == candidates.lastIndex
            for (attempt in 0..retriesPerCandidate) {
                try {
                    val timeout = if (isLastCandidate) FALLBACK_TIMEOUT_MS else MODEL_TIMEOUT_MS
                    return withTimeout(timeout) { call() }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    lastError = e
                    Log.w(TAG, "[$label] $name timed out (attempt ${attempt + 1})")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    val transient = isTransientAiFailure(e)
                    Log.w(TAG, "[$label] $name failed (attempt ${attempt + 1}, transient=$transient): ${e.message}")
                    if (!transient) {
                        // Do not retry non-transient errors on the same candidate; move to next provider/model.
                        break
                    }
                }
                if (attempt < retriesPerCandidate) {
                    delay(RETRY_BASE_DELAY_MS * (attempt + 1))
                }
            }
        }
        throw lastError ?: IllegalStateException("Tất cả model AI đều không khả dụng.")
    }

    private fun buildProviderOrder(
        settings: AiSettings,
        geminiCall: suspend () -> String,
        backupCall: suspend () -> String
    ): List<Pair<String, suspend () -> String>> {
        val list = mutableListOf<Pair<String, suspend () -> String>>()
        if (settings.priority == AiProviderPriority.BACKUP_FIRST && settings.hasBackupProvider) {
            list.add("Backup(${settings.backupModel})" to backupCall)
            list.add("Gemini" to geminiCall)
        } else {
            list.add("Gemini" to geminiCall)
            if (settings.hasBackupProvider) {
                list.add("Backup(${settings.backupModel})" to backupCall)
            }
        }
        return list
    }

    private suspend fun executeWithProviders(
        label: String,
        settings: AiSettings,
        firebasePrimary: GenerativeModel,
        firebaseFallback: GenerativeModel,
        firebaseBlock: suspend (GenerativeModel) -> String,
        geminiRestBlock: suspend (modelName: String) -> String,
        backupBlock: suspend () -> String
    ): String {
        val geminiCandidate: suspend () -> String = {
            if (settings.hasGeminiApiKey) {
                val modelCandidates = settings.geminiModelChain.map { modelName ->
                    "GeminiREST($modelName)" to suspend { geminiRestBlock(modelName) }
                }
                runWithRetryAndFallback("$label-GeminiREST", modelCandidates)
            } else {
                val firebaseCandidates = listOf(
                    "Firebase($PRIMARY_FIREBASE_MODEL)" to suspend { firebaseBlock(firebasePrimary) },
                    "Firebase($FALLBACK_FIREBASE_MODEL)" to suspend { firebaseBlock(firebaseFallback) }
                )
                runWithRetryAndFallback("$label-Firebase", firebaseCandidates)
            }
        }

        val backupCandidate: suspend () -> String = {
            runWithRetryAndFallback(
                label = "$label-Backup",
                candidates = listOf("OpenAI(${settings.backupModel})" to backupBlock)
            )
        }

        val providers = buildProviderOrder(settings, geminiCandidate, backupCandidate)
        var lastError: Exception? = null
        for ((providerName, call) in providers) {
            try {
                return call()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "[$label] Provider $providerName exhausted: ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("Không thể kết nối tới bất kỳ dịch vụ AI nào.")
    }

    suspend fun parseTransactionsFromText(
        input: String,
        aiSettings: AiSettings = AiSettings()
    ): List<ParsedTransactionDraft> {
        val todayIso = Formatters.formatIsoDate(System.currentTimeMillis())
        val prompt = """
            Hôm nay là ngày: $todayIso.
            Hãy phân tích và tách tất cả các giao dịch thu/chi trong câu sau:
            "$input"
        """.trimIndent()

        val jsonStr = executeWithProviders(
            label = "ParseText",
            settings = aiSettings,
            firebasePrimary = primaryParserModel,
            firebaseFallback = fallbackParserModel,
            firebaseBlock = { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            },
            geminiRestBlock = { modelName ->
                callGeminiRest(
                    apiKey = aiSettings.geminiApiKey,
                    modelName = modelName,
                    systemPrompt = parseSystemText() + parseJsonInstructionSuffix(),
                    userText = prompt,
                    jsonMode = true
                )
            },
            backupBlock = {
                callOpenAiCompatibleChat(
                    settings = aiSettings,
                    systemPrompt = parseSystemText() + parseJsonInstructionSuffix(),
                    messages = listOf(JSONObject().put("role", "user").put("content", prompt)),
                    jsonMode = true
                )
            }
        )
        return parseDraftsJson(extractJsonObject(jsonStr))
    }

    suspend fun parseTransactionsFromReceipt(
        bitmap: Bitmap,
        hint: String = "",
        aiSettings: AiSettings = AiSettings()
    ): List<ParsedTransactionDraft> {
        val scaled = scaleBitmapDown(bitmap, maxDim = 1280)
        val todayIso = Formatters.formatIsoDate(System.currentTimeMillis())
        val textPrompt = buildString {
            append("Hôm nay là ngày: $todayIso. ")
            append("Hãy đọc ảnh hóa đơn/biên lai thanh toán này và trích xuất các giao dịch (tổng tiền hoặc từng nhóm mặt hàng chính hợp lý, tránh cộng trùng cả tổng lẫn từng món con). ")
            if (hint.isNotBlank()) append("Ghi chú thêm của người dùng: $hint")
        }
        val base64Jpeg by lazy { bitmapToBase64Jpeg(scaled) }

        val jsonStr = executeWithProviders(
            label = "ParseReceipt",
            settings = aiSettings,
            firebasePrimary = primaryParserModel,
            firebaseFallback = fallbackParserModel,
            firebaseBlock = { model ->
                val prompt = content {
                    image(scaled)
                    text(textPrompt)
                }
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            },
            geminiRestBlock = { modelName ->
                callGeminiRest(
                    apiKey = aiSettings.geminiApiKey,
                    modelName = modelName,
                    systemPrompt = parseSystemText() + parseJsonInstructionSuffix(),
                    userText = textPrompt,
                    imageBase64Jpeg = base64Jpeg,
                    jsonMode = true
                )
            },
            backupBlock = {
                val contentArr = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", textPrompt))
                    .put(
                        JSONObject()
                            .put("type", "image_url")
                            .put(
                                "image_url",
                                JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg")
                            )
                    )
                callOpenAiCompatibleChat(
                    settings = aiSettings,
                    systemPrompt = parseSystemText() + parseJsonInstructionSuffix(),
                    messages = listOf(JSONObject().put("role", "user").put("content", contentArr)),
                    jsonMode = true
                )
            }
        )
        return parseDraftsJson(extractJsonObject(jsonStr))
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

    suspend fun generateHealthCheck(
        contextSummary: String,
        aiSettings: AiSettings = AiSettings()
    ): AiHealthReport {
        val prompt = """
            Dưới đây là tóm tắt tài chính cá nhân hiện tại của người dùng:
            $contextSummary

            Hãy tạo báo cáo AI Health Check đánh giá sức khỏe tài chính, phát hiện biến động chi tiêu bất thường so với tháng trước hoặc ngân sách, và đưa ra lời khuyên hành động thực tế.
        """.trimIndent()

        val jsonStr = executeWithProviders(
            label = "HealthCheck",
            settings = aiSettings,
            firebasePrimary = primaryHealthModel,
            firebaseFallback = fallbackHealthModel,
            firebaseBlock = { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            },
            geminiRestBlock = { modelName ->
                callGeminiRest(
                    apiKey = aiSettings.geminiApiKey,
                    modelName = modelName,
                    systemPrompt = healthSystemText() + healthJsonInstructionSuffix(),
                    userText = prompt,
                    jsonMode = true
                )
            },
            backupBlock = {
                callOpenAiCompatibleChat(
                    settings = aiSettings,
                    systemPrompt = healthSystemText() + healthJsonInstructionSuffix(),
                    messages = listOf(JSONObject().put("role", "user").put("content", prompt)),
                    jsonMode = true
                )
            }
        )
        val cleaned = extractJsonObject(jsonStr)
        if (cleaned.isBlank()) throw IllegalStateException("AI trả về báo cáo trống.")
        val root = JSONObject(cleaned)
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
        aiSettings: AiSettings = AiSettings(),
        onPartialUpdate: (String) -> Unit
    ): String {
        val recentHistoryEntities = historyMessages.takeLast(12)
        val enrichedPrompt = """
            [DỮ LIỆU TÀI CHÍNH THỰC TẾ CỦA NGƯỜI DÙNG]
            $financialContext

            [CÂU HỎI CỦA NGƯỜI DÙNG]
            $userMessage
        """.trimIndent()

        return executeWithProviders(
            label = "CoachChat",
            settings = aiSettings,
            firebasePrimary = primaryCoachModel,
            firebaseFallback = fallbackCoachModel,
            firebaseBlock = { model ->
                val recentHistory: List<Content> = recentHistoryEntities.map { msg ->
                    content(role = if (msg.role == "user") "user" else "model") {
                        text(msg.text)
                    }
                }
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
            },
            geminiRestBlock = { modelName ->
                val contents = recentHistoryEntities.map { msg ->
                    JSONObject()
                        .put("role", if (msg.role == "user") "user" else "model")
                        .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                } + JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", enrichedPrompt)))

                val text = callGeminiRestContents(
                    apiKey = aiSettings.geminiApiKey,
                    modelName = modelName,
                    systemPrompt = coachSystemText(),
                    contents = contents,
                    jsonMode = false
                )
                onPartialUpdate(text)
                text
            },
            backupBlock = {
                val messages = recentHistoryEntities.map { msg ->
                    JSONObject()
                        .put("role", if (msg.role == "user") "user" else "assistant")
                        .put("content", msg.text)
                } + JSONObject().put("role", "user").put("content", enrichedPrompt)

                callOpenAiCompatibleChat(
                    settings = aiSettings,
                    systemPrompt = coachSystemText(),
                    messages = messages,
                    jsonMode = false,
                    onPartialUpdate = onPartialUpdate
                )
            }
        )
    }

    private suspend fun callGeminiRest(
        apiKey: String,
        modelName: String,
        systemPrompt: String,
        userText: String,
        imageBase64Jpeg: String? = null,
        jsonMode: Boolean
    ): String {
        val parts = JSONArray().put(JSONObject().put("text", userText))
        if (!imageBase64Jpeg.isNullOrBlank()) {
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", imageBase64Jpeg)
                )
            )
        }
        val contents = listOf(JSONObject().put("role", "user").put("parts", parts))
        return callGeminiRestContents(apiKey, modelName, systemPrompt, contents, jsonMode)
    }

    private suspend fun callGeminiRestContents(
        apiKey: String,
        modelName: String,
        systemPrompt: String,
        contents: List<JSONObject>,
        jsonMode: Boolean
    ): String = withContext(Dispatchers.IO) {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/${modelName.trim()}:generateContent?key=${apiKey.trim()}"
        val genConfig = JSONObject().apply {
            if (jsonMode) put("responseMimeType", "application/json")
        }
        val body = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", JSONArray(contents))
            put("generationConfig", genConfig)
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = HTTP_CONNECT_TIMEOUT_MS
            readTimeout = HTTP_READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw HttpStatusException(code, extractErrorMessage(responseText))
            }
            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates")
                ?: throw IllegalStateException("Gemini trả về không có candidates.")
            val parts = candidates.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw IllegalStateException("Gemini trả về nội dung trống.")
            val result = StringBuilder()
            for (i in 0 until parts.length()) {
                val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                result.append(partText)
            }
            result.toString()
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun callOpenAiCompatibleChat(
        settings: AiSettings,
        systemPrompt: String,
        messages: List<JSONObject>,
        jsonMode: Boolean,
        onPartialUpdate: ((String) -> Unit)? = null
    ): String = withContext(Dispatchers.IO) {
        val base = settings.backupBaseUrl.trim().trimEnd('/')
        val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

        val allMessages = JSONArray()
        allMessages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        messages.forEach { allMessages.put(it) }

        val wantsStream = onPartialUpdate != null && !jsonMode
        val body = JSONObject().apply {
            put("model", settings.backupModel.trim())
            put("messages", allMessages)
            put("stream", wantsStream)
            if (jsonMode) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = HTTP_CONNECT_TIMEOUT_MS
            readTimeout = HTTP_READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Authorization", "Bearer ${settings.backupApiKey.trim()}")
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errText = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                throw HttpStatusException(code, extractErrorMessage(errText))
            }

            if (wantsStream && conn.contentType.orEmpty().contains("text/event-stream", ignoreCase = true)) {
                val accumulated = StringBuilder()
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val payload = line.removePrefix("data:").trim()
                        if (payload == "[DONE]" || payload.isEmpty()) continue
                        val chunk = JSONObject(payload)
                        val delta = chunk.optJSONArray("choices")
                            ?.optJSONObject(0)
                            ?.optJSONObject("delta")
                            ?.optString("content")
                            .orEmpty()
                        if (delta.isNotEmpty()) {
                            accumulated.append(delta)
                            onPartialUpdate?.invoke(accumulated.toString())
                        }
                    }
                }
                accumulated.toString()
            } else {
                val responseText = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(responseText)
                val text = root.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                if (onPartialUpdate != null && text.isNotEmpty()) {
                    onPartialUpdate(text)
                }
                text
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun extractErrorMessage(raw: String): String {
        if (raw.isBlank()) return "Không có chi tiết lỗi."
        return try {
            val root = JSONObject(raw)
            root.optJSONObject("error")?.optString("message").orEmpty()
                .ifBlank { root.optString("message", raw.take(200)) }
        } catch (_: Exception) {
            raw.take(200)
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val unfenced = trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = unfenced.indexOf('{')
        val end = unfenced.lastIndexOf('}')
        return if (start in 0..end) unfenced.substring(start, end + 1) else unfenced
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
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
