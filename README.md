# Cámara PRO — Etapa 1

Proyecto Android nuevo e independiente para Sandtrux. No reutiliza código, nombre de paquete ni identidad de PokeCam.

## Alcance actual

- Vista previa en vivo basada en CameraX y vinculada al ciclo de vida de la pantalla.
- Foto JPEG guardada en la galería dentro de `Pictures/CamaraPRO` mediante MediaStore.
- Cambio entre cámara trasera y frontal únicamente si ambas existen.
- Solicitud del permiso de cámara y mensajes de estado/error.
- Interfaz sencilla; no incluye controles de exposición, zoom, filtros ni modos simulados.

**Requisito:** Android 10 (API 29) o posterior. Cámara PRO aún requiere prueba real en el Galaxy A36; una compilación exitosa no valida el funcionamiento en un teléfono.

## Compilar

El workflow de GitHub Actions ejecuta `gradle :app:assembleDebug` con Java 17 y Gradle 8.11.1 al hacer push a `main` o manualmente. El APK de depuración se publica como artefacto descargable de la ejecución.

También se puede compilar localmente con Android SDK instalado y Gradle 8.11.1:

```sh
gradle :app:assembleDebug
```

Salida: `app/build/outputs/apk/debug/app-debug.apk`.

## Roadmap — aún no implementado

Natural Pro y Vivid Pro como perfiles separados con vista previa; RAW sólo cuando el dispositivo lo soporte (RAW conserva los datos capturados sin estilo); vídeo; HDR computacional; zoom y lentes físicos según capacidades detectadas; controles manuales; noche; Luna sin inventar detalle; retrato y pruebas de compatibilidad. Añadir cada etapa por separado, comprobando hardware real antes de exponer una función.

## Licencia

El código original de este repositorio se distribuye bajo MIT (ver `LICENSE`). AndroidX y CameraX son dependencias de terceros con sus propias licencias.
