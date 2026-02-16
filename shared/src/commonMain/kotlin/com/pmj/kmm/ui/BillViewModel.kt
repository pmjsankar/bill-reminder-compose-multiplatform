package com.pmj.kmm.ui

import com.pmj.kmm.data.BillRepository
import com.pmj.kmm.domain.model.Bill
import com.pmj.kmm.domain.usecase.MarkBillPaidUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.datetime.LocalDate
import com.pmj.kmm.domain.model.currentLocalDate
import com.pmj.kmm.domain.model.BillCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.Month
import kotlinx.datetime.number

import com.pmj.kmm.domain.model.PaymentApp

data class BillsUiState(
    val upcomingBills: List<Bill> = emptyList(),
    val paidBills: List<Bill> = emptyList(),
    val isLoading: Boolean = true
)

class BillViewModel(
    val repository: BillRepository,
    private val markBillPaidUseCase: MarkBillPaidUseCase
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(currentLocalDate())
    val selectedDate = _selectedDate.asStateFlow()

    private val _selectedCategory = MutableStateFlow<BillCategory?>(null)
    val selectedCategory = _selectedCategory.asStateFlow()

    init {
        // Clean up any recurring bills that are too far in the future (beyond next month)
        viewModelScope.launch {
            val currentDate = currentLocalDate()
            val nextMonthNumber = if (currentDate.monthNumber == 12) 1 else currentDate.monthNumber + 1
            val nextMonthYear = if (currentDate.monthNumber == 12) currentDate.year + 1 else currentDate.year
            
            // Calculate the last day of next month as the cutoff
            val daysInNextMonth = when (nextMonthNumber) {
                1, 3, 5, 7, 8, 10, 12 -> 31
                4, 6, 9, 11 -> 30
                2 -> if (nextMonthYear % 4 == 0 && (nextMonthYear % 100 != 0 || nextMonthYear % 400 == 0)) 29 else 28
                else -> 31
            }
            val maxAllowedDate = LocalDate(nextMonthYear, nextMonthNumber, daysInNextMonth)
            
            repository.cleanupFutureRecurringBills(maxAllowedDate)
        }
    }

    val uiState: StateFlow<BillsUiState> = combine(
        repository.getUpcomingBills(),
        repository.getPaidBills(),
        _selectedCategory,
        _selectedDate
    ) { upcoming, paid, category, date ->
        // Calculate the next month boundary (end of next month from selected date)
        val nextMonthNumber = if (date.monthNumber == 12) 1 else date.monthNumber + 1
        val nextMonthYear = if (date.monthNumber == 12) date.year + 1 else date.year
        
        val filteredUpcoming = upcoming.filter { bill ->
            // Check if bill is due on or before the selected month
            val isDueOnOrBefore = bill.dueDate.year < date.year || 
                                 (bill.dueDate.year == date.year && bill.dueDate.monthNumber <= date.monthNumber)
            
            // Check if bill is not beyond next month
            val isNotBeyondNextMonth = bill.dueDate.year < nextMonthYear ||
                                       (bill.dueDate.year == nextMonthYear && bill.dueDate.monthNumber <= nextMonthNumber)
            
            isDueOnOrBefore && isNotBeyondNextMonth && (category == null || bill.category == category)
        }
        val filteredPaid = paid.filter { bill ->
            bill.paidDate?.let { it.month == date.month && it.year == date.year } ?: false
        }
        val sortedPaid = filteredPaid.sortedByDescending { it.paidDate }
            .distinctBy { it.parentId ?: it.id }
            .filter { category == null || it.category == category }
            
        BillsUiState(
            upcomingBills = filteredUpcoming,
            paidBills = sortedPaid,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BillsUiState()
    )

    fun changeMonth(increment: Int) {
        val current = _selectedDate.value
        var nextMonth = current.monthNumber + increment
        var nextYear = current.year
        
        if (nextMonth > 12) {
            nextMonth = 1
            nextYear++
        } else if (nextMonth < 1) {
            nextMonth = 12
            nextYear--
        }
        
        // Use 1st of month to avoid issues with different month lengths when just filtering by month/year
        _selectedDate.value = LocalDate(nextYear, nextMonth, 1)
    }

    fun selectCategory(category: BillCategory?) {
        _selectedCategory.value = category
    }

    fun markAsPaid(bill: Bill, paidDate: LocalDate = currentLocalDate(), paymentApp: PaymentApp = PaymentApp.NONE) {
        viewModelScope.launch {
            markBillPaidUseCase.execute(bill, paidDate, paymentApp)
        }
    }

    fun deleteBill(billId: Long) {
        viewModelScope.launch {
            repository.deleteBill(billId)
        }
    }

    fun addBill(bill: Bill) {
        viewModelScope.launch {
            repository.insertBill(bill)
        }
    }

    fun updateBill(bill: Bill) {
        viewModelScope.launch {
            repository.updateBill(bill)
        }
    }

    fun cancelRecurrence(bill: Bill) {
        viewModelScope.launch {
            repository.updateBill(bill.copy(isRecurring = false))
        }
    }

    fun getPaymentHistory(bill: Bill): Flow<List<Bill>> {
        val parentId = bill.parentId ?: bill.id
        return repository.getPaymentHistory(parentId)
    }

}
