package com.simran.tallys.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simran.tallys.data.DeletedExpenseSnapshot
import com.simran.tallys.theme.Palette
import com.simran.tallys.util.MoneyFormat
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Signature split-opacity tabular money numeral matching iOS MoneyText.swift. */
@Composable
fun MoneyText(
    amount: Double,
    currencyCode: String,
    fontSize: TextUnit,
    color: Color = Palette.Ink,
    fontWeight: FontWeight = FontWeight.Medium,
    fractionAlpha: Float = 0.36f,
    modifier: Modifier = Modifier
) {
    val parts = remember(amount, currencyCode) { MoneyFormat.splitParts(amount, currencyCode) }
    val numStyle = remember { TextStyle(fontFeatureSettings = "tnum") }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = parts.prefix + parts.whole,
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = color,
            fontFamily = FontFamily.SansSerif,
            style = numStyle,
            maxLines = 1,
            softWrap = false
        )
        if (parts.fraction.isNotEmpty()) {
            Text(
                text = parts.fraction,
                fontSize = fontSize,
                fontWeight = fontWeight,
                color = color.copy(alpha = fractionAlpha),
                fontFamily = FontFamily.SansSerif,
                style = numStyle,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** 3x3 dot matrix menu icon matching top-right Settings icon on iOS. */
@Composable
fun DotGridIcon(
    color: Color = Palette.Ink,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val dotR = 1.5.dp.toPx()
        val step = (size.width - dotR * 2) / 2f
        for (row in 0..2) {
            for (col in 0..2) {
                drawCircle(
                    color = color,
                    radius = dotR,
                    center = Offset(dotR + col * step, dotR + row * step)
                )
            }
        }
    }
}

/** Subtle circular diagonal arrow badge (`↗`). */
@Composable
fun CircleArrowBadge(
    color: Color = Palette.LightInk,
    size: Dp = 36.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(0.75.dp, color.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.NorthEast,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size * 0.42f)
        )
    }
}

/** Iconic thin geometric plus mark used inside the butter-yellow Quick Add band. */
@Composable
fun HairlinePlusMark(
    size: Dp = 46.dp,
    thickness: Dp = 1.5.dp,
    color: Color = Palette.Ink
) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(width = size, height = thickness).background(color))
        Box(modifier = Modifier.size(width = thickness, height = size).background(color))
    }
}

/** Vertical hairline tick accent inside the terracotta Today band. */
@Composable
fun MiniTickStripe(
    count: Int = 14,
    color: Color = Palette.LightInk.copy(alpha = 0.42f),
    height: Dp = 36.dp
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(count) {
            Box(modifier = Modifier.size(width = 1.dp, height = height).background(color))
        }
    }
}

/** Clean borderless native back chevron matching iOS NativeBackIcon. */
@Composable
fun NativeBackButton(
    tint: Color = Palette.LightInk,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            contentDescription = "Back",
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
    }
}

/** Soft filled native circular dismiss icon matching iOS NativeCloseIcon. */
@Composable
fun NativeCloseButton(
    tint: Color = Palette.Ink,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.11f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Close",
                tint = tint.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** Subtle 5-second undo bar appearing calmly at the bottom after deleting an entry. */
@Composable
fun UndoToast(
    snapshot: DeletedExpenseSnapshot,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .background(Palette.SlateDeep.copy(alpha = 0.94f))
            .border(0.75.dp, Palette.LightInk.copy(alpha = 0.12f), RectangleShape)
            .padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Deleted \"${snapshot.displayLabel}\"",
            fontSize = 13.sp,
            color = Palette.LightInk.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "UNDO",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.9.sp,
            color = Palette.Butter,
            modifier = Modifier
                .clickable(onClick = onUndo)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun MicroLabel(
    text: String,
    color: Color = Palette.InkSecondary,
    fontSize: TextUnit = 10.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    letterSpacing: TextUnit = 1.1.sp,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

data class SwipeActionItem(
    val label: String,
    val icon: ImageVector,
    val backgroundColor: Color,
    val contentColor: Color = Palette.LightInk,
    val onClick: () -> Unit
)

/**
 * Reusable smooth swipe-left-to-reveal action row used across all Tallys lists:
 * - Zero accidental deletes/moves during vertical scrolling.
 * - Gentle rubber-band overscroll & spring snap into revealed buttons.
 * - Only acts when the user explicitly taps a revealed button.
 */
@Composable
fun SwipeRevealRow(
    rowKey: Any,
    actions: List<SwipeActionItem>,
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onStartDrag: () -> Unit = {},
    actionWidth: Dp = 76.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val maxRevealPx = with(density) { (actionWidth * actions.size).toPx() }
    val offsetX = remember(rowKey) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isOpen, maxRevealPx) {
        val target = if (isOpen) -maxRevealPx else 0f
        if (offsetX.value != target) {
            offsetX.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
            )
        }
    }

    val draggableState = rememberDraggableState { delta ->
        scope.launch {
            val proposed = offsetX.value + delta
            val clamped = when {
                proposed > 0f -> proposed * 0.12f
                proposed < -maxRevealPx -> -maxRevealPx + (proposed + maxRevealPx) * 0.22f
                else -> proposed
            }
            offsetX.snapTo(clamped)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clipToBounds()
    ) {
        if (offsetX.value < -1f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
            ) {
                actions.forEach { action ->
                    Column(
                        modifier = Modifier
                            .width(actionWidth)
                            .fillMaxHeight()
                            .background(action.backgroundColor)
                            .clickable {
                                onOpenChange(false)
                                action.onClick()
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.label,
                            tint = action.contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        MicroLabel(
                            action.label,
                            color = action.contentColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = draggableState,
                    onDragStarted = { onStartDrag() },
                    onDragStopped = { velocity ->
                        val shouldOpen = offsetX.value < -maxRevealPx * 0.42f || velocity < -600f
                        onOpenChange(shouldOpen)
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = if (shouldOpen) -maxRevealPx else 0f,
                                initialVelocity = velocity,
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
                            )
                        }
                    }
                )
        ) {
            content()
        }
    }
}
