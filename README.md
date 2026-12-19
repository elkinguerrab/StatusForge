# StatusForge

Xposed / LSPosed / Vector module to customize the status bar and Quick Settings on **Motorola Edge 70 Fusion (Android 17)**.

> **Fork & Android 17 port** adapted from the open-source [BetterBar](https://github.com/SoyBeanMilkx/BetterBar) project (originally made for Flyme OS), rewritten for AOSP / Motorola modern SystemUI pipeline.

---

## English

### Features
- **Hide Status Bar** & **Hide Status Bar Clock**
- **Hide Notification Icons**, **Wi-Fi**, **Mobile Data**, **Battery**
- **Hide Carrier Name** (`ShadeCarrierGroup`, `ShadeCarrier`, `CarrierText`, `OperatorNameView`)
- **Hide Privacy Indicators** (green dot & Quick Settings pill via `PrivacyItemController` + `ComposeOngoingPrivacyChip`)
- **Hide Quick Settings Date** & **Hide Quick Settings Clock**
- **Hide Individual System Icons:** Hotspot, Vibrate (`volume`), Bluetooth, VPN, Airplane, Alarm, Volume, Mute, Data Saver, Rotate Lock
- **Clock Customization:** Move Clock to Right, Bold Clock, Date Format (`18 DIC 26`), 12h AM/PM, Clean Continuous Font Size Slider (`ORIGINAL` / `10–22 sp`)
- **Double-Tap Status Bar to Sleep**
- **Quick Reboot Dialog:** Restart SystemUI or Reboot Device (requires Magisk root)
- **Multi-language (EN / ES):** Follows device language or pick directly inside the app (`AUTO` | `EN` | `ES`)
- **Modern Forge Orange UI:** White cards, orange accents (`#E66A00`), green/red animated `ON/OFF` switches & **`ACTIVE` / `INACTIVE`** header badge

### Requirements
- Root access (**Magisk**)
- **LSPosed / Vector** ([JingMatrix/Vector](https://github.com/JingMatrix/Vector))
- Tested on **Motorola Edge 70 Fusion** (`XT2605-4`) running **Android 17** (`A171WEH.36-31`)

### Installation
1. Download `StatusForge-5.1-moto-a17.apk` from [Releases](../../releases).
2. Install it on your device.
3. Open **Vector / LSPosed**, enable **StatusForge** (`com.elkin.statusforge`), and select **System UI (`com.android.systemui`)** in scope.
4. Open **StatusForge**, toggle the options you want, and tap the floating refresh button to restart SystemUI.

### Disclaimer
Use at your own risk. Always keep Magisk/LSPosed safe mode or ADB access handy in case a SystemUI hook fails on a different ROM or Android version.

### Credits
- Original open-source base: [SoyBeanMilkx/BetterBar](https://github.com/SoyBeanMilkx/BetterBar)
- Android 17 / Motorola port & redesign: **Elkin** (`elkinguerrab`)

### Feedback
Found a bug or want a feature? Open an [Issue](../../issues)!

---

## Español

### Funciones
- **Ocultar barra de estado** y **ocultar reloj en barra de estado**
- **Ocultar iconos de notificaciones**, **Wi-Fi**, **datos móviles** y **batería**
- **Ocultar operador** en ajustes rápidos y en la parte inferior del panel
- **Ocultar punto verde** y píldora de privacidad en ajustes rápidos (`PrivacyItemController` + `ComposeOngoingPrivacyChip`)
- **Ocultar fecha y reloj en ajustes rápidos**
- **Ocultar iconos individuales:** Hotspot, Vibración (`volume`), Bluetooth, VPN, Modo avión, Alarma, Volumen, Silencio, Ahorro de datos, Bloqueo de rotación
- **Personalización del reloj:** Mover a la derecha, Negrita, Fecha (`18 DIC 26`), AM/PM, Tamaño continuo sin puntos (`ORIGINAL` / `10–22 sp`)
- **Doble toque en la barra para bloquear**
- **Diálogo de reinicio:** Reiniciar SystemUI o reiniciar el dispositivo (requiere root en Magisk)
- **Multiidioma (EN / ES):** Selector dentro de la app (`AUTO` | `EN` | `ES`)
- **Tema naranja forja con tarjetas blancas:** Interruptores animados `ON/OFF` (verde/rojo) y etiqueta **`ACTIVADO` / `DESACTIVADO`**

### Instalación
1. Descarga `StatusForge-5.1-moto-a17.apk` desde [Releases](../../releases).
2. Instálala en tu teléfono.
3. Abre **Vector / LSPosed**, activa **StatusForge** (`com.elkin.statusforge`) y marca **UI del sistema (`com.android.systemui`)**.
4. Abre **StatusForge**, activa las opciones deseadas y pulsa el botón flotante para reiniciar SystemUI.

### Créditos y comentarios
- Basado en [SoyBeanMilkx/BetterBar](https://github.com/SoyBeanMilkx/BetterBar) (código abierto).
- Adaptación a Android 17 / Motorola y rediseño por **Elkin** (`elkinguerrab`).
- ¿Sugerencias o errores? Abre un [Issue](../../issues).
