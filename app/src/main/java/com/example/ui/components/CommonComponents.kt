package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.AiHealthReport
import com.example.data.model.AiProviderPriority
import com.example.data.model.AiSettings
import com.example.data.model.AiTaskState
import com.example.data.model.FinanceCategory
import com.example.data.model.PaymentMethod
import com.example.ui.theme.FinanceTheme
import com.example.util.Formatters

@Composable
fun FintechCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val borderColor = FinanceTheme.colors.cardBorder
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onClick)
                else Modifier
            ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun TransactionRowItem(
    transaction: TransactionEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = FinanceTheme.colors
    val category = FinanceCategory.fromDisplayName(transaction.category)
    val payment = PaymentMethod.fromDisplayName(transaction.paymentMethod)
    val isIncome = transaction.type == "INCOME"

    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPressScale(interactionSource, pressedScale = 0.985f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(category.color.copy(alpha = if (financeColors.isDark) 0.2f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = category.displayName,
                tint = category.color,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.note.ifBlank { category.displayName },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = financeColors.subtleText,
                    maxLines = 1
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = financeColors.subtleText
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = payment.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatVnd(transaction.amount, showSign = true, isIncome = isIncome),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isIncome) financeColors.income else financeColors.expense,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = Formatters.formatRelativeDate(transaction.dateMillis),
                style = MaterialTheme.typography.labelSmall,
                color = financeColors.subtleText
            )
        }
    }
}

