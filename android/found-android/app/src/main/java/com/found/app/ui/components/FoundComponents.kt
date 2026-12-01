package com.found.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.found.app.domain.model.*
import com.found.app.ui.theme.LocalFoundColors

@Composable
fun FoundCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalFoundColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 1f),
        label = "cardScale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = RoundedCornerShape(22.dp),
        color = containerColor ?: colors.surface,
        border = BorderStroke(1.dp, borderColor ?: colors.border)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    tint: Color,
    background: Color,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}

/**
 * Tactile architectural diagram showing Left earbud, Right earbud, and Charging Case
 * independently, tinted honestly by each object's risk and custody state.
 */
@Composable
fun ThreeObjectCustodyDiagram(
    left: ObjectCustody,
    right: ObjectCustody,
    casePart: ObjectCustody,
    modifier: Modifier = Modifier
) {
    val colors = LocalFoundColors.current

    fun colorFor(part: ObjectCustody): Color = when {
        part.risk == RiskLevel.LOST -> colors.lost
        part.risk == RiskLevel.AT_RISK -> colors.signal
        part.risk == RiskLevel.PAUSED -> colors.muted
        part.state == CustodyState.UNKNOWN -> colors.muted
        part.state == CustodyState.IN_USE || part.state == CustodyState.STORED || part.state == CustodyState.NEARBY -> colors.safe
        else -> colors.ink.copy(alpha = 0.7f)
    }

    val leftTint by animateColorAsState(colorFor(left), label = "leftTint")
    val rightTint by animateColorAsState(colorFor(right), label = "rightTint")
    val caseTint by animateColorAsState(colorFor(casePart), label = "caseTint")

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(112.dp)
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Charging Case silhouette in center
        val caseW = 92f
        val caseH = 66f
        val caseLeft = cx - caseW / 2f
        val caseTop = h - caseH - 12f
        drawRoundRect(
            color = caseTint.copy(alpha = 0.14f),
            topLeft = Offset(caseLeft, caseTop),
            size = Size(caseW, caseH),
            cornerRadius = CornerRadius(24f, 24f)
        )
        drawRoundRect(
            color = caseTint,
            topLeft = Offset(caseLeft, caseTop),
            size = Size(caseW, caseH),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = 3.2f)
        )
        // Lid line
        drawLine(
            color = caseTint.copy(alpha = 0.55f),
            start = Offset(caseLeft + 8f, caseTop + 22f),
            end = Offset(caseLeft + caseW - 8f, caseTop + 22f),
            strokeWidth = 2.2f
        )

        // Left earbud
        val leftX = cx - 98f
        val leftY = if (left.state == CustodyState.STORED) caseTop + 10f else 34f
        drawCircle(
            color = leftTint.copy(alpha = 0.18f),
            radius = 22f,
            center = Offset(leftX, leftY)
        )
        drawCircle(
            color = leftTint,
            radius = 12f,
            center = Offset(leftX, leftY)
        )
        drawRoundRect(
            color = leftTint,
            topLeft = Offset(leftX - 3.5f, leftY + 8f),
            size = Size(7f, 22f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Right earbud
        val rightX = cx + 98f
        val rightY = if (right.state == CustodyState.STORED) caseTop + 10f else 34f
        drawCircle(
            color = rightTint.copy(alpha = 0.18f),
            radius = 22f,
            center = Offset(rightX, rightY)
        )
        drawCircle(
            color = rightTint,
            radius = 12f,
            center = Offset(rightX, rightY)
        )
        drawRoundRect(
            color = rightTint,
            topLeft = Offset(rightX - 3.5f, rightY + 8f),
            size = Size(7f, 22f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProtectionHealthSheet(
    health: ProtectionHealth,
    onDismiss: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val colors = LocalFoundColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        contentColor = colors.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Protection Health",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )
            Text(
                text = health.status.headline,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted
            )

            health.summaryItems.forEach { (label, ok) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.elevated)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (ok) colors.safe else colors.signal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.ink
                        )
                    }
                    Text(
                        text = if (ok) "OK" else "Check",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ok) colors.safe else colors.signal
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!health.bluetoothEnabled) {
                    Button(
                        onClick = onOpenBluetoothSettings,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.signal)
                    ) {
                        Text("Turn Bluetooth on")
                    }
                }
                if (!health.backgroundUnrestricted) {
                    OutlinedButton(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Allow background")
                    }
                }
            }
        }
    }
}
