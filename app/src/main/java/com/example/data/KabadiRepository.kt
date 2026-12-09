package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class KabadiRepository(
    private val scrapRateDao: ScrapRateDao,
    private val pickupOrderDao: PickupOrderDao,
    private val businessSettingsDao: BusinessSettingsDao,
    private val appContext: Context
) {
    private val seedMutex = Mutex()

    val scrapRates: Flow<List<ScrapRateEntity>> = scrapRateDao.observeAllRates()

    val pickupOrders: Flow<List<PickupOrderEntity>> = pickupOrderDao.observeAllOrders()

    val businessSettings: Flow<BusinessSettingsEntity> =
        businessSettingsDao.observeSettings().map { it ?: BusinessSettingsEntity() }

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            withContext(Dispatchers.IO) {
                if (scrapRateDao.getCount() == 0) {
                    scrapRateDao.insertAll(defaultScrapRates())
                }
                if (businessSettingsDao.getSettingsOnce() == null) {
                    businessSettingsDao.upsertSettings(BusinessSettingsEntity())
                }
            }
        }
    }

    suspend fun updateScrapRate(id: Int, newPriceNpr: Int, newUnitNp: String) {
        withContext(Dispatchers.IO) {
            scrapRateDao.updatePriceAndUnit(
                id = id,
                newPrice = newPriceNpr.coerceAtLeast(0),
                newUnit = newUnitNp.ifBlank { "प्रति केजी" },
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun addCustomScrapRate(
        nameNp: String,
        nameEn: String,
        category: String,
        priceNpr: Int,
        unitNp: String
    ) {
        withContext(Dispatchers.IO) {
            val nextOrder = scrapRateDao.getCount() + 1
            scrapRateDao.insertRate(
                ScrapRateEntity(
                    nameNp = nameNp.trim(),
                    nameEn = nameEn.trim().ifBlank { nameNp.trim() },
                    category = category,
                    priceNpr = priceNpr.coerceAtLeast(0),
                    unitNp = unitNp.ifBlank { "प्रति केजी" },
                    iconKey = "other",
                    sortOrder = nextOrder
                )
            )
        }
    }

    suspend fun submitPickupOrder(
        customerName: String,
        phoneNumber: String,
        selectedMaterials: String,
        approximateQuantity: String,
        address: String,
        latitude: Double?,
        longitude: Double?,
        pickedPhotoUri: Uri?
    ): PickupOrderEntity = withContext(Dispatchers.IO) {
        val savedPhotoPath = pickedPhotoUri?.let { copyPhotoToInternalStorage(it) }
        val now = System.currentTimeMillis()
        val order = PickupOrderEntity(
            customerName = customerName.trim(),
            phoneNumber = phoneNumber.trim(),
            selectedMaterials = selectedMaterials.trim(),
            approximateQuantity = approximateQuantity.trim(),
            address = address.trim(),
            latitude = latitude,
            longitude = longitude,
            photoPath = savedPhotoPath,
            status = OrderStatus.PENDING.name,
            createdAt = now,
            updatedAt = now
        )
        val generatedId = pickupOrderDao.insertOrder(order)
        order.copy(id = generatedId)
    }

    suspend fun updateOrderStatus(orderId: Long, status: OrderStatus) {
        withContext(Dispatchers.IO) {
            pickupOrderDao.updateOrderStatus(
                orderId = orderId,
                status = status.name,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun updateBusinessSettings(
        businessPhone: String,
        whatsappNumber: String,
        adminPin: String
    ) {
        withContext(Dispatchers.IO) {
            val existing = businessSettingsDao.getSettingsOnce() ?: BusinessSettingsEntity()
            businessSettingsDao.upsertSettings(
                existing.copy(
                    businessPhone = businessPhone.trim(),
                    whatsappNumber = whatsappNumber.trim(),
                    adminPin = adminPin.trim().ifBlank { existing.adminPin },
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun copyPhotoToInternalStorage(sourceUri: Uri): String? {
        return try {
            val photosDir = File(appContext.filesDir, "scrap_photos").apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(photosDir, "scrap_${UUID.randomUUID()}.jpg")
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun defaultScrapRates(): List<ScrapRateEntity> = listOf(
            ScrapRateEntity(
                nameNp = "रद्दी कागज",
                nameEn = "Newspaper",
                category = "कागज",
                priceNpr = 25,
                unitNp = "प्रति केजी",
                iconKey = "newspaper",
                sortOrder = 1
            ),
            ScrapRateEntity(
                nameNp = "पुरानी किताबें",
                nameEn = "Old Books",
                category = "कागज",
                priceNpr = 22,
                unitNp = "प्रति केजी",
                iconKey = "book",
                sortOrder = 2
            ),
            ScrapRateEntity(
                nameNp = "फलाम",
                nameEn = "Iron",
                category = "धातु",
                priceNpr = 55,
                unitNp = "प्रति केजी",
                iconKey = "iron",
                sortOrder = 3
            ),
            ScrapRateEntity(
                nameNp = "तामा",
                nameEn = "Copper",
                category = "धातु",
                priceNpr = 850,
                unitNp = "प्रति केजी",
                iconKey = "copper",
                sortOrder = 4
            ),
            ScrapRateEntity(
                nameNp = "पित्तल",
                nameEn = "Brass",
                category = "धातु",
                priceNpr = 580,
                unitNp = "प्रति केजी",
                iconKey = "brass",
                sortOrder = 5
            ),
            ScrapRateEntity(
                nameNp = "जस्ता",
                nameEn = "Tin",
                category = "धातु",
                priceNpr = 42,
                unitNp = "प्रति केजी",
                iconKey = "tin",
                sortOrder = 6
            ),
            ScrapRateEntity(
                nameNp = "प्लास्टिक",
                nameEn = "Plastic",
                category = "प्लास्टिक र सिसा",
                priceNpr = 25,
                unitNp = "प्रति केजी",
                iconKey = "plastic",
                sortOrder = 7
            ),
            ScrapRateEntity(
                nameNp = "बोतल",
                nameEn = "Plastic Bottles",
                category = "प्लास्टिक र सिसा",
                priceNpr = 30,
                unitNp = "प्रति केजी",
                iconKey = "bottle",
                sortOrder = 8
            ),
            ScrapRateEntity(
                nameNp = "सिसा",
                nameEn = "Glass",
                category = "प्लास्टिक र सिसा",
                priceNpr = 8,
                unitNp = "प्रति केजी",
                iconKey = "glass",
                sortOrder = 9
            ),
            ScrapRateEntity(
                nameNp = "पंखा",
                nameEn = "Old Fan",
                category = "इलेक्ट्रोनिक्स र उपकरण",
                priceNpr = 250,
                unitNp = "प्रति गोटा",
                iconKey = "fan",
                sortOrder = 10
            ),
            ScrapRateEntity(
                nameNp = "AC",
                nameEn = "AC",
                category = "इलेक्ट्रोनिक्स र उपकरण",
                priceNpr = 3500,
                unitNp = "प्रति गोटा",
                iconKey = "ac",
                sortOrder = 11
            ),
            ScrapRateEntity(
                nameNp = "फ्रिज",
                nameEn = "Refrigerator",
                category = "इलेक्ट्रोनिक्स र उपकरण",
                priceNpr = 1800,
                unitNp = "प्रति गोटा",
                iconKey = "fridge",
                sortOrder = 12
            ),
            ScrapRateEntity(
                nameNp = "Cooler",
                nameEn = "Cooler",
                category = "इलेक्ट्रोनिक्स र उपकरण",
                priceNpr = 1200,
                unitNp = "प्रति गोटा",
                iconKey = "cooler",
                sortOrder = 13
            ),
            ScrapRateEntity(
                nameNp = "ग्यास चुलो",
                nameEn = "Gas Stove",
                category = "इलेक्ट्रोनिक्स र उपकरण",
                priceNpr = 300,
                unitNp = "प्रति गोटा",
                iconKey = "stove",
                sortOrder = 14
            ),
            ScrapRateEntity(
                nameNp = "अन्य कबाडी सामान",
                nameEn = "Other Scrap Items",
                category = "अन्य",
                priceNpr = 15,
                unitNp = "प्रति केजी",
                iconKey = "other",
                sortOrder = 15
            )
        )
    }
}
