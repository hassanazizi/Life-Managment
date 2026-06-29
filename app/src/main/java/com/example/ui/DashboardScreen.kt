package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Transaction
import com.example.data.Task
import com.example.ui.theme.ExpenseColor
import com.example.ui.theme.IncomeColor
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val transactions by viewModel.transactions.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val settingsMap by viewModel.settingsMap.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val lastSyncTime by viewModel.lastSyncTime.collectAsState()

    val lang = settingsMap["app_language"] ?: "fa"
    val isFarsi = lang == "fa"
    val userName = settingsMap["user_name"] ?: "حسن عزیزی"

    var showAddTxDialog by remember { mutableStateOf(false) }
    var isExpenseForDialog by remember { mutableStateOf(true) }
    val categories by viewModel.categories.collectAsState()

    // Calculate totals
    val totalIncome = transactions.filter { !it.isExpense }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.isExpense }.sumOf { it.amount }
    val balance = totalIncome - totalExpense

    // Filter recent transactions
    val recentTransactions = transactions.take(4)

    // Filter upcoming tasks
    val upcomingTasks = tasks.filter { !it.isCompleted }.take(3)

    // Current month expenses by category for chart
    val currentMonthExpenses = transactions
        .filter { it.isExpense }
        .groupBy { it.category }
        .mapValues { entry -> entry.value.sumOf { it.amount } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 90.dp)
    ) {
        // Welcome Banner (High Density theme)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Avatar styled circle
                    val currentAvatar = settingsMap["profile_pic"] ?: "avatar_1"
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentAvatar.startsWith("content://") || currentAvatar.startsWith("file://")) {
                            AsyncImage(
                                model = currentAvatar,
                                contentDescription = "Profile",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = when (currentAvatar) {
                                    "avatar_1" -> Icons.Default.Person
                                    "avatar_2" -> Icons.Default.Face
                                    "avatar_3" -> Icons.Default.Psychology
                                    else -> Icons.Default.AccountCircle
                                },
                                contentDescription = "Profile",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = if (isFarsi) "خوش آمدی،" else "Welcome back,",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                        Text(
                            text = userName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Sync button
                    IconButton(
                        onClick = { viewModel.triggerCloudSync() },
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .testTag("cloud_sync_button"),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = if (isSyncing) Icons.Default.Sync else Icons.Default.CloudSync,
                            contentDescription = "همگام سازی",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Notification active button from design
                    val isNotifEnabled = (settingsMap["is_notification_enabled"] ?: "true") == "true"
                    IconButton(
                        onClick = {
                            val nextState = (!isNotifEnabled).toString()
                            viewModel.saveSettingValue("is_notification_enabled", nextState)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .testTag("notification_toggle_button"),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = if (isNotifEnabled) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                            contentDescription = "نوتیفیکیشن",
                            tint = if (isNotifEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Syncing overlay banner
        if (isSyncing) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = if (isFarsi) "در حال همگام‌سازی ابری..." else "Cloud Syncing...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        } else if (lastSyncTime != null) {
            item {
                Text(
                    text = if (isFarsi) {
                        "آخرین همگام‌سازی: ${JalaliHelper.getJalaliDateTimeString(lastSyncTime!!)}"
                    } else {
                        "Last synced: ${java.text.SimpleDateFormat("yyyy/MM/dd HH:mm").format(java.util.Date(lastSyncTime!!))}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Balance Card (Material You Style matching HTML design)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("balance_card"),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF005AC1))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = if (isFarsi) "موجودی کل حساب" else "Total Account Balance",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Light
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = JalaliHelper.toPersianDigits(String.format("%,d", balance)),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 32.sp
                        )
                        Text(
                            text = if (isFarsi) "تومان" else "Toman",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Grid-style Income/Expense Row (Material You styling)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Income Item
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.1f))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color(0xFF4ADE80).copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward, // Downward indicator for receiving funds
                                    contentDescription = "درآمد",
                                    tint = Color(0xFF4ADE80),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isFarsi) "درآمد ماه" else "Month Income",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 9.sp
                                )
                                Text(
                                    text = JalaliHelper.toPersianDigits(String.format("%,d", totalIncome)),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        // Expense Item
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.1f))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color(0xFFF87171).copy(alpha = 0.2f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward, // Upward indicator for spent funds
                                    contentDescription = "مخارج",
                                    tint = Color(0xFFF87171),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isFarsi) "مخارج ماه" else "Month Expense",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 9.sp
                                )
                                Text(
                                    text = JalaliHelper.toPersianDigits(String.format("%,d", totalExpense)),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Add Income Button
                Button(
                    onClick = {
                        isExpenseForDialog = false
                        showAddTxDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_income_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF10B981), // Emerald Green
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "درآمد")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFarsi) "ثبت درآمد جدید" else "Add Income",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Add Expense Button
                Button(
                    onClick = {
                        isExpenseForDialog = true
                        showAddTxDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_expense_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444), // Crimson Red
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Remove, contentDescription = "هزینه")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFarsi) "ثبت هزینه جدید" else "Add Expense",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Charts Section
        if (currentMonthExpenses.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (isFarsi) "خلاصه هزینه‌های این ماه" else "Current Month Expenses",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        DonutChart(data = currentMonthExpenses)
                    }
                }
            }
        }

        // Recent Transactions Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isFarsi) "آخرین تراکنش‌ها" else "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = { viewModel.selectTab(1) },
                    modifier = Modifier.testTag("see_all_transactions")
                ) {
                    Text(text = if (isFarsi) "مشاهده همه" else "See All")
                }
            }
        }

        // Recent Transactions List
        if (recentTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = if (isFarsi) "هنوز هیچ تراکنشی ثبت نشده است" else "No transactions recorded yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            items(recentTransactions) { tx ->
                TransactionRow(transaction = tx, isFarsi = isFarsi, onDelete = { viewModel.deleteTransaction(tx.id) })
            }
        }

        // Upcoming Tasks Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isFarsi) "کارهای نزدیک" else "Upcoming Tasks",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = { viewModel.selectTab(2) },
                    modifier = Modifier.testTag("see_all_tasks")
                ) {
                    Text(text = if (isFarsi) "مشاهده همه" else "See All")
                }
            }
        }

        // Upcoming Tasks List
        if (upcomingTasks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = if (isFarsi) "هیچ کاری برای آینده ثبت نشده است" else "No upcoming tasks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            items(upcomingTasks) { task ->
                TaskCard(task = task, isFarsi = isFarsi, onCheckedChange = { isChecked ->
                    viewModel.updateTaskStatus(task, isChecked)
                })
            }
        }
    }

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
            },
            initialIsExpense = isExpenseForDialog
        )
    }
}

