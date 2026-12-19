package com.yuuki.betterbar.hook

import android.content.Context
import android.graphics.Rect
import android.graphics.Typeface
import android.os.SystemClock
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val SB_ICON_CONTROLLER = "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
private const val MODERN_SB_VIEW = "com.android.systemui.statusbar.pipeline.shared.ui.view.ModernStatusBarView"
private const val BATTERY_METER_VIEW = "com.android.systemui.battery.BatteryMeterView"
private const val BATTERY_VIEW_MODEL = "com.android.systemui.statusbar.pipeline.battery.ui.viewmodel.BatteryViewModel"
private const val THEMED_BATTERY_DRAWABLE = "com.android.settingslib.graph.ThemedBatteryDrawable"
private const val NOTIF_ICON_CONTAINER = "com.android.systemui.statusbar.phone.NotificationIconContainer"
private const val PHONE_STATUS_BAR_VIEW = "com.android.systemui.statusbar.phone.PhoneStatusBarView"
private const val CLOCK = "com.android.systemui.statusbar.policy.Clock"
private const val SHADE_CARRIER_GROUP = "com.android.systemui.shade.carrier.ShadeCarrierGroup"
private const val SHADE_CARRIER = "com.android.systemui.shade.carrier.ShadeCarrier"
private const val CARRIER_TEXT = "com.android.keyguard.CarrierText"
private const val OPERATOR_NAME_VIEW = "com.android.systemui.statusbar.OperatorNameView"
private const val PRIVACY_DOT_CONTROLLER = "com.android.systemui.statusbar.events.PrivacyDotViewControllerImpl"
private const val ONGOING_PRIVACY_CHIP = "com.android.systemui.privacy.OngoingPrivacyChip"
private const val COMPOSE_PRIVACY_CHIP = "com.android.systemui.privacy.ui.view.ComposeOngoingPrivacyChip"
private const val PRIVACY_ITEM_CONTROLLER = "com.android.systemui.privacy.PrivacyItemController"
private const val PRIVACY_ITEM_GET_METHOD = "getPrivacyList\$frameworks__base__packages__SystemUI__android_common_rro__SystemUI_core"
private const val VARIABLE_DATE_VIEW = "com.android.systemui.statusbar.policy.VariableDateView"

/** StatusIconDisplayable.STATE_HIDDEN */
private const val STATE_HIDDEN = 2

private inline fun before(crossinline block: (XC_MethodHook.MethodHookParam) -> Unit) = object : XC_MethodHook() {
    override fun beforeHookedMethod(param: MethodHookParam) {
        try { block(param) } catch (t: Throwable) { XposedBridge.log("BetterBar: before-hook error: $t") }
    }
}

private inline fun after(crossinline block: (XC_MethodHook.MethodHookParam) -> Unit) = object : XC_MethodHook() {
    override fun afterHookedMethod(param: MethodHookParam) {
        try { block(param) } catch (t: Throwable) { XposedBridge.log("BetterBar: after-hook error: $t") }
    }
}

class Hook_Methods(private val cl: ClassLoader) {

    /** Ejecuta un gancho aislado: un fallo no impide aplicar los siguientes. */
    fun safe(name: String, block: () -> Unit) {
        try {
            block()
            XposedBridge.log("BetterBar: [OK] $name")
        } catch (t: Throwable) {
            XposedBridge.log("BetterBar: [FAIL] $name -> $t")
        }
    }

    private fun isInStatusBar(view: View): Boolean {
        var p: Any? = view.parent
        var depth = 0
        while (p != null && depth < 25) {
            if (p.javaClass.name == PHONE_STATUS_BAR_VIEW) return true
            p = (p as? View)?.parent
            depth++
        }
        return false
    }

    // ------------------------------------------------------------------ iconos

