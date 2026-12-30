package com.simran.tallys.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.simran.tallys.data.Expense
import com.simran.tallys.data.ExpenseCategory
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.theme.SmartIconMatcher
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.MoneyText
import com.simran.tallys.ui.components.NativeCloseButton

@Composable
fun MoveExpenseSheet(
    expense: Expense,
    state: TallysUiState,
    onDismiss: () -> Unit,
    onMove: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(modifier = Modifier.fillMaxSize().background(Palette.Canvas)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NativeCloseButton(tint = Palette.Ink, onClick = onDismiss)
                MicroLabel("MOVE ENTRY", color = Palette.Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.size(36.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Palette.Butter)
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        expense.displayTitle(state.categoriesById),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Palette.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MicroLabel(
                        "CURRENTLY IN ${expense.categoryId?.let { state.categoriesById[it]?.breadcrumb(state.categoriesById) } ?: "NONE"}",
                        color = Palette.Ink.copy(alpha = 0.6f)
                    )
                }
                MoneyText(
                    amount = expense.amount,
                    currencyCode = expense.effectiveCurrencyCode(state.categoriesById, state.defaultCurrency),
                    fontSize = 20.sp,
                    color = Palette.Ink,
                    fractionAlpha = 0.42f
                )
            }

            LazyColumn(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                state.topLevelCategories.forEach { parent ->
                    item(key = parent.id) {
                        MoveRow(parent, false, expense.categoryId == parent.id, state, onMove)
                    }
                    state.subcategoriesByUsage(parent.id).forEach { sub ->
                        item(key = sub.id) {
                            MoveRow(sub, true, expense.categoryId == sub.id, state, onMove)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveRow(
    target: ExpenseCategory,
    isSub: Boolean,
    isCurrent: Boolean,
    state: TallysUiState,
    onMove: (String) -> Unit
) {
    val targetCur = target.effectiveCurrencyCode(state.categoriesById, state.defaultCurrency)
    val showCur = targetCur != state.defaultCurrency || target.currencyCode != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isCurrent) Palette.Butter.copy(alpha = 0.38f) else Palette.Canvas)
            .clickable { onMove(target.id) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = if (isSub) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSub) {
                Box(Modifier.padding(start = 18.dp).size(width = 14.dp, height = 1.dp).background(Palette.Hairline))
            }
            Box(
                modifier = Modifier.size(if (isSub) 28.dp else 34.dp).background(target.color),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    SmartIconMatcher.vectorFor(target.iconName),
                    null,
                    tint = if (target.prefersLightInk) Palette.LightInk else Palette.Ink,
                    modifier = Modifier.size(if (isSub) 14.dp else 16.dp)
                )
            }
            Text(
                target.name,
                fontSize = if (isSub) 15.sp else 16.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                color = Palette.Ink,
                modifier = Modifier.weight(1f)
            )
            if (showCur) {
                Box(Modifier.border(0.75.dp, Palette.Hairline).padding(horizontal = 5.dp, vertical = 2.dp)) {
                    MicroLabel(targetCur, color = Palette.InkSecondary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (isCurrent) Icon(Icons.Outlined.Check, null, tint = Palette.Ink, modifier = Modifier.size(16.dp))
            else Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = Palette.InkMuted, modifier = Modifier.size(14.dp))
        }
        Box(Modifier.fillMaxWidth().padding(start = if (isSub) 78.dp else 68.dp).height(0.75.dp).background(Palette.Hairline))
    }
}
