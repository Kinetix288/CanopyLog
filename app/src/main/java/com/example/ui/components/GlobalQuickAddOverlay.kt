package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAlert
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalCanopyColors

@Composable
fun GlobalQuickAddOverlay(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAddPlant: () -> Unit,
    onAddSpace: () -> Unit,
    onLogWaterFeed: () -> Unit,
    onLogEnvironment: () -> Unit,
    onLogPhotoCare: () -> Unit,
    onAddReminder: () -> Unit,
    onOpenLeafDoctor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary

    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fab_rotation"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Soft tap-to-dismiss backdrop scrim
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onExpandedChange(false) }
                    .testTag("quick_add_scrim")
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Compact floating Quick-Add Navigation Panel
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + scaleIn(
                    initialScale = 0.90f,
                    transformOrigin = TransformOrigin(1f, 1f),
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
                ) + slideInVertically { it / 6 },
                exit = fadeOut() + scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 1f)
                ) + slideOutVertically { it / 6 }
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(min = 256.dp, max = 292.dp)
                        .padding(bottom = 12.dp)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .testTag("quick_add_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Quick Add",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )

                        // Compact twin row for New Plant & New Space
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickAddTopPill(
                                icon = Icons.Outlined.Eco,
                                label = "New Plant",
                                accent = primary,
                                onClick = {
                                    onExpandedChange(false)
                                    onAddPlant()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_add_new_plant")
                            )
                            QuickAddTopPill(
                                icon = Icons.Outlined.HomeWork,
                                label = "New Space",
                                accent = colors.textPrimary,
                                onClick = {
                                    onExpandedChange(false)
                                    onAddSpace()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_add_new_space")
                            )
                        }

                        HorizontalDivider(
                            color = colors.border,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        QuickAddMenuRow(
                            icon = Icons.Outlined.WaterDrop,
                            iconTint = colors.hydro,
                            title = "Water / Feed",
                            subtitle = "Water volume, recipes, pH & EC",
                            onClick = {
                                onExpandedChange(false)
                                onLogWaterFeed()
                            },
                            testTag = "quick_add_water_feed"
                        )
                        QuickAddMenuRow(
                            icon = Icons.Outlined.Thermostat,
                            iconTint = primary,
                            title = "Log Environment",
                            subtitle = "Temp, RH%, VPD, PPFD & DLI",
                            onClick = {
                                onExpandedChange(false)
                                onLogEnvironment()
                            },
                            testTag = "quick_add_environment"
                        )
                        QuickAddMenuRow(
                            icon = Icons.Outlined.CameraAlt,
                            iconTint = colors.warning,
                            title = "Photo / Care Note",
                            subtitle = "Training, journal note, or photo",
                            onClick = {
                                onExpandedChange(false)
                                onLogPhotoCare()
                            },
                            testTag = "quick_add_photo_care"
                        )
                        QuickAddMenuRow(
                            icon = Icons.Outlined.AddAlert,
                            iconTint = colors.textPrimary,
                            title = "New Reminder",
                            subtitle = "Watering, feeding, or phase alert",
                            onClick = {
                                onExpandedChange(false)
                                onAddReminder()
                            },
                            testTag = "quick_add_reminder"
                        )

                        HorizontalDivider(
                            color = colors.border,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        QuickAddMenuRow(
                            icon = Icons.Outlined.MedicalServices,
                            iconTint = primary,
                            title = "AI Vision Doctor",
                            subtitle = "Leaf health & trichome harvest check",
                            onClick = {
                                onExpandedChange(false)
                                onOpenLeafDoctor()
                            },
                            testTag = "quick_add_leaf_doctor"
                        )
                    }
                }
            }

            // Global Floating "+" Button
            FloatingActionButton(
                onClick = { onExpandedChange(!expanded) },
                containerColor = if (expanded) colors.subtleSurface else primary,
                contentColor = if (expanded) colors.textPrimary else MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .size(56.dp)
                    .then(
                        if (expanded) Modifier.border(1.dp, colors.border, CircleShape) else Modifier
                    )
                    .testTag("global_quick_add_fab")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = if (expanded) "Close quick add menu" else "Open quick add menu",
                    modifier = Modifier.rotate(iconRotation)
                )
            }
        }
    }
}

@Composable
private fun QuickAddTopPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCanopyColors.current
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.subtleSurface)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun QuickAddMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalCanopyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}
