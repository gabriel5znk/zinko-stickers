---
alwaysApply: true
---

# Control de Versiones y Releases

En cada tarea que modifique codigo fuente, funcionalidades, correcciones o configuracion de version de la aplicacion:

1. Cargar y seguir el procedimiento de [.agents/skills/release-tracker/SKILL.md](../skills/release-tracker/SKILL.md).
2. Documentar los cambios unicamente en la release activa con estado `UNRELEASED` dentro de `releases/` (abriendola e incrementando `app/build.gradle.kts` si no existe ninguna activa).
3. Nunca modificar archivos de releases marcadas como `RELEASED`.
4. Verificar siempre que `versionName` y `versionCode` en `app/build.gradle.kts` sean congruentes con `releases/README.md`.
