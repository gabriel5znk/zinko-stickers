# Plan revisado — Sistema de Control de Versiones, Changelog por Release y Skill de Seguimiento (Zinko Stickers)
> Generado a partir de solicitud directa del usuario el 2026-11-26. Fuente: requerimientos expresados en conversación.
> Suposiciones hechas:
> - El repositorio usa GitHub Releases (`Zinko5/zinko-stickers`) como fuente de verdad para las actualizaciones in-app mediante `AppUpdateManager`.
> - La aplicación compara el `tag_name` de GitHub Releases (formato semántico `vX.Y.Z` o `X.Y.Z`) contra `BuildConfig.VERSION_NAME` definido en `app/build.gradle.kts`.
> - Actualmente `app/build.gradle.kts` tiene `versionCode = 4` y `versionName = "1.3.0"`, pero no se ha verificado en GitHub si el tag `v1.3.0` ya fue publicado o sigue pendiente.
> - El agente tiene prohibido ejecutar comandos Git directamente; cualquier creación de tags o commits de release debe entregarse al usuario como comando manual.

## Resumen ejecutivo
- Puntos viables: 4
- Puntos con matices: 3
- Puntos que requieren decisión previa: 0 (todas resueltas con el usuario)
- Puntos imposibles/reemplazados: 0
- Orden de implementación sugerido: Fase 1 (Definir estructura de `releases/` y estado inicial) -> Fase 2 (Crear la skill en `.agents/skills/release-tracker/`) -> Fase 3 (Integrar regla always-on en `.agents/rules/` y enlace con `memory-bank/`)

## Decisiones confirmadas
1. **Estado actual de la versión 1.3.0**: Confirmado por el usuario que `v1.3.0` (`versionCode 4`) ya fue publicada en GitHub Releases. Quedará registrada como `RELEASED` (última release lanzada), sin archivo `UNRELEASED` activo hasta que inicie el primer cambio de la siguiente versión (`v1.3.1` o `v1.4.0`, `versionCode 5`).
2. **Momento de incremento de versión en código**: Se decide incrementar `versionName` y `versionCode` en `app/build.gradle.kts` **al iniciar** el primer cambio de una nueva release `UNRELEASED`. Motivo: mantiene congruencia continua entre código y `releases/`, evita que compilaciones de desarrollo compartan `versionCode` o `versionName` con la release ya publicada, y evita que `AppUpdateManager` confunda builds en desarrollo con la última release de GitHub.
3. **Mecanismo de activación en cada tarea**: Confirmado crear una regla breve `alwaysApply: true` en `.agents/rules/` que obligue a consultar y aplicar la skill `release-tracker` en cada tarea que modifique la app.
4. **Nombres de carpeta y skill**: Confirmado el directorio `releases/` en la raíz del proyecto y la skill `.agents/skills/release-tracker/`.

---

## Fichas

## 1. Estructura del directorio de releases y archivo índice de estado

**Estado original**: `[viable]`
**Contexto**: Actualmente los cambios de cada versión están dispersos en `memory-bank/activeContext.md`, `memory-bank/progress.md` y archivos de especificaciones, sin un lugar único que indique qué release ya salió y cuál está en curso.
**Objetivo**: Contar con un directorio dedicado en la raíz del repositorio que centralice el historial por versión y muestre de un vistazo la última release publicada y la release pendiente.
**Comportamiento esperado**:
- Existe un directorio `releases/` en la raíz del proyecto.
- Dentro existe un archivo índice (por ejemplo, `releases/README.md`) que indica explícitamente dos datos en su cabecera: la última versión publicada en GitHub Releases y la versión actualmente en desarrollo (pendiente de lanzamiento), junto con el `versionCode` correspondiente.
- Cada versión tiene su propio archivo individual nombrado de forma uniforme (por ejemplo, `v1.2.0.md`, `v1.3.0.md`).
- No debe existir más de una versión en estado pendiente/en desarrollo al mismo tiempo.
**Restricciones y decisiones tomadas**:
- Se elige un archivo por release en lugar de un único `CHANGELOG.md` monolítico porque el usuario pidió explícitamente un directorio por release con su estado individual, lo que además facilita copiar el contenido exacto de una versión hacia GitHub Releases.
- Se prohíbe el uso de emojis en estos archivos Markdown para cumplir las reglas globales del proyecto.
**Comprobaciones previas**:
- Confirmar la decisión pendiente sobre el estado real de `v1.3.0`.
**Riesgos y mitigaciones**:
- Desincronización entre el archivo índice y los archivos individuales -> La skill obligará a actualizar el índice únicamente al iniciar o cerrar una release, manteniendo la regla de una sola release activa.
**Dependencias**: Ninguna (es la base de las fichas siguientes).
**Criterios de aceptación**:
- [ ] Existe el directorio `releases/` con un archivo índice claro.
- [ ] El índice distingue inequívocamente la última versión lanzada de la versión pendiente.
- [ ] Cada archivo de release sigue una convención de nombres consistente (`vX.Y.Z.md`).

