package com.simran.tallys.ui.screens

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simran.tallys.data.ExpenseCategory
import com.simran.tallys.data.TallysUiState
import com.simran.tallys.theme.Palette
import com.simran.tallys.theme.SmartIconMatcher
import com.simran.tallys.ui.components.MicroLabel
import com.simran.tallys.ui.components.NativeBackButton
import com.simran.tallys.ui.components.SwipeActionItem
import com.simran.tallys.ui.components.SwipeRevealRow

@Composable
fun CategoriesSettingsScreen(
    state: TallysUiState,
    showsBackButton: Boolean,
    onBack: () -> Unit,
    onAddCategory: () -> Unit,
    onManageCategory: (ExpenseCategory) -> Unit,
    onDeleteCategory: (ExpenseCategory) -> Unit
) {
    var openRowId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && openRowId != null) {
            openRowId = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Palette.Canvas)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Palette.SlateDeep)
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
                MicroLabel("${state.topLevelCategories.size} TOTAL", color = Palette.LightInkMuted)
            }
            Text("Categories", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = Palette.LightInk)
        }

        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            item(key = "new_cat") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Palette.CanvasElevated.copy(alpha = 0.6f))
                        .clickable {
                            openRowId = null
                            onAddCategory()
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(Modifier.size(38.dp).background(Palette.Butter), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, null, tint = Palette.Ink, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("New Category", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
                            Text("Create a category or subcategory", fontSize = 12.sp, color = Palette.InkMuted)
                        }
                        Icon(Icons.Outlined.ChevronRight, null, tint = Palette.InkMuted, modifier = Modifier.size(18.dp))
                    }
                    Box(Modifier.fillMaxWidth().height(0.75.dp).background(Palette.Hairline))
                }
            }

            items(state.topLevelCategories, key = { it.id }) { cat ->
                val subs = state.subcategoryCount(cat)
                val entries = state.recursiveExpenseCount(cat)
                SwipeRevealRow(
                    rowKey = cat.id,
                    actions = listOf(
                        SwipeActionItem(
                            label = "DELETE",
                            icon = Icons.Outlined.Delete,
                            backgroundColor = Palette.DeleteRed,
                            onClick = { onDeleteCategory(cat) }
                        )
                    ),
                    isOpen = openRowId == cat.id,
                    onOpenChange = { shouldOpen ->
                        openRowId = if (shouldOpen) cat.id else if (openRowId == cat.id) null else openRowId
                    },
                    onStartDrag = {
                        if (openRowId != null && openRowId != cat.id) openRowId = null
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
                            .background(Palette.Canvas)
                            .clickable {
                                if (openRowId != null) {
                                    openRowId = null
                                } else {
                                    onManageCategory(cat)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(Modifier.size(38.dp).background(cat.color), contentAlignment = Alignment.Center) {
                                Icon(
                                    SmartIconMatcher.vectorFor(cat.iconName),
                                    null,
                                    tint = if (cat.prefersLightInk) Palette.LightInk else Palette.Ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(cat.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Palette.Ink)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (cat.currencyCode != null && cat.currencyCode != state.defaultCurrency) {
                                        MicroLabel(cat.currencyCode, color = Palette.InkSecondary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (subs > 0) MicroLabel(if (subs == 1) "1 SUB" else "$subs SUBS", color = Palette.InkMuted, fontSize = 9.sp)
                                    if (entries > 0) MicroLabel(if (entries == 1) "1 ENTRY" else "$entries ENTRIES", color = Palette.InkMuted, fontSize = 9.sp)
                                    if (subs == 0 && entries == 0 && (cat.currencyCode == null || cat.currencyCode == state.defaultCurrency)) {
                                        MicroLabel("TAP TO MANAGE", color = Palette.InkMuted.copy(alpha = 0.8f), fontSize = 9.sp)
                                    }
                                }
                            }
                            Icon(Icons.Outlined.ChevronRight, null, tint = Palette.InkMuted, modifier = Modifier.size(18.dp))
                        }
                        Box(Modifier.fillMaxWidth().padding(start = 74.dp).height(0.75.dp).background(Palette.Hairline))
                    }
                }
            }
        }
    }
}
