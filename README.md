# Aduana-Movil

Aplicación Android desarrollada con Kotlin y Jetpack Compose para comparar dos etiquetas de embarque o producción mediante códigos QR o Data Matrix. Permite detectar si una etiqueta corta y una etiqueta larga corresponden al mismo código de producto y cantidad.

## ¿Qué hace?

La aplicación escanea dos etiquetas mediante la cámara:

1. Solicita permiso para usar la cámara cuando sea necesario.
2. Permite escanear la primera etiqueta.
3. Permite escanear la segunda etiqueta.
4. Analiza el contenido separado por comas.
5. Identifica si una etiqueta es corta, larga o inválida.
6. Compara:
   - Código de producto: campo 3.
   - Cantidad: campo 4.
7. Muestra el resultado `CORRECTO` o `ERROR`.
8. Reproduce un sonido diferente según el resultado.
9. Reinicia automáticamente después de dos segundos.

## Diagrama de flujo

```mermaid
flowchart TD
    A([Abrir Aduana-Movil]) --> B[Solicitar o verificar permiso de cámara]
    B --> C{¿Permiso concedido?}
    C -- No --> D[Mostrar error y reproducir sonido de error]
    C -- Sí --> E[Mostrar pantalla principal]

    E --> F[Escanear etiqueta 1]
    F --> G[Escanear etiqueta 2]
    G --> H[Validar que ambas etiquetas existan]

    H --> I{¿Falta una etiqueta?}
    I -- Sí --> J[Mostrar aviso y mantener el proceso]

    I -- No --> K{¿Las etiquetas son iguales?}
    K -- Sí --> L[Mostrar error: misma etiqueta escaneada]

    K -- No --> M[Identificar estructura corta o larga]
    M --> N{¿Una etiqueta tiene 4 campos y la otra 6?}

    N -- No --> O[Mostrar error de estructura o tipos iguales]
    N -- Sí --> P[Obtener código y cantidad de ambas etiquetas]

    P --> Q{¿Hay campos vacíos?}
    Q -- Sí --> R[Mostrar error: campos vacíos]

    Q -- No --> S{¿Código y cantidad coinciden?}
    S -- Sí --> T[Mostrar CORRECTO y reproducir sonido correcto]
    S -- No --> U[Mostrar ERROR y reproducir sonido de error]

    T --> V[Esperar 2 segundos]
    U --> V
    L --> V
    O --> V
    R --> V

    V --> W[Limpiar las etiquetas]
    W --> E

    D --> X([Finalizar o otorgar permiso])
```

## Tecnologías

- Kotlin
- Android Jetpack Compose
- Material 3
- CameraX
- ML Kit Barcode Scanning
- Gradle Kotlin DSL
- AndroidX Lifecycle

## Requisitos

- Android Studio actualizado.
- JDK compatible con Java 11.
- SDK de Android 37 instalado.
- Dispositivo o emulador con cámara funcional.
- Permiso de cámara otorgado por el usuario.

El proyecto declara:

- SDK mínimo: 24.
- SDK objetivo: 37.
- Versión: 1.0.
- Identificador: `com.example.aduana`.

## Abrir el proyecto

1. Clona el repositorio:

```bash
git clone https://github.com/LuisSantiago13/Aduana-Movil.git
cd Aduana-Movil
```

2. Abre la carpeta en Android Studio.
3. Espera a que Gradle sincronice las dependencias.
4. Conecta un dispositivo Android o inicia un emulador.
5. Ejecuta la aplicación desde la configuración `app`.

## Ejecutar desde terminal

En Windows:

```bat
.\gradlew.bat assembleDebug
```

En Linux o macOS:

```bash
./gradlew assembleDebug
```

El APK de prueba se generará normalmente en:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Formato de las etiquetas

El código utiliza comas como separadores y aplica estas reglas:

- Etiqueta corta: 4 campos.
- Etiqueta larga: 6 campos.
- Campo 3: código de producto.
- Campo 4: cantidad.
- Cada etiqueta debe contener datos válidos en los campos que se comparan.
- Una etiqueta no puede escanearse dos veces.

Ejemplo conceptual:

```text
0001,ubicacion,CODIGO123,25,extra1,extra2
0001,CODIGO123,25,extra
```

## Validaciones

La aplicación rechaza el proceso cuando:

- Falta escanear una etiqueta.
- Se escanea dos veces la misma etiqueta.
- Una etiqueta no tiene una estructura válida.
- Las dos etiquetas son del mismo tipo.
- El código o la cantidad está vacío.
- El código o la cantidad de ambas etiquetas no coincide.

El proceso se considera correcto únicamente cuando ambas etiquetas tienen formatos compatibles, son diferentes y sus códigos y cantidades coinciden.

## Permiso y cámara

La aplicación necesita acceso a la cámara para escanear códigos QR y Data Matrix. Si el permiso no está concedido, el sistema muestra la solicitud correspondiente.

Si el usuario rechaza el permiso, la aplicación muestra un mensaje de error y reproduce el sonido `error.mp3`.

## Archivos principales

- `app/src/main/java/com/example/aduana/MainActivity.kt`: interfaz, permisos, escaneo y validaciones.
- `app/src/main/AndroidManifest.xml`: permisos y configuración de la actividad principal.
- `app/build.gradle.kts`: dependencias y configuración del módulo Android.
- `gradle/libs.versions.toml`: versiones centrales de Kotlin, Compose y AndroidX.
- `app/src/main/res/raw/`: sonidos correctos y de error.
- `app/src/main/res/drawable/`: recursos gráficos de la aplicación.
- `app/src/main/res/values/`: textos, colores y temas.

## Interfaz

La interfaz incluye:

- Título de la aplicación: `ROBOTINA MOVIL`.
- Tarjetas para las etiquetas 1 y 2.
- Botones de escaneo independientes.
- Resultado visible con color verde o rojo.
- Mensaje descriptivo del proceso.
- Botón para limpiar y comenzar nuevamente.
- Pie de página con el logotipo y los datos de desarrollo.

## Personalización

Para modificar la información mostrada en pantalla, edita `MainActivity.kt`. Para cambiar textos o recursos visuales, utiliza:

- `app/src/main/res/values/strings.xml`.
- `app/src/main/res/values/colors.xml`.
- `app/src/main/res/values/themes.xml`.
- `app/src/main/res/drawable/logo_empresa.png`.

Los archivos `correcto.mp3` y `error.mp3` permiten personalizar las señales auditivas.

## Pruebas

El proyecto incluye la estructura estándar de:

- Pruebas unitarias en `app/src/test`.
- Pruebas instrumentadas en `app/src/androidTest`.

Ejecuta las pruebas unitarias desde Android Studio o con:

```bash
./gradlew test
```
