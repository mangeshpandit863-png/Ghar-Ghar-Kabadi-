package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scrap_rates")
data class ScrapRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nameNp: String,
    val nameEn: String,
    val category: String,
    val priceNpr: Int,
    val unitNp: String,
    val iconKey: String,
    val sortOrder: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class OrderStatus(val labelNp: String) {
    PENDING("बाँकी (Pending)"),
    ACCEPTED("स्वीकृत (Accepted)"),
    COMPLETED("सम्पन्न (Completed)"),
    REJECTED("अस्वीकृत (Rejected)");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Entity(tableName = "pickup_orders")
data class PickupOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerName: String,
    val phoneNumber: String,
    val selectedMaterials: String,
    val approximateQuantity: String,
    val address: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val photoPath: String? = null,
    val status: String = OrderStatus.PENDING.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "business_settings")
data class BusinessSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessPhone: String = "",
    val whatsappNumber: String = "",
    val adminPin: String = "1234",
    val updatedAt: Long = System.currentTimeMillis()
)
