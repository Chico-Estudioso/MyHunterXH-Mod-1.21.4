# MyHunterXH — Mod de Hunter × Hunter para Minecraft (NeoForge 1.21.1)

Un mod de Minecraft (**NeoForge 1.21.1**) que recrea el sistema de **Nen** de *Hunter × Hunter*:
conviértete en Cazador, despierta tu aura, sube de rango y domina técnicas propias. El mod apuesta por
mantener la esencia **vanilla** de Minecraft y añadir sistemas encima (efectos 3D **opcionales**).

![Cargar un Hatsu, tu clan, los jefes, tu túnica, el Continente Oscuro y el Sin Nombre](docs/img/portada.jpg)

## Qué ofrece

- **Sistema de Nen completo** — tipo de Nen (6 tipos + hexágono de compatibilidad), aura y las técnicas
  base **Ten, Zetsu, Ren, Gyo, En, Ko, Ryu, Ken**; progresión de Cazador (nivel 1-100, rangos hasta ★5),
  Colapso de Aura, meditación, Prueba de Ren, clanes, roles y logros.
- **Hatsu** — **60+ técnicas** propias por rango (Principiante → Maestro + extra), agrupadas en árboles por
  mentor (*umbrellas*). Modos de casteo instantáneo/carga/canalizado/tiempo de conjuro, maestría y cooldowns.
- **Creador de Hatsus** — diseña tu **propia técnica**: eliges efectos, ajustas parámetros, marcas
  contrapartes/juramentos, con **balance por puntos**, vista previa 3D y export/import compartible.
- **Shu (周)** — recubre tus ítems de aura: aplicaciones por categoría (espada, hacha, pala, azada, arco,
  tridente, maza, pesca…), maestría, emblemas y sellos permanentes.
- **Mau (触)** — técnica de firma por tipo de Nen (Shift + clic derecho), con selección y desbloqueo.
- **Examen de Cazador**, **mentores** (21) que enseñan Hatsus, **jefes**, **Coliseo del Cielo**, **misiones**,
  **teléfono de Cazador** (GPS, bestiario, contactos, duelos), **cartas de Greed Island**, banco de Jenny.
- **Mundo** — estructuras propias (sede de la Asociación, guaridas mafiosas, puestos, campos de entrenamiento,
  yacimientos de mena de Nen) y dimensiones (**Greed Island**, **Porpora**).
- **Ciencia Quimera** — alquimia con mesa propia, recetas data-driven y carga de viales de aura *(en curso)*.
- **Efectos 3D (GeckoLib)** — proyectiles, auras y constructos con modelos 3D low-poly vanilla-fieles.
  Vienen **activados por defecto**; quien prefiera solo partículas vanilla puede **desactivarlos** (ver abajo).

### Desactivar los efectos 3D

Están **encendidos de serie**. Para apagarlos, edita el archivo de configuración
**`config/myhunterxh-common.toml`** (se genera al arrancar el mundo una vez) en la sección
**`[visuals_3d]`** y pon en `false` lo que quieras:

```toml
[visuals_3d]
    enable_3d_models = true      # interruptor MAESTRO (apágalo para volver 100% vanilla)
    enable_3d_aura = true        # aura de llama 3D del jugador (Ten/Ken/Ryu/Ren)
    enable_3d_charge_orb = true  # orbe de aura 3D en la mano al cargar/canalizar
```

Con `enable_3d_models = false` se ocultan **todos** los modelos 3D y solo se ven las partículas
vanilla de siempre (nada se rompe: los efectos siguen funcionando, solo cambia lo visual).

## Estado y seguimiento

El mod está en desarrollo activo. El **mapa completo y el estado al día** de todos los subsistemas está en
**[`docs/ESTADO-DEL-MOD.md`](docs/ESTADO-DEL-MOD.md)** (se actualiza periódicamente). Otros documentos de diseño:

- [`docs/SEGUIMIENTO.md`](docs/SEGUIMIENTO.md) — **empieza aquí**: hecho, en curso y por probar.
- [`docs/GUION-HISTORIA.md`](docs/GUION-HISTORIA.md) — la historia completa.
- [`docs/PLAN-NUEVA-ERA.md`](docs/PLAN-NUEVA-ERA.md) — el trabajo que viene.
- [`docs/DISENO-ATRIBUTOS-FICHA.md`](docs/DISENO-ATRIBUTOS-FICHA.md) — ficha, hexágono y comparación.
- [`docs/DISENO-CREADOR-HATSUS.md`](docs/DISENO-CREADOR-HATSUS.md) — Creador de Hatsus.
- [`docs/DISENO-MAU.md`](docs/DISENO-MAU.md) — sistema de Mau.
- [`docs/DISENO-CIENCIA-QUIMERA.md`](docs/DISENO-CIENCIA-QUIMERA.md) — alquimia + roadmap general.
- [`docs/DISENO-SHU-APLICACIONES.md`](docs/DISENO-SHU-APLICACIONES.md), [`docs/DISENO-SHU-ORERUTI.md`](docs/DISENO-SHU-ORERUTI.md) — Shu.
- [`docs/PLAN-3D-GECKOLIB.md`](docs/PLAN-3D-GECKOLIB.md) — modelos y efectos 3D.
- [`docs/HATSU_DESIGN.md`](docs/HATSU_DESIGN.md), [`docs/HATSU_MECHANICS.md`](docs/HATSU_MECHANICS.md) — Hatsu.

## Dependencias

- **NeoForge** 21.1.x (Minecraft 1.21.1).
- **GeckoLib** 4.8.x (modelos/animaciones — obligatoria).
- **JEI** (opcional, visor de recetas).

## Atribuciones

El sistema de casteo de Hatsu (modos de casteo: instantáneo, carga, canalizado y tiempo de
conjuro) está **inspirado** de la arquitectura de
[Iron's Spells 'n Spellbooks](https://github.com/Iron431/Irons-Spells-n-Spellbooks)
(licencia **MIT**). La adaptación reimplementa la lógica sobre el sistema de Nen propio del mod
(`NenType`, `NenCapability`, `HunterRank`) con clases y nombres distintos; no se copia código ni
recursos del original.

Los ataques y efectos de la forma híbrida están basados en
[Roundabout](https://github.com/Hydraheads/RoundaboutMod), de Hydraheads y su equipo. Gracias.
