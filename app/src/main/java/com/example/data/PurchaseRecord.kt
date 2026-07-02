package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "purchases")
data class PurchaseRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val productName: String,
    val supplierName: String,
    val quantity: Int,
    val purchasePrice: Double,
    val totalAmount: Double,
    val timestamp: Long = System.currentTimeMillis()
)
