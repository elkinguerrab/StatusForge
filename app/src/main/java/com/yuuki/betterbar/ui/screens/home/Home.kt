package com.yuuki.betterbar.ui.screens.home

import android.app.LocaleManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.LocaleList
import android.widget.Toast
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuuki.betterbar.R
import com.yuuki.betterbar.ui.dialog.BlurDialog
import com.yuuki.betterbar.ui.dialog.DialogState
import com.yuuki.betterbar.ui.theme.backgroundColor
import com.yuuki.betterbar.utils.putBoolean
import com.yuuki.betterbar.utils.putInt
import com.yuuki.betterbar.utils.rememberSharedPreferences

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MainContent(
    isActive: Boolean,
    xp_color: Color,
    refreshSystemui: () -> Unit = {},
    rebootDevice: () -> Unit = {},
    onConfirmClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = rememberSharedPreferences()
    var resetVersion by remember { mutableStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = backgroundColor,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "STATUSFORGE",
                            fontWeight = FontWeight.Bold
                        )
                        StatusBadge(isActive = isActive)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
            )
        },
        floatingActionButton = {
            var showDialog by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .size(80.dp, 56.dp)
                    .shadow(elevation = 8.dp, shape = RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(color = MaterialTheme.colorScheme.primary)
                    .combinedClickable(
                        onClick = { showDialog = true },
                        onLongClick = refreshSystemui
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Restart",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            if (showDialog) {
                BlurDialog(
                    onDismissRequest = { showDialog = false },
                    dialogState = DialogState(
                        title = stringResource(R.string.reboot_title),
                        content = stringResource(R.string.reboot_content),
                        onConfirmClick = refreshSystemui,
                        onRebootDeviceClick = rebootDevice
                    )
                )
            }
        },
        content = { innerPadding ->
            val statusBarItems = listOf(
                SettingItem("hide_statusbar", stringResource(R.string.opt_hide_statusbar)),
                SettingItem("hide_clock", stringResource(R.string.opt_hide_clock)),
                SettingItem("hide_battery", stringResource(R.string.opt_hide_battery)),
                SettingItem("hide_app_icon", stringResource(R.string.opt_hide_app_icon)),
                SettingItem("colored_notif_icons", stringResource(R.string.opt_colored_notif_icons)),
                SettingItem("status_lock", stringResource(R.string.opt_status_lock))
            )
            val systemIconItems = listOf(
                SettingItem("hide_privacy_dot", stringResource(R.string.opt_hide_privacy_dot)),
                SettingItem("hide_wifi", stringResource(R.string.opt_hide_wifi)),
                SettingItem("hide_mobile", stringResource(R.string.opt_hide_mobile)),
                SettingItem("hide_icon_volte", stringResource(R.string.opt_hide_volte)),
                SettingItem("hide_icon_vowifi", stringResource(R.string.opt_hide_vowifi)),
                SettingItem("hide_icon_hotspot", stringResource(R.string.opt_hide_hotspot)),
                SettingItem("hide_icon_vibrate", stringResource(R.string.opt_hide_vibrate)),
                SettingItem("hide_icon_bluetooth", stringResource(R.string.opt_hide_bluetooth)),
                SettingItem("hide_icon_vpn", stringResource(R.string.opt_hide_vpn)),
                SettingItem("hide_icon_airplane", stringResource(R.string.opt_hide_airplane)),
                SettingItem("hide_icon_alarm_clock", stringResource(R.string.opt_hide_alarm)),
                SettingItem("hide_icon_volume", stringResource(R.string.opt_hide_volume)),
                SettingItem("hide_icon_mute", stringResource(R.string.opt_hide_mute)),
                SettingItem("hide_icon_data_saver", stringResource(R.string.opt_hide_data_saver)),
                SettingItem("hide_icon_rotate", stringResource(R.string.opt_hide_rotate))
            )
            val qsNotifItems = listOf(
                SettingItem("hide_carrier", stringResource(R.string.opt_hide_carrier)),
                SettingItem("hide_qs_date", stringResource(R.string.opt_hide_qs_date)),
                SettingItem("hide_qs_clock", stringResource(R.string.opt_hide_qs_clock)),
                SettingItem("hide_silent_label", stringResource(R.string.opt_hide_silent_label)),
                SettingItem("hide_sys_usb", stringResource(R.string.opt_hide_sys_usb)),
                SettingItem("hide_sys_vector", stringResource(R.string.opt_hide_sys_vector)),
                SettingItem("hide_sys_battery_full", stringResource(R.string.opt_hide_sys_battery_full)),
                SettingItem("hide_sys_updates", stringResource(R.string.opt_hide_sys_updates))
            )
            val clockItems = listOf(
                SettingItem("clock_right", stringResource(R.string.opt_clock_right)),
                SettingItem("bold_time", stringResource(R.string.opt_bold_time)),
                SettingItem("show_date", stringResource(R.string.opt_show_date)),
                SettingItem("show_am_pm", stringResource(R.string.opt_show_am_pm))
            )

            LazyColumn(
                modifier = Modifier.padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    CollapsibleCard(title = stringResource(R.string.cat_statusbar)) {
                        statusBarItems.forEach { setting ->
                            SettingRow(
                                key = setting.key,
                                displayText = setting.displayText,
                                prefs = prefs,
                                resetVersion = resetVersion
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        CollapsibleSubSection(title = stringResource(R.string.sub_spaces)) {
                            StatusBarTuningContent(prefs = prefs, resetVersion = resetVersion)
                        }
                    }
                }
                item {
                    CollapsibleCard(title = stringResource(R.string.cat_clock)) {
                        clockItems.forEach { setting ->
                            SettingRow(
                                key = setting.key,
                                displayText = setting.displayText,
                                prefs = prefs,
                                resetVersion = resetVersion
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))
                        ClockSizeContent(prefs = prefs, resetVersion = resetVersion)
                    }
                }
                item {
                    CollapsibleCard(title = stringResource(R.string.cat_battery)) {
                        BatteryStyleContent(prefs = prefs, resetVersion = resetVersion)
                        Spacer(modifier = Modifier.height(6.dp))
                        Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))
                        ChargingSymbolContent(prefs = prefs, resetVersion = resetVersion)
                        Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))
                        SettingRow(
                            key = "hide_battery_percent_sign",
                            displayText = stringResource(R.string.opt_hide_battery_percent_sign),
                            prefs = prefs,
                            resetVersion = resetVersion
                        )
                        Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))
                        BatterySizeContent(prefs = prefs, resetVersion = resetVersion)
                    }
                }
                item {
                    CollapsibleCard(title = stringResource(R.string.cat_system_icons)) {
                        systemIconItems.forEach { setting ->
                            SettingRow(
                                key = setting.key,
                                displayText = setting.displayText,
                                prefs = prefs,
                                resetVersion = resetVersion
                            )
                        }
                    }
                }
                item {
                    CollapsibleCard(title = stringResource(R.string.cat_dynamic_island)) {
                        DynamicIslandContent(prefs = prefs, resetVersion = resetVersion)
                    }
                }
                item {
                    CollapsibleCard(title = stringResource(R.string.cat_qs_notifs)) {
                        qsNotifItems.forEach { setting ->
                            SettingRow(
                                key = setting.key,
                                displayText = setting.displayText,
                                prefs = prefs,
                                resetVersion = resetVersion
                            )
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        LanguageContent()
                    }
                }
                item {
                    ResetAllButton(onClick = { showResetDialog = true })
                }
                item {
                    Spacer(modifier = Modifier.size(96.dp))
                }
            }

            if (showResetDialog) {
                AlertDialog(
                    onDismissRequest = { showResetDialog = false },
                    containerColor = Color.White,
                    title = {
                        Text(
                            text = stringResource(R.string.reset_title),
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.reset_content),
                            color = Color.DarkGray
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                prefs.edit().clear().apply()
                                resetVersion++
                                showResetDialog = false
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.reset_done),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE61B23)
                            )
                        ) {
                            Text(stringResource(R.string.reset_confirm), color = Color.White)
                        }
                    },
                    dismissButton = {
                        Button(
                            onClick = { showResetDialog = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF5D5B8)
                            )
                        ) {
                            Text(stringResource(R.string.cancel), color = Color.Black)
                        }
                    }
                )
            }
        }
    )
}

