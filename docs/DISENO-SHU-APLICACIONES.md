# Diseño — Aplicaciones de Shu

> **Estado (fases 1–5 implementadas).** El sistema base de Aplicaciones de Shu está en el juego:
> selección por categoría con GUI, guardado en la capability, cooldown de cambio, y las **12 apps
> base** (pico/espada/hacha) funcionando. Este documento recoge lo hecho y la hoja de ruta pendiente.

![Elegir el Mau y elegir el Shu](img/mau-shu.jpg)

*Fotos del juego, sacadas por la CI.*

## Sistema base (implementado)

- **`ShuCategory`** — 10 categorías de ítem (pico, espada, hacha, pala, azada, caña de pescar, arco,
  ballesta, tridente, mazo), detectadas por tag o por ítem concreto.
- **`ShuApp`** — enum de aplicaciones `(categoría, implementada)`. Cada una define un efecto al tener
  Shu activo sobre un ítem de su categoría.
- **Capability** — mapa `shuApps` (categoría → app elegida) con NBT/sync/copyFrom.
- **`SelectShuAppPacket`** — elegir la app de una categoría; cambiarla tiene **cooldown de ~3 min**
  (`CHANGE_COOLDOWN_TICKS = 3600`), gestionado con el mapa de cooldowns de Hatsu.
- **GUI `ShuSelectScreen`** — pestañas por categoría (solo las que tienen apps), marca la equipada con
  ✔, muestra el cooldown y pinta en gris las apps aún no implementadas. Enlace **"Shu »"** en el
  loadout de Hatsu, junto a "Mau »".
- **`ShuEffects.active(player, stack)`** — devuelve la app activa del ítem empuñado (categoría + Shu
  imbuido + app elegida e implementada), usada por todos los handlers.

### Apps implementadas

**Pico** (`ShuMining` / `ShuFortune`)
- **Eficiencia máxima** — amplía la eficiencia de minado de Shu a ×2.5 (sobre el ×1.5 base).
- **Minar 3×3** — rompe el plano perpendicular a tu mirada.
- **Picar en direcciones** — taladro que perfora 2 bloques más hacia tu mirada (profundidad 3).
- **Veta** — flood-fill del mismo bloque conectado (vecindad 26), tope 64.
- **+2 Fortuna** — regenera los drops de menas con Fortuna +2 sobre el nivel actual del pico
  (`BlockDropsEvent` + `Block.getDrops` con copia encantada).

**Espada** (`ShuSword`, en `CombatNenEvents.onIncomingDamage`)
- **Sangrado leve** — Marchitamiento suave (DoT que ignora armadura) al golpear.
- **Robo de aura** — drena aura del golpe a tu reserva (25 %) + cura leve (10 %).
- **Golpe Perforante** — consume **todo** el Shu restante; el golpe ignora ~50 % de la armadura
  (aprox. de mitigación, +2 % de daño por punto de armadura).
- **Estocada Larga** — empuje fuerte al golpear + alcance de interacción +2 (`ShuAttributes`).

**Hacha** (`ShuMining` / `ShuAxe`)
- **Tala en cadena** — flood-fill de troncos (`BlockTags.LOGS`), tope 128.
- **Línea de Corte** — en golpe **crítico**, franja de daño frontal (4×1,5) con partículas de barrido.
- **Despellejar** — *placeholder*: clic derecho (sin agacharse) con el hacha impregnada muestra el
  mensaje "próximamente". **Falta la mecánica real.**

## Pendiente

### 1. Mecánica de Despellejar (hacha)
Diseñar y programar el efecto real del clic derecho con el hacha impregnada (p. ej. mejor botín/cuero
al matar animales, o un "desollado" que da recursos extra de mobs cercanos). Hoy es solo mensaje.

### 2. Apps para el resto de categorías
El framework ya reconoce pala, azada, caña de pescar, arco, ballesta, tridente y mazo; les faltan apps.
Ideas de partida:
- **Pala** — cavar 3×3, imán de drops, "excavar en cono".
- **Azada** — arar/cosechar en área, replantar automático.
- **Caña** — botín de pesca mejorado, recogida más rápida, arrastrar entidades.
- **Arco/Ballesta** — flechas con Shu (perforación, retroceso), recarga más rápida.
- **Tridente** — Lealtad/Canalización mejoradas, corriente en seco.
- **Mazo** — onda de impacto al caer, aturdimiento en área.

### 3. Maestría → Emblemas → Sellos de Shu permanentes ✔ (implementado)
- **Maestría**: la capability cuenta los usos de Shu por categoría (`shuMastery`). Al alcanzar el
  umbral (**200 usos**) en una categoría, se concede una vez su **Emblema de Shu** (`ShuMastery`).
- **Emblema** (`ShuEmblemItem`): guarda su categoría. **Clic derecho** con **4 emblemas de categorías
  distintas** en el inventario los funde en un **Sello de Shu**.
- **Sello** (`ShuSealItem`): úsalo con un arma/herramienta compatible en la **mano secundaria** →
  **impregnación permanente** (`NenImbuedItem.imbuePermanent`, `ImbueExpiry = Long.MAX_VALUE`): el Shu
  **no expira**.
- Pendiente de pulido: consumir un poco de aura por uso del ítem sellado (hoy el sellado es
  permanente sin coste por uso) y un craft/coste más caro si se desea rebalancear.

## Nota MAU (aparte)
Un Potenciador solo puede tener MAUs de tipo Potenciador, etc. Falta **diseñar qué MAUs** hacer por
tipo: técnica **extra**, más vistosa que un golpe normal pero por debajo de un Hatsu; algo útil y
llamativo de tu tipo.
