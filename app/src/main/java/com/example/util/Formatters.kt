package com.example.util

import android.content.Context
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.BusinessIcon
import com.example.data.model.ProductIcon
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatMoney(amount: Double, symbol: String = "$"): String {
    val formatter = NumberFormat.getNumberInstance(Locale("es", "MX")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "$symbol${formatter.format(amount)}"
}

fun formatPercent(percent: Double): String {
    return String.format(Locale("es", "MX"), "%.1f%%", percent)
}

fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale("es", "ES"))
    return sdf.format(Date(millis))
}

fun formatDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("es", "ES"))
    return sdf.format(Date(millis))
}

fun BusinessIcon.toImageVector(): ImageVector = when (this) {
    BusinessIcon.STOREFRONT -> Icons.Rounded.Storefront
    BusinessIcon.SHOPPING_BAG -> Icons.Rounded.ShoppingBag
    BusinessIcon.CAKE -> Icons.Rounded.Cake
    BusinessIcon.CHECKROOM -> Icons.Rounded.Checkroom
    BusinessIcon.LOCAL_CAFE -> Icons.Rounded.LocalCafe
    BusinessIcon.DIAMOND -> Icons.Rounded.Diamond
    BusinessIcon.PALETTE -> Icons.Rounded.Palette
    BusinessIcon.INVENTORY_2 -> Icons.Rounded.Inventory2
    BusinessIcon.DEVICES -> Icons.Rounded.Devices
    BusinessIcon.LOCAL_FLORIST -> Icons.Rounded.LocalFlorist
    BusinessIcon.AUTO_AWESOME -> Icons.Rounded.AutoAwesome
    BusinessIcon.FAVORITE -> Icons.Rounded.Favorite
}

fun ProductIcon.toImageVector(): ImageVector = when (this) {
    ProductIcon.SHOPPING_BAG -> Icons.Rounded.ShoppingBag
    ProductIcon.CAKE -> Icons.Rounded.Cake
    ProductIcon.CHECKROOM -> Icons.Rounded.Checkroom
    ProductIcon.LOCAL_CAFE -> Icons.Rounded.LocalCafe
    ProductIcon.DIAMOND -> Icons.Rounded.Diamond
    ProductIcon.PALETTE -> Icons.Rounded.Palette
    ProductIcon.CARD_GIFT -> Icons.Rounded.CardGiftcard
    ProductIcon.BOOK -> Icons.Rounded.Book
    ProductIcon.WATCH -> Icons.Rounded.Watch
    ProductIcon.SPA -> Icons.Rounded.Spa
    ProductIcon.HEADPHONES -> Icons.Rounded.Headphones
    ProductIcon.PETS -> Icons.Rounded.Pets
    ProductIcon.FLAME -> Icons.Rounded.LocalFireDepartment
    ProductIcon.STAR -> Icons.Rounded.Star
}

fun copyUriToInternalStorage(context: Context, uri: Uri, prefix: String): String? {
    return runCatching {
        val imagesDir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(imagesDir, "${prefix}_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        file.absolutePath
    }.getOrNull()
}