@Composable
fun CollapsibleCard(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "arrowRotation"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.rotate(arrowRotation)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
                    Divider(
                        color = Color(0xFFEEEEEE),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
fun SettingRow(
    key: String,
    displayText: String,
    prefs: SharedPreferences,
    resetVersion: Int,
    modifier: Modifier = Modifier
) {
    val checkedState = remember(key, resetVersion) {
        mutableStateOf(prefs.getBoolean(key, false))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        OnOffSwitch(
            checked = checkedState.value,
            onCheckedChange = { newValue ->
                checkedState.value = newValue
                prefs.putBoolean(key, newValue)
            }
        )
    }
}

@Composable
fun OnOffSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF1FA63B) else Color(0xFFE61B23),
        animationSpec = tween(durationMillis = 180),
        label = "switchTrackColor"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 34.dp else 3.dp,
        animationSpec = tween(durationMillis = 180),
        label = "switchThumbOffset"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .width(60.dp)
            .height(29.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = if (checked) "ON" else "OFF",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier
                .align(if (checked) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 7.dp)
        )
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(23.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun BatteryStyleContent(prefs: SharedPreferences, resetVersion: Int) {
    var selected by remember(resetVersion) { mutableStateOf(prefs.getInt("battery_style", 0)) }
    val styles = listOf(
        0 to stringResource(R.string.bat_style_default),
        1 to stringResource(R.string.bat_style_circle),
        2 to stringResource(R.string.bat_style_ios),
        3 to stringResource(R.string.bat_style_text),
        4 to stringResource(R.string.bat_style_bar),
        5 to stringResource(R.string.bat_style_filled)
    )

    Column(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.battery_style_title),
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black,
            fontWeight = FontWeight.Bold
        )
        styles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (id, label) ->
                    val isSel = selected == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSel) MaterialTheme.colorScheme.primary
                                else Color(0xFFF5D5B8)
                            )
                            .clickable {
                                selected = id
                                prefs.putInt("battery_style", id)
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSel) Color.White else Color.Black,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChargingSymbolContent(prefs: SharedPreferences, resetVersion: Int) {
    var selected by remember(resetVersion) { mutableStateOf(prefs.getInt("charging_symbol", 0)) }
    val symbols = listOf(
        0 to "+",
        1 to "⚡",
        2 to "▲",
        3 to "•",
        4 to "C",
        5 to stringResource(R.string.charging_sym_none)
    )

    Column(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.charging_symbol_title),
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black,
            fontWeight = FontWeight.Bold
        )
        symbols.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (id, label) ->
                    val isSel = selected == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSel) MaterialTheme.colorScheme.primary
                                else Color(0xFFF5D5B8)
                            )
                            .clickable {
                                selected = id
                                prefs.putInt("charging_symbol", id)
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSel) Color.White else Color.Black,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CollapsibleSubSection(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "subArrowRotation"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF6F6F6))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.rotate(arrowRotation)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 10.dp)) {
                Divider(
                    color = Color(0xFFE5E5E5),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
                content()
            }
        }
    }
}

