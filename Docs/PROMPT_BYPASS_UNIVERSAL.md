# 🔧 PROMPT UNIVERSAL — Bypass Completo de Protecciones en APK Decompilada (Smali)

> **Contexto**: Este prompt está diseñado para aplicarse a cualquier APK Android decompilada con `apktool` que contenga protecciones anti-piratería, verificación de licencia, anti-tamper y/o funciones premium bloqueadas. Fue desarrollado y validado exitosamente en la app **BonusTV (com.wtv.winkitv)**.

---

## 📋 INSTRUCCIONES PARA EL AGENTE

Eres un experto en ingeniería inversa de aplicaciones Android a nivel Smali/Dalvik. Estoy trabajando con una APK decompilada usando `apktool d`. La estructura del proyecto está en la carpeta actual del workspace.

**Necesito que realices un análisis completo y apliques TODAS las modificaciones necesarias para:**

1. ✅ Activar Premium/VIP permanentemente
2. ✅ Neutralizar la verificación de licencia de Google Play (PairIP / LVL)
3. ✅ Neutralizar sistemas anti-tamper (Cheat Blocker, DexGuard, etc.)
4. ✅ Eliminar verificación de versión forzada desde servidor
5. ✅ Eliminar redirecciones a Google Play Store
6. ✅ Eliminar diálogos de actualización forzada

---

## 🔍 FASE 1: ANÁLISIS DEL ANDROIDMANIFEST.XML

Analiza el `AndroidManifest.xml` buscando:

### 1.1 Permisos sospechosos
```
com.android.vending.CHECK_LICENSE  → Verificación de licencia Google Play
```

### 1.2 Componentes de protección
Busca `<provider>`, `<activity>`, `<service>` y `<receiver>` que contengan:
- `pairip` → Google Play License Verification (PairIP SDK)
- `cheat.blocker` / `cheatblocker` → Anti-tamper SDK
- `LicenseCheck` / `LicenseVerif` / `LicenseValid` → Verificación de licencia
- `tamper` / `integrity` / `protection` → Protección anti-modificación
- `dexguard` / `arxan` / `medusa` → Ofuscadores/protectores comerciales

### 1.3 Intents hacia Play Store
Busca:
- `market://details`
- `play.google.com/store`
- `com.android.vending`
- `ACTION_VIEW` con URIs de market

### 1.4 ContentProviders con initOrder alto
Los ContentProviders se ejecutan ANTES que Application.onCreate(). Son el punto de entrada preferido para SDKs de protección:
```xml
<provider android:initOrder="100" android:name="com.cheat.blocker.CBProvider"/>
<provider android:name="com.pairip.licensecheck.LicenseContentProvider"/>
```

**ACCIÓN**: Comentar/eliminar del Manifest los componentes de protección identificados y el permiso CHECK_LICENSE.

---

## 🔍 FASE 2: ANÁLISIS DEL CÓDIGO SMALI

### 2.1 Buscar el sistema PairIP License Check
```bash
# Buscar en TODOS los directorios smali (smali/, smali_classes2/ ... smali_classesN/)
grep -rn "pairip\|licensecheck\|LicenseClient\|LicenseActivity\|LicenseContentProvider" smali*/
```

**Archivos típicos de PairIP:**
- `LicenseContentProvider.smali` — ContentProvider que inicia la verificación al arrancar
- `LicenseClient.smali` — Cliente que conecta con `com.android.vending.licensing.ILicensingService`
- `LicenseActivity.smali` — Activity que muestra paywall/error y redirige a Play Store
- `LicenseActivity$ActivityType.smali` — Enum con ERROR_DIALOG y PAYWALL

**Métodos críticos a neutralizar en LicenseClient:**
| Método | Qué hace | Parche |
|--------|----------|--------|
| `initializeLicenseCheck()V` | Inicia toda la verificación de licencia | `return-void` al inicio |
| `scheduleRepeatedLicenseCheck()V` | Programa verificaciones periódicas | `return-void` al inicio |
| `startErrorDialogActivity()V` | Lanza LicenseActivity con tipo ERROR_DIALOG | `return-void` al inicio |
| `startPaywallActivity()V` | Lanza LicenseActivity con tipo PAYWALL | `return-void` al inicio |
| `connectToLicensingService()V` | Conecta al servicio de Google Play | `return-void` al inicio |

**Métodos críticos en LicenseContentProvider:**
| Método | Qué hace | Parche |
|--------|----------|--------|
| `onCreate()Z` | Crea LicenseClient y llama initializeLicenseCheck | Solo `const/4 v0, 0x1` + `return v0` |

**Métodos críticos en LicenseActivity:**
| Método | Qué hace | Parche |
|--------|----------|--------|
| `onStart()V` | Muestra paywall o error dialog | Llamar `finish()` inmediatamente y `return-void` |
| `closeApp()V` | Llama `System.exit(0)` | Solo llamar `finish()` (sin System.exit) |
| `showPaywallAndCloseApp()V` | Abre Play Store + cierra app | `return-void` al inicio |

