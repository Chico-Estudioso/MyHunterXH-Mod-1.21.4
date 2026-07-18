# Arco del Inframundo — "La Guerra de las Familias"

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

El **puerto bajo** (las Guaridas de la Mafia del mundo) se desangra: un sindicato Nen sin rostro,
**La Mano Vacía**, descabeza a las viejas familias no por oro, sino para **robar su aura** (cazan
usuarios de Nen y la extraen — engancha con la Ciencia Quimera). Persiguen una reliquia, el **Ojo de
Aura**, que multiplicaría su poder. La Asociación (Netero) manda al jugador a infiltrarse y detenerlos.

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
   Gacha). Jugable y testeable **ya** con el sistema de reputación actual (sin enemigos nuevos).
   - Stage 5 — *El aviso*: gánate un nombre en el bajo mundo (Mafia o Asociación).
   - Stage 6 — *Kurapika*: revela a La Mano Vacía y el Ojo de Aura (gate: rango ★1).
   - Stage 7 — *Infiltración*: entra al mercado negro (gate: ★2 o rep. Mafia ≥ 25).
   - Stage 8 — *El golpe*: enfrentamiento final (gate: ★3) → desenlace ramificado.
   - Stage 9 — *Epílogo*: cierre según bando; puente al siguiente arco.
2. **Sindicato La Mano Vacía** ⬜ — enemigos nuevos (Segador mini-jefe + el Sin Rostro, líder) vía el
   framework `WorldNpc`/entidad, huevos, y **enganchar sus muertes** a stages del arco (sustituir gates
   proxy por objetivos de combate reales).
3. **Set-pieces + clímax** ⬜ — evento/estructura del **mercado negro** (subasta asaltada), la pelea
   final contra el Sin Rostro y recompensas de bando (reliquia única). Puente narrativo a Greed Island
   / Quimera.

> ⚠️ Igual que en Pórpora: la CI compila Java pero **no valida** worldgen/estructuras. Las fases 2-3
> (enemigos, set-pieces) habrá que **probarlas en juego**.
