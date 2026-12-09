package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.PickupOrderEntity

object ExternalActions {

    fun dialPhoneNumber(context: Context, phoneNumber: String): Boolean {
        val cleaned = phoneNumber.trim()
        if (cleaned.isBlank()) return false
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openWhatsAppOrder(
        context: Context,
        whatsappNumber: String,
        order: PickupOrderEntity
    ): Boolean {
        val digitsOnly = whatsappNumber.filter { it.isDigit() }
        if (digitsOnly.isBlank()) return false

        val gpsText = if (order.latitude != null && order.longitude != null) {
            "https://maps.google.com/?q=${order.latitude},${order.longitude}"
        } else {
            "उपलब्ध छैन"
        }

        val message = buildString {
            appendLine("नमस्ते घर घर कबाडी काठमाडौं नेपाल!")
            appendLine("नयाँ कबाडी पिकअप अर्डर (#${order.id}):")
            appendLine("नाम: ${order.customerName}")
            appendLine("फोन: ${order.phoneNumber}")
            appendLine("सामान: ${order.selectedMaterials}")
            appendLine("अनुमानित परिमाण: ${order.approximateQuantity}")
            appendLine("ठेगाना: ${order.address}")
            append("GPS लोकेशन: $gpsText")
        }

        val url = "https://wa.me/$digitsOnly?text=${Uri.encode(message)}"
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openGoogleMaps(context: Context, latitude: Double, longitude: Double, label: String): Boolean {
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})")
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
            true
        } catch (_: ActivityNotFoundException) {
            try {
                val webUri = Uri.parse("https://maps.google.com/?q=$latitude,$longitude")
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }
}
