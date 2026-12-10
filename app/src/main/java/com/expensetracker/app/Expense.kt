package com.expensetracker.app

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    val description: String,
    val amountCents: Long,
    val epochDay: Long,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)
