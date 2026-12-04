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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BusinessIcon
import com.example.data.preferences.AppBackgroundStyle
import com.example.data.preferences.BusinessSettings
import com.example.ui.MainUiState
import com.example.ui.components.BusinessBrandAvatar
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.CardCornerStyle
import com.example.ui.theme.ThemeMode
import com.example.util.copyUriToInternalStorage
import com.example.util.toImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeAndBackupScreen(
    state: MainUiState,
    userEmail: String?,
    onSignOut: () -> Unit,
    onUpdateSettings: ((BusinessSettings) -> BusinessSettings) -> Unit,
    onGenerateBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = state.settings

    var businessName by remember(settings.businessName) { mutableStateOf(settings.businessName) }
    var businessSlogan by remember(settings.businessSlogan) { mutableStateOf(settings.businessSlogan) }
    var businessPhone by remember(settings.businessPhone) { mutableStateOf(settings.businessPhone) }
    var paymentInfo by remember(settings.businessPaymentInfo) { mutableStateOf(settings.businessPaymentInfo) }
    var invoiceFooter by remember(settings.invoiceFooter) { mutableStateOf(settings.invoiceFooter) }
    var currencySymbol by remember(settings.currencySymbol) { mutableStateOf(settings.currencySymbol) }
    var defaultMargin by remember(settings.defaultMarginPercent) { mutableStateOf(settings.defaultMarginPercent.toString()) }
    var defaultTax by remember(settings.defaultTaxPercent) { mutableStateOf(settings.defaultTaxPercent.toString()) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                copyUriToInternalStorage(context, it, "logo")?.let { path ->
                    onUpdateSettings { s -> s.copy(businessLogoPath = path) }
                    onShowMessage("Logo actualizado")
                }
            }
        }
    )

    val backgroundPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                copyUriToInternalStorage(context, it, "bg_photo")?.let { path ->
                    onUpdateSettings { s ->
                        s.copy(
                            backgroundStyleId = AppBackgroundStyle.PHOTO.id,
                            backgroundPhotoPath = path
                        )
                    }
                    onShowMessage("Fondo de pantalla actualizado")
                }
            }
        }
    )

    val catalogBannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                copyUriToInternalStorage(context, it, "cat_banner")?.let { path ->
                    onUpdateSettings { s -> s.copy(catalogBannerPath = path) }
                    onShowMessage("Portada del catálogo actualizada")
                }
            }
        }
    )

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            uri?.let { dest ->
                scope.launch {
                    val json = onGenerateBackupJson()
                    val ok = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openOutputStream(dest)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            }
                        }.isSuccess
                    }
                    onShowMessage(if (ok) "Respaldo exportado con éxito" else "No se pudo guardar el respaldo")
                }
            }
        }
    )

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let { src ->
                scope.launch {
                    val json = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(src)?.bufferedReader()?.use { it.readText() }
                        }.getOrNull()
                    }
                    if (json != null) {
                        onRestoreBackupJson(json)
                    } else {
                        onShowMessage("No se pudo leer el archivo seleccionado")
                    }
                }
            }
        }
    )

    val invoiceColorChoices = listOf(
        0xFF0A7065L, 0xFFB4432CL, 0xFF3730A3L, 0xFFBE185DL,
        0xFFB45309L, 0xFF0369A1L, 0xFF6D28D9L, 0xFF334155L
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Personalización y Nube",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Fondos, colores, íconos, mini facturas y sincronización multidispositivo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Custom Backgrounds & Catalog Banner
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Fondos y Portada Visual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Text("Estilo de fondo de la aplicación", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppBackgroundStyle.entries.forEach { bgStyle ->
                            val selected = settings.backgroundStyle == bgStyle
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (bgStyle == AppBackgroundStyle.PHOTO && settings.backgroundPhotoPath == null) {
                                        backgroundPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        onUpdateSettings { it.copy(backgroundStyleId = bgStyle.id) }
                                    }
                                },
                                leadingIcon = if (bgStyle == AppBackgroundStyle.AURORA) {
                                    { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(bgStyle.label) },
                                modifier = Modifier.testTag("bg_style_${bgStyle.id}")
                            )
                        }
                    }

                    if (settings.backgroundStyle != AppBackgroundStyle.SOLID) {
                        Column {
                            val pct = (settings.backgroundOpacity * 100).roundToInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (settings.backgroundStyle == AppBackgroundStyle.PHOTO) {
                                        "Visibilidad de tu foto de fondo"
                                    } else {
                                        "Intensidad del fondo"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = settings.backgroundOpacity.toFloat().coerceIn(0.05f, 0.9f),
                                onValueChange = { value ->
                                    onUpdateSettings { it.copy(backgroundOpacity = value.toDouble()) }
                                },
                                valueRange = 0.05f..0.9f
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                backgroundPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_background_photo_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (settings.backgroundPhotoPath == null) "Subir fondo" else "Cambiar fondo", maxLines = 1)
                        }
                        if (settings.backgroundPhotoPath != null) {
                            TextButton(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            backgroundPhotoPath = null,
                                            backgroundStyleId = AppBackgroundStyle.AURORA.id
                                        )
                                    }
                                }
                            ) {
                                Text("Quitar")
                            }
                        }
                    }

                    val bgPhotoFile = settings.backgroundPhotoPath?.let { File(it) }?.takeIf { it.exists() }
                    if (bgPhotoFile != null) {
                        AsyncImage(
                            model = bgPhotoFile,
                            contentDescription = "Vista previa de fondo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                    }

                    Text("Portada personalizada del catálogo", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                catalogBannerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_catalog_banner_button")
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (settings.catalogBannerPath == null) "Foto de portada" else "Cambiar portada", maxLines = 1)
                        }
                        if (settings.catalogBannerPath != null) {
                            TextButton(onClick = { onUpdateSettings { it.copy(catalogBannerPath = null) } }) {
                                Text("Restaurar")
                            }
                        }
                    }
                }
            }
        }

        // 2. Visual Theme & Icon Customization
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Apariencia, Colores e Íconos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Text("Paleta de color de la app", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppThemePalette.entries.forEach { palette ->
                            val selected = settings.paletteId == palette.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(70.dp)
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(
                                                paletteId = palette.id,
                                                invoiceAccentHex = palette.previewHex
                                            )
                                        }
                                    }
                                    .testTag("palette_${palette.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(palette.previewHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Seleccionado", tint = Color.White)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = palette.displayName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Text("Modo de pantalla", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeModeId == mode.id,
                                onClick = { onUpdateSettings { it.copy(themeModeId = mode.id) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Text("Estilo de bordes y tarjetas", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardCornerStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.cornerStyleId == style.id,
                                onClick = { onUpdateSettings { it.copy(cornerStyleId = style.id) } },
                                label = { Text(style.label) }
                            )
                        }
                    }

                    Text("Ícono o logo de tu marca", style = MaterialTheme.typography.labelLarge)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BusinessBrandAvatar(settings = settings, size = 56.dp)
                        OutlinedButton(
                            onClick = {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Subir logo")
                        }
                        if (settings.businessLogoPath != null) {
                            TextButton(onClick = { onUpdateSettings { it.copy(businessLogoPath = null) } }) {
                                Text("Usar ícono")
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BusinessIcon.entries) { icon ->
                            val isSelected = settings.businessIconId == icon.id
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.clickable {
                                    onUpdateSettings { it.copy(businessIconId = icon.id, businessLogoPath = null) }
                                }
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
                }
            }
        }

        // 3. Business & Invoice Personalization
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Datos del Negocio y Mini Factura", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text("Nombre de tu negocio") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = businessSlogan,
                        onValueChange = { businessSlogan = it },
                        label = { Text("Eslogan o descripción corta") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = businessPhone,
                        onValueChange = { businessPhone = it },
                        label = { Text("Teléfono / WhatsApp para pedidos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = paymentInfo,
                        onValueChange = { paymentInfo = it },
                        label = { Text("Datos bancarios / transferencia en factura") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                    OutlinedTextField(
                        value = invoiceFooter,
                        onValueChange = { invoiceFooter = it },
                        label = { Text("Mensaje al pie de la mini factura") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text("Moneda y márgenes predeterminados", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = currencySymbol,
                            onValueChange = { currencySymbol = it },
                            label = { Text("Símbolo") },
                            modifier = Modifier.weight(0.8f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = defaultMargin,
                            onValueChange = { defaultMargin = it },
                            label = { Text("% Margen") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = defaultTax,
                            onValueChange = { defaultTax = it },
                            label = { Text("% Comisión") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("$", "MXN ", "COP ", "S/ ", "€", "Q").forEach { sym ->
                            AssistChip(onClick = { currencySymbol = sym }, label = { Text(sym.trim()) })
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Color de encabezado de Mini Facturas", style = MaterialTheme.typography.labelLarge)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(invoiceColorChoices) { hex ->
                            val selected = settings.invoiceAccentHex == hex
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .clickable { onUpdateSettings { it.copy(invoiceAccentHex = hex) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Color elegido", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mostrar historial de abonos en factura", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.invoiceShowPayments,
                            onCheckedChange = { checked -> onUpdateSettings { it.copy(invoiceShowPayments = checked) } }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Descontar inventario al crear pedido", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.autoDeductStock,
                            onCheckedChange = { checked -> onUpdateSettings { it.copy(autoDeductStock = checked) } }
                        )
                    }

                    Button(
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    businessName = businessName.trim().ifBlank { "Mi Negocio" },
                                    businessSlogan = businessSlogan.trim(),
                                    businessPhone = businessPhone.trim(),
                                    businessPaymentInfo = paymentInfo.trim(),
                                    invoiceFooter = invoiceFooter.trim().ifBlank { "¡Gracias por tu compra!" },
                                    currencySymbol = currencySymbol.ifBlank { "$" },
                                    defaultMarginPercent = defaultMargin.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: 40.0,
                                    defaultTaxPercent = defaultTax.toDoubleOrNull()?.coerceIn(0.0, 80.0) ?: 0.0
                                )
                            }
                            onShowMessage("Cambios guardados en la nube")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_business_settings_button")
                    ) {
                        Text("Guardar datos del negocio")
                    }
                }
            }
        }

        // 4. Cloud Sync Account & JSON Backup
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Sincronización en la Nube Activa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Cuenta conectada: ${userEmail?.ifBlank { null } ?: "Sesión de Google activa"}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Tus pedidos, abonos, productos, clientes y configuración se sincronizan en tiempo real con Firebase. Inicia sesión con la misma cuenta de Google en otro teléfono o tablet para ver todo al instante.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cerrar sesión de Google")
                    }

                    Text("Respaldo adicional en archivo (.json)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                exportBackupLauncher.launch("pedidopro_respaldo_${System.currentTimeMillis()}.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_backup_button")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exportar")
                        }
                        OutlinedButton(
                            onClick = {
                                importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_backup_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Importar")
                        }
                    }
                }
            }
        }
    }
}
