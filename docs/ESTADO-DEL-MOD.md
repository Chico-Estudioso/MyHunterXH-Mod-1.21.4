# Estado del mod — MyHunterXH (NeoForge 1.21.1)

Mapa maestro y **estado al día** de todos los subsistemas. Índice de los docs de diseño/seguimiento.
Leyenda: ✅ implementado · 🟡 parcial / en curso · 🎨 diseñado (sin cablear) · ⬜ por hacer.

> **Qué está en curso y qué falta por probar: [`SEGUIMIENTO.md`](SEGUIMIENTO.md).** Este documento explica qué hay y
> cómo funciona. Última revisión: 2026-12-24.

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

- **Técnicas de aura** ✅ (balance nuevo sin confirmar en juego): Ten, Zetsu, Ren, Gyo, En, Ko, Ryu, Ken
  (`nen/technique/*Handler`), por nivel según `SkillTree`. Las posturas entran y salen **solo** por `Stances`, que también dice
  cuánto pega y aguanta cada una. `SkillNews` avisa de las que se abren. Números: `BALANCE.md` §1–2.
- **In y Gyo** ✅ (`nen/in/`, sin confirmar en juego): `Unseen` dice quién ve lo escondido y quién no sabe de dónde viene; `InHandler` prepara y gasta el In; `Prick` es la punzada que avisa y el Gyo a tiempo.
  Lo usan Hisoka, Illumi, Pouf y tres enemigos corrientes. Cliente: `InSight`, `PrickOverlay` y `WatcherEyes`. Doc: `DISENO-IN-GYO.md`.
- **Choque de Hatsus** ✅ (`hatsu/clash/`, sin confirmar en juego): `Clashing` dice qué técnicas chocan y hasta dónde, `Clashes` cuándo, `Clash` lo lleva y `Rhythm` es el compás. Cada bando es un `Side`: persona,
  jefe o rival. Cliente: `client/clash/`. Doc: `DISENO-CHOQUE.md`.
- **Elementos** ✅ (`hatsu/element/`, sin confirmar en juego): `Elements` dice de qué está hecho cada Hatsu y qué pasa al tocar a alguien; `Reaction`, qué casa con qué; `ElementEvents`, de dónde más sale un
  elemento. Se ve en el loadout y en el Libro de Nen. Doc: `DISENO-ELEMENTOS.md`.
- **Jugar con amigos** ✅ (`party/`, sin confirmar en juego): `Parties` guarda los grupos con el mundo y reparte experiencia y encargos; `Duels` lleva los duelos. `Aim.friend` cuenta al grupo como de los tuyos.
  En la historia, `StoryEncounter` admite compañía. Cliente: `client/party/` y la pestaña *Jugadores* del Teléfono. Doc: `DISENO-GRUPO.md`.
- **Un mundo que se mueve** ✅ (`happening/`, sin confirmar en juego): `Happenings` dice cuándo y dónde pasa algo, y a quién le toca; cada suceso hereda de `Happening`, que lo saca al acercarse y lo recoge
  al irse. `Talk` es lo que se dice de alguien y a cuánto le venden. `FleeGoal` y `HeedGoal` son cómo reacciona la gente. Cliente: `client/happening/` y el GPS del Teléfono. Doc: `DISENO-MUNDO-VIVO.md`.
- **Sitios con guardia** ✅ (`squad/Grounds`, sin confirmar en juego): el puente, la fortaleza, el cuartel y el bosque de bestias. `Grounds` busca los que haya cerca y guarda de quién es cada uno y quién ha pagado; `Garrison` lleva a su gente y lo que piensa de cada cual; `Herd`, a las bestias. Comparte con los campamentos la pelea (`Band`) y el botín (`Stash`). `DISENO-LUGARES.md`.
- **Campamentos** ✅ (`squad/`, sin confirmar en juego): `Camps` dice en qué cuadros del mundo hay uno y guarda cuáles se han ganado; `Camp` lo monta, lleva a su gente (dar la voz, turnos, rendirse) y lo
  recoge; `Spoils` es el botín. Los planos, en `worldgen/site/CampPlans`. `SquadGoal` es estarse quieto y rodear. El aura de un grupo es `nen/system/GroupAuras` y la pinta `client/render/GroupAuraRenderer`. Doc: `DISENO-ESCUADRONES.md`.
- **Alguien de tu clan va contigo** ✅ (`company/Escort`, sin confirmar en juego): sigue, pelea, hace lo suyo según su tipo y aprende. Es la misma figura del pueblo (`ClanMemberEntity`), que mientras tanto deja de
  hacer caso a `Townsfolk`. La mochila la guarda `Clans`. Se pide y se despide en la ficha de `ClanScreen`. Doc: `DISENO-ACOMPANANTE.md`.
