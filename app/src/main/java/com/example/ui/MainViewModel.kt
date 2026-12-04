package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CustomerEntity
import com.example.data.model.DeliveryStatus
import com.example.data.model.ExpenseEntity
import com.example.data.model.OrderWithDetails
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.preferences.BusinessSettings
import com.example.data.repository.CloudBusinessRepository
import com.example.data.repository.DraftOrderItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProductSalesStat(
    val productName: String,
    val quantitySold: Int,
    val revenue: Double
)

data class DashboardStats(
    val totalSales: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalPending: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val estimatedGrossProfit: Double = 0.0,
    val netProfitAfterExpenses: Double = 0.0,
    val activeOrdersCount: Int = 0,
    val unpaidCount: Int = 0,
    val partialCount: Int = 0,
    val paidCount: Int = 0,
    val lowStockCount: Int = 0,
    val topProducts: List<ProductSalesStat> = emptyList()
)

data class CustomerSummary(
    val customer: CustomerEntity,
    val ordersCount: Int,
    val totalPurchased: Double,
    val totalPaid: Double,
    val pendingBalance: Double
)

data class MainUiState(
    val settings: BusinessSettings = BusinessSettings(),
    val orders: List<OrderWithDetails> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val customerSummaries: List<CustomerSummary> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val stats: DashboardStats = DashboardStats(),
    val isReady: Boolean = false,
    val errorMessage: String? = null
)

