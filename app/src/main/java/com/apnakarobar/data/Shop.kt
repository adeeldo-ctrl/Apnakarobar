package com.apnakarobar.data

data class Shop(
    val id: Long = 0,
    val name: String = "",
    val owner: String = "",
    val phone: String = "",
    val latitude: Double,
    val longitude: Double,
    val notes: String = "",
    val photoPath: String? = null,
    val category: String = "other",
    val totalSales: Double = 0.0,
    val totalPaid: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val balance: Double get() = (totalSales - totalPaid).coerceAtLeast(0.0)
    val displayName: String get() = name.ifBlank { "Unnamed shop" }
}
