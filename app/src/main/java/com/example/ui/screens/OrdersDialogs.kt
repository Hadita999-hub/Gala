package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerEntity
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderWithDetails
import com.example.data.model.PaymentEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductEntity
import com.example.data.preferences.BusinessSettings
import com.example.data.repository.DraftOrderItem
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.LocalStatusColors
import com.example.util.formatDate
import com.example.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewOrderSheet(
    customers: List<CustomerEntity>,
    products: List<ProductEntity>,
    settings: BusinessSettings,
    preselectedProduct: ProductEntity?,
    onDismiss: () -> Unit,
    onSaveOrder: (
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
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sym = settings.currencySymbol

    var selectedCustomerId by remember { mutableStateOf<String?>(null) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var saveNewCustomer by remember { mutableStateOf(true) }
    var deductStock by remember { mutableStateOf(settings.autoDeductStock) }

    val draftItems = remember {
        mutableStateListOf<DraftOrderItem>().apply {
            if (preselectedProduct != null) {
                add(
                    DraftOrderItem(
                        productId = preselectedProduct.id,
                        productName = preselectedProduct.name,
                        quantity = 1,
                        unitCost = preselectedProduct.totalUnitCost,
                        unitPrice = preselectedProduct.effectivePrice
                    )
                )
            }
        }
    }

    var customItemName by remember { mutableStateOf("") }
    var customItemPrice by remember { mutableStateOf("") }
    var customItemQty by remember { mutableStateOf("1") }

    var discountText by remember { mutableStateOf("") }
    var shippingText by remember { mutableStateOf("") }
    var initialPaymentText by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var dueDateMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val subtotal = draftItems.sumOf { it.lineTotal }
    val discount = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val shipping = shippingText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val total = (subtotal - discount + shipping).coerceAtLeast(0.0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Nuevo Pedido",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            if (customers.isNotEmpty()) {
                Text(
                    text = "Cliente existente (opcional)",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(customers) { customer ->
                        FilterChip(
                            selected = selectedCustomerId == customer.id,
                            onClick = {
                                if (selectedCustomerId == customer.id) {
                                    selectedCustomerId = null
                                } else {
                                    selectedCustomerId = customer.id
                                    customerName = customer.name
                                    customerPhone = customer.phone
                                    deliveryAddress = customer.address
                                }
                            },
                            label = { Text(customer.name) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = {
                    customerName = it
                    selectedCustomerId = null
                },
                label = { Text("Nombre del cliente *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_customer_name_input"),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Teléfono / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = deliveryAddress,
                    onValueChange = { deliveryAddress = it },
                    label = { Text("Dirección / Punto entrega") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            if (selectedCustomerId == null && customerName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { saveNewCustomer = !saveNewCustomer }
                ) {
                    Checkbox(
                        checked = saveNewCustomer,
                        onCheckedChange = { saveNewCustomer = it }
                    )
                    Text(
                        text = "Guardar en directorio de clientes",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Agregar productos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (products.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(products) { product ->
                        AssistChip(
                            onClick = {
                                val existingIdx = draftItems.indexOfFirst { it.productId == product.id }
                                if (existingIdx >= 0) {
                                    val curr = draftItems[existingIdx]
                                    draftItems[existingIdx] = curr.copy(quantity = curr.quantity + 1)
                                } else {
                                    draftItems.add(
                                        DraftOrderItem(
                                            productId = product.id,
                                            productName = product.name,
                                            quantity = 1,
                                            unitCost = product.totalUnitCost,
                                            unitPrice = product.effectivePrice
                                        )
                                    )
                                }
                            },
                            label = {
                                Text("${product.name} (${formatMoney(product.effectivePrice, sym)})")
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            // Manual item row
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "O agregar concepto personalizado",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customItemName,
                            onValueChange = { customItemName = it },
                            label = { Text("Producto / Servicio") },
                            modifier = Modifier.weight(1.6f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = customItemQty,
                            onValueChange = { customItemQty = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Cant.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = customItemPrice,
                            onValueChange = { customItemPrice = it },
                            label = { Text("Precio") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val price = customItemPrice.toDoubleOrNull() ?: 0.0
                            val qty = (customItemQty.toIntOrNull() ?: 1).coerceAtLeast(1)
                            if (customItemName.isNotBlank() && price > 0.0) {
                                draftItems.add(
                                    DraftOrderItem(
                                        productId = null,
                                        productName = customItemName.trim(),
                                        quantity = qty,
                                        unitCost = 0.0,
                                        unitPrice = price
                                    )
                                )
                                customItemName = ""
                                customItemPrice = ""
                                customItemQty = "1"
                            }
                        },
                        enabled = customItemName.isNotBlank() && (customItemPrice.toDoubleOrNull() ?: 0.0) > 0.0
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Añadir línea")
                    }
                }
            }

            // Draft Items List
            draftItems.forEachIndexed { index, item ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${formatMoney(item.unitPrice, sym)} c/u • Sub: ${formatMoney(item.lineTotal, sym)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (item.quantity > 1) {
                                        draftItems[index] = item.copy(quantity = item.quantity - 1)
                                    } else {
                                        draftItems.removeAt(index)
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Disminuir")
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    draftItems[index] = item.copy(quantity = item.quantity + 1)
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Aumentar")
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text("Descuento ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = shippingText,
                    onValueChange = { shippingText = it },
                    label = { Text("Envío ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            // Payment & Due Date
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total del pedido:", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = formatMoney(total, sym),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = initialPaymentText,
                        onValueChange = { initialPaymentText = it },
                        label = { Text("Abono / Anticipo inicial ($sym)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { initialPaymentText = "0" },
                            label = { Text("Sin abono") }
                        )
                        AssistChip(
                            onClick = { initialPaymentText = String.format(java.util.Locale.US, "%.2f", total * 0.5) },
                            label = { Text("50% anticipo") }
                        )
                        AssistChip(
                            onClick = { initialPaymentText = String.format(java.util.Locale.US, "%.2f", total) },
                            label = { Text("100% pagado") }
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PaymentMethod.entries) { method ->
                            FilterChip(
                                selected = selectedPaymentMethod == method,
                                onClick = { selectedPaymentMethod = method },
                                label = { Text(method.label) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        dueDateMillis?.let { "Entrega: ${formatDate(it)}" } ?: "Fecha de entrega (opcional)"
                    )
                }
                if (dueDateMillis != null) {
                    TextButton(onClick = { dueDateMillis = null }) {
                        Text("Quitar")
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notas / Detalles (talla, color, horario...)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Descontar productos del inventario", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = deductStock, onCheckedChange = { deductStock = it })
            }

            Button(
                onClick = {
                    val initPay = initialPaymentText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onSaveOrder(
                        selectedCustomerId,
                        customerName,
                        customerPhone,
                        deliveryAddress,
                        notes,
                        draftItems.toList(),
                        discount,
                        shipping,
                        initPay,
                        selectedPaymentMethod,
                        dueDateMillis,
                        deductStock,
                        saveNewCustomer
                    )
                },
                enabled = customerName.isNotBlank() && draftItems.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_order_button")
            ) {
                Text("Guardar pedido (${formatMoney(total, sym)})")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueDateMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun QuickPaymentDialog(
    orderWithDetails: OrderWithDetails,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirmPayment: (amount: Double, method: PaymentMethod, note: String) -> Unit
) {
    val pending = orderWithDetails.pendingBalance
    var amountText by remember {
        mutableStateOf(String.format(java.util.Locale.US, "%.2f", pending))
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar abono • ${orderWithDetails.order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Cliente: ${orderWithDetails.order.customerName}\nSaldo pendiente: ${formatMoney(pending, currencySymbol)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Monto del abono ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { amountText = String.format(java.util.Locale.US, "%.2f", pending * 0.5) },
                        label = { Text("50%") }
                    )
                    AssistChip(
                        onClick = { amountText = String.format(java.util.Locale.US, "%.2f", pending) },
                        label = { Text("Liquidar todo") }
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.entries) { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota (opcional, ej. Folio transferencia)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) onConfirmPayment(amt, method, note)
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_payment_button")
            ) {
                Text("Guardar abono")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailSheet(
    orderWithDetails: OrderWithDetails,
    settings: BusinessSettings,
    onDismiss: () -> Unit,
    onStatusChange: (DeliveryStatus) -> Unit,
    onAddPaymentClick: () -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onOpenInvoice: () -> Unit,
    onDeleteOrder: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sym = settings.currencySymbol
    val order = orderWithDetails.order
    val statusColors = LocalStatusColors.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${order.orderNumber} • ${order.customerName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Creado el ${formatDate(order.createdAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PaymentStatusBadge(status = orderWithDetails.paymentStatus)
            }

            if (order.customerPhone.isNotBlank() || order.deliveryAddress.isNotBlank() || order.notes.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (order.customerPhone.isNotBlank()) {
                            Text("Teléfono: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (order.deliveryAddress.isNotBlank()) {
                            Text("Entrega: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (order.notes.isNotBlank()) {
                            Text("Notas: ${order.notes}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Text("Estado de entrega", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DeliveryStatus.entries) { status ->
                    FilterChip(
                        selected = orderWithDetails.statusEnum == status,
                        onClick = { onStatusChange(status) },
                        label = { Text(status.label) }
                    )
                }
            }

            HorizontalDivider()
            Text("Productos", style = MaterialTheme.typography.titleSmall)
            orderWithDetails.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        formatMoney(item.lineTotal, sym),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleMedium)
                        Text(formatMoney(order.totalAmount, sym), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Abonado", style = MaterialTheme.typography.bodyMedium)
                        Text(formatMoney(orderWithDetails.paidAmount, sym), color = statusColors.paid, fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Saldo pendiente", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            formatMoney(orderWithDetails.pendingBalance, sym),
                            color = if (orderWithDetails.pendingBalance > 0.01) statusColors.unpaid else statusColors.paid,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Historial de abonos", style = MaterialTheme.typography.titleSmall)
                if (orderWithDetails.pendingBalance > 0.01) {
                    TextButton(onClick = onAddPaymentClick) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Registrar abono")
                    }
                }
            }

            if (orderWithDetails.payments.isEmpty()) {
                Text(
                    text = "Sin abonos registrados aún.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                orderWithDetails.payments.forEach { pay ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${formatMoney(pay.amount, sym)} • ${PaymentMethod.fromId(pay.method).label}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatDate(pay.paidAt) + if (pay.note.isNotBlank()) " • ${pay.note}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeletePayment(pay) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar abono",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenInvoice,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Mini Factura")
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar pedido")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar pedido?") },
            text = { Text("Se eliminará ${order.orderNumber} junto con su historial de abonos.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteOrder()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}
