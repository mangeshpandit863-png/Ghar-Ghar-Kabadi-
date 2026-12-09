package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.KabadiDatabase
import com.example.data.KabadiRepository
import com.example.data.OrderStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KabadiRepositoryTest {

    private lateinit var db: KabadiDatabase
    private lateinit var repository: KabadiRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, KabadiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = KabadiRepository(
            scrapRateDao = db.scrapRateDao(),
            pickupOrderDao = db.pickupOrderDao(),
            businessSettingsDao = db.businessSettingsDao(),
            appContext = context
        )
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `seed creates all 15 required scrap items and price updates persist`() = runTest {
        repository.ensureSeeded()
        val initialRates = repository.scrapRates.first()
        assertEquals(15, initialRates.size)
        assertTrue(initialRates.any { it.nameEn == "Newspaper" && it.nameNp == "रद्दी कागज" })
        assertTrue(initialRates.any { it.nameEn == "AC" })
        assertTrue(initialRates.any { it.nameEn == "Gas Stove" })

        val newspaper = initialRates.first { it.nameEn == "Newspaper" }
        repository.updateScrapRate(newspaper.id, 32, "प्रति केजी")
        val updatedRates = repository.scrapRates.first()
        assertEquals(32, updatedRates.first { it.id == newspaper.id }.priceNpr)
    }

    @Test
    fun `pickup order submission and admin status transitions persist`() = runTest {
        repository.ensureSeeded()
        val created = repository.submitPickupOrder(
            customerName = "राम बहादुर थापा",
            phoneNumber = "9841000000",
            selectedMaterials = "रद्दी कागज (Newspaper), फलाम (Iron)",
            approximateQuantity = "१२ केजी",
            address = "नयाँ बानेश्वर, काठमाडौं",
            latitude = 27.6915,
            longitude = 85.3420,
            pickedPhotoUri = null
        )

        repository.updateOrderStatus(created.id, OrderStatus.ACCEPTED)
        var orders = repository.pickupOrders.first()
        assertEquals(1, orders.size)
        assertEquals(OrderStatus.ACCEPTED.name, orders.first().status)

        repository.updateOrderStatus(created.id, OrderStatus.COMPLETED)
        orders = repository.pickupOrders.first()
        assertEquals(OrderStatus.COMPLETED.name, orders.first().status)
    }

    @Test
    fun `business settings phone whatsapp and pin persist`() = runTest {
        repository.ensureSeeded()
        repository.updateBusinessSettings("+9779841234567", "9779841234567", "5678")
        val saved = repository.businessSettings.first()
        assertEquals("+9779841234567", saved.businessPhone)
        assertEquals("9779841234567", saved.whatsappNumber)
        assertEquals("5678", saved.adminPin)
    }
}
