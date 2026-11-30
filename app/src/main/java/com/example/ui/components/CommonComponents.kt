package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.GrowthPhase
import com.example.data.model.PlantPhotoEntity
import com.example.data.model.RangeStatus
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralError
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCanopyColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalCanopyColors.current.cardSurface,
    borderColor: Color = LocalCanopyColors.current.border,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else modifier

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Ultra-minimalist metric pill: clean neutral container with a subtle colored dot
 * shown ONLY when the reading is out of optimal range.
 */
@Composable
fun MinimalMetricPill(
    label: String,
    value: String,
    alertStatus: RangeStatus = RangeStatus.UNKNOWN,
    modifier: Modifier = Modifier
) {
    val colors = LocalCanopyColors.current
    val isOutOfRange = alertStatus == RangeStatus.LOW || alertStatus == RangeStatus.HIGH
    val dotColor = when (alertStatus) {
        RangeStatus.LOW -> colors.hydro
        RangeStatus.HIGH -> colors.alert
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.subtleSurface)
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isOutOfRange) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RangeStatus.toColor(): Color {
    val colors = LocalCanopyColors.current
    return when (this) {
        RangeStatus.OPTIMAL -> MaterialTheme.colorScheme.primary
        RangeStatus.LOW -> colors.hydro
        RangeStatus.HIGH -> colors.alert
        RangeStatus.UNKNOWN -> colors.textMuted
    }
}

fun GrowthPhase.accentColor(): Color = when (this) {
    GrowthPhase.GERMINATION, GrowthPhase.SEEDLING -> HydroCyan
    GrowthPhase.VEGETATIVE -> Color(0xFF6EE7B7)
    GrowthPhase.PRE_FLOWER, GrowthPhase.FLOWERING -> AmberWarm
    GrowthPhase.FLUSHING -> Color(0xFFA78BFA)
    GrowthPhase.DRYING, GrowthPhase.CURING -> Color(0xFFF472B6)
}

@Composable
fun PhaseProgressStepper(
    currentPhase: GrowthPhase,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val phases = GrowthPhase.entries
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            phases.forEach { phase ->
                val isReached = phase.stepIndex <= currentPhase.stepIndex
                val isCurrent = phase == currentPhase
                val barColor = when {
                    isCurrent -> primary
                    isReached -> primary.copy(alpha = 0.45f)
                    else -> colors.border
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 3.dp else 4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(barColor)
                )
            }
        }
        if (!compact) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = currentPhase.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${currentPhase.stepIndex + 1} / ${phases.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }
    }
}

@Composable
fun MetricChip(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    showAlertDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalCanopyColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.subtleSurface)
            .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showAlertDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.titleSmall,
            color = if (showAlertDot) accent else colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    ObsidianCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}

/**
 * Interactive Before/After Split-Screen Photo Comparison Slider.
 */
@Composable
fun BeforeAfterPhotoSlider(
    beforePhoto: PlantPhotoEntity,
    afterPhoto: PlantPhotoEntity,
    modifier: Modifier = Modifier
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    var sliderFraction by remember(beforePhoto.id, afterPhoto.id) { mutableFloatStateOf(0.5f) }
    val dayDelta = abs(afterPhoto.ageDaysAtCapture - beforePhoto.ageDaysAtCapture)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Day ${beforePhoto.ageDaysAtCapture} (${beforePhoto.phaseAtCapture.shortLabel}) → Day ${afterPhoto.ageDaysAtCapture} (${afterPhoto.phaseAtCapture.shortLabel})",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary
            )
            StatusPill(
                text = "+${dayDelta}d delta",
                color = primary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                        sliderFraction = (sliderFraction + dragAmount / widthPx).coerceIn(0.05f, 0.95f)
                    }
                }
                .testTag("photo_comparison_slider")
        ) {
            val totalWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val dividerX = (totalWidthPx * sliderFraction).roundToInt()

            // After photo (full background layer)
            AsyncImage(
                model = File(afterPhoto.filePath),
                contentDescription = "After photo Day ${afterPhoto.ageDaysAtCapture}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Before photo clipped horizontally by sliderFraction
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(sliderFraction)
                    .clipToBounds()
            ) {
                AsyncImage(
                    model = File(beforePhoto.filePath),
                    contentDescription = "Before photo Day ${beforePhoto.ageDaysAtCapture}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(this@BoxWithConstraints.maxWidth)
                        .fillMaxHeight()
                )
            }

            // Crisp vertical divider line
            Box(
                modifier = Modifier
                    .offset { IntOffset(dividerX - 1, 0) }
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.9f))
            )

            // Draggable circular handle
            Box(
                modifier = Modifier
                    .offset { IntOffset(dividerX - 18.dp.roundToPx(), (260.dp.roundToPx() / 2) - 18.dp.roundToPx()) }
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xDD101412))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CompareArrows,
                    contentDescription = "Drag to compare photos",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Corner badges
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xAA0B0E0D),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "D${beforePhoto.ageDaysAtCapture} · ${beforePhoto.phaseAtCapture.shortLabel}",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xAA0B0E0D),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "D${afterPhoto.ageDaysAtCapture} · ${afterPhoto.phaseAtCapture.shortLabel}",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

fun formatShortDate(millis: Long): String {
    val fmt = SimpleDateFormat("MMM d", Locale.US)
    return fmt.format(Date(millis))
}

fun formatDateTime(millis: Long): String {
    val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)
    return fmt.format(Date(millis))
}

fun formatRelativeDays(millis: Long, now: Long = System.currentTimeMillis()): String {
    val diffHours = (now - millis) / 3_600_000L
    return when {
        diffHours < 1 -> "Just now"
        diffHours < 24 -> "${diffHours}h ago"
        else -> "${diffHours / 24}d ago"
    }
}
