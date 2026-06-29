package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: String,
    val marketplace: String, // "Myntra", "Ajio", "Amazon"
    val sku: String,
    val productName: String,
    val quantity: Int,
    val price: Double,
    val customerName: String,
    val status: String, // "Pending", "Packed", "Shipped", "Delivered"
    val timestamp: Long = System.currentTimeMillis(),
    val trackingId: String = ""
)
