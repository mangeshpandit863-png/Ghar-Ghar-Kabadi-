package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BusinessSettingsEntity
import com.example.data.PickupOrderEntity
import com.example.data.ScrapRateEntity
import com.example.ui.components.scrapIconForKey
import com.example.ui.theme.FreshMint
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalActions
import com.example.util.fetchCurrentGpsLocation
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookPickupScreen(
    rates: List<ScrapRateEntity>,
    settings: BusinessSettingsEntity,
    preselectedRateId: Int?,
    isSubmitting: Boolean,
    lastSubmittedOrder: PickupOrderEntity?,
    onSubmitOrder: (
        customerName: String,
        phoneNumber: String,
        selectedMaterials: String,
        approximateQuantity: String,
        address: String,
        latitude: Double?,
        longitude: Double?,
        photoUri: Uri?
    ) -> Unit,
    onClearSubmittedOrder: () -> Unit,
    onNavigateHome: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (lastSubmittedOrder != null) {
        BackHandler {
            onClearSubmittedOrder()
            onNavigateHome()
        }
        OrderConfirmationView(
            order = lastSubmittedOrder,
            settings = settings,
            onBookAnother = onClearSubmittedOrder,
            onGoHome = {
                onClearSubmittedOrder()
                onNavigateHome()
            },
            onShowMessage = onShowMessage,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var customerName by rememberSaveable { mutableStateOf("") }
    var phoneNumber by rememberSaveable { mutableStateOf("") }
    var approxQuantity by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }
    var pickedPhotoUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedIds = remember { mutableStateListOf<Int>() }

    LaunchedEffect(preselectedRateId) {
        if (preselectedRateId != null && !selectedIds.contains(preselectedRateId)) {
            selectedIds.add(preselectedRateId)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUriString = uri.toString()
        }
    }

    fun triggerGpsFetch() {
        isFetchingGps = true
        gpsError = null
        scope.launch {
            val coords = fetchCurrentGpsLocation(context)
            isFetchingGps = false
            if (coords != null) {
                latitude = coords.latitude
                longitude = coords.longitude
            } else {
                gpsError = "GPS लोकेशन प्राप्त गर्न सकिएन। कृपया फोनको Location अन गरी पुनः प्रयास गर्नुहोस्।"
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerGpsFetch()
        } else {
            gpsError = "लोकेशन अनुमति अस्वीकृत गरियो। तपाईं ठेगाना टाइप गरेर पनि अर्डर पठाउन सक्नुहुन्छ।"
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.booking_screen_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = {
                            customerName = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.customer_name_label)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_name_input")
                    )

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { input ->
                            phoneNumber = input.filter { it.isDigit() || it == '+' }.take(14)
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.customer_phone_label)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Phone, contentDescription = null)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_phone_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.select_materials_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rates.forEach { rate ->
                                val isSelected = selectedIds.contains(rate.id)
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (isSelected) selectedIds.remove(rate.id)
                                            else selectedIds.add(rate.id)
                                            validationError = null
                                        }
                                        .testTag("scrap_material_chip_${rate.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = if (isSelected) null else BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = scrapIconForKey(rate.iconKey),
                                            contentDescription = null,
                                            tint = if (isSelected) PureWhite else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${rate.nameNp} (रू ${rate.priceNpr})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = approxQuantity,
                        onValueChange = {
                            approxQuantity = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.approx_qty_label)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Scale, contentDescription = null)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("approx_qty_input")
                    )

                    // Scrap Photo Upload Section (Zero-Permission Android Photo Picker)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.scrap_photo_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val pickedUri = pickedPhotoUriString?.let { Uri.parse(it) }
                        if (pickedUri != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            ) {
                                AsyncImage(
                                    model = pickedUri,
                                    contentDescription = stringResource(R.string.cd_scrap_photo),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = { pickedPhotoUriString = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                            CircleShape
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove photo"
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("pick_photo_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (pickedUri == null) {
                                    stringResource(R.string.pick_photo_button)
                                } else {
                                    stringResource(R.string.change_photo_button)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    OutlinedTextField(
                        value = address,
                        onValueChange = {
                            address = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.address_label)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Home, contentDescription = null)
                        },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_input")
                    )

                    // Live GPS Location Card
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val hasFine = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    val hasCoarse = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasFine || hasCoarse) {
                                        triggerGpsFetch()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                enabled = !isFetchingGps,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("share_gps_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isFetchingGps) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("GPS लोकेशन खोजिँदैछ...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.GpsFixed,
                                        contentDescription = stringResource(R.string.cd_gps_icon)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.share_gps_button),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            if (latitude != null && longitude != null) {
                                val latStr = String.format(Locale.US, "%.5f", latitude)
                                val lngStr = String.format(Locale.US, "%.5f", longitude)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${stringResource(R.string.gps_captured_label)}: $latStr, $lngStr",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            ExternalActions.openGoogleMaps(
                                                context,
                                                latitude!!,
                                                longitude!!,
                                                "Pickup Location"
                                            )
                                        }
                                    ) {
                                        Text(stringResource(R.string.view_on_map))
                                    }
                                }
                            }

                            if (gpsError != null) {
                                Text(
                                    text = gpsError!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (validationError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val selectedMaterialNames = rates
                                .filter { selectedIds.contains(it.id) }
                                .joinToString(", ") { "${it.nameNp} (${it.nameEn})" }
                            val digits = phoneNumber.filter { it.isDigit() }
                            when {
                                customerName.isBlank() -> {
                                    validationError = "कृपया ग्राहकको पूरा नाम लेख्नुहोस्।"
                                }
                                digits.length < 7 -> {
                                    validationError = "कृपया सही मोबाइल नम्बर लेख्नुहोस्।"
                                }
                                selectedMaterialNames.isBlank() -> {
                                    validationError = "कृपया कम्तिमा एक कबाडी सामान छान्नुहोस्।"
                                }
                                approxQuantity.isBlank() -> {
                                    validationError = "कृपया अनुमानित परिमाण लेख्नुहोस्।"
                                }
                                address.isBlank() -> {
                                    validationError = "कृपया पिकअप गर्ने ठेगाना लेख्नुहोस्।"
                                }
                                else -> {
                                    onSubmitOrder(
                                        customerName,
                                        phoneNumber,
                                        selectedMaterialNames,
                                        approxQuantity,
                                        address,
                                        latitude,
                                        longitude,
                                        pickedPhotoUriString?.let { Uri.parse(it) }
                                    )
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("submit_order_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = PureWhite
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("पठाइँदैछ...")
                        } else {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.submit_order_button),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OrderConfirmationView(
    order: PickupOrderEntity,
    settings: BusinessSettingsEntity,
    onBookAnother: () -> Unit,
    onGoHome: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 650.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(FreshMint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
            }

            Text(
                text = stringResource(R.string.order_success_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.order_success_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "अर्डर नम्बर #${order.id}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("नाम: ${order.customerName}", style = MaterialTheme.typography.bodyLarge)
                    Text("मोबाइल: ${order.phoneNumber}", style = MaterialTheme.typography.bodyLarge)
                    Text("सामान: ${order.selectedMaterials}", style = MaterialTheme.typography.bodyMedium)
                    Text("अनुमानित परिमाण: ${order.approximateQuantity}", style = MaterialTheme.typography.bodyMedium)
                    Text("ठेगाना: ${order.address}", style = MaterialTheme.typography.bodyMedium)
                    if (order.latitude != null && order.longitude != null) {
                        Text(
                            text = "GPS: ${String.format(Locale.US, "%.5f", order.latitude)}, ${String.format(Locale.US, "%.5f", order.longitude)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Call Now Button
            Button(
                onClick = {
                    if (settings.businessPhone.isBlank()) {
                        onShowMessage("व्यापार फोन नम्बर एडमिन सेटिङबाट थप्न बाँकी छ।")
                    } else if (!ExternalActions.dialPhoneNumber(context, settings.businessPhone)) {
                        onShowMessage("फोन डायलर खोल्न सकिएन।")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("call_now_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = PureWhite
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = stringResource(R.string.cd_call_icon)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.call_now_button),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            // Order on WhatsApp Button
            Button(
                onClick = {
                    if (settings.whatsappNumber.isBlank()) {
                        onShowMessage("WhatsApp नम्बर एडमिन सेटिङबाट थप्न बाँकी छ।")
                    } else if (!ExternalActions.openWhatsAppOrder(context, settings.whatsappNumber, order)) {
                        onShowMessage("WhatsApp खोल्न सकिएन।")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("whatsapp_order_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = PureWhite
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.cd_whatsapp_icon)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.whatsapp_order_button),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBookAnother,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.book_another_button))
                }
                OutlinedButton(
                    onClick = onGoHome,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("दरभाउ हेर्नुहोस्")
                }
            }
        }
    }
}
