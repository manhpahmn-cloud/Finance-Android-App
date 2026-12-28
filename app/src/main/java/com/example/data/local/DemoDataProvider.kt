package com.example.data.local

import com.example.util.Formatters
import java.util.Calendar

object DemoDataProvider {

    private fun dateInMonth(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Long {
        val cal = Calendar.getInstance()
        val maxDay = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(year, monthZeroBased, day.coerceAtMost(maxDay), hour, 30, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun demoTransactions(): List<TransactionEntity> {
        val (curYear, curMonth) = Formatters.currentYearMonth()
        val (prevYear, prevMonth) = Formatters.previousYearMonth(curYear, curMonth)
        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

        fun curDay(daysAgo: Int, fallbackDay: Int = 1): Int =
            (today - daysAgo).coerceAtLeast(1).coerceAtMost(today.coerceAtLeast(fallbackDay))

        return listOf(
            // Current month transactions (13 realistic items)
            TransactionEntity(
                amount = 28_500_000L,
                type = "INCOME",
                category = "Lương & Thưởng",
                paymentMethod = "Chuyển khoản",
                note = "Lương tháng hiện tại",
                dateMillis = dateInMonth(curYear, curMonth, curDay(20, 1), 9)
            ),
            TransactionEntity(
                amount = 3_200_000L,
                type = "INCOME",
                category = "Đầu tư",
                paymentMethod = "Chuyển khoản",
                note = "Cổ tức & lãi tiết kiệm định kỳ",
                dateMillis = dateInMonth(curYear, curMonth, curDay(14, 2), 10)
            ),
            TransactionEntity(
                amount = 6_500_000L,
                type = "EXPENSE",
                category = "Nhà cửa & Hóa đơn",
                paymentMethod = "Chuyển khoản",
                note = "Tiền thuê căn hộ studio",
                dateMillis = dateInMonth(curYear, curMonth, curDay(18, 1), 11)
            ),
            TransactionEntity(
                amount = 1_150_000L,
                type = "EXPENSE",
                category = "Nhà cửa & Hóa đơn",
                paymentMethod = "Ví điện tử",
                note = "Hóa đơn điện, nước & Internet FPT",
                dateMillis = dateInMonth(curYear, curMonth, curDay(12, 3), 14)
            ),
            TransactionEntity(
                amount = 1_850_000L,
                type = "EXPENSE",
                category = "Mua sắm",
                paymentMethod = "Thẻ tín dụng",
                note = "Áo sơ mi & giày chạy bộ",
                dateMillis = dateInMonth(curYear, curMonth, curDay(10, 4), 19)
            ),
            TransactionEntity(
                amount = 980_000L,
                type = "EXPENSE",
                category = "Giáo dục",
                paymentMethod = "Thẻ tín dụng",
                note = "Khóa học Excel & phân tích dữ liệu",
                dateMillis = dateInMonth(curYear, curMonth, curDay(9, 4), 20)
            ),
            TransactionEntity(
                amount = 650_000L,
                type = "EXPENSE",
                category = "Sức khỏe",
                paymentMethod = "Thẻ tín dụng",
                note = "Thẻ tập gym & vitamin tổng hợp",
                dateMillis = dateInMonth(curYear, curMonth, curDay(8, 5), 17)
            ),
            TransactionEntity(
                amount = 420_000L,
                type = "EXPENSE",
                category = "Ăn uống",
                paymentMethod = "Ví điện tử",
                note = "Lẩu cuối tuần cùng bạn bè",
                dateMillis = dateInMonth(curYear, curMonth, curDay(5, 5), 20)
            ),
            TransactionEntity(
                amount = 380_000L,
                type = "EXPENSE",
                category = "Giải trí",
                paymentMethod = "Ví điện tử",
                note = "Vé xem phim CGV & Spotify Premium",
                dateMillis = dateInMonth(curYear, curMonth, curDay(4, 6), 19)
            ),
            TransactionEntity(
                amount = 290_000L,
                type = "EXPENSE",
                category = "Di chuyển",
                paymentMethod = "Tiền mặt",
                note = "Đổ xăng xe máy & rửa xe",
                dateMillis = dateInMonth(curYear, curMonth, curDay(3, 6), 8)
            ),
            TransactionEntity(
                amount = 820_000L,
                type = "EXPENSE",
                category = "Ăn uống",
                paymentMethod = "Ví điện tử",
                note = "Đi siêu thị WinMart đồ ăn cả tuần",
                dateMillis = dateInMonth(curYear, curMonth, curDay(2, 7), 18)
            ),
            TransactionEntity(
                amount = 145_000L,
                type = "EXPENSE",
                category = "Di chuyển",
                paymentMethod = "Ví điện tử",
                note = "GrabCar đi gặp khách hàng",
                dateMillis = dateInMonth(curYear, curMonth, curDay(1, 7), 10)
            ),
            TransactionEntity(
                amount = 100_000L,
                type = "EXPENSE",
                category = "Ăn uống",
                paymentMethod = "Ví điện tử",
                note = "Bún bò trưa & cà phê sữa đá",
                dateMillis = dateInMonth(curYear, curMonth, today, 12)
            ),
            // Previous month transactions (11 realistic items)
            TransactionEntity(
                amount = 26_000_000L,
                type = "INCOME",
                category = "Lương & Thưởng",
                paymentMethod = "Chuyển khoản",
                note = "Lương tháng trước",
                dateMillis = dateInMonth(prevYear, prevMonth, 5, 9)
            ),
            TransactionEntity(
                amount = 1_800_000L,
                type = "INCOME",
                category = "Đầu tư",
                paymentMethod = "Chuyển khoản",
                note = "Lợi nhuận chứng chỉ quỹ mở",
                dateMillis = dateInMonth(prevYear, prevMonth, 18, 10)
            ),
            TransactionEntity(
                amount = 6_500_000L,
                type = "EXPENSE",
                category = "Nhà cửa & Hóa đơn",
                paymentMethod = "Chuyển khoản",
                note = "Tiền thuê căn hộ studio",
                dateMillis = dateInMonth(prevYear, prevMonth, 6, 11)
            ),
            TransactionEntity(
                amount = 1_020_000L,
                type = "EXPENSE",
                category = "Nhà cửa & Hóa đơn",
                paymentMethod = "Ví điện tử",
                note = "Điện, nước & Internet tháng trước",
                dateMillis = dateInMonth(prevYear, prevMonth, 11, 14)
            ),
            TransactionEntity(
                amount = 1_650_000L,
                type = "EXPENSE",
                category = "Ăn uống",
                paymentMethod = "Ví điện tử",
                note = "Ăn uống & đi chợ tháng trước",
                dateMillis = dateInMonth(prevYear, prevMonth, 14, 18)
            ),
            TransactionEntity(
                amount = 780_000L,
                type = "EXPENSE",
                category = "Ăn uống",
                paymentMethod = "Tiền mặt",
                note = "Cà phê & cơm văn phòng",
                dateMillis = dateInMonth(prevYear, prevMonth, 22, 12)
            ),
            TransactionEntity(
                amount = 540_000L,
                type = "EXPENSE",
                category = "Di chuyển",
                paymentMethod = "Tiền mặt",
                note = "Xăng xe & gửi xe cả tháng",
                dateMillis = dateInMonth(prevYear, prevMonth, 16, 8)
            ),
            TransactionEntity(
                amount = 1_450_000L,
                type = "EXPENSE",
                category = "Mua sắm",
                paymentMethod = "Thẻ tín dụng",
                note = "Tai nghe không dây & phụ kiện",
                dateMillis = dateInMonth(prevYear, prevMonth, 19, 20)
            ),
            TransactionEntity(
                amount = 520_000L,
                type = "EXPENSE",
                category = "Giải trí",
                paymentMethod = "Thẻ tín dụng",
                note = "Tụ tập cuối tuần & Netflix",
                dateMillis = dateInMonth(prevYear, prevMonth, 23, 21)
            ),
            TransactionEntity(
                amount = 450_000L,
                type = "EXPENSE",
                category = "Sức khỏe",
                paymentMethod = "Tiền mặt",
                note = "Khám nha khoa định kỳ",
                dateMillis = dateInMonth(prevYear, prevMonth, 25, 15)
            ),
            TransactionEntity(
                amount = 350_000L,
                type = "EXPENSE",
                category = "Giáo dục",
                paymentMethod = "Ví điện tử",
                note = "Mua sách tài chính cá nhân",
                dateMillis = dateInMonth(prevYear, prevMonth, 27, 17)
            )
        )
    }

    fun demoBudgets(): List<BudgetEntity> {
        val (year, month) = Formatters.currentYearMonth()
        return listOf(
            BudgetEntity(category = "Ăn uống", limitAmount = 3_500_000L, year = year, monthZeroBased = month),
            BudgetEntity(category = "Di chuyển", limitAmount = 1_000_000L, year = year, monthZeroBased = month),
            BudgetEntity(category = "Nhà cửa & Hóa đơn", limitAmount = 8_000_000L, year = year, monthZeroBased = month),
            BudgetEntity(category = "Mua sắm", limitAmount = 2_000_000L, year = year, monthZeroBased = month)
        )
    }

    fun demoGoals(): List<SavingsGoalEntity> {
        val cal1 = Calendar.getInstance().apply { add(Calendar.MONTH, 8) }
        val cal2 = Calendar.getInstance().apply { add(Calendar.MONTH, 4) }
        return listOf(
            SavingsGoalEntity(
                name = "Quỹ khẩn cấp 6 tháng",
                targetAmount = 60_000_000L,
                currentAmount = 38_500_000L,
                deadlineMillis = cal1.timeInMillis,
                iconKey = "shield"
            ),
            SavingsGoalEntity(
                name = "Du lịch Đà Nẵng & Hội An",
                targetAmount = 15_000_000L,
                currentAmount = 9_200_000L,
                deadlineMillis = cal2.timeInMillis,
                iconKey = "flight"
            )
        )
    }
}
