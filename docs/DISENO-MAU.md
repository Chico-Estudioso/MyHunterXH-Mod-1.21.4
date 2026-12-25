# Diseño del sistema de Mau (触)

Documento de seguimiento del sistema de **Maus**. Los Maus **son técnicas** 触 (no bestias/entidades):
la habilidad de firma de bajo coste por tipo de Nen, que el jugador lanza con **Shift + clic derecho**.

![Elegir el Mau y elegir el Shu](img/mau-shu.jpg)

*Fotos del juego, sacadas por la CI.*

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

## Decisiones (confirmadas por el usuario)

- **Solo de tu tipo**: un usuario de Nen **solo puede aprender/usar Maus de su propio tipo de Nen**.
- **Rarezas**: los Maus tienen **rareza**, pero **simple** (sin mucha profundidad — p. ej. común/raro/épico).
- **1ª tanda**: el **Mau de la Ciencia Quimera** (el base del tipo) + **2 Maus extra** por tipo.
- **Cambio de equipado libre** (ya lo permite la UI de selección): tener varios desbloqueados y elegir el activo.
- **Integración en la GUI**: los Maus aparecen en el **Árbol de Hatsus, junto a los Shu**, con su **GUI para
  cambiar el Mau equipado**. (Ya existe `ShuSelectScreen` para los Shu y `MauSelectScreen` para los Maus →
  falta **colocar el acceso al Mau en el árbol** al lado del nodo Shu.)

## Plan de la 1ª tanda

1. Registrar por tipo (`register(id, tipo, tecnica)`): mantener el actual como **base** (el de Ciencia Quimera)
   + diseñar **2 Maus extra** por tipo, con su **rareza**.
2. **Rareza**: campo simple en `MauTechnique` (enum COMÚN/RARO/ÉPICO) para el filtrado del Gacha y la UI.
3. **Restricción de tipo**: al aprender/seleccionar, gate por `cap.getNenType()` == tipo del Mau.
4. **Acceso desde el Árbol de Hatsus**: añadir el nodo/botón del Mau junto al del Shu (abre `MauSelectScreen`).
5. **Fuentes de desbloqueo**: Ciencia Quimera → `unlockMau(base_del_tipo)`; Gacha → `unlockMau(mau_extra)`.
   (Ciencia Quimera ya está parcialmente implementada: mesa de alquimia + recetas + `QuimeraGrant`.)

## Dependencias / orden

- **Sistema de Mau (selección/desbloqueo):** ✅ ya existe (afinar gating).
- **Gacha:** ⬜ por construir (bloquea la obtención de los Maus extra).
- **Ciencia Quimera:** ⬜ por construir (bloquea el Mau base por tipo).
- Sugerido: **Gacha primero** (o en paralelo) → luego diseñar/registrar los Maus extra y cablear sus
  desbloqueos → Ciencia Quimera otorga el base.

---

## Propuesta de Maus — 1ª tanda (revisada v2, decisiones del usuario)

**Estructura por tipo**:
- **Base** (ya existe): el Mau por defecto actual. Rareza **común**. Lo tienes por ser de ese tipo.
- **Ciencia Quimera = el default MEJORADO**: misma idea, más potente / con extra. Rareza **rara**.
- **2 extra** (por Gacha): dos técnicas nuevas del tipo. Rareza variada.
- Todos **solo del propio tipo** del jugador.
- **Nota de balance**: subir un poco el **cooldown** de los Maus en general (tienen más chicha ahora).

Leyenda de rareza: 🟢 común · 🔵 rara · 🟣 épica.

### Potenciador (Enhancer) — base: gran salto + onda/cráter al aterrizar
- **Quimera** 🔵 *Meteoro*: salto más alto, cráter mayor y onda que lanza+aturde en área.
- Extra 1 🟢 *Furia*: buff **breve** de Fuerza/Resistencia (moderado, **sin pasarse**).
- Extra 2 🔵 *Puño certero*: durante ~2-3 s tus **golpes a puño son SIEMPRE críticos** (aunque no saltes) y con **más empuje**. (cooldown algo mayor.)

### Transmutador (Transmuter) — base: proyectil elemental por afinidad
- **Quimera** 🔵 *Torrente elemental*: ráfaga/doble proyectil, más daño + efecto de estado del elemento.
- Extra 1 🔵 *Terreno elemental*: transforma el suelo del punto de mira en una **zona de tu elemento** persistente
  (veneno→charco venenoso; hielo→placa resbaladiza que ralentiza/moja; fuego→fuego; rayo→chispazos; etc.).
- Extra 2 🔵 *Manto elemental*: te recubres del elemento unos segundos (**represalia** al ser golpeado).

### Emisor (Emitter) — base: rayo sostenido + pulso final
- **Quimera** 🔵 *Rayo perforante*: rayo más largo, atraviesa, pulso final mayor.
- Extra 1 🟢 *Granada de aura*: proyectil con **arco/caída** que al impactar hace daño y **rompe pocos bloques**.
- Extra 2 🔵 *Perforante*: proyectil rápido que **atraviesa** varios enemigos en línea (pierce) — daño limpio y directo, sin romper bloques. (opción C elegida.)

