package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class BusinessIcon(val id: String, val label: String) {
    STOREFRONT("STOREFRONT", "Tienda"),
    SHOPPING_BAG("SHOPPING_BAG", "Bolsa"),
    CAKE("CAKE", "Repostería"),
    CHECKROOM("CHECKROOM", "Moda"),
    LOCAL_CAFE("LOCAL_CAFE", "Café"),
    DIAMOND("DIAMOND", "Joyería"),
    PALETTE("PALETTE", "Arte"),
    INVENTORY_2("INVENTORY_2", "Envíos"),
    DEVICES("DEVICES", "Tech"),
    LOCAL_FLORIST("LOCAL_FLORIST", "Flores"),
    AUTO_AWESOME("AUTO_AWESOME", "Estrella"),
    FAVORITE("FAVORITE", "Corazón");

    companion object {
        fun fromId(id: String): BusinessIcon = entries.firstOrNull { it.id == id } ?: STOREFRONT
    }
}

enum class ProductIcon(val id: String, val label: String) {
    SHOPPING_BAG("SHOPPING_BAG", "Producto"),
    CAKE("CAKE", "Postre"),
    CHECKROOM("CHECKROOM", "Prenda"),
    LOCAL_CAFE("LOCAL_CAFE", "Bebida"),
    DIAMOND("DIAMOND", "Accesorio"),
    PALETTE("PALETTE", "Artesanía"),
    CARD_GIFT("CARD_GIFT", "Regalo"),
    BOOK("BOOK", "Papelería"),
    WATCH("WATCH", "Reloj"),
    SPA("SPA", "Cuidado"),
    HEADPHONES("HEADPHONES", "Audio"),
    PETS("PETS", "Mascotas"),
    FLAME("FLAME", "Velas"),
    STAR("STAR", "Destacado");

    companion object {
        fun fromId(id: String): ProductIcon = entries.firstOrNull { it.id == id } ?: SHOPPING_BAG
    }
}

enum class PricingMethod(val id: String, val label: String, val description: String) {
    MARKUP("MARKUP", "Sobre costo", "Suma % de ganancia encima del costo total"),
    MARGIN("MARGIN", "Margen real", "Calcula el precio para que el % sea sobre la venta");

    companion object {
        fun fromId(id: String): PricingMethod = entries.firstOrNull { it.id == id } ?: MARKUP
    }
}

enum class DeliveryStatus(val id: String, val label: String) {
    PENDING("PENDING", "Pendiente"),
    IN_PROGRESS("IN_PROGRESS", "En proceso"),
    READY("READY", "Listo"),
    DELIVERED("DELIVERED", "Entregado"),
    CANCELLED("CANCELLED", "Cancelado");

    companion object {
        fun fromId(id: String): DeliveryStatus = entries.firstOrNull { it.id == id } ?: PENDING
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Sin abono"),
    PARTIAL("Abono parcial"),
    PAID("Pagado")
}

enum class PaymentMethod(val id: String, val label: String) {
    CASH("CASH", "Efectivo"),
    TRANSFER("TRANSFER", "Transferencia"),
    CARD("CARD", "Tarjeta"),
    OTHER("OTHER", "Otro");

