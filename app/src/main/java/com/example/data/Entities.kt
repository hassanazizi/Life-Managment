package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Long, // in Tomans
    val isExpense: Boolean, // true = expense, false = income
    val category: String,
    val date: Long, // milliseconds timestamp
    val description: String,
    val paymentMethod: String // Cash, Card, Online
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val isExpense: Boolean,
    val iconName: String
)

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val dueDate: Long, // milliseconds timestamp
    val isCompleted: Boolean = false,
    val isReminderEnabled: Boolean = true,
    val recurrence: String = "None" // None, Daily, Weekly, Monthly
)

@Entity(tableName = "settings")
data class AppSetting(
    @PrimaryKey val key: String,
    val value: String
)
