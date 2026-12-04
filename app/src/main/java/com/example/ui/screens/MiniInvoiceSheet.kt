package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderWithDetails
import com.example.data.model.PaymentMethod
import com.example.data.preferences.BusinessSettings
import com.example.ui.components.BusinessBrandAvatar
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.util.ShareAndExportHelper
import com.example.util.formatDate
import com.example.util.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniInvoiceSheet(
    orderWithDetails: OrderWithDetails,
    settings: BusinessSettings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accentColor = Color(settings.invoiceAccentHex)
    val sym = settings.currencySymbol
    val order = orderWithDetails.order

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Vista previa de Mini Factura",
                style = MaterialTheme.typography.titleLarge
            )

            // Printable receipt card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = Color.White,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, Color(0xFFE5E0D8))
            ) {
                Column {
                    // Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accentColor)
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                BusinessBrandAvatar(settings = settings, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = settings.businessName,
                                        fontFamily = PlayfairDisplayFamily,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (settings.invoiceShowSlogan && settings.businessSlogan.isNotBlank()) {
                                        Text(
                                            text = settings.businessSlogan,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                    if (settings.businessPhone.isNotBlank()) {
                                        Text(
                                            text = "Tel: ${settings.businessPhone}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = order.orderNumber,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatDate(order.createdAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CLIENTE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF6B7280)
                                )
                                Text(
                                    text = order.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF111827),
                                    fontWeight = FontWeight.Bold
                                )
                                if (order.customerPhone.isNotBlank()) {
                                    Text(
                                        text = order.customerPhone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF4B5563)
                                    )
                                }
                                if (order.deliveryAddress.isNotBlank()) {
                                    Text(
                                        text = order.deliveryAddress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF4B5563)
                                    )
                                }
                            }
                            PaymentStatusBadge(status = orderWithDetails.paymentStatus)
                        }

                        HorizontalDivider(color = Color(0xFFE5E7EB))

                        Text(
                            text = "PRODUCTOS / CONCEPTOS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF6B7280)
                        )

                        orderWithDetails.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.quantity}x ${item.productName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF111827),
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${formatMoney(item.unitPrice, sym)} c/u",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF6B7280)
                                    )
                                }
                                Text(
                                    text = formatMoney(item.lineTotal, sym),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF111827),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFFE5E7EB))

                        if (order.discountAmount > 0.0) {
                            InvoiceRow("Descuento", "-${formatMoney(order.discountAmount, sym)}")
                        }
                        if (order.shippingFee > 0.0) {
                            InvoiceRow("Envío", formatMoney(order.shippingFee, sym))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "TOTAL",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Text(
                                text = formatMoney(order.totalAmount, sym),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }

                        InvoiceRow("Total abonado", formatMoney(orderWithDetails.paidAmount, sym))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Saldo pendiente",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Text(
                                text = formatMoney(orderWithDetails.pendingBalance, sym),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (orderWithDetails.pendingBalance > 0.01) Color(0xFFDC2626) else Color(0xFF047857)
                            )
                        }

                        if (settings.invoiceShowPayments && orderWithDetails.payments.isNotEmpty()) {
                            HorizontalDivider(color = Color(0xFFE5E7EB))
                            Text(
                                text = "HISTORIAL DE ABONOS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B7280)
                            )
                            orderWithDetails.payments.forEach { pay ->
                                val method = PaymentMethod.fromId(pay.method).label
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${formatDate(pay.paidAt)} • $method",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF4B5563)
                                    )
                                    Text(
                                        text = formatMoney(pay.amount, sym),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF111827)
                                    )
                                }
                            }
                        }

                        if (settings.businessPaymentInfo.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = accentColor.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = settings.businessPaymentInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF374151),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Text(
                            text = settings.invoiceFooter,
                            style = MaterialTheme.typography.titleSmall,
                            color = accentColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Share actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { ShareAndExportHelper.shareMiniInvoiceAsPng(context, orderWithDetails, settings) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_invoice_png_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Imagen PNG")
                }

                FilledTonalButton(
                    onClick = { ShareAndExportHelper.shareMiniInvoiceAsPdf(context, orderWithDetails, settings) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_invoice_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Archivo PDF")
                }
            }

            OutlinedButton(
                onClick = {
                    val msg = ShareAndExportHelper.buildPaymentReminderText(orderWithDetails, settings)
                    ShareAndExportHelper.shareText(context, msg, "Enviar resumen por mensaje")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_invoice_text_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enviar resumen por WhatsApp / Texto")
            }
        }
    }
}

@Composable
private fun InvoiceRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF4B5563)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF111827)
        )
    }
}
