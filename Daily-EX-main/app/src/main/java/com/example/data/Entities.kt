package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,          // Format: YYYY-MM-DD
    val time: String,          // Format: HH:MM
    val category: String,
    val description: String,
    val paidTo: String,
    val amount: Double,
    val paymentMethod: String, // UPI, Cash, Credit Card, Debit Card, Net Banking
    val notes: String = "",
    val synced: Boolean = false,
    val sheetName: String = "" // e.g. Expenses_Q2_2026
)

@Entity(tableName = "custom_categories")
data class CustomCategory(
    @PrimaryKey val name: String
)

@Entity(tableName = "app_settings")
data class AppSetting(
    @PrimaryKey val key: String,
    val value: String
)
