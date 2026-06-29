package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.receiver.ReminderScheduler
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val database = AppDatabase.getDatabase(context)
    private val repository = FinanceRepository(database)

    // UI States
    private val _currentTab = MutableStateFlow(0) // 0: Dashboard, 1: Transactions, 2: Tasks, 3: Settings
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // Database Flows
    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<Task>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settingsList: StateFlow<List<AppSetting>> = repository.allSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // App Preferences derived from Flow
    private val _settingsMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val settingsMap: StateFlow<Map<String, String>> = _settingsMap.asStateFlow()

    // Security & Pin State
    private val _isPinRequired = MutableStateFlow(false)
    val isPinRequired: StateFlow<Boolean> = _isPinRequired.asStateFlow()

    private val _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    // Cloud Sync State
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncTime = MutableStateFlow<Long?>(null)
    val lastSyncTime: StateFlow<Long?> = _lastSyncTime.asStateFlow()

    init {
        viewModelScope.launch {
            // Load and initialize defaults
            repository.initializeDefaults()
            
            // Sync settings map
            repository.allSettings.collect { list ->
                val map = list.associate { it.key to it.value }
                _settingsMap.value = map

                // Check PIN setup
                val pin = map["app_pin"] ?: ""
                _isPinRequired.value = pin.isNotEmpty()
                if (pin.isEmpty()) {
                    _isAuthenticated.value = true
                }
            }
        }
    }

    fun selectTab(tab: Int) {
        _currentTab.value = tab
    }

    fun authenticate(pin: String): Boolean {
        val savedPin = _settingsMap.value["app_pin"] ?: ""
        return if (savedPin == pin) {
            _isAuthenticated.value = true
            true
        } else {
            false
        }
    }

    fun lockApp() {
        if (_isPinRequired.value) {
            _isAuthenticated.value = false
        }
    }

    // Transactions API
    fun addTransaction(amount: Long, isExpense: Boolean, category: String, description: String, paymentMethod: String, customDate: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            val tx = Transaction(
                amount = amount,
                isExpense = isExpense,
                category = category,
                date = customDate,
                description = description,
                paymentMethod = paymentMethod
            )
            repository.insertTransaction(tx)
        }
    }

    fun deleteTransaction(id: Int) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    // Custom Category API
    fun addCategory(name: String, isExpense: Boolean, iconName: String = "category") {
        viewModelScope.launch {
            val cat = Category(name = name, isExpense = isExpense, iconName = iconName)
            repository.insertCategory(cat)
        }
    }

    fun deleteCategory(id: Int) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    // Tasks API
    fun addTask(title: String, description: String, dueDate: Long, isReminderEnabled: Boolean, recurrence: String) {
        viewModelScope.launch {
            val t = Task(
                title = title,
                description = description,
                dueDate = dueDate,
                isReminderEnabled = isReminderEnabled,
                recurrence = recurrence
            )
            val generatedId = repository.insertTask(t)
            val insertedTask = t.copy(id = generatedId.toInt())
            if (isReminderEnabled) {
                ReminderScheduler.scheduleReminder(context, insertedTask)
            }
        }
    }

    fun updateTaskStatus(task: Task, isCompleted: Boolean) {
        viewModelScope.launch {
            val updated = task.copy(isCompleted = isCompleted)
            repository.insertTask(updated)
            if (isCompleted) {
                ReminderScheduler.cancelReminder(context, task.id)
            } else if (task.isReminderEnabled) {
                ReminderScheduler.scheduleReminder(context, updated)
            }
        }
    }

    fun deleteTask(id: Int) {
        viewModelScope.launch {
            repository.deleteTask(id)
            ReminderScheduler.cancelReminder(context, id)
        }
    }

    // Settings API
    fun saveSettingValue(key: String, value: String) {
        viewModelScope.launch {
            repository.saveSetting(key, value)
        }
    }

    // Backup & Restore (JSON String format for copy-paste or simple share)
    fun exportBackupJson(): String {
        val txs = transactions.value
        val tsks = tasks.value
        val cats = categories.value

        val root = JSONObject()
        val txArray = JSONArray()
        for (t in txs) {
            val jo = JSONObject().apply {
                put("amount", t.amount)
                put("isExpense", t.isExpense)
                put("category", t.category)
                put("date", t.date)
                put("description", t.description)
                put("paymentMethod", t.paymentMethod)
            }
            txArray.put(jo)
        }
        root.put("transactions", txArray)

        val taskArray = JSONArray()
        for (tk in tsks) {
            val jo = JSONObject().apply {
                put("title", tk.title)
                put("description", tk.description)
                put("dueDate", tk.dueDate)
                put("isCompleted", tk.isCompleted)
                put("isReminderEnabled", tk.isReminderEnabled)
                put("recurrence", tk.recurrence)
            }
            taskArray.put(jo)
        }
        root.put("tasks", taskArray)

        val catArray = JSONArray()
        for (c in cats) {
            val jo = JSONObject().apply {
                put("name", c.name)
                put("isExpense", c.isExpense)
                put("iconName", c.iconName)
            }
            catArray.put(jo)
        }
        root.put("categories", catArray)

        return root.toString(2)
    }

    fun importBackupJson(jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr)
            val txArray = root.getJSONArray("transactions")
            val taskArray = root.getJSONArray("tasks")
            val catArray = root.getJSONArray("categories")

            val txs = mutableListOf<Transaction>()
            for (i in 0 until txArray.length()) {
                val jo = txArray.getJSONObject(i)
                txs.add(
                    Transaction(
                        amount = jo.getLong("amount"),
                        isExpense = jo.getBoolean("isExpense"),
                        category = jo.getString("category"),
                        date = jo.getLong("date"),
                        description = jo.getString("description"),
                        paymentMethod = jo.getString("paymentMethod")
                    )
                )
            }

            val tsks = mutableListOf<Task>()
            for (i in 0 until taskArray.length()) {
                val jo = taskArray.getJSONObject(i)
                tsks.add(
                    Task(
                        title = jo.getString("title"),
                        description = jo.getString("description"),
                        dueDate = jo.getLong("dueDate"),
                        isCompleted = jo.getBoolean("isCompleted"),
                        isReminderEnabled = jo.getBoolean("isReminderEnabled"),
                        recurrence = jo.optString("recurrence", "None")
                    )
                )
            }

            val cats = mutableListOf<Category>()
            for (i in 0 until catArray.length()) {
                val jo = catArray.getJSONObject(i)
                cats.add(
                    Category(
                        name = jo.getString("name"),
                        isExpense = jo.getBoolean("isExpense"),
                        iconName = jo.getString("iconName")
                    )
                )
            }

            viewModelScope.launch {
                repository.importData(txs, tsks, cats)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    // Cloud Sync Simulation
    fun triggerCloudSync() {
        if (_isSyncing.value) return
        _isSyncing.value = true
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000) // Visual progress delay
            _lastSyncTime.value = System.currentTimeMillis()
            _isSyncing.value = false
        }
    }
}
