# Plan revisado — Zinko Stickers
> Generado y actualizado a partir de las notas, capturas y aclaraciones del usuario el 2026-11-27. Fuente: solicitud directa en conversacion.
> Principios confirmados por el usuario:
> - Los paquetes son solo contenedores y no tienen duracion ni velocidad propia; cada sticker animado tiene su propia duracion y ajuste de velocidad independiente (tope WhatsApp: 9.6s).
> - La importacion de stickers animados (tanto desde galeria como desde URL) se realiza directamente a velocidad normal 1.0x y tope 9.6s, sin mostrar ajustes de velocidad previos.
> - Los ajustes de velocidad y duracion aparecen exclusivamente al editar un sticker ya cargado (junto con el recorte en la pantalla de ajuste/edicion).

## Resumen ejecutivo
- Puntos viables: 6 (Fichas 1, 2, 3, 4, 6 y 7)
- Puntos con matices: 3 (Fichas 5, 8 y 9)
- Puntos que requieren decision previa: 0
- Puntos imposibles/reemplazados: 0
- Orden de implementacion sugerido: Fase 1 (limpieza de flujos de creacion e importacion: fichas 1, 5 y 7) -> Fase 2 (correcciones de layout, truncamiento, alineacion y dialogo de actualizacion: fichas 2, 3, 4 y 6) -> Fase 3 (duracion real, limites logicos de sliders y preservacion/descarga de fuente hasta ~29s para edicion: ficha 8) -> Fase 4 (auditoria general de UI/UX en el resto de pantallas: ficha 9).

## Decisiones pendientes (bloquean implementacion)
Ninguna. Todas las definiciones de flujo han sido confirmadas por el usuario.

---

## Fichas

## 1. Ocultar ajustes de velocidad en anadir sticker e importar por URL (solo al editar)

**Estado original**: `[viable]`
**Contexto**: Actualmente aparece un boton de "Ajustes de velocidad" tanto en el dialogo inicial de anadir sticker animado (`AddAnimatedMediaOptionsDialog`) como dentro del dialogo de importar desde enlace (`UrlMediaImportDialog`).
**Objetivo**: Eliminar por completo las opciones de velocidad/duracion de ambos dialogos de entrada; tanto galeria como URL importan directamente a 1.0x (tope 9.6s), dejando los ajustes de velocidad exclusivamente al editar un sticker ya cargado (`CropScreen`).
**Comportamiento esperado**:
- En `AddAnimatedMediaOptionsDialog`, solo se muestran "Elegir de la galeria", "Importar desde enlace (URL)" y "Cancelar".
- En `UrlMediaImportDialog`, se elimina el boton y resumen de "Ajustes de velocidad"; al importar una URL animada, se procesa directamente a velocidad 1.0x con maximo 9.6s, igual que un video de galeria.
- Al pulsar editar en cualquier sticker animado ya cargado (`CropScreen`), el usuario dispone del boton de ajustes avanzados de velocidad junto al recorte.
**Restricciones y decisiones tomadas**:
- No conservar ningun estado de velocidad previo en los dialogos de importacion.
**Comprobaciones previas**:
- Verificar en `PackDetailScreen` que ningun dialogo de adicion o URL muestre `speedConfig` ni abra `VideoSpeedConfigDialog`.
**Riesgos y mitigaciones**:
- Ninguno; simplifica el flujo de importacion y unifica el comportamiento entre galeria y URL.
**Dependencias**: Ninguna.
**Criterios de aceptacion**:
- [ ] `AddAnimatedMediaOptionsDialog` no muestra "Ajustes de velocidad".
- [ ] `UrlMediaImportDialog` no muestra "Ajustes de velocidad" e importa a 1.0x (max 9.6s).
- [ ] Al editar un sticker animado en `CropScreen`, si esta disponible el acceso a ajustes de velocidad.

---

## 2. Corregir truncamiento en la barra superior de paquete abierto

