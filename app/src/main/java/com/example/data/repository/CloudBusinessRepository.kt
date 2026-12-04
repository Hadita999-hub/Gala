package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.data.backup.BackupCustomer
import com.example.data.backup.BackupExpense
import com.example.data.backup.BackupOrder
import com.example.data.backup.BackupOrderItem
import com.example.data.backup.BackupPayload
import com.example.data.backup.BackupPayment
import com.example.data.backup.BackupProduct
import com.example.data.backup.BackupSerializer
import com.example.data.backup.BackupSettings
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BusinessIcon
import com.example.data.model.CustomerEntity
import com.example.data.model.DeliveryStatus
import com.example.data.model.ExpenseEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemEntity
import com.example.data.model.OrderWithDetails
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PricingMethod
import com.example.data.model.ProductEntity
import com.example.data.model.ProductIcon
import com.example.data.preferences.BusinessSettings
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.CardCornerStyle
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

private val Context.localMediaStore: DataStore<Preferences> by preferencesDataStore(
    name = "pedidopro_local_media"
)

data class DraftOrderItem(
    val productId: String?,
    val productName: String,
    val quantity: Int,
    val unitCost: Double,
    val unitPrice: Double
) {
    val lineTotal: Double get() = quantity * unitPrice
}

class CloudBusinessRepository(
    private val db: FirebaseFirestore,
    private val context: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        context = context.applicationContext
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Debes iniciar sesión con Google antes de acceder a la nube." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // Local-only URI mapping for uploaded product images & business logo (avoids storing large files in Firestore docs)
    private val localMediaFlow: Flow<Map<String, String>> = context.localMediaStore.data.map { prefs ->
        prefs.asMap().entries
            .mapNotNull { (k, v) -> (v as? String)?.let { k.name to it } }
            .toMap()
    }

    suspend fun setLocalLogoPath(path: String?) {
        context.localMediaStore.edit { prefs ->
            val key = stringPreferencesKey("business_logo")
            if (path.isNullOrBlank()) prefs.remove(key) else prefs[key] = path
        }
    }

    suspend fun setLocalBackgroundPhotoPath(path: String?) {
        context.localMediaStore.edit { prefs ->
            val key = stringPreferencesKey("background_photo")
            if (path.isNullOrBlank()) prefs.remove(key) else prefs[key] = path
        }
    }

    suspend fun setLocalCatalogBannerPath(path: String?) {
        context.localMediaStore.edit { prefs ->
            val key = stringPreferencesKey("catalog_banner")
            if (path.isNullOrBlank()) prefs.remove(key) else prefs[key] = path
        }
    }

    suspend fun setLocalProductImagePath(productId: String, path: String?) {
        if (productId.isBlank()) return
        context.localMediaStore.edit { prefs ->
            val key = stringPreferencesKey("prod_img_$productId")
            if (path.isNullOrBlank()) prefs.remove(key) else prefs[key] = path
        }
    }

    fun observeCustomers(uid: String): Flow<List<CustomerEntity>> {
        val path = "users/$uid/customers"
        return userDoc(uid).collection("customers")
            .orderBy("name")
            .snapshots()
            .map { snap ->
                snap.toObjects(CustomerEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    fun observeProducts(uid: String): Flow<List<ProductEntity>> {
        val path = "users/$uid/products"
        val cloudProducts = userDoc(uid).collection("products")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(ProductEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, path, uid)
                throw error
            }

        return combine(cloudProducts, localMediaFlow) { products, mediaMap ->
            products.map { product ->
                product.copy(imagePath = mediaMap["prod_img_${product.id}"] ?: product.imagePath)
            }
        }
    }

    fun observeOrdersWithDetails(uid: String): Flow<List<OrderWithDetails>> {
        val ordersPath = "users/$uid/orders"
        val paymentsPath = "users/$uid/payments"

        val ordersFlow = userDoc(uid).collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(OrderEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, ordersPath, uid)
                throw error
            }

        val paymentsFlow = userDoc(uid).collection("payments")
            .orderBy("paidAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, paymentsPath, uid)
                throw error
            }

        return combine(ordersFlow, paymentsFlow) { orders, payments ->
            val byOrder = payments.groupBy { it.orderId }
            orders.map { order ->
                OrderWithDetails(
                    order = order,
                    items = order.items,
                    payments = byOrder[order.id].orEmpty()
                )
            }
        }
    }

    fun observeExpenses(uid: String): Flow<List<ExpenseEntity>> {
        val path = "users/$uid/expenses"
        return userDoc(uid).collection("expenses")
            .orderBy("dateMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(ExpenseEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    fun observeSettings(uid: String): Flow<BusinessSettings> {
        val path = "users/$uid/settings/profile"
        val docFlow = userDoc(uid).collection("settings").document("profile")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    BusinessSettings()
                } else {
                    val data = snap.data.orEmpty()
                    BusinessSettings(
                        businessName = (data["businessName"] as? String)?.ifBlank { "Mi Negocio" } ?: "Mi Negocio",
                        businessSlogan = (data["businessSlogan"] as? String) ?: "Calidad y detalle en cada pedido",
                        businessPhone = (data["businessPhone"] as? String) ?: "",
                        businessAddress = (data["businessAddress"] as? String) ?: "",
                        businessPaymentInfo = (data["businessPaymentInfo"] as? String)
                            ?: "Transferencia / Efectivo contra entrega",
                        invoiceFooter = (data["invoiceFooter"] as? String) ?: "¡Gracias por tu compra!",
                        currencySymbol = (data["currencySymbol"] as? String) ?: "$",
                        defaultMarginPercent = (data["defaultMarginPercent"] as? Number)?.toDouble() ?: 40.0,
                        defaultTaxPercent = (data["defaultTaxPercent"] as? Number)?.toDouble() ?: 0.0,
                        paletteId = (data["paletteId"] as? String) ?: AppThemePalette.EMERALD.id,
                        themeModeId = (data["themeModeId"] as? String) ?: ThemeMode.SYSTEM.id,
                        cornerStyleId = (data["cornerStyleId"] as? String) ?: CardCornerStyle.SOFT.id,
                        businessIconId = (data["businessIconId"] as? String) ?: BusinessIcon.STOREFRONT.id,
                        businessLogoPath = null,
                        invoiceAccentHex = (data["invoiceAccentHex"] as? Number)?.toLong() ?: 0xFF0A7065L,
                        invoiceShowPayments = (data["invoiceShowPayments"] as? Boolean) ?: true,
                        invoiceShowSlogan = (data["invoiceShowSlogan"] as? Boolean) ?: true,
                        catalogColumns = ((data["catalogColumns"] as? Number)?.toInt() ?: 2).coerceIn(1, 2),
                        autoDeductStock = (data["autoDeductStock"] as? Boolean) ?: true,
                        backgroundStyleId = (data["backgroundStyleId"] as? String) ?: "aurora",
                        backgroundOpacity = ((data["backgroundOpacity"] as? Number)?.toDouble() ?: 0.25).coerceIn(0.05, 0.9)
                    )
                }
            }
            .catch { error ->
                logStreamError(error, OperationType.GET, path, uid)
                throw error
            }

        return combine(docFlow, localMediaFlow) { settings, mediaMap ->
            settings.copy(
                businessLogoPath = mediaMap["business_logo"],
                backgroundPhotoPath = mediaMap["background_photo"],
                catalogBannerPath = mediaMap["catalog_banner"]
            )
        }
    }

    suspend fun saveCustomer(customer: CustomerEntity): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/customers"
        return try {
            val uid = requireUserId()
            require(customer.name.isNotBlank()) { "El nombre del cliente es obligatorio." }
            val col = userDoc(uid).collection("customers")
            val docRef = if (customer.id.isBlank()) col.document() else col.document(customer.id)
            docPath = docRef.path
            if (customer.id.isBlank()) {
                docRef.set(customer.toCreateMap()).await()
            } else {
                docRef.update(customer.toUpdateMap()).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (customer.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/customers/${customer.id}"
        return try {
            val uid = requireUserId()
            require(customer.id.isNotBlank())
            val docRef = userDoc(uid).collection("customers").document(customer.id)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: ProductEntity): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products"
        return try {
            val uid = requireUserId()
            require(product.name.isNotBlank()) { "El nombre del producto es obligatorio." }
            val col = userDoc(uid).collection("products")
            val docRef = if (product.id.isBlank()) col.document() else col.document(product.id)
            docPath = docRef.path
            if (product.id.isBlank()) {
                docRef.set(product.toCreateMap()).await()
            } else {
                docRef.update(product.toUpdateMap()).await()
            }
            setLocalProductImagePath(docRef.id, product.imagePath)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (product.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(product: ProductEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products/${product.id}"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank())
            val docRef = userDoc(uid).collection("products").document(product.id)
            docPath = docRef.path
            docRef.delete().await()
            setLocalProductImagePath(product.id, null)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createOrder(
        customerId: String?,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        notes: String,
        items: List<DraftOrderItem>,
        discountAmount: Double,
        shippingFee: Double,
        initialPayment: Double,
        initialPaymentMethod: PaymentMethod,
        dueDateMillis: Long?,
        deductStock: Boolean,
        currentOrdersCount: Int
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders"
        return try {
            val uid = requireUserId()
            require(customerName.isNotBlank()) { "El nombre del cliente es obligatorio." }
            require(items.isNotEmpty()) { "Agrega al menos un producto." }

            val orderNumber = String.format(Locale.US, "PED-%04d", currentOrdersCount + 1)
            val subtotal = items.sumOf { it.lineTotal }
            val safeDiscount = discountAmount.coerceAtLeast(0.0)
            val safeShipping = shippingFee.coerceAtLeast(0.0)
            val total = (subtotal - safeDiscount + safeShipping).coerceAtLeast(0.0)

            val orderRef = userDoc(uid).collection("orders").document()
            docPath = orderRef.path

            val orderItemsMaps = items.take(50).map {
                OrderItemEntity(
                    productId = it.productId,
                    productName = it.productName,
                    quantity = it.quantity,
                    unitCost = it.unitCost,
                    unitPrice = it.unitPrice,
                    lineTotal = it.lineTotal
                ).toMap()
            }

            @Suppress("UNCHECKED_CAST")
            val orderPayload = mapOf(
                "orderNumber" to orderNumber,
                "customerId" to customerId?.takeIf { it.isNotBlank() },
                "customerName" to customerName.trim().take(120),
                "customerPhone" to customerPhone.trim().take(40),
                "deliveryAddress" to deliveryAddress.trim().take(240),
                "notes" to notes.trim().take(500),
                "subtotal" to subtotal.coerceAtLeast(0.0),
                "discountAmount" to safeDiscount,
                "shippingFee" to safeShipping,
                "totalAmount" to total,
                "deliveryStatus" to DeliveryStatus.PENDING.id,
                "dueDateMillis" to dueDateMillis?.takeIf { it > 0L },
                "items" to orderItemsMaps,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(orderRef, orderPayload)

            if (initialPayment > 0.0) {
                val paymentRef = userDoc(uid).collection("payments").document()
                val paymentPayload = mapOf(
                    "orderId" to orderRef.id,
                    "amount" to initialPayment,
                    "method" to initialPaymentMethod.id,
                    "note" to "Abono inicial",
                    "paidAt" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(paymentRef, paymentPayload)
            }

            if (deductStock) {
                items.forEach { item ->
                    val prodId = item.productId
                    if (!prodId.isNullOrBlank()) {
                        val prodRef = userDoc(uid).collection("products").document(prodId)
                        val snap = prodRef.get().await()
                        if (snap.exists()) {
                            val currentStock = (snap.getLong("stock") ?: 0L).toInt()
                            val nextStock = (currentStock - item.quantity).coerceAtLeast(0)
                            batch.update(
                                prodRef,
                                mapOf(
                                    "stock" to nextStock,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }

            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: DeliveryStatus): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank())
            val docRef = userDoc(uid).collection("orders").document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "deliveryStatus" to status.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(order: OrderEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank())
            val orderRef = userDoc(uid).collection("orders").document(order.id)
            docPath = orderRef.path
            val relatedPayments = userDoc(uid).collection("payments")
                .whereEqualTo("orderId", order.id)
                .get()
                .await()

            val batch = db.batch()
            batch.delete(orderRef)
            relatedPayments.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPayment(orderId: String, amount: Double, method: PaymentMethod, note: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank() && amount > 0.0)
            val docRef = userDoc(uid).collection("payments").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "orderId" to orderId,
                    "amount" to amount,
                    "method" to method.id,
                    "note" to note.trim().take(200),
                    "paidAt" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(payment: PaymentEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/${payment.id}"
        return try {
            val uid = requireUserId()
            require(payment.id.isNotBlank())
            val docRef = userDoc(uid).collection("payments").document(payment.id)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveExpense(title: String, category: String, amount: Double, notes: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            require(title.isNotBlank() && amount > 0.0)
            val docRef = userDoc(uid).collection("expenses").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "title" to title.trim().take(120),
                    "category" to category.trim().ifBlank { "General" }.take(60),
                    "amount" to amount,
                    "dateMillis" to System.currentTimeMillis(),
                    "notes" to notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expense: ExpenseEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/${expense.id}"
        return try {
            val uid = requireUserId()
            require(expense.id.isNotBlank())
            val docRef = userDoc(uid).collection("expenses").document(expense.id)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        currentSettings: BusinessSettings,
        transform: (BusinessSettings) -> BusinessSettings
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/profile"
        return try {
            val uid = requireUserId()
            val updated = transform(currentSettings)
            setLocalLogoPath(updated.businessLogoPath)
            setLocalBackgroundPhotoPath(updated.backgroundPhotoPath)
            setLocalCatalogBannerPath(updated.catalogBannerPath)

            val docRef = userDoc(uid).collection("settings").document("profile")
            docPath = docRef.path
            val existing = docRef.get().await()

            val baseFields = mapOf(
                "businessName" to updated.businessName.trim().ifBlank { "Mi Negocio" }.take(100),
                "businessSlogan" to updated.businessSlogan.trim().take(160),
                "businessPhone" to updated.businessPhone.trim().take(40),
                "businessAddress" to updated.businessAddress.trim().take(200),
                "businessPaymentInfo" to updated.businessPaymentInfo.trim().take(240),
                "invoiceFooter" to updated.invoiceFooter.trim().ifBlank { "¡Gracias por tu compra!" }.take(160),
                "currencySymbol" to updated.currencySymbol.ifBlank { "$" }.take(12),
                "defaultMarginPercent" to updated.defaultMarginPercent.coerceIn(0.0, 500.0),
                "defaultTaxPercent" to updated.defaultTaxPercent.coerceIn(0.0, 80.0),
                "paletteId" to updated.paletteId.take(30),
                "themeModeId" to updated.themeModeId.take(20),
                "cornerStyleId" to updated.cornerStyleId.take(20),
                "businessIconId" to updated.businessIconId.take(40),
                "invoiceAccentHex" to updated.invoiceAccentHex,
                "invoiceShowPayments" to updated.invoiceShowPayments,
                "invoiceShowSlogan" to updated.invoiceShowSlogan,
                "catalogColumns" to updated.catalogColumns.coerceIn(1, 2),
                "autoDeductStock" to updated.autoDeductStock,
                "backgroundStyleId" to updated.backgroundStyleId.take(30),
                "backgroundOpacity" to updated.backgroundOpacity.coerceIn(0.05, 0.9),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existing.exists()) {
                docRef.update(baseFields).await()
            } else {
                docRef.set(baseFields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun exportBackupJson(
        customers: List<CustomerEntity>,
        products: List<ProductEntity>,
        orders: List<OrderWithDetails>,
        expenses: List<ExpenseEntity>,
        settings: BusinessSettings
    ): String {
        val payload = BackupPayload(
            customers = customers.map {
                BackupCustomer(it.id, it.name, it.phone, it.email, it.address, it.notes, it.createdAt?.toDate()?.time ?: 0L)
            },
            products = products.map {
                BackupProduct(
                    it.id, it.name, it.category, it.description, it.sku,
                    it.materialCost, it.laborCost, it.packagingCost,
                    it.desiredMarginPercent, it.taxOrFeePercent, it.pricingMethod,
                    it.customSellingPrice, it.stock, it.minStockAlert,
                    it.showInCatalog, it.iconId, it.accentColorHex,
                    it.createdAt?.toDate()?.time ?: 0L
                )
            },
            orders = orders.map { o ->
                BackupOrder(
                    o.order.id, o.order.orderNumber, o.order.customerId, o.order.customerName,
                    o.order.customerPhone, o.order.deliveryAddress, o.order.notes,
                    o.order.subtotal, o.order.discountAmount, o.order.shippingFee, o.order.totalAmount,
                    o.order.deliveryStatus, o.order.dueDateMillis,
                    o.order.createdAtMillis, o.order.updatedAt?.toDate()?.time ?: 0L
                )
            },
            orderItems = orders.flatMap { o ->
                o.items.map { item ->
                    BackupOrderItem(o.order.id, item.productId, item.productName, item.quantity, item.unitCost, item.unitPrice, item.lineTotal)
                }
            },
            payments = orders.flatMap { o ->
                o.payments.map { p ->
                    BackupPayment(p.id, p.orderId, p.amount, p.method, p.note, p.paidAt)
                }
            },
            expenses = expenses.map {
                BackupExpense(it.id, it.title, it.category, it.amount, it.dateMillis, it.notes)
            },
            settings = BackupSettings(
                settings.businessName, settings.businessSlogan, settings.businessPhone,
                settings.businessAddress, settings.businessPaymentInfo, settings.invoiceFooter,
                settings.currencySymbol, settings.defaultMarginPercent, settings.defaultTaxPercent,
                settings.paletteId, settings.themeModeId, settings.cornerStyleId,
                settings.businessIconId, settings.invoiceAccentHex, settings.invoiceShowPayments,
                settings.invoiceShowSlogan, settings.catalogColumns, settings.autoDeductStock
            )
        )
        return BackupSerializer.toJson(payload)
    }

    suspend fun importBackupJson(json: String, currentSettings: BusinessSettings): Result<Int> {
        val payload = BackupSerializer.fromJson(json)
            ?: return Result.failure(IllegalArgumentException("El archivo no es un respaldo válido de PedidoPro."))

        return try {
            val uid = requireUserId()
            val root = userDoc(uid)
            val batch = db.batch()
            val customerIdMap = mutableMapOf<String, String>()
            val productIdMap = mutableMapOf<String, String>()

            payload.customers.forEach { c ->
                val ref = root.collection("customers").document()
                customerIdMap[c.id] = ref.id
                batch.set(
                    ref,
                    CustomerEntity(
                        name = c.name, phone = c.phone, email = c.email,
                        address = c.address, notes = c.notes
                    ).toCreateMap()
                )
            }

            payload.products.forEach { p ->
                val ref = root.collection("products").document()
                productIdMap[p.id] = ref.id
                batch.set(
                    ref,
                    ProductEntity(
                        name = p.name, category = p.category, description = p.description, sku = p.sku,
                        materialCost = p.materialCost, laborCost = p.laborCost, packagingCost = p.packagingCost,
                        desiredMarginPercent = p.desiredMarginPercent, taxOrFeePercent = p.taxOrFeePercent,
                        pricingMethod = PricingMethod.fromId(p.pricingMethod).id,
                        customSellingPrice = p.customSellingPrice, stock = p.stock,
                        minStockAlert = p.minStockAlert, showInCatalog = p.showInCatalog,
                        iconId = ProductIcon.fromId(p.iconId).id, accentColorHex = p.accentColorHex
                    ).toCreateMap()
                )
            }

            val orderIdMap = mutableMapOf<String, String>()
            val itemsByOrder = payload.orderItems.groupBy { it.orderId }
            payload.orders.forEach { o ->
                val ref = root.collection("orders").document()
                orderIdMap[o.id] = ref.id
                val mappedItems = itemsByOrder[o.id].orEmpty().ifEmpty {
                    listOf(BackupOrderItem(o.id, null, "Pedido", 1, 0.0, o.totalAmount, o.totalAmount))
                }.take(50).map { item ->
                    OrderItemEntity(
                        productId = item.productId?.let { productIdMap[it] ?: it },
                        productName = item.productName,
                        quantity = item.quantity,
                        unitCost = item.unitCost,
                        unitPrice = item.unitPrice,
                        lineTotal = item.lineTotal
                    ).toMap()
                }
                @Suppress("UNCHECKED_CAST")
                val orderMap = mapOf(
                    "orderNumber" to o.orderNumber,
                    "customerId" to o.customerId?.let { customerIdMap[it] ?: it },
                    "customerName" to o.customerName,
                    "customerPhone" to o.customerPhone,
                    "deliveryAddress" to o.deliveryAddress,
                    "notes" to o.notes,
                    "subtotal" to o.subtotal,
                    "discountAmount" to o.discountAmount,
                    "shippingFee" to o.shippingFee,
                    "totalAmount" to o.totalAmount,
                    "deliveryStatus" to DeliveryStatus.fromId(o.deliveryStatus).id,
                    "dueDateMillis" to o.dueDateMillis,
                    "items" to mappedItems,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(ref, orderMap)
            }

            payload.payments.forEach { p ->
                val mappedOrderId = orderIdMap[p.orderId]
                if (mappedOrderId != null && p.amount > 0.0) {
                    val ref = root.collection("payments").document()
                    batch.set(
                        ref,
                        mapOf(
                            "orderId" to mappedOrderId,
                            "amount" to p.amount,
                            "method" to PaymentMethod.fromId(p.method).id,
                            "note" to p.note,
                            "paidAt" to p.paidAt.coerceAtLeast(1L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            payload.expenses.forEach { e ->
                if (e.amount > 0.0) {
                    val ref = root.collection("expenses").document()
                    batch.set(
                        ref,
                        mapOf(
                            "title" to e.title,
                            "category" to e.category,
                            "amount" to e.amount,
                            "dateMillis" to e.dateMillis.coerceAtLeast(1L),
                            "notes" to e.notes,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            updateSettings(currentSettings) {
                currentSettings.copy(
                    businessName = payload.settings.businessName,
                    businessSlogan = payload.settings.businessSlogan,
                    businessPhone = payload.settings.businessPhone,
                    businessAddress = payload.settings.businessAddress,
                    businessPaymentInfo = payload.settings.businessPaymentInfo,
                    invoiceFooter = payload.settings.invoiceFooter,
                    currencySymbol = payload.settings.currencySymbol,
                    defaultMarginPercent = payload.settings.defaultMarginPercent,
                    defaultTaxPercent = payload.settings.defaultTaxPercent,
                    paletteId = payload.settings.paletteId,
                    themeModeId = payload.settings.themeModeId,
                    cornerStyleId = payload.settings.cornerStyleId,
                    businessIconId = payload.settings.businessIconId,
                    invoiceAccentHex = payload.settings.invoiceAccentHex,
                    invoiceShowPayments = payload.settings.invoiceShowPayments,
                    invoiceShowSlogan = payload.settings.invoiceShowSlogan,
                    catalogColumns = payload.settings.catalogColumns,
                    autoDeductStock = payload.settings.autoDeductStock
                )
            }
            Result.success(payload.orders.size + payload.products.size + payload.customers.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/backup_import")
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
    }
}
