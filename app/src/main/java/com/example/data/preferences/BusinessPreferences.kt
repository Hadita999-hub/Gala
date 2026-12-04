package com.example.data.preferences

import com.example.data.model.BusinessIcon
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.CardCornerStyle
import com.example.ui.theme.ThemeMode

enum class AppBackgroundStyle(val id: String, val label: String) {
    SOLID("solid", "Limpio"),
    SOFT_GRADIENT("gradient", "Degradado"),
    AURORA("aurora", "Aurora"),
    DOTS("dots", "Puntos"),
    SILK_LINES("silk", "Líneas"),
    PHOTO("photo", "Foto propia");

    companion object {
        fun fromId(id: String): AppBackgroundStyle = entries.firstOrNull { it.id == id } ?: AURORA
    }
}

data class BusinessSettings(
    val businessName: String = "Mi Negocio",
    val businessSlogan: String = "Calidad y detalle en cada pedido",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val businessPaymentInfo: String = "Transferencia / Efectivo contra entrega",
    val invoiceFooter: String = "¡Gracias por tu compra!",
    val currencySymbol: String = "$",
    val defaultMarginPercent: Double = 40.0,
    val defaultTaxPercent: Double = 0.0,
    val paletteId: String = AppThemePalette.EMERALD.id,
    val themeModeId: String = ThemeMode.SYSTEM.id,
    val cornerStyleId: String = CardCornerStyle.SOFT.id,
    val businessIconId: String = BusinessIcon.STOREFRONT.id,
    val businessLogoPath: String? = null,
    val invoiceAccentHex: Long = 0xFF0A7065,
    val invoiceShowPayments: Boolean = true,
    val invoiceShowSlogan: Boolean = true,
    val catalogColumns: Int = 2,
    val autoDeductStock: Boolean = true,
    val backgroundStyleId: String = AppBackgroundStyle.AURORA.id,
    val backgroundOpacity: Double = 0.25,
    val backgroundPhotoPath: String? = null,
    val catalogBannerPath: String? = null
) {
    val palette: AppThemePalette get() = AppThemePalette.fromId(paletteId)
    val themeMode: ThemeMode get() = ThemeMode.fromId(themeModeId)
    val cornerStyle: CardCornerStyle get() = CardCornerStyle.fromId(cornerStyleId)
    val businessIcon: BusinessIcon get() = BusinessIcon.fromId(businessIconId)
    val backgroundStyle: AppBackgroundStyle get() = AppBackgroundStyle.fromId(backgroundStyleId)
}
