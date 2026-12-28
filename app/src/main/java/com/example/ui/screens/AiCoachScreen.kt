package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.model.FinanceCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.ui.components.FintechTintedButton
import com.example.ui.components.bouncyPressScale
import com.example.ui.theme.FinanceTheme
import com.example.util.Formatters
import org.json.JSONObject

private val quickCoachPrompts = listOf(
    "Tháng này tôi có thể tiết kiệm thêm bao nhiêu?",
    "Tôi có đủ ngân sách để mua điện thoại 15 triệu vào tháng tới không?",
    "Lập kế hoạch ngân sách 50/30/20 dựa trên thu nhập của tôi",
    "Phân tích các khoản chi lớn nhất và cách cắt giảm"
)

@Composable
fun AiCoachScreen(
    messages: List<ChatMessageEntity>,
    streamingReply: String?,
    isSending: Boolean,
    errorMessage: String?,
    onSendMessage: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
    aiProviderLabel: String = "Firebase AI",
    onQuickAddTransaction: (
        amount: Long,
        type: TransactionType,
        category: FinanceCategory,
        paymentMethod: PaymentMethod,
        note: String
    ) -> Unit = { _, _, _, _, _ -> }
) {
    val financeColors = FinanceTheme.colors
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val previewAvatar = if (LocalInspectionMode.current) painterResource(R.drawable.img_ai_coach_avatar) else null

    LaunchedEffect(messages.size, streamingReply) {
        val totalItems = messages.size + (if (streamingReply != null) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // AI Coach Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = R.drawable.img_ai_coach_avatar,
                    contentDescription = "Avatar Trợ lý Tài chính AI",
                    placeholder = previewAvatar,
                    error = previewAvatar,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Trợ lý Tài chính AI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = financeColors.aiAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "$aiProviderLabel • Dữ liệu giao dịch & ngân sách thực tế",
                        style = MaterialTheme.typography.labelSmall,
                        color = financeColors.subtleText,
                        maxLines = 1
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("ai_clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Xóa lịch sử trò chuyện",
                            tint = financeColors.subtleText
                        )
                    }
                }
            }
        }

        // Chat Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && streamingReply == null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = R.drawable.img_ai_coach_avatar,
                            contentDescription = null,
                            placeholder = previewAvatar,
                            error = previewAvatar,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Xin chào! Tôi có thể giúp gì?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Hỏi tôi về thói quen chi tiêu, kế hoạch tiết kiệm hoặc khả năng mua sắm lớn dựa trên số liệu thực tế của bạn.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = financeColors.subtleText,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            quickCoachPrompts.forEach { prompt ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isSending) { onSendMessage(prompt) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, financeColors.aiAccent.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = financeColors.aiAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        text = msg.text,
                        isUser = msg.role == "user",
                        onQuickAddTransaction = onQuickAddTransaction
                    )
                }

                if (streamingReply != null) {
                    item(key = "streaming_reply") {
                        if (streamingReply.isBlank()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = financeColors.aiContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = financeColors.aiAccent
                                    )
                                    Text(
                                        text = "Đang phân tích số liệu của bạn...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = financeColors.aiAccent
                                    )
                                }
                            }
                        } else {
                            ChatBubble(
                                text = streamingReply,
                                isUser = false
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                item(key = "chat_error") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = financeColors.expenseContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = financeColors.expense,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Message Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, financeColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Hỏi trợ lý tài chính AI...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                val canSend = inputText.isNotBlank() && !isSending
                val sendInteraction = remember { MutableInteractionSource() }
                val sendBgStart by animateColorAsState(
                    targetValue = if (canSend) financeColors.aiAccent else MaterialTheme.colorScheme.surfaceVariant,
                    animationSpec = tween(200),
                    label = "send_bg_start"
                )
                val sendBgEnd by animateColorAsState(
                    targetValue = if (canSend) financeColors.aiAccentSecondary else MaterialTheme.colorScheme.surfaceVariant,
                    animationSpec = tween(200),
                    label = "send_bg_end"
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .bouncyPressScale(sendInteraction, pressedScale = 0.9f)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(sendBgStart, sendBgEnd)))
                        .clickable(
                            interactionSource = sendInteraction,
                            indication = null,
                            enabled = canSend,
                            onClick = {
                                val toSend = inputText.trim()
                                if (toSend.isNotEmpty()) {
                                    inputText = ""
                                    onSendMessage(toSend)
                                }
                            }
                        )
                        .testTag("ai_chat_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Gửi câu hỏi",
                        tint = if (canSend) Color.White else financeColors.subtleText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    text: String,
    isUser: Boolean,
    onQuickAddTransaction: (
        amount: Long,
        type: TransactionType,
        category: FinanceCategory,
        paymentMethod: PaymentMethod,
        note: String
    ) -> Unit = { _, _, _, _, _ -> }
) {
    val financeColors = FinanceTheme.colors
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var actionSaved by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    val (cleanText, suggestedTx) = remember(text, isUser) {
        if (isUser) text to null
        else extractCoachTxAction(text)
    }

    val renderedText = remember(cleanText, isUser, financeColors.isDark) {
        if (isUser) AnnotatedString(cleanText)
        else parseBasicMarkdown(
            raw = cleanText,
            codeBg = financeColors.aiContainer,
            headingColor = financeColors.aiAccent
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isUser) 18.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 18.dp
                ),
                color = if (isUser) financeColors.aiAccent else MaterialTheme.colorScheme.surface,
                border = if (isUser) null else BorderStroke(1.dp, financeColors.cardBorder),
                modifier = Modifier.widthIn(max = 316.dp)
            ) {
                Text(
                    text = renderedText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            if (suggestedTx != null && !isUser) {
                val isIncome = suggestedTx.type == TransactionType.INCOME
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isIncome) financeColors.incomeContainer else financeColors.expenseContainer,
                    border = BorderStroke(1.dp, (if (isIncome) financeColors.income else financeColors.expense).copy(alpha = 0.25f)),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .widthIn(max = 300.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = suggestedTx.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "${suggestedTx.category.displayName} • ${Formatters.formatVnd(suggestedTx.amount, showSign = true, isIncome = isIncome)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isIncome) financeColors.income else financeColors.expense
                            )
                        }
                        FintechTintedButton(
                            text = if (actionSaved) "Đã lưu" else "Lưu",
                            icon = if (actionSaved) Icons.Rounded.Check else null,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = if (isIncome) financeColors.income else financeColors.expense,
                            enabled = !actionSaved,
                            cornerRadius = 10.dp,
                            onClick = {
                                actionSaved = true
                                onQuickAddTransaction(
                                    suggestedTx.amount,
                                    suggestedTx.type,
                                    suggestedTx.category,
                                    suggestedTx.paymentMethod,
                                    suggestedTx.title
                                )
                            }
                        )
                    }
                }
            }
            if (!isUser && cleanText.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .padding(start = 6.dp, top = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            clipboardManager.setText(AnnotatedString(cleanText))
                            copied = true
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Sao chép",
                        tint = if (copied) financeColors.income else financeColors.subtleText,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (copied) "Đã chép" else "Sao chép",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (copied) financeColors.income else financeColors.subtleText
                    )
                }
            }
        }
    }
}

