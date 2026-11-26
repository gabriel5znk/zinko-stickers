---
name: release-tracker
description: >-
  Manages version tracking, unreleased changelogs in releases/, and version
  congruence with app/build.gradle.kts and AppUpdateManager. Use this skill
  whenever implementing features, bug fixes, refactors, or preparing/closing a
  release in Zinko Stickers.
---

# Release Tracker

Procedimiento obligatorio para mantener sincronizado el historial de releases en `releases/`, la configuracion de version en `app/build.gradle.kts` y el sistema de actualizaciones in-app (`AppUpdateManager` contra GitHub Releases).

## Reglas Fundamentales

1. **Inmutabilidad de releases publicadas**: Nunca modificar archivos en `releases/` cuyo estado sea `RELEASED`.
2. **Unica release activa**: Como maximo puede existir un archivo en estado `UNRELEASED` a la vez.
3. **Congruencia continua con el codigo**: Al iniciar el primer cambio posterior a una release publicada, se debe abrir la nueva release `UNRELEASED` e incrementar inmediatamente `versionName` y `versionCode` en `app/build.gradle.kts`.
   - `versionName` debe usar formato semántico estricto `"X.Y.Z"` sin prefijo `v` (`AppUpdateManager` normaliza la `v` del tag de GitHub y muestra `BuildConfig.VERSION_NAME` en la interfaz).
   - `versionCode` debe ser un entero estrictamente mayor (+1) que el de la ultima release `RELEASED`.
4. **Limpieza a largo plazo**:
   - Agrupar ajustes iterativos sobre una misma funcionalidad bajo un unico punto claro en lugar de apilar entradas redundantes.
   - No documentar cambios puramente internos sin impacto o pruebas descartadas dentro de las notas publicas.
   - No duplicar el changelog detallado en `memory-bank/`; en `memory-bank/` solo se referencia la version activa y decisiones de arquitectura.
5. **Sin emojis**: No incluir emojis en `releases/`, plantillas ni notas de lanzamiento.

---

## Flujo 1: Documentar Cambios Durante el Desarrollo

Ejecutar este flujo al completar o modificar funcionalidades, correcciones o mejoras en la aplicacion:

1. **Consultar el estado actual**:
   - Leer `releases/README.md` para identificar la ultima release `RELEASED` y verificar si existe una release `UNRELEASED` activa.
2. **Abrir nueva release `UNRELEASED` si no existe ninguna**:
   - Determinar la siguiente version semantica segun el alcance del cambio (`PATCH` `X.Y.Z+1` para correcciones, `MINOR` `X.Y+1.0` para nuevas funcionalidades, `MAJOR` `X+1.0.0` para cambios mayores).
   - Crear `releases/vX.Y.Z.md` usando la plantilla [release-template.md](./references/release-template.md).
   - Actualizar `releases/README.md` indicando la nueva release `UNRELEASED` y añadiendo su fila en la tabla.
   - Actualizar `app/build.gradle.kts` con el nuevo `versionName` y `versionCode` (+1).
3. **Registrar el cambio en la release `UNRELEASED`**:
   - Editar exclusivamente el archivo `releases/vX.Y.Z.md` marcado como `UNRELEASED`.
   - Redactar el impacto para el usuario en `Notas de la Release (Publicas)` (Novedades, Mejoras o Correcciones) y los detalles de modulos/pruebas en `Notas Tecnicas (Internas)`.
   - Si el cambio refina algo ya anotado en esta misma release `UNRELEASED`, actualizar el punto existente para mantener el documento limpio.
4. **Verificar congruencia**:
   - Confirmar que `versionName` y `versionCode` en `app/build.gradle.kts` coinciden exactamente con el archivo `UNRELEASED` activo y son mayores que los de la ultima release `RELEASED`.

---

## Flujo 2: Cerrar y Publicar una Release

Ejecutar este flujo cuando el usuario decida lanzar o cerrar la release `UNRELEASED` activa:

1. **Verificar congruencia final**:
   - Comprobar `app/build.gradle.kts` (`versionName` y `versionCode`) frente a `releases/vX.Y.Z.md` y `releases/README.md`.
   - Revisar `releases/vX.Y.Z.md`: eliminar subsecciones publicas vacias y asegurar que `Notas de la Release (Publicas)` sea claro y apto para `AppUpdateDialog`.
2. **Validar compilacion y pruebas**:
   - Ejecutar `./gradlew test` y `./gradlew assembleRelease` (o el comando requerido por el proyecto) y confirmar que no hay fallos.
3. **Promover el estado a `RELEASED`**:
   - En `releases/vX.Y.Z.md`, cambiar **Estado** de `UNRELEASED` a `RELEASED` y registrar la fecha actual en **Fecha de publicacion**.
   - En `releases/README.md`, actualizar **Ultima release publicada** a `vX.Y.Z`, dejar **Release en desarrollo (UNRELEASED)** como "Ninguna activa actualmente" y actualizar la tabla.
   - No crear por adelantado el archivo de la siguiente release; se creara cuando inicie el proximo cambio.
4. **Sincronizar Memory Bank**:
   - Actualizar `memory-bank/activeContext.md` y `memory-bank/progress.md` indicando el cierre de `vX.Y.Z`.
5. **Entregar salida lista para GitHub Releases al usuario**:
   - Mostrar las notas publicas listas para copiar en el cuerpo de la release en GitHub.
   - Recordar adjuntar `app/build/outputs/apk/release/app-release.apk` (requerido por `AppUpdateManager`).
   - Entregar los comandos `git` exactos en bloque de texto para que el usuario los ejecute manualmente (nunca ejecutar comandos `git` directamente).