    /**
     * Metodo universal de AOSP: la lista "icon_blacklist" (Settings.Secure) la leen
     * StatusBarIconControllerImpl, el controlador de bateria y HomeStatusBarIconBlockListInteractor
     * (wifi/movil del pipeline moderno). Aqui anadimos nuestros slots al valor leido por SystemUI,
     * sin modificar el ajuste real del sistema. Tambien fuerza "clock_seconds" para mostrar segundos.
     */
    fun overrideSecureSettings(slots: Set<String>, showSeconds: Boolean) {
        val secure = XposedHelpers.findClass("android.provider.Settings\$Secure", cl)
        val hooked = XposedBridge.hookAllMethods(secure, "getStringForUser", after { p ->
            val name = p.args.getOrNull(1) as? String ?: return@after
            when (name) {
                "icon_blacklist" -> if (slots.isNotEmpty()) {
                    val cur = (p.result as? String).orEmpty()
                        .split(',').map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
                    cur.addAll(slots)
                    p.result = cur.joinToString(",")
                }
                "clock_seconds" -> if (showSeconds) p.result = "1"
            }
        })
        if (hooked.isEmpty()) throw NoSuchMethodException("Settings.Secure.getStringForUser")
    }

    fun hideSlotsInIconController(slots: Set<String>) {
        val seenSlots = mutableSetOf<String>()
        XposedHelpers.findAndHookMethod(
            SB_ICON_CONTROLLER, cl, "setIconVisibility",
            String::class.java, Boolean::class.javaPrimitiveType,
            before { p ->
                val slot = p.args[0] as? String ?: return@before
                if (seenSlots.add(slot)) {
                    XposedBridge.log("BetterBar: slot visto='$slot' visible=${p.args[1]}")
                }
                if (slot in slots) p.args[1] = false
            }
        )
    }

    /** WiFi / datos moviles: ModernStatusBarWifiView y ModernStatusBarMobileView. */
    fun hideModernIcons(slots: Set<String>) {
        val c = XposedHelpers.findClass(MODERN_SB_VIEW, cl)
        fun slotOf(o: Any): String? = try { XposedHelpers.getObjectField(o, "slot") as? String } catch (_: Throwable) { null }

        XposedHelpers.findAndHookMethod(c, "setVisibleState",
            Int::class.javaPrimitiveType, Boolean::class.javaPrimitiveType,
            before { p -> if (slotOf(p.thisObject) in slots) p.args[0] = STATE_HIDDEN })
        XposedHelpers.findAndHookMethod(c, "isIconVisible",
            after { p -> if (slotOf(p.thisObject) in slots) p.result = false })
    }

    // ------------------------------------------------------------------ bateria

    fun hideBatteryMeterView() {
        val c = XposedHelpers.findClass(BATTERY_METER_VIEW, cl)
        val hide = after { p ->
            val v = p.thisObject as View
            if (isInStatusBar(v) && v.visibility != View.GONE) v.visibility = View.GONE
        }
        XposedHelpers.findAndHookMethod(c, "onDarkChanged",
            ArrayList::class.java, Float::class.javaPrimitiveType, Int::class.javaPrimitiveType, hide)
        XposedHelpers.findAndHookMethod(c, "onConfigurationChanged",
            android.content.res.Configuration::class.java, hide)
    }

    fun hideComposeBattery() {
        XposedHelpers.findAndHookMethod(BATTERY_VIEW_MODEL, cl, "isBatteryIconVisible",
            after { p -> p.result = false })
    }

