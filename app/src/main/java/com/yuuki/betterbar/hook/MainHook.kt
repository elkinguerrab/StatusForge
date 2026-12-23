package com.yuuki.betterbar.hook

import com.yuuki.betterbar.utils.XPSharedPreferences
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * BetterBar - port para AOSP/Motorola Android 16-17 (SystemUI "modern pipeline").
 *
 * Cada gancho se aplica de forma independiente (Hook_Methods.safe): si uno falla en una
 * version concreta de SystemUI, los demas siguen funcionando y el error queda en el log
 * de LSPosed/Vector con el prefijo "BetterBar:".
 */
class MainHook : IXposedHookLoadPackage {

    private val ICON_CONFIGS = mapOf(
        "hide_icon_bluetooth" to "bluetooth",
        "hide_icon_vpn" to "vpn",
        "hide_icon_airplane" to "airplane",
        "hide_icon_alarm_clock" to "alarm_clock",
        "hide_icon_volume" to "volume",
        "hide_icon_mute" to "mute",
        "hide_icon_data_saver" to "data_saver",
        "hide_icon_rotate" to "rotate",
        "hide_icon_hotspot" to "hotspot",
        "hide_icon_vibrate" to "volume"
    )

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.android.systemui") return
        if (lpparam.processName != null && lpparam.processName != "com.android.systemui") return
        // Evita ejecutar ganchos en classloaders secundarios/plugins sin clases de SystemUI
        if (XposedHelpers.findClassIfExists(
                "com.android.systemui.statusbar.phone.PhoneStatusBarView",
                lpparam.classLoader
            ) == null
        ) return

        val xsp = XPSharedPreferences()
        XposedBridge.log("BetterBar: loading in SystemUI, prefs readable=${xsp.readable}, values=${xsp.dump()}")
        val h = Hook_Methods(lpparam.classLoader)

        // ---- Slots (iconos de sistema) a ocultar ----
        val slots = linkedSetOf<String>()
        if (xsp.getValue("hide_wifi")) slots += "wifi"
        if (xsp.getValue("hide_mobile")) slots += "mobile"
        if (xsp.getValue("hide_battery")) slots += "battery"
        if (xsp.getValue("hide_icon_vibrate")) slots += "volume_vibrate"
        val hideVolte = xsp.getValue("hide_icon_volte")
        val hideVowifi = xsp.getValue("hide_icon_vowifi")
        if (hideVolte) {
            slots += listOf("volte", "vonr", "hd", "hd_call")
        }
        if (hideVowifi) {
            slots += listOf("vowifi", "wfc", "wifi_calling", "wifi_call")
        }
        if (hideVolte && hideVowifi) {
            slots += "ims"
        }
        ICON_CONFIGS.forEach { (key, slot) -> if (xsp.getValue(key)) slots += slot }
        if (slots.isNotEmpty())
            h.safe("secure settings override") { h.overrideSecureSettings(slots, false) }
        h.safe("icon controller") { h.hideSlotsInIconController(slots) }
        if (hideVolte || hideVowifi)
            h.safe("ims icons (volte=$hideVolte, vowifi=$hideVowifi)") { h.hideImsIcons(hideVolte, hideVowifi) }

        val modernSlots = slots.filter { it == "wifi" || it == "mobile" }.toSet()
        if (modernSlots.isNotEmpty())
            h.safe("modern wifi/mobile views") { h.hideModernIcons(modernSlots) }

        val hideBattery = xsp.getValue("hide_battery")
        val batteryStyle = xsp.getInt("battery_style", 0)
        val batterySize = xsp.getInt("battery_size", 100)
        val hideBatPercent = xsp.getValue("hide_battery_percent_sign")
        val chargingSymbol = xsp.getInt("charging_symbol", 0)
        val sbIconsClockGap = xsp.getInt("sb_icons_clock_gap", 0)
        val sbClockBatGap = xsp.getInt("sb_clock_battery_gap", 0)
        if (hideBattery) {
            h.safe("battery (BatteryMeterView)") { h.hideBatteryMeterView() }
            h.safe("battery (compose BatteryViewModel)") { h.hideComposeBattery() }
        } else if (batteryStyle in 1..5) {
            h.safe("custom battery style ($batteryStyle, $batterySize%, hide%=$hideBatPercent, sym=$chargingSymbol, gap=$sbClockBatGap)") {
                h.applyBatteryStyle(batteryStyle, batterySize, hideBatPercent, chargingSymbol, sbClockBatGap)
            }
        } else {
            if (batterySize in 60..160 && batterySize != 100) {
                h.safe("battery size ($batterySize%)") { h.scaleBatteryMeterView(batterySize) }
            }
            if (hideBatPercent) {
                h.safe("hide battery percent sign") { h.hideBatteryPercentSign() }
            }
            if (chargingSymbol == 5) {
                h.safe("hide charge bolt (themed)") { h.hideChargeBoltThemed() }
                h.safe("hide charge bolt (unified)") { h.hideChargeBoltUnified() }
            }
        }
        if (xsp.getValue("hide_app_icon"))
            h.safe("hide notification icons") { h.hideNotificationIcons() }
        else if (xsp.getValue("colored_notif_icons"))
            h.safe("colored notification icons") { h.coloredNotifIcons() }
        if (xsp.getValue("hide_silent_label"))
            h.safe("hide silent section label") { h.hideSilentLabel() }
        val hideSysUsb = xsp.getValue("hide_sys_usb")
        val hideSysVector = xsp.getValue("hide_sys_vector")
        val hideSysBatFull = xsp.getValue("hide_sys_battery_full")
        val hideSysUpdates = xsp.getValue("hide_sys_updates")
        if (hideSysUsb || hideSysVector || hideSysBatFull || hideSysUpdates)
            h.safe("hide selected system notifications") {
                h.hideSystemNotifications(hideSysUsb, hideSysVector, hideSysBatFull, hideSysUpdates)
            }
        if (xsp.getValue("hide_statusbar"))
            h.safe("hide statusbar") { h.hideStatusbar() }
        val sbHeight = xsp.getInt("sb_height", 0)
        val sbSidePad = xsp.getInt("sb_side_padding", 0)
        val sbIconSpacing = xsp.getInt("sb_icon_spacing", 0)
        if (sbHeight in 24..64 || sbSidePad in 1..32 || (sbIconSpacing in -20..20 && sbIconSpacing != 0) || sbIconsClockGap in -20..20 || sbClockBatGap in -20..20) {
            h.safe("status bar tuning (h=$sbHeight, pad=$sbSidePad, iconGap=$sbIconSpacing, icClock=$sbIconsClockGap, clkBat=$sbClockBatGap)") {
                h.applyStatusBarTuning(sbHeight, sbSidePad, sbIconSpacing, sbIconsClockGap, sbClockBatGap)
            }
        }
        if (xsp.getValue("hide_carrier"))
            h.safe("hide carrier") { h.hideCarrier() }
        if (xsp.getValue("hide_privacy_dot"))
            h.safe("hide privacy indicators") { h.hidePrivacyDot(true, true, true, true) }
        if (xsp.getValue("hide_qs_date"))
            h.safe("hide qs date") { h.hideQsDate() }

