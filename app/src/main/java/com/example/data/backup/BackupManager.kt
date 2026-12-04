package com.example.data.backup

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class BackupCustomer(
    val id: String,
    val name: String,
    val phone: String,
    val email: String,
    val address: String,
    val notes: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupProduct(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val sku: String,
    val materialCost: Double,
    val laborCost: Double,
    val packagingCost: Double,
    val desiredMarginPercent: Double,
    val taxOrFeePercent: Double,
    val pricingMethod: String,
    val customSellingPrice: Double?,
    val stock: Int,
    val minStockAlert: Int,
    val showInCatalog: Boolean,
    val iconId: String,
    val accentColorHex: Long?,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupOrder(
    val id: String,
    val orderNumber: String,
    val customerId: String?,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val notes: String,
    val subtotal: Double,
    val discountAmount: Double,
    val shippingFee: Double,
    val totalAmount: Double,
    val deliveryStatus: String,
    val dueDateMillis: Long?,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupOrderItem(
    val orderId: String,
    val productId: String?,
    val productName: String,
    val quantity: Int,
    val unitCost: Double,
    val unitPrice: Double,
    val lineTotal: Double
)

@JsonClass(generateAdapter = true)
data class BackupPayment(
    val id: String,
    val orderId: String,
    val amount: Double,
    val method: String,
    val note: String,
    val paidAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupExpense(
    val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val dateMillis: Long,
    val notes: String
)

@JsonClass(generateAdapter = true)
data class BackupSettings(
    val businessName: String,
    val businessSlogan: String,
    val businessPhone: String,
    val businessAddress: String,
    val businessPaymentInfo: String,
    val invoiceFooter: String,
    val currencySymbol: String,
    val defaultMarginPercent: Double,
    val defaultTaxPercent: Double,
    val paletteId: String,
    val themeModeId: String,
    val cornerStyleId: String,
    val businessIconId: String,
    val invoiceAccentHex: Long,
    val invoiceShowPayments: Boolean,
    val invoiceShowSlogan: Boolean,
    val catalogColumns: Int,
    val autoDeductStock: Boolean,
    val backgroundStyleId: String = "aurora",
    val backgroundOpacity: Double = 0.25
)

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val customers: List<BackupCustomer>,
    val products: List<BackupProduct>,
    val orders: List<BackupOrder>,
    val orderItems: List<BackupOrderItem>,
    val payments: List<BackupPayment>,
    val expenses: List<BackupExpense>,
    val settings: BackupSettings
)

object BackupSerializer {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    fun toJson(payload: BackupPayload): String = adapter.toJson(payload)

    fun fromJson(json: String): BackupPayload? = runCatching { adapter.fromJson(json) }.getOrNull()
}
