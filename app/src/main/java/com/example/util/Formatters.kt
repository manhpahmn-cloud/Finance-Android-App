package com.example.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.local.TransactionEntity
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Formats raw digit strings (e.g. "1500000") with Vietnamese dot separators ("1.500.000") while typing.
 */
class VndVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return TransformedText(AnnotatedString(""), OffsetMapping.Identity)

        val formatted = buildString {
            val len = raw.length
            for (i in 0 until len) {
                append(raw[i])
                val remaining = len - 1 - i
                if (remaining > 0 && remaining % 3 == 0) {
                    append('.')
                }
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                if (clamped == 0) return 0
                var dots = 0
                for (i in 0 until clamped) {
                    val remaining = raw.length - 1 - i
                    if (remaining > 0 && remaining % 3 == 0 && i < clamped - 1) {
                        dots++
                    }
                }
                return (clamped + dots).coerceAtMost(formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                var digits = 0
                for (i in 0 until clamped) {
                    if (formatted[i] != '.') digits++
                }
                return digits.coerceIn(0, raw.length)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

object Formatters {
    private val vietnameseSymbols = DecimalFormatSymbols(Locale("vi", "VN")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val vndFormatter = DecimalFormat("#,###", vietnameseSymbols)
    private val dateFormatFull = SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN"))
    private val dateFormatShort = SimpleDateFormat("dd/MM", Locale("vi", "VN"))
    private val monthYearFormat = SimpleDateFormat("'Tháng' MM/yyyy", Locale("vi", "VN"))
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun formatVnd(amount: Long, showSign: Boolean = false, isIncome: Boolean = true): String {
        val formatted = vndFormatter.format(abs(amount))
        return when {
            showSign && isIncome -> "+$formatted ₫"
            showSign && !isIncome -> "-$formatted ₫"
            amount < 0 -> "-$formatted ₫"
            else -> "$formatted ₫"
        }
    }

    fun formatCompactVnd(amount: Long): String {
        val absVal = abs(amount)
        val prefix = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000 -> {
                val b = absVal / 1_000_000_000.0
                String.format(Locale("vi", "VN"), "%s%.1f tỷ", prefix, b)
            }
            absVal >= 1_000_000 -> {
                val m = absVal / 1_000_000.0
                if (absVal % 1_000_000L == 0L) "${prefix}${absVal / 1_000_000}tr"
                else String.format(Locale("vi", "VN"), "%s%.1ftr", prefix, m)
            }
            absVal >= 1_000 -> "${prefix}${absVal / 1_000}k"
            else -> "$prefix${absVal}₫"
        }
    }

    fun formatDate(millis: Long): String = dateFormatFull.format(Date(millis))

    fun formatDateShort(millis: Long): String = dateFormatShort.format(Date(millis))

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun formatIsoDate(millis: Long): String = isoDateFormat.format(Date(millis))

    fun parseIsoDateOrToday(iso: String): Long {
        return try {
            isoDateFormat.parse(iso.trim())?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun formatRelativeDate(millis: Long): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = millis }
        return when {
            isSameDay(now, target) -> "Hôm nay"
            isYesterday(now, target) -> "Hôm qua"
            else -> formatDateShort(millis)
        }
    }

    private fun isSameDay(c1: Calendar, c2: Calendar): Boolean =
        c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)

    private fun isYesterday(now: Calendar, target: Calendar): Boolean {
        val prev = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        return isSameDay(prev, target)
    }

    fun monthRangeMillis(year: Int, monthZeroBased: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
            add(Calendar.MILLISECOND, -1)
        }
        return start.timeInMillis to end.timeInMillis
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun previousYearMonth(year: Int, monthZeroBased: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun buildTransactionsCsv(transactions: List<TransactionEntity>): String {
        val sb = StringBuilder()
        // Add UTF-8 BOM for proper Vietnamese rendering in Excel
        sb.append('\uFEFF')
        sb.appendLine("ID,Ngày,Loại,Danh mục,Số tiền (VND),Phương thức,Ghi chú")
        for (tx in transactions) {
            val typeLabel = if (tx.type == "INCOME") "Thu nhập" else "Chi tiêu"
            val noteEscaped = tx.note.replace("\"", "\"\"")
            sb.appendLine(
                "${tx.id},${formatDate(tx.dateMillis)},\"$typeLabel\",\"${tx.category}\",${tx.amount},\"${tx.paymentMethod}\",\"$noteEscaped\""
            )
        }
        return sb.toString()
    }
}
