# 🔧 Guía de Modificación de Apps Android (Smali / Flutter / React Native)

> Flujo completo: extracción → decompilación → análisis → modificación → compilación → instalación

---

## 📋 Índice

1. [Requisitos](#1-requisitos)
2. [Fase 1: Extracción del APK](#2-fase-1-extracción-del-apk)
3. [Fase 2: Decompilación según tecnología](#3-fase-2-decompilación-según-tecnología)
4. [Fase 3: Análisis y Modificación (Prompts IA)](#4-fase-3-análisis-y-modificación-prompts-ia)
5. [Fase 4: Recompilación, Firma e Instalación](#5-fase-4-recompilación-firma-e-instalación)
6. [Notas y Troubleshooting](#6-notas-y-troubleshooting)

---

## 1. Requisitos

### Herramientas necesarias

| Herramienta | Uso | Descarga |
|---|---|---|
| **ADB** | Extraer APK del dispositivo | Android SDK Platform Tools |
| **APKEditor** | Fusionar split APKs en uno solo | [github.com/REAndroid/APKEditor](https://github.com/REAndroid/APKEditor) |
| **apktool** | Decompilar/recompilar smali | [apktool.org](https://apktool.org/) |
| **jadx** | Decompilación a Java/Kotlin legible | [github.com/skylot/jadx](https://github.com/skylot/jadx) |
| **blutter** | Decompilar apps Flutter (libapp.so) | [github.com/worawit/blutter](https://github.com/worawit/blutter) |
| **reFlutter** | Parchear snapshot Flutter para inspección | [github.com/ptswarm/reFlutter](https://github.com/ptswarm/reFlutter) |
| **Frida** | Hooking dinámico en runtime | [frida.re](https://frida.re/) |
| **uber-apk-signer** | Firmar el APK modificado | [github.com/patrickfav/uber-apk-signer](https://github.com/patrickfav/uber-apk-signer) |
| **VS Code** | Editor con soporte de agente IA | [code.visualstudio.com](https://code.visualstudio.com/) |
| **Java JDK 8+** | Requerido por apktool y signer | Oracle / OpenJDK |

### Identificar la tecnología de la app

Antes de decompilar, identifica cómo fue construida la app para saber qué herramientas usar:

```cmd
:: Descomprime el APK como ZIP y examina su contenido
:: App Smali/Java nativa → tiene clases .dex en la raíz
:: App Flutter         → tiene lib/arm64-v8a/libflutter.so + libapp.so
:: App React Native    → tiene assets/index.android.bundle
:: App Xamarin         → tiene assemblies/*.dll
:: App Unity           → tiene assets/bin/Data/Managed/*.dll
```

```
C:\NombreProyecto\
├── apktool.jar
├── APKEditor.jar
├── uber-apk-signer.jar
├── SPLITS/                  ← APKs extraídos del dispositivo
│   ├── base.apk
│   └── config.arm64.apk
├── App_Monolitica.apk       ← APK fusionado
├── Proyecto_Mod/            ← Código decompilado (workspace VS Code)
└── App_Final_Signed.apk     ← APK modificado y firmado
```

---

## 2. Fase 1: Extracción del APK

### Paso 1 — Obtener la ruta del APK instalado

```cmd
adb shell pm path com.zyhwplatform.shortplay
```

**Salida típica (Split APKs):**
```
package:/data/app/~~XXXXX==/com.ejemplo-XXXXX==/base.apk
package:/data/app/~~XXXXX==/com.ejemplo-XXXXX==/split_config.arm64_v8a.apk
```

### Paso 2 — Descargar los APKs al PC

```cmd
mkdir SPLITS
adb pull <ruta_base.apk> SPLITS/base.apk
adb pull <ruta_split.apk> SPLITS/config.arm64.apk
```

adb pull /data/app/~~fGHu5bAPTt_XWuveaIrgjw==/com.zyhwplatform.shortplay-Y4AAx0m9RUrs1b8w8-qaxA==/base.apk SPLITS/base.apk
adb pull /data/app/~~fGHu5bAPTt_XWuveaIrgjw==/com.zyhwplatform.shortplay-Y4AAx0m9RUrs1b8w8-qaxA==/split_config.arm64_v8a.apk SPLITS/config.arm64.apk
adb pull /data/app/~~fGHu5bAPTt_XWuveaIrgjw==/com.zyhwplatform.shortplay-Y4AAx0m9RUrs1b8w8-qaxA==/split_config.xxhdpi.apk SPLITS/config.xxhdpi.apk

### Paso 3 — Fusionar Split APKs

```cmd
java -jar APKEditor-1.4.7.jar m -i SPLITS -o App_Monolitica.apk
```

> Si solo hay `base.apk`, omite este paso.

---

## 3. Fase 2: Decompilación según tecnología

### Apps Smali / Java / Kotlin (nativas)

```cmd
java -jar apktool.jar d App_Monolitica.apk -o Proyecto_Mod
```

Estructura resultante:
```
Proyecto_Mod/
├── AndroidManifest.xml
├── smali/               ← Código principal
├── smali_classes2/
├── res/
└── assets/
```

También útil para lectura (no modifica, solo inspección):
```cmd
jadx -d Proyecto_Mod_Java App_Monolitica.apk
```

### Apps Flutter

Flutter compila todo el código Dart en un snapshot binario (`libapp.so`). No hay smali útil que modificar — el código está en la librería nativa.

```cmd
:: Extraer libapp.so del APK
:: (descomprimir APK como ZIP → lib/arm64-v8a/libapp.so)

:: Opción A — Análisis estático con blutter
blutter libapp.so output_dir
:: Genera: asm/ (ensamblador ARM64) + objs.txt (árbol de clases y métodos)

:: Opción B — Análisis + patch dinámico con reFlutter
:: (requiere recompilar el snapshot con reFlutter para habilitar inspección)
reFlutter <paquete>
```

> Para modificaciones en Flutter, la vía más práctica es **Frida** (hooking dinámico) en lugar de parchear el binario estáticamente. Los prompts de análisis aplican igual; la modificación resultante será un script Frida en lugar de un patch smali.

### Apps React Native

```cmd
:: El código JS está en:
Proyecto_Mod/assets/index.android.bundle

:: Desofuscar/formatear el bundle:
npx prettier --write index.android.bundle
:: o usar herramientas como react-native-decompiler
```

> El bundle es JavaScript (ofuscado). Se puede leer y modificar directamente en VS Code.

### Apps Xamarin / Unity

```cmd
:: Xamarin: los .dll están en assets/assemblies/
:: Usar dnSpy o ILSpy para decompilarlos a C#

:: Unity: los .dll están en assets/bin/Data/Managed/
:: Usar dnSpy o ILSpy para decompilarlos a C#
```

---

## 4. Fase 3: Análisis y Modificación (Prompts IA)

> **Cómo usar:** Abre el chat del agente IA en VS Code (modo Agent), pega el prompt completo. El agente analizará los archivos del workspace antes de proponer cambios. Confirma siempre antes de que aplique modificaciones.
>
> **Los prompts están diseñados para ser agnósticos a la tecnología.** El agente detectará si está viendo smali, Dart/Flutter (output de blutter), JavaScript (React Native), C# (Xamarin/Unity) o código nativo, y adaptará el análisis y las modificaciones al lenguaje correspondiente.
>
> **Orden recomendado:**
> ```
> 0° → OPCIÓN 0 (Exploración)      ← Siempre primero si no conoces la app
> 1° → OPCIÓN A (VIP/Premium)      ← Probar primero, más limpio
>        ↓ si falla (servidor valida) → revertir TODO
> 2° → OPCIÓN B (Anuncios)         ← Mayor probabilidad de éxito client-side
> 3° → OPCIÓN C (Recompensas)      ← Si hay sistema de puntos/monedas/energía
> 4° → OPCIÓN D (Firma/Anti-tamper)← Solo si hay errores de red o crash post-mod
> ```

---

### 🔍 OPCIÓN 0 — Exploración y Reconocimiento General

**Cuándo usar:** Siempre antes de cualquier modificación. Sirve para entender la arquitectura, tecnología, y vectores de ataque disponibles.

```
Eres un experto en ingeniería inversa de aplicaciones móviles. Tengo una
app decompilada en este workspace y necesito entenderla antes de planificar
cualquier modificación.

TAREA: Realiza un análisis exploratorio completo. Adapta tu análisis al
tipo de código que encuentres: puede ser smali (Java/Kotlin), código Dart
desensamblado (Flutter/blutter), JavaScript (React Native), C# (Xamarin/Unity)
u otro. Identifica primero el lenguaje/tecnología y ajusta la búsqueda.

1. TECNOLOGÍA Y ESTRUCTURA:
   - ¿Qué tecnología usa la app? (smali nativo, Flutter, React Native, Xamarin, Unity, híbrida)
   - Frameworks y librerías principales detectados
   - ¿Hay ofuscación de nombres? (clases tipo a.b.c, variables de un carácter)
   - Estructura de carpetas y archivos más relevantes

2. SISTEMA DE USUARIO Y AUTENTICACIÓN:
   - Clases, métodos o funciones relacionadas con sesión, perfil, cuenta, login
   - Cómo se almacena el estado del usuario (preferencias locales, base de datos, memoria, keychain)
   - Tokens, claims JWT, o identificadores de sesión: cómo se construyen y dónde se usan

3. SISTEMA DE MONETIZACIÓN:
   - SDKs de anuncios presentes y tipos (rewarded, interstitial, banner, offerwall)
   - Sistema de suscripción o compras in-app (qué librería gestiona las compras)
   - Moneda virtual, puntos, energía, o cualquier recurso interno cuantificable
   - Lógica de "desbloqueo" de contenido: ¿qué condición abre el acceso?

4. CONTROL DE ACCESO A CONTENIDO:
   - Funciones, métodos o flags que deciden si el usuario puede acceder a algo
   - ¿El control es puramente local (client-side) o depende de una respuesta del servidor?
   - Valores o estados que representan usuario gratuito vs. de pago

5. COMUNICACIÓN CON SERVIDOR:
   - URL base de la API o endpoints detectados (en strings, assets, configs)
   - ¿Se agregan headers de autenticación, firma, checksum o tokens a los requests?
   - Endpoints relacionados con validación de suscripción o estado premium

6. PROTECCIONES ANTI-MOD:
   - Verificación de firma del APK, detección de root, detección de emulador
   - Play Integrity / SafetyNet
   - Código en librerías nativas (.so) que no puede modificarse desde el código fuente
   - Cualquier mecanismo de auto-verificación de integridad

7. ENTREGA:
   Resumen ejecutivo con:
   - Tecnología confirmada
   - Vectores de modificación disponibles (qué se puede parchear y qué no)
   - Orden recomendado para abordar las modificaciones (de menor a mayor riesgo)
   - Advertencias sobre validaciones server-side detectadas
```

---

### 🔓 OPCIÓN A — Acceso Premium / VIP Permanente

**Cuándo usar:** Para desbloquear contenido o funciones simulando usuario de pago a nivel cliente.

**⚠️ Riesgo:** Medio-Alto. Si el servidor valida el estado, la app puede fallar. Revertir y usar Opción B si ocurre.

```
Eres un experto en ingeniería inversa de aplicaciones móviles. Tengo una
app decompilada en este workspace y quiero activar el acceso Premium/VIP
de forma permanente a nivel cliente.

IMPORTANTE: El código puede estar en smali (Java/Kotlin), Dart desensamblado
(Flutter/blutter), JavaScript (React Native), C# (Xamarin/Unity), u otro.
Detecta primero el lenguaje y adapta completamente tu análisis y las
modificaciones al paradigma correspondiente.

FASE 1 — ANÁLISIS (no modifiques nada todavía):

1. Busca en todo el workspace la lógica que determina si el usuario tiene
   acceso premium, VIP, suscripción activa, o plan de pago. No te limites
   a nombres de métodos; busca también por la LÓGICA:
   - Comparaciones de nivel de usuario (nivel 0 = free, nivel 1+ = premium)
   - Flags booleanos que habilitan o deshabilitan contenido
   - Strings que representen tipos de plan ("free", "basic", "pro", "vip", "gold")
   - Condiciones que bloquean funcionalidades para usuarios no pagos
   - Nombres orientativos (no excluyentes): isVip, isPremium, isMember,
     isSubscribed, isPaid, isProUser, hasPremiumAccess, getMemberLevel,
     getUserType, getPlanType, getSubscriptionStatus, hasFeature,
     checkAccess, canUseFeature, isEntitled, hasEntitlement,
     membershipType, subscriptionTier, accountType, userRole

2. Para cada caso encontrado, determina:
   - ¿Qué tipo de valor controla el acceso? (boolean, entero, string, enum, objeto)
   - ¿Cuál es el valor actual que representa usuario FREE?
   - ¿Cuál sería el valor que representa PREMIUM/VIP?
   - ¿La verificación es puramente local o hace una llamada al servidor?
   - ¿Otros métodos dependen del resultado de este? (trazado de dependencias)

3. Revisa también archivos de configuración, assets JSON/YAML, o strings
   de recursos que puedan contener flags de features o niveles de acceso
   hardcodeados.

4. Presenta los resultados en una tabla:
   Archivo | Función/Método | Tipo de valor | Valor FREE | Valor PREMIUM | Client-side (S/N)

FASE 2 — MODIFICACIÓN (solo tras tu confirmación):

5. Aplica los cambios adaptados al lenguaje del código:
   - Si es smali: modificar el cuerpo del método para retornar el valor premium
     directamente (const, return). Respetar .locals.
   - Si es Dart/Flutter: documentar el offset o símbolo para patch binario
     o script Frida que hookee el método y retorne el valor premium.
   - Si es JS (React Native): modificar la función en el bundle para que
     retorne true/el valor premium directamente.
   - Si es C# (Xamarin/Unity): modificar el IL del método con dnSpy o
     documentar el patch necesario.
   - Para cualquier otro caso: adaptar la modificación al paradigma detectado.

6. No tocar lógica de anuncios, UI, ni navegación. Solo la lógica de
   verificación de acceso premium.

7. Tras cada cambio, indicar exactamente qué se modificó y en qué archivo/línea.
```

---

Tiene sentido fusionarlos. La lógica central es la misma: hay un botón (sea "Ver anuncio", "Go", "Watch", "Collect") que lanza un ad, y el objetivo es cortocircuitar ese flujo para que la recompensa se entregue inmediatamente. Aquí el prompt unificado:

---

### 📺 OPCIÓN B — Saltar Anuncios (Desbloqueo de Contenido y Sistema de Recompensas)

**Cuándo usar:** La app requiere ver anuncios para desbloquear contenido, o tiene un sistema de tareas/misiones donde las recompensas (monedas, puntos, gemas, etc.) se obtienen viendo anuncios. El botón puede aparecer en distintos contextos: panel de desbloqueo de episodios, lista de tareas diarias, misiones, check-in, o cualquier otro lugar donde ver un ad otorgue algo.

**⚠️ Riesgo:** Bajo-Medio. Los callbacks de anuncios suelen ser client-side. Acciones como seguir en redes, leer artículos, o visitar páginas generalmente tienen validación server-side y no son parcheables desde el cliente — el agente las identificará y las omitirá del patch.

```
Eres un experto en ingeniería inversa de aplicaciones móviles. Tengo una
app decompilada en este workspace. La app usa anuncios de video como
mecanismo principal para otorgar valor al usuario. Esto puede aparecer
en dos contextos distintos o en ambos a la vez:

CONTEXTO 1 — DESBLOQUEO DE CONTENIDO:
Un botón que al presionarlo lanza un anuncio de video, y al completarlo
desbloquea contenido (episodio, capítulo, nivel, función premium, etc.).

CONTEXTO 2 — SISTEMA DE TAREAS/RECOMPENSAS:
Una lista de tareas o misiones donde cada ítem tiene un botón
(puede llamarse "Go", "Ver", "Watch", "Collect", "Reclamar", "+Monedas",
o cualquier variante) que al presionarlo lanza un anuncio de video,
y al completarlo otorga una recompensa cuantificable (monedas, puntos,
gemas, energía, tickets, etc.).

En ambos contextos el mecanismo es el mismo:
[Botón presionado] → [Se lanza anuncio de video] → [Usuario ve el video
completo] → [Callback de recompensa se dispara] → [Se otorga el valor]

El objetivo es: cuando el usuario presione cualquiera de estos botones,
la recompensa o el desbloqueo se entregue INMEDIATAMENTE, sin que se
muestre ni un segundo del video del anuncio.

IMPORTANTE: El código puede estar en smali, Dart (blutter), JavaScript,
C# u otro. Detecta el lenguaje y adapta el análisis completamente.
Otras acciones que no sean anuncios (leer artículos, seguir en redes,
visitar páginas, instalar apps) suelen tener validación server-side;
identifícalas pero NO las incluyas en el patch — solo documentarlas.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FASE 1 — ANÁLISIS (no modifiques nada todavía)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

1. IDENTIFICAR EL SDK DE ANUNCIOS:
   Busca la LÓGICA de inicialización, carga y reproducción de un ad
   rewarded, y su callback de finalización. No te limites a nombres exactos.
   SDKs y callbacks orientativos (no excluyentes):
   MaxRewardedAd, AppLovinSdk, RewardedAd, RewardedVideoAd,
   IUnityAdsShowListener, UnityAds, IronSource, LevelPlayRewardedAd,
   Vungle, AppodealRewardedCallback, AdColony, Pangle,
   onRewarded, earnedReward, onAdCompleted, onVideoCompleted,
   onUserEarnedReward, rewardUser, grantReward, rewardCallback,
   adFinished, videoAdFinished, watchCompleted

2. MAPEAR TODOS LOS PUNTOS DE ENTRADA (botones que lanzan anuncios):
   Busca todos los handlers de click/tap que desencadenan la reproducción
   de un ad. Pueden estar en:
   - Pantalla de desbloqueo de contenido (episodios, capítulos, niveles)
   - Lista de tareas o misiones diarias
   - Panel de recompensas o check-in
   - Botón flotante o banner de "gana monedas"
   - Cualquier otro lugar donde presionar algo lance un ad rewarded
   Para cada punto de entrada encontrado, identificar el handler exacto
   en el código.

3. TRAZAR EL FLUJO COMPLETO para cada punto de entrada:

   [Handler del botón]
        ↓
   [Llamada al SDK → show() o equivalente]
        ↓
   [El SDK reproduce el video]
        ↓
   [Callback de completado → onRewarded / earnedReward / equivalente]
        ↓
   [Función interna que otorga la recompensa o desbloquea el contenido]
        ↓
   [¿Llamada al servidor para confirmar? → S2S]

4. IDENTIFICAR EL PUNTO DE CORTOCIRCUITO para cada flujo:
   El objetivo es reemplazar la llamada show() del SDK por una invocación
   directa al callback de recompensa, usando el objeto listener/callback
   que ya existe en ese scope. Estrategias según lo encontrado:

   a) CALLBACK DIRECTO: Reemplazar show() por la llamada directa al
      método de callback (onRewarded, earnedReward, etc.) con los
      parámetros que el SDK pasaría normalmente.

   b) FLAG/ESTADO: Si hay un flag de "ad completado" que habilita la
      entrega, establecerlo a true inmediatamente sin lanzar el SDK.

   c) CONDICIÓN DE COMPLETADO: Si hay una función isAdWatched() o
      hasCompletedAd(), hacer que retorne true para ese contexto.

5. DETECTAR VALIDACIÓN S2S:
   En cada flujo identificar si hay verificación server-side del anuncio:
   s2s, serverSideVerification, server_side, impression_id,
   transaction_id, verificationUrl, rewardVerif, adToken, adSignature,
   validateAd, confirmReward, rewardToken
   Si existe S2S: documentarlo y excluirlo del patch, no intentar
   parchearlo desde client-side.

6. IDENTIFICAR EL LÍMITE DE USOS (si existe):
   Busca lógica de contador con techo asociada a los anuncios:
   comparaciones "si contador >= máximo → deshabilitar botón",
   timestamps de reset, o cooldowns entre visualizaciones.
   Nombres orientativos: dayLimit, dailyLimit, remainCount, watchCount,
   maxWatch, viewedToday, todayCount, resetTime, nextResetTime, cooldown
   Determinar si el límite es local o se consulta al servidor.

7. PRESENTA EL ANÁLISIS COMPLETO antes de modificar:
   Para cada punto de entrada encontrado:
   - Contexto (desbloqueo de contenido / tarea de recompensa / otro)
   - Handler exacto en el código
   - SDK detectado y nombre del callback de recompensa
   - Flujo completo trazado paso a paso
   - Punto de cortocircuito recomendado y estrategia (a/b/c)
   - ¿Hay validación S2S? → Si sí: excluir del patch y documentar
   - Límite de usos detectado (local o server-side)
   - Viabilidad y riesgo estimado del patch

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FASE 2 — MODIFICACIÓN (solo tras tu confirmación)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

8. Para cada punto de entrada confirmado (sin S2S), aplica el
   cortocircuito adaptado al lenguaje del código:

   - Smali: en el método handler, localizar la llamada show() del SDK
     y reemplazarla por la invocación directa al método callback de
     recompensa. El objeto listener DEBE ser el que ya existe en el scope.
     Respetar .locals. No crear registros nuevos sin incrementar .locals.

   - JavaScript (React Native): en el bundle, modificar el handler para
     que llame directamente a la función de recompensa, omitiendo la
     inicialización y llamada al SDK.

   - Dart/Flutter: el patch debe hacerse vía Frida. Documentar el script
     necesario para interceptar el método show() y redirigir al callback.

   - C#  (Xamarin/Unity): modificar el IL del handler para invocar
     directamente la función de recompensa.

9. LÍMITE DE USOS (si se detectó uno local):
   - Comparación local: neutralizar la rama de bloqueo (nop, invertir
     condición, o forzar que siempre evalúe como "dentro del límite").
   - Lectura de almacenamiento local: hacer que retorne 0 siempre.
   - Si es server-side: documentarlo y no intentar parchearlo.

10. REGLAS CRÍTICAS:
    - El callback de recompensa debe invocarse con los parámetros exactos
      que normalmente recibiría (id de tarea, cantidad, tipo, etc.) para
      que el sistema lo procese como una entrega legítima.
    - No eliminar el botón ni su handler; solo modificar qué hace al presionarse.
    - Acciones que no son anuncios (leer artículos, seguir, visitar páginas):
      NO parchear, solo documentar por qué no son viables client-side.
    - Una modificación a la vez, verificar coherencia antes de continuar.
    - Si tras aplicar el patch la app crashea o no entrega la recompensa,
      revisar que los parámetros del callback sean correctos.

11. Tras cada cambio, indicar exactamente qué archivo, qué método,
    qué líneas se modificaron, y qué efecto tendrá al presionar el botón.
```

---


### 🛡️ OPCIÓN C — Parchear Firma, MD5/SHA y Anti-Tamper

**Cuándo usar:** Después de aplicar cualquier modificación, si la app da error de red, crash al inicio, muestra error de "versión inválida", o redirige a Play Store.

**⚠️ Riesgo:** Bajo. Son protecciones client-side en la mayoría de apps.

```
Eres un experto en ingeniería inversa de aplicaciones móviles. Después de
modificar el APK, la app presenta errores de red, crash al inicio, error
de integridad, o redirige a Play Store. Necesito identificar y neutralizar
las verificaciones de firma, integridad, y anti-tamper.

IMPORTANTE: Adapta el análisis al lenguaje del código encontrado (smali,
Dart/Flutter, JavaScript, C#, etc.). Algunas protecciones pueden estar en
librerías nativas (.so) que no son modificables desde el código fuente.

FASE 1 — ANÁLISIS (no modifiques nada todavía):

1. VERIFICACIÓN DE FIRMA DEL APK:
   Busca código que obtenga o valide la firma/certificado del paquete
   instalado. La lógica típica: obtener firma → hashearla o compararla
   con un valor esperado → bloquear si no coincide.
   Nombres orientativos: getSignatures, GET_SIGNING_CERTIFICATES,
   getSigningInfo, PackageInfo, Signature, CertificateFactory,
   certificateHash, signatureCheck, apkHash
   Si hay un hash original hardcodeado, extráelo.

2. HASHES EN REQUESTS HTTP:
   Busca código que calcule un hash y lo inserte en headers o parámetros
   de requests al servidor (para que el servidor valide la autenticidad
   del cliente). Lógica típica: tomar datos del APK o dispositivo →
   calcular MD5/SHA → insertar en header Authorization, X-Signature, etc.
   Nombres orientativos: MessageDigest, MD5, SHA-256, HmacSHA,
   checksum, sign, computeHash, generateToken, buildHeader, addSignature,
   Interceptor, addInterceptor, RequestInterceptor

3. VERIFICACIÓN DE ORIGEN DE INSTALACIÓN:
   Busca código que compruebe que la app fue instalada desde Play Store.
   Lógica típica: obtener nombre del instalador → comparar con
   "com.android.vending" → bloquear si no coincide.
   Nombres orientativos: getInstallerPackageName, getInstallSourceInfo,
   initiatingPackageName, installSource, marketInstall

4. ANTI-TAMPER E INTEGRIDAD:
   Busca verificaciones de integridad del binario o entorno de ejecución:
   IntegrityManager, StandardIntegrityManager, SafetyNetClient, attest,
   getDeviceAttestation, checkAppIntegrity, nativeCheckIntegrity,
   isRooted, detectRoot, RootBeer, isDebuggerConnected, detectMagisk,
   emulatorDetect, isEmulator, tamperCheck

5. PROTECCIONES EN CÓDIGO NATIVO:
   Identifica si alguna de las verificaciones anteriores llama a métodos
   nativos (.so). Si es así, indicarlo — no son modificables desde el
   código fuente y requieren Frida o parcheo del binario ELF.

6. PRESENTA lo encontrado:
   - Lista de protecciones detectadas, en qué archivos y qué valida cada una
   - Para cada una: plan de parche y viabilidad
   - Protecciones en .so: documentar para abordaje con Frida

FASE 2 — MODIFICACIÓN (solo tras tu confirmación):

7. Firma del APK: hacer que el método retorne siempre el hash/firma
   original (hardcodeado), eliminando el cálculo dinámico.

8. Hash en headers HTTP: hardcodear el valor esperado como constante,
   eliminando el cálculo dinámico que ahora fallaría por la firma cambiada.

9. Verificación de instalador: hacer que retorne "com.android.vending".

10. Redirección a Play Store: reemplazar el Intent con return-void o
    eliminar la llamada.

11. SafetyNet / Play Integrity: mockear el callback de éxito o retornar
    un resultado positivo. Si es nativo, documentar para Frida.

12. Adaptar cada patch al lenguaje del código (smali, JS, C#, o Frida
    si la protección está en código nativo).

13. Tras cada cambio, indicar exactamente qué se modificó y por qué.
```

---

## 5. Fase 4: Recompilación, Firma e Instalación

### Paso 1 — Recompilar el APK

**Para apps Smali/nativas:**
```cmd
java -jar apktool.jar b Proyecto_Mod -o App_Modificada.apk
```

**Para apps Flutter (patch estático del snapshot):**
```cmd
:: Reemplazar libapp.so parcheada dentro del APK
:: (reempaquetar con zip o APKEditor)
```

**Para apps React Native:**
```cmd
:: El bundle JS modificado ya está en assets/
:: Reempaquetar con apktool normalmente
java -jar apktool.jar b Proyecto_Mod -o App_Modificada.apk
```

> Si hay errores de compilación smali, revisar los cambios: registros fuera de rango, tipos incompatibles, etiquetas faltantes, `.locals` incorrecto.

### Paso 2 — Firmar el APK

**Opción A — uber-apk-signer (recomendado):**
```cmd
java -jar uber-apk-signer.jar --apks App_Modificada.apk
```
Genera: `App_Modificada-aligned-debugSigned.apk`

**Opción B — Keystore manual:**
```cmd
:: Crear keystore (solo la primera vez)
keytool -genkey -v -keystore debug.keystore -alias key0 -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname "CN=Debug"

:: Firmar
jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 -keystore debug.keystore -storepass android -keypass android App_Modificada.apk key0
```

### Paso 3 — Desinstalar versión original

```cmd
adb uninstall com.zyhwplatform.shortplay
```

> **⚠️ Obligatorio:** La firma cambió; no se puede actualizar sobre la versión original. Se perderán los datos locales de la app.

### Paso 4 — Instalar APK modificado

```cmd
adb install App_Modificada-aligned-debugSigned.apk
```

---

## 6. Notas y Troubleshooting

### Problemas comunes

| Problema | Causa probable | Solución |
|---|---|---|
| Pantalla negra o carga infinita | Servidor valida el estado modificado | Revertir, decompilar APK original limpio, probar opción siguiente |
| Error al compilar con apktool | Sintaxis smali inválida | Revisar patch: registros, tipos, etiquetas, `.locals` |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | App original instalada con firma diferente | `adb uninstall <paquete>` primero |
| `INSTALL_FAILED_VERIFICATION_FAILURE` | Play Protect bloquea la instalación | Desactivar Play Protect temporalmente |
| Crash inmediato al abrir | Patch corrupto o lógica smali inválida | Ver logcat con comandos de abajo |
| Error de red o HTTP 4xx/5xx post-mod | Hash de firma inválido en headers | Aplicar Opción D |
| App redirige a Play Store | Anti-tamper / verificación de firma | Aplicar Opción D |
| Modificación no tiene efecto | La función parcheada no es la que se usa realmente | Repetir Opción 0 para re-analizar el flujo real |
| App Flutter: código no visible en smali | Flutter compila a binario nativo, no a dex | Usar blutter para análisis estático o Frida para hooking dinámico |
| Bundle JS ofuscado ilegible | React Native minifica el bundle | Usar prettier o react-native-decompiler para formatearlo |

### Comandos útiles para debug

```cmd
:: Ver crashes en tiempo real
adb logcat -s AndroidRuntime | grep -A 10 "FATAL"

:: Ver todos los logs de la app específica
adb logcat --pid=$(adb shell pidof <paquete>)

:: Filtrar por términos relevantes en tiempo real
adb logcat -v time | grep -i "vip\|premium\|reward\|coin\|subscription\|error"

:: Verificar versión instalada
adb shell dumpsys package <paquete> | grep versionName
```

### Regla de oro

> **Siempre trabajar sobre una decompilación limpia del APK original.**
> Si algo sale mal, decompilar de nuevo desde `App_Monolitica.apk` y aplicar
> solo los patches confirmados. Nunca acumular cambios sobre un proyecto
> que ya contiene modificaciones fallidas.

---

## Comandos Rápidos — Resumen

```cmd
:: === EXTRACCIÓN ===
adb shell pm path <paquete>
adb pull <ruta_base.apk> SPLITS/base.apk
adb pull <ruta_split.apk> SPLITS/config.arm64.apk
java -jar APKEditor.jar m -i SPLITS -o App_Monolitica.apk

:: === DECOMPILACIÓN (smali/nativa) ===
java -jar apktool.jar d App_Monolitica.apk -o Proyecto_Mod

:: === DECOMPILACIÓN (Flutter) ===
:: Extraer libapp.so del APK → blutter libapp.so output_dir

:: === ANÁLISIS Y MODIFICACIÓN ===
code Proyecto_Mod
:: Usar prompts en orden: 0 → A → B → C → D según el caso

:: === RECOMPILACIÓN + FIRMA + INSTALACIÓN ===
java -jar apktool.jar b Proyecto_Mod -o App_Modificada.apk
java -jar uber-apk-signer.jar --apks App_Modificada.apk
adb uninstall <paquete>
adb install App_Modificada-aligned-debugSigned.apk

:: === DEBUG ===
adb logcat -s AndroidRuntime | grep -A 10 "FATAL"
adb logcat -v time | grep -i "vip\|premium\|reward\|error"
```

---
