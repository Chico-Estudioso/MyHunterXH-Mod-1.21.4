# Plan 3D / GeckoLib — MyHunterXH

Hoja de ruta viva de todo lo que podemos llevar a **modelos 3D GeckoLib**. Se va marcando poco a poco.

## Principios

- **Aditivo, nunca destructivo.** Los modelos 3D van **encima** de lo que ya hay. Las partículas y su
  lógica **no se borran** — se mantienen como complemento y como rollback.
- **Nada a ciegas.** Cada modelo se diseña y se itera en el **previsualizador offline**
  (`scratchpad/geo_preview.py`) hasta que se aprueba, **antes** de tocar el repo. No puedo probar en el
  juego, así que la forma se valida por imagen y el resultado final se afina con capturas del juego.
- **Rollback barato.** Cada enganche 3D debe poder revertirse quitando 1 clase / 1 línea, dejando las
  partículas intactas.
- **Reutilizar la dependencia GeckoLib** que ya tiene el mod (las skins de NPC ya son 3D con ella).
- **Estilo vanilla-fiel**: solo cuboides, texturas 16/32px, paleta de los tipos de Nen, emisivo para auras.
  Nada de modelos orgánicos/HD. Los efectos 3D son "vanilla+", no lo sustituyen.
- **Entidades/constructos de Nen = color del aura, SIN textura pintada**: como son manifestaciones de Nen
  (soldado de humo, cabeza de dragón, bestias…), van tintadas del color del tipo de Nen de la técnica
  (textura blanca uniforme + tinte, como los proyectiles). No hay que pintar skins. Una skin de Minecraft
  solo encaja en el humanoide `nen_npc` (por eso los NPC sí usan skins).
- **Opt-out (config `visuals_3d`)**: interruptor maestro (`enable_3d_models`) + granular
  (`enable_3d_aura`, `enable_3d_charge_orb`). Con false → **modo purista**: solo partículas vanilla.

## Cómo se conecta el 3D

- **Entidades** (`NenProjectile`, NPCs): implementan `GeoEntity` + `GeoModel` + `GeoEntityRenderer`.
  `NenProjectile` **ya es GeoEntity** → cualquier técnica que lance un proyectil ya tiene entidad.
- **Jugador** (auras, canalizaciones): vía `RenderLevelStageEvent` iterando jugadores (así se accede a
  la capability; el refactor EntityRenderState de 1.21.4 impide usar RenderLayer/ RenderPlayerEvent para
  leer datos del jugador).
- **Solo partículas sin entidad**: para darles 3D hay que **crear una entidad visual efímera** con el
  modelo, o dejarlo en partículas si ya luce.

---

## Catálogo de formas (todos los modelos a hacer)

Leyenda: ✅ hecho · 🎨 diseñado en previewer (falta cablear) · ⬜ por hacer.

| # | Forma | Arquetipo | Estado | Uso principal |
|---|-------|-----------|--------|---------------|
| 1 | **Orbe** | esfera de aura facetada | ✅ | proyectil por defecto (`nen_orb`) |
| 2 | **Disco** | sierra / plato octagonal | ✅ | `ripper_cyclotron`, `nen_shield` |
| 3 | **Bomba** | esfera + mecha + chispa | ✅ | `rose_bomb` (bomba rosa) |
| 4 | **Dardo / aguja** | afilado a punta + aletas | ✅ | agujas de Manipulador (`needle_curse`, `hypnotic_needle`, `pin_needle`); Mau pendiente |
| 5 | **Lanza** | asta + guarda + punta | ✅ | `blood_lance` |
| 6 | **Estrella** | jack de 6 puntas | ✅ | `star_rain`, `nen_volley` |
| 7 | **Rayo / haz** | bolt dentado que se afila | ✅ | `lightning_palm`, `chain_lightning` |
| 8 | **Cadena** | eslabones eléctricos | ⬜ | `chain_lightning` (NenChain) |
| 9 | **Roca / puño** | roca facetada de aura | ⬜ | `jajanken_rock`, carga del Big Bang |
| 10 | **Hoja / tijera** | cuchilla de aura | ⬜ | `jajanken_scissors` |
| 11 | **Onda / palma** | onda expansiva | ⬜ | Jajanken Papel (`aura_burst`), shockwaves |
| 12 | **Cúpula / domo** | domo elemental | ⬜ | NenZone (fuego / escarcha / veneno / vacío) |
| 13 | **Aura de llama** | cono envolvente | ✅ | jugador (Ten/Ken/Ryu/Ren) |
| 14 | **Detonación** | onda de choque efímera | ⬜ | impactos / explosiones |

