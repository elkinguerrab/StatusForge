package com.yuuki.betterbar.ui.screens.home

import android.app.LocaleManager
import android.content.SharedPreferences
import android.os.Build
import android.os.LocaleList
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
fun BatterySizeContent(prefs: SharedPreferences, resetVersion: Int) {
    var sliderVal by remember(resetVersion) {
        val saved = prefs.getInt("battery_size", 100)
        mutableStateOf(if (saved in 60..160) saved else 100)
    }
    val label = if (sliderVal == 100) stringResource(R.string.battery_size_original) else "$sliderVal%"

    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.battery_size_title),
                style = MaterialTheme.typography.labelLarge,
                color = Color.Black
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = sliderVal.toFloat(),
            onValueChange = { raw ->
                sliderVal = Math.round(raw).coerceIn(60, 160)
            },
            onValueChangeFinished = {
                prefs.putInt("battery_size", sliderVal)
            },
            valueRange = 60f..160f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color(0xFFE6D5C6)
            )
        )
    }
}

@Composable
fun ClockSizeContent(prefs: SharedPreferences, resetVersion: Int) {
    var sliderVal by remember(resetVersion) {
        val saved = prefs.getInt("clock_size", 0)
        mutableStateOf(if (saved in 10..22) saved else 9)
    }
    val label = if (sliderVal <= 9) stringResource(R.string.clock_size_original) else "$sliderVal SP"

    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.clock_size_title),
                style = MaterialTheme.typography.labelLarge,
                color = Color.Black
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = sliderVal.toFloat(),
            onValueChange = { raw ->
                sliderVal = Math.round(raw).coerceIn(9, 22)
            },
            onValueChangeFinished = {
                val toSave = if (sliderVal <= 9) 0 else sliderVal
                prefs.putInt("clock_size", toSave)
            },
            valueRange = 9f..22f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color(0xFFE6D5C6)
            )
        )
    }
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