@Composable
fun StatusBarTuningContent(prefs: SharedPreferences, resetVersion: Int) {
    var heightVal by remember(resetVersion) {
        val saved = prefs.getInt("sb_height", 0)
        mutableStateOf(if (saved in 24..64) saved else 23)
    }
    var sidePadVal by remember(resetVersion) {
        val saved = prefs.getInt("sb_side_padding", 0)
        mutableStateOf(if (saved in 1..32) saved else 0)
    }
    var iconGapVal by remember(resetVersion) {
        val saved = prefs.getInt("sb_icon_spacing", 0)
        mutableStateOf(saved.coerceIn(-20, 20))
    }
    var iconsClockGapVal by remember(resetVersion) {
        val saved = prefs.getInt("sb_icons_clock_gap", 0)
        mutableStateOf(saved.coerceIn(-20, 20))
    }
    var clockBatGapVal by remember(resetVersion) {
        val saved = prefs.getInt("sb_clock_battery_gap", 0)
        mutableStateOf(saved.coerceIn(-20, 20))
    }

    Text(
        text = stringResource(R.string.sub_dimensions),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF777777),
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp)
    )
    EditableSizeSlider(
        title = stringResource(R.string.sb_height_title),
        value = heightVal,
        minValue = 23,
        maxValue = 64,
        displayLabel = if (heightVal <= 23) stringResource(R.string.size_original) else "$heightVal DP",
        rangeHint = stringResource(R.string.sb_height_range_hint),
        onValueCommit = { newVal ->
            heightVal = newVal
            prefs.putInt("sb_height", if (newVal <= 23) 0 else newVal)
        }
    )
    Divider(color = Color(0xFFE5E5E5), modifier = Modifier.padding(horizontal = 8.dp))
    EditableSizeSlider(
        title = stringResource(R.string.sb_side_padding_title),
        value = sidePadVal,
        minValue = 0,
        maxValue = 32,
        displayLabel = if (sidePadVal <= 0) stringResource(R.string.size_original) else "$sidePadVal DP",
        rangeHint = stringResource(R.string.sb_side_padding_range_hint),
        onValueCommit = { newVal ->
            sidePadVal = newVal
            prefs.putInt("sb_side_padding", if (newVal <= 0) 0 else newVal)
        }
    )
    Divider(color = Color(0xFFE5E5E5), modifier = Modifier.padding(horizontal = 8.dp))
    Text(
        text = stringResource(R.string.sub_spacings),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF777777),
        modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 2.dp)
    )
    EditableSizeSlider(
        title = stringResource(R.string.sb_icon_spacing_title),
        value = iconGapVal,
        minValue = -20,
        maxValue = 20,
        displayLabel = if (iconGapVal == 0) stringResource(R.string.size_original) else "$iconGapVal DP",
        rangeHint = stringResource(R.string.sb_icon_spacing_range_hint),
        onValueCommit = { newVal ->
            iconGapVal = newVal
            prefs.putInt("sb_icon_spacing", newVal)
        }
    )
    Divider(color = Color(0xFFE5E5E5), modifier = Modifier.padding(horizontal = 8.dp))
    EditableSizeSlider(
        title = stringResource(R.string.sb_icons_clock_gap_title),
        value = iconsClockGapVal,
        minValue = -20,
        maxValue = 20,
        displayLabel = "$iconsClockGapVal DP",
        rangeHint = stringResource(R.string.sb_gap_range_hint),
        onValueCommit = { newVal ->
            iconsClockGapVal = newVal
            prefs.putInt("sb_icons_clock_gap", newVal)
        }
    )
    Divider(color = Color(0xFFE5E5E5), modifier = Modifier.padding(horizontal = 8.dp))
    EditableSizeSlider(
        title = stringResource(R.string.sb_clock_battery_gap_title),
        value = clockBatGapVal,
        minValue = -20,
        maxValue = 20,
        displayLabel = "$clockBatGapVal DP",
        rangeHint = stringResource(R.string.sb_gap_range_hint),
        onValueCommit = { newVal ->
            clockBatGapVal = newVal
            prefs.putInt("sb_clock_battery_gap", newVal)
        }
    )
}