    /** Rayo de carga en el icono clasico (settingslib ThemedBatteryDrawable). */
    fun hideChargeBoltThemed() {
        XposedHelpers.findAndHookMethod(THEMED_BATTERY_DRAWABLE, cl, "draw",
            android.graphics.Canvas::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    try {
                        val charging = XposedHelpers.getBooleanField(param.thisObject, "charging")
                        param.setObjectExtra("bb_charging", charging)
                        if (charging) XposedHelpers.setBooleanField(param.thisObject, "charging", false)
                    } catch (_: Throwable) { }
                }

                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val old = param.getObjectExtra("bb_charging") as? Boolean ?: return
                        if (old) XposedHelpers.setBooleanField(param.thisObject, "charging", true)
                    } catch (_: Throwable) { }
                }
            })
    }

    /** Rayo de carga en la bateria "unificada" de Android 16+ (atribucion del BatteryMeterView). */
    fun hideChargeBoltUnified() {
        XposedHelpers.findAndHookMethod(BATTERY_METER_VIEW, cl, "getBatteryAttribution",
            Boolean::class.javaPrimitiveType,
            after { p ->
                val plugged = try { XposedHelpers.getBooleanField(p.thisObject, "mPluggedIn") } catch (_: Throwable) { false }
                if (plugged) p.result = null
            })
    }

    // ------------------------------------------------------------------ notificaciones / barra

    fun hideNotificationIcons() {
        val c = XposedHelpers.findClass(NOTIF_ICON_CONTAINER, cl)
        XposedHelpers.findAndHookMethod(c, "onMeasure",
            Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
            after { p ->
                val v = p.thisObject as View
                if (isInStatusBar(v)) XposedHelpers.callMethod(v, "setMeasuredDimension", 0, v.measuredHeight)
            })
        XposedHelpers.findAndHookMethod(c, "onLayout",
            Boolean::class.javaPrimitiveType, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
            before { p ->
                val v = p.thisObject as ViewGroup
                if (isInStatusBar(v)) {
                    for (i in 0 until v.childCount) v.getChildAt(i).layout(0, 0, 0, 0)
                    p.result = null
                }
            })
        XposedHelpers.findAndHookMethod(c, "onDraw", android.graphics.Canvas::class.java,
            before { p -> if (isInStatusBar(p.thisObject as View)) p.result = null })
    }

    /** Oculta el contenido de la barra de estado (se sigue pudiendo deslizar para bajar el panel). */
    fun hideStatusbar() {
        val c = XposedHelpers.findClass(PHONE_STATUS_BAR_VIEW, cl)
        val apply = after { p -> (p.thisObject as View).clipBounds = Rect(0, 0, 0, 0) }
        XposedHelpers.findAndHookMethod(c, "onFinishInflate", apply)
        XposedHelpers.findAndHookMethod(c, "onAttachedToWindow", apply)
        XposedHelpers.findAndHookMethod(c, "onConfigurationChanged", android.content.res.Configuration::class.java, apply)
    }

    // ------------------------------------------------------------------ operador

    /** Oculta el nombre del operador (ej. "Claro") en Ajustes rapidos y en la parte inferior del panel. */
    fun hideCarrier() {
        safe("carrier (ShadeCarrierGroup)") {
            val c = XposedHelpers.findClass(SHADE_CARRIER_GROUP, cl)
            val hide = after { p -> (p.thisObject as View).visibility = View.GONE }
            XposedHelpers.findAndHookMethod(c, "onFinishInflate", hide)
            XposedHelpers.findAndHookMethod(View::class.java, "setVisibility", Int::class.javaPrimitiveType,
                before { p ->
                    val v = p.thisObject
                    if (v.javaClass.name == SHADE_CARRIER_GROUP || v.javaClass.name == SHADE_CARRIER ||
                        v.javaClass.name == CARRIER_TEXT || v.javaClass.name == OPERATOR_NAME_VIEW
                    ) {
                        p.args[0] = View.GONE
                    }
                })
        }
        safe("carrier (ShadeCarrier)") {
            val c = XposedHelpers.findClass(SHADE_CARRIER, cl)
            val hide = after { p ->
                val v = p.thisObject as View
                v.visibility = View.GONE
                try {
                    (XposedHelpers.getObjectField(v, "mCarrierText") as? TextView)?.apply {
                        text = ""
                        visibility = View.GONE
                    }
                } catch (_: Throwable) { }
            }
            XposedHelpers.findAndHookMethod(c, "onFinishInflate", hide)
            XposedHelpers.findAndHookMethod(c, "updateState",
                XposedHelpers.findClass("com.android.systemui.shade.carrier.CellSignalState", cl),
                Boolean::class.javaPrimitiveType, hide)
        }
        safe("carrier (CarrierText)") {
            val c = XposedHelpers.findClass(CARRIER_TEXT, cl)
            XposedHelpers.findAndHookMethod(c, "onVisibilityChanged", View::class.java, Int::class.javaPrimitiveType,
                after { p ->
                    val v = p.thisObject as TextView
                    v.text = ""
                    if (v.visibility != View.GONE) v.visibility = View.GONE
                })
            XposedHelpers.findAndHookMethod(TextView::class.java, "setText",
                CharSequence::class.java, TextView.BufferType::class.java,
                before { p ->
                    if (p.thisObject.javaClass.name == CARRIER_TEXT) {
                        p.args[0] = ""
                        (p.thisObject as View).visibility = View.GONE
                    }
                })
        }
    }

    // ------------------------------------------------------------------ punto verde privacidad / fecha QS

    /**
     * Oculta el punto verde de privacidad, la pildora de microfono/camara en Ajustes rapidos
     * (ComposeOngoingPrivacyChip / OngoingPrivacyChip) y filtra los tipos en PrivacyItemController.
     */
    fun hidePrivacyDot(hideAll: Boolean, hideMic: Boolean, hideCam: Boolean, hideLoc: Boolean) {
        val blockedTypes = mutableSetOf<String>()
        if (hideAll || hideMic) blockedTypes += "TYPE_MICROPHONE"
        if (hideAll || hideCam) blockedTypes += "TYPE_CAMERA"
        if (hideAll || hideLoc) blockedTypes += "TYPE_LOCATION"

        fun filterItems(raw: Any?): List<Any?> {
            val list = raw as? List<*> ?: return emptyList()
            if (hideAll) return emptyList()
            return list.filter { item ->
                if (item == null) return@filter false
                val typeName = try {
                    (XposedHelpers.getObjectField(item, "privacyType") as? Enum<*>)?.name
                } catch (_: Throwable) { null }
                typeName == null || typeName !in blockedTypes
            }
        }

        safe("privacy (PrivacyItemController)") {
            val c = XposedHelpers.findClass(PRIVACY_ITEM_CONTROLLER, cl)
            XposedHelpers.findAndHookMethod(c, PRIVACY_ITEM_GET_METHOD, after { p ->
                p.result = filterItems(p.result)
            })
        }

        if (hideAll) {
            safe("privacy dot (PrivacyDotViewControllerImpl)") {
                val c = XposedHelpers.findClass(PRIVACY_DOT_CONTROLLER, cl)
                val hideViews = after { p ->
                    val self = p.thisObject
                    for (field in arrayOf("tl", "tr", "bl", "br", "cliDot")) {
                        try {
                            val v = XposedHelpers.getObjectField(self, field) as? View
                            v?.visibility = View.INVISIBLE
                            v?.alpha = 0f
                        } catch (_: Throwable) { }
                    }
                }
                XposedHelpers.findAndHookMethod(c, "setCornerVisibilities", hideViews)
                XposedHelpers.findAndHookMethod(c, "initialize",
                    View::class.java, View::class.java, View::class.java, View::class.java, hideViews)
                XposedHelpers.findAndHookMethod(c, "showCliDotView", Boolean::class.javaPrimitiveType, hideViews)
                XposedHelpers.findAndHookMethod(c, "setNextViewState",
                    XposedHelpers.findClass("com.android.systemui.statusbar.events.ViewState", cl), hideViews)
            }
        }

        safe("privacy chip (ComposeOngoingPrivacyChip)") {
            val c = XposedHelpers.findClass(COMPOSE_PRIVACY_CHIP, cl)
            XposedHelpers.findAndHookMethod(c, "setPrivacyList", java.util.List::class.java, before { p ->
                val filtered = filterItems(p.args[0])
                p.args[0] = filtered
                if (filtered.isEmpty()) (p.thisObject as View).visibility = View.GONE
            })
        }

        safe("privacy chip (OngoingPrivacyChip)") {
            val c = XposedHelpers.findClass(ONGOING_PRIVACY_CHIP, cl)
            XposedHelpers.findAndHookMethod(c, "setPrivacyList", java.util.List::class.java, before { p ->
                val filtered = filterItems(p.args[0])
                p.args[0] = filtered
                if (filtered.isEmpty()) (p.thisObject as View).visibility = View.GONE
            })
        }
    }

    /** Oculta la fecha ("Vie, 18 de dic") en el encabezado de Ajustes rapidos. */
    fun hideQsDate() {
        val c = XposedHelpers.findClass(VARIABLE_DATE_VIEW, cl)
        XposedHelpers.findAndHookMethod(c, "onMeasure",
            Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
            after { p ->
                val v = p.thisObject as View
                v.visibility = View.GONE
                XposedHelpers.callMethod(v, "setMeasuredDimension", 0, 0)
            })
        XposedHelpers.findAndHookMethod(View::class.java, "setVisibility", Int::class.javaPrimitiveType,
            before { p ->
                if (p.thisObject.javaClass.name == VARIABLE_DATE_VIEW) {
                    p.args[0] = View.GONE
                }
            })
    }

    // ------------------------------------------------------------------ reloj

    /** Oculta el reloj solo en la barra de estado (no en el panel desplegado). */
    fun hideClock() {
        val c = XposedHelpers.findClass(CLOCK, cl)
        val hide = after { p ->
            val v = p.thisObject as View
            if (isInStatusBar(v) && v.visibility != View.GONE) v.visibility = View.GONE
        }
        XposedHelpers.findAndHookMethod(c, "onAttachedToWindow", hide)
        XposedHelpers.findAndHookMethod(c, "updateClock", hide)
        XposedHelpers.findAndHookMethod(c, "onConfigurationChanged", android.content.res.Configuration::class.java, hide)
    }

    /** Oculta el reloj solo en el panel de Ajustes rapidos / encabezado, manteniendo el de la barra de estado. */
    fun hideQsClock() {
        val c = XposedHelpers.findClass(CLOCK, cl)
        val hide = after { p ->
            val v = p.thisObject as View
            if (!isInStatusBar(v) && v.visibility != View.GONE) v.visibility = View.GONE
        }
        XposedHelpers.findAndHookMethod(c, "onAttachedToWindow", hide)
        XposedHelpers.findAndHookMethod(c, "updateClock", hide)
        XposedHelpers.findAndHookMethod(c, "onConfigurationChanged", android.content.res.Configuration::class.java, hide)
        XposedHelpers.findAndHookMethod(View::class.java, "setVisibility", Int::class.javaPrimitiveType,
            before { p ->
                val v = p.thisObject
                if (v.javaClass.name == CLOCK && !isInStatusBar(v as View)) {
                    p.args[0] = View.GONE
                }
            })
    }

    /** Mueve el reloj al lado derecho de la barra. */
    fun moveClockRight() {
        val psbv = XposedHelpers.findClass(PHONE_STATUS_BAR_VIEW, cl)
        val move = after { p ->
            val root = p.thisObject as ViewGroup
            root.post {
                try {
                    val res = root.resources
                    val pkg = "com.android.systemui"
                    val clockId = res.getIdentifier("clock", "id", pkg)
                    val endId = res.getIdentifier("status_bar_end_side_content", "id", pkg)
                    if (clockId == 0 || endId == 0) return@post

                    val clock = root.findViewById<View>(clockId) ?: return@post
                    val endContainer = root.findViewById<ViewGroup>(endId) ?: return@post
                    if (clock.parent === endContainer) return@post

                    val oldParent = clock.parent as? ViewGroup
                    oldParent?.removeView(clock)
                    val pad = (2 * res.displayMetrics.density).toInt()
                    if (clock is TextView) {
                        clock.isSingleLine = true
                        clock.ellipsize = null
                        clock.gravity = Gravity.CENTER_VERTICAL or Gravity.END
                        clock.setPadding(pad, 0, pad, 0)
                    }
                    val lp = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    ).apply {
                        gravity = Gravity.CENTER_VERTICAL
                        marginStart = pad
                    }
                    endContainer.addView(clock, lp)
                } catch (t: Throwable) {
                    XposedBridge.log("BetterBar: moveClockRight error: $t")
                }
            }
        }
        XposedHelpers.findAndHookMethod(psbv, "onFinishInflate", move)
        XposedHelpers.findAndHookMethod(psbv, "onAttachedToWindow", move)
        XposedHelpers.findAndHookMethod(psbv, "onConfigurationChanged", android.content.res.Configuration::class.java, move)
    }

    /** Aplica un tamano fijo (en sp) al reloj de la barra de estado. */
    fun setClockSize(sizeSp: Float) {
        val c = XposedHelpers.findClass(CLOCK, cl)
        val apply = after { p ->
            val tv = p.thisObject as TextView
            if (isInStatusBar(tv)) tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        }
        XposedHelpers.findAndHookMethod(c, "onAttachedToWindow", apply)
        XposedHelpers.findAndHookMethod(c, "onConfigurationChanged", android.content.res.Configuration::class.java, apply)
        XposedHelpers.findAndHookMethod(c, "onDensityOrFontScaleChanged", apply)
    }

    /** Formatea el reloj de la barra con dia/fecha compacto opcional y/o AM/PM. */
    fun formatClock(showDate: Boolean, showAmPm: Boolean) {
        val c = XposedHelpers.findClass(CLOCK, cl)
        XposedHelpers.findAndHookMethod(c, "getSmallTime", after { p ->
            val tv = p.thisObject as TextView
            if (!isInStatusBar(tv)) return@after
            tv.isSingleLine = true
            tv.ellipsize = null
            val now = Date()
            val locale = Locale.getDefault()
            val base = (p.result as? CharSequence)?.toString().orEmpty()
            val sb = StringBuilder()
            if (showDate) {
                val rawDate = SimpleDateFormat("d MMM yy", locale).format(now)
                    .replace(".", "")
                    .uppercase(locale)
                sb.append(rawDate).append(' ')
            }
            if (showAmPm) {
                val pattern = if (base.count { it == ':' } >= 2) "h:mm:ss a" else "h:mm a"
                val time12 = SimpleDateFormat(pattern, locale).format(now)
                    .replace("a. m.", "AM").replace("p. m.", "PM")
                    .replace("a.m.", "AM").replace("p.m.", "PM")
                sb.append(time12)
            } else {
                sb.append(base)
            }
            p.result = sb.toString()
        })
    }

    fun boldTime() {
        val c = XposedHelpers.findClass(CLOCK, cl)
        val bold = after { p ->
            val tv = p.thisObject as TextView
            if (tv.typeface?.isBold != true) tv.setTypeface(Typeface.create(tv.typeface, Typeface.BOLD))
        }
        XposedBridge.hookAllConstructors(c, bold)
        XposedHelpers.findAndHookMethod(c, "onAttachedToWindow", bold)
        XposedHelpers.findAndHookMethod(c, "onConfigurationChanged", android.content.res.Configuration::class.java, bold)
        XposedHelpers.findAndHookMethod(c, "onDensityOrFontScaleChanged", bold)
    }

    // ------------------------------------------------------------------ doble toque

    fun statusLock() {
        XposedHelpers.findAndHookMethod(PHONE_STATUS_BAR_VIEW, cl, "dispatchTouchEvent",
            MotionEvent::class.java,
            before { p ->
                val view = p.thisObject as View
                var detector = XposedHelpers.getAdditionalInstanceField(view, "bb_detector") as? GestureDetector
                if (detector == null) {
                    detector = GestureDetector(view.context, object : GestureDetector.SimpleOnGestureListener() {
                        override fun onDoubleTap(e: MotionEvent): Boolean {
                            try {
                                val pm = view.context.getSystemService(Context.POWER_SERVICE)
                                XposedHelpers.callMethod(pm, "goToSleep", SystemClock.uptimeMillis())
                            } catch (t: Throwable) {
                                XposedBridge.log("BetterBar: goToSleep failed: $t")
                            }
                            return true
                        }
                    })
                    XposedHelpers.setAdditionalInstanceField(view, "bb_detector", detector)
                }
                detector.onTouchEvent(p.args[0] as MotionEvent)
            })
    }
}