- **Interruptores y corazones** ✅ (sin confirmar en juego): `nen/QuickUse` dice si la Mau y el Shu están apagados y `shu/ShuTouch` qué se puede recubrir. `nen/system/HeartRow` reparte la vida en una fila de colores
  y `client/hud/HeartOverlay` la pinta. Doc: `DISENO-AJUSTES.md`.
- **Las llamadas** ✅ (sin confirmar en juego): todo lo que se dice en la historia pasa por `story/Speech`, que decide si te llaman o te hablan en persona y lo guarda en `SpeechLog`. Quién es cada voz, en `story/Speaker`. Lo
  enseña `client/speech/` y se vuelve a leer en la pestaña *Mensajes* del Teléfono. Doc: `DISENO-LLAMADAS.md`.
- **Progresión** ✅: `NenProgression` (nivel 1-100, curva √), `NenXp`, `HunterRank` (→ ★5 Élite), `SkillTree`.
  Cuánto da cada cosa y sus topes: `BALANCE.md` §14. A qué ritmo se juega: `common/config/Pace`.
- **Pruebas de estrella** ✅ (sin confirmar en juego): `nen/system/StarTrials` es el único sitio que dice qué pide cada estrella; `nen/StarState` guarda lo hecho en esta vida. Solo para personas.
  Pantalla: `StarTrialScreen`. Doc: `DISENO-RITMO.md`.
- **Enemigos corrientes** ✅ (sin confirmar en juego): `FoeGrowth` los pone a la altura del jugador al empezar la pelea (`FoeEvents`), mucho
  más despacio que él. Partida en `ModWorldNpcs`, reglas en la sección `foe_growth`, medidos por `FoeTests`. `BALANCE.md` §13.
- **Combate** ✅: `NenCombat` (multiplicadores por cobertura + **Colapso de Aura**), `NenRegeneration`.
- **Clanes/roles/tipos** ✅: `HunterClan`+`ClanPassives`, `HunterRole`+`RoleAttributes`, `NenType` (6+UNKNOWN, hexágono).
- **Atributos** ✅ (sin confirmar en juego): seis por jugador, de 0 a 100. Reglas en `nen/system/HunterAttributes`; mini
  bonificaciones con estado en `AttributeBonuses`. Los puntos ganados se calculan, no se suman. Config `attributes`.
- **Comparación** ✅ (sin confirmar en juego): `RivalSheets` saca el hexágono y el veredicto de los números de combate del
  rival. Lo usan la Tarjeta (`HunterCardScreen`) y Gyo (`GyoReadingOverlay`). Doc: `DISENO-ATRIBUTOS-FICHA.md`.
- **Túnica y Vestuario** ✅ (`robe/`, `client/robe/`; sin confirmar en juego): un traje de cuerpo entero por jugador, que se pinta dentro del juego
  (`RobeScreen`) y ven los demás. Pegatinas por hazañas (`Sticker`) y esconder la armadura sin quitarla (`RobeExtra`).
  La gente del clan también puede llevarla (`UniformLayer`). Doc: `DISENO-TUNICA.md`.
- **Otros** ✅: `NenMeditation`, `NenRenTest`, `NenAchievements` (11 logros), `HeavensArena`, `Sparring`, `OutlawBounty`.
- Sin TODOs abiertos. "Rework" en comentarios = fases ya integradas.

## 2. Hatsu ✅ (+ Creador ✅)

- **62 técnicas** (`techniques/`: Principiante 11, Avanzado 13, Maestro 12, Extra 26) + **19 umbrellas** (árboles por mentor).
- Modelo string-id: `HatsuRegistry`/`HatsuTechnique` (modos INSTANT/CHARGE/CHANNELED/CAST_TIME), maestría (`HatsuMastery`: no se pierde al morir, más alcance a nivel 3 y gratis de vez en cuando a nivel 5), cooldowns, `HatsuCasting`, upgrades (`umbrella/`).
- **Dos toques** (`TwoStep`): `bungee_pull`, `dowsing_chain`, `spore_cloud`. El jugador guarda la técnica preparada y a quién enganchó; `HatsuArmedPacket` avisa al HUD.
- **Iconos** (`client/ui/HatsuIcons`): `textures/gui/hatsu/<id>.png`, con `type_<tipo>.png` de reserva para los Hatsus creados.
- **Puntería y control**: `Aim` (a quién se apunta, quién es de los tuyos), `NenControl` (clavar, cortar el Nen) y `nen/system/MobMinds`
  (cegados, confundidos y dominados). `AuraCrystal` es el Cristal; `items/ConjuredCopy`, las copias que se deshacen.
