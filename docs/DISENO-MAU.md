# Diseño del sistema de Mau (触)

Documento de seguimiento del sistema de **Maus**. Los Maus **son técnicas** 触 (no bestias/entidades):
la habilidad de firma de bajo coste por tipo de Nen, que el jugador lanza con **Shift + clic derecho**.

## Visión (lo que buscamos)

- Cada jugador puede **coleccionar y ELEGIR** entre varios Maus **de su tipo de Nen** (uno activo).
- **Obtención**:
  - **Ciencia Quimera** → **1 Mau base por tipo** de Nen (el de arranque).
  - **Gacha** → **el resto** de Maus (colección/rareza).
- Falta **plantear y diseñar** los Maus adicionales (cuántos por tipo, qué hace cada uno, coste/rareza).

## Lo que YA existe en el mod (base sólida)

- **`MauTechnique`** (`nen/mau/MauTechnique.java`): clase base; `execute(player, cap)` = efecto del Mau.
- **`Maus.java`**: registra **6 Maus (1 por tipo)**: Enhancer, Transmuter, Emitter, Conjurer, Manipulator, Specialist.
- **`MauRegistry`**: `BY_TYPE` (Mau por defecto de cada tipo) **+ `BY_ID`** (soporta **varios Maus por id**) +
  `TYPE_OF` (id → tipo requerido). Es decir, **ya se pueden registrar más de uno por tipo** con
  `register(id, requiredType, technique)`.
- **Selección**: `MauSelectScreen` (UI) + `SelectMauPacket` / `ActivateMauPacket` + `MauInput` (Shift+clic der.).
  → **el jugador ya elige** qué Mau tiene activo.
- **Desbloqueo**: `MauUnlocks.check(...)` + `INenCapability#unlockMau(id)` (set de Maus desbloqueados,
  sincronizado). El gating real "por eventos" está **pendiente de afinar** (ver `PlayerNenEvents:105`).

## Lo que falta (plan)

1. **Diseñar los Maus adicionales por tipo** — cuántos, temática, efecto, coste de aura, rareza.
   (Los 6 actuales quedan como el "Mau base" de cada tipo → los que dará la Ciencia Quimera.)
2. **Gacha** (⚠ por construir): fuente de los Maus extra. Ver dependencia abajo.
3. **Ciencia Quimera** (⚠ por construir): otorga el Mau base del tipo del jugador.
4. **Cablear las fuentes de desbloqueo** → `unlockMau(id)`:
   - Ciencia Quimera completa/usa X → `unlockMau(base_del_tipo)`.
   - Gacha entrega un Mau → `unlockMau(id_del_mau)`.
5. **Pulir el gating** de `MauUnlocks` (hoy es un gancho preliminar).

## Preguntas abiertas (a decidir con el usuario)

- ¿**Cuántos Maus por tipo** en total (incluyendo el base)? ¿Mismos por tipo o variable?
- ¿Los Maus tienen **rareza** (común/raro/…)? ¿Afecta al Gacha?
- ¿Se pueden tener **varios desbloqueados** y cambiar el activo libremente (ya lo permite la UI), o hay
  coste/límite?
- ¿El Gacha da Maus de **cualquier tipo** o solo del tipo del jugador?

## Dependencias / orden

- **Sistema de Mau (selección/desbloqueo):** ✅ ya existe (afinar gating).
- **Gacha:** ⬜ por construir (bloquea la obtención de los Maus extra).
- **Ciencia Quimera:** ⬜ por construir (bloquea el Mau base por tipo).
- Sugerido: **Gacha primero** (o en paralelo) → luego diseñar/registrar los Maus extra y cablear sus
  desbloqueos → Ciencia Quimera otorga el base.
