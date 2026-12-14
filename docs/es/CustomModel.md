Documentación complementaria de ArkPets
# Modelos personalizados

Guía para importar modelos de animación Spine personalizados en ArkPets.
> **Nota:**  
> Esta guía se aplica a ArkPets v3.x. La estructura de los modelos varía entre versiones principales.

### Requisitos previos
1. **Conocer la estructura y la sintaxis de JSON.**
2. Los modelos importados **deben usar la versión 3.8 de Spine** (la misma que usa Arknights). Las versiones de Spine no son retrocompatibles. Puedes comprobar la versión de un esqueleto abriendo el archivo `.skel` con un editor de texto y mirando la cadena de la cabecera binaria.
3. Los modelos personalizados deben seguir la nomenclatura de animaciones de Arknights. Para más detalles, consulta el enum `AnimType` en `cn.harryh.arkpets.animations.AnimClip`.

### Guía paso a paso
Este ejemplo muestra cómo añadir un modelo de operador personalizado llamado `MyModel`:

1. En el directorio de trabajo de la aplicación (en adelante, el directorio raíz), crea un archivo de metadatos `models_data.json` y una carpeta principal de modelos `models`.  
   Rellena `models_data.json` con la siguiente estructura (los campos marcados con `*` son obligatorios):
   ```json
   // Ejemplo de models_data.json:
   {
       "storageDirectory": {
           // * Nombre de la carpeta para cada tipo de modelo
           "Operator": "models"
        },
       "sortTags": {
            // Descripción localizada de cada etiqueta de modelo
            "Operator": "Operator",
            "Skinned": "Outfit"
        },
        "gameDataVersionDescription": "xxxxx", // Descripción de la versión de datos del juego
        "gameDataServerRegion": "zh_CN", // Descripción de la región del servidor del juego
        "data": {
            // * Información de cada modelo
            // ...
        },
        "arkPetsCompatibility": [2, 2, 0] // Identificador de versión de compatibilidad con ArkPets
   }
   ```
   > Consejos:
   > 1. El conjunto de datos y la carpeta principal de modelos también pueden importarse directamente desde "Gestionar modelos" en el lanzador.
   > 2. Se permiten nombres de carpeta personalizados, siempre que se indique la correspondencia clave-valor (p. ej., `"TipoDePersonaje": "NombreDeCarpeta"`) en `storageDirectory`.
   > 3. El estándar JSON no admite comentarios; elimínalos todos antes de guardar.
2. Coloca los recursos del modelo (`.atlas`, `.png`, `.skel`) en una misma subcarpeta (p. ej., `my_model`) y mueve esa subcarpeta a la carpeta principal (`models`).
3. Añade la entrada de metadatos de tu modelo dentro del diccionario `data` de `models_data.json` (los campos marcados con `*` son obligatorios):
   ```json
   { // Ejemplos de objetos del campo `data`:
       "my_model": { // * Nombre de la carpeta del modelo
           "assetId": "build_my_model", // (Campo obsoleto; puede ignorarse)
           "type": "Operator", // * Tipo de modelo
           "style": "BuildingDefault", // Subtipo de modelo
           "name": "My Model", // * Nombre del personaje
           "sortTags": [
               // Etiquetas del modelo
               "Operator"
           ],
           "appellation": "My Model", // Apelativo del personaje
           "skinGroupId": "ILLUST", // ID de la colección de atuendos
           "skinGroupName": "Default Outfit", // Nombre de la colección de atuendos
           "assetList": { // * Lista de archivos de recursos
               ".atlas": "mymodel.atlas", // Nombre del archivo correspondiente
               ".png": [
                   // Si hay más de un archivo, puedes usar una lista
                   "mymodel1.png",
                   "mymodel2.png"
               ],
               ".skel": "mymodel.skel"
           }
       },
       "my_next_model": {
           // ...
       }
   }
   ```
4. Abre el lanzador de ArkPets y pulsa "Recargar" para volver a cargar la base de datos de modelos. Si tu modelo no aparece, revisa las rutas y la sintaxis del JSON.