@Composable
fun getCategoryStyle(name: String, isExpense: Boolean): Pair<Color, Color> {
    if (!isExpense) {
        return Pair(Color(0xFFD1E1FF), Color(0xFF001D49))
    }
    return when (name.lowercase()) {
        "خوراک", "food", "restaurant" -> Pair(Color(0xFFFFE0B2), Color(0xFFE65100))
        "خرید", "shopping", "shopping_bag" -> Pair(Color(0xFFE8DEF8), Color(0xFF1D192B))
        "حمل و نقل", "transport", "directions_car" -> Pair(Color(0xFFE0F7FA), Color(0xFF006064))
        "قبوض", "bills", "receipt_long" -> Pair(Color(0xFFFFEBEE), Color(0xFFC62828))
        "تفریح", "entertainment", "sports_esports" -> Pair(Color(0xFFE8F5E9), Color(0xFF2E7D32))
        else -> Pair(Color(0xFFECEFF1), Color(0xFF37474F))
    }
}

@Composable
fun TransactionRow(
    transaction: Transaction,
    isFarsi: Boolean,
    onDelete: () -> Unit
) {
    val styleColors = getCategoryStyle(transaction.category, transaction.isExpense)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_row_${transaction.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Custom badge background
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(styleColors.first, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getCategoryIcon(transaction.category),
                        contentDescription = transaction.category,
                        tint = styleColors.second,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.category,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (transaction.description.isNotEmpty()) {
                        Text(
                            text = transaction.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = JalaliHelper.getJalaliDateString(transaction.date, showMonthName = true),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val amountSign = if (transaction.isExpense) "-" else "+"
                val amountColor = if (transaction.isExpense) ExpenseColor else IncomeColor
                
                Text(
                    text = JalaliHelper.toPersianDigits("$amountSign${String.format("%,d", transaction.amount)} تومان"),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TaskCard(
    task: Task,
    isFarsi: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Task Icon container matching HTML design
                val containerColor = if (task.isReminderEnabled) Color(0xFFF0F4FF) else Color(0xFFFFF0F0)
                val iconColor = if (task.isReminderEnabled) Color(0xFF005AC1) else Color(0xFFBA1A1A)
                
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(containerColor, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (task.isReminderEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = "یادآور",
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (task.description.isNotEmpty()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Event,
                            contentDescription = "زمان",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = JalaliHelper.getJalaliDateTimeString(task.dueDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (task.recurrence != "None") {
                            val recLabel = when (task.recurrence) {
                                "Daily" -> if (isFarsi) "روزانه" else "Daily"
                                "Weekly" -> if (isFarsi) "هفتگی" else "Weekly"
                                "Monthly" -> if (isFarsi) "ماهانه" else "Monthly"
                                else -> ""
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = recLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontSize = 8.sp
                                )
                            }
                        }
                    }
                }
            }

            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )
        }
    }
}

fun getCategoryIcon(name: String): ImageVector {
    return when (name.lowercase()) {
        "خوراک", "food", "restaurant" -> Icons.Default.Restaurant
        "حمل و نقل", "transport", "directions_car" -> Icons.Default.DirectionsCar
        "قبوض", "bills", "receipt_long" -> Icons.Default.ReceiptLong
        "تفریح", "entertainment", "sports_esports" -> Icons.Default.SportsEsports
        "خرید", "shopping", "shopping_bag" -> Icons.Default.ShoppingBag
        "حقوق", "salary", "payments" -> Icons.Default.Payments
        "یارانه", "bonus", "account_balance_wallet" -> Icons.Default.AccountBalanceWallet
        "سرمایه‌گذاری", "investment", "trending_up" -> Icons.Default.TrendingUp
        else -> Icons.Default.Category
    }
}
