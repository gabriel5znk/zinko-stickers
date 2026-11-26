# Plan revisado — Mejoras Avanzadas de Animacion, Recorte, Fondo y Concurrencia (Zinko Stickers)
> Generado a partir de solicitud directa del usuario el 2026-11-26. Fuente: requerimientos expresados en conversacion.
> Suposiciones hechas:
> - Los stickers animados de WhatsApp tienen un limite maximo estricto de 9.6 segundos en la app (< 10s oficial) y 500 KB (margen seguro < 485 KB).
> - El proyecto mantiene la restriccion tecnica de evitar librerias externas de edicion de imagen no auditadas salvo aprobacion explicita.
> - El plan cubre la version en curso `v1.4.0` (`UNRELEASED`) o la siguiente release segun decida el usuario al implementar.

## Resumen ejecutivo
- Puntos viables: 3
- Puntos con matices: 3
- Puntos que requieren decisión previa: 0 (todas confirmadas con el usuario)
- Puntos imposibles/reemplazados: 0
- Orden de implementación sugerido: Fase 1 (Bloqueo de concurrencia y correccion del crop automatico) -> Fase 2 (Duracion personalizada por pack + slider de velocidad 0.5x-3.0x y boton en URL) -> Fase 3 (Recorte manual en ejes X/Y) -> Fase 4 (Eliminacion opcional de fondo)

## Decisiones confirmadas
1. **Estrategia para eliminar fondo (Ficha 3)**: Se implementara mediante algoritmo 100% nativo y rapido basado en deteccion de color desde los bordes (flood-fill / tolerancia sin dependencias externas), aplicado inicialmente **solo a stickers estaticos**.
2. **Encuadre tras recorte manual X/Y (Ficha 5)**: Al recortar de forma independiente los ejes X e Y formando un rectangulo no cuadrado, el contenido recortado se centrara automaticamente en el lienzo 512x512 manteniendo su proporcion con bordes transparentes (sin deformar).
3. **Fuente para editar velocidad en stickers ya creados (Ficha 2)**: Confirmado aplicar la edicion de velocidad (`0.5x` a `3.0x`) sobre la copia base animada conservada localmente.

---

## Fichas

## 1. Duracion maxima personalizada al crear un paquete animado (< 9.6s)

**Estado original**: `[viable]`
**Contexto**: Actualmente todo paquete animado usa de forma fija el techo global de 9.6 segundos (`MAX_WHATSAPP_DURATION_MS`) definido en `AnimatedWebpEncoder`, sin permitir configurar un limite menor por paquete al momento de crearlo.
**Objetivo**: Permitir fijar opcionalmente una duracion maxima personalizada menor a 9.6 segundos al crear un paquete animado, garantizando el cumplimiento de las normas de WhatsApp.
**Comportamiento esperado**:
- En el dialogo de creacion de paquete, cuando se selecciona tipo "Animado", aparece una seccion plegada o secundaria de "Opciones avanzadas" con un control para fijar la duracion maxima del paquete (por ejemplo entre 1.0s y 9.6s, con 9.6s como valor por defecto).
- El limite configurado se persiste en el modelo del paquete y en el repositorio local.
- Todos los stickers animados que se agreguen o editen en ese paquete respetan el limite configurado sin superar nunca los 9.6s ni los 485 KB de WhatsApp, ni bajar del minimo valido de animacion (>= 500 ms y >= 2 fotogramas).
**Restricciones y decisiones tomadas**:
- El rango permitido debe acotarse estrictamente entre 1.0s y 9.6s para cumplir la especificacion de WhatsApp (al menos 2 cuadros y duracion menor a 10 segundos).
- Los paquetes creados sin tocar opciones avanzadas conservan 9.6s por defecto.
**Comprobaciones previas**:
- Verificar en `StickerPackRepository` y `StickerPackBackupManager` que la nueva propiedad tenga valor por defecto de 9600 ms para compatibilidad hacia atras con paquetes existentes y respaldos `.zip`.
**Riesgos y mitigaciones**:
- Paquetes con duracion maxima muy corta (ej. 1s) podrian generar pocos cuadros si el FPS es bajo -> Mantener la curva de hasta 15 FPS para clips cortos (<= 2.5s) asegurando fluidez.
**Dependencias**: Ninguna (desbloquea el calculo proporcional de la Ficha 2).
**Criterios de aceptación**:
- [ ] Al crear un paquete animado se puede desplegar una opcion avanzada para fijar duracion maxima entre 1.0s y 9.6s.
- [ ] El valor se guarda y restaura al cerrar y reabrir la app.
- [ ] Los stickers generados dentro de ese paquete no superan la duracion maxima elegida y cumplen los requisitos de WhatsApp (< 500 KB, >= 2 fotogramas).

