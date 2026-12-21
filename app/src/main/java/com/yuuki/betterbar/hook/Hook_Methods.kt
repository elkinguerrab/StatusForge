package com.yuuki.betterbar.hook

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.BatteryManager
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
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
private const val STATUS_BAR_ICON_VIEW = "com.android.systemui.statusbar.StatusBarIconView"
private const val SECTION_HEADER_VIEW = "com.android.systemui.statusbar.notification.stack.SectionHeaderView"
private const val NOTIF_COLLECTION = "com.android.systemui.statusbar.notification.collection.NotifCollection"
private const val CUSTOM_BATTERY_TAG = "statusforge_battery"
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

    /**
     * Escala el icono nativo de bateria (BatteryMeterView) en la barra de estado.
     */
    fun scaleBatteryMeterView(scalePercent: Int) {
        val scale = (scalePercent.coerceIn(60, 160)) / 100f
        if (scale == 1f) return
        val c = XposedHelpers.findClass(BATTERY_METER_VIEW, cl)
        val apply = after { p ->
            val v = p.thisObject as View
            if (!isInStatusBar(v)) return@after
            if (scale > 1f) {
                (v.parent as? ViewGroup)?.clipChildren = false
                (v.parent as? ViewGroup)?.clipToPadding = false
            }
            v.scaleX = scale
            v.scaleY = scale
        }
        XposedHelpers.findAndHookMethod(c, "onAttachedToWindow", apply)
        XposedHelpers.findAndHookMethod(c, "onDarkChanged",
            ArrayList::class.java, Float::class.javaPrimitiveType, Int::class.javaPrimitiveType, apply)
        XposedHelpers.findAndHookMethod(c, "onConfigurationChanged",
            android.content.res.Configuration::class.java, apply)
    }

    /**
     * Oculta el signo '%' en el porcentaje del icono nativo de bateria (BatteryMeterView).
     */
    fun hideBatteryPercentSign() {
        val c = XposedHelpers.findClass(BATTERY_METER_VIEW, cl)
        XposedHelpers.findAndHookMethod(c, "updatePercentText", after { p ->
            val v = p.thisObject as View
            if (!isInStatusBar(v)) return@after
            val tv = try {
                XposedHelpers.getObjectField(p.thisObject, "mBatteryPercentView") as? TextView
            } catch (_: Throwable) { null } ?: return@after
            val cur = tv.text?.toString() ?: return@after
            if (cur.contains('%')) {
                tv.text = cur.replace("%", "").trim()
            }
        })
    }

    /**
     * Reemplaza el icono nativo de bateria por un estilo personalizado dibujado en Canvas
     * dentro de status_bar_end_side_content (1=Circulo, 2=Capsula iOS, 3=Solo texto,
     * 4=Barra delgada, 5=Circulo relleno).
     */
    fun applyBatteryStyle(
        style: Int,
        scalePercent: Int = 100,
        hidePercent: Boolean = false,
        chargingSymbol: Int = 0
    ) {
        if (style <= 0) return
        val scale = (if (scalePercent in 60..160) scalePercent else 100) / 100f
        hideBatteryMeterView()
        safe("battery (compose hide for custom style)") { hideComposeBattery() }

        val psbv = XposedHelpers.findClass(PHONE_STATUS_BAR_VIEW, cl)
        val c = XposedHelpers.findClass(CLOCK, cl)

        val attach = after { p ->
            val root = p.thisObject as ViewGroup
            root.postDelayed({
                try {
                    val res = root.resources
                    val pkg = "com.android.systemui"
                    val endId = res.getIdentifier("status_bar_end_side_content", "id", pkg)
                    val endContainer = (if (endId != 0) root.findViewById<ViewGroup>(endId) else null) ?: return@postDelayed
                    if (endContainer.findViewWithTag<View>(CUSTOM_BATTERY_TAG) != null) return@postDelayed

                    val clockId = res.getIdentifier("clock", "id", pkg)
                    val clock = if (clockId != 0) root.findViewById<TextView>(clockId) else null
                    val density = res.displayMetrics.density
                    val view = CustomBatteryView(root.context, style, scale, hidePercent, chargingSymbol).apply {
                        tag = CUSTOM_BATTERY_TAG
                        setTint(clock?.currentTextColor ?: Color.WHITE)
                    }
                    val lp = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    ).apply {
                        gravity = Gravity.CENTER_VERTICAL
                        marginStart = (4 * density).toInt()
                    }
                    endContainer.addView(view, lp)
                } catch (t: Throwable) {
                    XposedBridge.log("StatusForge: applyBatteryStyle error: $t")
                }
            }, 150L)
        }

        XposedHelpers.findAndHookMethod(psbv, "onFinishInflate", attach)
        XposedHelpers.findAndHookMethod(psbv, "onAttachedToWindow", attach)
        XposedHelpers.findAndHookMethod(psbv, "onConfigurationChanged", android.content.res.Configuration::class.java, attach)

        XposedHelpers.findAndHookMethod(c, "onDarkChanged",
            ArrayList::class.java, Float::class.javaPrimitiveType, Int::class.javaPrimitiveType,
            after { p ->
                val clock = p.thisObject as TextView
                val bat = clock.rootView?.findViewWithTag<CustomBatteryView>(CUSTOM_BATTERY_TAG) ?: return@after
                bat.setTint(clock.currentTextColor)
            })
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

    /** Reemplaza las siluetas blancas de notificacion por el icono real a color de cada app. */
    fun coloredNotifIcons() {
        val c = XposedHelpers.findClass(STATUS_BAR_ICON_VIEW, cl)
        val iconCache = java.util.concurrent.ConcurrentHashMap<String, Drawable>()

        fun appPkgOf(sbiv: Any): String? = try {
            val sbn = XposedHelpers.getObjectField(sbiv, "mNotification") as? StatusBarNotification
            sbn?.packageName
        } catch (_: Throwable) { null }

        fun isAod(sbiv: Any): Boolean = try {
            XposedHelpers.getBooleanField(sbiv, "mInAod")
        } catch (_: Throwable) { false }

        fun getAppIcon(context: Context, pkg: String): Drawable? {
            iconCache[pkg]?.let { return it.constantState?.newDrawable()?.mutate() ?: it }
            return try {
                val d = context.packageManager.getApplicationIcon(pkg)
                iconCache[pkg] = d
                d.constantState?.newDrawable()?.mutate() ?: d
            } catch (_: Throwable) { null }
        }

        fun applyColorIcon(sbiv: Any) {
            val pkg = appPkgOf(sbiv) ?: return
            if (isAod(sbiv)) return
            val iv = sbiv as? ImageView ?: return
            val icon = getAppIcon(iv.context, pkg) ?: return
            iv.clearColorFilter()
            iv.imageTintList = null
            iv.setImageDrawable(icon)
            iv.scaleType = ImageView.ScaleType.FIT_CENTER
        }

        fun stripTint(sbiv: Any) {
            if (appPkgOf(sbiv) == null || isAod(sbiv)) return
            val iv = sbiv as? ImageView ?: return
            iv.clearColorFilter()
            iv.imageTintList = null
        }

        XposedHelpers.findAndHookMethod(c, "updateDrawable", Boolean::class.javaPrimitiveType, after { p ->
            applyColorIcon(p.thisObject)
        })
        XposedHelpers.findAndHookMethod(c, "updateIconColor", after { p ->
            stripTint(p.thisObject)
        })
        XposedHelpers.findAndHookMethod(c, "setStaticDrawableColor", Int::class.javaPrimitiveType, after { p ->
            stripTint(p.thisObject)
        })
        XposedHelpers.findAndHookMethod(c, "setIconColor", Int::class.javaPrimitiveType, Boolean::class.javaPrimitiveType, after { p ->
            stripTint(p.thisObject)
        })
        XposedHelpers.findAndHookMethod(c, "onDarkChanged",
            ArrayList::class.java, Float::class.javaPrimitiveType, Int::class.javaPrimitiveType, after { p ->
                stripTint(p.thisObject)
            })
    }

    /** Oculta el encabezado "Silenciosas" junto con el boton X y elimina el espacio vacio. */
    fun hideSilentLabel() {
        val c = XposedHelpers.findClass(SECTION_HEADER_VIEW, cl)
        val hide = after { p ->
            try {
                val root = p.thisObject as View
                (XposedHelpers.getObjectField(root, "mLabelView") as? TextView)?.apply {
                    text = ""
                    visibility = View.GONE
                }
                (XposedHelpers.getObjectField(root, "mClearAllButton") as? View)?.visibility = View.GONE
                (XposedHelpers.getObjectField(root, "mSettingButton") as? View)?.visibility = View.GONE
                root.visibility = View.GONE
            } catch (_: Throwable) { }
        }
        XposedHelpers.findAndHookMethod(c, "onFinishInflate", hide)
        XposedHelpers.findAndHookMethod(c, "setForegroundColors", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, hide)
        XposedHelpers.findAndHookMethod(View::class.java, "setVisibility", Int::class.javaPrimitiveType,
            before { p ->
                if (p.thisObject.javaClass.name == SECTION_HEADER_VIEW) {
                    p.args[0] = View.GONE
                }
            })
    }

    /**
     * Filtra solo las notificaciones persistentes especificas elegidas por el usuario,
     * sin tocar llamadas, mensajes, correos ni otras notificaciones normales.
     */
    fun hideSystemNotifications(
        hideUsb: Boolean,
        hideVector: Boolean,
        hideBatteryFull: Boolean,
        hideUpdates: Boolean
    ) {
        val c = XposedHelpers.findClass(NOTIF_COLLECTION, cl)
        val rankingCls = XposedHelpers.findClass(
            "android.service.notification.NotificationListenerService\$Ranking",
            cl
        )
        XposedHelpers.findAndHookMethod(
            c,
            "postNotification",
            rankingCls,
            StatusBarNotification::class.java,
            before { p ->
                val sbn = p.args[1] as? StatusBarNotification ?: return@before
                val pkg = sbn.packageName
                if (pkg != "android" && pkg != "com.android.systemui") return@before

                val notif = sbn.notification ?: return@before
                val channel = notif.channelId?.lowercase(Locale.ROOT).orEmpty()
                val title = notif.extras?.getCharSequence("android.title")?.toString()?.lowercase(Locale.ROOT).orEmpty()
                val text = notif.extras?.getCharSequence("android.text")?.toString()?.lowercase(Locale.ROOT).orEmpty()
                val combined = "$channel $title $text"

                val block = when {
                    hideUsb && pkg == "android" && (
                        channel.contains("usb") ||
                            channel.contains("developer") ||
                            combined.contains("usb") ||
                            combined.contains("depuración") ||
                            combined.contains("debugging") ||
                            combined.contains("transferencia") ||
                            combined.contains("file transfer")
                        ) -> true

                    hideVector && pkg == "android" && (
                        combined.contains("vector") ||
                            combined.contains("lsposed") ||
                            combined.contains("módulo") ||
                            combined.contains("module") ||
                            combined.contains("alcance") ||
                            combined.contains("scope")
                        ) -> true

                    hideBatteryFull && (pkg == "com.android.systemui" || pkg == "android") && (
                        channel == "bat" ||
                            channel == "chr" ||
                            combined.contains("carga completa") ||
                            combined.contains("fully charged") ||
                            combined.contains("battery full")
                        ) -> true

                    hideUpdates && pkg == "android" && (
                        channel.contains("update") ||
                            combined.contains("actualizaciones") ||
                            combined.contains("system update")
                        ) -> true

                    else -> false
                }

                if (block) p.result = null
            }
        )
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

/** Icono de bateria personalizado y ligero dibujado directamente sobre Canvas. */
class CustomBatteryView(
    context: Context,
    private val style: Int,
    scale: Float = 1f,
    private val hidePercent: Boolean = false,
    private val chargingSymbol: Int = 0
) : View(context) {
    private val density = context.resources.displayMetrics.density
    private val s = density * scale.coerceIn(0.6f, 1.6f)
    private var level = 100
    private var charging = false
    private var tintColor = Color.WHITE
    private var registered = false

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val rectF = RectF()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            updateFromIntent(intent)
            invalidate()
        }
    }

    init {
        updateFromIntent(
            try { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
            catch (_: Throwable) { null }
        )
    }

    private fun updateFromIntent(intent: Intent?) {
        intent ?: return
        val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (lvl >= 0 && scale > 0) level = (lvl * 100 / scale).coerceIn(0, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        charging = plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING
    }

    fun setTint(color: Int) {
        if (tintColor != color) {
            tintColor = color
            invalidate()
        }
    }

    private fun chargingSuffix(): String = when (chargingSymbol) {
        1 -> "⚡"
        2 -> "▲"
        3 -> "•"
        4 -> "C"
        5 -> ""
        else -> "+"
    }

    private fun accentColor(): Int = when {
        charging -> Color.parseColor("#2ECC71")
        level <= 20 -> Color.parseColor("#E74C3C")
        else -> tintColor
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!registered) {
            try {
                context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                registered = true
            } catch (_: Throwable) { }
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (registered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Throwable) { }
            registered = false
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = MeasureSpec.getSize(heightMeasureSpec).coerceAtLeast((22 * s).toInt())
        val w = when (style) {
            1, 5 -> (21 * s).toInt() // Circulo / Circulo relleno
            2 -> (30 * s).toInt()    // Capsula iOS
            3 -> {
                val baseW = if (hidePercent) 24f else 34f
                val symW = if (charging && chargingSymbol != 5) 6f else 0f
                ((baseW + symW) * s).toInt()
            }
            4 -> {
                val baseW = if (hidePercent) 39f else 48f
                val symW = if (charging && chargingSymbol != 5) 6f else 0f
                ((baseW + symW) * s).toInt()
            }
            else -> (24 * s).toInt()
        }
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val accent = accentColor()
        val dimColor = Color.argb(90, Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor))

        when (style) {
            1 -> { // Circulo
                val sw = 2.0f * s
                val r = (7.8f * s)
                strokePaint.strokeWidth = sw
                strokePaint.color = dimColor
                canvas.drawCircle(cx, cy, r, strokePaint)
                strokePaint.color = accent
                rectF.set(cx - r, cy - r, cx + r, cy + r)
                canvas.drawArc(rectF, -90f, level * 3.6f, false, strokePaint)
                textPaint.color = tintColor
                textPaint.textSize = 7.4f * s
                val ty = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("$level", cx, ty, textPaint)
            }
            2 -> { // Capsula iOS
                val bw = 24f * s
                val bh = 13f * s
                val bx = (w - bw - 2.5f * s) / 2f
                val by = cy - bh / 2f
                val rx = 3.6f * s
                strokePaint.strokeWidth = 1.3f * s
                strokePaint.color = Color.argb(170, Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor))
                rectF.set(bx, by, bx + bw, by + bh)
                canvas.drawRoundRect(rectF, rx, rx, strokePaint)
                // Punta derecha
                fillPaint.color = strokePaint.color
                rectF.set(bx + bw + 1.2f * s, cy - 2.6f * s, bx + bw + 2.7f * s, cy + 2.6f * s)
                canvas.drawRoundRect(rectF, 1.2f * s, 1.2f * s, fillPaint)
                // Relleno
                val pad = 1.6f * s
                val fillW = ((bw - pad * 2) * level / 100f).coerceAtLeast(if (level > 0) 2f * s else 0f)
                fillPaint.color = accent
                rectF.set(bx + pad, by + pad, bx + pad + fillW, by + bh - pad)
                canvas.drawRoundRect(rectF, 2.2f * s, 2.2f * s, fillPaint)
                // Porcentaje contrastado
                val lightBg = (Color.red(accent) * 0.299 + Color.green(accent) * 0.587 + Color.blue(accent) * 0.114) > 150
                textPaint.color = if (level >= 45) (if (lightBg) Color.BLACK else Color.WHITE) else tintColor
                textPaint.textSize = 8.4f * s
                val ty = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                val sym = chargingSuffix()
                canvas.drawText(if (charging) "$level$sym" else "$level", bx + bw / 2f, ty, textPaint)
            }
            3 -> { // Solo texto
                textPaint.color = accent
                textPaint.textSize = 12f * s
                val ty = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                val base = if (hidePercent) "$level" else "$level%"
                val txt = if (charging) "$base${chargingSuffix()}" else base
                canvas.drawText(txt, cx, ty, textPaint)
            }
            4 -> { // Barra delgada + porcentaje
                val barW = 20f * s
                val barH = 4.5f * s
                val bx = 1f * s
                val by = cy - barH / 2f
                fillPaint.color = dimColor
                rectF.set(bx, by, bx + barW, by + barH)
                canvas.drawRoundRect(rectF, barH / 2f, barH / 2f, fillPaint)
                fillPaint.color = accent
                rectF.set(bx, by, bx + barW * (level / 100f), by + barH)
                canvas.drawRoundRect(rectF, barH / 2f, barH / 2f, fillPaint)
                textPaint.color = tintColor
                textPaint.textSize = 10f * s
                val ty = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                val sym = chargingSuffix()
                val base = if (hidePercent) "$level" else "$level%"
                val txt = if (charging) "$base$sym" else base
                val txOffset = (if (hidePercent) 9.5f else 13.5f) + (if (charging && sym.isNotEmpty()) 3f else 0f)
                canvas.drawText(txt, bx + barW + txOffset * s, ty, textPaint)
            }
            5 -> { // Circulo relleno
                val r = 8.2f * s
                fillPaint.color = accent
                canvas.drawCircle(cx, cy, r, fillPaint)
                val lightBg = (Color.red(accent) * 0.299 + Color.green(accent) * 0.587 + Color.blue(accent) * 0.114) > 150
                textPaint.color = if (lightBg) Color.BLACK else Color.WHITE
                textPaint.textSize = 7.8f * s
                val ty = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("$level", cx, ty, textPaint)
            }
        }
    }
}