---

## 2. Plantilla estándar de archivo por release orientada a GitHub Releases

**Estado original**: `[viable]`
**Contexto**: `AppUpdateManager` lee el campo `body` de la API de GitHub Releases y lo muestra directamente al usuario dentro de `AppUpdateDialog` en la app Android.
**Objetivo**: Estandarizar el contenido de cada archivo `releases/vX.Y.Z.md` para que sirva tanto como registro técnico interno como descripción lista para publicar en GitHub Releases.
**Comportamiento esperado**:
- Cada archivo de release incluye una cabecera de metadatos breve: versión (`vX.Y.Z`), `versionCode` entero, estado (`UNRELEASED` o `RELEASED`) y fecha de publicación (o "Pendiente").
- El cuerpo del documento separa claramente las secciones pensadas para el usuario final y notas de release (Novedades, Mejoras, Correcciones) de una sección breve de notas técnicas o verificación si hace falta.
- Al publicar en GitHub Releases, el texto de las secciones de usuario puede copiarse directamente sin necesidad de reescribirlo.
- No se incluyen detalles internos irrelevantes para el usuario final dentro de la sección pública de notas de la release.
**Restricciones y decisiones tomadas**:
- Se evita incluir metadatos pesados o formatos propietarios; Markdown estándar compatible con GitHub Flavored Markdown y con el visor de texto de `AppUpdateDialog`.
**Comprobaciones previas**:
- Revisar cómo renderiza `AppUpdateDialog` el texto de `releaseNotes` para asegurar que el formato elegido se lea bien en móvil (listas simples, sin tablas anchas en la sección pública).
**Riesgos y mitigaciones**:
- Notas demasiado técnicas o extensas que se vean mal en la pantalla del diálogo in-app -> Separar en la plantilla las secciones orientadas al usuario (listas cortas y claras) de las notas internas de desarrollo.
**Dependencias**: Depende de la Ficha 1.
**Criterios de aceptación**:
- [ ] Existe una plantilla definida (dentro de los recursos de la skill) con metadatos de estado, `versionCode`, secciones públicas y notas técnicas.
- [ ] El formato de las secciones públicas es limpio, sin emojis y apto para mostrarse en `AppUpdateDialog`.

---

## 3. Registro inicial del historial reciente y estado base

