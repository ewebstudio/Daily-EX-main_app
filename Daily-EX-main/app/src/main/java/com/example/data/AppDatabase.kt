package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Expense::class, CustomCategory::class, AppSetting::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun customCategoryDao(): CustomCategoryDao
    abstract fun appSettingDao(): AppSettingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "daily_expense_tracker_db"
                ).addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pre-populate default categories
                        scope.launch(Dispatchers.IO) {
                            val defaultCategories = listOf(
                                "Food", "Travel", "Fuel", "Shopping", "Medical",
                                "Rent", "Electricity", "Mobile Recharge", "Internet",
                                "Education", "Entertainment", "Personal", "Other"
                            )
                            val dbInstance = getDatabase(context, scope)
                            defaultCategories.forEach { categoryName ->
                                dbInstance.customCategoryDao().insertCategory(CustomCategory(categoryName))
                            }
                            // Set default app language as English, PIN lock active = false
                            dbInstance.appSettingDao().saveSetting(AppSetting("language", "en"))
                            dbInstance.appSettingDao().saveSetting(AppSetting("theme", "light"))
                            dbInstance.appSettingDao().saveSetting(AppSetting("pin_enabled", "false"))
                            dbInstance.appSettingDao().saveSetting(AppSetting("pin_code", ""))
                            dbInstance.appSettingDao().saveSetting(AppSetting("budget_monthly", "15000.0"))
                            dbInstance.appSettingDao().saveSetting(AppSetting("is_signed_in", "false"))
                            dbInstance.appSettingDao().saveSetting(AppSetting("user_email", ""))
                            dbInstance.appSettingDao().saveSetting(AppSetting("sync_time", "Never"))
                        }
                    }
                }).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
