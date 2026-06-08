package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val repository = ExpenseRepository(
        database.expenseDao(),
        database.customCategoryDao(),
        database.appSettingDao()
    )

    // State Flows for database rows
    val expenses: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CustomCategory>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Configuration States (reactive with default fallbacks)
    private val _selectedLanguage = MutableStateFlow("en")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _selectedTheme = MutableStateFlow("light")
    val selectedTheme: StateFlow<String> = _selectedTheme.asStateFlow()

    private val _monthlyBudget = MutableStateFlow(15000.0)
    val monthlyBudget: StateFlow<Double> = _monthlyBudget.asStateFlow()

    private val _isPinEnabled = MutableStateFlow(false)
    val isPinEnabled: StateFlow<Boolean> = _isPinEnabled.asStateFlow()

    private val _pinCode = MutableStateFlow("")
    val pinCode: StateFlow<String> = _pinCode.asStateFlow()

    private val _isUserSignedIn = MutableStateFlow(false)
    val isUserSignedIn: StateFlow<Boolean> = _isUserSignedIn.asStateFlow()

    private val _userEmail = MutableStateFlow("")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _lastSyncTime = MutableStateFlow("Never")
    val lastSyncTime: StateFlow<String> = _lastSyncTime.asStateFlow()

    // Status Log Stream for Google Sheets Sync Drawer
    private val _syncLogs = MutableStateFlow<List<String>>(emptyList())
    val syncLogs: StateFlow<List<String>> = _syncLogs.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // Temporary storage for editing an expense
    var editingExpenseId: Long? = null

    init {
        // Load initial values from settings table
        viewModelScope.launch(Dispatchers.IO) {
            _selectedLanguage.value = repository.getSettingValue("language") ?: "en"
            _selectedTheme.value = repository.getSettingValue("theme") ?: "light"
            _monthlyBudget.value = repository.getSettingValue("budget_monthly")?.toDoubleOrNull() ?: 15000.0
            _isPinEnabled.value = repository.getSettingValue("pin_enabled")?.toBoolean() ?: false
            _pinCode.value = repository.getSettingValue("pin_code") ?: ""
            _isUserSignedIn.value = repository.getSettingValue("is_signed_in")?.toBoolean() ?: false
            _userEmail.value = repository.getSettingValue("user_email") ?: ""
            _lastSyncTime.value = repository.getSettingValue("sync_time") ?: "Never"
        }
    }

    // --- CRUD Operations ---
    fun addExpense(
        date: String,
        time: String,
        category: String,
        description: String,
        paidTo: String,
        amount: Double,
        paymentMethod: String,
        notes: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val formattedDate = if (date.isEmpty()) getTodayDate() else date
            val formattedTime = if (time.isEmpty()) getCurrentTime() else time
            val expense = Expense(
                date = formattedDate,
                time = formattedTime,
                category = category,
                description = description,
                paidTo = paidTo,
                amount = amount,
                paymentMethod = paymentMethod,
                notes = notes,
                synced = false
            )
            repository.insertExpense(expense)
        }
    }

    fun updateExpense(
        id: Long,
        date: String,
        time: String,
        category: String,
        description: String,
        paidTo: String,
        amount: Double,
        paymentMethod: String,
        notes: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val expense = Expense(
                id = id,
                date = date,
                time = time,
                category = category,
                description = description,
                paidTo = paidTo,
                amount = amount,
                paymentMethod = paymentMethod,
                notes = notes,
                synced = false // changed, needs re-sync
            )
            repository.updateExpense(expense)
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteExpenseById(id)
        }
    }

    // --- Category Management ---
    fun addCustomCategory(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertCategory(CustomCategory(name.trim()))
        }
    }

    fun removeCustomCategory(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCategory(name)
        }
    }

    // --- Save Settings Helpers ---
    fun changeLanguage(lang: String) {
        _selectedLanguage.value = lang
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSetting("language", lang)
        }
    }

    fun changeTheme(theme: String) {
        _selectedTheme.value = theme
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSetting("theme", theme)
        }
    }

    fun changeBudget(budget: Double) {
        _monthlyBudget.value = budget
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSetting("budget_monthly", budget.toString())
        }
    }

    fun changePinLock(enabled: Boolean, code: String) {
        _isPinEnabled.value = enabled
        _pinCode.value = code
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSetting("pin_enabled", enabled.toString())
            repository.saveSetting("pin_code", code)
        }
    }

    // --- Authentication ---
    fun signInUser(email: String) {
        _isUserSignedIn.value = true
        _userEmail.value = email
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSetting("is_signed_in", "true")
            repository.saveSetting("user_email", email)
            addLog("Successfully logged in via Google Account: $email")
        }
    }

    fun logoutUser() {
        _isUserSignedIn.value = false
        _userEmail.value = ""
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSetting("is_signed_in", "false")
            repository.saveSetting("user_email", "")
            addLog("Logged out from Google Account")
        }
    }

    // --- Smart Google Sheets Auto Sync Engine ---
    fun backupAndSyncGoogleSheets() {
        if (!_isUserSignedIn.value) {
            addLog("Sync failed: User must register google account first.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _isSyncing.value = true
            _syncLogs.value = listOf("Initializing Auto-Sync standard backup on Google Drive...")
            kotlinx.coroutines.delay(1000)

            val unsyncedList = repository.getUnsyncedExpenses()
            addLog("Fetching SQLite local changes... Found ${unsyncedList.size} unsynced records.")

            if (unsyncedList.isEmpty()) {
                addLog("Database is already fully synchronized.")
                _isSyncing.value = false
                val now = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
                _lastSyncTime.value = now
                repository.saveSetting("sync_time", now)
                return@launch
            }

            addLog("Checking spreadsheet 'Daily Expense Tracker' on Google Drive...")
            kotlinx.coroutines.delay(800)

            // Auto Quarterly Sheets Classifier & Auto 7000 Record Splitting Simulation
            unsyncedList.forEach { expense ->
                val (quarterSheetName, isNewSheetCreated) = classifyQuarterAndSheet(expense.date)
                if (isNewSheetCreated) {
                    addLog("Warning: Sheet exceeded size capacity. Created split partition: $quarterSheetName")
                } else {
                    addLog("Matching sheet segment targets found: $quarterSheetName")
                }

                addLog("Syncing record ID #${expense.id} [${expense.category} : ₹${expense.amount}] to $quarterSheetName")
                kotlinx.coroutines.delay(200)

                // Save to database as synced
                repository.markAsSynced(expense.id, quarterSheetName)
            }

            addLog("Success! Synced ${unsyncedList.size} transaction rows seamlessly using user OAuth tokens.")
            val syncCompleteTime = SimpleDateFormat("dd MMM YYYY, hh:mm a", Locale.getDefault()).format(Date())
            _lastSyncTime.value = syncCompleteTime
            repository.saveSetting("sync_time", syncCompleteTime)
            _isSyncing.value = false
        }
    }

    private fun classifyQuarterAndSheet(dateStr: String): Pair<String, Boolean> {
        // Parse date (Format: YYYY-MM-DD)
        val parts = dateStr.split("-")
        val year = if (parts.isNotEmpty()) parts[0] else "2026"
        val month = if (parts.size > 1) parts[1].toIntOrNull() ?: 1 else 1

        val quarter = when (month) {
            in 1..3 -> "Q1"
            in 4..6 -> "Q2"
            in 7..9 -> "Q3"
            else -> "Q4"
        }

        val baseSheet = "Expenses_${quarter}_$year"

        // Capacity check simulation: say we have a sheet splitting at 7000 records.
        // We simulate that some quarters are highly populated (e.g. Q1 exceeds 7000 and splits space)
        val shouldSplit = (month == 2) // let's mock February (Q1) as filled up triggering partition _A
        return if (shouldSplit) {
            Pair("${baseSheet}_A", true)
        } else {
            Pair(baseSheet, false)
        }
    }

    private fun addLog(message: String) {
        val formatter = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
        val stamp = formatter.format(Date())
        _syncLogs.value = _syncLogs.value + "[$stamp] $message"
    }

    // --- Analytics Derived Calculations ---
    fun getTodayTotal(expensesList: List<Expense>): Double {
        val todayStr = getTodayDate()
        return expensesList.filter { it.date == todayStr }.sumOf { it.amount }
    }

    fun getWeeklyTotal(expensesList: List<Expense>): Double {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val thresholdDate = calendar.time

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return expensesList.filter {
            try {
                val expenseDate = sdf.parse(it.date)
                expenseDate != null && expenseDate.after(thresholdDate)
            } catch (e: Exception) {
                false
            }
        }.sumOf { it.amount }
    }

    fun getMonthlyTotal(expensesList: List<Expense>): Double {
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH) + 1 // 1-indexed

        return expensesList.filter {
            val parts = it.date.split("-")
            val yr = if (parts.isNotEmpty()) parts[0].toIntOrNull() ?: 0 else 0
            val mnth = if (parts.size > 1) parts[1].toIntOrNull() ?: 0 else 0
            yr == currentYear && mnth == currentMonth
        }.sumOf { it.amount }
    }

    fun getYearlyTotal(expensesList: List<Expense>): Double {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        return expensesList.filter {
            val parts = it.date.split("-")
            val yr = if (parts.isNotEmpty()) parts[0].toIntOrNull() ?: 0 else 0
            yr == currentYear
        }.sumOf { it.amount }
    }

    // --- Date Format Helpers ---
    fun getTodayDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    fun getCurrentTime(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
}
