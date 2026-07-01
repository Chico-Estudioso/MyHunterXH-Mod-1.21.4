# Pendiente de testear y pulir — Reworks de Hatsus

> Los reworks se implementaron sin poder testear en partida (PR #191, mergeado).
> Este documento recoge lo que hay que **verificar en juego** y lo que queda por
> hacer a nivel de **texturas/modelos ("skin")** y de código.

## 1. Notas para testear en partida

- **Mecánicas de "re-pulsar en X s"** (`bungee_pull`, `spore_cloud`): usan un
  **efecto marcador** como estado del segundo tiempo (Veneno en el objetivo /
  Caída Lenta en el jugador), no un temporizador dedicado. Verificar que el
  segundo lanzamiento se dispara de forma fiable dentro de la ventana y que no
  hay falsos positivos (p. ej. si el objetivo ya estaba envenenado por otra vía).
- **Invisibilidad verdadera** (`true_invisibility` en `texture_surprise` y
  `smoke_clone`): se aplica la invisibilidad **vanilla**, pero el render que
  **oculta la armadura/objetos** quedó diferido (cambio de API de render en
  1.21.4, no verificable sin build local). Ahora mismo la armadura sigue
  visible. Ver §2.
- **Entidades aliadas** (`deep_purple` 7 soldados, `smoke_clone`, `fake_double`):
  reutilizan **mobs vanilla** (golems de hierro / de nieve) reetiquetados. Hay
  que comprobar en juego:
  - que **no atacan al invocador** (marcados como "creados por el jugador"),
  - que **atacan a los hostiles**,
  - su **permanencia** (los golems no despawnean solos → posible acumulación).
- **Balance numérico general**: daños, costes, cooldowns y radios de destrucción
  se pusieron "a ojo". Repasar en partida:
  - `rose_bomb` cráter 12 (puede generar lag; es intencional),
  - `deep_purple` (7 golems permanentes puede ser demasiado fuerte),
  - `hypnotic_needle` ejecución instantánea de criaturas normales,
  - `nen_insight` (Mano de Midas) transmutando terreno a oro (¿griefing?).
- **`spiritual_message` (Lanzamiento Guiado)**: el daño base del arma se calcula
  de forma aproximada (6 espada / 7 hacha, +5 o +7 si imbuida). Ajustar si se
  quiere leer el daño real del arma.
- **`El Cristal` (`aura_sense`)**: coloca un end crystal en el suelo del punto de
  mira. La condición de "no dañar al invocador" solo cubre la colocación; si el
  cristal **explota al recibir un golpe**, la explosión vanilla sí puede dañar.
  Verificar si se quiere una explosión custom que ignore al dueño.

## 2. Qué necesita "skin" (texturas / modelos)

- **Iconos de efecto (HUD)** — *no existe* `assets/myhunterxh/textures/mob_effect/`.
  Ningún efecto del mod tiene icono (ni el antiguo `aura_collapse`). Faltan PNG
  (18×18) para:
  - `aura_collapse` (ya existía sin icono)
  - `forced_zetsu`
  - `true_invisibility`
  - `mineral_sense`
- **Invisibilidad verdadera**: falta el cambio de **render cliente** que oculta
  armadura/objetos cuando el jugador tiene `true_invisibility` (RenderLivingEvent
  / capa de armadura). No es una textura, es lógica de render.
- **Soldados/clones/dobles de humo** (`deep_purple`, `smoke_clone`, `fake_double`):
  hoy son golems/muñecos de nieve vanilla. Para que **parezcan de humo** harían
  falta entidad(es) custom con modelo + textura + renderer propios.
- **Dragón Dive** (`rhythm_echo`): hoy es un `NenProjectile` (esfera de poder)
  teñido de morado. Para que se vea como **cabeza de dragón** haría falta un
  modelo/renderer propio del proyectil.
- **El Cristal**: usa el end crystal vanilla. Si se quiere un "cristal de aura"
  con estética propia, necesita textura/modelo.
- **Varita del Choque** (`dowsing_chain`): actualmente es un efecto de combate
  (no materializa un item real en la mano). Si se quiere que sea un **item
  conjurado** de verdad, hay que crear el item + textura + lógica de duración.

## 3. Qué queda por hacer a nivel de código

- **Descripciones (`.desc` / `.use` / `.howto`)**: solo se actualizaron el nombre
  y la descripción de las **9 técnicas renombradas**. Las demás técnicas
  reworkeadas (p. ej. `deme_chan`, `nen_shield`, `aura_radiation`, `smoky_jail`,
  `doctor_blythe`, `gravity_well`, `rose_bomb`, etc.) conservan textos `.desc` /
  `.use` / `.howto` **antiguos** que ya no reflejan su comportamiento. Repasar en
  `es_es.json` y `en_us.json`.
- **Iconos de efecto**: crear las texturas (§2) y comprobar que el registro las
  encuentra.
- **Render de `true_invisibility`** (ocultar armadura).
- **Entidades custom** opcionales (soldados de humo, dragón) si se quiere estética
  propia en vez de reutilizar vanilla.
- **Estado transitorio real** para las técnicas de dos tiempos, si se prefiere a
  usar efectos-marcador.
- **Despawn/limpieza** de los aliados invocados si se decide que no sean
  permanentes.