private data class CoachSuggestedTx(
    val title: String,
    val amount: Long,
    val type: TransactionType,
    val category: FinanceCategory,
    val paymentMethod: PaymentMethod
)

private val CREATE_TX_MARKER_REGEX = Regex("""\[\[CREATE_TX:(\{.*?\})\]\]""", RegexOption.DOT_MATCHES_ALL)

private fun extractCoachTxAction(raw: String): Pair<String, CoachSuggestedTx?> {
    val match = CREATE_TX_MARKER_REGEX.find(raw) ?: return raw to null
    val cleaned = raw.removeRange(match.range).trim()
    val suggestion = runCatching {
        val obj = JSONObject(match.groupValues[1])
        val amount = obj.optLong("amount", 0L)
        if (amount <= 0L) return@runCatching null
        CoachSuggestedTx(
            title = obj.optString("title", "Giao dịch").ifBlank { "Giao dịch" },
            amount = amount,
            type = TransactionType.fromKey(obj.optString("type", "EXPENSE")),
            category = FinanceCategory.fromDisplayName(obj.optString("category", "Khác")),
            paymentMethod = PaymentMethod.fromDisplayName(obj.optString("paymentMethod", "Tiền mặt"))
        )
    }.getOrNull()
    return cleaned to suggestion
}

private fun parseBasicMarkdown(
    raw: String,
    codeBg: Color,
    headingColor: Color
): AnnotatedString = buildAnnotatedString {
    val lines = raw.replace("\r\n", "\n").split("\n")
    lines.forEachIndexed { lineIndex, originalLine ->
        val trimmed = originalLine.trimStart()
        val isHeading = trimmed.startsWith("#")
        val contentLine = when {
            trimmed.startsWith("### ") -> trimmed.removePrefix("### ")
            trimmed.startsWith("## ") -> trimmed.removePrefix("## ")
            trimmed.startsWith("# ") -> trimmed.removePrefix("# ")
            trimmed.startsWith("- ") -> "• " + trimmed.removePrefix("- ")
            trimmed.startsWith("* ") -> "• " + trimmed.removePrefix("* ")
            else -> originalLine
        }

        if (isHeading && (trimmed.startsWith("# ") || trimmed.startsWith("## ") || trimmed.startsWith("### "))) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = headingColor)) {
                appendInlineMarkdown(contentLine, codeBg)
            }
        } else {
            appendInlineMarkdown(contentLine, codeBg)
        }

        if (lineIndex < lines.lastIndex) append("\n")
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(line: String, codeBg: Color) {
    var i = 0
    while (i < line.length) {
        when {
            line.startsWith("**", i) -> {
                val end = line.indexOf("**", i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(line.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            line[i] == '`' -> {
                val end = line.indexOf('`', i + 1)
                if (end != -1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) {
                        append(line.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('`')
                    i += 1
                }
            }
            line[i] == '*' && (i + 1 < line.length && line[i + 1] != ' ') -> {
                val end = line.indexOf('*', i + 1)
                if (end != -1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(line.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('*')
                    i += 1
                }
            }
            else -> {
                append(line[i])
                i += 1
            }
        }
    }
}