@Composable
fun EditableSizeSlider(
    title: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    displayLabel: String,
    rangeHint: String,
    onValueCommit: (Int) -> Unit
) {
    var sliderVal by remember(value) { mutableStateOf(value.coerceIn(minValue, maxValue)) }
    var showEditDialog by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = Color.Black
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF5D5B8))
                    .clickable {
                        textInput = sliderVal.toString()
                        showEditDialog = true
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val canDec = sliderVal > minValue
            val canInc = sliderVal < maxValue
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (canDec) Color(0xFFF5D5B8) else Color(0xFFEEEEEE))
                    .clickable(enabled = canDec) {
                        val next = (sliderVal - 1).coerceIn(minValue, maxValue)
                        sliderVal = next
                        onValueCommit(next)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "−",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (canDec) Color.Black else Color.Gray
                )
            }
            Slider(
                value = sliderVal.toFloat(),
                onValueChange = { raw ->
                    sliderVal = Math.round(raw).coerceIn(minValue, maxValue)
                },
                onValueChangeFinished = {
                    onValueCommit(sliderVal)
                },
                valueRange = minValue.toFloat()..maxValue.toFloat(),
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = Color(0xFFE6D5C6)
                )
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (canInc) Color(0xFFF5D5B8) else Color(0xFFEEEEEE))
                    .clickable(enabled = canInc) {
                        val next = (sliderVal + 1).coerceIn(minValue, maxValue)
                        sliderVal = next
                        onValueCommit(next)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (canInc) Color.Black else Color.Gray
                )
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = rangeHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.DarkGray
                    )
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { raw ->
                            val cleaned = buildString {
                                raw.forEachIndexed { idx, ch ->
                                    if (ch.isDigit() || (ch == '-' && idx == 0 && minValue < 0)) append(ch)
                                }
                            }
                            textInput = cleaned.take(4)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (minValue < 0) KeyboardType.Text else KeyboardType.Number
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = textInput.toIntOrNull()
                        if (parsed != null) {
                            val clamped = parsed.coerceIn(minValue, maxValue)
                            sliderVal = clamped
                            onValueCommit(clamped)
                        }
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(stringResource(R.string.size_edit_ok), color = Color.White)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showEditDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF5D5B8)
                    )
                ) {
                    Text(stringResource(R.string.cancel), color = Color.Black)
                }
            }
        )
    }
}

