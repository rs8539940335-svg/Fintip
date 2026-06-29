package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sku: String,
    val name: String,
    val category: String,
    val description: String,
    val basePrice: Double,
    val myntraPrice: Double,
    val ajioPrice: Double,
    val amazonPrice: Double,
    val myntraStock: Int,
    val ajioStock: Int,
    val amazonStock: Int,
    val imageUrl: String,
    val autoPricingEnabled: Boolean = false
) {
    val totalStock: Int get() = myntraStock + ajioStock + amazonStock
}