**Estado original**: `[viable]`
**Contexto**: En la pantalla de detalle de paquete (`PackDetailScreen`), la barra superior (`TopAppBar`) coloca cinco iconos de accion simultaneos a la derecha (enlace, vista previa, metadatos/exportar, renombrar, eliminar), dejando tan poco ancho disponible al titulo que el nombre y subtitulo se cortan en textos ilegibles como `'k'` / `'Ani'`.
**Objetivo**: El titulo del paquete y su subtitulo (tipo animado/estatico, autor y conteo) deben leerse con claridad sin cortarse en fragmentos de dos o tres letras.
**Comportamiento esperado**:
- En pantallas de ancho estandar (360dp-412dp), el titulo del paquete muestra su nombre con elipsis limpia al final si excede una linea, sin comprimirse a 1-3 caracteres.
- Las acciones menos frecuentes ("Renombrar pack" y "Eliminar pack") se agrupan en un menu contextual de tres puntos (`MoreVert`), dejando en la barra superior maximo 3 acciones directas de flujo.
- No debe quedar texto partido en dos lineas dentro de la zona de titulo de la barra superior.
**Restricciones y decisiones tomadas**:
- Priorizar en barra superior acciones directas de flujo y mover acciones de administracion ("Renombrar", "Eliminar") al menu desplegable.
**Comprobaciones previas**:
- Medir en `PackDetailScreen` el ancho disponible del `title` frente a los `actions` en `TopAppBar`.
**Riesgos y mitigaciones**:
- Ocultar demasiado una accion usada -> mantener etiquetas claras en espanol e ingles dentro del menu desplegable.
**Dependencias**: Ninguna.
**Criterios de aceptacion**:
- [ ] En ancho de telefono estandar (~360dp), el titulo y tipo de pack no se cortan a fragmentos como `'k Ani'`.
- [ ] Todas las acciones anteriores siguen accesibles desde la barra superior o su menu de desbordamiento.

---

## 3. Evitar colision entre autor largo y contador de stickers en resumen del paquete

**Estado original**: `[viable]`
**Contexto**: En la tarjeta superior de resumen de `PackDetailScreen` (donde se muestra el nombre del pack, "Autor: ... • Animado (WebP)" y a la derecha "4 / 30 stickers"), la columna izquierda no limita su ancho respecto al indicador numerico derecho, provocando que un autor largo casi toque "stickers".
**Objetivo**: Mantener separacion visual fija y legible entre la informacion del autor/tipo y el contador de stickers sin importar la longitud del autor o nombre del pack.
**Comportamiento esperado**:
- La columna izquierda ocupa el ancho flexible disponible con separacion minima garantizada respecto al contador derecho.
- Si el nombre del autor es largo, se trunca limpiamente con elipsis sin acercarse al bloque de conteo.
- El contador derecho ("4 / 30 stickers") se mantiene compacto y alineado sin partirse ni comprimirse.
**Restricciones y decisiones tomadas**:
- Aplicar peso flexible en el bloque izquierdo, `Spacer` explicito y truncamiento con elipsis.
**Comprobaciones previas**:
- Revisar la tarjeta de resumen en `PackDetailScreen` y validar tambien las tarjetas en `PackListScreen`.
**Riesgos y mitigaciones**:
- Que el contador derecho se parta en dos lineas en pantallas estrechas -> reservar su ancho minimo sin compresion.
**Dependencias**: Ninguna.
**Criterios de aceptacion**:
- [ ] Con un autor de 40+ caracteres, existe un margen minimo visible entre el autor y el contador de stickers.
- [ ] El contador "X / 30 stickers" se muestra alineado y sin solapamientos en espanol e ingles.

---

## 4. Corregir alineacion y tamano de la etiqueta de estado en Exportacion a WhatsApp

