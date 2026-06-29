package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FinanceRepository(private val db: AppDatabase) {
    val allTransactions: Flow<List<Transaction>> = db.transactionDao().getAllTransactions()
    val allCategories: Flow<List<Category>> = db.categoryDao().getAllCategories()
    val allTasks: Flow<List<Task>> = db.taskDao().getAllTasks()
    val allSettings: Flow<List<AppSetting>> = db.settingDao().getAllSettings()

    suspend fun insertTransaction(transaction: Transaction) {
        db.transactionDao().insertTransaction(transaction)
    }

    suspend fun deleteTransaction(id: Int) {
        db.transactionDao().deleteTransaction(id)
    }

    suspend fun insertCategory(category: Category) {
        db.categoryDao().insertCategory(category)
    }

    suspend fun deleteCategory(id: Int) {
        db.categoryDao().deleteCategory(id)
    }

    suspend fun insertTask(task: Task): Long {
        return db.taskDao().insertTask(task)
    }

    suspend fun deleteTask(id: Int) {
        db.taskDao().deleteTask(id)
    }

    suspend fun getTaskById(id: Int): Task? {
        return db.taskDao().getTaskById(id)
    }

    suspend fun getSetting(key: String): String? {
        return db.settingDao().getSetting(key)?.value
    }

    suspend fun saveSetting(key: String, value: String) {
        db.settingDao().insertSetting(AppSetting(key, value))
    }

    suspend fun initializeDefaults() {
        // Initialize Default Categories if empty
        val categories = allCategories.first()
        if (categories.isEmpty()) {
            val defaultCategories = listOf(
                // Expense categories
                Category(name = "خوراک", isExpense = true, iconName = "restaurant"),
                Category(name = "حمل و نقل", isExpense = true, iconName = "directions_car"),
                Category(name = "قبوض", isExpense = true, iconName = "receipt_long"),
                Category(name = "تفریح", isExpense = true, iconName = "sports_esports"),
                Category(name = "خرید", isExpense = true, iconName = "shopping_bag"),
                Category(name = "سایر", isExpense = true, iconName = "more_horiz"),
                
                // Income categories
                Category(name = "حقوق", isExpense = false, iconName = "payments"),
                Category(name = "یارانه", isExpense = false, iconName = "account_balance_wallet"),
                Category(name = "سرمایه‌گذاری", isExpense = false, iconName = "trending_up"),
                Category(name = "سایر", isExpense = false, iconName = "add")
            )
            for (cat in defaultCategories) {
                db.categoryDao().insertCategory(cat)
            }
        }

        // Initialize Settings
        val settingsMap = mapOf(
            "user_name" to "",
            "profile_pic" to "avatar_1",
            "is_notification_enabled" to "true",
            "app_language" to "fa",
            "app_theme" to "light",
            "app_pin" to "",
            "default_reminder_hour" to "9",
            "default_reminder_minute" to "0"
        )
        for ((k, v) in settingsMap) {
            if (db.settingDao().getSetting(k) == null) {
                db.settingDao().insertSetting(AppSetting(k, v))
            }
        }
    }

    suspend fun importData(transactions: List<Transaction>, tasks: List<Task>, categories: List<Category>) {
        db.transactionDao().clearAllTransactions()
        db.taskDao().clearAllTasks()
        db.categoryDao().clearAllCategories()

        for (t in transactions) {
            db.transactionDao().insertTransaction(t.copy(id = 0))
        }
        for (t in tasks) {
            db.taskDao().insertTask(t.copy(id = 0))
        }
        for (c in categories) {
            db.categoryDao().insertCategory(c.copy(id = 0))
        }
    }
}
