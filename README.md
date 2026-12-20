# CineTV 1.0.0

App nativa en Kotlin para Amazon Fire TV (Fire OS) con cine de dominio público y licencias abiertas, transmitido desde Internet Archive.

## Estado de verificación

| Comprobación | Estado |
|---|---|
| Pruebas unitarias de `VideoSelector` (6) | Superadas, con el compilador Kotlin 2.0.21 incluido en Gradle (no con la configuración Android del proyecto) |
| XML, JSON y referencias a recursos | Revisados de forma estática |
| Compilación Android y APK | **No realizada**: no había SDK de Android disponible |
| Emulador o Fire TV físico | **No probado** |
| Reproducción real de cada película | **No probada** |

Puede haber errores de compilación que solo aparezcan al construir el proyecto.

## Obtener el APK

### Opción A: Android Studio
1. Instala una versión reciente de Android Studio.
2. **File > Open** y elige la carpeta `CineTV`.
3. Espera la sincronización de Gradle e instala Android SDK Platform 34 si lo pide.
4. **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.

### Opción B: terminal (JDK 17 y SDK de Android)
Define `ANDROID_HOME` y ejecuta:

    ./gradlew testDebugUnitTest assembleDebug      # Linux / macOS
    gradlew.bat testDebugUnitTest assembleDebug    # Windows

### Opción C: GitHub Actions, sin instalar nada
1. Crea un repositorio y sube **el contenido** de `CineTV`, incluida la carpeta oculta `.github`.
2. Abre **Actions > Compilar APK > Run workflow**.
3. Descarga el artefacto `CineTV-debug-apk` (es un ZIP con el APK dentro).

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`, firmado con la clave de depuración (solo para pruebas). Cada máquina usa su propia clave: para instalar un APK compilado en otra, desinstala antes el anterior. Para distribuirlo, crea tu propia clave con **Build > Generate Signed App Bundle / APK**.

## Instalar en el Fire TV Stick

Comprueba en **Ajustes > Mi Fire TV > Acerca de** que muestre Fire OS. Con **Vega OS** no se pueden instalar APK.

Preparación:
1. En **Acerca de**, pulsa OK 7 veces sobre el nombre del dispositivo para activar las opciones de desarrollador.
2. En **Mi Fire TV > Opciones de desarrollador** activa **Depuración ADB** y, para Downloader, el permiso de instalar apps desconocidas.

Los nombres de los menús pueden variar según la versión.

### Con ADB
El Fire TV y el ordenador deben estar en la misma red. La IP aparece en **Acerca de > Red**.

    adb connect IP_DEL_FIRE_TV:5555
    adb install -r app-debug.apk

Acepta en el televisor la solicitud de depuración. Al terminar, desactiva la depuración ADB.

### Con Downloader
1. Instala **Downloader** desde la tienda de Amazon y autorízalo a instalar apps desconocidas.
2. En el ordenador, en una carpeta que contenga **solo** el APK: `python -m http.server 8000`
3. En Downloader escribe `http://IP_DEL_ORDENADOR:8000/app-debug.apk`.
4. Instala y detén el servidor.

La app aparece en **Tus apps y canales**.

## Compatibilidad

- `minSdk 22` (Android 5.1): corresponde a Fire OS 5, la base de los primeros Fire TV Stick, y permite usar las bibliotecas elegidas.
- `targetSdk 34`. Pensada para Fire OS 5, 6, 7, 8 y 14; ninguna está probada.
- Fire OS 16 (Android 16) no se ha evaluado y puede requerir subir `targetSdk`.
- Vega OS: **no compatible**.
- Sin Google Play Services. Dependencias: AndroidX RecyclerView, annotation-experimental y Media3.

## Control remoto

| Tecla | Inicio y catálogo | Reproductor |
|---|---|---|
| Flechas | Mover el foco | Mostrar controles y navegar |
| OK | Abrir | Activar el control enfocado |
| Atrás | Volver; en inicio, dos veces para salir | Ocultar controles; dos veces para volver |
| Play/Pause, avance, retroceso | Sin función | Controlar la reproducción |

## Estructura

    app/src/main/java/com/cinetv/app/
      MainActivity.kt      inicio
      CatalogActivity.kt   cuadrícula
      PlayerActivity.kt    reproductor, errores y posición
      BaseActivity.kt      modo inmersivo y red
      core/                selección de video (con pruebas)
      data/                catálogo, cliente HTTPS, preferencias
      ui/                  foco, carátulas, carga y error
    app/src/main/assets/catalog.json
    art/                   ícono 512 px y banner 1280x720

## Añadir películas

Agrega una entrada a `catalog.json`; `id` es lo que sigue a `archive.org/details/` en la dirección. Revisa antes la licencia: las etiquetas las declara quien sube el archivo.

## Seguridad

- Solo HTTPS, con la validación de certificados del sistema.
- Metadatos y carátulas limitados a `archive.org` y sus subdominios, incluso en redirecciones. El reproductor parte de esos dominios y sigue las redirecciones HTTPS del servidor sin volver a filtrar el dominio.
- No usa WebView, no accede a archivos del usuario ni guarda datos personales. Solo recuerda la última película y las posiciones.

## Limitaciones conocidas

- **Derechos:** "Dominio público*" refleja lo declarado en Internet Archive y suele referirse a Estados Unidos. Puede ser distinto en Argentina u otros países, y una restauración o banda sonora puede tener derechos propios. Verifícalo antes de distribuir la app.
- Las obras CC BY exigen atribución; el autor está en `catalog.json`, pero en pantalla solo se muestra la licencia. Añade los créditos visibles si vas a distribuirla.
- No hay subtítulos; el idioma y la calidad dependen de cada archivo.
- Internet Archive puede ser lento, retirar archivos o cambiar identificadores.
- Fire OS antiguos (en especial 5 y 6) pueden no reconocer certificados raíz nuevos y fallar la conexión.
- Los códecs dependen del dispositivo; un archivo puede no reproducirse.
- La pantalla de error por falta de red aparece al abrir el catálogo o el reproductor.
- Las carátulas no se guardan en disco.
