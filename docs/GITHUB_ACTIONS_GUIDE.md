# Guía para Compilar el APK en GitHub Actions (Sin Android Studio)

Esta guía está pensada para compilar NEXCALL directamente desde el navegador, sin instalar Android Studio ni Android SDK en tu computador.

## Paso 1: Crear el repositorio en GitHub
1. Inicia sesión en [github.com](https://github.com) y haz clic en **New** (Nuevo).
2. Nombra el repositorio `NEXCALL`, elige si será privado o público y haz clic en **Create repository** (Crear repositorio).

## Paso 2: Subir los archivos del proyecto
1. Descomprime el archivo `NEXCALL_Completo.zip` en tu computador.
2. En tu repositorio de GitHub, haz clic en **uploading an existing file** (subir un archivo existente) y arrastra el contenido de la carpeta `NEXCALL/`.
3. Haz clic en **Commit changes** (Confirmar cambios).

> **¡Importante si arrastras carpetas desde el navegador!**
> Algunos navegadores omiten carpetas ocultas que empiezan por punto como `.github/`.
> Verifica si en tu repositorio aparece la carpeta `.github/workflows/android-build.yml`.
> Si no aparece:
> 1. Haz clic en **Add file** (Agregar archivo) → **Create new file** (Crear nuevo archivo).
> 2. En el nombre del archivo escribe exactamente: `.github/workflows/android-build.yml`
> 3. Abre el archivo `.github/workflows/android-build.yml` de tu carpeta descomprimida con el Bloc de notas, copia todo el texto, pégalo en GitHub y haz clic en **Commit changes** (Confirmar cambios).

## Paso 3: Ejecutar la compilación y descargar el APK
1. Ve a la pestaña **Actions** (en Chrome con traductor automático suele aparecer como **Comportamiento** o **Acciones**).
2. Selecciona el flujo **Compilar NEXCALL Android APK**.
3. Si no inició solo al subir los archivos, haz clic en **Run workflow** (Ejecutar flujo de trabajo) → **Run workflow**.
4. Espera 3 a 6 minutos hasta que aparezca un círculo verde ✅.
5. Entra a la ejecución completada, baja hasta la sección **Artifacts** (Artefactos) y haz clic en **`nexcall-debug-apk`** para descargar el ZIP con tu archivo `.apk`.

## Paso 4: Instalar el APK en tu teléfono Android (Android 10+)
1. Descomprime el ZIP descargado y pasa el archivo `app-debug.apk` a tu teléfono.
2. **Nota importante al actualizar**: Si ya tenías instalada una versión anterior de NEXCALL compilada en GitHub Actions, **desinstala la versión anterior primero** antes de instalar la nueva (los APK debug en la nube usan firmas temporales distintas).
3. Toca el archivo `.apk` en tu teléfono, autoriza "Instalar apps desconocidas" si Android lo solicita, y confirma la instalación.

## Diferencia entre APK Debug y APK Release
- **APK Debug (`nexcall-debug-apk`)**: Se genera siempre automáticamente sin configurar claves; sirve perfectamente para uso real y pruebas en tu teléfono.
- **APK Release (`nexcall-release-apk`)**: Optimizada con R8/ProGuard y firmada con tu propia llave privada (`.jks`) para distribución pública o Google Play. Se genera automáticamente solo si agregas los 4 secretos de firma (`NEXCALL_KEYSTORE_BASE64`, `NEXCALL_KEYSTORE_PASSWORD`, `NEXCALL_KEY_ALIAS`, `NEXCALL_KEY_PASSWORD`) en GitHub Secrets.
