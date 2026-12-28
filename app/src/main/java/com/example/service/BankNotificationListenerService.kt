package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.PendingNotificationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val TAG = "BankNotifListener"

class BankNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        val appInfo = SUPPORTED_APPS[pkg] ?: return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val fullText = listOf(title, text).filter { it.isNotBlank() }.joinToString(" - ")
        if (fullText.isBlank()) return

        val parsed = parseVietnameseBankNotification(fullText, appInfo.defaultPayment) ?: return

        serviceScope.launch {
            try {
                val dao = AppDatabase.getInstance(applicationContext).pendingNotificationDao()
                val recentDup = dao.countRecentDuplicate(
                    rawText = fullText.take(280),
                    sinceMillis = System.currentTimeMillis() - 60_000L
                )
                if (recentDup > 0) return@launch

                dao.insert(
                    PendingNotificationEntity(
                        packageName = pkg,
                        appLabel = appInfo.label,
                        rawText = fullText.take(280),
                        amount = parsed.amount,
                        type = parsed.type,
                        suggestedCategory = parsed.category,
                        suggestedPaymentMethod = appInfo.defaultPayment,
                        timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        status = "PENDING"
                    )
                )
                Log.d(TAG, "Captured pending tx from ${appInfo.label}: ${parsed.type} ${parsed.amount}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving pending notification", e)
            }
        }
    }

    companion object {
        private data class SupportedBankApp(val label: String, val defaultPayment: String)

        private val SUPPORTED_APPS = mapOf(
            "com.VCB" to SupportedBankApp("Vietcombank", "Chuyển khoản"),
            "com.mbmobile" to SupportedBankApp("MB Bank", "Chuyển khoản"),
            "vn.com.techcombank.bb.app" to SupportedBankApp("Techcombank", "Chuyển khoản"),
            "com.vnpay.bidv" to SupportedBankApp("BIDV", "Chuyển khoản"),
            "com.vietinbank.ipay" to SupportedBankApp("VietinBank", "Chuyển khoản"),
            "mobile.acb.com.vn" to SupportedBankApp("ACB", "Chuyển khoản"),
            "com.tpb.mb.gprsandroid" to SupportedBankApp("TPBank", "Chuyển khoản"),
            "com.vnpay.vpbankonline" to SupportedBankApp("VPBank", "Chuyển khoản"),
            "com.sacombank.ewallet" to SupportedBankApp("Sacombank Pay", "Chuyển khoản"),
            "com.mservice.momotransfer" to SupportedBankApp("MoMo", "Ví điện tử"),
            "vn.com.vng.zalopay" to SupportedBankApp("ZaloPay", "Ví điện tử"),
            "com.be.vnpay" to SupportedBankApp("VNPAY", "Ví điện tử"),
            "com.shopee.vn" to SupportedBankApp("ShopeePay", "Ví điện tử"),
        )

        private val SIGNED_AMOUNT_REGEX = Regex(
            """([+\-])\s*(\d{1,3}(?:[.,]\d{3})+|\d{4,})\s*(?:₫|đ|d|vnd)?""",
            RegexOption.IGNORE_CASE
        )
        private val UNSIGNED_VND_REGEX = Regex(
            """(\d{1,3}(?:[.,]\d{3})+|\d{4,})\s*(?:₫|đ|vnd)""",
            RegexOption.IGNORE_CASE
        )

        fun isNotificationListenerEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val component = ComponentName(context, BankNotificationListenerService::class.java).flattenToString()
            return enabledListeners.contains(component)
        }

        private data class ParsedNotif(val amount: Long, val type: String, val category: String)

        private fun parseVietnameseBankNotification(text: String, defaultPayment: String): ParsedNotif? {
            val lower = text.lowercase()
            // Ignore promotional / OTP notifications
            if ("otp" in lower || "mã xác thực" in lower || "ưu đãi" in lower || "khuyến mãi" in lower) {
                return null
            }

            val signedMatch = SIGNED_AMOUNT_REGEX.find(text)
            val (type, rawAmountStr) = if (signedMatch != null) {
                val sign = signedMatch.groupValues[1]
                val num = signedMatch.groupValues[2]
                (if (sign == "+") "INCOME" else "EXPENSE") to num
            } else {
                val unsignedMatch = UNSIGNED_VND_REGEX.find(text) ?: return null
                val inferredType = when {
                    "nhận được" in lower || "cộng" in lower || "ghi có" in lower || "chuyển đến" in lower -> "INCOME"
                    "trừ" in lower || "thanh toán" in lower || "ghi nợ" in lower || "chuyển tiền" in lower || "chi" in lower -> "EXPENSE"
                    else -> return null
                }
                inferredType to unsignedMatch.groupValues[1]
            }

            val digits = rawAmountStr.replace(".", "").replace(",", "")
            val amount = digits.toLongOrNull() ?: return null
            if (amount < 1_000L) return null

            val category = inferCategory(lower, type, defaultPayment)
            return ParsedNotif(amount = amount, type = type, category = category)
        }

        private fun inferCategory(lower: String, type: String, defaultPayment: String): String {
            if (type == "INCOME") {
                return if ("lương" in lower || "salary" in lower || "thưởng" in lower) "Lương & Thưởng"
                else if ("lãi" in lower || "cổ tức" in lower) "Đầu tư"
                else "Khác"
            }
            return when {
                listOf("highlands", "starbucks", "phúc long", "cafe", "cà phê", "ăn", "phở", "bún", "cơm", "grabfood", "shopeefood", "baemin", "kfc", "lotteria", "winmart", "circle k", "gs25", "bách hóa")
                    .any { it in lower } -> "Ăn uống"
                listOf("grab", "be ", "xanh sm", "petrolimex", "xăng", "vé xe", "toll", "gửi xe")
                    .any { it in lower } -> "Di chuyển"
                listOf("điện", "nước", "fpt", "viettel", "vnpt", "internet", "thuê nhà", "căn hộ")
                    .any { it in lower } -> "Nhà cửa & Hóa đơn"
                listOf("shopee", "lazada", "tiki", "uniqlo", "zara", "mua sắm", "siêu thị")
                    .any { it in lower } -> "Mua sắm"
                listOf("cgv", "lotte cinema", "netflix", "spotify", "youtube", "game")
                    .any { it in lower } -> "Giải trí"
                listOf("bệnh viện", "nhà thuốc", "long châu", "pharmacity", "gym", "khám")
                    .any { it in lower } -> "Sức khỏe"
                listOf("học phí", "sách", "fahasa", "udemy", "coursera")
                    .any { it in lower } -> "Giáo dục"
                else -> if (defaultPayment == "Ví điện tử") "Ăn uống" else "Khác"
            }
        }
    }
}
