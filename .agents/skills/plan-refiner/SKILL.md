---
name: "plan-refiner"
description: "Toma un plan.md o to-do.md vago, desestructurado o ambiguo y lo transforma en un plan-revisado.md detallado, verificado y listo para que un agente de IA lo implemente. Audita la viabilidad técnica de cada punto, detecta contradicciones y dependencias, y reescribe las ideas en tareas implementables sin escribir código. Úsalo cuando el usuario proporcione apuntes, ideas sueltas o un backlog informal que requiera estructurarse en un plan de implementación claro."
---

# Plan Refiner

## Qué hago
Convierto un `plan.md` desordenado (notas rápidas, ideas contradictorias, requisitos ambiguos, peticiones posiblemente imposibles) en un `plan-revisado.md` estructurado, técnicamente coherente y listo para que un agente lo ejecute. No escribo código ni le digo al agente *cómo* programar línea por línea: delimito el **qué**, el **porqué**, las **restricciones**, las **comprobaciones previas** y los **criterios de aceptación** de cada punto.

## Cuándo usarme
- Tienes un `plan.md` o `to-do.md` escrito con ideas rápidas y necesitas que se entienda claramente.
- El agente implementó algo que "hace lo que pediste" pero no lo que querías, porque el requisito original era ambiguo.
- Sospechas que algún punto del plan es inviable, contradictorio con la arquitectura actual o romperá otra funcionalidad.
- Empiezas un proyecto nuevo a partir de notas y necesitas un plan ejecutable antes de tocar código.
- Necesitas separar diseño y planificación de la implementación técnica para evitar decisiones precipitadas.

## Instrucciones

### Paso 1: Reconocer el contexto del proyecto
Antes de reescribir nada, inspecciona el repositorio para determinar si es un proyecto existente o nuevo.

- **Proyecto existente**: localiza el `plan.md`/`to-do.md`, lee `README`, `package.json`/`pyproject.toml`/`Cargo.toml`, la estructura de carpetas y los módulos que los puntos del plan puedan tocar. Identifica el stack, el estado actual de las funcionalidades mencionadas y si ya existe una solución previa.
- **Proyecto nuevo**: si solo hay notas y no hay código, trátalo como greenfield y anota explícitamente esa suposición al inicio del `plan-revisado.md`.
- Si falta contexto crítico para juzgar un punto, pregúntalo antes de asumir o marca el punto como `[requiere aclaración]` en el plan revisado.

### Paso 2: Auditar cada punto del plan original
Recorre el `plan.md` punto por punto y clasifícalo. No lo reescribas todavía: primero diagnostica.

Para cada ítem evalúa:
- **Claridad**: ¿el requisito es inequívoco? ¿Hay términos que admiten varias interpretaciones?
- **Viabilidad**: ¿es técnicamente posible con el stack actual? ¿Requiere permisos, APIs externas, límites de plataforma o cambios de arquitectura?
- **Sentido**: ¿el requisito resuelve el problema que dice resolver? ¿Es contradictorio con otro punto del plan o con el comportamiento actual?
- **Riesgo de regresión**: ¿qué funcionalidad existente puede romperse si se implementa? (concurrencia, estados compartidos, migraciones de datos, UI reutilizada).
- **Dependencias**: ¿este punto bloquea o es bloqueado por otro? ¿Debe ir antes o después en el orden de implementación?

Marca cada punto con una etiqueta textual: `[viable]`, `[viable con matices]`, `[contradictorio / requiere decisión]`, `[imposible tal cual]` (y propone la alternativa más cercana).

### Paso 3: Reescribir cada punto como tarea implementable
Transforma cada ítem del plan en una ficha estructurada. No escribas código ni pseudocódigo, no impongas nombres de funciones ni librerías concretas salvo que sean una restricción real del proyecto. El objetivo es que el agente sepa qué lograr y cómo verificar que lo logró.

Usa esta plantilla por cada punto en el `plan-revisado.md`:

```markdown
## [N]. [Título corto y accionable]

**Estado original**: [etiqueta de la auditoría]
**Contexto**: [qué existe hoy en el proyecto relacionado con esto]
**Objetivo**: [qué debe ser cierto al terminar, en una frase]
**Comportamiento esperado**:
- [caso de uso concreto 1]
- [caso de uso concreto 2]
- [qué NO debe pasar]
**Restricciones y decisiones tomadas**:
- [ambigüedad resuelta y por qué se resolvió así]
- [decisión de diseño que el agente no debe re-litigar]
**Comprobaciones previas** (si aplican):
- [verificar X en el código antes de tocar Y]
- [reproducir el bug / medir el estado actual]
**Riesgos y mitigaciones**:
- [funcionalidad en riesgo] -> [cómo evitarlo o cómo testear]
**Dependencias**: [puntos previos necesarios / puntos que desbloquea]
**Criterios de aceptación**:
- [ ] [condición verificable 1]
- [ ] [condición verificable 2]
- [ ] [no hay regresión en X]
```

Si un punto original contiene varias ideas independientes, divídelo en sub-tareas con su propia ficha.

### Paso 4: Reordenar y detectar conflictos
Con todas las fichas listas, revisa el conjunto:

- **Orden de implementación**: propón una secuencia (fase 1, fase 2...) que minimice retrabajo y evite conflictos de dependencias.
- **Contradicciones entre puntos**: si dos requisitos no pueden coexistir, resuélvelo explícitamente en el plan revisado (o márcalo como decisión pendiente para el usuario).
- **Duplicados o solapamientos**: fusiona puntos que piden lo mismo con distintas palabras.
- **Puntos huérfanos**: si un punto depende de una funcionalidad que no existe y ningún otro punto la crea, señálalo como bloqueante.

### Paso 5: Escribir plan-revisado.md
Genera el archivo con esta estructura:

```markdown
# Plan revisado — [nombre del proyecto]
> Generado a partir de plan.md el [fecha]. Fuente: [ruta del archivo original].
> Suposiciones hechas: [lista de lo asumido por falta de contexto]

## Resumen ejecutivo
- Puntos viables: N
- Puntos con matices: N
- Puntos que requieren decisión previa: N
- Puntos imposibles/reemplazados: N
- Orden de implementación sugerido: [fase 1 -> fase 2 -> ...]

## Decisiones pendientes (bloquean implementación)
- [pregunta concreta 1]
- [pregunta concreta 2]

## Fichas
[una por punto, usando la plantilla del Paso 3]

## Anexo: cambios respecto al plan original
- Punto "[texto original]" -> dividido en [N] fichas / reescrito por [motivo].
- Punto "[texto original]" -> marcado imposible porque [motivo técnico], propuesta alternativa: [X].
```

### Paso 6: Entregar y confirmar
Al terminar:
1. Muestra el resumen ejecutivo y las decisiones pendientes al usuario.
2. Pregunta explícitamente si las ambigüedades resueltas en el Paso 3 son correctas.
3. Solo cuando el usuario confirme, deja el `plan-revisado.md` como archivo listo para pasar al agente implementador.

## Reglas de estilo
- El plan revisado habla de requisitos y verificaciones, no de roles o personalidades artificiales.
- No escribas código, pseudocódigo ni firmas de funciones. Si necesitas ilustrar una restricción, hazlo en prosa.
- Cada decisión que tomes por el usuario debe quedar escrita y justificada en el plan.
- Si un requisito es imposible, dilo claramente y propón la alternativa más cercana viable.
- Prioriza criterios de aceptación verificables sobre descripciones largas.
