# Estado del mod — MyHunterXH (NeoForge 1.21.4)

Mapa maestro y **estado al día** de todos los subsistemas. Índice de los docs de diseño/seguimiento.
Leyenda: ✅ implementado · 🟡 parcial / en curso · 🎨 diseñado (sin cablear) · ⬜ por hacer.

> Se debe **actualizar periódicamente**. Última revisión: mapeo completo del código (mod_version 0.9.0).

## Estructura (paquetes, aprox.)

`nen`(47) · `network`(46) · `hatsu`(36) · `items`(26/114 ítems) · `events`(20) · `worldgen`(18) ·
`entity`(14) · `phone`(11) · `common`(10) · `commands`(9) · `shu`(8) · `boss`(6) · `dimension`(5) ·
`exam`(5) · `quimera`(4) · `particle`(4) · `block`(3) · `mission`(3) · `shop`(3) · `story`(3) ·
`card`(8) · `client`(54, con screen/hud/entity/render/particle/ui).

---

## 1. Nen — núcleo ✅

Capability `INenCapability`/`NenCapability` (Data Attachment NBT, autoritativa en servidor): tipo+afinidad,
aura, técnica activa, En/Gyo/Ko/Ren, colapso, XP/nivel/rango/rol/clan, talismán/reliquia/**Mau**, Shu,
Hatsus (aprendidos/equipados/cooldowns/custom), misiones, reputación, Jenny, logros, arena.

- **Técnicas de aura** ✅: Ten, Zetsu, Ren, Gyo, En, Ko, Ryu, Ken (`nen/technique/*Handler`), gated por `SkillTree`.
- **Progresión** ✅: `NenProgression` (nivel 1-100, curva √), `NenXp`, `HunterRank` (→ ★5 Élite), `SkillTree`.
- **Combate** ✅: `NenCombat` (multiplicadores por cobertura + **Colapso de Aura**), `NenRegeneration`.
- **Clanes/roles/tipos** ✅: `HunterClan`+`ClanPassives`, `HunterRole`+`RoleAttributes`, `NenType` (6+UNKNOWN, hexágono).
- **Otros** ✅: `NenMeditation`, `NenRenTest`, `NenAchievements` (11 logros), `HeavensArena`, `Sparring`, `OutlawBounty`.
- Sin TODOs abiertos. "Rework" en comentarios = fases ya integradas.

## 2. Hatsu ✅ (+ Creador ✅)

- **62 técnicas** (`techniques/`: Principiante 11, Avanzado 13, Maestro 12, Extra 26) + **19 umbrellas** (árboles por mentor).
- Modelo string-id: `HatsuRegistry`/`HatsuTechnique` (modos INSTANT/CHARGE/CHANNELED/CAST_TIME), maestría, cooldowns, `HatsuCasting`, upgrades (`umbrella/`).
- **Primitivas de efecto**: `NenProjectile` (GeoEntity 3D), `NenBeam`, `NenChain`, `NenZone`, `NenControl`, `NenImpact`, `NenDash`, `HatsuImpact`, `NenFlavor`.
- **Creador de Hatsus** ✅ (`hatsu/custom/`): el jugador diseña su Hatsu (efectos, parámetros, contrapartes, balance por puntos, export/import, vista previa 3D). Doc: `DISENO-CREADOR-HATSUS.md`.

## 3. Shu (周) ✅

Aura sobre ítems (`shu/`): categorías espada/hacha/pala/azada/arco/tridente/maza/pesca + GraveDigger, maestría→emblemas→sellos permanentes, teleport. Selección en `ShuSelectScreen`. Docs: `DISENO-SHU-APLICACIONES.md`, `DISENO-SHU-ORERUTI.md`.

## 4. Mau (触) 🟡  → siguiente foco

Técnicas de firma por tipo (Shift+clic derecho). `MauRegistry` (`BY_TYPE` + `BY_ID`, soporta varios/tipo),
`MauSelectScreen`, `SelectMauPacket`/`ActivateMauPacket`, `MauInput`, `MauUnlocks`/`unlockMau`. **1 Mau por tipo** hoy.
- **Falta**: más Maus por tipo (1ª tanda: Mau de Ciencia Quimera + 2 extra), rarezas simples, "solo de tu
  tipo", integrarlo en el **Árbol de Hatsus junto al Shu** con GUI para cambiar el equipado. Doc: `DISENO-MAU.md`.

## 5. Entidades / Boss 🟡

- **Registradas**: `examiner`, `candidate`, `netero`, `nen_beast` (✅ modelo cuadrúpedo propio), `smoke_soldier`
  (✅ modelo propio), `nen_projectile` (✅ orbe/formas 3D) + **21 mentores** + NPCs de mundo. La mayoría de NPC
  usan el humanoide `nen_npc` con skin.
- **Boss** ✅ (`boss/`): sistema de jefes (`Bosses`, `BossArena`, `BossFight`, `BossMode`, `BossEvents`).
- **3D/criaturas** 🟡: ver `PLAN-3D-GECKOLIB.md` (dragón/voladora/serpiente diseñadas sin cablear; falta animación de patas).

## 6. Ítems y bloques ✅

- **114 ítems** (`items/`): armas de Nen, **Manzana de Nen**, viales de aura, talismanes/reliquias, teléfono, cartas, etc.
- **Bloques** (`block/`): `AlchemyTableBlock` (Ciencia Quimera), `JennyVaultBlock` (banco), `MissionBoardBlock` + mena de Nen.

## 7. Ciencia Quimera 🟡 (más hecho de lo que decía el roadmap)

`quimera/`: `AlchemyRecipe`/`AlchemyRecipes` (recetas data-driven), `AuraVialCharging` (carga de viales),
`QuimeraGrant` (otorgar) + `AlchemyTableBlock`/`AlchemyTableScreen`. Base montada; falta completar contenido
y conectar con el **Mau base por tipo** y el **Gacha**. Doc: `DISENO-CIENCIA-QUIMERA.md`.

## 8. Gacha ⬜ (por construir)

No existe aún. Es la fuente de los **Maus extra** (y encaja con ingredientes raros). Bloquea la obtención de Maus.
Falta `DISENO-GACHA.md` (a plantear con el usuario: moneda, tiradas, rarezas, si da de cualquier tipo o solo del tuyo).

## 9. Contenido de mundo ✅/🟡

- **Worldgen** ✅: 9 estructuras (Association HQ, Exam Post, Hunter Post, Mafia Lair + Reinforced, Mentor, Military Camp, Nen Deposit, Training Ground).
- **Dimensiones** 🟡: `GreedIsland` + `Porpora` (`dimension/`).
- **Examen de Cazador** ✅: `HunterExam`, `ExamPhase`, `ExamArena`, `PersonalityTest`, `QuestionBank`.
- **Teléfono** ✅: `HunterPhone` + apps (Bestiary, GPS, misiones, contactos, duelos, historias Gon/Netero, roster de mentores).
- **Misiones/Tienda/Cartas/Historia** ✅/🟡: `mission/`, `shop/`, `card/` (libro de cartas de Greed Island), `story/`.

## 10. Cliente / UI / red ✅

- **22 pantallas** (`client/screen/`): HatsuCreator, HatsuTree, UmbrellaTree, HatsuLoadout, **MauSelect**, **ShuSelect**,
  Shop, Bank, MissionBoard, MafiaMission, AlchemyTable, CardBook, HunterCard, HunterComputer, HunterPhone,
  Exam/Quiz, Achievements, Training, NenGuide, NenReveal, RoleSelect, CharacterCreation.
- **Renderers GeckoLib**: `NenNpcRenderer` (NPCs), `NenProjectileRenderer` (formas+tinte+escala), `SmokeSoldierRenderer`, `NenBeastRenderer`.
- **Auras/efectos 3D**: `NenAuraRenderer` (aura de llama), `NenChargeOrbRenderer` (orbe de carga). Con **config `visuals_3d`** (opt-out purista).
- **Red**: 46 paquetes. **Config** (`NenConfig`): regen, ren, xp, meditación, ko, combate, impacto, hatsu, talismán, teléfono, clan, beast, nen_items, ore_reveal, **visuals_3d**, etc.

---

## Docs de seguimiento (índice)

- `ESTADO-DEL-MOD.md` — **este**: mapa maestro.
- `PLAN-3D-GECKOLIB.md` — modelos/efectos 3D + criaturas.
- `DISENO-MAU.md` — sistema de Mau (siguiente foco).
- `DISENO-CIENCIA-QUIMERA.md` — alquimia + roadmap general.
- `DISENO-CREADOR-HATSUS.md` — Creador de Hatsus.
- `DISENO-SHU-APLICACIONES.md`, `DISENO-SHU-ORERUTI.md` — Shu.
- `HATSU_DESIGN.md`, `HATSU_MECHANICS.md` — diseño/mecánica de Hatsu.
- `PENDIENTE-TESTEO-HATSUS.md` — Hatsus por probar en juego.
- `TEXTURAS-PENDIENTES.md`, `ART_CHECKLIST.md` — arte pendiente.

## Prioridad actual (roadmap resumido)

1. **Mau** (siguiente): 1ª tanda = Mau de Ciencia Quimera + 2 extra · rarezas simples · solo del propio tipo ·
   integrar en el Árbol de Hatsus junto al Shu con GUI de equipado. (`DISENO-MAU.md`)
2. **Gacha** (dependencia de los Maus extra) — a plantear/diseñar.
3. **Ciencia Quimera** — completar y conectar al Mau base.
4. **3D/criaturas** — continuar cableado (sesión dedicada).
