package com.pmj.kmm.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.Clock

enum class BillCategory(val displayName: String) {
    CREDIT_CARD("Credit Card"),
    ELECTRICITY("Electricity"),
    INTERNET("Internet"),
    RENT("Rent"),
    INSURANCE("Insurance"),
    SUBSCRIPTION("Subscriptions"),
    OTHERS("Others")
}

enum class PaymentApp(val displayName: String) {
    NONE("None/Other"),
    GOOGLE_PAY("Google Pay"),
    PHONE_PE("PhonePe"),
    PAYTM("Paytm"),
    CRED("Cred"),
    AMAZON_PAY("Amazon Pay"),
    BHIM("BHIM")
}

data class Bill(
    val id: Long = 0,
    val name: String,
    val category: BillCategory,
    val amount: Double,
    val billDate: LocalDate,
    val dueDate: LocalDate,
    val isRecurring: Boolean,
    val paymentApp: PaymentApp,
    val isPaid: Boolean = false,
    val paidDate: LocalDate? = null,
    val parentId: Long? = null,
    val imagePath: String? = null
) {
    val status: BillStatus
        get() = when {
            isPaid -> BillStatus.Paid(paidDate!!)
            dueDate < currentLocalDate() -> BillStatus.Overdue(daysBetween(dueDate, currentLocalDate()))
            else -> BillStatus.Due
        }
}

sealed class BillStatus {
    object Due : BillStatus()
    data class Overdue(val days: Int) : BillStatus()
    data class Paid(val date: LocalDate) : BillStatus()
}

// Utility functions for calculation (can be moved to a helper)
fun currentLocalDate(): LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

fun daysBetween(start: LocalDate, end: LocalDate): Int {
    // Basic implementation for demonstration
    return (end.toEpochDays() - start.toEpochDays())
}