- **`HatsuTests`** lanza las 62 en la CI y falla si alguna no hace lo que dice. Lo medido, en `HATSU_MECHANICS.md`.
- **Primitivas de efecto**: `NenProjectile` (GeoEntity 3D), `NenBeam`, `NenChain`, `NenZone`, `NenControl`, `NenImpact`, `NenDash`, `HatsuImpact`, `NenFlavor`.
- **Animaciones de carga** ✅ (sin confirmar en juego): `CastFocus` dice dónde junta la energía cada técnica (y cada Mau, con sus gestos rápidos) y
  `client/pose/` la anima. `CastPoses` guarda quién está en qué postura, `PlayerPoser` mueve el cuerpo (vía `PlayerModelMixin`),
  `FirstPersonCast` las manos y `EnergyRenderer` la energía. Clips en `assets/myhunterxh/player_animations/`; se retocan con
  `docs/blockbench/LEEME.md`.
- **Creador de Hatsus** ✅ (`hatsu/custom/`; pantalla nueva sin confirmar en juego): el jugador diseña su Hatsu (efectos, ajustes,
  contrapartes, balance por puntos, copiar y pegar códigos). `HatsuDial` tiene los límites de cada ajuste y `HatsuDraft` limpia
  todo lo que llega al servidor. La vista previa es `client/ui/HatsuStage`, con las posturas de carga del juego. Doc:
  `DISENO-CREADOR-HATSUS.md`. Crece con las Calamidades (`Teaching`, `Craft`), y cuánto pega sale de `HatsuBalance`. El voto del tercer acto, en
  `expedition/Vow`: hasta comer el fruto solo responden los Hatsus propios.

## 3. Shu (周) ✅

Aura sobre ítems (`shu/`): categorías espada/hacha/pala/azada/arco/tridente/maza/pesca + GraveDigger, maestría→emblemas→sellos permanentes, teleport. Selección en `ShuSelectScreen`. Docs: `DISENO-SHU-APLICACIONES.md`, `DISENO-SHU-ORERUTI.md`.

## 4. Mau (触) ✅ 1ª tanda

Técnicas de firma por tipo (Shift+clic derecho con la mano vacía): `MauRegistry`, `MauEffects`, `MauRarity`,
`MauUnlocks`, `MauSelectScreen` (desde el Loadout, «Mau »»).
- **26 Maus**: 6 base + 6 Quimera + 12 extra (2 por tipo) + 2 universales (`vacuum_step`, `aura_nova`).
- **Rareza** (común / rara / épica) con coste y recarga según rareza. Solo se equipan los de tu tipo.
- **Se consiguen** con Ciencia Quimera (los Quimera) y Gacha (los extra). Los 2 universales siguen con desbloqueo
  provisional (`EXAMPLE_MAUS`).
- **Falta**: probar y afinar números en juego. Doc: `DISENO-MAU.md`.

## 5. Entidades / Boss 🟡

- **Registradas**: `examiner`, `candidate`, `netero`, `nen_beast` (✅ modelo cuadrúpedo propio), `smoke_soldier`
  (✅ modelo propio), `nen_projectile` (✅ orbe/formas 3D) + **21 mentores** + NPCs de mundo. La mayoría de NPC
  usan el humanoide `nen_npc` con skin.
- **Boss** 🔀 (`boss/`): siete jefes con sus números en `Bosses` y el combate en `BossArena`. Cada uno es un **kit** de ataques
  (`boss/fight/<Nombre>Kit`): aviso en el suelo, golpe y abertura, con distancia preferida y fases. `BossBrain` decide y lleva el
  ritmo; no usa las metas de Minecraft. Los avisos viajan en `BossCuePacket` y los pinta `client/render/BossCueRenderer`.
  Las arenas salen de `ArenaPlan` y `ArenaGuard` las hace indestructibles (mixin en `Level.setBlock`). Perder no mata y devuelve la
  carta (`BossReturn`). La CI juega los catorce combates con `gametest/BossCheck`; números en `BALANCE.md` §6.
- **3D/criaturas** 🟡: 9 bestias diseñadas fuera del repo (E3 en el seguimiento); falta animación de patas. Ver
  `PLAN-3D-GECKOLIB.md`.

## 6. Ítems y bloques ✅

- **114 ítems** (`items/`): armas de Nen, **Manzana de Nen**, viales de aura, talismanes/reliquias, teléfono, cartas, etc.
- **Bloques** (`block/`): `AlchemyTableBlock` (Ciencia Quimera), `JennyVaultBlock` (banco), `MissionBoardBlock` + mena de Nen.

## 7. Ciencia Quimera 🔀