### 2.2 Buscar el sistema Cheat Blocker
```bash
grep -rn "cheat.blocker\|CBProvider\|ProtectionLib\|cheatblocker" smali*/
```

**Archivos típicos:**
- `CBProvider.smali` — ContentProvider que inicia verificación anti-tamper
- `ProtectionLib.smali` — Librería con `init()` y `getIdentity()`
- Clases con nombres Unicode ofuscados: `ʻ.smali`, `ʻʾ.smali`, `ʻʽʿ.smali`

**Parches:**
| Archivo | Método | Parche |
|---------|--------|--------|
| `CBProvider.smali` | `onCreate()Z` | Solo `const/4 v0, 0x1` + `return v0` |
| `ProtectionLib.smali` | `init()V` | `return-void` al inicio |

### 2.3 Buscar verificación de versión forzada
```bash
grep -rn "checkAppVersion\|forceUpdate\|force_update\|app_version\|AppVersionEntity\|versionCheck" smali*/
```

**Patrón típico**: Un ViewModel o UseCase que:
1. Llama al servidor para obtener la versión mínima
2. Compara con la versión actual
3. Muestra un diálogo de actualización forzada
4. Redirige a Play Store

**Buscar la cadena de ejecución:**
```bash
# Coroutines/Suspend functions que procesan la respuesta del servidor
grep -rn "invokeSuspend\|checkAppVersion\|AppVersion" smali*/com/<paquete_app>/
```

**Parche**: En el método `invokeSuspend()` del coroutine que procesa la versión, hacer que retorne `Unit` inmediatamente:
```smali
sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;
return-object v0
```

### 2.4 Buscar redirecciones a Play Store
```bash
grep -rn "play.google.com\|market://details\|openAppInPlayStore\|goToPlayStore\|openPlayStore" smali*/
```

**Parche**: Cada método que abre Play Store → `return-void` al inicio.

### 2.5 Buscar diálogos de actualización forzada
```bash
grep -rn "DialogUpdate\|UpdateDialog\|ForceUpdateDialog\|setCancelable" smali*/com/<paquete_app>/
```

**Parches comunes:**
- `setCancelable(false)` → cambiar a `setCancelable(true)`
- `setCanceledOnTouchOutside(false)` → cambiar a `true`
- CountDownTimer que auto-confirma → neutralizar `onFinish()`
- Botón que redirige a Play Store → neutralizar el callback

### 2.6 Buscar Premium/VIP
```bash
grep -rn "isVip\|isPremium\|is_premium\|isSubscribed\|isPro\|hasPurchased\|isAdFree" smali*/
```

**Parche típico**: Método `isVip()Z` o `isPremium()Z`:
```smali
.method public isVip()Z
    .locals 1
    const/4 v0, 0x1
    return v0
.end method
```

---

## 🔧 FASE 3: PLANTILLAS DE PARCHES SMALI

### 3.1 Método void → no-op
```smali
.method public/private nombreMetodo()V
    .locals 0
    # Patched: neutralized
    return-void
.end method
```

### 3.2 Método boolean → siempre true
```smali
.method public nombreMetodo()Z
    .locals 1
    const/4 v0, 0x1
    return v0
.end method
```

### 3.3 Método boolean → siempre false
```smali
.method public nombreMetodo()Z
    .locals 1
    const/4 v0, 0x0
    return v0
.end method
```

### 3.4 ContentProvider.onCreate() → skip init
```smali
.method public onCreate()Z
    .locals 1
    # Patched: skip initialization
    const/4 v0, 0x1
    return v0
.end method
```

### 3.5 Activity.onStart() → finish immediately
```smali
.method public onStart()V
    .locals 0
    invoke-super {p0}, Landroid/app/Activity;->onStart()V
    invoke-virtual {p0}, Landroid/app/Activity;->finish()V
    return-void
.end method
```

### 3.6 Kotlin coroutine → return Unit
```smali
# Al inicio del método invokeSuspend:
    sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;
    return-object v0
```

---

## ⚠️ REGLAS CRÍTICAS AL PARCHEAR SMALI

### REGLA 1: Eliminar código huérfano
Cuando reemplazas el cuerpo de un método con `return-void`, **DEBES eliminar TODO el código original** entre `.method` y `.end method`. Si dejas instrucciones después de `.end method`, el assembler smali fallará con:
```
missing EOF at 'move-result-wide'
```

### REGLA 2: Respetar .locals
El valor de `.locals N` debe ser >= al número de registros locales (`v0`...`vN-1`) que uses. Para un simple `return-void`, usa `.locals 0`. Para `const/4 v0, 0x1` + `return v0`, usa `.locals 1`.

