# Cycle Widget

Widget menstrual 2×2 para Android, inspirado en los anillos de Clue y Samsung Health.

<p align="center"><img src="docs/widget-preview.svg" width="280" alt="Vista ilustrativa del widget con datos ficticios"></p>

> Vista ilustrativa sobre un fondo oscuro. El widget real es transparente.

### Características

- Día actual del ciclo en el centro.
- Menstruación en rojo y ventana fértil estimada en morado.
- Duración promedio del ciclo y del período, y última variación.
- Cuenta regresiva para el próximo período estimado.
- Sincronización con Health Connect y almacenamiento local.

### Instalación

[![Build APK](https://github.com/dokiun/cycle-widget/actions/workflows/build.yml/badge.svg)](https://github.com/dokiun/cycle-widget/actions/workflows/build.yml)

1. Abre [GitHub Actions](https://github.com/dokiun/cycle-widget/actions) y selecciona una compilación exitosa.
2. Descarga el artefacto `cycle-widget-apk`, descomprímelo e instala `app-debug.apk`.
3. Abre la aplicación y autoriza Health Connect.
4. Añade **Cycle Widget** desde los widgets de Android.

### Privacidad

Los registros se procesan en el teléfono. No se envían a servidores. La disponibilidad del historial depende de los permisos y de la aplicación que registra los períodos.

Las predicciones son aproximadas y no deben utilizarse como método anticonceptivo.

Proyecto experimental · Kotlin · Health Connect