@Composable
fun MetricMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    FintechCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = FinanceTheme.colors.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AiHealthCheckCard(
    state: AiTaskState<AiHealthReport>,
    onAnalyzeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = FinanceTheme.colors
    val gradient = Brush.linearGradient(
        colors = listOf(financeColors.aiAccent, financeColors.aiAccentSecondary)
    )

    val isLoading = state is AiTaskState.Loading
    val infiniteTransition = rememberInfiniteTransition(label = "ai_refresh")
    val refreshRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ai_refresh_rot"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.aiAccent.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Gradient AI header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gradient)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Health Check",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Health Check",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Phân tích & cảnh báo bất thường bằng Gemini",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                IconButton(
                    onClick = onAnalyzeClick,
                    enabled = state !is AiTaskState.Loading,
                    modifier = Modifier.testTag("ai_health_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Làm mới phân tích AI",
                        tint = Color.White,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(if (isLoading) refreshRotation else 0f)
                    )
                }
            }

            Box(modifier = Modifier.padding(16.dp)) {
                when (state) {
                    is AiTaskState.Idle -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Kiểm tra sức khỏe tài chính tháng này, phát hiện khoản chi tăng đột biến và nhận gợi ý tiết kiệm cá nhân hóa từ AI.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FintechGradientButton(
                                text = "Phân tích ngay bằng AI",
                                icon = Icons.Rounded.AutoAwesome,
                                gradientColors = listOf(financeColors.aiAccent, financeColors.aiAccentSecondary),
                                height = 46.dp,
                                cornerRadius = 14.dp,
                                onClick = onAnalyzeClick,
                                modifier = Modifier.testTag("ai_health_analyze_button")
                            )
                        }
                    }

                    is AiTaskState.Loading -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TypingDotsIndicator(dotColor = financeColors.aiAccent, dotSize = 7.dp)
                                Text(
                                    text = "Gemini đang phân tích thói quen chi tiêu...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = financeColors.aiAccent,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .shimmerEffect()
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.42f)
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .shimmerEffect()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.88f)
                                            .height(16.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .shimmerEffect()
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .shimmerEffect()
                            )
                        }
                    }

                    is AiTaskState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = financeColors.expense
                            )
                            OutlinedButton(
                                onClick = onAnalyzeClick,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Thử lại")
                            }
                        }
                    }

                    is AiTaskState.Success -> {
                        val report = state.data
                        val scoreColor = when {
                            report.score >= 80 -> financeColors.income
                            report.score >= 55 -> financeColors.warning
                            else -> financeColors.expense
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(scoreColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${report.score}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = scoreColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = report.statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = scoreColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = report.headline,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (report.summary.isNotBlank()) {
                                Text(
                                    text = report.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (report.anomalies.isNotEmpty()) {
                                HorizontalDivider(color = financeColors.cardBorder)
                                report.anomalies.forEach { anomaly ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = "Cảnh báo",
                                            tint = financeColors.warning,
                                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                        )
                                        Text(
                                            text = anomaly,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (report.tips.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = financeColors.aiContainer
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Gợi ý tối ưu",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = financeColors.aiAccent
                                        )
                                        report.tips.forEach { tip ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lightbulb,
                                                    contentDescription = null,
                                                    tint = financeColors.aiAccent,
                                                    modifier = Modifier.size(15.dp).padding(top = 2.dp)
                                                )
                                                Text(
                                                    text = tip,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    isDarkMode: Boolean,
    aiSettings: AiSettings,
    isNotifListenerEnabled: Boolean = false,
    onOpenNotifListenerSettings: () -> Unit = {},
    onToggleDarkMode: () -> Unit,
    onSaveAiSettings: (AiSettings) -> Unit,
    onExportCsv: () -> Unit,
    onBackupJson: () -> Unit = {},
    onRestoreJson: () -> Unit = {},
    onResetDemoData: () -> Unit,
    onClearAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    var showAiSettings by remember { mutableStateOf(false) }

    if (showAiSettings) {
        AiSettingsDialog(
            initialSettings = aiSettings,
            onSave = { updated ->
                onSaveAiSettings(updated)
                showAiSettings = false
            },
            onDismiss = { showAiSettings = false }
        )
        return
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Xóa toàn bộ dữ liệu?") },
            text = { Text("Mọi giao dịch, ngân sách, mục tiêu tiết kiệm và lịch sử trò chuyện AI sẽ bị xóa khỏi thiết bị.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearAllData()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FinanceTheme.colors.expense)
                ) { Text("Xóa tất cả") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Hủy") }
            }
        )
        return
    }

    val aiStatusText = when {
        aiSettings.priority == AiProviderPriority.BACKUP_FIRST && aiSettings.hasBackupProvider ->
            "Ưu tiên: ${aiSettings.backupModel}"
        aiSettings.hasGeminiApiKey && aiSettings.hasBackupProvider ->
            "Gemini REST + Backup (${aiSettings.backupModel})"
        aiSettings.hasGeminiApiKey ->
            "Gemini REST (${aiSettings.geminiModelChain.size} model fallback)"
        aiSettings.hasBackupProvider ->
            "Firebase AI + Backup (${aiSettings.backupModel})"
        else ->
            "Mặc định (Firebase AI Logic)"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cài đặt & Dữ liệu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = "Giao diện tối",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Chế độ tối (Dark Mode)", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { onToggleDarkMode() },
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }

                HorizontalDivider(color = FinanceTheme.colors.cardBorder)

                OutlinedButton(
                    onClick = { showAiSettings = true },
                    modifier = Modifier.fillMaxWidth().testTag("settings_ai_config_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FinanceTheme.colors.aiAccent.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FinanceTheme.colors.aiAccent)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cấu hình AI & API dự phòng", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = aiStatusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = FinanceTheme.colors.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        onOpenNotifListenerSettings()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_notif_listener_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (isNotifListenerEnabled) FinanceTheme.colors.income else FinanceTheme.colors.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tự đọc thông báo ngân hàng", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = if (isNotifListenerEnabled) "Đã bật • Tự bắt biến động số dư" else "Chưa bật • Nhấn để cấp quyền",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isNotifListenerEnabled) FinanceTheme.colors.income else FinanceTheme.colors.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onBackupJson()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).testTag("settings_backup_json_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sao lưu JSON", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onRestoreJson()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).testTag("settings_restore_json_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Khôi phục", maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = {
                        onExportCsv()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_export_csv_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Xuất giao dịch ra CSV")
                }

                OutlinedButton(
                    onClick = {
                        onResetDemoData()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_reset_demo_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Khôi phục dữ liệu mẫu")
                }

                OutlinedButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.fillMaxWidth().testTag("settings_clear_all_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FinanceTheme.colors.expense),
                    border = BorderStroke(1.dp, FinanceTheme.colors.expense.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Xóa toàn bộ dữ liệu")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
private fun AiSettingsDialog(
    initialSettings: AiSettings,
    onSave: (AiSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var geminiApiKey by remember { mutableStateOf(initialSettings.geminiApiKey) }
    var geminiModelsCsv by remember { mutableStateOf(initialSettings.geminiModelsCsv) }
    var backupBaseUrl by remember { mutableStateOf(initialSettings.backupBaseUrl) }
    var backupApiKey by remember { mutableStateOf(initialSettings.backupApiKey) }
    var backupModel by remember { mutableStateOf(initialSettings.backupModel) }
    var priority by remember { mutableStateOf(initialSettings.priority) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showBackupKey by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cấu hình AI & Fallback") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Chế độ ưu tiên",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiProviderPriority.entries.forEach { mode ->
                        FilterChip(
                            selected = priority == mode,
                            onClick = { priority = mode },
                            label = {
                                Text(
                                    text = mode.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = FinanceTheme.colors.cardBorder)

                Text(
                    text = "1. Gemini (Tự retry & đổi model)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = geminiApiKey,
                    onValueChange = { geminiApiKey = it },
                    label = { Text("Gemini API Key (tùy chọn)") },
                    placeholder = { Text("AIza... (để trống = dùng Firebase AI)") },
                    singleLine = true,
                    visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Hiện/ẩn key"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = geminiModelsCsv,
                    onValueChange = { geminiModelsCsv = it },
                    label = { Text("Chuỗi model fallback (cách dấu phẩy)") },
                    placeholder = { Text(AiSettings.DEFAULT_GEMINI_MODELS_CSV) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = FinanceTheme.colors.cardBorder)

                Text(
                    text = "2. API dự phòng (OpenAI-compatible)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = backupBaseUrl.contains("groq", ignoreCase = true),
                        onClick = {
                            backupBaseUrl = AiSettings.GROQ_BASE_URL
                            backupModel = AiSettings.GROQ_DEFAULT_MODEL
                        },
                        label = { Text("Groq") }
                    )
                    FilterChip(
                        selected = backupBaseUrl.contains("openrouter", ignoreCase = true),
                        onClick = {
                            backupBaseUrl = AiSettings.OPENROUTER_BASE_URL
                            backupModel = AiSettings.OPENROUTER_DEFAULT_MODEL
                        },
                        label = { Text("OpenRouter") }
                    )
                }
                OutlinedTextField(
                    value = backupBaseUrl,
                    onValueChange = { backupBaseUrl = it },
                    label = { Text("Base URL") },
                    placeholder = { Text(AiSettings.GROQ_BASE_URL) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = backupApiKey,
                    onValueChange = { backupApiKey = it },
                    label = { Text("API Key dự phòng") },
                    placeholder = { Text("gsk_... hoặc sk-or-...") },
                    singleLine = true,
                    visualTransformation = if (showBackupKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showBackupKey = !showBackupKey }) {
                            Icon(
                                imageVector = if (showBackupKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Hiện/ẩn key"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = backupModel,
                    onValueChange = { backupModel = it },
                    label = { Text("Model dự phòng") },
                    placeholder = { Text(AiSettings.GROQ_DEFAULT_MODEL) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AiSettings(
                            geminiApiKey = geminiApiKey.trim(),
                            geminiModelsCsv = geminiModelsCsv.trim().ifEmpty { AiSettings.DEFAULT_GEMINI_MODELS_CSV },
                            backupBaseUrl = backupBaseUrl.trim(),
                            backupApiKey = backupApiKey.trim(),
                            backupModel = backupModel.trim(),
                            priority = priority
                        )
                    )
                },
                modifier = Modifier.testTag("ai_settings_save_button")
            ) { Text("Lưu cấu hình") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}
