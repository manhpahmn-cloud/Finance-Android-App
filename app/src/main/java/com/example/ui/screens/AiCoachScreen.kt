package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.model.FinanceCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.ui.components.FintechTintedButton
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.StaggeredFadeSlideIn
import com.example.ui.components.TypingDotsIndicator
import com.example.ui.components.bouncyPressScale
import com.example.ui.theme.FinanceTheme
import com.example.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

private data class CoachPromptSuggestion(
    val shortLabel: String,
    val fullPrompt: String,
    val icon: ImageVector,
    val accent: Color
)

private val quickCoachSuggestions = listOf(
    CoachPromptSuggestion(
        shortLabel = "Tiết kiệm thêm",
        fullPrompt = "Tháng này tôi có thể tiết kiệm thêm bao nhiêu?",
        icon = Icons.Rounded.Savings,
        accent = Color(0xFF10B981)
    ),
    CoachPromptSuggestion(
        shortLabel = "Mua sắm lớn",
        fullPrompt = "Tôi có đủ ngân sách để mua điện thoại 15 triệu vào tháng tới không?",
        icon = Icons.Rounded.ShoppingBag,
        accent = Color(0xFF6366F1)
    ),
    CoachPromptSuggestion(
        shortLabel = "Quy tắc 50/30/20",
        fullPrompt = "Lập kế hoạch ngân sách 50/30/20 dựa trên thu nhập của tôi",
        icon = Icons.Rounded.PieChart,
        accent = Color(0xFF8B5CF6)
    ),
    CoachPromptSuggestion(
        shortLabel = "Cắt giảm chi",
        fullPrompt = "Phân tích các khoản chi lớn nhất và cách cắt giảm",
        icon = Icons.Rounded.TrendingDown,
        accent = Color(0xFFF59E0B)
    )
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
    val coroutineScope = rememberCoroutineScope()
    val previewAvatar = if (LocalInspectionMode.current) painterResource(R.drawable.img_ai_coach_avatar) else null

    val showScrollToBottom by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 4 && lastVisible < total - 2
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        val totalItems = messages.size + (if (streamingReply != null) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        financeColors.aiContainer.copy(alpha = if (financeColors.isDark) 0.16f else 0.28f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        // Polished AI Coach Header with online breathing dot
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, financeColors.cardBorder.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    AsyncImage(
                        model = R.drawable.img_ai_coach_avatar,
                        contentDescription = "Avatar Trợ lý Tài chính AI",
                        placeholder = previewAvatar,
                        error = previewAvatar,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(financeColors.aiContainer)
                    )
                    PulsingStatusDot(
                        color = Color(0xFF10B981),
                        size = 8.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Trợ lý Tài chính AI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = financeColors.aiAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = financeColors.aiContainer
                        ) {
                            Text(
                                text = aiProviderLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = financeColors.aiAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "Sẵn sàng tư vấn",
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.subtleText,
                            maxLines = 1
                        )
                    }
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

        // Chat Feed + floating scroll-to-bottom button
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (messages.isEmpty() && streamingReply == null) {
                    item {
                        EmptyCoachWelcome(
                            previewAvatar = previewAvatar,
                            isSending = isSending,
                            onSendMessage = onSendMessage
                        )
                    }
                } else {
                    itemsIndexed(messages, key = { _, item -> item.id }) { _, msg ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(tween(220)) +
                                slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) { it / 4 }
                        ) {
                            ChatBubble(
                                text = msg.text,
                                isUser = msg.role == "user",
                                previewAvatar = previewAvatar,
                                onQuickAddTransaction = onQuickAddTransaction
                            )
                        }
                    }

                    if (streamingReply != null) {
                        item(key = "streaming_reply") {
                            if (streamingReply.isBlank()) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MiniAiAvatar(previewAvatar = previewAvatar)
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 20.dp,
                                            topEnd = 20.dp,
                                            bottomStart = 6.dp,
                                            bottomEnd = 20.dp
                                        ),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, financeColors.aiAccent.copy(alpha = 0.25f)),
                                        shadowElevation = 2.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            TypingDotsIndicator(dotColor = financeColors.aiAccent)
                                            Text(
                                                text = "Đang phân tích...",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = financeColors.subtleText
                                            )
                                        }
                                    }
                                }
                            } else {
                                ChatBubble(
                                    text = streamingReply,
                                    isUser = false,
                                    previewAvatar = previewAvatar,
                                    isStreaming = true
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
                            border = BorderStroke(1.dp, financeColors.expense.copy(alpha = 0.25f)),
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

            // Floating scroll-to-bottom pill
            AnimatedVisibility(
                visible = showScrollToBottom,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, financeColors.cardBorder),
                    modifier = Modifier.clickable {
                        coroutineScope.launch {
                            val total = messages.size + (if (streamingReply != null) 1 else 0)
                            if (total > 0) listState.animateScrollToItem(total - 1)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Cuộn xuống dưới",
                        tint = financeColors.aiAccent,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
            }
        }

        // Bottom Composer Area with Quick Suggestion Strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, financeColors.cardBorder.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (messages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickCoachSuggestions.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = item.accent.copy(alpha = if (financeColors.isDark) 0.16f else 0.10f),
                                border = BorderStroke(1.dp, item.accent.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(enabled = !isSending) { onSendMessage(item.fullPrompt) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = item.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = item.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = "Hỏi chi tiêu hoặc nhắn 'ăn phở 55k'...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(26.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = financeColors.aiAccent,
                            unfocusedBorderColor = financeColors.cardBorder,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input")
                    )

                    val canSend = inputText.isNotBlank() && !isSending
                    val sendInteraction = remember { MutableInteractionSource() }
                    val sendBgStart by animateColorAsState(
                        targetValue = if (canSend) financeColors.aiAccent else MaterialTheme.colorScheme.surfaceVariant,
                        animationSpec = tween(220),
                        label = "send_bg_start"
                    )
                    val sendBgEnd by animateColorAsState(
                        targetValue = if (canSend) financeColors.aiAccentSecondary else MaterialTheme.colorScheme.surfaceVariant,
                        animationSpec = tween(220),
                        label = "send_bg_end"
                    )
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .bouncyPressScale(sendInteraction, pressedScale = 0.88f)
                            .shadow(
                                elevation = if (canSend) 8.dp else 0.dp,
                                shape = CircleShape,
                                ambientColor = financeColors.aiAccent.copy(alpha = 0.4f),
                                spotColor = financeColors.aiAccentSecondary.copy(alpha = 0.4f)
                            )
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
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCoachWelcome(
    previewAvatar: androidx.compose.ui.graphics.painter.Painter?,
    isSending: Boolean,
    onSendMessage: (String) -> Unit
) {
    val financeColors = FinanceTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_glow")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StaggeredFadeSlideIn(delayMillis = 0) {
            Box(
                modifier = Modifier.size(112.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .scale(glowScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    financeColors.aiAccent.copy(alpha = 0.34f),
                                    financeColors.aiAccentSecondary.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                AsyncImage(
                    model = R.drawable.img_ai_coach_avatar,
                    contentDescription = null,
                    placeholder = previewAvatar,
                    error = previewAvatar,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(80.dp)
                        .shadow(10.dp, RoundedCornerShape(26.dp), ambientColor = financeColors.aiAccent.copy(alpha = 0.3f))
                        .clip(RoundedCornerShape(26.dp))
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        StaggeredFadeSlideIn(delayMillis = 70) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Xin chào! Tôi có thể giúp gì?",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Hỏi về chi tiêu, lập kế hoạch tiết kiệm, hoặc nhắn trực tiếp \"vừa đổ xăng 80k\" để tôi lưu giúp bạn.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = financeColors.subtleText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            quickCoachSuggestions.forEachIndexed { idx, item ->
                StaggeredFadeSlideIn(delayMillis = 120 + idx * 60) {
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyPressScale(interaction, pressedScale = 0.97f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                enabled = !isSending
                            ) { onSendMessage(item.fullPrompt) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, item.accent.copy(alpha = 0.24f)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(item.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = item.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = item.fullPrompt,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAiAvatar(previewAvatar: androidx.compose.ui.graphics.painter.Painter?) {
    AsyncImage(
        model = R.drawable.img_ai_coach_avatar,
        contentDescription = null,
        placeholder = previewAvatar,
        error = previewAvatar,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(FinanceTheme.colors.aiContainer)
    )
}

@Composable
private fun ChatBubble(
    text: String,
    isUser: Boolean,
    previewAvatar: androidx.compose.ui.graphics.painter.Painter? = null,
    isStreaming: Boolean = false,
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
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isUser) {
            MiniAiAvatar(previewAvatar = previewAvatar)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
            val bubbleShape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            )

            if (isUser) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 290.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = bubbleShape,
                            ambientColor = financeColors.aiAccent.copy(alpha = 0.25f),
                            spotColor = financeColors.aiAccentSecondary.copy(alpha = 0.25f)
                        )
                        .clip(bubbleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(financeColors.aiAccent, financeColors.aiAccentSecondary)
                            )
                        )
                        .padding(horizontal = 15.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = renderedText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            } else {
                Surface(
                    shape = bubbleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isStreaming) financeColors.aiAccent.copy(alpha = 0.45f)
                        else financeColors.cardBorder
                    ),
                    shadowElevation = 1.dp,
                    modifier = Modifier.widthIn(max = 292.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)) {
                        Text(
                            text = renderedText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isStreaming) {
                            Spacer(modifier = Modifier.height(6.dp))
                            TypingDotsIndicator(dotColor = financeColors.aiAccent, dotSize = 5.dp)
                        }
                    }
                }
            }

            if (suggestedTx != null && !isUser && !isStreaming) {
                val isIncome = suggestedTx.type == TransactionType.INCOME
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isIncome) financeColors.incomeContainer else financeColors.expenseContainer,
                    border = BorderStroke(1.dp, (if (isIncome) financeColors.income else financeColors.expense).copy(alpha = 0.28f)),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .widthIn(max = 292.dp)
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

            if (!isUser && !isStreaming && cleanText.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .padding(start = 4.dp, top = 4.dp)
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