**Estado original**: `[viable]`
**Contexto**: En `PackMetadataReviewScreen`, dentro de la tarjeta "Exportacion a WhatsApp", la etiqueta de estado ("Instalado (Actualizar)", "Listo para exportar", "Requisitos pendientes") comparte una fila horizontal con el titulo "Exportacion a WhatsApp". Cuando el texto es largo, la etiqueta se envuelve en dos lineas, crece en altura, queda desalineada y roza el titulo.
**Objetivo**: La cabecera de la tarjeta de exportacion debe verse limpia, alineada y proporcionada, sin que el badge de estado toque el titulo ni se deforme en varias lineas.
**Comportamiento esperado**:
- El titulo "Exportacion a WhatsApp" y la etiqueta de estado mantienen separacion clara y alineacion vertical centrada.
- La etiqueta de estado se presenta como pildora compacta de una sola linea (por ejemplo "Instalado", "Listo", "Pendiente"), sin envolver texto en bloques altos.
- Los botones principales debajo ("Actualizar en WhatsApp" y "Simular Chat / Vista Previa de WhatsApp") mantienen jerarquia visual clara y espaciado uniforme.
**Restricciones y decisiones tomadas**:
- Usar textos concisos de una linea para el badge de estado (ya que el boton principal debajo indica explicitamente "Actualizar en WhatsApp" o "Anadir a WhatsApp") y reservar peso flexible para el titulo.
**Comprobaciones previas**:
- Revisar los tres estados posibles del badge en `PackMetadataReviewScreen` en ambos idiomas.
**Riesgos y mitigaciones**:
- Perder contexto de actualizacion -> el propio boton principal de la tarjeta ya indica "Actualizar en WhatsApp".
**Dependencias**: Ninguna.
**Criterios de aceptacion**:
- [ ] En todos los estados y en ambos idiomas, el badge se mantiene en una linea y con separacion minima respecto al titulo.
- [ ] Ningun elemento de la cabecera toca o se superpone con otro.

---

## 5. Compactar advertencia de 9.6 segundos en importacion por URL mediante icono informativo flotante

**Estado original**: `[viable con matices]`
**Contexto**: En `UrlMediaImportDialog` (`PackDetailScreen`), existe un recuadro ambar extenso que explica la limitacion de 10 segundos de WhatsApp (9.6s en la app). Este bloque ocupa demasiado espacio vertical.
**Objetivo**: Reemplazar el bloque extenso por una insignia compacta en una linea (ej. "Solo 9.6s") junto a un icono de informacion; al pulsar el icono, se muestra la explicacion completa en un elemento flotante.
**Comportamiento esperado**:
- Dentro del dialogo de importacion por URL se muestra una fila o chip discreto (por ejemplo, "Solo primeros 9.6s" con un icono de informacion pulsable).
- Al pulsar el icono de informacion, se despliega un popup o sub-dialogo flotante legible con la explicacion completa del limite de tiempo de WhatsApp.
- Al cerrar el elemento flotante, el usuario continua en el dialogo de URL sin perder el enlace ingresado.
**Restricciones y decisiones tomadas**:
- Activar la explicacion flotante por toque/clic (no solo long-press) mediante un sub-dialogo ligero o `DropdownMenu`/`Popup` que no se recorte dentro del `AlertDialog`.
**Comprobaciones previas**:
- Verificar que el popup flotante no quede recortado por los bordes del dialogo padre en pantallas de 360dp.
**Riesgos y mitigaciones**:
- Recorte en `Popup` dentro de `AlertDialog` -> usar un dialogo flotante compacto o `DropdownMenu` bien anclado.
**Dependencias**: Ninguna.
**Criterios de aceptacion**:
- [ ] El dialogo de importacion por URL ya no muestra el recuadro multilinea permanente de advertencia.
- [ ] Se muestra la referencia compacta a 9.6s con un icono de informacion pulsable.
- [ ] Al pulsar el icono se visualiza la explicacion completa de forma flotante y cerrable.

---

