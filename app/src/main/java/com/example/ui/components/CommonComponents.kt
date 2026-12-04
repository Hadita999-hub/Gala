package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.DeliveryStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.model.ProductIcon
import com.example.data.preferences.AppBackgroundStyle
import com.example.data.preferences.BusinessSettings
import com.example.ui.theme.LocalStatusColors
import com.example.util.toImageVector
import java.io.File

@Composable
fun AppBackgroundLayer(
    settings: BusinessSettings,
    modifier: Modifier = Modifier
) {
    val baseColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val intensity = settings.backgroundOpacity.toFloat().coerceIn(0.05f, 0.9f)
    val photoFile = settings.backgroundPhotoPath?.let { File(it) }?.takeIf { it.exists() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        when (settings.backgroundStyle) {
            AppBackgroundStyle.SOLID -> Unit

            AppBackgroundStyle.SOFT_GRADIENT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    primary.copy(alpha = (intensity * 0.42f).coerceIn(0.04f, 0.45f)),
                                    baseColor,
                                    secondary.copy(alpha = (intensity * 0.34f).coerceIn(0.04f, 0.40f))
                                )
                            )
                        )
                )
            }

            AppBackgroundStyle.AURORA -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primary.copy(alpha = (intensity * 0.65f).coerceIn(0.06f, 0.55f)),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.12f, h * 0.14f),
                            radius = w * 0.85f
                        ),
                        radius = w * 0.85f,
                        center = Offset(w * 0.12f, h * 0.14f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondary.copy(alpha = (intensity * 0.55f).coerceIn(0.05f, 0.50f)),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.92f, h * 0.42f),
                            radius = w * 0.78f
                        ),
                        radius = w * 0.78f,
                        center = Offset(w * 0.92f, h * 0.42f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tertiary.copy(alpha = (intensity * 0.48f).coerceIn(0.05f, 0.45f)),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.28f, h * 0.88f),
                            radius = w * 0.75f
                        ),
                        radius = w * 0.75f,
                        center = Offset(w * 0.28f, h * 0.88f)
                    )
                }
            }

            AppBackgroundStyle.DOTS -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 34.dp.toPx()
                    val dotRadius = 2.2.dp.toPx()
                    val dotColor = primary.copy(alpha = (intensity * 0.50f).coerceIn(0.06f, 0.45f))
                    var y = step / 2f
                    var rowIdx = 0
                    while (y < size.height) {
                        var x = if (rowIdx % 2 == 0) step / 2f else step
                        while (x < size.width) {
                            drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
                            x += step
                        }
                        y += step
                        rowIdx++
                    }
                }
            }

            AppBackgroundStyle.SILK_LINES -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeColor1 = primary.copy(alpha = (intensity * 0.42f).coerceIn(0.06f, 0.40f))
                    val strokeColor2 = secondary.copy(alpha = (intensity * 0.36f).coerceIn(0.05f, 0.35f))
                    val w = size.width
                    val h = size.height
                    for (i in 0..5) {
                        val yBase = h * (0.12f + i * 0.16f)
                        val path = Path().apply {
                            moveTo(-40f, yBase)
                            cubicTo(
                                w * 0.30f, yBase - 90f,
                                w * 0.65f, yBase + 95f,
                                w + 40f, yBase - 25f
                            )
                        }
                        drawPath(
                            path = path,
                            color = if (i % 2 == 0) strokeColor1 else strokeColor2,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            AppBackgroundStyle.PHOTO -> {
                if (photoFile != null) {
                    AsyncImage(
                        model = photoFile,
                        contentDescription = "Fondo personalizado de la app",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Keep text/cards clearly legible over user photos:
                    // higher intensity = more visible photo (lower scrim alpha)
                    val scrimAlpha = (1f - intensity).coerceIn(0.22f, 0.92f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(baseColor.copy(alpha = scrimAlpha))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.18f),
                                        baseColor
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun BusinessBrandAvatar(
    settings: BusinessSettings,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val logoFile = settings.businessLogoPath?.let { File(it) }?.takeIf { it.exists() }
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        if (logoFile != null) {
            AsyncImage(
                model = logoFile,
                contentDescription = "Logo de ${settings.businessName}",
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = settings.businessIcon.toImageVector(),
                    contentDescription = "Ícono de ${settings.businessName}",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}

@Composable
fun ProductThumbnail(
    product: ProductEntity,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val imageFile = product.imagePath?.let { File(it) }?.takeIf { it.exists() }
    val customTint = product.accentColorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.size(size),
        shape = MaterialTheme.shapes.medium,
        color = customTint.copy(alpha = 0.14f)
    ) {
        if (imageFile != null) {
            AsyncImage(
                model = imageFile,
                contentDescription = "Imagen de ${product.name}",
                modifier = Modifier.size(size),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = ProductIcon.fromId(product.iconId).toImageVector(),
                    contentDescription = product.name,
                    tint = customTint,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
    }
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus, modifier: Modifier = Modifier) {
    val statusColors = LocalStatusColors.current
    val (bg, fg, icon) = when (status) {
        PaymentStatus.PAID -> Triple(
            statusColors.paidContainer,
            statusColors.onPaidContainer,
            Icons.Rounded.CheckCircle
        )
        PaymentStatus.PARTIAL -> Triple(
            statusColors.partialContainer,
            statusColors.onPartialContainer,
            Icons.Rounded.Schedule
        )
        PaymentStatus.UNPAID -> Triple(
            statusColors.unpaidContainer,
            statusColors.onUnpaidContainer,
            Icons.Rounded.ErrorOutline
        )
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DeliveryStatusBadge(status: DeliveryStatus, modifier: Modifier = Modifier) {
    val bg = when (status) {
        DeliveryStatus.DELIVERED -> MaterialTheme.colorScheme.primaryContainer
        DeliveryStatus.READY -> MaterialTheme.colorScheme.secondaryContainer
        DeliveryStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (status) {
        DeliveryStatus.DELIVERED -> MaterialTheme.colorScheme.onPrimaryContainer
        DeliveryStatus.READY -> MaterialTheme.colorScheme.onSecondaryContainer
        DeliveryStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    @DrawableRes drawableRes: Int,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = title,
            modifier = Modifier
                .size(180.dp)
                .clip(MaterialTheme.shapes.large),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.testTag("empty_state_action_button")
            ) {
                Text(actionLabel)
            }
        }
    }
}
