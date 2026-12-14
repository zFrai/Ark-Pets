Documentación complementaria de ArkPets
# Especificación de la telemetría

## Resumen

ArkPets incluye un servicio de telemetría (activado por defecto y desactivable) que registra diagnósticos reales de ejecución. Las métricas recopiladas ayudan a los desarrolladores a evaluar:

- **Estabilidad y fallos**: frecuencia y trazas de pila de las excepciones en tiempo de ejecución;
- **Rendimiento**: eficiencia del renderizado en distintas configuraciones de hardware;
- **Preferencias de uso**: tendencias de uso de funciones y personalización de opciones.

La telemetría está activada por defecto. Puedes desactivarla en cualquier momento desmarcando **Enviar datos de uso anónimos** en las Opciones del lanzador.

## Declaración de privacidad

### Alcance de la recopilación

Aplicamos una política estricta de minimización de datos:

- **No se recopilan datos personales**: nunca se accede a archivos personales, al portapapeles, a capturas de pantalla ni al historial de navegación;
- **No se recopila configuración sensible**: las credenciales (como las claves CDK de MirrorChyan) quedan excluidas;
- **No se suben registros automáticamente**: los archivos de registro solo se envían cuando el usuario lo hace explícitamente (**Subir registros**).

### Seguridad de los datos

Seguimos protocolos estándar del sector para proteger las transmisiones:

