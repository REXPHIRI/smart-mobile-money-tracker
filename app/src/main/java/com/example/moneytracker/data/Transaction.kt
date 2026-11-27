package com.example.moneytracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey val id: Long,
    val amount: Double,
    val isIncome: Boolean,
    val category: String,
    val date: String,
    val synced: Boolean = false
)