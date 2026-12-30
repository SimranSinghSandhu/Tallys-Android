package com.simran.tallys.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simran.tallys.data.RecurringPayment
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.theme.SmartIconMatcher
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.MoneyText
import com.simran.tallys.ui.components.NativeBackButton
import com.simran.tallys.ui.components.SwipeActionItem
import com.simran.tallys.ui.components.SwipeRevealRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

private val recDateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun RecurringPaymentsScreen(
    state: TallysUiState,
    showsBackButton: Boolean,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (RecurringPayment) -> Unit,
    onDelete: (String) -> Unit
) {
    val activeCount = state.recurringPayments.count { it.isActive && !it.isEnded }
    var openRowId by remember { mutableStateOf<String?>(null) }
    var deletingId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && openRowId != null) {
            openRowId = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Palette.Canvas)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Muted plum header matching iOS RecurringPaymentsView.swift
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Palette.Plum)
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showsBackButton) NativeBackButton(tint = Palette.LightInk, onClick = onBack) else Spacer(Modifier.size(34.dp))
                    MicroLabel(if (activeCount == 1) "1 ACTIVE" else "$activeCount ACTIVE", color = Palette.LightInkMuted)
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    MicroLabel("AUTO PAYMENTS", color = Palette.LightInkMuted)
                    Text("Loans & Bills", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = Palette.LightInk)
                }
            }

            if (state.recurringPayments.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.Repeat, null, tint = Palette.Plum.copy(alpha = 0.45f), modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(14.dp))
                    MicroLabel("NO RECURRING BILLS YET", color = Palette.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap + below to schedule a monthly loan or bill.", fontSize = 14.sp, color = Palette.InkMuted)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 86.dp)
                ) {
                    items(state.recurringPayments, key = { it.id }) { payment ->
                        val cat = payment.categoryId?.let { state.categoriesById[it] }
                        val cur = payment.effectiveCurrencyCode(state.categoriesById, state.defaultCurrency)
                        val isLive = payment.isActive && !payment.isEnded
                        val statusLabel = if (payment.isEnded) "ENDED" else if (payment.isActive) "ACTIVE" else "PAUSED"
                        val statusColor = if (payment.isEnded) Palette.InkMuted else if (payment.isActive) Palette.Plum else Palette.InkSecondary
                        val isDeleting = deletingId == payment.id

                        val rowBg by animateColorAsState(
                            targetValue = if (isDeleting) Palette.DeleteRed.copy(alpha = 0.22f) else Palette.Canvas,
                            animationSpec = tween(220),
                            label = "recRowBg"
                        )
                        val exitShift by animateDpAsState(
                            targetValue = if (isDeleting) (-38).dp else 0.dp,
                            animationSpec = tween(260),
                            label = "recExitShift"
                        )
                        val rowAlpha by animateFloatAsState(
                            targetValue = if (isDeleting) 0.14f else 1f,
                            animationSpec = tween(250),
                            label = "recRowAlpha"
                        )

                        SwipeRevealRow(
                            rowKey = payment.id,
                            actions = listOf(
                                SwipeActionItem(
                                    label = "DELETE",
                                    icon = Icons.Outlined.Delete,
                                    backgroundColor = Palette.DeleteRed,
                                    onClick = {
                                        openRowId = null
                                        if (deletingId == null) {
                                            scope.launch {
                                                // Return cell to closed state first, then play delete animation
                                                delay(210L)
                                                deletingId = payment.id
                                                delay(270L)
                                                onDelete(payment.id)
                                                deletingId = null
                                            }
                                        }
                                    }
                                )
                            ),
                            isOpen = openRowId == payment.id,
                            onOpenChange = { shouldOpen ->
                                openRowId = if (shouldOpen) payment.id else if (openRowId == payment.id) null else openRowId
                            },
                            onStartDrag = {
                                if (openRowId != null && openRowId != payment.id) openRowId = null
                            },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                                fadeOutSpec = tween(200)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(x = exitShift)
                                    .alpha(rowAlpha)
                                    .background(rowBg)
                                    .clickable {
                                        if (openRowId != null) {
                                            openRowId = null
                                        } else {
                                            onEdit(payment)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 22.dp, vertical = 16.dp)
                                        .alpha(if (isLive) 1f else 0.78f),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(40.dp)
                                            .background(if (isDeleting) Palette.DeleteRed else if (isLive) Palette.Plum.copy(alpha = 0.16f) else Palette.Ink.copy(alpha = 0.06f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            SmartIconMatcher.vectorFor(cat?.iconName ?: "repeat"),
                                            null,
                                            tint = if (isDeleting) Palette.LightInk else if (isLive) Palette.Plum else Palette.InkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                payment.displayTitle(state.categoriesById),
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isLive) Palette.Ink else Palette.InkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .border(0.75.dp, statusColor.copy(alpha = 0.35f))
                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                            ) {
                                                MicroLabel(statusLabel, color = statusColor, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }

                                        Text(
                                            "${payment.startLocalDate.format(recDateFmt)}  →  ${payment.endLocalDate.format(recDateFmt)}",
                                            fontSize = 12.sp,
                                            color = Palette.InkSecondary
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            MicroLabel("EVERY ${payment.ordinalBillingDay.uppercase()}", color = Palette.InkMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                            if (cat != null) {
                                                Text("·", color = Palette.InkMuted, fontSize = 10.sp)
                                                MicroLabel(cat.breadcrumb(state.categoriesById), color = Palette.InkMuted, fontSize = 9.sp)
                                            }
                                        }

                                        payment.nextOccurrenceDate?.let { next ->
                                            MicroLabel(
                                                "NEXT  ${next.format(recDateFmt).uppercase()}",
                                                color = Palette.Plum,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    MoneyText(
                                        amount = payment.amount,
                                        currencyCode = cur,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDeleting) Palette.DeleteRed else if (isLive) Palette.Ink else Palette.InkMuted,
                                        fractionAlpha = 0.36f
                                    )
                                }
                                Box(Modifier.fillMaxWidth().padding(start = 76.dp).height(0.75.dp).background(Palette.Hairline))
                            }
                        }
                    }
                }
            }
        }

        // Borderless bottom-right '+' button matching iOS
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 14.dp)
                .size(52.dp)
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Add, "Add recurring bill", tint = Palette.Ink, modifier = Modifier.size(32.dp))
        }
    }
}
