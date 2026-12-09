package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScrapRateDao {
    @Query("SELECT * FROM scrap_rates ORDER BY sortOrder ASC, id ASC")
    fun observeAllRates(): Flow<List<ScrapRateEntity>>

    @Query("SELECT COUNT(*) FROM scrap_rates")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ScrapRateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRate(item: ScrapRateEntity)

    @Update
    suspend fun updateRate(item: ScrapRateEntity)

    @Query("UPDATE scrap_rates SET priceNpr = :newPrice, unitNp = :newUnit, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePriceAndUnit(id: Int, newPrice: Int, newUnit: String, updatedAt: Long)

    @Query("DELETE FROM scrap_rates WHERE id = :id")
    suspend fun deleteRate(id: Int)
}

@Dao
interface PickupOrderDao {
    @Query("SELECT * FROM pickup_orders ORDER BY createdAt DESC")
    fun observeAllOrders(): Flow<List<PickupOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: PickupOrderEntity): Long

    @Query("SELECT * FROM pickup_orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: Long): PickupOrderEntity?

    @Query("UPDATE pickup_orders SET status = :status, updatedAt = :updatedAt WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: Long, status: String, updatedAt: Long)
}

@Dao
interface BusinessSettingsDao {
    @Query("SELECT * FROM business_settings WHERE id = 1")
    fun observeSettings(): Flow<BusinessSettingsEntity?>

    @Query("SELECT * FROM business_settings WHERE id = 1")
    suspend fun getSettingsOnce(): BusinessSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: BusinessSettingsEntity)
}
