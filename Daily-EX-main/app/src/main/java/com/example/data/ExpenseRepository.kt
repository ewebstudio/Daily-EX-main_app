package com.example.data

import kotlinx.coroutines.flow.Flow

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val customCategoryDao: CustomCategoryDao,
    private val appSettingDao: AppSettingDao
) {
    // Expense Flow
    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()

    fun getExpensesInDateRange(startDate: String, endDate: String): Flow<List<Expense>> =
        expenseDao.getExpensesInDateRange(startDate, endDate)

    suspend fun getExpenseById(id: Long): Expense? = expenseDao.getExpenseById(id)

    suspend fun insertExpense(expense: Expense): Long = expenseDao.insertExpense(expense)

    suspend fun updateExpense(expense: Expense) = expenseDao.updateExpense(expense)

    suspend fun deleteExpense(expense: Expense) = expenseDao.deleteExpense(expense)

    suspend fun deleteExpenseById(id: Long) = expenseDao.deleteExpenseById(id)

    suspend fun getUnsyncedExpenses(): List<Expense> = expenseDao.getUnsyncedExpenses()

    suspend fun markAsSynced(id: Long, sheetName: String) = expenseDao.markAsSynced(id, sheetName)

    // Category Flow
    val allCategories: Flow<List<CustomCategory>> = customCategoryDao.getAllCategories()

    suspend fun insertCategory(category: CustomCategory) = customCategoryDao.insertCategory(category)

    suspend fun deleteCategory(name: String) = customCategoryDao.deleteCategory(name)

    // Settings
    fun getSettingFlow(key: String): Flow<AppSetting?> = appSettingDao.getSettingFlow(key)

    suspend fun getSettingValue(key: String): String? = appSettingDao.getSettingValue(key)

    suspend fun saveSetting(key: String, value: String) {
        appSettingDao.saveSetting(AppSetting(key, value))
    }
}
