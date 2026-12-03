# InstaGlass para Samsung Galaxy S23 Ultra

Adaptación comunitaria de [InstaGlass](https://github.com/maciasdav/InstaGlass), creado por **David Macias (@maciasdav)**. Basada en InstaGlass 1.0.3 y probada en un **Samsung Galaxy S23 Ultra (SM-S918B)** con navegación de Android de tres botones.

## Qué ajusta

- **Reels a pantalla completa:** la descripción y los controles quedan por encima de Atrás, Inicio y Recientes. La cápsula conserva el comportamiento original de InstaGlass en Inicio y en la pestaña Reels.
- **Comentarios en Reels:** se oculta el campo rápido debajo del video. Al tocar el ícono de comentarios, el panel sigue disponible y el campo para escribir queda por encima de los botones de Android.
- **Historias:** la fila con respuesta, Me gusta, comentarios y compartir se desplaza si coincide con los botones de Android.
- La posición, el efecto y las opciones de la barra de vidrio se mantienen como en el proyecto original.

## Descarga e instalación

1. Descarga la APK desde [Releases](https://github.com/blasperez/InstaGlass-S23-Ultra/releases).
2. Es un módulo para **LSPosed o Vector**. En el gestor, selecciona la versión de este fork y actívala para Instagram. Si ya usabas el módulo de maciasdav, desactiva su selección para Instagram para evitar que ambos se apliquen a la vez.
3. Reinicia Instagram para cargar el módulo.

La APK se instala como **InstaGlass Comment Fix**, con un identificador separado del original. La versión publicada usa una firma de depuración. Una compilación propia con otra firma no podrá actualizar esa instalación.

## Compilar

El código base usa el Android SDK 37. Con el SDK y Java configurados, ejecuta en Windows:

    gradlew.bat -PversionCode=115 -PversionName=1.0.3-reels-stories.2 assembleDebug

## Créditos y licencia

- **[maciasdav](https://github.com/maciasdav/InstaGlass)** — autor de InstaGlass y del efecto de vidrio.
- **[Kyant0/backdrop](https://github.com/Kyant0/backdrop)** — shaders AGSL incluidos por el proyecto original.
- **@mha.mahamek** — imágenes de vista previa, según el aviso original.

Se conservan la [licencia MIT](LICENSE) y los [avisos de terceros](NOTICE). Este fork es independiente de Meta, Instagram y Samsung.
