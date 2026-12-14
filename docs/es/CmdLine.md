Documentación complementaria de ArkPets
# Interfaz de línea de comandos

Cómo lanzar ArkPets desde la línea de comandos (CLI).

### Requisitos previos
El directorio actual de la consola **debe ser la carpeta que contiene el ejecutable**; de lo contrario pueden producirse errores en tiempo de ejecución.

### Sintaxis
`ArkPets.exe`:
```
ArkPets [--direct-start [--config <path>] [--load-lib <path>]]
        [--quiet|--warn|--info|--debug]
```

| Opción                | Descripción                                                                                                                                      |
|:----------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------|
| `--direct-start`      | Lanza la mascota inmediatamente, sin abrir la interfaz gráfica. (v1.5.1+)                                                                        |
| `--quiet`             | Establece el nivel de registro en `ERROR`; solo se registran errores. (v2.0.0+)                                                                  |
| `--warn`              | Establece el nivel de registro en `WARN`; se registran advertencias y errores. (v2.0.0+)                                                         |
| `--info`              | Establece el nivel de registro en `INFO` (predeterminado). (v2.0.0+)                                                                             |
| `--debug`             | Establece el nivel de registro en `DEBUG`, con registro de diagnóstico detallado y las [funciones de depuración](Debug.md). (v2.0.0+)             |
| * `--config <path>`   | Carga un archivo de configuración concreto al iniciar. (v3.11.0+)                                                                                |
| * `--load-lib <path>` | *Utilidad de depuración:* carga bibliotecas externas (como [RenderDoc](https://renderdoc.org)); `<path>` es la ruta absoluta del archivo. (v3.5.0+) |

*Las opciones marcadas con asterisco (`*`) requieren `--direct-start`.*

### Ejemplo
```shell
cd /d D:\MyArkPets
ArkPets --direct-start --debug
```

Si usas la distribución `.jar`, antepón `java -jar ArkPets.jar` a los comandos o apunta directamente a `ArkPets.jar`. Indica siempre los nombres de archivo y rutas completos.

### Opciones de la JVM
Las siguientes opciones no son argumentos de la aplicación, sino opciones de la JVM. En las versiones instaladas, añade una nueva línea `java-options=...` en `app/ArkPets.cfg`.

| Opción                         | Descripción                                                                                                                                                                                  |
|:-------------------------------|:---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `-Darkpets.useSystemFont=true` | Hace que el lanzador use las fuentes del sistema en lugar de la Source Han Sans incluida. Útil si las fuentes instaladas localmente provocan texto ilegible. (v3.14.0+)                       |
| `-Darkpets.usesystemfont=true` | Nombre antiguo, todavía admitido. Se eliminará en la v4.x. (v3.10.0+)                                                                                                                         |
| `-Darkpets.trustAllSsl=true`   | Desactiva la verificación de certificados HTTPS. Úsala solo para diagnosticar problemas con proxies autofirmados; aumenta mucho el riesgo de ataques de intermediario. (v3.14.0+)              |