`quimera/`: recetas, carga de viales y `QuimeraGrant`, más `AlchemyTableBlock`/`AlchemyTableScreen`. **16 recetas** en tres pestañas: cinco esencias, cinco
preparados y seis vendas de ligamento. Lo que hace cada preparado y cada venda vive solo en `Preps`; lo que se lleva puesto se guarda en las recargas del jugador.
Las sedas y las estatuas, en `Essences`. Devolver un Aliento, en `expedition/Offering`. Doc: `DISENO-CIENCIA-QUIMERA.md`.

## 8. Gacha ✅

`gacha/`: gastas una Ficha y sale un premio de `GachaPrize`. El gordo es un Mau extra de tu tipo; el resto, Jenny,
fichas, viales, Manzana de Nen y cartas. Siempre da algo. Las fichas las sueltan los mentores y el arco del
Inframundo. Doc: `DISENO-GACHA.md`.

## 9. Contenido de mundo ✅/🟡

- **Los edificios del mundo** 🟡: diecisiete, rehechos, y cuatro sitios con guardia. **Sin confirmar en juego.** 6 de instructores, 9 más en el mundo normal (Sede, Puestos, Guaridas,
  Campamento militar, Yacimiento, Campo de entrenamiento, Casa de subastas) y 2 en Pórpora (campamento y mina). Detalle: `DISENO-ESTRUCTURAS.md`.
  - `worldgen/site/`: qué hay, cuánto ocupa y los planos. Sin clases de Minecraft.
  - `worldgen/SiteStructure` y `SitePiece`: los colocan, todos con el mismo código. `OldPiece` recuerda los que ya estaban en una partida de antes.
- **Greed Island** ✅: los 7 jefes en sus arenas. Su mundo es Pórpora.
- **Pórpora** 🟡: una isla fija de seis zonas, diez lugares, seis entrenamientos y mapa propio. **Sin confirmar en juego.**
  En el centro, el Palacio: se abre al vencer a Meruem. Detalle: `DISENO-PORPORA.md`.
  - `dimension/island/`: la forma de la isla, las zonas y los planos. Sin clases de Minecraft: se puede dibujar fuera del juego.
  - `worldgen/island/`: lo que convierte eso en terreno, biomas y edificios.
  - `island/`: reglas de juego (fronteras, vecinos, enemigos, mapa, historia) y `island/training/`, un archivo por entrenamiento.
- **Continente Oscuro** 🟡: lo que rodea la isla, en la misma dimensión. **Sin confirmar en juego.** Se visita con `/hxh continente <lugar>`.
  Diseño: `DISENO-CONTINENTE-OSCURO.md`.
  - `dimension/continent/`: `Realm` (distritos), `ContinentShape` (alturas, lava e islas flotantes), `ContinentSite` (todos los lugares), los planos y `ContinentPaint`
    (plantas). Sin clases de Minecraft.
  - `worldgen/continent/`: una estructura para todo lo construido y dos *features*, una para el suelo y otra para los bosques.
  - `ArenaProtection`: qué no se rompe.
- **La expedición** 🟡 (`expedition/`), el tercer acto. **Sin confirmar en juego.** Cifras: `BALANCE.md` §17. Se prueba con `/hxh expedicion <distrito> [guarida]`.
  - `ExpeditionState` (en la capability, se conserva al renacer): pulmones, Puertas, sellos, faros, Alientos y lo explorado. `Districts`: todas las reglas de orden.
  - `ExpeditionAccess`: hasta dónde se puede llegar y dónde se aparece. `Expedition`: presión, sellos, faros, cuadernos y viajes, cada medio segundo.
  - `ActThree`: lo que dicen Netero y el Primero, y el tercer renacer. `BreathEncounter`: las ocho guaridas. `GateDoors`: las Puertas.
  - `BreathSeed`, `BreathTree` y sus bloques: la semilla, el árbol y el fruto.
  - `dimension/continent/ContinentChart` y `Relief`: el mapa y su relieve, sin clases de Minecraft. La pantalla es `ContinentMapScreen`.
  - `ExpeditionCheck` lo juega entero en la CI; líneas `ALIENTO` y `EXPEDICION`.
- **Detrás de la Segunda Muralla** 🟡 (`expedition/`), el cuarto acto. **Sin confirmar en juego.** Diseño: `DISENO-SEGUNDA-MURALLA.md`; cifras: `BALANCE.md` §24. Se prueba con
  `/hxh expedicion <distrito> [guarida|puerta|fin]`.
  - `WallCall`: la Llamada. `Chant`: una serie de técnicas que se enseña y se devuelve; la usan las puertas y Nana. `WallDoors`: las hojas.
  - `Pressure`: la presión de los nueve distritos, con la costra de las Fraguas y el latido de la Tierra Viva. `Currents`: las subidas del Mar Colgante.
  - `ActFour`: Beyra, su pregunta (`Tally`), el nombre del Primero y el cuarto renacer. Un recuerdo es un `ContinentSite` y su texto `memory.myhunterxh.<id>`.
  - `WallCheck` lo juega entero en la CI; líneas `MURALLA` y `ALIENTO`.
