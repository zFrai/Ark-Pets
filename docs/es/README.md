<!-- Documentación de Ark-Pets -->
<!-- Repositorio: https://github.com/isHarryh/Ark-Pets -->

<!--suppress HtmlDeprecatedAttribute -->
<div align="center" style="text-align:center">
   <h1> Ark-Pets </h1>
   <img alt="ArkPets icon" width="64" src="https://raw.githubusercontent.com/isHarryh/Ark-Pets/v3.x/assets/icons/icon.png">
   <p>Mascotas de escritorio de Arknights (ArkPets)</p>
   <p>
      <img alt="GitHub Latest Release" src="https://img.shields.io/github/v/release/isHarryh/Ark-Pets?display_name=tag&label=Release&sort=semver&include_prereleases">
      <img alt="GitHub Stars" src="https://img.shields.io/github/stars/isHarryh/Ark-Pets?label=Stars">
   </p>
   <hr>
   <p>
      <img alt="GitHub Top Language" src="https://img.shields.io/github/languages/top/isHarryh/Ark-Pets?label=Java">
      <img alt="GitHub License" src="https://img.shields.io/github/license/isHarryh/Ark-Pets?label=License">
      <img alt="Code Factor Grade" src="https://img.shields.io/codefactor/grade/github/isHarryh/Ark-Pets?label=CodeFactor">
      <img alt="GitHub Workflow Status" src="https://img.shields.io/github/actions/workflow/status/isHarryh/Ark-Pets/build.yml?label=Build">
   </p>
   <p>
      <a href="https://arkpets.harryh.cn?from=readme">🔗 Web oficial</a> • 
      <a href="/docs/zh_CN/README.md">🌐中文文档</a> • 
      <a href="/docs/en/README.md">🌐English Documentation</a>
   </p>
</div>

## Introducción

### Características

1. **Lanza modelos de personajes de *Arknights* como mascotas de escritorio.** <details><summary>Ver detalles</summary>
    Actualmente se admiten estos tipos de modelos:
    1. Chibis de base de los operadores (incluidos atuendos);
    2. Ilustraciones dinámicas de los operadores (basadas en Spine, incluidos atuendos);
    3. Chibis de combate de los enemigos.
2. **Interfaz gráfica en el lanzador para explorar modelos y ajustar opciones.** <details><summary>Ver detalles</summary>
    1. Busca modelos por nombre, Pinyin o marca, o fíltralos por categoría;
    2. Descarga directamente desde Internet los repositorios de modelos mantenidos por la comunidad;
    3. Personaliza las acciones interactivas, la posición y los parámetros físicos;
    4. Personaliza preferencias de visualización como la escala de imagen, el límite de fotogramas y los bordes de ventana.
3. **Simula el comportamiento de los chibis de base del juego.** <details><summary>Ver detalles</summary>
    1. Admite animaciones de caminar, sentarse y tumbarse;
    2. Responde a los clics del ratón con interacciones de "toque";
    3. Los operadores con interacciones de base únicas pueden activarlas al azar.
4. **Simula el comportamiento de los chibis enemigos del juego.** <details><summary>Ver detalles</summary>
    1. Los enemigos con animación de caminar pueden deambular por la pantalla;
    2. Los enemigos con animación de ataque reaccionan al hacer clic.
5. **Campo gravitatorio plano simulado.** <details><summary>Ver detalles</summary>
    1. Las mascotas responden a la gravedad, por ejemplo con caída libre;
    2. Las mascotas pueden arrastrarse a otros monitores en configuraciones extendidas;
    3. Las mascotas pueden aterrizar y quedarse de pie sobre las ventanas abiertas.
6. **Integración con la bandeja del sistema.** <details><summary>Ver detalles</summary>
    1. Abre el menú contextual haciendo clic derecho en el icono de la bandeja o en la propia mascota;
    2. Activa o desactiva el modo manual o el modo transparente (clic a través);
    3. Cambia de forma en los personajes con varias formas;
    4. Cierra mascotas individuales o sal del lanzador por completo;
    5. Mientras el lanzador está abierto, todas las mascotas activas se agrupan en un único icono de bandeja;
    6. Si se cierra el lanzador, cada mascota gestiona su propio icono de bandeja.