Las formas 1–6 son **proyectiles con entidad** (`NenProjectile` + campo `shape`): integración limpia.
Las 7–11 son hoy **solo partículas** (necesitan entidad efímera o ancla al jugador). 12 y 14 son de zona/impacto.

---

## ✅ Hecho

- [x] **Previsualizador offline** de `.geo.json` (rotaciones + vistas **iso / front / side**) — `scratchpad/geo_preview.py`.
      Uso: `python3 geo_preview.py modelo.geo.json salida.png [iso|front|side]`. Para criaturas frontales usar `front`.
- [x] **Vista previa del Creador de Hatsus**: lanzador 3D GeckoLib + efecto 2D + orientación/animación sincronizada.
- [x] **NPCs**: 2ª capa (relieve: sombrero/ropa) en el modelo `nen_npc` compartido.
- [x] **Proyectil de aura**: orbe 3D (gema facetada GEM7) girando/latiendo — `nen_orb`. (Todas las técnicas de proyectil ya lo usan.)
- [x] **Aura de Nen del jugador**: cono de llama 3D, tintado por tipo, intensidad por técnica (Ten/Ken/Ryu/Ren). Partículas de pies intactas.

## 🔜 Pendiente inmediato (cierre de lo ya empezado)

- [ ] **Tinte por color** de los proyectiles (teñir por tipo de Nen vía `getRenderColor`; pendiente de fijar el paquete exacto de `Color` en GeckoLib 4.8).
- [ ] **Sincronizar auras de otros jugadores** al cliente (ahora el aura se ve sobre todo en el jugador local).
- [ ] **Afinar en el juego** aura y orbe con capturas: tamaño, altura, emisión, escala por técnica.

---

## Grupo A — Proyectiles con entidad (fácil, bajo riesgo)

Ya lanzan `NenProjectile` (GeoEntity). Plan: **campo "shape"** en `NenProjectile` para que cada técnica
elija su modelo 3D. Un solo sistema cubre todos. Partículas intactas.

- [x] **Sistema de formas** (`shape`) sincronizado en `NenProjectile` + `GeoModel` que elige `.geo.json` por forma.
- [x] **Disco** (`nen_disc`) → `ripper_cyclotron` (disco perforante). Sierra/plato octagonal que gira rápido.
- [x] **Bomba** (`nen_bomb`) → `rose_bomb` (bomba rosa de Meruem). Esfera facetada + mecha + chispa.
- [x] **Dardo/aguja** (`nen_dart`) → agujas de **Manipulador**: `needle_curse`, `hypnotic_needle`, `pin_needle`
      (dardo teledirigido añadido, tether de partículas intacto). Pendiente: **Mau por defecto de Manipulador**.
- [x] **Lanza** (`nen_lance`) → `blood_lance`.
- [x] **Estrella** (`nen_star`) → `star_rain`, `nen_volley`.
- [ ] **Esfera de poder** (por defecto el orbe) → `double_orb`, `nen_ball`, `rhythm_echo`, `nen_punch_ranged`… (se puede dar forma propia a algunas).

## Enfoque general (mejor que modelos por técnica)

En vez de un modelo 3D por técnica (puños, tijeras, palmas…), se realza el **cómo se carga y se lanza**:

- [x] **Orbe de carga en la mano** (`NenChargeOrbRenderer`): al **cargar o canalizar**, un orbe de aura 3D
      crece en la mano del jugador local, tintado por tipo de Nen, y desaparece al lanzar. Cubre de golpe
      todas las técnicas de puño/canalizadas (Big Bang, Jajanken piedra, proyectiles cargados…).
- [x] **Proyectiles cargados más grandes**: `NenProjectile.setRenderScale` + `scaleModelForRender`. Aplicado a
      TODAS las técnicas de proyectil cargadas: blood_lance, rose_bomb, ripper_cyclotron, nen_ball, double_orb,
      nen_punch_ranged. (El orbe de carga en la mano ya es automático para toda técnica cargada/canalizada.)

## Grupo B — Solo partículas (más trabajo: crear entidad visual o anclar al jugador)

No tienen entidad hoy. Requieren entidad efímera con modelo, o renderer anclado. Se decide caso por caso.

- [x] **Rayos / haces**: `lightning_palm`, `chain_lightning` → bolt 3D dentado (`beam`) lanzado como `NenProjectile`
      visual (daño 0), encima del cono/cadena de partículas. lightning_palm lo repite mientras canaliza.
