package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BusinessSettingsEntity
import com.example.data.KabadiRepository
import com.example.data.OrderStatus
import com.example.data.PickupOrderEntity
import com.example.data.ScrapRateEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KabadiViewModel(
    private val repository: KabadiRepository
) : ViewModel() {

    val scrapRates: StateFlow<List<ScrapRateEntity>> = repository.scrapRates
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val pickupOrders: StateFlow<List<PickupOrderEntity>> = repository.pickupOrders
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val businessSettings: StateFlow<BusinessSettingsEntity> = repository.businessSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BusinessSettingsEntity()
        )

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    private val _lastSubmittedOrder = MutableStateFlow<PickupOrderEntity?>(null)
    val lastSubmittedOrder: StateFlow<PickupOrderEntity?> = _lastSubmittedOrder.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _adminLoginError = MutableStateFlow<String?>(null)
    val adminLoginError: StateFlow<String?> = _adminLoginError.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun submitOrder(
        customerName: String,
        phoneNumber: String,
        selectedMaterials: String,
        approximateQuantity: String,
        address: String,
        latitude: Double?,
        longitude: Double?,
        photoUri: Uri?
    ) {
        if (_isSubmittingOrder.value) return
        viewModelScope.launch {
            _isSubmittingOrder.value = true
            try {
                val created = repository.submitPickupOrder(
                    customerName = customerName,
                    phoneNumber = phoneNumber,
                    selectedMaterials = selectedMaterials,
                    approximateQuantity = approximateQuantity,
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                    pickedPhotoUri = photoUri
                )
                _lastSubmittedOrder.value = created
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "अर्डर पठाउन समस्या भयो।"
            } finally {
                _isSubmittingOrder.value = false
            }
        }
    }

    fun clearLastSubmittedOrder() {
        _lastSubmittedOrder.value = null
    }

    fun unlockAdmin(enteredPin: String) {
        val currentPin = businessSettings.value.adminPin
        if (enteredPin.trim() == currentPin) {
            _isAdminUnlocked.value = true
            _adminLoginError.value = null
        } else {
            _adminLoginError.value = "गलत पिन! कृपया सही एडमिन पिन प्रविष्ट गर्नुहोस्।"
        }
    }

    fun clearAdminLoginError() {
        _adminLoginError.value = null
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
        _adminLoginError.value = null
    }

    fun updateRate(id: Int, newPriceNpr: Int, newUnitNp: String) {
        viewModelScope.launch {
            repository.updateScrapRate(id, newPriceNpr, newUnitNp)
            _statusMessage.value = "दरभाउ सफलतापूर्वक सुरक्षित गरियो!"
        }
    }

    fun addCustomRate(
        nameNp: String,
        nameEn: String,
        category: String,
        priceNpr: Int,
        unitNp: String
    ) {
        if (nameNp.isBlank()) return
        viewModelScope.launch {
            repository.addCustomScrapRate(nameNp, nameEn, category, priceNpr, unitNp)
            _statusMessage.value = "नयाँ कबाडी सामान थपियो!"
        }
    }

    fun updateOrderStatus(orderId: Long, newStatus: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus)
            _statusMessage.value = "अर्डर स्थिति '${newStatus.labelNp}' मा परिवर्तन गरियो।"
        }
    }

    fun updateSettings(businessPhone: String, whatsappNumber: String, adminPin: String) {
        viewModelScope.launch {
            repository.updateBusinessSettings(businessPhone, whatsappNumber, adminPin)
            _statusMessage.value = "व्यापार सेटिङ सुरक्षित गरियो!"
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    class Factory(private val repository: KabadiRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KabadiViewModel(repository) as T
        }
    }
}
