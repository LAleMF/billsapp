# Billsapp

Aplicación Android para repartir gastos en grupo, desarrollada como proyecto final de **DAM**. Misma idea funcional que [PayFlow](https://github.com/LAleMF/payFlow), con arquitectura cliente-servidor por sockets y base de datos Oracle.

## Demo

No hay despliegue público. La funcionalidad se muestra en el vídeo del [portafolio](https://la-sm.github.io/Portafolio/).

## Stack

| Capa | Tecnología |
|------|------------|
| Cliente | Android (Kotlin), comunicación por sockets |
| Servidor | Java, Maven, puerto TCP 5000 |
| Base de datos | Oracle (scripts en `Scripts/`) |

## Estructura

```
Billsapp/
├── Cliente_Comunicaciones/   # App Android
├── Servidor_Comunicaciones/  # Servidor Java + CAD (acceso a datos)
└── Scripts/                  # DDL y datos de ejemplo Oracle
```

## Configuración local

### 1. Base de datos Oracle

1. Ejecuta `Scripts/Generación de BD.ddl` (y opcionalmente `Inserción de datos.txt`).
2. En `Servidor_Comunicaciones/`, copia `config.example.properties` a `config.properties`.
3. Rellena URL JDBC, usuario y contraseña de tu instancia Oracle.

`config.properties` **no se sube a Git** (está en `.gitignore`).

### 2. Servidor Java

```bash
cd Servidor_Comunicaciones
mvn compile exec:java -Dexec.mainClass="com.appcrud.comunicacion.Servidor"
```

El servidor escucha en el **puerto 5000**.

### 3. Cliente Android

En `Cliente_Comunicaciones/app/src/main/java/com/appcrud/ServerConfig.kt`, cambia `HOST` por la IP del PC donde corre el servidor (misma red Wi‑Fi que el móvil o emulador).

Abre el proyecto en Android Studio y ejecuta la app en dispositivo o emulador.

## Notas

- Pensado para pruebas en **red local** (centro educativo / desarrollo).
- Despliegue público del servidor o APK: no incluido por ahora.

## Autor

Luis Alejandro — proyecto académico DAM.
