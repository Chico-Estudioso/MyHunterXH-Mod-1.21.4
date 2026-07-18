# Rework de Pórpora (dimensión de endgame)

Plan para convertir Pórpora (hoy un mundo **plano** y vacío) en una dimensión de endgame en condiciones.

## Estado de partida

- **Generación**: `minecraft:flat` (capas fijas de bloques porpora), `features:false`, sin estructuras.
- **Bioma**: sin mobs, sin vegetación, sin menas. Colores etéreos (cielo/niebla).
- **Framework**: `Porpora.java` / `PorporaEvents.java` — santuario de acceso + retorno; "reto final y
  recompensas" pendientes.
- **Estructuras del mod**: **procedurales por código** (`*Structure.java` + `*Piece.java`, sin `.nbt`),
  así que campamentos/minas/santuario se pueden autor­ar en Java (verificable por CI).

> ⚠️ **La CI (`build`) solo compila Java; NO valida el worldgen en JSON** (noise settings, biomas,
> features). Los cambios de terreno hay que **probarlos en juego**.

## Orden del rework

1. **Enemigos Nen (Guardianes de Pórpora)** ✅ — 6 hostiles con Nen (uno por tipo), stats de endgame,
   vía el sistema data-driven `WorldNpc` (sin clases nuevas). En los spawners del bioma + huevos. Son el
   **prerrequisito de los campamentos**. Texturas provisionales.
2. **Terreno** 🟡 (hecho, **a probar en juego**) — de plano a **ruido**: `noise_settings` propio
   (gradiente en Y + ruido de continentalness/erosion) con superficie porpora (grass/rock/stone) y
   suelo de bedrock; **bosques** (árboles `porpora_log`+`porpora_leaves`) y **minas** (vetas de
   `nen_ore`). El hub se asienta solo sobre la superficie (`getHeight`). Falta afinar el relieve.
3. **Campamentos + minas** 🟡 (hecho, **a probar en juego**) — 2 estructuras procedurales en el bioma de
   Pórpora: **Campamento de Pórpora** (fortín amurallado con torres + guarnición de 5 Guardianes de
   tipos variados) y **Mina de Pórpora** (pozo escalonado con vetas de `nen_ore` expuestas + 2 guardias).
   `PorporaCamp/Mine Structure+Piece`, registradas en `ModStructures`, con su `structure`/`structure_set`.
4. **Santuario de aparición** ✅ — `buildHub` rehecho: **santuario circular** (plataforma con borde de
   roca, anillo de 8 columnas con **dosel de hojas** y faroles, pebeteros con farol y un **medallón
   central** iluminado). El punto de spawn queda **despejado** (antes aparecías dentro de un faro).
5. **Cartas** ✅ — pobladas las categorías vacías **BEAST** y **COSMETIC**: 5 cartas de bestia
   (Buey, Lobo, Halcón, Oso, Quimera — buffs temáticos temporales vía `CardEffects.buff`) y 4
   cosméticas (Resplandor/Glowing, Héroe/Hero of the Village, Destellos y Fulgor con partículas vía
   `CardEffects.sparkle`/`radiance`). Registradas como ítem genérico (`UtilityCardItem`), con modelo,
   lang ES/EN (`item.`, `card.desc.`, `card.effect.`) y aparecen en la pestaña creativa. Con esto se
   cierra el rework de Pórpora.

## Guardianes de Pórpora (1)

| Enemigo | Tipo | Rol |
|---|---|---|
| Centinela | Enhancer | tanque cuerpo a cuerpo |
| Alquimista | Transmuter | a distancia (elemental) |
| Espectro | Emitter | a distancia (rayos) |
| Conjurador | Conjurer | a distancia |
| Titiritero | Manipulator | control |
| Vidente | Specialist | el más duro (★4) |
