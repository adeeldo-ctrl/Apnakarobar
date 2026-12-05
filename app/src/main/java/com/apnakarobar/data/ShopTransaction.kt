package com.apnakarobar.data

data class ShopTransaction(
    val id: Long,
    val shopId: Long,
    val type: String,
    val amount: Double,
    val quantity: Double,
    val unitPrice: Double,
    val note: String,
    val createdAt: Long
)
