package com.pmj.kmm

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pmj.kmm.domain.model.*
import com.pmj.kmm.ui.BillViewModel
import com.pmj.kmm.ui.BillsUiState
import kotlinx.datetime.*
import kotlinx.coroutines.flow.Flow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.window.DialogProperties
import org.koin.compose.KoinContext
import org.koin.compose.koinInject
import coil3.compose.AsyncImage
import kotlin.time.ExperimentalTime
import com.pmj.kmm.theme.*

@Composable
fun App() {
    KoinContext {
        val viewModel: BillViewModel = koinInject()
        val uiState by viewModel.uiState.collectAsState()
        val selectedCategory by viewModel.selectedCategory.collectAsState()
        val selectedDate by viewModel.selectedDate.collectAsState()

        var currentScreen by remember { mutableStateOf<Screen>(Screen.BillList) }
        val billListScrollState = rememberLazyListState()

        BackHandler(enabled = currentScreen != Screen.BillList) {
            currentScreen = Screen.BillList
        }

        AppTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                when (val screen = currentScreen) {
                    is Screen.BillList -> {
                        MainListScreen(
                            uiState = uiState,
                            scrollState = billListScrollState,
                            selectedCategory = selectedCategory,
                            selectedDate = selectedDate,
                            onCategorySelect = { viewModel.selectCategory(it) },
                            onMonthChange = { viewModel.changeMonth(it) },
                            onBillClick = { currentScreen = Screen.BillDetails(it) },
                            onAddBillClick = { currentScreen = Screen.AddBill },
                            onMarkPaid = { viewModel.markAsPaid(it) },
                            onInsightsClick = { currentScreen = Screen.BillInsights }
                        )
                    }

                    is Screen.BillDetails -> {
                        BillDetailsScreen(
                            bill = screen.bill,
                            historyFlow = viewModel.getPaymentHistory(screen.bill),
                            onBack = { currentScreen = Screen.BillList },
                            onEdit = { currentScreen = Screen.EditBill(it) },
                            onDelete = {
                                viewModel.deleteBill(it.id)
                                currentScreen = Screen.BillList
                            },
                            onMarkPaid = { bill, app, date ->
                                viewModel.markAsPaid(bill, date, app)
                                currentScreen = Screen.BillList
                            },
                            onCancelRecurrence = {
                                viewModel.cancelRecurrence(it)
                                currentScreen = Screen.BillList
                            }
                        )
                    }

                    is Screen.AddBill -> {
                        EditBillScreen(
                            onSave = {
                                viewModel.addBill(it)
                                currentScreen = Screen.BillList
                            },
                            onCancel = { currentScreen = Screen.BillList }
                        )
                    }

                    is Screen.EditBill -> {
                        EditBillScreen(
                            bill = screen.bill,
                            onSave = {
                                viewModel.updateBill(it)
                                currentScreen = Screen.BillList
                            },
                            onCancel = { currentScreen = Screen.BillList }
                        )
                    }

                    is Screen.BillInsights -> {
                        BillInsightsScreen(
                            viewModel = viewModel,
                            onBack = { currentScreen = Screen.BillList }
                        )
                    }
                }
            }
        }
    }
}

sealed class Screen {
    object BillList : Screen()
    object AddBill : Screen()
    object BillInsights : Screen()
    data class BillDetails(val bill: Bill) : Screen()
    data class EditBill(val bill: Bill) : Screen()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainListScreen(
    uiState: BillsUiState,
    scrollState: LazyListState,
    selectedCategory: BillCategory?,
    selectedDate: LocalDate,
    onCategorySelect: (BillCategory?) -> Unit,
    onMonthChange: (Int) -> Unit,
    onBillClick: (Bill) -> Unit,
    onAddBillClick: () -> Unit,
    onMarkPaid: (Bill) -> Unit,
    onInsightsClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bill Reminder") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onInsightsClick()
                    }) {
                        Text("📊", fontSize = 20.sp)
                    }
                }
            )
        },
        floatingActionButton = {
            val haptic = LocalHapticFeedback.current
            FloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAddBillClick()
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text("+", fontSize = 24.sp)
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            MonthNavigator(
                selectedDate = selectedDate,
                onMonthChange = onMonthChange
            )
            CategoryFilterBar(
                selectedCategory = selectedCategory,
                onCategorySelect = onCategorySelect
            )
            Box(modifier = Modifier.fillMaxSize()) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else {
                    BillListContent(
                        upcomingBills = uiState.upcomingBills,
                        paidBills = uiState.paidBills,
                        scrollState = scrollState,
                        onBillClick = onBillClick,
                        onMarkPaid = onMarkPaid
                    )
                }
            }
        }
    }
}

