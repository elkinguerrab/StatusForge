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
        ICON_CONFIGS.forEach { (key, slot) -> if (xsp.getValue(key)) slots += slot }
        if (slots.isNotEmpty())
            h.safe("secure settings override") { h.overrideSecureSettings(slots, false) }
        h.safe("icon controller") { h.hideSlotsInIconController(slots) }

        val modernSlots = slots.filter { it == "wifi" || it == "mobile" }.toSet()
        if (modernSlots.isNotEmpty())
            h.safe("modern wifi/mobile views") { h.hideModernIcons(modernSlots) }

        if (xsp.getValue("hide_battery")) {
            h.safe("battery (BatteryMeterView)") { h.hideBatteryMeterView() }
            h.safe("battery (compose BatteryViewModel)") { h.hideComposeBattery() }
        }
        if (xsp.getValue("hide_app_icon"))
            h.safe("hide notification icons") { h.hideNotificationIcons() }
        if (xsp.getValue("hide_statusbar"))
            h.safe("hide statusbar") { h.hideStatusbar() }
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
            h.safe("clock right") { h.moveClockRight() }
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
    }
}
