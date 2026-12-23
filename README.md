# Blocky

App de Android que bloquea apps y notificaciones con una etiqueta NFC.

## Abrir y ejecutar
1. Clona este repositorio.
2. Android Studio > Open > carpeta del repositorio. Espera a que termine la sincronización de Gradle
   (necesita internet la primera vez; instala el SDK 36 si te lo pide).
3. Conecta un teléfono con NFC (el emulador no sirve para probar etiquetas) y pulsa Run.

## Primer uso
1. Permite Accesibilidad (obligatorio) y Notificaciones (opcional).
2. Registra tu etiqueta (una calcomanía NTAG213 funciona bien).
3. Elige las apps.
4. Con la app abierta, acerca la etiqueta: activa. Acércala otra vez: desactiva.

## Si instalas el APK por fuera de Android Studio
En Android 13 o posterior, Accesibilidad puede salir en gris. Ve a Ajustes > Apps > Blocky >
menú ⋮ > "Permitir ajustes restringidos".

## Límites
- No es a prueba de trampas: desde Ajustes se puede apagar el permiso o desinstalar la app.
- Las notificaciones de apps bloqueadas se descartan; no reaparecen al desbloquear.
- Si pierdes la etiqueta: apaga el servicio en Accesibilidad y borra los datos de la app.
- Las tarjetas bancarias y otros teléfonos pueden cambiar de ID en cada lectura; no los uses como llave.

## APK desde GitHub Actions
Cada push a `main` y cada PR compila un APK de depuración. Descárgalo en **Actions > Compilar APK >
ejecución > Artifacts > blocky-debug** y súbelo a **Releases**.

Cada ejecución firma con una llave de depuración distinta: para instalar una versión nueva quizá
tengas que desinstalar la anterior.