**Estado original**: `[viable con matices]`
**Contexto**: El proyecto ya cuenta con historial documentado en `memory-bank/` para versiones previas (`v1.0.0`, `v1.1.0`, `v1.2.0`, `v1.3.0`).
**Objetivo**: Poblar el directorio `releases/` con el estado base del proyecto sin duplicar trabajo innecesario ni inventar información.
**Comportamiento esperado**:
- Se crean los archivos de las releases pasadas relevantes ya documentadas en `memory-bank/` (al menos `v1.2.0.md` y `v1.3.0.md`, o desde `v1.0.0.md` si se reconstruye brevemente desde el Memory Bank) marcadas como `RELEASED` si ya fueron publicadas.
- Si `v1.3.0` sigue pendiente de lanzamiento, su archivo queda marcado como `UNRELEASED` con los cambios ya listados en `activeContext.md`. Si ya salió, se marca `RELEASED` y se deja preparado o definido cuándo se abre la siguiente versión.
- No se inventan fechas ni cambios que no figuren en los archivos del repositorio.
**Restricciones y decisiones tomadas**:
- Los archivos marcados como `RELEASED` quedan congelados tras esta inicialización; nunca se editan al trabajar en tareas futuras.
**Comprobaciones previas**:
- Recibir confirmación del usuario sobre si `v1.3.0` ya está publicada en GitHub Releases y cuál es el historial mínimo deseado hacia atrás.
**Riesgos y mitigaciones**:
- Ambigüedad sobre si `v1.3.0` ya tiene tag en GitHub -> Bloqueado hasta confirmar con el usuario en las decisiones pendientes.
**Dependencias**: Depende de las Fichas 1 y 2, y de la Decisión pendiente 1.
**Criterios de aceptación**:
- [ ] El archivo índice refleja con exactitud la última release lanzada y la versión actual en curso.
- [ ] Los archivos de versiones ya publicadas están marcados como `RELEASED` y no contienen tareas pendientes.

---

## 4. Creación de la skill de seguimiento de releases y documentación continua

**Estado original**: `[viable con matices]`
**Contexto**: El usuario solicita una skill que garantice que en cada tarea realizada se documenten los cambios en la release aún no lanzada, manteniendo un sistema limpio a largo plazo.
**Objetivo**: Crear la skill en `.agents/skills/<nombre>/SKILL.md` con instrucciones claras, concisas y verificables para documentar cambios únicamente en la release activa no publicada.
**Comportamiento esperado**:
- La skill sigue la estructura oficial de Antigravity: frontmatter YAML (`name`, `description` en tercera persona indicando cuándo activarse), procedimiento paso a paso y enlace a plantilla de referencia en `references/` para no saturar el contexto.
- Define el flujo obligatorio al implementar cualquier cambio (feature, fix, mejora, refactor relevante):
  1. Consultar el índice en `releases/` para identificar la release activa `UNRELEASED`. Si no hay ninguna abierta, abrir la siguiente versión según versionado semántico antes de documentar.
  2. Añadir o actualizar los cambios realizados exclusivamente en el archivo de esa release `UNRELEASED`.
  3. Verificar que no se modificaron archivos de releases marcadas como `RELEASED`.
  4. Verificar congruencia con el código (Ficha 5).
- Incluye una regla explícita de limpieza a largo plazo: evitar entradas duplicadas, agrupar mejoras incrementales sobre la misma funcionalidad bajo un mismo ítem claro, y no documentar cambios puramente internos sin impacto o borradores descartados.
**Restricciones y decisiones tomadas**:
- En `SKILL.md` solo reside el procedimiento y las reglas operativas; no se almacenan listas de cambios ni historial dentro de la propia skill para que sea mantenible y limpia a largo plazo.
- Se mantiene la regla de no usar emojis en `SKILL.md` ni en las plantillas.
**Comprobaciones previas**:
- Revisar que el nombre de la skill sea en minúsculas con guiones y no colisione con skills existentes en `.agents/skills/`.
**Riesgos y mitigaciones**:
- Sobrecarga de contexto si `SKILL.md` es muy largo -> Aplicar divulgación progresiva dejando la plantilla en `references/release-template.md`.
- Duplicidad con `memory-bank/` -> Definir que `releases/` es la fuente de verdad de los cambios de versión y `memory-bank/` solo referencia la versión activa y decisiones arquitectónicas, sin copiar dos veces el changelog detallado.
**Dependencias**: Depende de las Fichas 1 y 2.
**Criterios de aceptación**:
- [ ] Existe `.agents/skills/<nombre>/SKILL.md` con frontmatter válido y procedimiento paso a paso.
- [ ] Existe la plantilla de release en `references/` dentro de la skill.
- [ ] La skill prohíbe explícitamente editar releases en estado `RELEASED`.
- [ ] La skill define cómo evitar duplicación entre `releases/` y `memory-bank/`.

