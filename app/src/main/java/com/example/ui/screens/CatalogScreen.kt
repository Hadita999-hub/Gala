package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ProductEntity
import com.example.data.model.ProductIcon
import com.example.ui.MainUiState
import com.example.ui.components.BusinessBrandAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.util.ShareAndExportHelper
import com.example.util.formatMoney
import com.example.util.toImageVector
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    state: MainUiState,
    onToggleColumns: (Int) -> Unit,
    onOrderFromProduct: (ProductEntity) -> Unit,
    onGoToProducts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sym = state.settings.currencySymbol
    val cols = state.settings.catalogColumns.coerceIn(1, 2)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var onlyInStock by remember { mutableStateOf(false) }
    var previewProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val catalogProducts = remember(state.products) {
        state.products.filter { it.showInCatalog }
    }
    val categories = remember(catalogProducts) {
        listOf("Todos") + catalogProducts.map { it.category.ifBlank { "General" } }.distinct().sorted()
    }
    val visibleProducts = remember(catalogProducts, searchQuery, selectedCategory, onlyInStock) {
        catalogProducts.filter { p ->
            val matchQuery = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.description.contains(searchQuery, ignoreCase = true)
            val matchCat = selectedCategory == "Todos" ||
                p.category.ifBlank { "General" } == selectedCategory
            val matchStock = !onlyInStock || p.stock > 0
            matchQuery && matchCat && matchStock
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(cols),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(cols) }) {
            // Custom Storefront Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                val bannerFile = state.settings.catalogBannerPath?.let { File(it) }?.takeIf { it.exists() }
                if (bannerFile != null) {
                    AsyncImage(
                        model = bannerFile,
                        contentDescription = "Portada personalizada del catálogo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_catalog_banner),
                        contentDescription = "Portada del catálogo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        BusinessBrandAvatar(settings = state.settings, size = 50.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = state.settings.businessName,
                                fontFamily = PlayfairDisplayFamily,
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.settings.businessSlogan.ifBlank { "Catálogo oficial" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "${catalogProducts.size} ítems",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(cols) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { ShareAndExportHelper.shareCatalogAsText(context, catalogProducts, state.settings) },
                    enabled = catalogProducts.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_catalog_text_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Texto", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { ShareAndExportHelper.shareCatalogPosterAsPng(context, catalogProducts, state.settings) },
                    enabled = catalogProducts.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_catalog_png_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Imagen", maxLines = 1)
                }
                IconButton(
                    onClick = { onToggleColumns(if (cols == 2) 1 else 2) }
                ) {
                    Icon(
                        imageVector = if (cols == 2) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = "Cambiar vista de catálogo"
                    )
                }
            }
        }

        item(span = { GridItemSpan(cols) }) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar en catálogo...") },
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

        item(span = { GridItemSpan(cols) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = onlyInStock,
                        onClick = { onlyInStock = !onlyInStock },
                        label = { Text("Solo disponibles") }
                    )
                }
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) }
                    )
                }
            }
        }

        if (visibleProducts.isEmpty()) {
            item(span = { GridItemSpan(cols) }) {
                EmptyStateView(
                    drawableRes = R.drawable.img_empty_orders,
                    title = "Catálogo sin productos",
                    subtitle = "Agrega productos en la pestaña Productos y activa \"Mostrar en mi catálogo\" para armar tu vitrina.",
                    actionLabel = "Ir a Productos",
                    onAction = onGoToProducts
                )
            }
        } else {
            items(visibleProducts, key = { it.id }) { product ->
                CatalogProductCard(
                    product = product,
                    currencySymbol = sym,
                    isCompactGrid = cols == 2,
                    onClick = { previewProduct = product },
                    onQuickOrder = { onOrderFromProduct(product) }
                )
            }
        }
    }

    previewProduct?.let { product ->
        ModalBottomSheet(onDismissRequest = { previewProduct = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProductThumbnail(product = product, size = 76.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatMoney(product.effectivePrice, sym),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (product.description.isNotBlank()) {
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (product.stock > 0) "Disponible: ${product.stock} unidades" else "Disponible bajo pedido",
                    style = MaterialTheme.typography.labelLarge
                )
                Button(
                    onClick = {
                        previewProduct = null
                        onOrderFromProduct(product)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Crear pedido con este producto")
                }
            }
        }
    }
}

@Composable
private fun CatalogProductCard(
    product: ProductEntity,
    currencySymbol: String,
    isCompactGrid: Boolean,
    onClick: () -> Unit,
    onQuickOrder: () -> Unit
) {
    val imageFile = product.imagePath?.let { File(it) }?.takeIf { it.exists() }
    val customTint = product.accentColorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        if (isCompactGrid) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp)
                        .background(customTint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (imageFile != null) {
                        AsyncImage(
                            model = imageFile,
                            contentDescription = product.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = ProductIcon.fromId(product.iconId).toImageVector(),
                            contentDescription = product.name,
                            tint = customTint,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (product.stock > 0) "Disp: ${product.stock}" else "Sobre pedido",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = product.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = customTint,
                        maxLines = 1
                    )
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (product.description.isNotBlank()) {
                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatMoney(product.effectivePrice, currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = customTint
                        )
                        IconButton(
                            onClick = onQuickOrder,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AddShoppingCart,
                                contentDescription = "Agregar a pedido",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProductThumbnail(product = product, size = 68.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(product.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = customTint)
                    Text(product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (product.description.isNotBlank()) {
                        Text(
                            product.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatMoney(product.effectivePrice, currencySymbol),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = customTint
                    )
                    IconButton(onClick = onQuickOrder) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = "Pedir", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