    companion object {
        fun fromId(id: String): PaymentMethod = entries.firstOrNull { it.id == id } ?: CASH
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "phone" to phone.trim().take(40),
        "email" to email.trim().take(120),
        "address" to address.trim().take(240),
        "notes" to notes.trim().take(400),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "phone" to phone.trim().take(40),
        "email" to email.trim().take(120),
        "address" to address.trim().take(240),
        "notes" to notes.trim().take(400),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ProductEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "General",
    val description: String = "",
    val sku: String = "",
    val materialCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val packagingCost: Double = 0.0,
    val desiredMarginPercent: Double = 40.0,
    val taxOrFeePercent: Double = 0.0,
    val pricingMethod: String = PricingMethod.MARKUP.id,
    val customSellingPrice: Double? = null,
    val stock: Int = 10,
    val minStockAlert: Int = 3,
    val showInCatalog: Boolean = true,
    val iconId: String = ProductIcon.SHOPPING_BAG.id,
    val imagePath: String? = null,
    val accentColorHex: Long? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val totalUnitCost: Double
        get() = (materialCost + laborCost + packagingCost).coerceAtLeast(0.0)

    val suggestedPrice: Double
        get() {
            val base = when (PricingMethod.fromId(pricingMethod)) {
                PricingMethod.MARKUP -> totalUnitCost * (1.0 + desiredMarginPercent / 100.0)
                PricingMethod.MARGIN -> {
                    val divisor = (1.0 - desiredMarginPercent / 100.0).coerceAtLeast(0.05)
                    totalUnitCost / divisor
                }
            }
            val feeDivisor = (1.0 - taxOrFeePercent / 100.0).coerceAtLeast(0.10)
            return base / feeDivisor
        }

    val effectivePrice: Double
        get() = customSellingPrice ?: suggestedPrice

    val feeAmount: Double
        get() = effectivePrice * (taxOrFeePercent / 100.0)

    val netProfitPerUnit: Double
        get() = effectivePrice - feeAmount - totalUnitCost

    val actualMarginPercent: Double
        get() = if (effectivePrice > 0.0) (netProfitPerUnit / effectivePrice) * 100.0 else 0.0

    val lowStock: Boolean
        get() = stock <= minStockAlert

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "category" to category.trim().ifBlank { "General" }.take(60),
        "description" to description.trim().take(400),
        "sku" to sku.trim().take(60),
        "materialCost" to materialCost.coerceAtLeast(0.0),
        "laborCost" to laborCost.coerceAtLeast(0.0),
        "packagingCost" to packagingCost.coerceAtLeast(0.0),
        "desiredMarginPercent" to desiredMarginPercent.coerceIn(0.0, 500.0),
        "taxOrFeePercent" to taxOrFeePercent.coerceIn(0.0, 80.0),
        "pricingMethod" to PricingMethod.fromId(pricingMethod).id,
        "customSellingPrice" to customSellingPrice?.takeIf { it > 0.0 },
        "stock" to stock.coerceAtLeast(0),
        "minStockAlert" to minStockAlert.coerceAtLeast(0),
        "showInCatalog" to showInCatalog,
        "iconId" to ProductIcon.fromId(iconId).id,
        "accentColorHex" to accentColorHex,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    fun toUpdateMap(): Map<String, Any?> = mapOf(
        "name" to name.trim().take(120),
        "category" to category.trim().ifBlank { "General" }.take(60),
        "description" to description.trim().take(400),
        "sku" to sku.trim().take(60),
        "materialCost" to materialCost.coerceAtLeast(0.0),
        "laborCost" to laborCost.coerceAtLeast(0.0),
        "packagingCost" to packagingCost.coerceAtLeast(0.0),
        "desiredMarginPercent" to desiredMarginPercent.coerceIn(0.0, 500.0),
        "taxOrFeePercent" to taxOrFeePercent.coerceIn(0.0, 80.0),
        "pricingMethod" to PricingMethod.fromId(pricingMethod).id,
        "customSellingPrice" to customSellingPrice?.takeIf { it > 0.0 },
        "stock" to stock.coerceAtLeast(0),
        "minStockAlert" to minStockAlert.coerceAtLeast(0),
        "showInCatalog" to showInCatalog,
        "iconId" to ProductIcon.fromId(iconId).id,
        "accentColorHex" to accentColorHex,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class OrderItemEntity(
    val productId: String? = null,
    val productName: String = "",
    val quantity: Int = 1,
    val unitCost: Double = 0.0,
    val unitPrice: Double = 0.0,
    val lineTotal: Double = 0.0
) {
    @Suppress("UNCHECKED_CAST")
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName.trim().take(120),
        "quantity" to quantity.coerceAtLeast(1),
        "unitCost" to unitCost.coerceAtLeast(0.0),
        "unitPrice" to unitPrice.coerceAtLeast(0.0),
        "lineTotal" to lineTotal.coerceAtLeast(0.0)
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class OrderEntity(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String? = null,
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val notes: String = "",
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val shippingFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val deliveryStatus: String = DeliveryStatus.PENDING.id,
    val dueDateMillis: Long? = null,
    val items: List<OrderItemEntity> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val createdAtMillis: Long
        get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class PaymentEntity(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val amount: Double = 0.0,
    val method: String = PaymentMethod.CASH.id,
    val note: String = "",
    val paidAt: Long = System.currentTimeMillis(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseEntity(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Insumos",
    val amount: Double = 0.0,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class OrderWithDetails(
    val order: OrderEntity,
    val items: List<OrderItemEntity>,
    val payments: List<PaymentEntity>
) {
    val paidAmount: Double
        get() = payments.sumOf { it.amount }

    val pendingBalance: Double
        get() = (order.totalAmount - paidAmount).coerceAtLeast(0.0)

    val paymentStatus: PaymentStatus
        get() = when {
            order.totalAmount <= 0.0 -> PaymentStatus.PAID
            paidAmount >= order.totalAmount - 0.01 -> PaymentStatus.PAID
            paidAmount > 0.01 -> PaymentStatus.PARTIAL
            else -> PaymentStatus.UNPAID
        }

    val estimatedCost: Double
        get() = items.sumOf { it.unitCost * it.quantity }

    val estimatedProfit: Double
        get() = items.sumOf { (it.unitPrice - it.unitCost) * it.quantity } - order.discountAmount

    val statusEnum: DeliveryStatus
        get() = DeliveryStatus.fromId(order.deliveryStatus)
}