---

## 5. Verificación de congruencia entre documentación de release y código fuente

**Estado original**: `[viable con matices]`
**Contexto**: `AppUpdateManager` compara el `tag_name` remoto de GitHub Releases con `BuildConfig.VERSION_NAME`, y Android usa `versionCode` para permitir actualizaciones del APK. Una discrepancia hace que el sistema de actualización automática no detecte versiones nuevas o muestre la versión incorrecta.
**Objetivo**: Garantizar que el estado de la versión en `releases/` sea siempre congruente con `app/build.gradle.kts` y con la lógica de comparación de `AppUpdateManager`.
**Comportamiento esperado**:
- La skill incluye un paso obligatorio de verificación de congruencia que revisa `app/build.gradle.kts` (`versionName` y `versionCode`).
- `versionName` en `app/build.gradle.kts` debe usar formato semántico estricto `X.Y.Z` (sin prefijo `v`, ya que `AppUpdateManager` normaliza la `v` del tag de GitHub pero muestra `BuildConfig.VERSION_NAME` en la UI).
- `versionCode` debe ser estrictamente mayor que el de la última release publicada en `releases/`.
- Ninguna release en estado `UNRELEASED` puede compartir el mismo `versionName` o `versionCode` que una release en estado `RELEASED`.
- Si se detecta inconsistencia (por ejemplo, se empieza trabajo nuevo manteniendo la versión ya publicada), el procedimiento exige corregir `app/build.gradle.kts` o señalarlo antes de dar la tarea por terminada.
**Restricciones y decisiones tomadas**:
- No se automatiza mediante scripts que modifiquen Gradle sin control; la verificación forma parte del checklist de la skill para mantener transparencia.
**Comprobaciones previas**:
- Confirmar la Decisión pendiente 2 (si el bump en `app/build.gradle.kts` ocurre al abrir la release nueva o al cerrarla).
**Riesgos y mitigaciones**:
- Si el bump se dejara solo para el final, las compilaciones de prueba intermedias tendrían la misma versión que la ya publicada -> Se recomienda hacer el bump al abrir la release `UNRELEASED`, sujeto a confirmación del usuario.
**Dependencias**: Depende de la Ficha 4 y de la Decisión pendiente 2.
**Criterios de aceptación**:
- [ ] El procedimiento valida que `versionName` en `app/build.gradle.kts` coincida con la release `UNRELEASED` activa (o siga la política elegida).
- [ ] El procedimiento valida que `versionCode` sea estrictamente superior al de la última release publicada.
- [ ] Se valida compatibilidad con el parser semántico de `AppUpdateManager`.

---

## 6. Procedimiento de cierre y promoción de release (incluyendo comandos Git manuales)

**Estado original**: `[viable]`
**Contexto**: El agente tiene prohibido ejecutar comandos Git directamente; debe entregar los comandos exactos al usuario. Además, `AppUpdateManager` requiere que en GitHub Releases exista un tag coincidente y un archivo `.apk` adjunto.
**Objetivo**: Definir en la skill el flujo exacto cuando el usuario decide publicar o cerrar la release pendiente.
**Comportamiento esperado**:
- Al cerrar una release, la skill guía al agente para:
  1. Verificar congruencia final de `versionName` y `versionCode` en `app/build.gradle.kts`.
  2. Ejecutar pruebas unitarias y compilación del APK de release.
  3. Cambiar el estado del archivo `releases/vX.Y.Z.md` de `UNRELEASED` a `RELEASED` con la fecha actual y actualizar el índice en `releases/`.
  4. Actualizar `memory-bank/activeContext.md` y `memory-bank/progress.md` con el cierre de la versión.
  5. Entregar al usuario el bloque de comandos Git exactos (commit, tag `vX.Y.Z` y push) para que los ejecute manualmente, junto con las notas públicas listas para copiar en GitHub Releases y el recordatorio de adjuntar `app-release.apk`.
