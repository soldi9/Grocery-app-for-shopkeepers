package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_sales")
data class DailySales(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String, // Date format: "yyyy-MM-dd"
    val cashAmount: Double,
    val onlineAmount: Double,
    val expenses: Double,
    val profit: Double
)
