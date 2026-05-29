# 🔧 Guía de Modificación de Apps Android (Smali Modding)

> Flujo completo: extracción → decompilación → análisis → modificación → compilación → instalación

---

## 📋 Índice

1. [Requisitos](#1-requisitos)
2. [Fase 1: Extracción del APK](#2-fase-1-extracción-del-apk)
3. [Fase 2: Decompilación](#3-fase-2-decompilación)
4. [Fase 3: Análisis y Modificación (Prompts IA)](#4-fase-3-análisis-y-modificación-prompts-ia)
5. [Fase 4: Recompilación, Firma e Instalación](#5-fase-4-recompilación-firma-e-instalación)
6. [Notas y Troubleshooting](#6-notas-y-troubleshooting)

---

## 1. Requisitos

### Herramientas necesarias

| Herramienta | Uso | Descarga |
|---|---|---|
| **ADB** | Extraer APK del dispositivo | Android SDK Platform Tools |
| **APKEditor** | Fusionar split APKs en uno solo | [github.com/nicehash/APKEditor](https://github.com/nicehash/APKEditor) |
| **apktool** | Decompilar/recompilar smali | [apktool.org](https://apktool.org/) |
| **uber-apk-signer** | Firmar el APK modificado | [github.com/nicehash/uber-apk-signer](https://github.com/nicehash/uber-apk-signer) |
| **VS Code** | Editor para análisis con IA (Copilot) | [code.visualstudio.com](https://code.visualstudio.com/) |
| **Java JDK** | Requerido por apktool y signer | Oracle / OpenJDK |

### Estructura de trabajo recomendada

```
C:\LAB_ANDROID\NombreProyecto\
├── apktool.jar
├── APKEditor-1.4.7.jar
├── uber-apk-signer.jar
├── SPLITS/                  ← APKs extraídos del dispositivo
│   ├── base.apk
│   └── config.arm64.apk
├── App_Monolitica.apk       ← APK fusionado (un solo archivo)
├── Proyecto_Mod/            ← Código decompilado (workspace VS Code)
└── App_Final_Signed.apk     ← APK modificado y firmado
```

---

## 2. Fase 1: Extracción del APK

### Paso 1 — Obtener la ruta del APK instalado

```cmd
adb shell pm path <paquete>
```

**Ejemplo:**
```cmd
adb shell pm path com.newreading.goodreels
```

**Salida típica:**
```
package:/data/app/~~XXXXX==/com.newreading.goodreels-XXXXX==/base.apk
package:/data/app/~~XXXXX==/com.newreading.goodreels-XXXXX==/split_config.arm64_v8a.apk
```

> **Nota:** Si aparecen múltiples líneas (`base.apk` + `split_*.apk`), la app usa **Split APKs** y necesitarás fusionarlos.

### Paso 2 — Descargar los APKs al PC

```cmd
mkdir SPLITS

adb pull <ruta_base.apk> SPLITS/base.apk
adb pull <ruta_split.apk> SPLITS/config.arm64.apk
```

**Ejemplo:**
```cmd
adb pull /data/app/~~VH7BcL2oBAQw5HMYbptB0A==/com.newreading.goodreels-XDg6GBiy0P6HJd_pxYQxTg==/base.apk SPLITS/base.apk
adb pull /data/app/~~VH7BcL2oBAQw5HMYbptB0A==/com.newreading.goodreels-XDg6GBiy0P6HJd_pxYQxTg==/split_config.arm64_v8a.apk SPLITS/config.arm64.apk
```

### Paso 3 — Fusionar Split APKs en uno solo

```cmd
java -jar APKEditor-1.4.7.jar m -i SPLITS -o App_Monolitica.apk
```

> Si la app solo tiene un `base.apk` sin splits, puedes saltar este paso y usar directamente `base.apk`.

---

## 3. Fase 2: Decompilación

### Decompilar el APK a Smali

```cmd
java -jar apktool.jar d App_Monolitica.apk -o Proyecto_Mod
```

Esto genera la estructura del proyecto:

```
Proyecto_Mod/
├── AndroidManifest.xml      ← Manifest de la app
├── apktool.yml              ← Config de apktool
├── assets/                  ← Recursos estáticos
├── lib/                     ← Librerías nativas (.so)
├── res/                     ← Recursos (layouts, drawables, strings)
├── smali/                   ← Código Smali (classes.dex)
├── smali_classes2/          ← classes2.dex
├── smali_classes3/          ← classes3.dex
└── ...                      ← Más dex según la app
```

### Abrir en VS Code

```cmd
code Proyecto_Mod
```

> A partir de aquí se trabaja con el asistente IA (GitHub Copilot) en VS Code para analizar y modificar el código smali.

---

## 4. Fase 3: Análisis y Modificación (Prompts IA)

> **Cómo usar:** Abre el chat de Copilot en VS Code (Agent mode), copia el prompt y pégalo. El workspace debe ser el directorio decompilado.
>
> **Orden recomendado:** Primero la Opción A (VIP). Si no funciona (pantalla negra, error de servidor), revertir todo y pasar a Opción B (Anuncios). Opción C (firma/detección) solo si la app detecta la modificación.

---

### 🔓 OPCIÓN A — Premium/VIP Permanente

**Cuándo usar:** Para desbloquear contenido simulando usuario VIP/Premium.

**⚠️ Riesgo:** Medio-Alto. Si el servidor valida el VIP, la app puede crashear o quedarse cargando. Si pasa eso, revertir todo y usar Opción B.

```
Estoy modificando una app Android decompilada en Smali. Quiero activar
premium/VIP permanente.

Necesito encontrar y modificar los métodos que verifican el estado
VIP/Premium para que siempre retornen true.

Ayúdame a:
1. Buscar en los archivos smali todos los métodos que contengan:
   isVip|isMember|isPremium|getVipStatus|isSubscribed|isPaid|getMemberType
2. Leer cada método encontrado para entender qué retorna (boolean, int, String)
3. Presentarme una tabla con los cambios propuestos ANTES de modificar
4. Tras mi confirmación, modificar cada método para retornar el valor premium

Reglas:
- Solo cambios de VIP/Premium, no tocar anuncios ni UI
- Si retorna boolean: const/4 v0, 0x1 → return v0
- Si retorna int: retornar el valor que represente premium
- Si retorna String: retornar "vip" o "premium" según contexto
- Respetar .locals (mínimo 1 si se usa v0)
```

---

### 📺 OPCIÓN B — Saltar Anuncios para Desbloqueo

**Cuándo usar:** La app desbloquea contenido viendo anuncios. Quieres saltarlos y quitar el límite diario.

**⚠️ Riesgo:** Bajo-Medio. Los callbacks de ads suelen ser client-side.

```
Estoy modificando una app Android decompilada en Smali. La app permite
desbloquear episodios viendo anuncios. Quiero: (1) saltar el video del
anuncio, y (2) eliminar el límite diario.

Ayúdame a:

1. IDENTIFICAR el SDK de ads usado. Buscar en smali:
   MaxRewardedAdListener|RewardedAdCallback|RewardedVideoListener|
   IUnityAdsShowListener|earnedReward|onRewarded|onAdCompleted

2. TRAZAR el flujo completo: botón de desbloqueo → llamada al SDK de ads
   → callback de recompensa → llamada API al servidor. Necesito entender
   toda la cadena para saber dónde cortar.

3. VERIFICAR si hay validación S2S (server-to-server) del anuncio:
   Buscar: s2s|serverSideVerification|impression_id|transaction_id

4. BUSCAR el límite diario:
   dayLimit|dailyLimit|dayViewed|remainCount|watchCount|maxFree

5. PRESENTARME el análisis completo antes de tocar nada:
   - Diagrama del flujo (botón → ad → callback → API)
   - ¿Hay S2S? Sí/No
   - ¿Dónde está el límite diario?
   - Plan de modificación

6. Tras mi confirmación, aplicar:
   - Ad-skip: reemplazar la llamada show() del SDK por invocación directa
     al callback de recompensa (earnedReward/onRewarded) con los
     parámetros que el SDK pasaría normalmente
   - Límite diario: neutralizar las comparaciones que bloquean cuando
     se alcanza el máximo (nop o goto)

Reglas:
- El objeto listener/callback DEBE ser el que ya existe en el método
- No crear registros nuevos sin incrementar .locals
- Una modificación a la vez, verificar que compile
```

---

### 🛡️ OPCIÓN C — Firma MD5/SHA + Detección de Mod

**Cuándo usar:** Después de aplicar Opción A o B, si la app da error de red, se cierra, o redirige a Play Store. También si hay errores HTTP por firma inválida.

**⚠️ Riesgo:** Bajo. Son protecciones client-side.

```
Estoy modificando una app Android decompilada en Smali. Después de
modificar el APK la app da error de red o redirige a Play Store.
Necesito parchear la verificación de firma y detección de modificación.

Ayúdame a:

1. FIRMA/MD5 — Buscar métodos que calculen hashes para autenticación HTTP:
   MessageDigest|MD5|SHA-256|SHA256|getSignatures|GET_SIGNING_CERTIFICATES|
   signature|checksum|sign
   Identificar si algún hash se usa en headers HTTP (interceptores OkHttp).
   Si encuentras el hash hardcodeado original, dime cuál es.

2. PLAY STORE / ANTI-TAMPER — Buscar:
   "play.google.com"|"market://"|"com.android.vending"|
   getInstallerPackageName|getInstallSourceInfo|
   IntegrityManager|SafetyNetClient

3. PRESENTARME lo encontrado y el plan. Tras mi confirmación:
   - Hash MD5/SHA: hardcodear el valor original para que la firma
     siempre sea válida, o hacer que el método retorne el hash esperado
   - Play Store redirect: desactivar con return-void
   - Verificación de instalador: retornar "com.android.vending"
   - Si la protección está en código nativo (.so), indicarlo — no se
     puede parchear desde smali
```

---

### 🔀 Uso Combinado

```text
1° → OPCIÓN A (VIP)          ← Probar primero, es lo más limpio
       ↓ si no funciona (servidor valida) → revertir TODO
2° → OPCIÓN B (Anuncios)     ← Mayor probabilidad de éxito
3° → OPCIÓN C (Firma/MD5)    ← Aplicar si hay errores de red post-mod
```

> **Si una modificación causa pantalla negra o carga infinita:** el servidor
> está validando. Revertir, decompilar desde el APK original limpio, y
> probar la siguiente opción.

---

## 5. Fase 4: Recompilación, Firma e Instalación

### Paso 1 — Recompilar el APK

```cmd
java -jar apktool.jar b Proyecto_Mod -o App_Modificada.apk
```

> Si hay errores de compilación, revisar los cambios smali (errores de sintaxis, registros mal usados, etc.)

### Paso 2 — Firmar el APK

**Opción A — uber-apk-signer (recomendado, más simple):**
```cmd
java -jar uber-apk-signer.jar --apks App_Modificada.apk
```
Genera: `App_Modificada-aligned-debugSigned.apk`

**Opción B — Keystore manual (jarsigner):**
```cmd
:: Crear keystore (solo la primera vez)
keytool -genkey -v -keystore debug.keystore -alias key0 -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname "CN=Debug"

:: Firmar
jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 -keystore debug.keystore -storepass android -keypass android App_Modificada.apk key0
```

### Paso 3 — Desinstalar versión original

```cmd
adb uninstall <paquete>
```

**Ejemplo:**
```cmd
adb uninstall com.newreading.goodreels
```

> **⚠️ Obligatorio:** La firma es diferente, no se puede instalar encima de la original. Hay que desinstalar primero (se pierden datos de la app).

### Paso 4 — Instalar APK modificado

```cmd
adb install App_Modificada-aligned-debugSigned.apk
```

**Salida esperada:**
```
Performing Streamed Install
Success
```

---

## 6. Notas y Troubleshooting

### Problemas comunes

| Problema | Causa probable | Solución |
|---|---|---|
| App se queda en pantalla negra/cargando | Modificación rompió la validación del servidor | Revertir cambios, decompilar APK original limpio |
| Error al compilar con apktool | Sintaxis smali incorrecta | Revisar el patch: registros, tipos, etiquetas |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Firma diferente, app original instalada | `adb uninstall <paquete>` primero |
| `INSTALL_FAILED_VERIFICATION_FAILURE` | Play Protect bloquea la instalación | Desactivar Play Protect temporalmente |
| App cierra inmediatamente (crash) | Patch corrupto o registro smali mal usado | Revisar logcat: `adb logcat -s AndroidRuntime` |
| Redirige a Play Store | App tiene anti-tamper / verificación de firma | Usar OPCIÓN C |

### Comando útil para debug

```cmd
:: Ver crashes en tiempo real
adb logcat -s AndroidRuntime | grep -A 5 "FATAL"

:: Ver logs de la app específica
adb logcat --pid=$(adb shell pidof <paquete>)
```

### Regla de oro

> **Siempre trabajar sobre una decompilación limpia del APK original.**
> Si algo sale mal, decompilar de nuevo desde `App_Monolitica.apk` y
> aplicar solo los patches que funcionan. Nunca acumular cambios sobre
> un proyecto que ya tiene modificaciones fallidas.

---

## Comandos Rápidos — Resumen

```cmd
:: === EXTRACCIÓN ===
adb shell pm path <paquete>
adb pull <ruta_apk> SPLITS/base.apk
java -jar APKEditor-1.4.7.jar m -i SPLITS -o App_Monolitica.apk

:: === DECOMPILACIÓN ===
java -jar apktool.jar d App_Monolitica.apk -o Proyecto_Mod

:: === (Abrir en VS Code, aplicar prompts de IA) ===
code Proyecto_Mod

:: === RECOMPILACIÓN + FIRMA + INSTALACIÓN ===
java -jar apktool.jar b Proyecto_Mod -o App_Modificada.apk
java -jar uber-apk-signer.jar --apks App_Modificada.apk
adb uninstall <paquete>
adb install App_Modificada-aligned-debugSigned.apk
```
