package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ScrapRateEntity::class,
        PickupOrderEntity::class,
        BusinessSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KabadiDatabase : RoomDatabase() {
    abstract fun scrapRateDao(): ScrapRateDao
    abstract fun pickupOrderDao(): PickupOrderDao
    abstract fun businessSettingsDao(): BusinessSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: KabadiDatabase? = null

        fun getInstance(context: Context): KabadiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KabadiDatabase::class.java,
                    "ghar_ghar_kabadi_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