---

## 2. Control de velocidad con slider (0.5x - 3.0x), boton dedicado en URL y conversion de tiempos

**Estado original**: `[viable con matices]`
**Contexto**: Hoy los controles de velocidad solo existen en dialogos de importacion con chips fijos (1.0x a 3.0x), no permiten ralentizar por debajo de 1.0x, no permiten elegir una duracion objetivo menor a 9.6s, ocupan demasiado espacio en el dialogo "Importar desde enlace" y no estan disponibles al editar un sticker animado existente.
**Objetivo**: Unificar y mejorar el selector de velocidad y duracion con un slider de 0.5x a 3.0x, botones rapidos, conversion clara entre tiempo original y tiempo del sticker resultante, acceso mediante boton en "Importar desde enlace" y disponibilidad durante la edicion de stickers animados.
**Comportamiento esperado**:
- El selector de velocidad incluye un slider continuo restringido estrictamente al rango `0.5x` a `3.0x` junto a los botones rapidos comunes (`0.5x`, `1.0x`, `1.5x`, `2.0x`, `3.0x`).
- Permite configurar tambien la duracion objetivo del sticker resultante (hasta el maximo del paquete, por defecto 9.6s, pudiendo ser menor).
- Muestra en tiempo real la conversion matematica clara: duracion del sticker resultante, duracion equivalente que tomara del video o GIF original (por ejemplo, 9.6s a `0.5x` toma `4.8s` del original; a `2.0x` toma `19.2s`; a `3.0x` toma `28.8s`) y proporcion de velocidad.
- En el dialogo "Importar desde enlace", se retiran las opciones expandidas de velocidad y en su lugar aparece un boton **"Ajustes de velocidad"** en la parte inferior; al pulsarlo se abre el modal con el slider, presets y conversiones.
- En la edicion de stickers animados (`CropScreen`), se habilita este mismo selector de velocidad para poder reajustar la velocidad del sticker animado.
- En `AnimatedWebpEncoder`, el muestreo y la duracion por fotograma soportan factores `< 1.0x` (ralentizacion hasta `0.5x`) respetando la cadencia fluida y el limite de 70 fotogramas y < 485 KB.
**Restricciones y decisiones tomadas**:
- El slider queda acotado estrictamente entre `0.5` y `3.0`.
- Al usar velocidad `0.5x`, los datos tomados del video original son la mitad de la duracion final del sticker, por lo que no requiere ampliar el limite de descarga rapida en YouTube.
**Comprobaciones previas**:
- Revisar en `AnimatedWebpEncoder` que las validaciones de `speedMultiplier` actualmente acotadas a `1.0f..3.0f` pasen a aceptar `0.5f..3.0f` tanto en decodificacion por `MediaCodec` como en `MediaMetadataRetriever` y en GIF/WebP animado.
**Riesgos y mitigaciones**:
- Ralentizar a `0.5x` reduce a la mitad la cantidad de cuadros originales disponibles por segundo -> Interpolar o distribuir la cadencia de cuadros sin caer por debajo de los limites fluidos ni superar 9.6s.
**Dependencias**: Depende de la Ficha 1 (para tomar el tope maximo del paquete) y de la Decision pendiente 3.
**Criterios de aceptación**:
- [ ] El slider de velocidad va exclusivamente de `0.5` a `3.0` y coexiste con los botones rapidos (`0.5x`, `1.0x`, `2.0x`, `3.0x`).
- [ ] Se muestra la conversion en segundos entre el tiempo tomado del original, la velocidad y la duracion resultante del sticker (permitiendo duraciones menores al maximo).
- [ ] En "Importar desde enlace" solo aparece el boton "Ajustes de velocidad" que abre la configuracion al pulsarlo.
- [ ] Al editar un sticker animado se puede ajustar su velocidad y guardar el resultado correctamente.

---

## 3. Opcion simple y rapida de eliminar fondo en stickers (desactivada por defecto)