- **La caza** 🟡 (`hunt/`), **sin confirmar en juego**. Diseño: `DISENO-CAZA-Y-PRESTIGIO.md`; cifras: `BALANCE.md` §15.
  - `PreyBook` lista las presas (una línea cada una) y `PartKind` qué se saca, con qué minijuego y qué lo estropea.
  - `Marks`: la marca de caza. Una presa corriente solo deja cuerpo si alguien la ha marcado, con el Gyo o, mientras no lo tenga, con el cuchillo. La dibuja `client/render/HuntMarks`.
  - `Wounds` apunta en la propia presa con qué se le va quitando la vida; al morir, `HuntEvents` deja un `CarcassEntity`.
  - `hunt/game/`: los cinco minijuegos, sin clases de Minecraft. El cliente graba el ratón (`Recording`) y `Harvest` los repite en el servidor.
  - `HuntState` (en la capability, se conserva al renacer): la mejor letra de cada parte, los estudios y los instintos puestos.
  - `hunt/alpha/`: las seis alfas (`AlphaKind` sus datos, `AlphaEntity` cómo pelean, `AlphaDen` cuándo salen).
  - `HuntForge` (recetas) y `HuntGear` (lo que da el equipo). Pantallas: `HarvestScreen`, `HuntBookScreen` y `ForgeScreen`.
- **Los minerales del renacer** 🟡 (`prestige/`), **sin confirmar en juego**. Cifras: `BALANCE.md` §16.
  - `PrestigeState` (en la capability, se conserva al renacer): lo ofrecido, los objetos, el zurrón, las balizas, las barras y lo que guarda el Sello.
  - `Offering`: qué le vale al Primero. Quien lo sienta en el Palacio y hace renacer es `story/palace/PalaceStory`.
  - `Mineral` y `MineralVeins`: cada mineral y dónde se siembra, alrededor de quien lo reconoce y una vez por trozo de mundo. `client/render/MineralVeil`
    dibuja piedra a los demás y `MineralOreBlock` les da piedra.
  - `PrestigeTool` (los diez objetos), `PrestigeGear` (lo que se les pide), `PrestigeEvents` (lo que hacen solos) y `Tracker` (el Ojo).
  - `Pouch`: contar y gastar piezas y minerales mirando también el zurrón. El temple está en `hunt/HuntForge`.
- **Examen de Cazador** ✅: `HunterExam`, `ExamPhase`, `ExamArena`, `PersonalityTest`, `QuestionBank`.
- **Teléfono** 🟡: `HunterPhone` + apps (Bestiary, GPS, misiones, contactos, historias Gon/Netero). Las visitas, en `phone/Visits`: llegan andando, avisan antes de irse y no
  vienen en mitad de una pelea. Rehecho en #309, **sin confirmar en juego**.
- **Instructores** 🟡 (`mentor/`): rehechos en #309, **sin confirmar en juego**. Diseño en `DISENO-INSTRUCTORES.md`.
  - `Teacher`: los dieciocho, con su rango, dónde viven, qué enseñan, su prueba y cuándo empiezan a enseñar.
  - `Learning`: lo que falta para aprender una técnica, se mire desde donde se mire. `Bonds`: el vínculo (0 a 100) y lo que da. `BondState`, lo que se guarda.
  - `lesson/`: siete lecciones (`Lesson` y una clase por cada una). Quien la da es un `Coach`: un instructor o alguien del clan.
- **Tu clan** 🟡 (`company/`): **sin confirmar en juego**. Diseño en `DISENO-CLAN.md`. Su estandarte es `Flag`: lo cuelga `Works.hang` donde dice cada plano, y se elige en `ClanFlagScreen`.
  - `Clans` guarda los del mundo (fichero `myhunterxh_clanes`) y cuenta los segundos; `Clan` es uno: gente, caja, Arca, edificios, encargos y libro.
  - `BuildingKind` y `Plans`: los once edificios y sus planos a tres niveles. `Plots` dice si caben y `Works` los levanta bloque a bloque y los vigila.
  - `Job`, `Goods`, `Dojo`, `Errand` y `Dispatch`: oficios, lo que producen, las clases y exámenes, y los encargos.
  - `Topic`, `Candidate` y `Recruiting`: qué pide cada persona, cómo se consigue y cómo entra. `Staff` reparte los oficios. `Advice` es la guía de la Sede.
  - `Roads`: los caminos entre edificios. La hoguera la enciende `Works`.
  - `Townsfolk` pone en el mundo a la gente (`ClanMemberEntity`, no se guarda) y decide qué hace cada uno según la hora. La cara la pinta `client/entity/MemberSkins`.
  - `Huntmaster`: Mauro, el maestro de bestias. No está en la lista de miembros: no cobra, no ocupa cama y no se le despide. Sus trucos son `hunt/Trick`; el rastro, `hunt/Trails`. Pantalla:
    `HuntmasterScreen`.
  - Lo que pide el cliente llega siempre por `ClanActions`. Pantallas: `ClanScreen`, `ClanNameScreen` y `PlotPlacer`, que enseña el edificio en su sitio.
