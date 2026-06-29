package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_logs")
data class SyncLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val action: String, // e.g. "Price Update", "Stock Sync", "Order Fulfillment", "Alert"
    val details: String,
    val marketplace: String, // "All", "Myntra", "Ajio", "Amazon"
    val status: String // "Success", "Pending", "Failed", "Alert"
)
