package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PricingMethod
import com.example.data.model.ProductEntity
import com.example.data.model.ProductIcon
import com.example.data.preferences.BusinessSettings
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.LocalStatusColors
import com.example.util.copyUriToInternalStorage
import com.example.util.formatMoney
import com.example.util.formatPercent
import com.example.util.toImageVector

@Composable
fun ProductsScreen(
    state: MainUiState,
    onSaveProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val sym = state.settings.currencySymbol
    val statusColors = LocalStatusColors.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todas") }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val categories = remember(state.products) {
        listOf("Todas") + state.products.map { it.category.ifBlank { "General" } }.distinct().sorted()
    }

    val filteredProducts = remember(state.products, searchQuery, selectedCategory) {
        state.products.filter { p ->
            val matchesQuery = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.sku.contains(searchQuery, ignoreCase = true) ||
                p.category.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategory == "Todas" ||
                p.category.ifBlank { "General" } == selectedCategory
            matchesQuery && matchesCat
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingProduct = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Nuevo producto") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_product_fab")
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
                Column {
                    Text(
                        text = "Productos y Costos",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Calcula tus costos reales, margen de ganancia y precio sugerido",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.stats.lowStockCount > 0) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = statusColors.partialContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = statusColors.onPartialContainer
                            )
                            Text(
                                text = "Tienes ${state.stats.lowStockCount} producto(s) con stock bajo",
                                style = MaterialTheme.typography.labelLarge,
                                color = statusColors.onPartialContainer
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("products_search_input"),
                    placeholder = { Text("Buscar producto, categoría o código...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpiar")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }

            if (categories.size > 2) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category) }
                            )
                        }
                    }
                }
            }

            if (filteredProducts.isEmpty()) {
                item {
                    EmptyStateView(
                        drawableRes = R.drawable.img_empty_orders,
                        title = "Tu inventario está vacío",
                        subtitle = "Agrega tus productos con insumos, mano de obra y empaque para calcular automáticamente a cuánto venderlos.",
                        actionLabel = "Agregar primer producto",
                        onAction = {
                            editingProduct = null
                            showEditor = true
                        }
                    )
                }
            } else {
                items(filteredProducts, key = { it.id }) { product ->
                    ProductManageCard(
                        product = product,
                        currencySymbol = sym,
                        onClick = {
                            editingProduct = product
                            showEditor = true
                        }
                    )
                }
            }
        }
    }

    if (showEditor) {
        ProductEditorSheet(
            initialProduct = editingProduct,
            settings = state.settings,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                onSaveProduct(saved)
                showEditor = false
            },
            onDelete = { toDelete ->
                onDeleteProduct(toDelete)
                showEditor = false
            }
        )
    }
}