7. **Admite el inicio automático con el sistema y [otras funciones](#otras-funciones).**

### Vista previa

<table style="margin-left: auto; margin-right: auto;">
    <tr>
        <td> <img alt="demo1" width="250" src="https://raw.githubusercontent.com/isHarryh/Ark-Pets/v3.x/docs/imgs/demo_1.png"> </td>
        <td> <img alt="demo2" width="250" src="https://raw.githubusercontent.com/isHarryh/Ark-Pets/v3.x/docs/imgs/demo_2.png"> </td>
        <td> <img alt="demo3" width="250" src="https://raw.githubusercontent.com/isHarryh/Ark-Pets/v3.x/docs/imgs/demo_3.png"> </td>
    </tr>
</table>

### Hoja de ruta

Actualizaciones previstas para el futuro:

- Internacionalización y diseño adaptable
- Descarga de recursos bajo demanda
- Soporte para las líneas de voz de los operadores
- Actualización de las versiones de las bibliotecas principales
- Recordar opciones como el modo transparente entre sesiones

### Recursos útiles

- **Registro de cambios** (no traducido) > [Ver aquí](../zh_CN/CHANGELOG.md)
- **Preguntas frecuentes** > [Ver aquí](FAQ.md)
- **Aviso de telemetría** > [Ver aquí](Telemetry.md)

## Instrucciones de uso

Actualmente es compatible con Windows 7 o superior.

### Inicio rápido

1. Ve a la [**página de Releases**](https://github.com/isHarryh/Ark-Pets/releases) y descarga el instalador más reciente **ArkPets-Setup.exe**.
2. Ejecuta el instalador para completar la instalación. Al terminar, abre el cliente de ArkPets.
3. **Antes del primer uso hay que descargar los archivos de modelos.** En el lanzador, ve a la sección "Modelos", abre el panel "Gestionar modelos" y pulsa "Descargar modelos".
4. Busca y elige el personaje que quieras en la pestaña "Modelos" y pulsa "Lanzar" en la esquina inferior izquierda para que aparezca tu mascota.

> Notas:
> - Para cerrar una mascota, haz clic derecho sobre el personaje o sobre el icono de ArkPets en la bandeja del sistema y pulsa "Salir".
> - Si por problemas de red no puedes descargar desde la aplicación, visita el [repositorio ArkModels](https://github.com/isHarryh/Ark-Models), descarga el archivo comprimido manualmente y pulsa "Importar .zip" en el panel "Gestionar modelos".
> - Para actualizar desde v2.x o v3.x no hace falta desinstalar la versión anterior; basta con ejecutar el nuevo instalador.
> - El idioma de la interfaz se puede cambiar en "Opciones" > "Avanzado" > "Idioma". Por defecto el lanzador está en español; también puedes elegir chino simplificado o "Automático" para seguir el idioma del sistema.

### Otras funciones

A continuación se destacan algunas funciones clave; encontrarás más opciones dentro del propio lanzador.

#### Funciones de la mascota

- **Inicio automático**: activa el inicio automático en "Opciones" del lanzador para que tu última mascota se abra al iniciar Windows.
- **Control manual**: activa el "Modo manual" desde el menú de la bandeja para mover a tu mascota con las flechas izquierda y derecha, o cambiar de acción con las flechas arriba y abajo.
- **Modo transparente**: evita clics accidentales mientras juegas o ves vídeos ignorando todas las interacciones del ratón, que pasan a las ventanas de debajo.
- **Distancia a la barra de tareas**: si la mascota no detecta bien la posición de la barra de tareas (y queda "hundida"), ajusta manualmente su altura en la pestaña "Conducta".
- **Contornos resaltados y sombras**: recrea el efecto de selección de la base del juego junto con sombras direccionales que dan profundidad. Puedes desactivarlos en "Opciones" para reducir el consumo en equipos modestos.

#### Funciones del lanzador

- **Tablón de anuncios**: pulsa el botón "Anuncios" de la barra lateral para ver novedades y guías. El tablón se abre automáticamente al iniciar si hay anuncios sin leer.
- **Actualización de modelos en línea**: busca y descarga actualizaciones de modelos desde "Modelos" > "Gestionar modelos".
- **Actualizaciones del programa**: busca e instala actualizaciones directamente desde "Opciones".
- **Integración con MirrorChyan**: desde la v3.9 se integra [MirrorChyan (Mirror酱)](https://mirrorchyan.com/) para ofrecer descargas de alta velocidad.

### Uso avanzado

Además del instalador descrito en [Inicio rápido](#inicio-rápido):

- Descarga el archivo portable `.zip` para descomprimirlo y ejecutarlo sin instalación.
- Ejecuta directamente el `.jar` independiente si tienes instalado un entorno [Java](https://www.java.com) `JDK17` (nota: el inicio automático no está disponible al ejecutar el JAR).
- Consulta la [guía de línea de comandos](CmdLine.md) para lanzar mascotas mediante programas.
- Consulta la [guía de modelos personalizados](CustomModel.md) para importar tus propios modelos.
- Desactiva "Lanzar mascota como proceso en segundo plano" en las opciones del lanzador si quieres capturar a las mascotas con programas de streaming como OBS.

Las versiones nativas para macOS y Linux están en desarrollo.

## Acerca de

### Agradecimientos

Muchas gracias a todas las personas y comunidades que han apoyado el desarrollo de ArkPets.

- Consulta [Créditos y dependencias de terceros](Credits.md)

### Licencia

Este proyecto se distribuye bajo la **licencia GPL-3.0**. Puedes modificar y distribuir libremente el código fuente siempre que conserves los avisos de copyright y que las obras derivadas sigan siendo de código abierto bajo los mismos términos.

### Contribuir

Las contribuciones mediante [Issues](https://github.com/isHarryh/Ark-Pets/issues) y pull requests son muy bienvenidas. Revisa las entradas existentes para evitar duplicados y rellena por completo la plantilla de issue.

- Consulta la [Wiki para desarrolladores](https://github.com/isHarryh/Ark-Pets/wiki)

### Proyectos relacionados

Proyectos del ecosistema de ArkPets:

- [isHarryh / Ark-Models](https://github.com/isHarryh/Ark-Models): repositorio de modelos Spine de *Arknights*
- [litwak913 / Ark-Pets-Integration](https://github.com/litwak913/Ark-Pets-Integration): biblioteca de integración con otros sistemas de escritorio
- [fuyufjh / ArkPets-Web](https://github.com/fuyufjh/ArkPets-Web): implementación independiente de ArkPets renderizada en la web
- [isHarryh / Ark-Unpacker](https://github.com/isHarryh/Ark-Unpacker): utilidad para extraer recursos del juego
- [Aloento / SuperSpineViewer](https://github.com/Aloento/SuperSpineViewer): herramienta para inspeccionar y visualizar recursos Spine

-----

<div align="center">
   <p><i>Historial de estrellas en GitHub</i></p>
   <picture>
      <!--suppress HtmlUnknownTarget -->
      <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=isHarryh/Ark-Pets&type=date&theme=dark&legend=top-left&sealed_token=-hBNTJMB8JJLlN0Nzzg9Vd9lUkK3fVRMRHpHjy0cBTUzdR0niBpUbRQ8qVof2QRG1UC2k8L9OVvkra1_RHYwzV9IBgA2zY9nPbzZAsAUD3xfYHg5FtO-vw" />
      <!--suppress HtmlUnknownTarget -->
      <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=isHarryh/Ark-Pets&type=date&legend=top-left&sealed_token=-hBNTJMB8JJLlN0Nzzg9Vd9lUkK3fVRMRHpHjy0cBTUzdR0niBpUbRQ8qVof2QRG1UC2k8L9OVvkra1_RHYwzV9IBgA2zY9nPbzZAsAUD3xfYHg5FtO-vw" />
      <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=isHarryh/Ark-Pets&type=date&legend=top-left&sealed_token=-hBNTJMB8JJLlN0Nzzg9Vd9lUkK3fVRMRHpHjy0cBTUzdR0niBpUbRQ8qVof2QRG1UC2k8L9OVvkra1_RHYwzV9IBgA2zY9nPbzZAsAUD3xfYHg5FtO-vw" />
   </picture>
</div>