package com.stormspectrum.emulator.ui.emulator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.common.bouncingClickable
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
fun PauseMenuCustomizerDialog(
    availableOptions: List<PauseTileDefinition>,
    store: PauseMenuCustomizationStore,
    isExtendedEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onApplied: () -> Unit,
) {
    val colors = watermelon

    val initialOrder = remember(availableOptions) {
        val customOrder = store.getCustomOrder()
        val orderMap = customOrder.mapIndexed { index, name -> name to index }.toMap()
        if (customOrder.isNotEmpty()) {
            availableOptions.sortedWith { a, b ->
                val idxA = orderMap[a.key] ?: Int.MAX_VALUE
                val idxB = orderMap[b.key] ?: Int.MAX_VALUE
                if (idxA != idxB) idxA.compareTo(idxB)
                else availableOptions.indexOf(a).compareTo(availableOptions.indexOf(b))
            }
        } else {
            availableOptions.toList()
        }
    }

    var currentOptions by remember { mutableStateOf(initialOrder) }
    var hiddenItems by remember { mutableStateOf(store.getHiddenItems()) }
    var pinnedItems by remember { mutableStateOf(store.getIndividuallyPinned()) }
    var pendingReset by remember { mutableStateOf(false) }
    val doneFocusRequester = remember { FocusRequester() }

    fun persistAndNotify(
        nextOptions: List<PauseTileDefinition> = currentOptions,
        nextHidden: Set<String> = hiddenItems,
        nextPinned: Set<String> = pinnedItems,
        isReset: Boolean = false,
    ) {
        if (isReset && nextHidden.isEmpty() && nextPinned.isEmpty() && nextOptions == availableOptions) {
            store.resetToDefaults()
        } else {
            store.saveCustomOrder(nextOptions.map { it.key })
            store.saveHiddenItems(nextHidden)
            store.saveIndividuallyPinned(nextPinned)
        }
        onApplied()
    }

    LaunchedEffect(doneFocusRequester) {
        runCatching { doneFocusRequester.requestFocus() }
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.pause_customize),
        subtitle = stringResource(R.string.pause_customizer_subtitle),
        icon = Icons.Filled.Tune,
        maxWidth = 520.dp,
        maxHeightFraction = 0.85f,
        headerAction = {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cancel),
                    tint = colors.text2,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    ) {
        StormDialogImmersiveEffect()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(
                    items = currentOptions,
                    key = { _, item -> item.key },
                ) { index, option ->
                    val isProtected = store.isProtectedKey(option.key)
                    val isExtended = store.isExtendedKey(option.key)
                    val isVisible = store.isKeyVisible(option.key, isExtendedEnabled, hiddenItems, pinnedItems)

                    fun applyVisibilityToggle(checked: Boolean) {
                        if (isProtected) return
                        pendingReset = false
                        var nextHidden = hiddenItems
                        var nextPinned = pinnedItems
                        if (isExtended) {
                            if (checked) {
                                nextHidden = hiddenItems - option.key
                                if (!isExtendedEnabled) {
                                    nextPinned = pinnedItems + option.key
                                }
                            } else {
                                nextPinned = pinnedItems - option.key
                                if (isExtendedEnabled) {
                                    nextHidden = hiddenItems + option.key
                                }
                            }
                        } else {
                            nextHidden = if (checked) hiddenItems - option.key else hiddenItems + option.key
                        }
                        hiddenItems = nextHidden
                        pinnedItems = nextPinned
                        persistAndNotify(nextHidden = nextHidden, nextPinned = nextPinned)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .let { mod ->
                                if (!isProtected) mod.clickable { applyVisibilityToggle(!isVisible) } else mod
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Position index badge
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surface3),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${index + 1}",
                                color = colors.text2,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        // Option icon
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = if (isVisible) colors.green else colors.text3,
                            modifier = Modifier.size(18.dp),
                        )

                        Spacer(Modifier.width(10.dp))

                        // Option name and category badge
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(option.labelRes),
                                color = if (isVisible) colors.text else colors.text3,
                                fontFamily = Manrope,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isExtended) colors.surface3 else colors.greenDim)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = when {
                                            isProtected -> stringResource(R.string.pause_settings_protected)
                                            isExtended -> stringResource(R.string.pause_badge_extended)
                                            else -> stringResource(R.string.pause_badge_standard)
                                        },
                                        color = if (isProtected || !isExtended) colors.green else colors.text2,
                                        fontFamily = Manrope,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        // Reorder buttons (Move Up / Down)
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val list = currentOptions.toMutableList()
                                    val temp = list[index]
                                    list[index] = list[index - 1]
                                    list[index - 1] = temp
                                    currentOptions = list
                                    pendingReset = false
                                    persistAndNotify(nextOptions = list)
                                }
                            },
                            enabled = index > 0,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.pause_move_up),
                                tint = if (index > 0) colors.text else colors.text3.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                if (index < currentOptions.size - 1) {
                                    val list = currentOptions.toMutableList()
                                    val temp = list[index]
                                    list[index] = list[index + 1]
                                    list[index + 1] = temp
                                    currentOptions = list
                                    pendingReset = false
                                    persistAndNotify(nextOptions = list)
                                }
                            },
                            enabled = index < currentOptions.size - 1,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.pause_move_down),
                                tint = if (index < currentOptions.size - 1) colors.text else colors.text3.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Spacer(Modifier.width(6.dp))

                        // Visibility / Pinning switch
                        StormDsSwitch(
                            checked = isVisible,
                            enabled = !isProtected,
                            onCheckedChange = { checked -> applyVisibilityToggle(checked) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Footer action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .bouncingClickable {
                            pendingReset = true
                            val resetOrder = availableOptions.toList()
                            currentOptions = resetOrder
                            hiddenItems = emptySet()
                            pinnedItems = emptySet()
                            persistAndNotify(
                                nextOptions = resetOrder,
                                nextHidden = emptySet(),
                                nextPinned = emptySet(),
                                isReset = true,
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = null,
                            tint = colors.text2,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.pause_reset_defaults),
                            color = colors.text,
                            fontFamily = Manrope,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .focusRequester(doneFocusRequester)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.green)
                        .bouncingClickable {
                            if (pendingReset && hiddenItems.isEmpty() && pinnedItems.isEmpty() && currentOptions == availableOptions) {
                                store.resetToDefaults()
                            } else {
                                store.saveCustomOrder(currentOptions.map { it.key })
                                store.saveHiddenItems(hiddenItems)
                                store.saveIndividuallyPinned(pinnedItems)
                            }
                            onApplied()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.pause_done),
                        color = colors.onAccent,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