**Estado original**: `[viable con matices]`
**Contexto**: Actualmente los stickers respetan la transparencia existente de la imagen o video de origen, pero no existe ninguna herramienta dentro de la app para quitar el fondo a una imagen con fondo opaco.
**Objetivo**: Ofrecer una opcion manual, simple y rapida para eliminar el fondo de un sticker cuando el usuario lo solicite, manteniendo el comportamiento actual intacto por defecto.
**Comportamiento esperado**:
- La eliminacion de fondo esta desactivada por defecto al importar o abrir el editor.
- Dentro de la pantalla de edicion/recorte existe una accion clara (por ejemplo, un boton o interruptor "Quitar fondo") que procesa la eliminacion de fondo bajo demanda.
- Si el resultado no convence al usuario, puede deshacer/restablecer antes de guardar.
**Restricciones y decisiones tomadas**:
- Sujeta a la Decision pendiente 1 (algoritmo nativo rapido de bordes/tolerancia vs ML Kit Subject Segmentation y alcance estatico vs animado).
- En caso de requerir dependencia externa (ML Kit), debera validarse previamente mediante la skill `scan_dependencies`.
**Comprobaciones previas**:
- Confirmar la Decision pendiente 1 con el usuario antes de iniciar la implementacion.
**Riesgos y mitigaciones**:
- Un algoritmo simple de bordes puede fallar en fondos con mucho ruido o gradientes -> Incluir un control minimo de tolerancia o opcion clara de deshacer si se opta por la via nativa; o usar segmentacion de sujeto si se aprueba ML Kit.
- Procesar eliminacion de fondo frame por frame en stickers animados puede ser lento -> Limitar inicialmente a estaticos o advertir tiempo si se aplica a animados.
**Dependencias**: Bloqueada por la Decision pendiente 1.
**Criterios de aceptación**:
- [ ] Por defecto ningun sticker sufre eliminacion automatica de fondo.
- [ ] El usuario puede activar la eliminacion de fondo de forma simple y rapida desde la edicion y previsualizar el resultado con transparencia.
- [ ] Existe forma de revertir el cambio antes de guardar.

---

## 4. Prevencion de operaciones concurrentes conflictivas (importacion y recorte)

**Estado original**: `[viable]`
**Contexto**: En la inspeccion actual del codigo (`StickerViewModel`), `isProcessing`, `editingSticker` y `packs` comparten un estado unico sin bloqueo mutuo. Si el usuario lanza una descarga/importacion por URL y al mismo tiempo abre el recorte de otro sticker (o dispara varios recortes/guardados seguidos), ambas corrutinas compiten por `isProcessing`, pueden cerrar o sobrescribir el indicador de progreso de la otra y producen condiciones de carrera al guardar `packs_metadata.json`.
**Objetivo**: Diagnosticar y prevenir que el usuario pueda ejecutar operaciones de procesamiento simultaneo incompatibles (importar URL/medios mientras recorta o recortar multiples stickers a la vez).
**Comportamiento esperado**:
- Mientras haya una operacion de procesamiento activa (`isProcessing == true`, ya sea descarga por URL, importacion de galeria o guardado de recorte), se bloquea el inicio de otra operacion conflictiva:
  - No se puede abrir la pantalla de recorte de otro sticker ni guardar un segundo recorte mientras hay un procesamiento en curso.
  - No se pueden lanzar nuevas importaciones de URL, galeria o medios compartidos mientras ya hay una tarea procesando, mostrando un aviso claro si se intenta.
- Los botones de accion que disparan procesamiento muestran estado deshabilitado o indicador de ocupado de forma consistente en `PackDetailScreen`, `CropScreen` y `MainActivity`.
- En el ViewModel, las funciones de entrada (`startEditingSticker`, `saveEditedCrop`, `addUrlMediaToPack`, `addImagesToPack`) validan internamente que no haya otro procesamiento activo antes de lanzar una nueva corrutina.
**Restricciones y decisiones tomadas**:
- Se prefiere bloqueo preventivo limpio con retroalimentacion visual clara antes que colas complejas en segundo plano, reduciendo riesgo de corrupcion de archivos o saturacion de memoria (`MediaCodec` / bitmaps 512x512).
**Comprobaciones previas**:
- Revisar todos los puntos de entrada que llaman a `startEditingSticker`, `saveEditedCrop`, `addUrlMediaToPack`, `addImagesToPack` y `addImagesToActivePack` (incluyendo `PackPreviewScreen` y `MainActivity`).
**Riesgos y mitigaciones**:
- Si una tarea falla con excepcion no controlada y no resetea `isProcessing = false`, la app quedaria bloqueada -> Asegurar bloques `try/finally` en todas las corrutinas de procesamiento del ViewModel.
**Dependencias**: Ninguna (conviene implementarla en la primera fase).
**Criterios de aceptación**:
- [ ] Es imposible iniciar la edicion/recorte de un sticker mientras se esta procesando una URL u otro sticker.
- [ ] Es imposible disparar dos guardados de recorte o dos importaciones pesadas simultaneamente.
- [ ] Ante cualquier error en una tarea, `isProcessing` vuelve siempre a `false` evitando bloqueos permanentes.