**Restricciones y decisiones tomadas**:
- Nunca ejecutar comandos `git` desde herramientas del agente.
- No crear automáticamente el archivo de la siguiente release al cerrar una, salvo que haya trabajo nuevo pendiente (para no dejar archivos `UNRELEASED` vacíos).
**Comprobaciones previas**:
- Verificar que `AppUpdateManager` sigue buscando un asset terminado en `.apk` en `releases/latest`.
**Riesgos y mitigaciones**:
- Crear archivos `UNRELEASED` vacíos por adelantado genera ruido -> Solo se crea un nuevo archivo `UNRELEASED` cuando comienza la primera tarea posterior a una release publicada.
**Dependencias**: Depende de las Fichas 4 y 5.
**Criterios de aceptación**:
- [ ] La skill documenta el checklist completo de cierre de release.
- [ ] Se respeta la restricción de no ejecutar Git directamente, entregando los comandos listos al usuario.
- [ ] Se evita dejar archivos `UNRELEASED` vacíos tras cerrar una versión.

---

## 7. Integración con el sistema de reglas de Antigravity para activación garantizada

**Estado original**: `[viable con matices]`
**Contexto**: Según la documentación de personalización de Antigravity, las skills usan carga progresiva (solo se lee su descripción al inicio y se activan si el modelo lo decide), mientras que las reglas con `alwaysApply: true` en `.agents/rules/` se cargan en todas las sesiones.
**Objetivo**: Asegurar que el procedimiento de registro de versiones se cumpla de forma consistente en cada sesión sin depender de que el usuario lo recuerde manualmente.
**Comportamiento esperado**:
- Se añade una regla concisa en `.agents/rules/` (o se integra en `.agyrules.md`) con `alwaysApply: true` que indique: ante cualquier cambio funcional, corrección o ajuste de versión en el proyecto, se debe consultar y seguir la skill de seguimiento de releases.
- La regla se mantiene mínima (pocas líneas) para no consumir contexto innecesario; toda la lógica y plantillas viven en la skill.
**Restricciones y decisiones tomadas**:
- No duplicar las instrucciones de la skill dentro de la regla; la regla solo actúa como disparador obligatorio.
**Comprobaciones previas**:
- Confirmar la Decisión pendiente 3 con el usuario.
**Riesgos y mitigaciones**:
- Si el usuario prefiere no tener una regla always-on, la skill dependerá de una descripción muy precisa y de que el usuario o el agente la invoquen -> Se deja como decisión explícita para el usuario.
**Dependencias**: Depende de la Ficha 4 y de la Decisión pendiente 3.
**Criterios de aceptación**:
- [ ] Si se aprueba, existe una regla breve en `.agents/rules/` que referencia la skill sin duplicar su contenido.
- [ ] La descripción en `SKILL.md` describe con precisión cuándo debe activarse la skill.

---

## Anexo: cambios respecto al plan original
- Idea original "documentar en la skill lo que falta por lanzarse" -> Separada en dos piezas (Ficha 1 y Ficha 4): la **skill** contiene el procedimiento inmutable y las reglas limpias, mientras que los cambios pendientes por lanzarse se documentan en el directorio **`releases/`** dentro del archivo activo `UNRELEASED`, evitando mezclar código de procedimiento con datos cambiantes de cada versión.
- Idea original "que en cada cosa que hagas se documente" -> Añadida la Ficha 7 sobre el mecanismo de carga progresiva de skills vs reglas `alwaysApply: true` en Antigravity, ya que una skill por sí sola no garantiza ejecutarse en cada turno si no hay un disparador en reglas.
- Idea original "asegurar que el código sea congruente" -> Concretada en la Ficha 5 vinculando directamente `app/build.gradle.kts` (`versionName`, `versionCode`) con el comportamiento real observado en `AppUpdateManager`.