class MainViewModel(
    private val repository: CloudBusinessRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repository.observeSettings(currentUserId),
        repository.observeOrdersWithDetails(currentUserId),
        repository.observeProducts(currentUserId),
        repository.observeCustomers(currentUserId),
        repository.observeExpenses(currentUserId)
    ) { settings, orders, products, customers, expenses ->
        val validOrders = orders.filter { it.statusEnum != DeliveryStatus.CANCELLED }
        val totalSales = validOrders.sumOf { it.order.totalAmount }
        val totalCollected = validOrders.sumOf { it.paidAmount }
        val totalPending = validOrders.sumOf { it.pendingBalance }
        val totalExpenses = expenses.sumOf { it.amount }
        val grossProfit = validOrders.sumOf { it.estimatedProfit }

        val topProducts = validOrders
            .flatMap { it.items }
            .groupBy { it.productName }
            .map { (name, lines) ->
                ProductSalesStat(
                    productName = name,
                    quantitySold = lines.sumOf { it.quantity },
                    revenue = lines.sumOf { it.lineTotal }
                )
            }
            .sortedByDescending { it.revenue }
            .take(5)

        val stats = DashboardStats(
            totalSales = totalSales,
            totalCollected = totalCollected,
            totalPending = totalPending,
            totalExpenses = totalExpenses,
            estimatedGrossProfit = grossProfit,
            netProfitAfterExpenses = grossProfit - totalExpenses,
            activeOrdersCount = validOrders.count { it.statusEnum != DeliveryStatus.DELIVERED },
            unpaidCount = validOrders.count { it.paymentStatus == PaymentStatus.UNPAID },
            partialCount = validOrders.count { it.paymentStatus == PaymentStatus.PARTIAL },
            paidCount = validOrders.count { it.paymentStatus == PaymentStatus.PAID },
            lowStockCount = products.count { it.lowStock },
            topProducts = topProducts
        )

        val customerSummaries = customers.map { customer ->
            val customerOrders = validOrders.filter {
                it.order.customerId == customer.id ||
                    (it.order.customerId == null && it.order.customerName.equals(customer.name, ignoreCase = true))
            }
            CustomerSummary(
                customer = customer,
                ordersCount = customerOrders.size,
                totalPurchased = customerOrders.sumOf { it.order.totalAmount },
                totalPaid = customerOrders.sumOf { it.paidAmount },
                pendingBalance = customerOrders.sumOf { it.pendingBalance }
            )
        }

        MainUiState(
            settings = settings,
            orders = orders,
            products = products,
            customers = customers,
            customerSummaries = customerSummaries,
            expenses = expenses,
            stats = stats,
            isReady = true,
            errorMessage = null
        )
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(
            MainUiState(
                isReady = true,
                errorMessage = firestoreError?.localizedMessage
                    ?: error.localizedMessage
                    ?: "Error al sincronizar datos con la nube."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MainUiState()
    )

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.saveProduct(product)
                .onSuccess { _events.emit("Producto guardado en la nube") }
                .onFailure { _events.emit(it.message ?: "No se pudo guardar el producto") }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product)
                .onSuccess { _events.emit("Producto eliminado") }
                .onFailure { _events.emit(it.message ?: "No se pudo eliminar el producto") }
        }
    }

    fun saveCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.saveCustomer(customer)
                .onSuccess { _events.emit("Cliente guardado en la nube") }
                .onFailure { _events.emit(it.message ?: "No se pudo guardar el cliente") }
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
                .onSuccess { _events.emit("Cliente eliminado") }
                .onFailure { _events.emit(it.message ?: "No se pudo eliminar el cliente") }
        }
    }

    fun createOrder(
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
        saveCustomerIfNew: Boolean
    ) {
        viewModelScope.launch {
            var resolvedCustomerId = customerId
            if (resolvedCustomerId == null && saveCustomerIfNew && customerName.isNotBlank()) {
                resolvedCustomerId = repository.saveCustomer(
                    CustomerEntity(
                        name = customerName.trim(),
                        phone = customerPhone.trim(),
                        address = deliveryAddress.trim()
                    )
                ).getOrNull()
            }
            repository.createOrder(
                customerId = resolvedCustomerId,
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                notes = notes,
                items = items,
                discountAmount = discountAmount,
                shippingFee = shippingFee,
                initialPayment = initialPayment,
                initialPaymentMethod = initialPaymentMethod,
                dueDateMillis = dueDateMillis,
                deductStock = deductStock,
                currentOrdersCount = uiState.value.orders.size
            ).onSuccess {
                _events.emit("Pedido registrado en la nube")
            }.onFailure {
                _events.emit(it.message ?: "No se pudo registrar el pedido")
            }
        }
    }

    fun updateOrderStatus(orderId: String, status: DeliveryStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status)
                .onSuccess { _events.emit("Estado actualizado a ${status.label}") }
                .onFailure { _events.emit(it.message ?: "No se pudo actualizar el estado") }
        }
    }

    fun deleteOrder(order: OrderWithDetails) {
        viewModelScope.launch {
            repository.deleteOrder(order.order)
                .onSuccess { _events.emit("Pedido eliminado") }
                .onFailure { _events.emit(it.message ?: "No se pudo eliminar el pedido") }
        }
    }

    fun deleteOrderEntity(order: com.example.data.model.OrderEntity) {
        viewModelScope.launch {
            repository.deleteOrder(order)
                .onSuccess { _events.emit("Pedido eliminado") }
                .onFailure { _events.emit(it.message ?: "No se pudo eliminar el pedido") }
        }
    }

    fun addPayment(orderId: String, amount: Double, method: PaymentMethod, note: String) {
        viewModelScope.launch {
            repository.addPayment(orderId, amount, method, note)
                .onSuccess { _events.emit("Abono registrado") }
                .onFailure { _events.emit(it.message ?: "No se pudo registrar el abono") }
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment)
                .onSuccess { _events.emit("Abono eliminado") }
                .onFailure { _events.emit(it.message ?: "No se pudo eliminar el abono") }
        }
    }

    fun saveExpense(title: String, category: String, amount: Double, notes: String) {
        viewModelScope.launch {
            repository.saveExpense(
                title = title,
                category = category,
                amount = amount,
                notes = notes
            ).onSuccess {
                _events.emit("Gasto registrado")
            }.onFailure {
                _events.emit(it.message ?: "No se pudo registrar el gasto")
            }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
                .onSuccess { _events.emit("Gasto eliminado") }
                .onFailure { _events.emit(it.message ?: "No se pudo eliminar el gasto") }
        }
    }

    fun updateSettings(transform: (BusinessSettings) -> BusinessSettings) {
        viewModelScope.launch {
            repository.updateSettings(uiState.value.settings, transform)
                .onFailure { _events.emit(it.message ?: "Error al guardar configuración") }
        }
    }

    suspend fun generateBackupJson(): String {
        val current = uiState.value
        return repository.exportBackupJson(
            customers = current.customers,
            products = current.products,
            orders = current.orders,
            expenses = current.expenses,
            settings = current.settings
        )
    }

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            repository.importBackupJson(json, uiState.value.settings)
                .onSuccess { count ->
                    _events.emit("Respaldo restaurado en la nube ($count registros)")
                }
                .onFailure { err ->
                    _events.emit(err.message ?: "Error al restaurar respaldo")
                }
        }
    }
}