---

## 5. Recorte manual independiente en ejes X e Y (ademas del zoom)

**Estado original**: `[viable con matices]`
**Contexto**: Actualmente `CropParameters` y `CropScreen` solo permiten escalado uniforme (`scale`), desplazamiento (`offsetX`, `offsetY`) y rotacion (`rotationDegrees`). Si una imagen o video tiene elementos no deseados solo en los laterales (eje X) o solo arriba/abajo (eje Y), el usuario no puede recortarlos sin hacer zoom uniforme sobre toda la imagen.
**Objetivo**: Permitir recortes manuales independientes en los ejes X e Y (recorte rectangular exacto), manteniendo ademas el modo actual de zoom, desplazamiento y rotacion.
**Comportamiento esperado**:
- En `CropScreen`, el usuario puede usar tanto el zoom/paneo/rotacion tradicional como un modo o controles de **Recorte exacto (X / Y)** (por ejemplo, bordes arrastrables o controles horizontales/verticales independientes para recortar izquierda/derecha y arriba/abajo).
- Los limites del recorte X/Y se almacenan en `CropParameters` (con valores por defecto equivalentes a sin recorte para compatibilidad retroactiva) y se persisten en `StickerPackRepository`.
- Tanto `StickerProcessor` (estaticos) como `AnimatedWebpEncoder` (animados) aplican el recorte exacto en X/Y sobre el origen antes de generar el lienzo final 512x512.
- La vista previa en `CropScreen` refleja en tiempo real exactamente que zona queda recortada y que zona se descarta.
**Restricciones y decisiones tomadas**:
- Sujeta a confirmacion de la Decision pendiente 2 sobre el encuadre resultante en el lienzo 512x512 (centrado con transparencia manteniendo proporcion).
- Debe funcionar de forma no destructiva tanto para stickers estaticos como animados.
**Comprobaciones previas**:
- Verificar la serializacion de `crop_params` en `StickerPackRepository` y `StickerPackBackupManager` para mantener compatibilidad con respaldos antiguos.
**Riesgos y mitigaciones**:
- Conflicto de gestos tactiles entre `detectTransformGestures` (zoom/paneo) y el arrastre de bordes de recorte -> Separar claramente el modo de interaccion (conmutador "Mover/Zoom" vs "Recortar X/Y") o manejar areas de arrastre dedicadas en los bordes del marco de recorte.
**Dependencias**: Depende de la Decision pendiente 2 y se recomienda coordinar con la Ficha 6 (ambas tocan `CropScreen` y `CropParameters`).
**Criterios de aceptación**:
- [ ] El usuario puede recortar independientemente los margenes izquierdo/derecho (eje X) y superior/inferior (eje Y), ademas de seguir pudiendo hacer zoom y rotar.
- [ ] El recorte guardado coincide visualmente con la vista previa tanto en stickers estaticos como en animados.
- [ ] Los stickers existentes sin recorte X/Y siguen cargando y editandose sin errores.

---

## 6. Correccion del crop automatico que deja margenes invisibles en stickers de URL (ej. TikTok)

