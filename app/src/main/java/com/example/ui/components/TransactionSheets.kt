package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.TransactionEntity
import com.example.data.model.AiTaskState
import com.example.data.model.FinanceCategory
import com.example.data.model.ParsedTransactionDraft
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.ui.theme.FinanceTheme
import com.example.util.Formatters
import com.example.util.VndVisualTransformation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    editing: TransactionEntity?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long?,
        amount: Long,
        type: TransactionType,
        category: FinanceCategory,
        paymentMethod: PaymentMethod,
        note: String,
        dateMillis: Long
    ) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null
) {
    val financeColors = FinanceTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember {
        mutableStateOf(editing?.let { TransactionType.fromKey(it.type) } ?: TransactionType.EXPENSE)
    }
    var amountText by remember { mutableStateOf(editing?.amount?.toString() ?: "") }
    var selectedCategory by remember {
        mutableStateOf(
            editing?.let { FinanceCategory.fromDisplayName(it.category) }
                ?: FinanceCategory.FOOD
        )
    }
    var selectedPayment by remember {
        mutableStateOf(
            editing?.let { PaymentMethod.fromDisplayName(it.paymentMethod) }
                ?: PaymentMethod.E_WALLET
        )
    }
    var noteText by remember { mutableStateOf(editing?.note ?: "") }
    var dateMillis by remember { mutableLongStateOf(editing?.dateMillis ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val availableCategories = if (selectedType == TransactionType.INCOME) {
        FinanceCategory.incomeCategories
    } else {
        FinanceCategory.expenseCategories
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { dateMillis = it }
                    showDatePicker = false
                }) { Text("Chọn") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Hủy") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editing == null) "Thêm giao dịch mới" else "Sửa giao dịch",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (editing != null && onDelete != null) {
                    IconButton(
                        onClick = {
                            onDelete(editing)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Xóa giao dịch",
                            tint = financeColors.expense
                        )
                    }
                }
            }

            // Segmented Expense / Income Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransactionType.entries.forEach { type ->
                    val active = selectedType == type
                    val activeBg = if (type == TransactionType.INCOME) financeColors.income else financeColors.expense
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedType = type
                                val cats = if (type == TransactionType.INCOME) {
                                    FinanceCategory.incomeCategories
                                } else {
                                    FinanceCategory.expenseCategories
                                }
                                if (selectedCategory !in cats) selectedCategory = cats.first()
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) activeBg else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw -> amountText = raw.filter { it.isDigit() } },
                label = { Text("Số tiền (VND)") },
                placeholder = { Text("Ví dụ: 150000") },
                suffix = { Text("₫") },
                supportingText = {
                    val v = amountText.toLongOrNull() ?: 0L
                    if (v > 0L) Text(Formatters.formatVnd(v))
                },
                visualTransformation = VndVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
                shape = RoundedCornerShape(14.dp)
            )

            // Quick VND Amount Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(50_000L to "50k", 100_000L to "100k", 250_000L to "250k", 500_000L to "500k", 1_000_000L to "1tr").forEach { (amt, label) ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { amountText = amt.toString() },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category Selection
            Text("Danh mục", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableCategories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.displayName) },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (selectedCategory == cat) cat.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cat.color.copy(alpha = 0.16f)
                        )
                    )
                }
            }

            // Payment Method Selection
            Text("Phương thức thanh toán", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { pm ->
                    FilterChip(
                        selected = selectedPayment == pm,
                        onClick = { selectedPayment = pm },
                        label = { Text(pm.displayName) },
                        leadingIcon = {
                            Icon(pm.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }

            // Date & Note
            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ngày: ${Formatters.formatDate(dateMillis)}")
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Ghi chú") },
                placeholder = { Text("Ví dụ: Bún bò Huế trưa nay") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tx_note_input"),
                shape = RoundedCornerShape(14.dp)
            )

            val amountVal = amountText.toLongOrNull() ?: 0L
            val saveStartColor by animateColorAsState(
                targetValue = if (selectedType == TransactionType.INCOME) financeColors.income else financeColors.expense,
                animationSpec = tween(220),
                label = "save_btn_start"
            )
            val saveEndColor by animateColorAsState(
                targetValue = if (selectedType == TransactionType.INCOME) Color(0xFF059669) else Color(0xFFBE123C),
                animationSpec = tween(220),
                label = "save_btn_end"
            )
            FintechGradientButton(
                text = if (editing == null) "Lưu giao dịch" else "Cập nhật giao dịch",
                gradientColors = listOf(saveStartColor, saveEndColor),
                enabled = amountVal > 0L,
                height = 52.dp,
                cornerRadius = 16.dp,
                onClick = {
                    if (amountVal > 0L) {
                        onSave(editing?.id, amountVal, selectedType, selectedCategory, selectedPayment, noteText, dateMillis)
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_save_button")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAiInputSheet(
    state: AiTaskState<List<ParsedTransactionDraft>>,
    onParseText: (String) -> Unit,
    onParseReceipt: (Bitmap, String) -> Unit,
    onToggleDraft: (String) -> Unit,
    onUpdateDraft: (ParsedTransactionDraft) -> Unit = {},
    onSaveSelected: (List<ParsedTransactionDraft>) -> Unit,
    onResetState: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val financeColors = FinanceTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var inputText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var editingDraft by remember { mutableStateOf<ParsedTransactionDraft?>(null) }

    editingDraft?.let { draftToEdit ->
        EditAiDraftDialog(
            draft = draftToEdit,
            onDismiss = { editingDraft = null },
            onSave = { updated ->
                onUpdateDraft(updated)
                editingDraft = null
            }
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            val bitmap = loadBitmapFromUri(context, uri)
            if (bitmap != null) {
                onParseReceipt(bitmap, inputText)
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                inputText = spoken
                onParseText(spoken)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onResetState()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(financeColors.aiContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = financeColors.aiAccent
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Nhập liệu thông minh AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Gõ câu tiếng Việt tự nhiên hoặc chọn ảnh hóa đơn",
                        style = MaterialTheme.typography.bodySmall,
                        color = financeColors.subtleText
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Mô tả chi tiêu / thu nhập") },
                placeholder = { Text("Ăn trưa bún bò 65k và cà phê 35k trả bằng Momo") },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói giao dịch (VD: Ăn phở 55k tiền mặt)")
                            }
                            runCatching { voiceLauncher.launch(intent) }
                        },
                        enabled = state !is AiTaskState.Loading,
                        modifier = Modifier.testTag("ai_voice_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Nhập bằng giọng nói",
                            tint = financeColors.aiAccent
                        )
                    }
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("ai_smart_input_field"),
                shape = RoundedCornerShape(14.dp)
            )

            // Example Prompt Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Ăn trưa bún bò 65k và cà phê 35k trả bằng Momo",
                    "Đổ xăng 80k tiền mặt, mua sách 180k thẻ tín dụng",
                    "Nhận lương tháng 25tr chuyển khoản"
                ).forEach { example ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { inputText = example },
                        shape = RoundedCornerShape(10.dp),
                        color = financeColors.aiContainer
                    ) {
                        Text(
                            text = example,
                            style = MaterialTheme.typography.labelSmall,
                            color = financeColors.aiAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            if (selectedImageUri != null) {
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Ảnh hóa đơn đã chọn",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FintechOutlinedPillButton(
                    text = "Quét hóa đơn",
                    icon = Icons.Rounded.Image,
                    borderColor = financeColors.aiAccent.copy(alpha = 0.4f),
                    contentColor = financeColors.aiAccent,
                    enabled = state !is AiTaskState.Loading,
                    height = 48.dp,
                    cornerRadius = 14.dp,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("ai_pick_receipt_button")
                )

                FintechGradientButton(
                    text = "Phân tích AI",
                    icon = Icons.Rounded.AutoAwesome,
                    gradientColors = listOf(financeColors.aiAccent, financeColors.aiAccentSecondary),
                    enabled = inputText.isNotBlank() && state !is AiTaskState.Loading,
                    height = 48.dp,
                    cornerRadius = 14.dp,
                    onClick = { onParseText(inputText) },
                    modifier = Modifier.weight(1f).testTag("ai_parse_text_button")
                )
            }

            when (state) {
                is AiTaskState.Idle -> Unit
                is AiTaskState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = financeColors.aiContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = financeColors.aiAccent
                            )
                            Text(
                                text = "Gemini đang tách giao dịch tự động...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = financeColors.aiAccent
                            )
                        }
                    }
                }

                is AiTaskState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = financeColors.expenseContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = financeColors.expense,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                is AiTaskState.Success -> {
                    val drafts = state.data
                    val selectedCount = drafts.count { it.selected }
                    Text(
                        text = "Xác nhận ${drafts.size} giao dịch AI đã tách:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    drafts.forEach { draft ->
                        val isIncome = draft.type == TransactionType.INCOME
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleDraft(draft.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (draft.selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                1.dp,
                                if (draft.selected) financeColors.aiAccent else financeColors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (draft.selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (draft.selected) "Đã chọn" else "Chưa chọn",
                                    tint = if (draft.selected) financeColors.aiAccent else financeColors.subtleText
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draft.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${draft.category.displayName} • ${draft.paymentMethod.displayName} • ${Formatters.formatDate(draft.dateMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = financeColors.subtleText
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatVnd(draft.amount, showSign = true, isIncome = isIncome),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isIncome) financeColors.income else financeColors.expense
                                    )
                                }
                                IconButton(
                                    onClick = { editingDraft = draft },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Sửa giao dịch AI",
                                        tint = financeColors.subtleText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    FintechGradientButton(
                        text = "Lưu $selectedCount giao dịch đã chọn",
                        gradientColors = listOf(financeColors.income, Color(0xFF059669)),
                        enabled = selectedCount > 0,
                        height = 52.dp,
                        cornerRadius = 16.dp,
                        onClick = {
                            onSaveSelected(drafts)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ai_confirm_drafts_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun EditAiDraftDialog(
    draft: ParsedTransactionDraft,
    onDismiss: () -> Unit,
    onSave: (ParsedTransactionDraft) -> Unit
) {
    var title by remember { mutableStateOf(draft.title) }
    var amountText by remember { mutableStateOf(draft.amount.toString()) }
    var selectedType by remember { mutableStateOf(draft.type) }
    var selectedCategory by remember { mutableStateOf(draft.category) }
    var selectedPayment by remember { mutableStateOf(draft.paymentMethod) }

    val availableCategories = if (selectedType == TransactionType.INCOME) {
        FinanceCategory.incomeCategories
    } else {
        FinanceCategory.expenseCategories
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sửa giao dịch AI") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                val cats = if (type == TransactionType.INCOME) {
                                    FinanceCategory.incomeCategories
                                } else {
                                    FinanceCategory.expenseCategories
                                }
                                if (selectedCategory !in cats) selectedCategory = cats.first()
                            },
                            label = { Text(type.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Mô tả") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw -> amountText = raw.filter { it.isDigit() } },
                    label = { Text("Số tiền (VND)") },
                    suffix = { Text("₫") },
                    visualTransformation = VndVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Danh mục", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                Text("Thanh toán", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = selectedPayment == pm,
                            onClick = { selectedPayment = pm },
                            label = { Text(pm.displayName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val amt = amountText.toLongOrNull() ?: 0L
            Button(
                onClick = {
                    if (amt > 0L) {
                        onSave(
                            draft.copy(
                                title = title.trim().ifBlank { selectedCategory.displayName },
                                amount = amt,
                                type = selectedType,
                                category = selectedCategory,
                                paymentMethod = selectedPayment
                            )
                        )
                    }
                },
                enabled = amt > 0L
            ) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

@Suppress("DEPRECATION")
private fun loadBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}