- **Coliseo del Cielo** 🟡 (`coliseum/`): una sola torre en todo el mundo, **sin confirmar en juego**. `Coliseum` le busca sitio y la levanta poco a poco, también en mundos viejos;
  `ColiseumPlan` es su plano, `ColiseumTravel` el viaje rápido y qué arena está libre, `ColiseumCrowd` la gente. Los combates y lo que pagan siguen en `nen/system/HeavensArena`. Lo juega
  `ColiseumCheck` en la CI: líneas `COLISEO`.
- **El Sin Nombre** 🟡 (`nameless/`, `dimension/nameless/`): la dimensión de después del final, **sin confirmar en juego**. Diseño en `DISENO-SIN-NOMBRE.md`, cifras en `BALANCE.md` §20.
  - `NamelessShape` y `NamelessPaint` son la forma y lo que se construye, sin clases de Minecraft; comparten `Terrain` con el Continente. La semilla sale de la partida.
  - `NamelessState` es lo de cada jugador (ceniza, racha, anclas, marcas, títulos) y se conserva al renacer. `NamelessTrip` lleva entrar, salir y caer; `NamelessSyncPacket` se lo cuenta al cliente.
  - `Echoes` convierte a un enemigo con Nen en un eco: no se guarda con el mundo, no crece con `FoeGrowth` y no da botín ni experiencia.
  - `Rifts` decide la prueba de cada grieta; tres son un `RiftEncounter` (hereda de `StoryEncounter`) y la del recuerdo, un combate de jefe.
  - **La Fila** (`Row`) encadena combates de `BossArena` con un `BossTerms`: ahí se cambian la vida, el golpe, el ritmo, las cartas o la cura de un jefe sin tocar su kit.
  - Pantallas: `NamelessScreen` y `FavorScreen`. En el mundo: `NamelessOverlay` y `RiftBeams`.
- **Misiones/Tienda/Cartas/Historia** ✅/🟡: `mission/`, `shop/`, `card/`, `story/`.
- **Cartas** 🟡 (`card/`): 41, veinte de ellas **sin confirmar en juego**. `Cards` las lista, `CardEffects` dice qué hacen y `CardUse` decide si
  se gastan. Contra un jefe, dos por combate (`cards.per_boss_fight`). Cada carta se recarga según su rareza (`cards.recharge`); la recarga va
  en el mapa de las de Hatsu, con la clave `card_<id>`. `CardTests` las prueba todas en la CI.
