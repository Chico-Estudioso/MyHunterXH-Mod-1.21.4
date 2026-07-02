# Diseño — OreRuti (cultivo de menas, app de Shu de la azada)

> App **ORE_RUTI** de la azada. Convierte una mena en una **cadena de cultivo** para "farmear" ese
> mineral. Es un subsistema grande; se implementa por fases.

## La cadena (por tipo de mena)

1. **Extracción** — clic derecho a una **mena** (cualquier `c:ores` que **no** sea la mena de Nen)
   con la azada impregnada (Shu + OreRuti) → te da **Semillas de mena** de ese mineral (consume la
   mena, cuesta un poco de aura).
2. **9 Semillas de mena** → **1 Esencia de semilla** (de ese mineral).
3. **9 Esencias de semilla** → **1 Semilla de plantación** (de ese mineral).
4. **Plantar** la Semilla de plantación → crece como un cultivo; al madurar del todo suelta
   **1 Fragmento de mena** (de ese mineral).
5. **9 Fragmentos de mena** → **1 lingote** (o mena pura) de ese mineral.

Todos los ítems intermedios son **genéricos**: un mismo ítem que guarda en su componente de datos el
**mineral de destino** (`Ore` = id del bloque de mena), y su tooltip muestra de qué mena es. Así no
hay que registrar 4 ítems × N minerales, sino **4 ítems** en total.

## Ítems

- `ore_seed` — Semilla de mena
- `seed_essence` — Esencia de semilla
- `planting_seed` — Semilla de plantación
- `ore_fragment` — Fragmento de mena

(Clase compartida `OreProductItem`; el nombre de nivel viene de la clave de traducción del ítem y el
mineral del `CUSTOM_DATA`.)

## Fases de implementación

- **Fase 1 (este PR)** — doc + los 4 ítems genéricos + la **extracción** (paso 1): clic derecho a una
  mena con la azada de OreRuti da Semillas de mena etiquetadas con ese mineral. `ORE_RUTI` pasa a
  implementada.
- **Fase 2** — la **cadena de combinación** (pasos 2, 3 y 5). Como los ingredientes llevan NBT (el
  mineral), no vale una receta vanilla de crafteo; se resolverá con lógica de combinación propia
  (evento de crafteo NBT-aware o una receta personalizada que exija 9 del mismo mineral y mismo nivel).
- **Fase 3** — el **cultivo** (paso 4): bloque de cultivo que crece y, al madurar, suelta el Fragmento
  del mineral guardado en la Semilla de plantación con la que se plantó.
- **Fase 4** — mapeo **mena → lingote/resultado** afinado (fragmento → lingote correcto por mineral).

## Notas de balance

- La extracción **consume la mena** (inviertes una para poder cultivar más), con coste de aura y un
  pequeño enfriamiento para no spamear.
- El mineral de Nen queda excluido de OreRuti.