### Conjurador (Conjurer) — base: pistola de Nen (5 balas)
- **Quimera** 🔵 *Revólver reforzado*: más balas / más daño / recarga.
- Extra 1 🟢 *Muro conjurado*: invoca una pared/escudo de aura temporal.
- Extra 2 🔵 *Hoja conjurada*: arma de aura que potencia tus golpes cuerpo a cuerpo un rato.

### Manipulador (Manipulator) — base: levita objetivo/bloque y lo lanza
- **Quimera** 🔵 *Marioneta mayor*: levanta a varios objetivos / los lanza con más fuerza.
- Extra 1 🔵 *Fundir materia*: al mirar un bloque, **altera su estado** y te da el producto (arena→cristal, mena→lingote…) — interacciones de "fundición" para dar consistencia.
- Extra 2 🟢 *Aguja de control*: lanzas una **aguja**; si golpea a un ser le aplica **Debilidad II + ceguera breve** (para reposicionarte). (usa el modelo de dardo 3D.)

### Especialista (Specialist) — base: zona de dominio (slow+blindness, te curas)
- **Quimera** 🔵 *Dominio absoluto*: zona mayor/duradera + debilidad añadida.
- Extra 1 🔵 *Cúpula de piedra*: genera una **cúpula de piedra** a tu alrededor para protegerte, con **antorchas dentro**.
- Extra 2 🔵 *Campo de debilidad*: **área pequeña** (como el Mau normal) que aplica **Debilidad** a todos **menos a ti**.

> **Total 1ª tanda**: 6 Quimera (default mejorado) + 12 extra = **18 Maus nuevos** (+ los 6 base actuales).
> Efectos ya concretados; falta afinar coste/cooldown/rareza al implementar.

## Estado de implementación (1ª tanda)

- **A · Infraestructura** ✅ (PR de rareza): enum `MauRarity` (común/rara/épica), `MauRegistry` con
  rareza (`register(..., rarity, ...)` + `rarityOf(id)`), y la **GUI de selección** muestra toda la
  colección equipable (tu tipo + universales) con **color por rareza** y estado **bloqueado/desbloqueado**
  (solo se equipan las desbloqueadas). El gate **"solo tu tipo"** ya estaba (en `SelectMauPacket`).
- **B · Los 6 Maus Quimera** (default mejorado por tipo) ✅: Enhancer *Meteoro*, Transmuter *Torrente
  elemental*, Emitter *Rayo perforante*, Conjurer *Revólver reforzado*, Manipulator *Marioneta mayor*,
  Specialist *Dominio absoluto* (rareza rara). Desbloqueo **provisional** del de tu tipo (`MauUnlocks`).
- **C · Los 12 Maus extra** (2 por tipo) ✅: Enhancer *Furia*/*Puño certero*, Transmuter *Terreno
  elemental*/*Manto elemental*, Emitter *Granada de aura*/*Perforante*, Conjurer *Muro conjurado*/*Hoja
  conjurada*, Manipulator *Fundir materia*/*Aguja de control*, Specialist *Cúpula de piedra*/*Campo de
  debilidad*. (Algunos efectos hook-heavy —"siempre crítico", "represalia al golpear"— van **aproximados**
  con buffs/aura hasta tener el enganche de combate.)
- **Desbloqueo del Quimera** ✅: **Ciencia Quimera** — receta *"Mau Quimera"* en la **Mesa de Alquimia**
  (3 viales de aura máxima + 2 gemas de Nen + 1 cristal de Nen) desbloquea el Quimera de **tu tipo**.
- **Desbloqueo de los extra** ✅: **Gacha de Nen** — gastas **Fichas de Gacha** (las sueltan los
  mentores al derrotarlos) en la GUI del Gacha (ítem *Ficha de Gacha* → clic derecho) y desbloqueas un
  **Mau extra de tu tipo** ponderado por rareza (común 6 / rara 3 / épica 1). Ya no hay desbloqueo
  provisional. Ver `DISENO-GACHA.md`.

> **1ª tanda COMPLETA** ✅: 6 base + 6 Quimera + 12 extra (+ 2 universales) registrados y equipables por
> tipo, con rareza y UI. Fuentes reales cableadas (Gacha / Ciencia Quimera).

## Balance (paso 2)

- **Coste y cooldown escalan por rareza** (`NenConfig` sección `mau`): común ×1.0 · rara ×1.4/×1.6 ·
  épica ×2.0/×2.6 (coste/cooldown). *Cuanto más cheto, más cooldown.* Cooldown base 120 t (6 s).
- El coste base sigue **por debajo de cualquier Hatsu**: los Maus son útiles pero **no sustituyen en
  efectividad a los Hatsus**.
- **Efectos con enganche de combate** ✅ (ya no son aproximaciones): *Puño certero* (ventana en la que
  tus golpes **a puño** son **siempre críticos** + empuje, en `CombatNenEvents`) y *Manto elemental*
  (ventana de **represalia** elemental al **ser golpeado**). Valores en `NenConfig` (`mau`).
- Pendiente: afinar magnitudes/duraciones con el juego (paso 2, cuando se pueda ver).