- **Historia** 🟡: arco 1 (Examen) completo. Arco 2 (mafias) completo en 10 capítulos, **sin confirmar en
  juego**. Arco 3: mundo, entrada y cierre hechos, **sin confirmar en juego**. Arco 4 (Palacio y
  renacer) y tercer acto (arcos 6 a 8) completos, **sin confirmar en juego**. Guion: `GUION-HISTORIA.md`.
  - Piezas para cualquier arco (`story/`): `StoryEncounter` (un combate de historia; cada capítulo hereda de aquí),
    `StoryDialogue` (diálogos por chat), `StoryChoices` (preguntas con respuesta), `StoryPlaces` (lugares y GPS).
  - Arco 2 (`story/underworld/`): `UnderworldChapter` (orden y objetivos), `UnderworldStory` (el hilo, los premios y el
    final) y un `*Encounter` por combate. `Lap` dice qué vuelta es (primera, otra o la de la semilla) y `Retold`, lo que cambia en cada una.
  - Arco 4 (`story/palace/`): `PalaceStory` (del latido al despertar) y `PrimeroEncounter` (el combate que no se gana).
  - **Renacer** (`nen/innate/Rebirth`): parte de un jugador nuevo y le devuelve solo lo de `KEPT`. Guarda antes una copia en
    `<mundo>/myhunterxh_renacer/`.
  - **Habilidad nata** (`nen/innate/`): `Innate` tiene todas las reglas, `InnateBuild` la cuenta de puntos, `InnateState` lo que se
    guarda y `GearLimit` los objetos que piden rango. Las cifras, en `NenConfig`, sección `rebirth`. Las cuatro de #311 tienen su clase
    (`ScarletEyes`, `ThiefHand`, `LifeThread`, `AssassinBlood`), y lo que hacen solas está en `InnateEvents`.
  - **Lo que deja cada renacer** (`prestige/Keepsake`, `Keepsakes`): títulos, auras, posturas de reposo, estelas, la firma y el segundo uso de Shu
    (`ShuEffects.all`). Se pone en `MirrorScreen`. Los demás lo ven por `AuraLookPacket`; lo dibujan `RestPoses`, `Trails` y `HeraldText`.
  - **Forma híbrida** (`fusion/`): `Pair` lista las nueve parejas y sus casillas; cada `fusion/kit/*` es lo que hace una, y `Strikes`, lo que hacen todas. `Fusions` lleva quién está fundido,
    `Fusion` una en marcha (recargas, a quién apunta, cómo pega) y `FusionState` lo que se guarda. `Shot` es lo que vuela, `Ailment` los cuatro estados, `Clash` el choque de ráfagas,
    `Stillness` a quién se le ha parado el tiempo y `Hush` dónde no se puede lanzar nada. En el cliente, `client/fusion/` (barra, teclas, siluetas, pantalla) y `FusionScreen`. **Sin cuerpo y sin elegir al
    renacer** hasta que haya modelos: se prueba con `/hxh fusion`. La CI lo juega (`FusionTests`, `FusionCheck`): líneas `PAREJA` y `FUSION`.
  - **Ojo de Aura**: `nen/system/AuraEye`. Sus plazos van en las recargas de Hatsu, así que se guardan y sincronizan solos.

## 10. Cliente / UI / red ✅

- **33 pantallas** (`client/screen/`): HatsuCreator, HatsuTree, UmbrellaTree, HatsuLoadout, **MauSelect**, **ShuSelect**,
  Shop, Bank, MissionBoard, MafiaMission, AlchemyTable, CardBook, HunterCard, HunterComputer, HunterPhone,
  Exam/Quiz, Achievements, Training, NenGuide, NenReveal, RoleSelect, CharacterCreation, Gacha, StoryChoice, IslandMap, Zero, InnateCreator,
  Harvest, HuntBook, Forge, Fusion, StarTrial, Huntmaster, Coliseum.
  Todas se montan con las piezas de `NenScreen` (marco, casillas, pestañas, botones, barras). Las de lista y detalle heredan de
  `PickScreen`, y las de encargos, de `ContractScreen`. `HatsuTreeScreen` es el árbol antiguo: ya no se abre desde ningún sitio.
  Para poner un personaje en 3D en una pantalla: `client/ui/GuiActor`.
  Regla: `renderBackground` al principio y `super.render` al final; `NenScreen` ya no repinta el fondo ahí. Todo debe caber en
  **480×270**, que es lo que queda en 1080p con la escala automática. Los `Button` normales salen con el estilo del mod.
- **Comprobación con el juego abierto**: `client/dev/ClientCheck` (`./gradlew runClientCheck`, trabajo `cliente` de la CI) crea un
  mundo, pone cada postura, abre cada pantalla y deja las fotos en el registro. Una pantalla nueva se añade ahí. Son cinco partes que la CI hace a la vez
  (`-Pfotos=pantallas`, `mundo`, `edificios`, `guaridas` o `cierre`), y ninguna cuenta con lo que haya hecho otra. `edificios` busca cada edificio en un mundo normal y va a verlo. `cierre` llega al Continente y cierra la partida con el terreno a medias.
- **El `.jar` instalado**: `.github/probar-jar.sh` monta un servidor de NeoForge con solo el mod y GeckoLib, en un mundo normal, y comprueba que arranca, que salen las estructuras y que se cierra. Una estructura nueva se mira sola.
- **En red**: `.github/probar-conectados.sh` (trabajo `red` de la CI) mete a dos clientes en un servidor con el `.jar`: entran, se ven, se pegan, lanzan, pelean con un jefe, viajan, salen y vuelven. Lo que hacen está en
  `client/dev/ConnectedCheck`. Y en todas las pruebas del cliente, cada mensaje se escribe y se vuelve a leer (`network/Wire`): la línea `RED en` dice cuáles no han salido.