- **Analítica anónima**: las métricas no pueden asociarse a la identidad de ningún usuario. La IP solo se usa de forma transitoria durante la transmisión;
- **Cifrado en tránsito**: todos los eventos de telemetría se envían a través de conexiones cifradas con TLS;
- **Infraestructura de Sentry**: la telemetría se procesa en [Sentry](https://sentry.io), un proveedor seguro de monitorización de errores.

### Política de compartición

Los datos registrados solo son accesibles para el equipo de desarrollo de ArkPets y los servidores de Sentry. **Los datos nunca se venden ni se comparten con terceros.**

### Desactivación voluntaria

Puedes desactivar la telemetría en cualquier momento desde las opciones de la aplicación. Al hacerlo, se detiene de inmediato el envío de eventos y se vacían las colas pendientes locales.

Si detectas alguna recopilación de datos fuera del alcance declarado, abre una Issue para que la revisemos.

## Métricas de telemetría

Los eventos que se envían automáticamente pertenecen a estas categorías:

| Tipo de evento | Desencadenante | Contenido |
|:---|:---|:---|
| Sesión de modelo<br>(`MODEL_SESSION`) | Cierre del proceso de la mascota | Identificador del modelo activo, duración de la sesión, estado de salida (cierre normal, excepción, fallo) |
| Sesión del lanzador<br>(`DESKTOP_SESSION`) | Cierre del proceso de la interfaz del lanzador | Duración de la sesión del lanzador |
| Instantánea de configuración<br>(`CONFIG`) | Inicio de la mascota | Opciones y parámetros de ejecución no sensibles |
| Información del sistema<br>(`SYSTEM_INFO`) | Tras crear el contexto GL | Fabricante, modelo, versión del controlador y especificaciones de la GPU; arquitectura del sistema operativo |
| Métricas de rendimiento | Periódicamente durante la ejecución | Tiempo de renderizado, resolución, FPS, uso de RAM, carga de CPU |
| Informes de fallos | Excepciones no controladas | Nombres de clase de la excepción y trazas de pila |

Además, cuando aparece un diálogo de error, puedes enviar manualmente los registros de diagnóstico mediante **Subir registros**.

## Detalles técnicos

Detalles técnicos dirigidos a desarrolladores y mantenedores.

### Arquitectura

ArkPets funciona con dos procesos JVM aislados: **Desktop** (el lanzador con interfaz JavaFX) y **Core** (el renderizador de mascotas con libGDX). Core puede ejecutarse sin Desktop. Restricción de diseño: **Desktop gestiona todas las transmisiones de red a Sentry; Core no contiene ningún componente de comunicación de red.**

La telemetría se transfiere entre procesos mediante un registro de escritura anticipada (**WAL**) sobre el sistema de archivos:

- Los archivos WAL se guardan en el directorio de registros, con el PID como nombre (extensión `.wal`), y solo se escriben añadiendo al final;
- Formato de trama: `magic("WAL1") | version | type | seq | timestamp | payloadLen | payload | crc32(payload)`. Las tramas corruptas o con checksum final erróneo se descartan al leer;
- Desktop examina el directorio WAL al iniciarse y al cerrarse, y solo consume los registros cuyos PID ya han terminado. Los archivos se eliminan una vez subidos.

El ciclo de vida de las sesiones usa **eventos de latido** (heartbeat) para no perder datos ante cortes de corriente o cierres forzados: al iniciar se añade un latido inicial, seguido de latidos periódicos desde un hilo en segundo plano. El consumidor determina el estado de la sesión así:

| Estado de salida | Severidad en Sentry | Patrón WAL |
|:---:|:---:|:---|
| Salida normal | `INFO` | El último latido contiene `stopped=true` |
| Excepción capturada | `ERROR` | Contiene un registro `exception` y la traza de pila |
| Fallo del proceso / apagado | `WARN` | Solo contiene latidos `running` |

Otras consideraciones de diseño:

- **Semántica de las marcas de tiempo**: las marcas de tiempo de las tramas WAL se trasladan directamente a los eventos de Sentry, de modo que reflejan el momento en que se generó el evento y no el de su envío;
- **Instantáneas de configuración**: al arrancar, Core refleja los valores escalares públicos de `ArkConfig` para capturar la configuración de cada sesión;
- **Métricas no bloqueantes**: los hilos de renderizado solo agregan datos en memoria; las instantáneas se escriben junto con los latidos del WAL, sin penalizar el rendimiento de E/S.

### Parámetros de configuración

#### Nombre de origen de datos de Sentry (DSN)

- **Compilación con Gradle**: la única fuente es la propiedad de Gradle `SENTRY_DSN`, definida en `desktop/build.gradle`. Si falta o está vacía, no se inyecta ningún DSN:
  - las tareas `run` y `debug` inyectan `-Dsentry.dsn=...` mediante `jvmArgs`;
  - las tareas `dist` incrustan el DSN en las distribuciones mediante `--java-options` de jpackage.

- **Compilaciones de CI**: `.github/workflows/build.yml` lo inyecta mediante `ORG_GRADLE_PROJECT_SENTRY_DSN: ${{ secrets.SENTRY_DSN }}`. Si falta el secreto, tampoco se inyecta ningún DSN.

- **Configuración manual**: si la aplicación no se inicia con las tareas de Gradle anteriores (p. ej., ejecutando un punto de entrada desde un IDE), configúralo manualmente mediante (de mayor a menor prioridad):
  1. Propiedad de sistema de Java `-Dsentry.dsn`
  2. Variable de entorno `SENTRY_DSN`
  3. Archivo de propiedades `sentry.properties`

  Cuando la propiedad de Gradle está vacía no se inyecta ninguna propiedad de sistema, así que los métodos anteriores también funcionan en las tareas de Gradle.

#### Comportamiento ante errores de configuración

Sea cual sea la forma de iniciar la aplicación, la resolución del DSN y el tratamiento de errores son uniformes (centralizados en `SentryHelper`), y los problemas de configuración nunca hacen que la aplicación falle:

| Estado del DSN | Comportamiento del SDK y la aplicación | Datos WAL no enviados |
|:---:|:---:|:---|
| Ausente o vacío | SDK desactivado; se registra un mensaje `INFO` | Se conservan para subirlos más tarde |
| No vacío pero mal formado | SDK desactivado; se registra un mensaje `WARN` | Se conservan para reintentarlo más tarde |
| Válido con telemetría activada | SDK activado; la telemetría se sube con normalidad | Se eliminan localmente tras subirse |
| Válido con telemetría desactivada | SDK activado; se detiene la subida de telemetría | Se eliminan localmente |

#### Indicador de entorno de Sentry

Por defecto es `"dev"`. Las versiones publicadas lo sustituyen por `"production"` mediante `-Dsentry.environment=production`.

#### Tabla de referencia de configuración

| Elemento | Archivo / referencia |
|:---|:---|
| Inicialización de las opciones del SDK | `desktop/src/cn/harryh/arkpets/utils/SentryHelper.java` |
| Resolución del DSN e inyección en tareas | `desktop/build.gradle` |
| Definición del secreto de CI | `.github/workflows/build.yml` |