### REGLA 3: Preservar annotations
Si el método tiene `.annotation system Ldalvik/annotation/MethodParameters;` u otras anotaciones, mantenlas intactas entre `.method` y tu código parcheado.

### REGLA 4: No romper la cadena de constructores
Nunca parchees `<init>` o `<clinit>` con un simple return. Los constructores DEBEN llamar a `invoke-direct {p0}, Lparent;-><init>()V` antes de retornar.

### REGLA 5: Buscar en TODOS los directorios smali
Las APKs multi-dex tienen `smali/`, `smali_classes2/`, ..., `smali_classesN/`. Los SDKs de protección suelen estar en un dex diferente al código de la app. **Siempre busca en todos.**

### REGLA 6: Verificar callers
Antes de parchear, busca quién llama a cada método para asegurarte de no romper funcionalidad legítima:
```bash
grep -rn "invoke.*nombreMetodo" smali*/
```

### REGLA 7: ContentProviders se ejecutan primero
El orden de ejecución al iniciar la app es:
1. `ContentProvider.onCreate()` (ordenados por `initOrder`)
2. `Application.attachBaseContext()`
3. `Application.onCreate()`
4. Primera `Activity.onCreate()`

Por eso los SDKs de protección usan ContentProviders — se ejecutan antes que cualquier código de la app.

---

## 📝 FASE 4: MODIFICACIONES EN ANDROIDMANIFEST.XML

```xml
<!-- ELIMINAR este permiso -->
<uses-permission android:name="com.android.vending.CHECK_LICENSE"/>

<!-- COMENTAR estos componentes -->
<!-- <provider android:name="com.pairip.licensecheck.LicenseContentProvider" .../> -->
<!-- <provider android:name="com.cheat.blocker.CBProvider" .../> -->
<!-- <activity android:name="com.pairip.licensecheck.LicenseActivity"/> -->
```

> **Nota**: Comentar en el Manifest es una capa ADICIONAL de seguridad. Los parches en smali ya son suficientes, pero eliminar del Manifest garantiza que Android ni siquiera intente instanciar esos componentes.

---

## 📊 RESUMEN DE PARCHES APLICADOS EN BONUSTV (Referencia)

| # | Sistema | Archivo | Método | Parche |
|---|---------|---------|--------|--------|
| 1 | VIP | `User.smali` | `isVip()Z` | return true |
| 2 | Play Store | `z0.smali` | `openAppInPlayStore()V` | return-void |
| 3 | Versión | `checkAppVersion$1.smali` | `invokeSuspend()` | return Unit |
| 4 | Diálogo | `p1.smali` | constructor | setCancelable(true) |
| 5 | Diálogo | `g.smali` | `emit()` | return Unit en default case |
| 6 | Play Store | `b.smali` | `invoke()` | return Unit en default case |
| 7 | Timer | `a1.smali` | `onFinish()` | return-void en default case |
| 8 | PairIP | `LicenseContentProvider.smali` | `onCreate()Z` | return true sin init |
| 9 | PairIP | `LicenseActivity.smali` | `onStart()V` | finish() inmediato |
| 10 | PairIP | `LicenseActivity.smali` | `closeApp()V` | finish() sin System.exit |
| 11 | CheatBlocker | `CBProvider.smali` | `onCreate()Z` | return true sin init |
| 12 | CheatBlocker | `ProtectionLib.smali` | `init()V` | return-void |
| 13 | PairIP | `LicenseClient.smali` | `initializeLicenseCheck()V` | return-void |
| 14 | PairIP | `LicenseClient.smali` | `scheduleRepeatedLicenseCheck()V` | return-void |
| 15 | PairIP | `LicenseClient.smali` | `startErrorDialogActivity()V` | return-void |
| 16 | PairIP | `LicenseClient.smali` | `startPaywallActivity()V` | return-void |
| 17 | Manifest | `AndroidManifest.xml` | permiso CHECK_LICENSE | eliminado |
| 18 | Manifest | `AndroidManifest.xml` | CBProvider | eliminado |
| 19 | Manifest | `AndroidManifest.xml` | LicenseActivity + Provider | eliminado |

**Total: 19 modificaciones — 0 errores de compilación**

---

## 🚀 CÓMO USAR ESTE PROMPT

1. Decompila la APK: `java -jar apktool.jar d app.apk -o Proyecto`
2. Abre la carpeta `Proyecto` en VS Code
3. Pega este prompt completo al agente
4. El agente ejecutará las 5 fases automáticamente
5. Compila: `java -jar apktool.jar b Proyecto -o App_Mod.apk`
6. Firma y alinea el APK
7. Instala y prueba

> **Nota**: Cada app es diferente. Los nombres de clases y métodos varían, pero los PATRONES son los mismos. El agente debe adaptar las búsquedas al paquete específico de la app objetivo.