## 6. Corregir separacion y visibilidad de botones en el actualizador in-app

**Estado original**: `[viable]`
**Contexto**: En `AppUpdateDialog`, los botones usan los slots `confirmButton` ("Actualizar ahora") y `dismissButton` (columna con "Mas tarde" y "No volver a mostrar esta version") de `AlertDialog`. En pantallas bajas, Material 3 separa demasiado ambos slots y el boton "No volver a mostrar esta version" queda cortado fuera de pantalla.
**Objetivo**: Todos los botones del dialogo de actualizacion ("Actualizar ahora", "Mas tarde" y "No volver a mostrar esta version") deben verse completos, agrupados de forma compacta y sin recortarse en ningun dispositivo.
**Comportamiento esperado**:
- El boton principal ("Actualizar ahora" o "Instalar ahora") y las acciones secundarias ("Mas tarde" y "No volver a mostrar esta version") se agrupan en una unica columna compacta con espaciado controlado.
- Si el changelog es largo, su recuadro hace scroll interno sin empujar los botones fuera de la pantalla.
- Durante la descarga, el indicador de progreso reemplaza limpiamente los botones.
**Restricciones y decisiones tomadas**:
- Renderizar la zona de acciones en un bloque unificado en lugar de dividir los 3 botones entre `confirmButton` y `dismissButton` de `AlertDialog`.
**Comprobaciones previas**:
- Probar visualmente el layout en alturas compactas (~640dp) y con notas de release extensas.
**Riesgos y mitigaciones**:
- Que el recuadro de notas crezca demasiado -> mantener altura maxima acotada con scroll interno.
**Dependencias**: Ninguna.
**Criterios de aceptacion**:
- [ ] Los tres botones son completamente visibles sin recortarse en dispositivos compactos.
- [ ] No existe separacion vertical desproporcionada entre el boton principal y los secundarios.

---

## 7. Eliminar opciones avanzadas de duracion/velocidad al crear un paquete (el pack es solo contenedor)

**Estado original**: `[viable]`
**Contexto**: En `PackListScreen`, dentro de `CreatePackDialog` ("Nuevo Paquete de Stickers"), cuando el usuario elige tipo "Animado" aparece un desplegable "Opciones avanzadas (duracion max: 9.6s)". Ademas, la UI de velocidad arrastra referencias a un "tope del pack". Como confirmo el usuario, los paquetes son solo contenedores y no tienen duracion ni velocidad; cada sticker animado es independiente.
**Objetivo**: Eliminar las opciones avanzadas de duracion/velocidad del dialogo de creacion de paquetes y desligar la UI de edicion de sticker de cualquier concepto de "tope del pack".
**Comportamiento esperado**:
- Al crear un paquete (estatico o animado), unicamente se solicita nombre del paquete, autor y tipo (estatico/animado).
- En la edicion de un sticker (`VideoSpeedConfigDialog` en `CropScreen`), las referencias al limite maximo siempre hablan del limite estricto de WhatsApp (9.6s), sin mencionar "tope pack".
**Restricciones y decisiones tomadas**:
- Conservar compatibilidad interna de serializacion si existe `maxDurationMs` en modelos antiguos, pero no exponerlo ni aplicarlo como restriccion de UI al crear paquetes ni al editar stickers.
**Comprobaciones previas**:
- Localizar todas las apariciones de `maxDurationMs` y `tope pack` en `PackListScreen`, `VideoSpeedSelector` y `CropScreen`.
**Riesgos y mitigaciones**:
- Romper deserializacion de respaldos ZIP antiguos -> mantener lectura segura por defecto en `StickerPack` sin mostrarlo en UI.
**Dependencias**: Ninguna.
**Criterios de aceptacion**:
- [ ] El dialogo "Nuevo Paquete de Stickers" no muestra "Opciones avanzadas" ni sliders al elegir "Animado".
- [ ] `VideoSpeedConfigDialog` no muestra textos de "tope pack" y usa el limite de WhatsApp (9.6s) por sticker.