@Composable
private fun ProductManageCard(
    product: ProductEntity,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductThumbnail(product = product, size = 60.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = product.category.ifBlank { "General" }.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (product.lowStock) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = statusColors.partialContainer
                        ) {
                            Text(
                                text = "Stock: ${product.stock}",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColors.onPartialContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "• Stock: ${product.stock}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Costo: ${formatMoney(product.totalUnitCost, currencySymbol)}  •  Ganancia: ${formatMoney(product.netProfitPerUnit, currencySymbol)} (${formatPercent(product.actualMarginPercent)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColors.profit,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatMoney(product.effectivePrice, currencySymbol),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (product.showInCatalog) "En catálogo" else "Oculto",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductEditorSheet(
    initialProduct: ProductEntity?,
    settings: BusinessSettings,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit,
    onDelete: (ProductEntity) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sym = settings.currencySymbol
    val statusColors = LocalStatusColors.current

    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var category by remember { mutableStateOf(initialProduct?.category ?: "General") }
    var description by remember { mutableStateOf(initialProduct?.description ?: "") }
    var sku by remember { mutableStateOf(initialProduct?.sku ?: "") }

    var materialCostText by remember { mutableStateOf(initialProduct?.materialCost?.let { if (it == 0.0) "" else it.toString() } ?: "") }
    var laborCostText by remember { mutableStateOf(initialProduct?.laborCost?.let { if (it == 0.0) "" else it.toString() } ?: "") }
    var packagingCostText by remember { mutableStateOf(initialProduct?.packagingCost?.let { if (it == 0.0) "" else it.toString() } ?: "") }

    var marginText by remember {
        mutableStateOf((initialProduct?.desiredMarginPercent ?: settings.defaultMarginPercent).toString())
    }
    var taxText by remember {
        mutableStateOf((initialProduct?.taxOrFeePercent ?: settings.defaultTaxPercent).toString())
    }
    var pricingMethod by remember {
        mutableStateOf(PricingMethod.fromId(initialProduct?.pricingMethod ?: PricingMethod.MARKUP.id))
    }
    var customPriceText by remember {
        mutableStateOf(initialProduct?.customSellingPrice?.toString() ?: "")
    }

    var stockText by remember { mutableStateOf((initialProduct?.stock ?: 10).toString()) }
    var minStockText by remember { mutableStateOf((initialProduct?.minStockAlert ?: 3).toString()) }
    var showInCatalog by remember { mutableStateOf(initialProduct?.showInCatalog ?: true) }
    var selectedIcon by remember {
        mutableStateOf(ProductIcon.fromId(initialProduct?.iconId ?: ProductIcon.SHOPPING_BAG.id))
    }
    var imagePath by remember { mutableStateOf(initialProduct?.imagePath) }
    var accentColorHex by remember { mutableStateOf(initialProduct?.accentColorHex) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                copyUriToInternalStorage(context, it, "prod")?.let { savedPath ->
                    imagePath = savedPath
                }
            }
        }
    )

    // Live Cost & Price Preview Calculation
    val previewProduct = ProductEntity(
        id = initialProduct?.id ?: "",
        name = name,
        category = category,
        description = description,
        sku = sku,
        materialCost = materialCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        laborCost = laborCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        packagingCost = packagingCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        desiredMarginPercent = (marginText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 500.0),
        taxOrFeePercent = (taxText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 80.0),
        pricingMethod = pricingMethod.id,
        customSellingPrice = customPriceText.toDoubleOrNull()?.takeIf { it > 0.0 },
        stock = stockText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
        minStockAlert = minStockText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
        showInCatalog = showInCatalog,
        iconId = selectedIcon.id,
        imagePath = imagePath,
        accentColorHex = accentColorHex,
        createdAt = initialProduct?.createdAt
    )

    val cardColorChoices = listOf<Long?>(
        null, 0xFF0A7065, 0xFFB4432C, 0xFF3730A3, 0xFFBE185D, 0xFFB45309, 0xFF0369A1, 0xFF6D28D9
    )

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
                text = if (initialProduct == null) "Nuevo Producto y Calculadora" else "Editar Producto",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // Photo + Icon Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProductThumbnail(product = previewProduct, size = 72.dp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imagePath == null) "Subir foto" else "Cambiar foto")
                    }
                    if (imagePath != null) {
                        TextButton(onClick = { imagePath = null }) {
                            Text("Quitar foto")
                        }
                    }
                }
            }

            Text("Ícono y color del producto", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductIcon.entries) { icon ->
                    val isSelected = selectedIcon == icon
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.clickable { selectedIcon = icon }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = icon.toImageVector(),
                                contentDescription = icon.label,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(icon.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(cardColorChoices) { hex ->
                    val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                    val selected = accentColorHex == hex
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { accentColorHex = hex },
                        shape = CircleShape,
                        color = swatchColor,
                        border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null
                    ) {
                        if (hex == null) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Auto", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre del producto *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input"),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoría") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("Código / SKU") },
                    modifier = Modifier.weight(0.8f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción para el catálogo") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2
            )

            HorizontalDivider()

            // SMART CALCULATOR SECTION
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Calculadora de Costo y Precio de Venta",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = materialCostText,
                    onValueChange = { materialCostText = it },
                    label = { Text("Insumos ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_material_cost_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = laborCostText,
                    onValueChange = { laborCostText = it },
                    label = { Text("Mano obra ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = packagingCostText,
                    onValueChange = { packagingCostText = it },
                    label = { Text("Empaque ($sym)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PricingMethod.entries.forEach { method ->
                    FilterChip(
                        selected = pricingMethod == method,
                        onClick = { pricingMethod = method },
                        label = { Text(method.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Text(
                text = pricingMethod.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = marginText,
                    onValueChange = { marginText = it },
                    label = { Text("% Ganancia") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = taxText,
                    onValueChange = { taxText = it },
                    label = { Text("% Comisión / Imp.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25, 40, 60, 80, 100).forEach { pct ->
                    AssistChip(
                        onClick = { marginText = pct.toString() },
                        label = { Text("$pct%") }
                    )
                }
            }

            // Live Result Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Costo unitario total:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            formatMoney(previewProduct.totalUnitCost, sym),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Precio sugerido de venta:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            formatMoney(previewProduct.suggestedPrice, sym),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (previewProduct.feeAmount > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Comisión / Impuesto estimado:", style = MaterialTheme.typography.bodySmall)
                            Text(formatMoney(previewProduct.feeAmount, sym), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ganancia neta por unidad:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${formatMoney(previewProduct.netProfitPerUnit, sym)} (${formatPercent(previewProduct.actualMarginPercent)} margen)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (previewProduct.netProfitPerUnit >= 0) statusColors.profit else statusColors.unpaid
                        )
                    }
                }
            }

            OutlinedTextField(
                value = customPriceText,
                onValueChange = { customPriceText = it },
                label = { Text("Precio final personalizado (opcional, deja vacío para usar sugerido)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                trailingIcon = {
                    if (customPriceText.isNotEmpty()) {
                        TextButton(onClick = { customPriceText = "" }) {
                            Text("Sugerido")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            HorizontalDivider()

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Stock actual") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = minStockText,
                    onValueChange = { minStockText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Alerta stock bajo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mostrar en mi catálogo visual", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = showInCatalog, onCheckedChange = { showInCatalog = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onSave(previewProduct.copy(name = name.trim(), category = category.trim().ifBlank { "General" })) },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_product_button")
                ) {
                    Text("Guardar producto")
                }
                if (initialProduct != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.height(52.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar producto")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && initialProduct != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar producto?") },
            text = { Text("Se eliminará \"${initialProduct.name}\" de tu inventario y catálogo.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialProduct)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}