**Estado original**: `[viable]`
**Contexto**: Se reporta que en ciertos stickers importados desde URL (como `https://vt.tiktok.com/ZSpmusK3R/`), el ajuste automatico (`FIT_WIDTH` / `FIT_HEIGHT` en `CropScreen`) deja pixeles/margenes transparentes en los 4 costados. En la inspeccion del codigo se observo que:
1. Para stickers animados, `CropScreen` llama a `StickerProcessor.loadSampledBitmap` sobre el WebP animado base (`512x512`), lo cual decodifica un unico fotograma (generalmente el primero) en lugar de calcular la caja delimitadora combinada de la animacion o sobre las dimensiones reales del contenido.
2. En videos de redes sociales con bordes negros semi-transparentes o compresion, un umbral fijo bajo (`alphaThreshold = 10`) o una discrepancia entre las dimensiones del archivo base y el calculo de escala/traslacion en `CropScreen` impide que `FIT_WIDTH` y `FIT_HEIGHT` ajusten al borde real del contenido util.
**Objetivo**: Diagnosticar y corregir el calculo de `findContentBounds` y la aplicacion de `FIT_WIDTH` / `FIT_HEIGHT` en `CropScreen` para eliminar margenes residuales en stickers estaticos y animados importados desde URL.
**Comportamiento esperado**:
- Al detectar los limites de contenido en un sticker animado, se evalua correctamente el contenido util (sin depender de un primer fotograma potencialmente vacio/oscuro o de un umbral de alfa demasiado permisivo).
- Al pulsar "Ajustar a lo Ancho" o "Ajustar a lo Alto", la escala y el desplazamiento calculados alinean exactamente el contenido util con los bordes del lienzo 512x512 sin dejar franjas vacias en los cuatro costados.
- El comportamiento observado en la vista previa de `CropScreen` coincide pixel a pixel con el resultado exportado por `StickerProcessor` y `AnimatedWebpEncoder`.
**Restricciones y decisiones tomadas**:
- No romper el comportamiento actual en los stickers donde el ajuste automatico ya funciona correctamente.
- Mantener la deteccion en segundo plano (`Dispatchers.IO`) para no bloquear la UI.
**Comprobaciones previas**:
- Inspeccionar el bloque completo de calculo de escala y traslacion para `CropAutoFitMode.FIT_WIDTH` y `FIT_HEIGHT` en `CropScreen.kt`, comparandolo con la matriz de transformacion de `AnimatedWebpEncoder.processAnimatedMedia` y `StickerProcessor.processBitmap`.
- Probar con el caso reportado (`https://vt.tiktok.com/ZSpmusK3R/`) o con un WebP animado de dimensiones no cuadradas con margenes transparentes para reproducir el fallo antes de corregir.
**Riesgos y mitigaciones**:
- Subir demasiado `alphaThreshold` podria recortar bordes suaves/sombras reales del sticker -> Usar un umbral equilibrado o analizar la fila/columna entera evitando que un solo pixel aislado de ruido frene el escaneo.
**Dependencias**: Ninguna (conviene resolverla antes o junto a la Ficha 5).
**Criterios de aceptación**:
- [ ] En stickers importados desde URL (incluyendo videos verticales/horizontales de TikTok), "Ajustar Ancho" y "Ajustar Alto" eliminan los margenes transparentes residuales sin dejar bordes vacios.
- [ ] La vista previa en `CropScreen` coincide exactamente con el sticker guardado final.
- [ ] Existen pruebas unitarias cubriendo `findContentBounds` con ruido semi-transparente y pixeles aislados en bordes.

---

## Anexo: cambios respecto al plan original
- Punto "hacer dos cosas al mismo tiempo como procesar URL y recortar otro" -> Confirmado mediante inspeccion que `StickerViewModel` tiene un estado unico compartido (`isProcessing`, `editingSticker`, `packs`) con condicion de carrera real; convertido en la Ficha 4 con bloqueo preventivo y `try/finally`.
- Punto "crop automatico deja pixeles invisibles en `vt.tiktok.com/ZSpmusK3R/`" -> Enriquecido en la Ficha 6 con los hallazgos de inspeccion en `CropScreen` (decodificacion de fotograma unico sobre WebP animado 512x512 y discrepancia posible entre `detectedBounds` y la matriz de transformacion).
- Punto "eliminar fondo simple y rapida" -> Marcado con Decision pendiente 1 debido a la restriccion de `techContext.md` sobre librerias de terceros no auditadas y el impacto en rendimiento si se aplicara a animados.
- Punto "slider de velocidad 0.5 a 3.0 y boton de ajustes en URL" -> Dividido en Ficha 1 (tope personalizado por paquete) y Ficha 2 (slider, boton dedicado en URL, conversion de tiempos y edicion en animados) para separar la configuracion del paquete de la configuracion por sticker.