---

## 8. Corregir duracion real al editar, limites logicos de sliders y fuente de hasta ~29s

**Estado original**: `[viable con matices]`
**Contexto**: En `VideoSpeedConfigDialog` (captura 7), aun eligiendo `3.00x` y duracion maxima `9.6s` (que deberia capturar hasta `28.8s` del original), la vista previa muestra `Duracion real: 3.2s (70 cuadros)`. Esto ocurre porque:
1. Al importar un video (de galeria o URL), la app descarta el video fuente y guarda `baseFile` ya codificado a `9.6s` (`1.0x`), por lo que al editarlo despues en `CropScreen` solo existen `9.6s` de origen (`9.6s / 3.0x = 3.2s`).
2. En descargas de URL (como YouTube), la descarga rapida de 2.5 MB solo obtiene los primeros ~10s, insuficiente si luego el usuario edita el sticker y lo acelera hasta `3.0x` (lo cual requiere hasta `28.8s` -> ~29s de video original).
3. Los sliders de velocidad (`0.5x - 3.0x`) y duracion maxima (`0.5s - 9.6s`) permiten combinaciones imposibles respecto a la duracion real del video origen disponible (por ejemplo, mostrar tope `9.6s` a `3.0x` cuando el origen solo dura `9.6s` o `6s`).
**Objetivo**: Preservar hasta ~29s del medio fuente al importar (galeria y URL) para que al editar un sticker a mayor velocidad pueda aprovechar hasta 28.8s reales, hacer que los sliders bloqueen/acoten combinaciones imposibles segun la duracion real del origen, y mostrar siempre la duracion real exacta.
**Comportamiento esperado**:
- Al importar un video por URL, si la plataforma/CDN lo permite, se descarga una ventana suficiente para cubrir al menos los primeros ~29 segundos (o el video completo si dura menos), manteniendo el corte seguro de descarga para no bajar videos largos enteros (ej. videos de minutos u horas).
- Al guardar un sticker animado importado (de galeria o URL), se conserva la fuente base suficiente (hasta ~29s de origen) para que al pulsar "Editar" en `CropScreen` y subir velocidad hasta `3.0x`, el sticker pueda durar hasta `9.6s` reales en lugar de quedarse en `3.2s`.
- En `VideoSpeedConfigDialog`, conocida la duracion real del origen disponible (`D_origen`):
  - La duracion maxima alcanzable a una velocidad `v` nunca puede superar `min(9.6s, D_origen / v)`.
  - Si el usuario mueve la velocidad o la duracion maxima, los limites efectivos de los sliders se acotan dinamicamente (o bloquean el exceso imposible) indicando con claridad el maximo posible para ese video.
  - La vista previa en vivo y el archivo WebP final coinciden en duracion real y cuadros.
**Restricciones y decisiones tomadas**:
- No descargar videos enteros de varios minutos u horas desde URL; limitar la ventana de descarga por rango a lo necesario para ~29s iniciales (con reduccion progresiva si la CDN rechaza rangos grandes).
- Respetar en todo momento los limites estrictos de WhatsApp al guardar (< 10s, max 9.6s de salida, < 485 KB).
**Comprobaciones previas**:
- Verificar como se crea `baseFile` al importar desde galeria y URL en `StickerViewModel`, y como `CropScreen` carga los fotogramas de vista previa.
- Revisar el calculo de `computePlaybackPlan` en `AnimatedWebpEncoder` frente a fuentes de hasta ~29s.
**Riesgos y mitigaciones**:
- Mayor uso de almacenamiento interno por guardar ~29s de base por sticker animado -> guardar una version comprimida/optimizada o limpiar al eliminar el sticker/pack, y no superar el limite razonable de cuadros/resolucion (512px) en la base.
- Que en stickers antiguos (ya importados antes de este cambio con solo 9.6s) no haya 29s -> los limites logicos de los sliders detectan automaticamente que `D_origen` es 9.6s y acotan la salida maxima a `3.2s` a `3.0x` sin mentirle al usuario.
**Dependencias**: Ficha 1 y Ficha 7.
**Criterios de aceptacion**:
- [ ] Al importar un video de >= 29s (galeria o URL) y luego editarlo a `3.0x` con salida `9.6s`, la vista previa y el sticker final duran ~9.6s aprovechando ~28.8s del original.
- [ ] Si el origen dura menos (ej. 9.6s o 5s), los sliders y limites bloquean/acotan el maximo alcanzable evitando combinaciones imposibles.
- [ ] Al eliminar un sticker o paquete, tambien se limpia su archivo fuente base si existe.
- [ ] Pruebas unitarias actualizadas validando los calculos de duracion, limites logicos y `PlaybackPlan`.