@Composable
fun DynamicIslandContent(prefs: SharedPreferences, resetVersion: Int) {
    SettingRow(
        key = "di_hide_island",
        displayText = stringResource(R.string.opt_di_hide_island),
        prefs = prefs,
        resetVersion = resetVersion
    )
    SettingRow(
        key = "di_disable_swipe",
        displayText = stringResource(R.string.opt_di_disable_swipe),
        prefs = prefs,
        resetVersion = resetVersion
    )
    SettingRow(
        key = "di_hide_heads_up",
        displayText = stringResource(R.string.opt_di_hide_heads_up),
        prefs = prefs,
        resetVersion = resetVersion
    )

    Spacer(modifier = Modifier.height(6.dp))
    Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))

    var timeoutSec by remember(resetVersion) {
        val saved = prefs.getInt("di_expand_timeout_sec", 0)
        mutableStateOf(if (saved in 1..30) saved else 0)
    }
    val timeoutLabel = if (timeoutSec <= 0) stringResource(R.string.size_original) else "${timeoutSec} s"

    EditableSizeSlider(
        title = stringResource(R.string.di_expand_timeout_title),
        value = timeoutSec,
        minValue = 0,
        maxValue = 30,
        displayLabel = timeoutLabel,
        rangeHint = stringResource(R.string.di_expand_timeout_range_hint),
        onValueCommit = { newVal ->
            timeoutSec = newVal
            prefs.putInt("di_expand_timeout_sec", newVal)
        }
    )

    Spacer(modifier = Modifier.height(6.dp))
    Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))

    DynamicIslandAppsPicker(
        prefs = prefs,
        resetVersion = resetVersion,
        prefKey = "di_allowed_pkgs",
        title = stringResource(R.string.di_apps_title)
    )

    Spacer(modifier = Modifier.height(6.dp))
    Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))

    var chipMode by remember(resetVersion) {
        val saved = prefs.getInt("di_chip_text_mode", 0)
        mutableStateOf(if (saved in 0..2) saved else 0)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.di_chip_text_title),
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black
        )
        Spacer(modifier = Modifier.height(8.dp))
        val modes = listOf(
            0 to stringResource(R.string.di_chip_text_time),
            1 to stringResource(R.string.di_chip_text_contact),
            2 to stringResource(R.string.di_chip_text_app)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modes.forEach { (value, label) ->
                val selected = chipMode == value
                Button(
                    onClick = {
                        chipMode = value
                        prefs.putInt("di_chip_text_mode", value)
                    },
                    modifier = Modifier.weight(1f).height(34.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFF5D5B8)
                    )
                ) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else Color.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }

    Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))

    var maxChars by remember(resetVersion) {
        val saved = prefs.getInt("di_chip_max_chars", 0)
        mutableStateOf(if (saved in 4..14) saved else 3)
    }
    val maxCharsLabel = if (maxChars <= 3) stringResource(R.string.size_original) else "$maxChars"
    EditableSizeSlider(
        title = stringResource(R.string.di_chip_max_chars_title),
        value = maxChars,
        minValue = 3,
        maxValue = 14,
        displayLabel = maxCharsLabel,
        rangeHint = stringResource(R.string.di_chip_max_chars_hint),
        onValueCommit = { newVal ->
            maxChars = newVal
            prefs.putInt("di_chip_max_chars", if (newVal <= 3) 0 else newVal)
        }
    )

    Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))

    var mediaScale by remember(resetVersion) {
        val saved = prefs.getInt("di_media_scale", 100)
        mutableStateOf(if (saved in 70..160) saved else 100)
    }
    val mediaScaleLabel = if (mediaScale == 100) stringResource(R.string.size_original) else "$mediaScale%"
    EditableSizeSlider(
        title = stringResource(R.string.di_media_scale_title),
        value = mediaScale,
        minValue = 70,
        maxValue = 160,
        displayLabel = mediaScaleLabel,
        rangeHint = stringResource(R.string.di_media_scale_hint),
        onValueCommit = { newVal ->
            mediaScale = newVal
            prefs.putInt("di_media_scale", newVal)
        }
    )

    Divider(color = Color(0xFFEEEEEE), modifier = Modifier.padding(horizontal = 8.dp))

    DynamicIslandAppsPicker(
        prefs = prefs,
        resetVersion = resetVersion,
        prefKey = "di_blocked_media_pkgs",
        title = stringResource(R.string.di_media_blocked_title)
    )

    Spacer(modifier = Modifier.height(6.dp))
    CollapsibleSubSection(title = stringResource(R.string.di_sub_categories)) {
        SettingRow("di_cat_hide_media", stringResource(R.string.opt_di_cat_hide_media), prefs, resetVersion)
        SettingRow("di_cat_hide_flashlight", stringResource(R.string.opt_di_cat_hide_flashlight), prefs, resetVersion)
        SettingRow("di_cat_hide_call", stringResource(R.string.opt_di_cat_hide_call), prefs, resetVersion)
        SettingRow("di_cat_hide_timer", stringResource(R.string.opt_di_cat_hide_timer), prefs, resetVersion)
        SettingRow("di_cat_hide_record", stringResource(R.string.opt_di_cat_hide_record), prefs, resetVersion)
    }
}

