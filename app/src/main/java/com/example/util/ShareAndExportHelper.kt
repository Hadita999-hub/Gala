package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.OrderWithDetails
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.preferences.BusinessSettings
import java.io.File
import java.io.FileOutputStream

object ShareAndExportHelper {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareText(context: Context, text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun buildPaymentReminderText(order: OrderWithDetails, settings: BusinessSettings): String {
        val sym = settings.currencySymbol
        return buildString {
            appendLine("Hola ${order.order.customerName}, te saludamos de *${settings.businessName}*.")
            appendLine()
            appendLine("Resumen de tu pedido *${order.order.orderNumber}*:")
            order.items.forEach { item ->
                appendLine("• ${item.quantity}x ${item.productName}: ${formatMoney(item.lineTotal, sym)}")
            }
            appendLine()
            appendLine("Total: *${formatMoney(order.order.totalAmount, sym)}*")
            appendLine("Abonado: ${formatMoney(order.paidAmount, sym)}")
            if (order.pendingBalance > 0.01) {
                appendLine("Saldo pendiente: *${formatMoney(order.pendingBalance, sym)}*")
            } else {
                appendLine("Estado: *Pagado completo*")
            }
            if (settings.businessPaymentInfo.isNotBlank()) {
                appendLine()
                appendLine("Datos de pago: ${settings.businessPaymentInfo}")
            }
            if (settings.invoiceFooter.isNotBlank()) {
                appendLine()
                append(settings.invoiceFooter)
            }
        }
    }

    fun shareCatalogAsText(context: Context, products: List<ProductEntity>, settings: BusinessSettings) {
        val sym = settings.currencySymbol
        val grouped = products.filter { it.showInCatalog }.groupBy { it.category.ifBlank { "General" } }
        val text = buildString {
            appendLine("✨ *CATÁLOGO - ${settings.businessName.uppercase()}* ✨")
            if (settings.businessSlogan.isNotBlank()) {
                appendLine("_${settings.businessSlogan}_")
            }
            appendLine()
            grouped.forEach { (category, items) ->
                appendLine("📌 *$category*")
                items.forEach { p ->
                    val stockLabel = if (p.stock > 0) "Disponible" else "Bajo pedido"
                    appendLine("• *${p.name}* — ${formatMoney(p.effectivePrice, sym)} ($stockLabel)")
                    if (p.description.isNotBlank()) {
                        appendLine("  ${p.description}")
                    }
                }
                appendLine()
            }
            if (settings.businessPhone.isNotBlank()) {
                appendLine("📲 Pedidos al: ${settings.businessPhone}")
            }
            append(settings.invoiceFooter)
        }
        shareText(context, text, "Compartir catálogo")
    }

    fun shareMiniInvoiceAsPng(
        context: Context,
        orderWithDetails: OrderWithDetails,
        settings: BusinessSettings
    ) {
        val bitmap = drawMiniInvoiceBitmap(orderWithDetails, settings)
        val file = File(exportsDir(context), "factura_${orderWithDetails.order.orderNumber}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        shareFile(context, file, "image/png", "Compartir mini factura")
    }

    fun shareMiniInvoiceAsPdf(
        context: Context,
        orderWithDetails: OrderWithDetails,
        settings: BusinessSettings
    ) {
        val bitmap = drawMiniInvoiceBitmap(orderWithDetails, settings)
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
        val page = document.startPage(pageInfo)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        document.finishPage(page)

        val file = File(exportsDir(context), "factura_${orderWithDetails.order.orderNumber}.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        bitmap.recycle()
        shareFile(context, file, "application/pdf", "Compartir factura PDF")
    }

    fun shareCatalogPosterAsPng(
        context: Context,
        products: List<ProductEntity>,
        settings: BusinessSettings
    ) {
        val visibleProducts = products.filter { it.showInCatalog }.take(12)
        val width = 1080
        val cols = 2
        val rows = ((visibleProducts.size + 1) / cols).coerceAtLeast(1)
        val headerHeight = 250
        val cardHeight = 270
        val footerHeight = 130
        val height = headerHeight + rows * cardHeight + footerHeight

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#FAF8F5"))

        val accent = settings.invoiceAccentHex.toInt()
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRect(0f, 0f, width.toFloat(), headerHeight.toFloat(), headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(settings.businessName, 56f, 110f, titlePaint)
        canvas.drawText("CATÁLOGO DE PRODUCTOS", 56f, 158f, subPaint)
        if (settings.businessSlogan.isNotBlank()) {
            canvas.drawText(settings.businessSlogan.take(55), 56f, 204f, subPaint)
        }

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E0D8")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#191C1B")
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C6460")
            textSize = 24f
        }
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val pad = 40f
        val gap = 24f
        val cardW = (width - pad * 2 - gap) / 2f

        visibleProducts.forEachIndexed { index, product ->
            val col = index % 2
            val row = index / 2
            val left = pad + col * (cardW + gap)
            val top = headerHeight + 32f + row * cardHeight
            val rect = RectF(left, top, left + cardW, top + cardHeight - 24f)
            canvas.drawRoundRect(rect, 28f, 28f, cardBg)
            canvas.drawRoundRect(rect, 28f, 28f, cardStroke)

            canvas.drawText(product.category.uppercase().take(20), left + 28f, top + 52f, catPaint)
            canvas.drawText(product.name.take(22), left + 28f, top + 98f, namePaint)
            val desc = product.description.ifBlank { "Stock: ${product.stock}" }.take(30)
            canvas.drawText(desc, left + 28f, top + 140f, descPaint)
            canvas.drawText(
                formatMoney(product.effectivePrice, settings.currencySymbol),
                left + 28f,
                top + 206f,
                pricePaint
            )
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#535B58")
            textSize = 26f
        }
        val footerText = buildString {
            if (settings.businessPhone.isNotBlank()) append("Pedidos: ${settings.businessPhone}  •  ")
            append(settings.invoiceFooter)
        }
        canvas.drawText(footerText.take(65), 48f, (height - 48).toFloat(), footerPaint)

        val file = File(exportsDir(context), "catalogo_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        bitmap.recycle()
        shareFile(context, file, "image/png", "Compartir catálogo visual")
    }

    private fun drawMiniInvoiceBitmap(
        orderWithDetails: OrderWithDetails,
        settings: BusinessSettings
    ): Bitmap {
        val order = orderWithDetails.order
        val sym = settings.currencySymbol
        val accent = settings.invoiceAccentHex.toInt()

        val width = 1080
        val itemCount = orderWithDetails.items.size.coerceAtLeast(1)
        val paymentLines = if (settings.invoiceShowPayments) orderWithDetails.payments.size else 0
        val height = 980 + itemCount * 76 + paymentLines * 50

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#FAF8F5"))

        val margin = 52f
        val paperRect = RectF(margin, margin, width - margin, height - margin)
        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6E1D8")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(paperRect, 36f, 36f, paperPaint)
        canvas.drawRoundRect(paperRect, 36f, 36f, borderPaint)

        val headerRect = RectF(margin, margin, width - margin, margin + 230f)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(headerRect, 36f, 36f, accentPaint)
        canvas.drawRect(margin, margin + 180f, width - margin, margin + 230f, accentPaint)

        val businessTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 255, 255)
            textSize = 26f
        }
        val folioPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var textStartX = margin + 44f
        settings.businessLogoPath?.let { path ->
            runCatching {
                val logoBmp = BitmapFactory.decodeFile(path)
                if (logoBmp != null) {
                    val scaled = Bitmap.createScaledBitmap(logoBmp, 110, 110, true)
                    canvas.drawBitmap(scaled, textStartX, margin + 56f, null)
                    textStartX += 136f
                    scaled.recycle()
                    logoBmp.recycle()
                }
            }
        }

        canvas.drawText(settings.businessName.take(24), textStartX, margin + 104f, businessTitlePaint)
        if (settings.invoiceShowSlogan && settings.businessSlogan.isNotBlank()) {
            canvas.drawText(settings.businessSlogan.take(40), textStartX, margin + 148f, headerSubPaint)
        }
        if (settings.businessPhone.isNotBlank()) {
            canvas.drawText("Tel: ${settings.businessPhone}", textStartX, margin + 190f, headerSubPaint)
        }
        canvas.drawText(order.orderNumber, width - margin - 44f, margin + 104f, folioPaint)
        canvas.drawText(formatDate(order.createdAtMillis), width - margin - 44f, margin + 148f, Paint(headerSubPaint).apply {
            textAlign = Paint.Align.RIGHT
        })

        var y = margin + 290f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E7773")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#191C1B")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E3532")
            textSize = 27f
        }
        val rightBodyPaint = Paint(bodyBoldPaint).apply { textAlign = Paint.Align.RIGHT }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#ECE8E0")
            strokeWidth = 2f
        }

        canvas.drawText("CLIENTE", margin + 44f, y, labelPaint)
        canvas.drawText("ESTADO DE PAGO", width - margin - 44f, y, Paint(labelPaint).apply {
            textAlign = Paint.Align.RIGHT
        })
        y += 42f
        canvas.drawText(order.customerName, margin + 44f, y, bodyBoldPaint)

        val statusBadgeText = orderWithDetails.paymentStatus.label.uppercase()
        val statusColor = when (orderWithDetails.paymentStatus) {
            PaymentStatus.PAID -> Color.parseColor("#047857")
            PaymentStatus.PARTIAL -> Color.parseColor("#D97706")
            PaymentStatus.UNPAID -> Color.parseColor("#DC2626")
        }
        canvas.drawText(
            statusBadgeText,
            width - margin - 44f,
            y,
            Paint(bodyBoldPaint).apply {
                color = statusColor
                textAlign = Paint.Align.RIGHT
            }
        )
        y += 34f
        if (order.customerPhone.isNotBlank()) {
            canvas.drawText("Tel: ${order.customerPhone}", margin + 44f, y, bodyPaint)
            y += 32f
        }
        if (order.deliveryAddress.isNotBlank()) {
            canvas.drawText("Entrega: ${order.deliveryAddress.take(52)}", margin + 44f, y, bodyPaint)
            y += 34f
        }

        y += 20f
        canvas.drawLine(margin + 44f, y, width - margin - 44f, y, dividerPaint)
        y += 44f

        canvas.drawText("DETALLE DEL PEDIDO", margin + 44f, y, labelPaint)
        canvas.drawText("IMPORTE", width - margin - 44f, y, Paint(labelPaint).apply {
            textAlign = Paint.Align.RIGHT
        })
        y += 42f

        orderWithDetails.items.forEach { item ->
            val leftText = "${item.quantity}x ${item.productName.take(32)}"
            canvas.drawText(leftText, margin + 44f, y, bodyPaint)
            canvas.drawText(formatMoney(item.lineTotal, sym), width - margin - 44f, y, rightBodyPaint)
            y += 32f
            canvas.drawText(
                "   (${formatMoney(item.unitPrice, sym)} c/u)",
                margin + 44f,
                y,
                Paint(labelPaint).apply { textSize = 22f }
            )
            y += 42f
        }

        canvas.drawLine(margin + 44f, y, width - margin - 44f, y, dividerPaint)
        y += 46f

        if (order.discountAmount > 0.0) {
            canvas.drawText("Descuento", margin + 44f, y, bodyPaint)
            canvas.drawText("-${formatMoney(order.discountAmount, sym)}", width - margin - 44f, y, rightBodyPaint)
            y += 38f
        }
        if (order.shippingFee > 0.0) {
            canvas.drawText("Envío", margin + 44f, y, bodyPaint)
            canvas.drawText(formatMoney(order.shippingFee, sym), width - margin - 44f, y, rightBodyPaint)
            y += 38f
        }

        canvas.drawText("TOTAL", margin + 44f, y, Paint(bodyBoldPaint).apply { textSize = 34f })
        canvas.drawText(
            formatMoney(order.totalAmount, sym),
            width - margin - 44f,
            y,
            Paint(rightBodyPaint).apply {
                textSize = 38f
                color = accent
            }
        )
        y += 46f

        canvas.drawText("Total abonado", margin + 44f, y, bodyPaint)
        canvas.drawText(formatMoney(orderWithDetails.paidAmount, sym), width - margin - 44f, y, rightBodyPaint)
        y += 40f

        canvas.drawText("Saldo pendiente", margin + 44f, y, bodyBoldPaint)
        canvas.drawText(
            formatMoney(orderWithDetails.pendingBalance, sym),
            width - margin - 44f,
            y,
            Paint(rightBodyPaint).apply {
                color = if (orderWithDetails.pendingBalance > 0.01) Color.parseColor("#DC2626") else Color.parseColor("#047857")
            }
        )
        y += 44f

        if (settings.invoiceShowPayments && orderWithDetails.payments.isNotEmpty()) {
            canvas.drawLine(margin + 44f, y, width - margin - 44f, y, dividerPaint)
            y += 38f
            canvas.drawText("HISTORIAL DE ABONOS", margin + 44f, y, labelPaint)
            y += 36f
            orderWithDetails.payments.forEach { pay ->
                val method = PaymentMethod.fromId(pay.method).label
                canvas.drawText("${formatDate(pay.paidAt)} • $method", margin + 44f, y, bodyPaint)
                canvas.drawText(formatMoney(pay.amount, sym), width - margin - 44f, y, rightBodyPaint)
                y += 38f
            }
        }

        y += 20f
        if (settings.businessPaymentInfo.isNotBlank()) {
            canvas.drawText(settings.businessPaymentInfo.take(60), margin + 44f, y, Paint(labelPaint).apply { textSize = 23f })
            y += 38f
        }
        canvas.drawText(
            settings.invoiceFooter.take(56),
            width / 2f,
            height - margin - 36f,
            Paint(bodyBoldPaint).apply {
                color = accent
                textSize = 28f
                textAlign = Paint.Align.CENTER
            }
        )
        return bitmap
    }
}
