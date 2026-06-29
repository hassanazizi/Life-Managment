package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Category
import com.example.data.Transaction
import com.example.ui.theme.ExpenseColor
import com.example.ui.theme.IncomeColor
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val settingsMap by viewModel.settingsMap.collectAsState()

    val isFarsi = (settingsMap["app_language"] ?: "fa") == "fa"

    var selectedFilter by remember { mutableStateOf(0) } // 0: All, 1: Expenses, 2: Incomes
    var reportPeriod by remember { mutableStateOf(0) } // 0: All, 1: Daily, 2: Weekly, 3: Monthly

    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddCatDialog by remember { mutableStateOf(false) }

    // Filtering logic
    val now = System.currentTimeMillis()
    val filteredTransactions = transactions.filter { tx ->
        // Apply filter (All/Expense/Income)
        val matchesType = when (selectedFilter) {
            1 -> tx.isExpense
            2 -> !tx.isExpense
            else -> true
        }

        // Apply Report Period limit
        when (reportPeriod) {
            1 -> { // Daily (today)
                val cal = Calendar.getInstance()
                cal.timeInMillis = now
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                tx.date >= cal.timeInMillis && matchesType
            }
            2 -> { // Weekly (last 7 days)
                val cal = Calendar.getInstance()
                cal.timeInMillis = now
                cal.add(Calendar.DAY_OF_YEAR, -7)
                tx.date >= cal.timeInMillis && matchesType
            }
            3 -> { // Monthly (last 30 days)
                val cal = Calendar.getInstance()
                cal.timeInMillis = now
                cal.add(Calendar.DAY_OF_YEAR, -30)
                tx.date >= cal.timeInMillis && matchesType
            }
            else -> matchesType // All Time
        }
    }

    // Totals for the current filtered list
    val totalIncome = filteredTransactions.filter { !it.isExpense }.sumOf { it.amount }
    val totalExpense = filteredTransactions.filter { it.isExpense }.sumOf { it.amount }
    val balance = totalIncome - totalExpense

    // Top Expense Category calculation
    val topExpenseCategory = filteredTransactions
        .filter { it.isExpense }
        .groupBy { it.category }
        .maxByOrNull { entry -> entry.value.sumOf { it.amount } }
        ?.key ?: (if (isFarsi) "نامشخص" else "N/A")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 90.dp)
    ) {
        // Headers & Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isFarsi) "مدیریت مخارج و تراکنش‌ها" else "Transaction Manager",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { showAddCatDialog = true },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .testTag("add_category_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Category,
                            contentDescription = "افزودن دسته",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Button(
                        onClick = { showAddTxDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_transaction_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "جدید")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = if (isFarsi) "تراکنش جدید" else "New Tx")
                    }
                }
            }
        }

        // Filters UI
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Period Filters
                val periods = if (isFarsi) {
                    listOf("همه", "روزانه", "هفتگی", "ماهانه")
                } else {
                    listOf("All", "Daily", "Weekly", "Monthly")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    periods.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = reportPeriod == idx,
                            onClick = { reportPeriod = idx },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("period_filter_$idx")
                        )
                    }
                }

                // Type Filters (All, Expenses, Incomes)
                val types = if (isFarsi) {
                    listOf("همه تراکنش‌ها", "فقط هزینه‌ها", "فقط درآمدها")
                } else {
                    listOf("All", "Expenses", "Incomes")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    types.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedFilter == idx,
                            onClick = { selectedFilter = idx },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("type_filter_$idx")
                        )
                    }
                }
            }
        }

        // Summary Stats block
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isFarsi) "خلاصه دوره انتخابی" else "Period Summary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (isFarsi) "کل درآمد" else "Total Income",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = JalaliHelper.toPersianDigits(String.format("%,d T", totalIncome)),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = IncomeColor
                            )
                        }

                        Column {
                            Text(
                                text = if (isFarsi) "کل مخارج" else "Total Expenses",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = JalaliHelper.toPersianDigits(String.format("%,d T", totalExpense)),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseColor
                            )
                        }

                        Column {
                            Text(
                                text = if (isFarsi) "بیشترین هزینه" else "Top Expense",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = topExpenseCategory,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Charts Visualizers
        if (filteredTransactions.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (isFarsi) "نمودار مخارج دوره" else "Expense Category Distribution",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        
                        val expenseMap = filteredTransactions
                            .filter { it.isExpense }
                            .groupBy { it.category }
                            .mapValues { entry -> entry.value.sumOf { it.amount } }

                        DonutChart(data = expenseMap)
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (isFarsi) "روند زمانی مخارج" else "Daily Spending Trend",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        // Build last 5 transactions trends or last 5 days
                        val last5Txs = filteredTransactions.filter { it.isExpense }.take(5).reversed()
                        val amounts = last5Txs.map { it.amount }
                        val dates = last5Txs.map { JalaliHelper.getJalaliDateString(it.date).substring(5) } // Show MM/DD only

                        SimpleBarChart(
                            dataList = amounts,
                            labels = dates,
                            barColor = ExpenseColor
                        )
                    }
                }
            }
        }

        // List Header
        item {
            Text(
                text = if (isFarsi) "تراکنش‌های فیلتر شده" else "Filtered Transactions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Transactions List
        if (filteredTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = if (isFarsi) "هیچ تراکنشی در این بازه یافت نشد" else "No transactions in this period",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(filteredTransactions) { tx ->
                TransactionRow(
                    transaction = tx,
                    isFarsi = isFarsi,
                    onDelete = { viewModel.deleteTransaction(tx.id) }
                )
            }
        }
    }

    // 1. Add Transaction Dialog
    if (showAddTxDialog) {
        AddTxDialog(
            categories = categories,
            isFarsi = isFarsi,
            onDismiss = { showAddTxDialog = false },
            onSave = { amount, isExp, category, desc, payMethod ->
                viewModel.addTransaction(amount, isExp, category, desc, payMethod)
                showAddTxDialog = false
            },
            onAddCategory = { name, isExp ->
                viewModel.addCategory(name, isExp)
            }
        )
    }

    // 2. Add Category Dialog
    if (showAddCatDialog) {
        AddCatDialog(
            isFarsi = isFarsi,
            onDismiss = { showAddCatDialog = false },
            onSave = { name, isExp ->
                viewModel.addCategory(name, isExp)
                showAddCatDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTxDialog(
    categories: List<Category>,
    isFarsi: Boolean,
    onDismiss: () -> Unit,
    onSave: (Long, Boolean, String, String, String) -> Unit,
    onAddCategory: (String, Boolean) -> Unit,
    initialIsExpense: Boolean = true
) {
    var amountStr by remember { mutableStateOf("") }
    var isExpense by remember { mutableStateOf(initialIsExpense) }
    var selectedCategory by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("کارت") } // کارت, نقدی, آنلاین
    var showInlineAddCat by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }

    var amountError by remember { mutableStateOf("") }
    var categoryError by remember { mutableStateOf("") }

    val filteredCats = categories.filter { it.isExpense == isExpense }

    // Auto select first category if empty
    LaunchedEffect(isExpense, filteredCats) {
        if (filteredCats.isNotEmpty()) {
            selectedCategory = filteredCats.first().name
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("add_tx_dialog")
        ) {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isFarsi) "ثبت تراکنش جدید" else "Add New Transaction",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                // Expense / Income switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { isExpense = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isExpense) ExpenseColor else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isExpense) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("switch_expense"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = if (isFarsi) "هزینه" else "Expense")
                    }

                    Button(
                        onClick = { isExpense = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isExpense) IncomeColor else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (!isExpense) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("switch_income"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = if (isFarsi) "درآمد" else "Income")
                    }
                }

                // Amount text field
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = {
                        amountStr = it
                        amountError = ""
                    },
                    label = { Text(if (isFarsi) "مبلغ به تومان" else "Amount (Toman)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = amountError.isNotEmpty(),
                    supportingText = { if (amountError.isNotEmpty()) Text(amountError) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_amount_input")
                )

                // Category selector
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isFarsi) "دسته‌بندی" else "Category",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Inline add category toggle
                        Text(
                            text = if (showInlineAddCat) {
                                if (isFarsi) "لغو" else "Cancel"
                            } else {
                                if (isFarsi) "+ ساخت دسته جدید" else "+ New Category"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { showInlineAddCat = !showInlineAddCat }
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (showInlineAddCat) {
                        // Inline Category Creator Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newCatName,
                                onValueChange = { newCatName = it },
                                label = { Text(if (isFarsi) "نام دسته جدید" else "New Category") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                textStyle = MaterialTheme.typography.bodyMedium
                            )

                            Button(
                                onClick = {
                                    if (newCatName.trim().isNotEmpty()) {
                                        onAddCategory(newCatName.trim(), isExpense)
                                        selectedCategory = newCatName.trim()
                                        newCatName = ""
                                        showInlineAddCat = false
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (isFarsi) "ثبت" else "Add")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (filteredCats.isEmpty()) {
                        Text(
                            text = if (isFarsi) "هیچ دسته‌ای موجود نیست. لطفا یکی بسازید." else "No categories available.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    } else {
                        // Horizontal scroll of categories
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .height(50.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filteredCats.forEach { cat ->
                                val selected = selectedCategory == cat.name
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { selectedCategory = cat.name }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("category_chip_${cat.name}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat.name,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Payment Method Selector
                Column {
                    Text(
                        text = if (isFarsi) "روش پرداخت" else "Payment Method",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val methods = if (isFarsi) {
                        listOf("کارت", "نقدی", "آنلاین")
                    } else {
                        listOf("Card", "Cash", "Online")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        methods.forEach { method ->
                            val selected = paymentMethod == method
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { paymentMethod = method }
                                    .padding(vertical = 10.dp)
                                    .testTag("pay_method_$method"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = method,
                                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isFarsi) "توضیحات (اختیاری)" else "Description (Optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_description_input")
                )

                // Dialog Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_cancel_button")
                    ) {
                        Text(text = if (isFarsi) "انصراف" else "Cancel")
                    }

                    Button(
                        onClick = {
                            val amount = amountStr.toLongOrNull()
                            if (amount == null || amount <= 0) {
                                amountError = if (isFarsi) "مبلغ نامعتبر است" else "Invalid amount"
                                return@Button
                            }
                            if (selectedCategory.isEmpty()) {
                                categoryError = if (isFarsi) "دسته‌بندی الزامی است" else "Category is required"
                                return@Button
                            }
                            onSave(amount, isExpense, selectedCategory, description, paymentMethod)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_save_button")
                    ) {
                        Text(text = if (isFarsi) "ذخیره" else "Save")
                    }
                }
            }
        }
    }
}

@Composable
fun AddCatDialog(
    isFarsi: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    var catName by remember { mutableStateOf("") }
    var isExpense by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("add_cat_dialog")
        ) {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isFarsi) "افزودن دسته‌بندی جدید" else "Add Custom Category",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                // Name field
                OutlinedTextField(
                    value = catName,
                    onValueChange = {
                        catName = it
                        errorText = ""
                    },
                    label = { Text(if (isFarsi) "نام دسته‌بندی" else "Category Name") },
                    isError = errorText.isNotEmpty(),
                    supportingText = { if (errorText.isNotEmpty()) Text(errorText) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cat_name_input")
                )

                // Type switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { isExpense = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isExpense) ExpenseColor else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isExpense) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = if (isFarsi) "مخارج" else "Expense")
                    }

                    Button(
                        onClick = { isExpense = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isExpense) IncomeColor else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (!isExpense) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = if (isFarsi) "درآمد" else "Income")
                    }
                }

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cat_cancel_button")
                    ) {
                        Text(text = if (isFarsi) "انصراف" else "Cancel")
                    }

                    Button(
                        onClick = {
                            if (catName.trim().isEmpty()) {
                                errorText = if (isFarsi) "نام دسته الزامی است" else "Category name required"
                                return@Button
                            }
                            onSave(catName.trim(), isExpense)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cat_save_button")
                    ) {
                        Text(text = if (isFarsi) "ذخیره" else "Save")
                    }
                }
            }
        }
    }
}
