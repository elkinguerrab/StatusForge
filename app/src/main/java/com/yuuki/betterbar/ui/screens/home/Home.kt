package com.yuuki.betterbar.ui.screens.home

import android.app.LocaleManager
import android.content.SharedPreferences
import android.os.Build
import android.os.LocaleList
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState(),
        canScroll = { true }
    )

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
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
                scrollBehavior = scrollBehavior,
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
                        onClick = {
                            showDialog = true
                        },
                        onLongClick = refreshSystemui
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Add",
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
            LazyColumn(
                modifier = Modifier.padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SettingList(
                        settings = listOf(
                            SettingItem("hide_statusbar", stringResource(R.string.opt_hide_statusbar)),
                            SettingItem("hide_clock", stringResource(R.string.opt_hide_clock)),
                            SettingItem("hide_app_icon", stringResource(R.string.opt_hide_app_icon)),
                            SettingItem("hide_wifi", stringResource(R.string.opt_hide_wifi)),
                            SettingItem("hide_mobile", stringResource(R.string.opt_hide_mobile)),
                            SettingItem("hide_battery", stringResource(R.string.opt_hide_battery)),
                            SettingItem("hide_carrier", stringResource(R.string.opt_hide_carrier)),
                            SettingItem("hide_privacy_dot", stringResource(R.string.opt_hide_privacy_dot)),
                            SettingItem("hide_qs_date", stringResource(R.string.opt_hide_qs_date)),
                            SettingItem("hide_qs_clock", stringResource(R.string.opt_hide_qs_clock)),
                            SettingItem("hide_icon_hotspot", stringResource(R.string.opt_hide_hotspot)),
                            SettingItem("hide_icon_vibrate", stringResource(R.string.opt_hide_vibrate)),
                            SettingItem("hide_icon_bluetooth", stringResource(R.string.opt_hide_bluetooth)),
                            SettingItem("hide_icon_vpn", stringResource(R.string.opt_hide_vpn)),
                            SettingItem("hide_icon_airplane", stringResource(R.string.opt_hide_airplane)),
                            SettingItem("hide_icon_alarm_clock", stringResource(R.string.opt_hide_alarm)),
                            SettingItem("hide_icon_volume", stringResource(R.string.opt_hide_volume)),
                            SettingItem("hide_icon_mute", stringResource(R.string.opt_hide_mute)),
                            SettingItem("hide_icon_data_saver", stringResource(R.string.opt_hide_data_saver)),
                            SettingItem("hide_icon_rotate", stringResource(R.string.opt_hide_rotate)),
                            SettingItem("clock_right", stringResource(R.string.opt_clock_right)),
                            SettingItem("bold_time", stringResource(R.string.opt_bold_time)),
                            SettingItem("show_date", stringResource(R.string.opt_show_date)),
                            SettingItem("show_am_pm", stringResource(R.string.opt_show_am_pm)),
                            SettingItem("status_lock", stringResource(R.string.opt_status_lock))
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ClockSizeCard()
                    Spacer(modifier = Modifier.height(12.dp))
                    LanguageCard()
                }

                item {
                    Spacer(modifier = Modifier.size(96.dp))
                }
            }
        }
    )
}

@Composable
fun SettingCard(
    settings: List<SettingItem>,
    prefs: SharedPreferences,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            settings.forEach { setting ->
                SettingRow(
                    key = setting.key,
                    displayText = setting.displayText,
                    prefs = prefs
                )
            }
        }
    }
}

@Composable
fun SettingList(settings: List<SettingItem>) {
    val prefs = rememberSharedPreferences()
    SettingCard(settings = settings, prefs = prefs)
}

@Composable
fun SettingRow(
    key: String,
    displayText: String,
    prefs: SharedPreferences,
    modifier: Modifier = Modifier
) {
    val checkedState = remember { mutableStateOf(prefs.getBoolean(key, false)) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(0.dp))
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
fun ClockSizeCard() {
    val prefs = rememberSharedPreferences()
    val saved = prefs.getInt("clock_size", 0)
    var sliderVal by remember { mutableStateOf(if (saved in 10..22) saved else 9) }
    val label = if (sliderVal <= 9) stringResource(R.string.clock_size_original) else "$sliderVal SP"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp, 12.dp)) {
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
}

@Composable
fun LanguageCard() {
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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

@Composable
fun is_Xposed(modifier: Modifier, text: String, color: Color) {
    val bgColor = if (text == "ACTIVADO") Color(0xFF4CAF50) else Color(0xFFE57373)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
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
}

data class SettingItem(val key: String, val displayText: String)
