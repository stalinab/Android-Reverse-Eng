# Android Reverse Engineering & Modding Workspace

Este repositorio funciona como un laboratorio dedicado al análisis, *bypassing*, descompilación y modificación (modding) de aplicaciones Android. Se enfoca en realizar pruebas de concepto funcionales sobre distintas aplicaciones y versiones (BonusTV, WaveDrama, Good, Stardust, etc.).

## 📁 Estructura del Repositorio

Para mantener limpieza en el entorno visual y de dependencias, el workspace se ha organizado escalonadamente en las siguientes carpetas:

### 📄 `/Docs`
Contiene la base de conocimiento, guías paso a paso e instrucciones de *bypassing*.
* `GUIA_MODDING_SMALI.md`: Explicación detallada de cómo leer y alterar código Smali.
* `PROMPT_BYPASS_UNIVERSAL.md`: Estructura lógica y secuencias maestras de prompt a seguir con la asistencia de IA u otras herramientas para analizar variables encriptadas o flujos restrictivos.

### 🛠️ `/Tools`
Herramientas fundamentales que se usan en todo el flujo de trabajo de descompilación y recompilación.
* binarios `.jar`: `apktool.jar`, `uber-apk-signer.jar`, `APKEditor*.jar`.
* `jadx-gui*/`: Interfaz gráfica con JRE incluido para visualizar el código en Java y facilitar la inspección inicial frente a *dex*.
* `build-tools/`: Contiene binarios y archivos de propiedades sueltos utilizados en las sub-etapas como (adb, aapt, mke2fs, etc).

### 💻 `/Projects`
Carpetas con el código en crudo arrojado tras utilizar herramientas como Apktool. Es aquí donde se editan los archivos fuente antes de recompilar.
* `Analisis_Java_BonusTV/`: Un proyecto extra base enfocado al análisis exhaustivo y trazabilidad de los *sources* en Java y obtención de los *resources*.
* `Proyecto_*/`: *Bonus, Good, Stardust, Wave*. Incluyen carpetas críticas de reingeniería como `smali_classes`, `AndroidManifest.xml` (para manipulación de permisos/actividades) y `assets/`.

### 📦 `/APKs`
Concentra los binarios originales, los estados intermedios (monolíticos) y los compilados finales:

* **`/Originals`**
  * `/Splits`: Conjuntos de APKs divididos (`SPLITS_*`) obtenidos directamente desde el dispositivo a través de `adb`.
  * `/Monolithic`: Aquí se ubica el APK "Consolidado" o "Monolítico", que unifica todos los splits anteriores en uno solo, facilitando el parcheo.

* **`/Modified`**
  * `/Unsigned`: APKs empaquetados mediante el comando `apktool b`, listos pero aún no aptos para instalarse.
  * `/Signed`: Las nuevas aplicaciones empaquetadas tras el ciclo experimental (*aligned*, *debugSigned*, e `.idsig`). Listas de inyección en dispositivos para su evaluación funcional.

## ⚙️ Flujo de Trabajo y Ciclo de Modificación

El flujo regular utilizado durante el proceso en este entorno se resume en los siguientes 5 puntos clave:

1. **Extracción (ADB)**: Identificación técnica del paquete (`pm path`) desde una arquitectura raíz original y obtención del .apk nativo o los .apk partícipes (Splits) que conforman un App Bundle (`adb pull`).
2. **Consolidación y Descompilación**: Fusión de Splits a Monolítico usando APKEditor, seguido del procesamiento a través de *Apktool*, desempaquetando *resources* descifrables o binarios Smali (y obtención de su vista Java visual vía JADX). En esta fase es donde el código se ubica centralizadamente en `Projects/`.
3. **Modding y Patching**: Manipulación lógica basándose en los `.md` alojados en `Docs/`. Se buscan encriptaciones, llaves de API, validadores HTTP o se aplican parches sobre comprobaciones de red a nivel de *smali variables*.
4. **Resamblaje (Build)**: Construcción funcional y control de errores por regresión del aplicativo modificado mediante `apktool b`.
5. **Alineación, Firma e Instalación**: Post-producción del compilado crudo con herramientas `uber-apk-signer` o certificados de prueba/Debug manuales. Con el producto final empaquetado en `APKs/Modified/Signed`, se utiliza `adb install` para probar su viabilidad operativa.