---

## 9. Revision general de UI/UX y consistencia visual en toda la app

**Estado original**: `[viable con matices]`
**Contexto**: El usuario solicita una revision transversal de botones, alineaciones, textos cortados y ergonomia en el resto de pantallas y dialogos para mantener una interfaz simple, directa, comoda y limpia.
**Objetivo**: Detectar y corregir inconsistencias menores de espaciado, textos sin elipsis, botones apretados o dialogos sin scroll en las demas pantallas de la app.
**Comportamiento esperado**:
- Revisar `PackListScreen`, `PackDetailScreen`, `PackMetadataReviewScreen`, `PackPreviewScreen`, `CropScreen`, `StickerPreviewScreen` y dialogos (`ShareTargetPackDialog`, `MoveStickerDialog`, `StickerMetadataDialog`, `ExportBackupDialog`) en ancho compacto (~360dp) y en ambos idiomas (ES/EN).
- Corregir filas con multiples textos sin `weight(1f)`, botones con saltos de linea innecesarios, badges desalineados y dialogos altos sin `verticalScroll`.
- Mantener la identidad visual actual sin redisenos innecesarios.
**Restricciones y decisiones tomadas**:
- Cambios puntuales de layout, padding, elipsis y scroll; sin alterar flujos funcionales fuera de las fichas anteriores.
**Comprobaciones previas**:
- Auditar cada pantalla buscando `Row` sin pesos flexibles, `TopAppBar` saturados y `AlertDialog` sin scroll.
**Riesgos y mitigaciones**:
- Regresiones visuales -> probar compilacion y revisar ambos idiomas tras los ajustes.
**Dependencias**: Conviene ejecutar despues de las fichas 1 a 8.
**Criterios de aceptacion**:
- [ ] Todos los dialogos largos cuentan con scroll vertical seguro y botones visibles.
- [ ] No hay textos de botones, titulos o badges cortados ni colisionando en pantallas de 360dp en ES y EN.
- [ ] Compilacion y suite completa de pruebas unitarias pasan sin errores.

---

## Anexo: cambios respecto al plan original
- Aclaracion sobre paquetes y duracion: Se elimino la decision pendiente en **Ficha 7**; los paquetes son contenedores sin duracion ni velocidad, y `VideoSpeedConfigDialog` pasa a referirse unicamente al limite de WhatsApp (9.6s) por sticker.
- Aclaracion sobre flujo de velocidad en importacion: Se actualizo **Ficha 1** para quitar "Ajustes de velocidad" tanto de `AddAnimatedMediaOptionsDialog` como de `UrlMediaImportDialog`; ambas entradas importan directamente a 1.0x (max 9.6s) y la edicion de velocidad queda exclusivamente en `CropScreen`.
- Ajuste en **Ficha 8**: Se incorporo la necesidad de conservar hasta ~29s de origen al importar (galeria y URL) para que la edicion posterior en `CropScreen` a 3.0x pueda alcanzar 9.6s reales, junto con el acotamiento logico de los sliders segun la duracion real disponible.