- **Con otros mods**: la CI repite `pantallas` y `guaridas` con los más usados de la 1.21.1 puestos (Sodium, Iris, Lithium…). Cuáles y en qué versión: `.github/mods-populares.txt`.
- **Renderers GeckoLib**: `NenNpcRenderer` (NPCs), `NenProjectileRenderer` (formas+tinte+escala), `SmokeSoldierRenderer`, `NenBeastRenderer`.
- **Auras/efectos 3D**: `NenAuraRenderer` (aura de llama), `client/pose/EnergyRenderer` (energía al cargar). Con **config `visuals_3d`** (opt-out purista).
- **Red**: 67 paquetes. **Config** (`NenConfig`): regen, ren, xp, meditación, ko, combate, impacto, hatsu, talismán, teléfono, clan, beast, nen_items, ore_reveal, **visuals_3d**, etc.
- **Balance nuevo en partidas viejas**: `BalanceUpdate` compara el archivo de configuración con los valores de fábrica con los que se escribió y
  sube los que nadie haya tocado. Cambiar un número en `NenConfig` basta: no hay que apuntarlo en ningún otro sitio.

---

## Pendientes / placeholders conocidos (por sistema)

- **Ciencia Quimera** — `AlchemyTableBlock` abre panel sin BlockEntity.
- **Habilidades natas** — 7 de las 8 del guion. Cuerpo de quimera espera a Blockbench.
- **Iconos** — ninguno en negro y rosa. Los provisionales, en `TEXTURAS-PENDIENTES.md`.
- **Sonidos** — 29 propios: aura, posturas, voz de cada tipo, forma híbrida, examen y Copa (`ModSounds`, `art_templates/sounds/generar.py`). Lo demás usa sonidos de Minecraft: Hatsus sueltos, jefes, Maus y distritos.
- **Criaturas 3D** — 9 bestias diseñadas fuera del repo (E3); falta animación de patas y variantes por tipo.
- **Enganche** — `PlayerNenEvents.java:106` desbloqueo de Maus/entrega de mesa por afinar.

## Docs de seguimiento (índice)

- `SEGUIMIENTO.md` — **empieza aquí**: qué está hecho, en curso y por probar.
- `PLAN-NUEVA-ERA.md` — todo el trabajo que viene, con códigos.
- `GUION-HISTORIA.md` — la historia completa.
- `DISENO-ATRIBUTOS-FICHA.md` — ficha, hexágono y comparación.
- `DISENO-CAZA-Y-PRESTIGIO.md` — la caza, los minerales de cada renacer y el Continente Oscuro. La caza y los minerales están hechos; el Continente tiene su propio documento.
- `DISENO-INSTRUCTORES.md` — instructores, vínculo, lecciones y teléfono. `DISENO-CLAN.md` — tu clan. `DISENO-SIN-NOMBRE.md` — la dimensión final y la Fila. `DISENO-RAZAS-Y-PRESTIGIO.md` — solo anotado.
- `ESTADO-DEL-MOD.md` — **este**: qué hay y cómo funciona.
- `DISENO-ARCO-INFRAMUNDO.md`, `DISENO-PORPORA.md`, `DISENO-GACHA.md` — sistemas recientes.
- `PLAN-3D-GECKOLIB.md` — modelos/efectos 3D + criaturas.
- `DISENO-MAU.md` — sistema de Mau.
- `DISENO-CIENCIA-QUIMERA.md` — alquimia + roadmap general.
- `DISENO-CREADOR-HATSUS.md` — Creador de Hatsus.
- `DISENO-TUNICA.md` — la túnica que pinta cada jugador y el Vestuario.
- `DISENO-RITMO.md` — cuánto dura cada tramo, las pruebas de estrella, Mauro y el Coliseo. `GUION-PRIMER-RENACER.md` — borrador de trama, fuera del juego.
- `COMPARATIVA-NAMHS.md` — nuestro mod frente a uno de los de anime que más crecen: qué tiene cada uno, horas por tramo y once propuestas sin decidir.
- `DISENO-FORMA-HIBRIDA.md` — fundirse con una bestia de Nen. Los ataques están hechos; el cuerpo espera a Blockbench.
- `DISENO-SHU-APLICACIONES.md`, `DISENO-SHU-ORERUTI.md` — Shu.
- `DISENO-AJUSTES.md` — apagar la Mau y el Shu, sus gestos, los corazones y el estandarte del clan.
- `DISENO-LLAMADAS.md` — la historia contada en 3D y por Teléfono.
- `HATSU_MECHANICS.md` — qué hace, cuánto cuesta y cuánto daña cada Hatsu, medido. `HATSU_DESIGN.md` — cómo deberían verse.
- `PENDIENTE-TESTEO-HATSUS.md` — lo que falta de su aspecto.
- `TEXTURAS-PENDIENTES.md`, `ART_CHECKLIST.md` — arte pendiente.

## Prioridad actual

La lleva [`SEGUIMIENTO.md`](SEGUIMIENTO.md), para no tener dos listas distintas.