@Composable
fun MonthNavigator(
    selectedDate: LocalDate,
    onMonthChange: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onMonthChange(-1)
        }) {
            Text("←", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Text(
            text = "${selectedDate.month.name} ${selectedDate.year}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        IconButton(onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onMonthChange(1)
        }) {
            Text("→", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryFilterBar(
    selectedCategory: BillCategory?,
    onCategorySelect: (BillCategory?) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = selectedCategory == null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCategorySelect(null)
            },
            label = { Text("All") }
        )
        BillCategory.values().forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCategorySelect(category)
                },
                label = { Text(category.displayName) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillDetailsScreen(
    bill: Bill,
    historyFlow: Flow<List<Bill>>,
    onBack: () -> Unit,
    onEdit: (Bill) -> Unit,
    onDelete: (Bill) -> Unit,
    onMarkPaid: (Bill, PaymentApp, LocalDate) -> Unit,
    onCancelRecurrence: (Bill) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val history by historyFlow.collectAsState(initial = emptyList())
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCancelRecurrenceDialog by remember { mutableStateOf(false) }
    var showMarkPaidSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details") },
                navigationIcon = {
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBack()
                    }) {
                        Text("←", fontSize = 24.sp)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEdit(bill)
                    }) {
                        Text("✎", fontSize = 20.sp) // Edit icon
                    }
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showDeleteDialog = true
                    }) {
                        Text("🗑", fontSize = 20.sp) // Delete icon
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Bill Info Card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        bill.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        bill.category.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "₹${bill.amount}",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Status Section
            FormSection(title = "Status") {
                StatusInfo(bill)
            }

            // Dates Section
            FormSection(title = "Dates") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow("Bill Date", bill.billDate.toString())
                    DetailRow("Due Date", bill.dueDate.toString())
                    if (bill.isPaid) {
                        DetailRow("Paid On", bill.paidDate.toString())
                        DetailRow("Paid via", bill.paymentApp.displayName)
                    }
                }
            }

            // Recurrence Section
            if (bill.isRecurring) {
                FormSection(title = "Recurrence") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Monthly Recurring", style = MaterialTheme.typography.bodyLarge)
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showCancelRecurrenceDialog = true
                        }) {
                            Text("🚫", fontSize = 20.sp) // Cancel recurrence icon
                        }
                    }
                }
            }

            // Receipt Section
            if (bill.imagePath != null) {
                FormSection(title = "Receipt") {
                    Card(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                        AsyncImage(
                            model = bill.imagePath,
                            contentDescription = "Receipt",
                            modifier = Modifier.fillMaxSize().background(Color.DarkGray)
                        )
                    }
                }
            }

            // Payment History Section
            if (history.isNotEmpty()) {
                FormSection(title = "Payment History") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            history.forEach { pastBill ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            "${pastBill.paidDate}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "via ${pastBill.paymentApp.displayName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                    Text(
                                        "₹${pastBill.amount}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                if (pastBill != history.last()) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = Color.Gray.copy(alpha = 0.2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (!bill.isPaid) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showMarkPaidSheet = true
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text("Mark as Paid")
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Bill") },
            text = { Text("Are you sure you want to delete this bill? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelete(bill)
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCancelRecurrenceDialog) {
        AlertDialog(
            onDismissRequest = { showCancelRecurrenceDialog = false },
            title = { Text("Cancel Recurrence") },
            text = { Text("Do you want to stop the monthly recurrence for this bill?") },
            confirmButton = {
                TextButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCancelRecurrence(bill)
                }) {
                    Text("Stop Recurrence")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelRecurrenceDialog = false }) {
                    Text("Keep Recurring")
                }
            }
        )
    }

    if (showMarkPaidSheet) {
        ModalBottomSheet(onDismissRequest = { showMarkPaidSheet = false }) {
            MarkAsPaidContent(
                onConfirm = { app, date ->
                    onMarkPaid(bill, app, date)
                    showMarkPaidSheet = false
                },
                onCancel = { showMarkPaidSheet = false }
            )
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalTime::class)
@Composable
fun MarkAsPaidContent(
    onConfirm: (PaymentApp, LocalDate) -> Unit,
    onCancel: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedApp by remember { mutableStateOf(PaymentApp.NONE) }
    var selectedDate by remember { mutableStateOf(currentLocalDate()) }
    var showDatePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Mark as Paid",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        FormSection(title = "Payment Details") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                    onClick = { showDatePicker = true },
                    shape = MaterialTheme.shapes.medium,
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Paid Date: $selectedDate", modifier = Modifier.weight(1f))
                        Text("📆", fontSize = 16.sp)
                    }
                }

                Text("Paid via", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentApp.values().forEach { app ->
                        FilterChip(
                            selected = selectedApp == app,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedApp = app
                            },
                            label = { Text(app.displayName) }
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onConfirm(selectedApp, selectedDate)
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Confirm Payment")
        }

        if (showDatePicker) {
            DatePickerModal(
                initialDate = selectedDate,
                onDateSelected = { date ->
                    if (date != null) {
                        selectedDate = Instant.fromEpochMilliseconds(date)
                            .toLocalDateTime(TimeZone.currentSystemDefault()).date
                    }
                    showDatePicker = false
                },
                onDismiss = { showDatePicker = false }
            )
        }
    }
}

@OptIn(ExperimentalTime::class, ExperimentalMaterial3Api::class)
@Composable
fun EditBillScreen(
    bill: Bill? = null,
    onSave: (Bill) -> Unit,
    onCancel: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (bill == null) "New Bill" else "Edit Bill") },
                navigationIcon = {
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCancel()
                    }) {
                        Text("←", fontSize = 24.sp)
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            AddBillForm(
                initialBill = bill,
                onSave = onSave,
                onCancel = onCancel
            )
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
fun AddBillForm(
    initialBill: Bill? = null,
    onSave: (Bill) -> Unit,
    onCancel: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var name by remember { mutableStateOf(initialBill?.name ?: "") }
    var amount by remember { mutableStateOf(initialBill?.amount?.toString() ?: "") }
    var category by remember { mutableStateOf(initialBill?.category ?: BillCategory.OTHERS) }
    var billDate by remember { mutableStateOf(initialBill?.billDate ?: currentLocalDate()) }
    var dueDate by remember { mutableStateOf(initialBill?.dueDate ?: currentLocalDate()) }
    var isRecurring by remember { mutableStateOf(initialBill?.isRecurring ?: false) }
    var isPaid by remember { mutableStateOf(initialBill?.isPaid ?: false) }
    var paidDate by remember { mutableStateOf(initialBill?.paidDate ?: currentLocalDate()) }
    var paymentApp by remember { mutableStateOf(initialBill?.paymentApp ?: PaymentApp.NONE) }
    var imagePath by remember { mutableStateOf<String?>(initialBill?.imagePath) }

    var showDateRangePicker by remember { mutableStateOf(false) }
    var showPaidDatePicker by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberImagePicker { path ->
        imagePath = path
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // --- Basic Info Section ---
        FormSection(title = "Bill Information") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("What is this bill for?") },
                    placeholder = { Text("e.g. Broadband, Rent") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        autoCorrect = true,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    placeholder = { Text("0.00") },
                    prefix = { Text("₹ ", color = MaterialTheme.colorScheme.primary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    singleLine = true
                )
            }
        }

        // --- Category Section ---
        FormSection(title = "Category") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BillCategory.values().forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            category = cat
                        },
                        label = { Text(cat.displayName) },
                        shape = MaterialTheme.shapes.extraLarge
                    )
                }
            }
        }

        // --- Timing Section ---
        FormSection(title = "Schedule & Dates") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                    onClick = { showDateRangePicker = true },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Bill Period / Due Date",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "$billDate  →  $dueDate",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Text("📅", fontSize = 20.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Monthly Recurring", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
                }
            }
        }

        // --- Status Section ---
        FormSection(title = "Payment Status") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Already Paid?", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = isPaid, onCheckedChange = { isPaid = it })
                }

                if (isPaid) {
                    Surface(
                        onClick = { showPaidDatePicker = true },
                        shape = MaterialTheme.shapes.medium,
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Paid On: $paidDate", modifier = Modifier.weight(1f))
                            Text("📆", fontSize = 16.sp)
                        }
                    }

                    Text("Method of Payment", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentApp.values().forEach { app ->
                            FilterChip(
                                selected = paymentApp == app,
                                onClick = { paymentApp = app },
                                label = { Text(app.displayName) }
                            )
                        }
                    }
                }
            }
        }

        // --- Image Attachment Section ---
        FormSection(title = "Bill Receipt/Screenshot") {
            if (imagePath != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box {
                        AsyncImage(
                            model = imagePath,
                            contentDescription = "Bill Image",
                            modifier = Modifier.fillMaxSize().background(Color.DarkGray)
                        )
                        FilledTonalIconButton(
                            onClick = { imagePath = null },
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Text("✕", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { imagePickerLauncher.launchGallery() },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("🖼 Gallery")
                    }
                    OutlinedButton(
                        onClick = { imagePickerLauncher.launchCamera() },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("📷 Camera")
                    }
                }
            }
        }

        // --- Save/Actions Section ---
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Button(
                onClick = {
                    if (name.isNotBlank() && amount.isNotBlank()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(
                            Bill(
                                id = initialBill?.id ?: 0,
                                name = name,
                                amount = amount.toDoubleOrNull() ?: 0.0,
                                category = category,
                                billDate = billDate,
                                dueDate = dueDate,
                                isRecurring = isRecurring,
                                paymentApp = paymentApp,
                                isPaid = isPaid,
                                paidDate = if (isPaid) paidDate else null,
                                imagePath = imagePath
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.medium,
                enabled = name.isNotBlank() && amount.isNotBlank()
            ) {
                Text(
                    if (initialBill == null) "Save Bill Record" else "Update Bill Record",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            TextButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Discard Draft")
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }

    // Modal Pickers
    if (showDateRangePicker) {
        DateRangePickerModal(
            initialStartDate = billDate,
            initialEndDate = dueDate,
            onDatesSelected = { start, end ->
                if (start != null) {
                    billDate = Instant.fromEpochMilliseconds(start)
                        .toLocalDateTime(TimeZone.currentSystemDefault()).date
                }
                if (end != null) {
                    dueDate = Instant.fromEpochMilliseconds(end)
                        .toLocalDateTime(TimeZone.currentSystemDefault()).date
                }
                showDateRangePicker = false
            },
            onDismiss = { showDateRangePicker = false }
        )
    }

    if (showPaidDatePicker) {
        DatePickerModal(
            initialDate = paidDate,
            onDateSelected = { date ->
                if (date != null) {
                    paidDate = Instant.fromEpochMilliseconds(date)
                        .toLocalDateTime(TimeZone.currentSystemDefault()).date
                }
                showPaidDatePicker = false
            },
            onDismiss = { showPaidDatePicker = false }
        )
    }
}

@Composable
fun FormSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
        )
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
fun DateRangePickerModal(
    initialStartDate: LocalDate,
    initialEndDate: LocalDate,
    onDatesSelected: (Long?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val dateRangePickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = remember(initialStartDate) {
            initialStartDate.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        },
        initialSelectedEndDateMillis = remember(initialEndDate) {
            initialEndDate.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onDatesSelected(
                    dateRangePickerState.selectedStartDateMillis,
                    dateRangePickerState.selectedEndDateMillis
                )
            }) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dateFormatter = remember { DatePickerDefaults.dateFormatter() }
        DateRangePicker(
            state = dateRangePickerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            title = {
                Text(
                    "Select Period",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 24.dp, top = 24.dp)
                )
            },
            headline = {
                DateRangePickerDefaults.DateRangePickerHeadline(
                    selectedStartDateMillis = dateRangePickerState.selectedStartDateMillis,
                    selectedEndDateMillis = dateRangePickerState.selectedEndDateMillis,
                    displayMode = dateRangePickerState.displayMode,
                    dateFormatter = dateFormatter,
                    modifier = Modifier.padding(start = 24.dp, bottom = 12.dp)
                )
            },
            showModeToggle = false
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
fun DatePickerModal(
    initialDate: LocalDate,
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = remember(initialDate) {
            initialDate.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onDateSelected(datePickerState.selectedDateMillis)
            }) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
fun BillListContent(
    upcomingBills: List<Bill>,
    paidBills: List<Bill>,
    scrollState: LazyListState,
    onBillClick: (Bill) -> Unit,
    onMarkPaid: (Bill) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    LazyColumn(
        state = scrollState,
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        if (upcomingBills.isNotEmpty()) {
            item {
                SectionHeader("Upcoming & Due")
            }
            items(
                items = upcomingBills,
                key = { it.id }
            ) { bill ->
                BillCard(
                    bill = bill,
                    onMarkPaid = onMarkPaid,
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBillClick(bill)
                    }
                )
            }
        }

        if (paidBills.isNotEmpty()) {
            item {
                SectionHeader("Recently Paid")
            }
            items(
                items = paidBills,
                key = { it.id }
            ) { bill ->
                BillCard(
                    bill = bill,
                    onMarkPaid = onMarkPaid,
                    isPaidView = true,
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBillClick(bill)
                    }
                )
            }
        }

        if (upcomingBills.isEmpty() && paidBills.isEmpty()) {
            item {
                Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No bills tracked yet. Add one!", color = Color.Gray)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}

@Composable
fun BillCard(
    bill: Bill,
    onMarkPaid: (Bill) -> Unit,
    isPaidView: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category Icon
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isPaidView) LightGray else MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = 0.3f
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = getClassIcon(bill.category),
                        fontSize = 24.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Main Content
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Black,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusInfo(bill)
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Amount
            Text(
                text = "₹${bill.amount.toInt()}", // Simplification for display
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = if (isPaidView) Color.Gray else Black
            )
        }
    }
}

fun getClassIcon(category: BillCategory): String {
    return when (category) {
        BillCategory.ELECTRICITY -> "💡"
        BillCategory.RENT -> "🏠"
        BillCategory.SUBSCRIPTION -> "🎬"
        BillCategory.CREDIT_CARD -> "💳"
        BillCategory.OTHERS -> "📝"
        BillCategory.INTERNET -> "📶"
        BillCategory.INSURANCE -> "🏥"
    }
}

@Composable
fun StatusInfo(bill: Bill) {
    val status = bill.status
    when (status) {
        is BillStatus.Due -> {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = "Due ${bill.dueDate.dayOfMonth} ${bill.dueDate.month.name.take(3)}",
                    color = RedPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        is BillStatus.Overdue -> {
            Surface(
                color = RedPrimary,
                shape = RoundedCornerShape(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "!",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Overdue",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        is BillStatus.Paid -> {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // Chip 1: Date
                Surface(
                    color = Color(0xFFE8F5E9), // Light Green
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "✓ ${status.date.dayOfMonth} ${status.date.month.name.take(3)}",
                        color = Color(0xFF2E7D32), // Dark Green
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Chip 2: Payment App
                if (bill.paymentApp != PaymentApp.NONE) {
                    Surface(
                        color = Color(0xFFE8F5E9), // Light Green
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = bill.paymentApp.displayName,
                            color = Color(0xFF2E7D32), // Dark Green
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}