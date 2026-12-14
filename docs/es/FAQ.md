Documentación complementaria de ArkPets
# Preguntas frecuentes

### Índice
1. [¿El programa o algún juego se cierra al lanzar una mascota?](#1)
2. [¿La mascota flota en el aire o se queda pegada a una posición de la pantalla?](#2)
3. [¿El fondo de la ventana de la mascota se ve completamente negro?](#3)
4. [¿Aparece "No se pudo establecer la conexión neuronal" o falla la descarga de modelos por errores de red?](#4)
5. [¿Aparecen costuras visuales (líneas transparentes) o artefactos (bloques o franjas de color anómalos)?](#5)
6. [¿La interfaz del lanzador muestra texto ilegible o fuentes rotas?](#6)
7. [¿Cómo recopilo los archivos de registro de la aplicación?](#7)
8. [¿Aparece "Error de certificado SSL" o no se puede establecer una conexión segura?](#8)

---

### 1.
¿El programa o algún juego se cierra al lanzar una mascota?
> - Los juegos creados con **ciertos motores de renderizado** pueden cerrarse mientras hay mascotas activas, por conflictos en la canalización gráfica con LWJGL.

### 2.
¿La mascota flota en el aire o se queda pegada a una posición de la pantalla?
> Causas habituales:
> 1. Herramientas de personalización del escritorio (p. ej., Wallpaper Engine o programas tipo "fences") interfieren con la detección de los bordes de las ventanas.
> 2. La mascota está de pie sobre los márgenes invisibles de alguna ventana en segundo plano.
> 3. La aceleración de la gravedad está a cero en la pestaña **Conducta** del lanzador.

### 3.
¿El fondo de la ventana de la mascota se ve completamente negro?
> Según el diagnóstico de la [Issue #7](https://github.com/isHarryh/Ark-Pets/issues/7), afecta sobre todo a tarjetas gráficas NVIDIA GeForce, por la interacción del controlador GDI con la inicialización del contexto OpenGL. **Posibles soluciones:**
> 
> **Opción 1** (recomendada)
> 1. Abre las Opciones del lanzador.
> 2. En *Renderizado - Otros*, marca **ANGLE Native Rendering**.
> 3. Vuelve a lanzar la mascota.
> 
> **Opción 2**
> 1. Abre *Configuración de Windows > Sistema > Pantalla*.
> 2. Ve a *Configuración de gráficos* (Win10) o *Gráficos* (Win11). En Win7 usa otro método.
> 3. Pulsa **Examinar** y añade `ArkPets.exe` **y** `runtime/bin/java.exe` de la carpeta de instalación, y configura ambos con rendimiento gráfico de **Ahorro de energía**.
> 4. Reinicia la mascota. Si el problema persiste, continúa con los siguientes pasos:
> 5. Cambia la opción del paso 3 a **Alto rendimiento**.
> 6. Abre *Panel de control de NVIDIA* > *Administrar la configuración 3D* y establece `Compatibilidad de OpenGL GDI` en **Preferir compatible**.
> 7. Aplica los cambios y reinicia las mascotas. Si sigue igual, deshaz todos los cambios anteriores y prueba otro método.
> 
> **Opción 3**  
> 1. Abre *Panel de control de NVIDIA* > *Administrar la configuración 3D*.
> 2. En *Configuración de programa*, pulsa **Agregar**, elige `ArkPets.exe` y `runtime/bin/java.exe` y establece el procesador de gráficos preferido en **Gráficos integrados**.
> 3. Aplica los cambios y reinicia las mascotas. Si sigue igual, deshaz todos los cambios anteriores y prueba otro método.
> 
> **Opción 4**  
> 1. Pulsa `Win + X` y elige **Administrador de dispositivos**.
> 2. Despliega **Adaptadores de pantalla**, haz clic derecho en tu tarjeta NVIDIA y abre **Propiedades**.
> 3. En la pestaña **Controlador**, comprueba si está disponible **Revertir al controlador anterior**. Si lo está, púlsalo y sigue las instrucciones; si aparece en gris, este método no aplica.

### 4.
¿Aparece "No se pudo establecer la conexión neuronal" o falla la descarga de modelos por errores de red?
> Pasos para solucionarlo:
> 1. Vuelve a intentar la descarga varias veces.
> 2. Cambia la **Fuente de descarga** en las Opciones del lanzador.
> 3. Si usas un proxy o VPN, configura el proxy de red en las Opciones del lanzador.
> 4. Ve a **Modelos** > **Gestionar modelos**, pulsa **¿Problemas con la descarga?** y sigue los pasos de diagnóstico.
> 5. Cambia de red (p. ej., un punto de acceso móvil).
> 6. Desactiva temporalmente el software de seguridad (p. ej., Kaspersky) o el cortafuegos.

### 5.
¿Aparecen costuras visuales (líneas transparentes) o artefactos (bloques o franjas de color anómalos)?
> Ocurre cuando la versión de la aplicación no coincide con el formato de la base de datos de modelos. **Asegúrate de tener actualizados tanto ArkPets como los modelos.**
> 
> Tabla de compatibilidad:
> 
> | Versión de ArkPets | Versión de la base de modelos | Costuras visuales | Artefactos de textura |
> |:---|:---|:---:|:---:|
> | \<=2.4.1 o \>=3.7.0 | 2023 o anterior | - | - |
> | \<=2.4.1 o \>=3.7.0 | Ene 2024 – Feb 2025 | - | **+** |
> | \<=2.4.1 o \>=3.7.0 | Mar 2025 o posterior | - | - |
> | \>=2.4.2 y \<=3.6.0 | 2023 o anterior | **+** | - |
> | \>=2.4.2 y \<=3.6.0 | Ene 2024 – Feb 2025 | **+** | - |
> | \>=2.4.2 y \<=3.6.0 | Mar 2025 o posterior | **++** | - |
> 
> **Leyenda:** `-` funcionamiento normal; `+` afecta a algunos modelos; `++` afecta a todos los modelos.  
> Los detalles de la investigación están en la [Issue #76](https://github.com/isHarryh/Ark-Pets/issues/76).

### 6.
¿La interfaz del lanzador muestra texto ilegible o fuentes rotas?
> Los problemas de fuentes suelen deberse a conflictos con fuentes instaladas en el sistema (p. ej., variantes de Source Han Sans).
> 
> Fuerza el uso de las fuentes del sistema para solucionarlo:
> 1. Ve a la carpeta `app` del directorio de instalación (o haz clic derecho en el acceso directo del escritorio, elige **Abrir ubicación del archivo** y abre la carpeta `app`).
> 2. Abre `ArkPets.cfg` con un editor de texto.
> 3. Añade `java-options=-Darkpets.useSystemFont=true` en la última línea.
> 4. Guarda el archivo y vuelve a abrir la aplicación.

### 7.
¿Cómo recopilo los archivos de registro de la aplicación?
> 1. En las Opciones del lanzador, pulsa **Exportar registros**.
> 2. En el gestor de registros, pulsa **Elegir recientes** y después **Exportar seleccionados**.
> 3. Si se necesitan trazas de diagnóstico detalladas, establece el nivel de registro en `DEBUG` antes de reproducir el problema.

### 8.
¿Aparece "Error de certificado SSL" o no se puede establecer una conexión segura?
> Comprueba primero la hora del sistema, la dirección del proxy y su certificado.
> Si el proxy usa un certificado autofirmado, añade su CA raíz al almacén de confianza del sistema o de la aplicación.
> Solo si estás diagnosticando el problema en una red de confianza, puedes desactivar temporalmente la verificación de certificados:
> 1. Abre la carpeta `app` del directorio de instalación.
> 2. Abre `ArkPets.cfg` con un editor de texto.
> 3. Añade `java-options=-Darkpets.trustAllSsl=true` en la última línea.
> 4. Guarda el archivo y reinicia ArkPets.
> **Advertencia:** esto desactiva toda verificación de certificados HTTPS y te expone a ataques de intermediario. Elimina la línea en cuanto el problema esté resuelto.
