# Arco del Inframundo — "La Guerra de las Familias"

> **Este documento describe lo que hay en el código hoy.** La versión ampliada, con 10 capítulos y el talismán, está
> en [`GUION-HISTORIA.md`](GUION-HISTORIA.md), que es la que manda.

Continuación de la historia: **puente de poder intermedio entre el Examen de Cazador y Greed Island**.
Arco **original** de este HxH (inspirado en Yorknew, pero con historia distinta): el bajo mundo
portuario está en guerra y el jugador elige bando.

## Escalera de poder

`Examen (Cazador)` → **`Arco del Inframundo (★1 → ★3)`** → `Greed Island (jefes B … SS)`

Es la **primera misión de Netero**: en cuanto te estableces como Cazador (rango ★1), Netero te encamina
al bajo mundo *antes* de aspirar a Greed Island. Al cerrar el arco (★3), el epílogo te empuja
explícitamente a conseguir una **carta de jefe** y entrar a Greed Island. Los mentores siguen
disponibles en paralelo (mejoras opcionales).

## Premisa

El **puerto bajo** (las Guaridas de la Mafia del mundo) se desangra: un sindicato Nen, **el Corazón
Carmesí**, descabeza a las viejas familias no por oro, sino para **robar su aura** (cazan usuarios de
Nen y la extraen — engancha con la Ciencia Quimera). Persiguen una reliquia, el **Ojo de Aura**, que
multiplicaría su poder. La Asociación (Netero) manda al jugador a infiltrarse y detenerlos.

**Estética del sindicato** (rojo/púrpura, metáfora circulatoria): su **núcleo late escarlata**, sus
**miembros visten púrpura**. Jerarquía: *Miembros Púrpura* (rasos) → *Verdugo Púrpura* (a distancia) →
**Arteria Carmesí** (teniente que canaliza el poder del núcleo) → **Corazón Escarlata** (el líder).

**Kurapika** aparece como aliado: guardaespaldas de la **Familia Sorède** (original). El guía del
día a día es **el Corredor**, un *fixer* del bajo mundo (contacto nuevo del Teléfono).

## Mecánica: elección de bando

El arco gira sobre las **reputaciones que ya existen** (Mafia ↔ Asociación). El jugador avanza
haciendo:
- **Trabajos sucios** del Jefe Mafioso (sube reputación Mafia), o
- **Contratos de la Asociación** / limpieza del bajo mundo (sube reputación Asociación).

El **desenlace se ramifica** según qué reputación domine al llegar al clímax (final "de las familias"
vs final "de la Asociación").

## Estado técnico

- Se reutiliza el campo `storyStage` de la capability con **valores ≥ 5** (el hilo de mentores solo
  exige `>= 4`, así que **no se rompe** nada y no hace falta estado nuevo ni tocar el paquete de sync).
- Guía por el contacto **el Corredor** (`PhoneContacts.Contact.CORREDOR`, desbloqueado con
  `storyStage >= 5`), despachado en `PhoneLogic` → `UnderworldStory.call`.
- **Enganche**: en la **primera llamada a Netero** con rango ≥ ★1 (su primera misión, *antes* del
  círculo de mentores), te presenta al Corredor y fija `storyStage = 5` (`NeteroStory`).

## Fases del arco

1. **Espina narrativa (diálogo)** ✅ — `UnderworldStory` con 5 stages (5→9) guiados por el Corredor,
   con Kurapika en diálogo y **final ramificado** (Mafia/Asociación) + recompensa (Jenny + Ficha de
   Gacha).
   - Stage 5 — *El aviso*: gánate un nombre en el bajo mundo (Mafia o Asociación).
   - Stage 6 — *Kurapika*: revela al Corazón Carmesí y el Ojo de Aura (gate: rango ★1).
   - Stage 7 — *Infiltración*: caza a la **Arteria Carmesí** (gate: ★2 o rep. Mafia ≥ 25).
   - Stage 8 — *El golpe*: enfréntate al **Corazón Escarlata** (gate: ★3) → desenlace ramificado.
   - Stage 9 — *Epílogo*: cierre según bando; puente a Greed Island.
2. **Sindicato Corazón Carmesí** ✅ — 4 enemigos `WorldNpc` con huevos, texturas provisionales y
   spawns de bioma (rasos/teniente): **Miembro Púrpura** y **Verdugo Púrpura** (rasos, ★1), **Arteria
   Carmesí** (teniente, ★2) y **Corazón Escarlata** (líder, ★3, solo por historia/huevo). Sus muertes
   **avanzan el arco** (`UnderworldEvents`): matar la Arteria abre el clímax; matar el Corazón lo cierra.
   Los stages 7/8 **generan emboscadas** al llamar al Corredor. Balance en `BALANCE.md` §9.
3. **Set-pieces + clímax** ✅ — los golpes clave dejan de ser una emboscada suelta: el stage 7 monta el
   **asalto al mercado negro** (Arteria + escolta púrpura) y el stage 8 el **clímax** (Corazón Escarlata
   + Arteria + rasos, con aviso dramático y sonido). Recompensa de bando: la reliquia única **Ojo de
   Aura** (`ModItems.OJO_DE_AURA`, trofeo épico) además de Jenny + Ficha de Gacha, con mensaje según
   bando. Todo Java (validado por CI). *Pendiente opcional*: estructura de worldgen del mercado negro y
   ocupación de las Guaridas por el sindicato (no imprescindible; el arco ya está completo y jugable).

### Balance de los enemigos (intermedio Examen→Greed Island)

| Enemigo | Nen | Rango req. | Vida | Daño | Vel | Rol |
|---|---|---|---|---|---|---|
| Miembro Púrpura | Enhancer | ★1 | 26 | 5 | 0.28 | raso c/c |
| Verdugo Púrpura | Emitter | ★1 | 24 | 5 | 0.28 | raso a distancia |
| Arteria Carmesí | Manipulator | ★2 | 48 | 7 | 0.30 | teniente / mini-jefe |
| Corazón Escarlata | Specialist | ★3 | 68 | 9 | 0.30 | líder del arco |

> **⚠️ Corrección (2026-12-23):** la defensa real es del 30 %, no del 55–75 %, porque salen a nivel 1 por un fallo.
> El arco queda demasiado fácil. Ver `BALANCE.md` §9 y F1 en `PLAN-NUEVA-ERA.md`.
>
> **El bando mafia tampoco se puede alcanzar** hoy (F2), así que el final sale siempre «Asociación».

> ⚠️ Igual que en Pórpora: la CI compila Java pero **no valida** worldgen (biome_modifier/texturas). El
> spawn orgánico y el aspecto habrá que **probarlos en juego**; la lógica del arco (Java) sí la valida.