        if (xsp.getValue("hide_clock"))
            h.safe("hide clock") { h.hideClock() }
        if (xsp.getValue("hide_qs_clock"))
            h.safe("hide qs clock") { h.hideQsClock() }
        if (xsp.getValue("clock_right"))
            h.safe("clock right") { h.moveClockRight(sbIconsClockGap) }
        val clockSizeSp = xsp.getInt("clock_size", 0)
        if (clockSizeSp in 10..22)
            h.safe("clock size") { h.setClockSize(clockSizeSp.toFloat()) }

        val showDate = xsp.getValue("show_date")
        val showAmPm = xsp.getValue("show_am_pm")
        if (xsp.getValue("bold_time"))
            h.safe("bold time") { h.boldTime() }
        if (showDate || showAmPm)
            h.safe("clock format (date/ampm)") { h.formatClock(showDate, showAmPm) }

        if (xsp.getValue("status_lock"))
            h.safe("double tap to sleep") { h.statusLock() }
        if (xsp.getValue("di_hide_island")) {
            h.safe("disable dynamic island") {
                h.hideLiveContentIsland()
            }
        }
        if (xsp.getValue("di_disable_swipe")) {
            h.safe("live content disable horizontal swipe") {
                h.disableLiveContentSwipe()
            }
        }
        val diExpandTimeout = xsp.getInt("di_expand_timeout_sec", 0)
        if (diExpandTimeout in 1..30) {
            h.safe("live content expand timeout (${diExpandTimeout}s)") {
                h.tuneLiveContentExpandTimeout(diExpandTimeout)
            }
        }
        val diAllowedRaw = xsp.getString("di_allowed_pkgs", "")
        val diAllowedPkgs = diAllowedRaw
            .split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val diChipTextMode = xsp.getInt("di_chip_text_mode", 0)
        val diChipMaxChars = xsp.getInt("di_chip_max_chars", 0)
        val diHideHeadsUp = xsp.getValue("di_hide_heads_up")
        XposedBridge.log("BetterBar: di_allowed_pkgs='$diAllowedRaw' (${diAllowedPkgs.size}), chipTextMode=$diChipTextMode, maxChars=$diChipMaxChars, hideHeadsUp=$diHideHeadsUp")
        if (diAllowedPkgs.isNotEmpty()) {
            h.safe("live content allowed apps (${diAllowedPkgs.size}, mode=$diChipTextMode, max=$diChipMaxChars, noHU=$diHideHeadsUp)") {
                h.enableLiveContentForPackages(diAllowedPkgs, diChipTextMode, diChipMaxChars, diHideHeadsUp)
            }
        }
        val diMediaScale = xsp.getInt("di_media_scale", 100)
        if (diMediaScale in 70..160 && diMediaScale != 100) {
            h.safe("live content media scale ($diMediaScale%)") {
                h.scaleLiveContentMediaPlayer(diMediaScale)
            }
        }
        val diDisabledCats = linkedSetOf<String>()
        if (xsp.getValue("di_cat_hide_media")) diDisabledCats += "media"
        if (xsp.getValue("di_cat_hide_flashlight")) { diDisabledCats += "flashlight"; diDisabledCats += "torch" }
        if (xsp.getValue("di_cat_hide_call")) diDisabledCats += "call"
        if (xsp.getValue("di_cat_hide_timer")) { diDisabledCats += "timer"; diDisabledCats += "alarm" }
        if (xsp.getValue("di_cat_hide_record")) { diDisabledCats += "screenRecording"; diDisabledCats += "record"; diDisabledCats += "screen_record" }
        if (diDisabledCats.isNotEmpty()) {
            h.safe("live content disabled categories ($diDisabledCats)") {
                h.disableLiveContentCategories(diDisabledCats)
            }
        }
        val diBlockedMediaRaw = xsp.getString("di_blocked_media_pkgs", "")
        val diBlockedMediaPkgs = diBlockedMediaRaw
            .split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (diBlockedMediaPkgs.isNotEmpty()) {
            h.safe("live content blocked media apps (${diBlockedMediaPkgs.size})") {
                h.blockLiveContentMediaPackages(diBlockedMediaPkgs)
            }
        }
    }
}