private data class InstalledAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

@Composable
private fun DynamicIslandAppsPicker(
    prefs: SharedPreferences,
    resetVersion: Int,
    prefKey: String,
    title: String
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var selectedPkgs by remember(prefKey, resetVersion) {
        val raw = prefs.getString(prefKey, "") ?: ""
        mutableStateOf(
            raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }

    fun saveSelection(newSet: Set<String>) {
        selectedPkgs = newSet
        prefs.edit().putString(prefKey, newSet.sorted().joinToString(",")).apply()
    }

    val summaryText = if (selectedPkgs.isEmpty()) {
        stringResource(R.string.di_apps_none)
    } else {
        stringResource(R.string.di_apps_count, selectedPkgs.size)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = Color.Black
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Button(
            onClick = { showDialog = true },
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5D5B8))
        ) {
            Text(
                text = stringResource(R.string.di_apps_choose),
                color = Color.Black,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val installedApps = remember {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolved
                .map { it.activityInfo.packageName }
                .distinct()
                .filter { it != context.packageName }
                .map { pkg ->
                    val appInfo = try { pm.getApplicationInfo(pkg, 0) } catch (_: Throwable) { null }
                    val label = appInfo?.let { pm.getApplicationLabel(it)?.toString() } ?: pkg
                    val iconBmp = try {
                        appInfo?.let { pm.getApplicationIcon(it).toBitmap(72, 72).asImageBitmap() }
                    } catch (_: Throwable) { null }
                    InstalledAppEntry(pkg, label, iconBmp)
                }
                .sortedWith(compareByDescending<InstalledAppEntry> { it.packageName in selectedPkgs }.thenBy { it.label.lowercase() })
        }

        val filtered = remember(searchQuery, installedApps) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) installedApps
            else installedApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.di_apps_search), fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { entry ->
                            val isChecked = entry.packageName in selectedPkgs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val next = if (isChecked) selectedPkgs - entry.packageName
                                                   else selectedPkgs + entry.packageName
                                        saveSelection(next)
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (entry.icon != null) {
                                    Image(
                                        bitmap = entry.icon,
                                        contentDescription = entry.label,
                                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFEEEEEE))
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = entry.label,
                                        color = Color.Black,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = entry.packageName,
                                        color = Color.Gray,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        val next = if (checked) selectedPkgs + entry.packageName
                                                   else selectedPkgs - entry.packageName
                                        saveSelection(next)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.di_apps_done), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = { saveSelection(emptySet()) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5D5B8))
                ) {
                    Text(stringResource(R.string.di_apps_clear), color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun BatterySizeContent(prefs: SharedPreferences, resetVersion: Int) {
    var currentVal by remember(resetVersion) {
        val saved = prefs.getInt("battery_size", 100)
        mutableStateOf(if (saved in 60..160) saved else 100)
    }
    val label = if (currentVal == 100) stringResource(R.string.battery_size_original) else "$currentVal%"

    EditableSizeSlider(
        title = stringResource(R.string.battery_size_title),
        value = currentVal,
        minValue = 60,
        maxValue = 160,
        displayLabel = label,
        rangeHint = stringResource(R.string.battery_size_range_hint),
        onValueCommit = { newVal ->
            currentVal = newVal
            prefs.putInt("battery_size", newVal)
        }
    )
}

@Composable
fun ClockSizeContent(prefs: SharedPreferences, resetVersion: Int) {
    var currentVal by remember(resetVersion) {
        val saved = prefs.getInt("clock_size", 0)
        mutableStateOf(if (saved in 10..22) saved else 9)
    }
    val label = if (currentVal <= 9) stringResource(R.string.clock_size_original) else "$currentVal SP"

    EditableSizeSlider(
        title = stringResource(R.string.clock_size_title),
        value = currentVal,
        minValue = 9,
        maxValue = 22,
        displayLabel = label,
        rangeHint = stringResource(R.string.clock_size_range_hint),
        onValueCommit = { newVal ->
            currentVal = newVal
            val toSave = if (newVal <= 9) 0 else newVal
            prefs.putInt("clock_size", toSave)
        }
    )
}

@Composable
fun LanguageContent() {
    val context = LocalContext.current
    val currentTag = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val lm = context.getSystemService(LocaleManager::class.java)
            val tags = lm?.applicationLocales?.toLanguageTags().orEmpty()
            when {
                tags.startsWith("es") -> "es"
                tags.startsWith("en") -> "en"
                else -> ""
            }
        } else {
            ""
        }
    }

    fun selectLanguage(tag: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val lm = context.getSystemService(LocaleManager::class.java)
            lm?.applicationLocales = if (tag.isEmpty()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(tag)
            }
        }
    }

    val options = listOf(
        "" to stringResource(R.string.language_auto),
        "en" to stringResource(R.string.language_en),
        "es" to stringResource(R.string.language_es)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.language_title),
            style = MaterialTheme.typography.labelLarge,
            color = Color.Black
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (tag, label) ->
                val selected = currentTag == tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else Color(0xFFF5D5B8)
                        )
                        .clickable { selectLanguage(tag) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else Color.Black,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ResetAllButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color(0xFFE61B23)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
    ) {
        Text(
            text = stringResource(R.string.reset_all),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
fun StatusBadge(isActive: Boolean) {
    val bgColor = if (isActive) Color(0xFF4CAF50) else Color(0xFFE57373)
    val text = stringResource(if (isActive) R.string.status_active else R.string.status_inactive)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            maxLines = 1,
            style = TextStyle(
                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                fontWeight = FontWeight.Bold,
                lineHeight = MaterialTheme.typography.titleMedium.lineHeight,
                fontFamily = FontFamily.SansSerif
            ),
            color = Color.Black
        )
    }
}

data class SettingItem(val key: String, val displayText: String)
