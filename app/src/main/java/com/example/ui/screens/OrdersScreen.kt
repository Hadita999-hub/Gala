package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderWithDetails
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.repository.DraftOrderItem
import com.example.ui.MainUiState
import com.example.ui.components.BusinessBrandAvatar
import com.example.ui.components.DeliveryStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MetricCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.LocalStatusColors
import com.example.util.ShareAndExportHelper
import com.example.util.formatDate
import com.example.util.formatMoney

enum class OrderFilter(val label: String) {
    ALL("Todos"),
    UNPAID("Sin abono"),
    PARTIAL("Abono parcial"),
    PAID("Pagado"),
    PENDING_DELIVERY("Por entregar")
}

@Composable
fun OrdersScreen(
    state: MainUiState,
    preselectedProductForOrder: ProductEntity?,
    onClearPreselectedProduct: () -> Unit,
    onCreateOrder: (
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
    ) -> Unit,
    onAddPayment: (orderId: String, amount: Double, method: PaymentMethod, note: String) -> Unit,
    onDeletePayment: (com.example.data.model.PaymentEntity) -> Unit,
    onUpdateOrderStatus: (String, DeliveryStatus) -> Unit,
    onDeleteOrder: (com.example.data.model.OrderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sym = state.settings.currencySymbol
    val statusColors = LocalStatusColors.current

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(OrderFilter.ALL) }
    var showNewOrderSheet by remember(preselectedProductForOrder) {
        mutableStateOf(preselectedProductForOrder != null)
    }
    var paymentDialogOrder by remember { mutableStateOf<OrderWithDetails?>(null) }
    var detailOrderId by remember { mutableStateOf<String?>(null) }
    var invoiceOrderId by remember { mutableStateOf<String?>(null) }

    val detailOrder = remember(detailOrderId, state.orders) {
        state.orders.firstOrNull { it.order.id == detailOrderId }
    }
    val invoiceOrder = remember(invoiceOrderId, state.orders) {
        state.orders.firstOrNull { it.order.id == invoiceOrderId }
    }

    val filteredOrders = remember(state.orders, searchQuery, activeFilter) {
        state.orders.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.order.customerName.contains(searchQuery, ignoreCase = true) ||
                item.order.orderNumber.contains(searchQuery, ignoreCase = true) ||
                item.order.customerPhone.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (activeFilter) {
                OrderFilter.ALL -> true
                OrderFilter.UNPAID -> item.paymentStatus == PaymentStatus.UNPAID && item.statusEnum != DeliveryStatus.CANCELLED
                OrderFilter.PARTIAL -> item.paymentStatus == PaymentStatus.PARTIAL && item.statusEnum != DeliveryStatus.CANCELLED
                OrderFilter.PAID -> item.paymentStatus == PaymentStatus.PAID && item.statusEnum != DeliveryStatus.CANCELLED
                OrderFilter.PENDING_DELIVERY -> item.statusEnum != DeliveryStatus.DELIVERED && item.statusEnum != DeliveryStatus.CANCELLED
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewOrderSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Nuevo pedido") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_order_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        BusinessBrandAvatar(settings = state.settings, size = 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = state.settings.businessName,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Control de pedidos y abonos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${state.stats.activeOrdersCount} activos",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            item {
                // Hero Balance Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "SALDO POR COBRAR",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        Text(
                            text = formatMoney(state.stats.totalPending, sym),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Cobrado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = formatMoney(state.stats.totalCollected, sym),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Ventas totales",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = formatMoney(state.stats.totalSales, sym),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Ganancia neta",
                        value = formatMoney(state.stats.netProfitAfterExpenses, sym),
                        subtitle = "Tras gastos",
                        icon = Icons.Rounded.TrendingUp,
                        tint = statusColors.profit,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Por cobrar",
                        value = "${state.stats.unpaidCount + state.stats.partialCount} pedidos",
                        subtitle = "${state.stats.paidCount} liquidados",
                        icon = Icons.Rounded.Payments,
                        tint = statusColors.partial,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orders_search_input"),
                    placeholder = { Text("Buscar por cliente, folio o teléfono...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OrderFilter.entries) { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("order_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredOrders.isEmpty()) {
                item {
                    EmptyStateView(
                        drawableRes = R.drawable.img_empty_orders,
                        title = if (state.orders.isEmpty()) "Aún no tienes pedidos" else "Sin resultados",
                        subtitle = if (state.orders.isEmpty()) {
                            "Registra tu primer pedido para llevar el control de abonos, saldos pendientes y generar mini facturas."
                        } else {
                            "Prueba cambiando los filtros o el texto de búsqueda."
                        },
                        actionLabel = if (state.orders.isEmpty()) "Registrar primer pedido" else null,
                        onAction = if (state.orders.isEmpty()) { { showNewOrderSheet = true } } else null
                    )
                }
            } else {
                items(filteredOrders, key = { it.order.id }) { orderWithDetails ->
                    OrderCard(
                        orderWithDetails = orderWithDetails,
                        currencySymbol = sym,
                        onClick = { detailOrderId = orderWithDetails.order.id },
                        onPayClick = { paymentDialogOrder = orderWithDetails },
                        onInvoiceClick = { invoiceOrderId = orderWithDetails.order.id },
                        onRemindClick = {
                            val msg = ShareAndExportHelper.buildPaymentReminderText(orderWithDetails, state.settings)
                            ShareAndExportHelper.shareText(context, msg, "Enviar recordatorio de pago")
                        }
                    )
                }
            }
        }
    }

    if (showNewOrderSheet) {
        NewOrderSheet(
            customers = state.customers,
            products = state.products,
            settings = state.settings,
            preselectedProduct = preselectedProductForOrder,
            onDismiss = {
                showNewOrderSheet = false
                onClearPreselectedProduct()
            },
            onSaveOrder = { customerId, name, phone, address, notes, items, discount, shipping, initPay, payMethod, dueDate, deductStock, saveClient ->
                onCreateOrder(
                    customerId, name, phone, address, notes, items,
                    discount, shipping, initPay, payMethod, dueDate, deductStock, saveClient
                )
                showNewOrderSheet = false
                onClearPreselectedProduct()
            }
        )
    }

    paymentDialogOrder?.let { order ->
        QuickPaymentDialog(
            orderWithDetails = order,
            currencySymbol = sym,
            onDismiss = { paymentDialogOrder = null },
            onConfirmPayment = { amount, method, note ->
                onAddPayment(order.order.id, amount, method, note)
                paymentDialogOrder = null
            }
        )
    }

    detailOrder?.let { order ->
        OrderDetailSheet(
            orderWithDetails = order,
            settings = state.settings,
            onDismiss = { detailOrderId = null },
            onStatusChange = { status -> onUpdateOrderStatus(order.order.id, status) },
            onAddPaymentClick = { paymentDialogOrder = order },
            onDeletePayment = onDeletePayment,
            onOpenInvoice = {
                detailOrderId = null
                invoiceOrderId = order.order.id
            },
            onDeleteOrder = {
                onDeleteOrder(order.order)
                detailOrderId = null
            }
        )
    }

    invoiceOrder?.let { order ->
        MiniInvoiceSheet(
            orderWithDetails = order,
            settings = state.settings,
            onDismiss = { invoiceOrderId = null }
        )
    }
}

@Composable
private fun OrderCard(
    orderWithDetails: OrderWithDetails,
    currencySymbol: String,
    onClick: () -> Unit,
    onPayClick: () -> Unit,
    onInvoiceClick: () -> Unit,
    onRemindClick: () -> Unit
) {
    val order = orderWithDetails.order
    val statusColors = LocalStatusColors.current
    val progress = if (order.totalAmount > 0.0) {
        (orderWithDetails.paidAmount / order.totalAmount).toFloat().coerceIn(0f, 1f)
    } else 1f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = order.orderNumber,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• ${formatDate(order.createdAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (order.notes.isNotBlank()) {
                        Text(
                            text = order.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PaymentStatusBadge(status = orderWithDetails.paymentStatus)
                    DeliveryStatusBadge(status = orderWithDetails.statusEnum)
                }
            }

            // Items preview
            val itemsSummary = orderWithDetails.items.joinToString(", ") { "${it.quantity}x ${it.productName}" }
            if (itemsSummary.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = itemsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            order.dueDateMillis?.let { due ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Event,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Entrega: ${formatDate(due)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Progress bar & Amounts
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.extraSmall),
                    color = when (orderWithDetails.paymentStatus) {
                        PaymentStatus.PAID -> statusColors.paid
                        PaymentStatus.PARTIAL -> statusColors.partial
                        PaymentStatus.UNPAID -> statusColors.unpaid
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Total: ${formatMoney(order.totalAmount, currencySymbol)} • Abonado: ${formatMoney(orderWithDetails.paidAmount, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (orderWithDetails.pendingBalance > 0.01) {
                            "Debe: ${formatMoney(orderWithDetails.pendingBalance, currencySymbol)}"
                        } else {
                            "Liquidado"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (orderWithDetails.pendingBalance > 0.01) statusColors.unpaid else statusColors.paid
                    )
                }
            }

            // Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(visible = orderWithDetails.pendingBalance > 0.01) {
                    Button(
                        onClick = onPayClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("order_pay_button_${order.id}")
                    ) {
                        Icon(Icons.Rounded.AttachMoney, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Abonar", maxLines = 1)
                    }
                }
                FilledTonalButton(
                    onClick = onInvoiceClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("order_invoice_button_${order.id}")
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Factura", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRemindClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("order_remind_button_${order.id}")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Enviar", maxLines = 1)
                }
            }
        }
    }
}