- [ ] **Big Bang (puño canalizado)**: `big_bang_impact` (+ `skin_fortification`). Orbe de carga que **crece en el puño** al canalizar → gran esfera/onda al soltar. Anclado al jugador.
- [ ] **Jajanken de Gon**: `jajanken_rock` (Piedra: orbe/roca en el puño), `jajanken_scissors` (Tijera: hoja de aura), `aura_burst` (Papel: palma/onda). Anclado al puño.
- [ ] **Agujas de Illumi**: `hypnotic_needle`, `pin_needle` (tether de partículas). Aguja 3D si se quiere.
- [ ] **Escudo**: `nen_shield` (disco de aura flotante de partículas) → disco 3D orbitando.

## Grupo C — Otras oportunidades 3D (ideas, sin empezar)

- [ ] **NPCs**: modelos propios por personaje (hoy todos usan el humanoide `nen_npc` con distinta skin). P. ej. Neferpitou, Meruem con silueta propia.
- [ ] **Bestias de Nen** (`NenBeastEntity`): modelo propio en vez del humanoide.
- [ ] **Ítems 3D**: modelos con volumen para armas/objetos del mod (en vez de sprites planos) — vía modelos de ítem GeckoLib o modelos vanilla con relieve.
- [ ] **Manzana de Nen / objetos especiales**: brillo/modelo propio.
- [ ] **Zonas** (NenZone: fuego/escarcha/veneno/vacío): cúpula/domo 3D según elemento, encima de las partículas.
- [ ] **Detonaciones / impactos**: onda de choque 3D efímera.

## Criaturas / constructos de Nen (entidades — color de aura, sin textura)

Manifestaciones que hoy usan placeholders vanilla o no existen. Se diseñan como modelos cuboides y se
tiñen del color del tipo de Nen. Leyenda: ✅ hecho · 🎨 diseñado en previewer · ⬜ por hacer.

| Constructo | Estado | Notas |
|---|---|---|
| **Soldado de humo** | ✅ | Entidad `SmokeSoldierEntity` (frágil, combate hostiles, se disipa a los 30 s) con modelo propio tintado por tipo. Reemplaza al SnowGolem en `smoke_clone`. |
| **Cabeza de dragón** | 🎨 | v3 (frontal, estilo 🐲: ojos, morro, cuernos, bigotes). Para una manifestación de dragón (proyectil/invocación). |
| **Bestias de Nen** (`NenBeastEntity`) | 🟡 | Cableado un **cuadrúpedo** (`nen_beast_quad`, tintado por color de aura del dueño). **Continuar:** más siluetas (voladora/serpiente ya diseñadas), animación de patas propia (hoy `root` en un solo hueso), y elegir modelo según tipo. |
| **Personajes/jefes** que falten como entidad | ⬜ | a concretar nombres (la mayoría de skins ya son NPC humanoides). |

> **📍 2026-12-23:** los modelos de dragón, voladora y serpiente de los que habla este documento nunca se subieron al
> repo. Los sustituyen las 9 bestias (E3) y la lista de modelos de `PLAN-NUEVA-ERA.md`.

> **⚠ Continuación pendiente:** el cableado de criaturas queda **a medias a propósito** — hay modelos diseñados
> (dragón, voladora, serpiente) sin cablear, y la bestia necesita animación de patas y variantes por tipo.
> Retomar en una sesión dedicada.

> **Nota de gameplay (no 3D):** los **Maus son técnicas** (触, Shift+clic derecho), **no** estas criaturas.
> El sistema de Mau (selección/desbloqueo) ya existe; falta ampliar los Maus por tipo vía Gacha + Ciencia
> Quimera. Ver **`DISENO-MAU.md`**. (Estas criaturas 3D son bestias/constructos, cosa aparte.)

**Flujo de cableado de una criatura** (cuando toque): modelo `.geo.json` → `GeoEntity` + `GeoModel` +
`GeoEntityRenderer` (tinte por textura de tipo, como el proyectil) → registrar `EntityType` + renderer →
sustituir el placeholder (p. ej. el SnowGolem de `smoke_clone`). Sin texturas que pintar.

---

## Prioridad sugerida

1. Cerrar lo empezado: **tinte del orbe** + **sync de auras** + afinar en juego.
2. **Grupo A**: sistema de `shape` + **disco** y **bomba** (integración limpia, ya hay entidad).
3. **Grupo B** de mayor impacto visual: **Jajanken** y **Big Bang** (muy icónicos), aceptando que requieren entidad/ancla nueva.
4. Grupo C según apetezca.

> Marca con `[x]` lo aprobado/hecho. Cada punto pasa por: **diseño en previewer → tu visto bueno → wiring aditivo → CI verde → prueba en tu partida**.
