# Historial de Releases — Zinko Stickers

Directorio central de control de versiones y notas de lanzamiento. Este directorio es la fuente de verdad para saber que version esta publicada en GitHub Releases y que cambios corresponden a la siguiente version en desarrollo.

## Estado Actual

- **Ultima release publicada**: `v1.3.0` (`versionCode: 4`)
- **Release en desarrollo (UNRELEASED)**: `v1.4.0` (`versionCode: 5`)

## Registro de Versiones

| Version | versionCode | Estado | Archivo | Resumen |
|---|---|---|---|---|
| `v1.4.0` | `5` | `UNRELEASED` | [v1.4.0.md](./v1.4.0.md) | Ordenamiento persistente de packs, buscador en dialogos destino, filtro visible permanente, inicio con 0 packs y confirmacion al borrar stickers |
| `v1.3.0` | `4` | `RELEASED` | [v1.3.0.md](./v1.3.0.md) | Mover stickers, compartir desde Android, tray icon flexible, placeholders transparentes, recorte inteligente, paralelismo WebP y control de velocidad de video |
| `v1.2.0` | `3` | `RELEASED` | [v1.2.0.md](./v1.2.0.md) | Actualizaciones in-app (GitHub Releases), actualizacion de packs en WhatsApp (`image_data_version`), recorte animado no destructivo y descarga resiliente de YouTube |

## Reglas de Mantenimiento

- Solo puede existir un archivo en estado `UNRELEASED` a la vez.
- Todo archivo marcado como `RELEASED` es inmutable y no debe modificarse en tareas posteriores.
- La version y `versionCode` en `app/build.gradle.kts` deben ser siempre congruentes con la release activa.
- Ver el procedimiento completo en [.agents/skills/release-tracker/SKILL.md](../.agents/skills/release-tracker/SKILL.md).
