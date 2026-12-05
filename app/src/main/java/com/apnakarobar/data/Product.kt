package com.apnakarobar.data

data class Product(
    val id: Long = 0,
    val name: String,
    val sku: String = "",
    val unit: String = "pcs",
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val stockQuantity: Double = 0.0,
    val lowStockLevel: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean get() = stockQuantity <= lowStockLevel
}
