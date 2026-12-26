# AGENTS.md — MyHunterXH

Guía mínima para que cualquier agente entienda el proyecto al instante.

## Cómo se trabaja aquí (obligatorio)

1. **Empieza por [`docs/SEGUIMIENTO.md`](docs/SEGUIMIENTO.md)**: qué está hecho, qué sigue y qué espera al autor.
   Las decisiones pendientes están todas en [`docs/DECISIONES.md`](docs/DECISIONES.md): una nueva se apunta ahí, y una contestada se quita.
2. **Cada PR actualiza el seguimiento**: estado del código (F1, A1…), número de PR y entrada en el diario. También
   `CHANGELOG.md`, y `docs/ESTADO-DEL-MOD.md` si cambia un subsistema. Un PR sin seguimiento no está terminado.
3. **CI verde = compila y el servidor arranca.** No es "funciona". Lo no jugado se marca 🔀 y solo el autor lo pasa a ✅. No se escriben
   cifras de balance sin seguir el código hasta el final (ver el error de `BALANCE.md` §9).
4. **Los commits van a nombre del autor del mod**, Mauro Serrano Hevia, con su correo privado de GitHub:
   ```
   git config author.name  "Mauro Serrano Hevia"
   git config author.email "144903323+Chico-Estudioso@users.noreply.github.com"
   ```
   Nunca usar su correo personal en commits, código ni documentos.
5. **La historia manda desde [`docs/GUION-HISTORIA.md`](docs/GUION-HISTORIA.md)** y el trabajo desde
   [`docs/PLAN-NUEVA-ERA.md`](docs/PLAN-NUEVA-ERA.md). Es una historia propia, no la del canon.
6. **Primero se prepara, luego se construye.** Los modelos 3D y las pantallas se enseñan en imagen antes de cablear.
7. **Los pull requests van sin pie de Claude** (`.claude/settings.json`). No añadirlo a mano.
8. **Técnicas de dos toques**: el estado vive en `hatsu/TwoStep`. No deducirlo nunca de efectos en el objetivo.
9. **Nada de clases de cliente fuera de `client/`** (ni `Minecraft` ni `net.minecraft.client.*`): rompe el servidor
   dedicado aunque en un jugador vaya bien. Desde un objeto o paquete se llama a un método de `client/`.
10. **Icono por técnica**: cada `HatsuTechnique` nueva necesita `textures/gui/hatsu/<id>.png` o la CI falla.
11. **Atributos del Cazador**: todas sus reglas viven en `nen/system/HunterAttributes`. Los rivales no tienen números a
    mano: su hexágono sale de `RivalSheets`. Un enemigo nuevo se añade a `phone/Bestiary` para poder compararse con él.
12. **Historia**: un combate de capítulo hereda de `story/StoryEncounter`, que crea, vigila y recoge a sus enemigos. Lo que
    se gana se guarda **antes** de hablar. Para probar un capítulo: `/hxh capitulo <n>`.

13. **Isla de Pórpora**: su forma y sus planos viven en `dimension/island/`, sin clases de Minecraft. Se cambian ahí, no en el
    generador. Los habitantes de una estructura se colocan con `worldgen/StructureNpcs`, nunca con `addFreshEntity` directo.

14. **Posturas de aura**: se entra y se sale solo por `nen/technique/Stances`. No llamar a `setActiveTechnique` desde otro sitio:
    deja el Ren contando o la velocidad del Zetsu puesta.
15. **Postura al cargar**: cada `HatsuTechnique` nueva se añade a `hatsu/CastFocus` o la CI falla.
16. **Pantallas**: `renderBackground` al principio, `super.render` al final, y todo dentro de 480×270. Una pantalla nueva se añade
    a `client/dev/ClientCheck`, que la fotografía en la CI (trabajo `cliente`, en cinco partes a la vez). Mirar la foto antes de darla por buena.
    Lo que cambie el estado del dibujo (ver a través de la roca) lleva su propio búfer: Iris y otros pintan el compartido más tarde (`NenOreRevealHandler`).
17. **Bloques de quita y pon** (salas, arenas): con `story/BlockKeeper`, que devuelve también lo que guardaran los cofres.
18. **Qué toca ahora**: `story/StoryGuide` es la única fuente. Un arco nuevo añade ahí sus pasos.

19. **Renacer**: un campo nuevo del jugador se pierde al renacer salvo que se apunte en `nen/innate/Rebirth.KEPT`. Las reglas de las
    habilidades natas viven solo en `nen/innate/Innate`; quien lanza una técnica pregunta `boost` antes y avisa con `afterCast`.
20. **Creador de Hatsus**: un ajuste nuevo es una línea en `hatsu/custom/HatsuDial` y otra en `AdvantageDim`. Lo que llega del
    cliente pasa siempre por `HatsuDraft`. Una contraparte dice en `Counterpart.appliesTo` a qué técnicas les quita algo. Lo que enseña cada Calamidad es una
    entrada en `Teaching`; lo que sabe cada cual, `Craft`. Cuánto pega lo dice solo `HatsuBalance.power`: mirar las líneas `CREADOR` de la CI antes de tocarlo.

21. **Jefes**: un ataque nuevo es un `move(...)` en su kit de `boss/fight/`, siempre con aviso (`mark` o `cue`) y su nombre en
    `boss.myhunterxh.move.<id>`. Los jefes no llevan metas de Minecraft. Los bloques de una arena no se rompen (`ArenaGuard`):
    se construyen solo desde `ArenaPlan`. `BossCheck` juega los catorce combates en la CI: mirar sus líneas `JEFE` antes de
    tocar un número.
22. **Piezas de pantalla**: una pantalla se monta con `NenScreen` (`frame`, `cell`, `tabs`, `Act`, `stage`, `bar`, `lines`). Lista y
    detalle: heredar de `PickScreen`. Encargos: de `ContractScreen`. No dibujar marcos ni botones a mano, y los textos van en
    `lang` en los dos idiomas. El contenido empieza en `HEAD`, y un PNJ se dibuja con `NenUI.entityModel` o `GuiActor`, nunca con
    `InventoryScreen`: saldría con la postura de otro.
23. **Cartas**: una carta nueva es una línea en `card/Cards`, su efecto en `CardEffects`, el emblema
    `textures/item/card_emblem_<id>.png`, su modelo y sus textos. `CardTests` falla si le falta algo. Si no serviría de nada, no se gasta.
24. **Enemigos corrientes**: sus números en `ModWorldNpcs` son los que tienen a su nivel de salida; lo que crecen lo dice solo `FoeGrowth`. Al
    tocar uno, mirar sus líneas `ENEMIGO` en la CI: los del principio caen de un golpe a nivel 100 y los fuertes no.
25. **Cambiar un número de `NenConfig`** basta: `BalanceUpdate` lo lleva a las partidas que ya existen si nadie lo había tocado.
26. **Puntería y control de los Hatsus**: a quién se apunta y quién es de los tuyos lo dice solo `hatsu/Aim`. Clavar y cortar el Nen,
    `NenControl`; cegar, confundir y dominar, `nen/system/MobMinds` (en Minecraft esos efectos no le hacen nada a un enemigo). El daño
    que llega después de lanzar va dentro de `asHatsu`, y si no se puede usar, `return fail(p, "motivo")`. Cada técnica nueva se añade a
    `HatsuTests.TRIALS`: mirar su línea `HATSU` en la CI.
27. **Caza**: una presa nueva es una línea en `hunt/PreyBook`; una parte nueva, en `PartKind` (minijuego y qué la estropea) con su objeto, dibujo y textos. Un
    Hatsu que corte, pinche, golpee o queme se apunta en `Wounds.TECHNIQUES`; si no, cuenta como aura. Los minijuegos de `hunt/game/` van sin clases de
    Minecraft y sin azar fuera de su semilla: el servidor los repite para poner la nota. Las alfas se calibran con sus líneas `ALFA` de la CI.
    **Una presa corriente solo deja cuerpo si está marcada**: quién marca, qué hace falta marcar y lo que se gasta el cuchillo lo dice solo `hunt/Marks`. No es un efecto
    de Minecraft y solo la ve quien la puso.
28. **Minerales y Equipo del Cazador**: un objeto nuevo es una línea en `prestige/PrestigeTool` y sus textos; lo que se le pide va en `PrestigeGear.act`, y lo que
    hace solo, en `PrestigeEvents`. Quien cuente o gaste piezas o minerales lo hace con `Pouch`, que mira también el zurrón. Son comodidad, no fuerza: la
    fuerza va en el temple. Para probar: `/hxh prestigio <n> equipo`.
29. **Continente Oscuro**: todo sale de `dimension/continent/`, sin clases de Minecraft. Un lugar es una línea en `ContinentSite` y su plano; un resto suelto, un
    método de `Landmark`. Los planos se dibujan con `Brush`, que recorta por chunk: nada de recorrer la figura entera a mano. La altura para asentar algo es
    `ContinentShape.surface`, no `height`. Un bloque nuevo va en `ContinentBlocks`. **Ninguna entidad sin modelo de Blockbench.** Para verlo: `/hxh continente <lugar>`.
30. **Tercer acto**: el orden de los distritos y qué pide cada uno viven solo en `expedition/Districts`; lo que lleva hecho el jugador, en `ExpeditionState`.
    Lo que dicen Netero y el Primero, en `ActThree`. Un ataque de guarida es un `mark` o un `ask` en `BreathEncounter`, siempre con aviso, y quitando una parte de la
    vida máxima. `ExpeditionCheck` lo juega en la CI: mirar sus líneas `ALIENTO` antes de tocar un número. Todo aviso se tiene que poder esquivar: si quien reacciona a tiempo
    recibe más de dos golpes, la CI falla. Un texto nuevo de las mafias en otra vuelta va en `Retold`.

31. **Instructores**: quiénes son, cuándo enseñan y dónde viven, solo en `mentor/Teacher`; lo que falta para aprender, en `mentor/Learning`; el vínculo, en
    `mentor/Bonds`. Una visita la lleva `phone/Visits`: nadie aparece de golpe ni en mitad de una pelea. Una lección nueva es un `LessonKind` y una clase que
    hereda de `Lesson`; quien la da es un `Coach`, así que vale igual para un instructor y para alguien del clan. Mirar sus líneas `LECCION` en la CI.
32. **Tu clan** (`company/`): en el código es *company* porque `HunterClan` es el **linaje** del personaje; en pantalla, uno es *tu clan* y el otro *tu linaje*. Su
    estado vive en el mundo (`Clans`), no en el jugador, y cuenta por segundos con quien lo fundó conectado. Un edificio es una entrada en `BuildingKind` y un
    plano en `Plans`; un oficio, en `Job`; un encargo, en `Errand`; y sus textos. **No da fuerza a quien juega**, solo cosas que ya se consiguen jugando, más
    despacio. **Nada puede dejarlo parado**: los oficios los reparte `Staff`, lo que pide un candidato y cómo se consigue es de `Topic`, y el consejo de la Sede sale solo de `Advice`. Algo nuevo que
    haya que hacer añade ahí su consejo; `ClanTests.adviceIsEnough` juega sesenta días pulsando solo ese botón. `ClanTests.economy` juega sesenta días: mirar sus líneas `CLAN` antes de tocar un número. Para probar: `/hxh clan pueblo 2`.
33. **El Sin Nombre** (`nameless/`): un eco se hace con `Echoes.make` y no da experiencia ni botín, solo ceniza (`Ashes`). **Nada de lo que se compra o se gana ahí pega más fuerte.** Un favor
    es una entrada en `Favor` y una carga, en `Burden`; lo que hacen, en `Row`. Un combate de jefe con otras reglas es un `BossTerms`, nunca un kit aparte. Un color de aura va en `Tint` y se
    pinta con `cap.auraColor()`, no con el color del tipo. `EcoCheck` lo juega en la CI: mirar sus líneas `ECO`. Para probar: `/hxh sinnombre <hondura>`.
34. **Lo que deja cada renacer**: una entrada en `prestige/Keepsake` y sus textos; se pone en `MirrorScreen`. **Nada de eso pega más fuerte.** Lo que
    lleva alguien empuñado se pregunta con `ShuEffects.has`, no con `active`: desde el cuarto renacer una herramienta lleva dos usos.
35. **Ciencia Quimera**: un preparado nuevo es una entrada en `quimera/Prep`, su efecto en `Preps`, su receta en `AlchemyRecipes`, su dibujo y sus textos. **El dinero compra tiempo, no
    golpes más fuertes.** Lo que venda un mercader tiene que servir para algo y decirlo en su descripción (`ShopScreen.unexplained` lo mira en la CI). Las descripciones
    largas se añaden con `items/Lore.add`, que las parte en líneas.

36. **Túnica** (`robe/`): una pegatina nueva es una línea **al final** de `Sticker`, doce píxeles más en `textures/gui/robe_stickers.png` y sus textos; un motivo, una entrada en
    `RobeMotif`. Lo que se pinta llega siempre por `RobeDesign.load` y `RobeState.setDesign`, que quitan lo que no vale. **No da estadísticas.** Algo nuevo que se vea puesto en el
    jugador se añade a `RobeExtra`, para poder esconderlo. A la gente del clan se la pone `UniformLayer`. Si se toca el dibujo del jugador o el de la gente del clan, mirar las fotos `tunica-*` y `clan-tunica` de la CI. Para probar: `/hxh tunica`.

37. **Cuarto acto**: el orden y lo que falta siguen en `expedition/Districts`; lo que dice Beyra y el cuarto renacer, en `ActFour`. Una manera nueva de aguantar un distrito es un
    `Answer` y su rama en `Pressure`. Lo que haya que repetir de memoria se hace con `Chant`. Un recuerdo es una línea en `ContinentSite` y su texto `memory.myhunterxh.<id>` en los dos idiomas. `WallCheck` lo juega
    en la CI: mirar sus líneas `MURALLA` y `ALIENTO`. Para probar: `/hxh expedicion <distrito> [guarida|puerta|fin]`.

38. **Forma híbrida** (`fusion/`): una pareja es una entrada en `Pair` y su clase en `fusion/kit/`; lo que es de todas, en `Strikes`. Se pega con `Fusion.hurt`, en los mismos puntos que los Hatsus, y lo que dura algo se
    lanza con `run`, `repeat` o `after`: así se recoge solo al separarse. Lo que pare, mueva o desarme a alguien pasa por `Fusion.lasting`, que a un jefe le deja un tercio. **Una fusión da más maneras de pelear, no más daño**: mirar
    las líneas `PAREJA` y `FUSION` de la CI antes de tocar un número. Un ataque nuevo necesita icono en `textures/gui/fusion/` (salen de `art_templates/fusion_icons/generar.py`), textos y su prueba en `FusionTests`. No se ofrece al renacer
    hasta que la bestia tenga modelo. Para probar: `/hxh fusion <pareja> [armonía]` y la J.

39. **Sonidos**: uno nuevo es una línea en `ModSounds`, su función en `art_templates/sounds/generar.py` (que escribe el `.ogg`), su entrada en `sounds.json` y su subtítulo en los dos idiomas; `SoundTests`
    falla si falta algo. En mono y hechos desde cero: nada de audio de otros. Se tocan con `ModSounds.play`; la voz de un tipo al lanzar, con `CastAnim.voice`.

40. **Ritmo** (`docs/DISENO-RITMO.md`): qué pide cada estrella vive solo en `nen/system/StarTrials`; lo hecho en esta vida, en `nen/StarState`. La experiencia nunca espera, solo la estrella, y **nada puede
    quedar cerrado**: lo que se pida tiene que poder hacerse siempre (`StarTests.nothingLocksItself`). Las pruebas son para personas con `enrolled`: ni enemigos ni jugadores de prueba. Un truco de Mauro es una entrada
    en `hunt/Trick` y sus textos; no pega más fuerte. **El Coliseo es uno**: su plano, en `ColiseumPlan`; quién pelea dónde, en `ColiseumTravel`. Mirar sus líneas `COLISEO`. Lo que da
    experiencia o piden las pruebas pasa por `Pace`. Para probar: `/hxh estrella <n>` y `/hxh coliseo [piso]`.
41. **Documentos con imágenes**: un documento de diseño enseña lo que cuenta con `![qué se ve](img/x.png)`. Las fotos salen de la CI (`CLIENTE_JPG`), juntas en una lámina de menos de 1 MB en `docs/img/`.
    Se cambian cuando cambia lo que enseñan. Decir si es foto del juego, dibujo o boceto.
42. **De dónde sale cada objeto**: lo cuenta `items/Origins` en el buscador del Libro. Lo que se fabrica, se destila, se forja o se vende sale solo; lo demás pide su texto `origin.myhunterxh.<id>` en los dos idiomas, y
    lo que se hace en la mesa de trabajo, su línea en `CRAFTED`. `ComfortTests` falla si falta. Lo de más adelante se esconde en `isKnown`.
43. **Minecraft 1.21.1** (desde la 0.7.0): casi todos los ejemplos de internet son de versiones más nuevas y no valen. Se dibuja con la entidad delante, sin *render states*. Un objeto no tiene
    `assets/myhunterxh/items/`: su modelo es `models/item/<id>.json` y su color, `RegisterColorHandlersEvent`. Las recetas llevan `{"item": …}` o `{"tag": …}`. Una imagen de pantalla, con `NenUI.image`;
    los píxeles, con `client/render/Pixels`; el polvo de color, con `hatsu/Dust`. Lo que un jugador lleva y no se enseña, en `client/robe/Veil`. Los bloques y criaturas de la 1.21.2 en adelante (roble pálido, crepitante, resina) no existen. En las pruebas, el suelo de la sala es la altura 1: a quien se coloque ahí, en la 2. **Llevar a alguien lejos se hace con `dimension/Landing.to`**,
    nunca con `teleportTo` directo: esta versión no espera al terreno y quien llega antes se cae del mundo. En la pantalla de quien viaja, quien espera es `client/GroundWait`; sus líneas `VIAJE` salen en la CI. El nivel del mar se le pregunta al generador: `level.getSeaLevel()`
    dice siempre 63, también en un mundo plano.
44. **In y Gyo** (`nen/in/`, `docs/DISENO-IN-GYO.md`): lo que alguien hace escondido va dentro de `Unseen.by` o `Unseen.during`, y de ahí sale todo: quién ve sus partículas, quién sabe de dónde viene y
    cómo se cubre un jefe. Un ataque escondido de un jefe es un `veil(...)` con lo que devuelve `prick()`, y lleva siempre `.when(BossBrain::canVeil)`: **a quien no puede destaparlo no se le esconde nada**. Lo que ya ha visto lo sigue viendo (`Prick.SEEN`). Un Hatsu nuevo que no
    toque a nadie se apunta en `InHandler.PLAIN`. Algo que pida mantener el Gyo tiene que contar con que se apaga solo (`Districts.Answer.rests`).
45. **Mensajes entre el juego y el servidor**: se registran con el `Wire` de `NenPacketHandler`, que en la CI los escribe y los vuelve a leer. En una partida de un jugador Minecraft no lo hace, así que un mensaje mal escrito
    solo falla en un servidor. `WireTests` inventa datos para los campos de cada uno y mira que llegue igual: el `record` se llama como su id más `Packet`. Lo que solo pasa entre dos personas se prueba en `client/dev/ConnectedCheck` (trabajo `red` de la CI, `.github/probar-conectados.sh`): lo lleva `conectado` con órdenes de operador, y `compania` solo está.
46. **Choque de Hatsus** (`hatsu/clash/`, `docs/DISENO-CHOQUE.md`): una técnica nueva que se cargue o se conjure se apunta en `Clashing`, con hasta dónde choca o entre las que nunca; si no, `ClashTests` falla. Un ataque de jefe que choque lleva `.clash(lo que quita)`, o `.clashOn(…)` si
    vale también mientras dura. Quien esté en un choque no hace nada más: lo pregunta `Clashes.holds`. Los siete jefes los juega `ClashCheck`: mirar sus líneas `CHOQUE`. Para probar: `/hxh choque` en mitad de un combate de jefe.
47. **Elementos** (`hatsu/element/`, `docs/DISENO-ELEMENTOS.md`): un Hatsu nuevo que moje, queme, hiele, envenene, sople, electrocute o golpee se apunta en `Elements`, y tiene que dejar de verdad lo que dice (`HatsuTests` lo mira). El elemento lo pone el daño que va dentro de
    `asHatsu`; quien no hace daño llama a `Elements.touch`. Una combinación es una entrada en `Reaction`, su rama en `strike`, sus números en `elements` y sus textos. **Acompaña, no sustituye:** mirar las líneas `COMBO`. Para probar: `/hxh elemento <cuál>` mirando a alguien.
48. **Jugar con amigos** (`party/`, `docs/DISENO-GRUPO.md`): quién va con quién lo dice solo `Parties`, y si dos personas pueden hacerse daño, `Parties.canFight`. **Ir en grupo no pega más fuerte.** Lo que dé experiencia por vencer a alguien llama a `Parties.share`. En un combate de historia, lo que
    pase a quien juega se le hace a `everyone(p)`; si es cosa de una sola persona, `takesCompany()` devuelve false. Quien acompaña solo avanza si `shares` lo dice. Lo que se ve entre dos se prueba en `ConnectedCheck`.
49. **Un mundo que se mueve** (`happening/`, `docs/DISENO-MUNDO-VIVO.md`): un suceso nuevo es una entrada en `HappeningKind`, su clase (hereda de `Happening`), su línea en `Happenings.make` y sus textos. Lo que ponga en el mundo sale de `place`, que lo marca y lo recoge; los bloques, con
    `BlockKeeper.fade`. **Ignorarlo no cuesta nada.** Lo que se dice de alguien, `Happenings.say`; lo que cuesta algo en una tienda, solo `ShopCatalog.price`: comprar para vender no puede dar dinero (`HappeningTests` lo mira). Quien no pelea es `WorldNpcEntity.isCivilian`. Mirar las líneas `SUCESO`. Para probar: `/hxh suceso <cuál>` y `/hxh rumor bien|mal|nada`.
50. **Alguien de tu clan va contigo** (`company/Escort`, `docs/DISENO-ACOMPANANTE.md`): lo que hace en el mundo está ahí y solo ahí; quién es, en `Member`, con `away == Member.ESCORT`. **No remata, no pega más del 25 % y no muere.** Donde pelear sea cosa de quien juega,
    se aparta: un sitio nuevo así se añade a `stepsAside`. La mochila es de quien fundó el clan (`Clans.pack`). Mirar las líneas `ESCOLTA`. Para probar: `/hxh clan contigo <tipo>`.
51. **Gestos rápidos, corazones y estandarte** (`docs/DISENO-AJUSTES.md`): algo que salte agachado y con clic derecho se pregunta antes a `nen/QuickUse`, que es donde se apaga, y no se come el clic si no hace nada. Una Mau nueva se apunta en
    `CastFocus.BY_MAU`; un gesto nuevo, en `CastFocus`, en `art_templates/player_animations/generar.py` y en la foto `quick` de `ClientCheck`. Un gesto nunca frena un golpe. Cómo se pinta la vida lo dice solo `HeartRow`. El estandarte del clan es
    `company/Flag` y lo cuelga `Works.hang`: un edificio nuevo dice en su plano de dónde, con `flag(x, y, z, cara)`, o `AdjustTests` falla.
52. **Quién habla y cómo** (`docs/DISENO-LLAMADAS.md`): una frase de la historia se dice con `story/Speech.tell` o, si son varias, con `StoryDialogue.play`; nunca con `sendSystemMessage`. La línea empieza por su nombre, `§6[Netero] §f…`, y quien no
    esté en `story/Speaker` hace fallar a `SpeechTests`. Sin nombre es una acotación. Si después de hablar se abre una pantalla, va en el `after` de `play`: con una abierta, lo dicho espera. Los gritos de un jefe en combate siguen en el chat.
53. **Edificios del mundo** (`docs/DISENO-ESTRUCTURAS.md`): uno nuevo es una línea en `worldgen/site/Site`, su plano en `*Plans` (la puerta hacia −z, el suelo en `y = 0` y con `Kit` para lo que se repite) y su JSON con `"type": "myhunterxh:site"`. `SiteTests` recorre el plano a pie y
    falla si alguien no cabe o no se llega. Donde pase un capítulo, la sala se apunta en `hall`: de ahí la saca `StoryPlaces`. Lo que se gira, siempre con `SitePiece.at`. Mirar las fotos `edificio-*` de la CI. Las texturas de los bloques salen de `art_templates/world_blocks/generar.py`.
54. **Campamentos** (`squad/`, `docs/DISENO-ESCUADRONES.md`): un tamaño es una entrada en `SquadKind` y su plano en `CampPlans`, donde cada cosa va suelta: antes de dibujarla se dice con `Ground` en qué suelo se apoya. Quién pega y quién espera lo dice solo `Band.waits`. **A más gente,
    pelea más larga, no más golpes a la vez.** Lo que guarde un cofre ganado peleando sale de `Spoils`, con su `Spoil`. Lo peligroso que es un grupo, de `RivalSheets.group`; quién va con quién para el Gyo, de `GroupAuras`. Mirar las líneas `ESCUADRON`. Para probar: `/hxh escuadron <tamaño>`.
55. **Sitios con guardia** (`squad/Grounds`, `docs/DISENO-LUGARES.md`): uno nuevo es una entrada en `Place`, su `Site` con `isManned()` y su JSON en la etiqueta `grounds`. **El edificio no pone a su gente:** el plano dice con `npc("papel", …)` dónde va cada
    uno, y quién sale lo dice `Faction.pick` al acercarse alguien. Lo que piensan de ti (`Stance`) sale de `Garrison` y nada más; la reputación, de `Faction`. Lo que valga para un campamento y para un sitio va en `Band` o en `Stash`. El puente mide el río en `SiteStructure`. Para probar: `/hxh lugar <cuál> [quién]`.
    Mirar las líneas `LUGAR` de la CI.

## Estado del proyecto (traspaso de sesión)

> **📍 Mapa maestro al día:** ver **[`docs/ESTADO-DEL-MOD.md`](docs/ESTADO-DEL-MOD.md)** — estado de TODOS los
> subsistemas + pendientes/placeholders. Este AGENTS.md es el histórico por fases.

> **Sesión jul-2026 (tras las fases de abajo):** Creador de Hatsus ampliado (catálogo, config por efecto,
> Francotirador, "una vez por combate" real, vista previa 2D + lanzador 3D). Gran tanda **3D GeckoLib**:
> proyectil 3D + formas (disco/bomba/dardo/lanza/estrella/rayo) + tinte por tipo + escala por carga; **aura de
> llama 3D** del jugador + **orbe de carga en la mano**; 2ª capa en NPCs. **Config `visuals_3d`** (opt-out).
> Criaturas: **soldado de humo** y **bestia cuadrúpeda** con modelo propio (más dragón/voladora/serpiente
> diseñados). Todo **aditivo** (partículas intactas) y **vanilla-fiel** (cuboides). **Siguiente:** Mau (2 extra
> por tipo + rarezas + solo-tu-tipo + acceso junto al Shu en el árbol) → Gacha → Ciencia Quimera.

Fases 1–5 + Fase X partes 1–3 **completas y mergeadas a `main`** (CI verde en cada PR). Resumen:
- **Fase 1**: núcleo del sistema de Nen (capability, regen, combate, red, HUD, items,
  examen, comandos).
- **Fase 2**: GeckoLib en NPCs, Examinador→examen, NenBook (GUI propia, Patchouli no
  existe para 1.21.4), `sounds.json`.
- **Fase 3**: técnicas jugables Ten/Ren/Zetsu/Ko/Ken/En/Gyo + HUD de cooldowns +
  `/hxh debug` (op2: nivel 30, aura, tipo).
- **Fase 4**: Mentores y Hatsu (registro genérico `HatsuRegistry`, ~36 técnicas, rueda
  LALT, 18 mentores, estructuras procedurales, duelo de Meruem, gate de Ging).
- **Fase 5**: NPCs (civiles, mafiosos, cazadores/criminales con Nen, avanzados),
  estructuras (Guarida Mafia, Puesto Cazadores, Campamento Militar), reputación, spawn
  por rango (`NenSpawnGate`) y sistema de misiones (`MissionBoardBlock`/`Missions`).
- **Fase X – Parte 2** (PR #40): `NenType.UNKNOWN` (blanco, "???") hasta que la Copa
  con Hoja revela el tipo real; HUD muestra "???" en blanco mientras UNKNOWN.
- **Fase X – Parte 3** (PR #41): Técnicas **Mau (触)** — instinto innato por tipo,
  activado con Shift+clic derecho mano vacía; `MauTechnique`, `MauRegistry`, `Maus`,
  `MauEffects`, `ActivateMauPacket`; `ElementAffinity` para el Transmutador.
- **Fase X – Parte 1** (PR #42): `HatsuImpact` — efectos de impacto destructivo y
  ambiental sobre los Hatsus existentes (cráteres, explosiones, huellas elementales).
- **Fase X – Parte 2** (PR #44): UX y pulido — pick-block en NPCs, ElementAffinity
  visible en HunterCardScreen, Hatsu Wheel con clic para activar (ya no hold+release),
  textos con sombra, técnicas de Killua/Uvogin/Silva muy mejoradas (cadena de rayo,
  shockwave, AoE ampliado), nombres de NenType con tildes correctas, skin de Silva.
- **Fix UI Tarjeta** (PR #45): `HunterCardScreen` ya no se ve borrosa. El panel era
  translúcido (`PANEL_BG`) y dejaba pasar el desenfoque del mundo de `renderBackground`;
  ahora usa `NenUI.screenPanel` (panel **opaco** dedicado a pantallas, con degradado
  `SCREEN_BG_TOP/BOT` y el mismo marco dorado). `PANEL_BG` sigue translúcido para el HUD.
  Altura `H` 290→304 para que en Transmutadores el contenido no pise el botón "Cerrar".
- **Combate/UI/misiones 0.9.0** (PR #45): (1) Hatsus más destructivas vía
  `hatsu.damage_multiplier` + helper `HatsuTechnique.scaled()`. (2) Mentores fuertes
  (stats por rango en `NenConfig`), que al ser atacados desatan una Hatsu tematizada por
  su tipo (`NenMentor.castHatsu`) y dan mucha XP al morir (`mentor.xp_multiplier` ×
  rango). (3) Todas las pantallas usan `NenUI.screenBackdrop` (sin desenfoque del mundo).
  (4) `SyncNenDataPacket` sincroniza misión/jenny/fragmentos/reputación/Meruem → Tarjeta
  con datos reales; `mafia_caza` descrito y con barra en el tablón. NOTA: el daño de
  Hatsus va por `scaled()` — recordar `.get().floatValue()`, no `(float)` directo sobre
  un `DoubleValue` (no compila).
- **Assets + huevos + nombres** (PR #45): 32 skins de NPC y 3 texturas de ítem
  (hunter_card/nen_book/silver_cup_leaf) reemplazadas con arte real; icono del tab creativo
  = Tarjeta de Cazador. Huevos de spawn coloreados vía tints en `assets/myhunterxh/items/`
  (template_spawn_egg + minecraft:constant; en 1.21.4 el color no va en el constructor):
  base del personaje + color del tipo de Nen. Nombres es_es de tipos corregidos
  (Transmutador/Emisor/Conjurador/Manipulador/Especialista; Potenciador ya estaba).
- **GUI trabajos de mafia** (rama actual): el Jefe Mafioso ya no da misiones por chat, sino
  `MafiaMissionScreen` (réplica roja del tablón) vía `OpenMafiaMissionPacket`/`MafiaActionPacket`
  (`MafiaMissions.interact` abre la GUI, `handleAction` acepta/abandona). Umbral de desbloqueo
  a config (`reputation.mafia_missions_unlock`).
- **Misiones/reputación/tablones/spawn** (PR #46): el tablón deja **elegir el tipo**
  de misión (`accept:<tipo>`, antes solo aleatoria); todos los valores de misión/mafia
  movidos a `NenConfig` (secciones `missions`, `reputation`, `spawn`). **Rango social**
  (`ReputationStanding`: Desconocido/Reconocido/Respetado/Leyenda) mostrado en el tablón y
  avisado al cruzar umbral. Tablón **crafteable** (receta + loot table). `NenSpawnGate`
  liga el spawn a reputación: notorio → criminales te buscan (−1 tier), respetado → te
  evitan (+1 tier), aliado de la mafia → mafiosos no spawnean cerca.

**Fase 6 (en curso, una rama/PR por punto)**: (1/5) **Progresión** — escalado de daño de
Nen por nivel (`NenProgression.nenDamageScale`, aplicado en `CombatNenEvents` encima del
daño base; no toca el daño vanilla), aura máx creciente por nivel, y Tarjeta de Cazador con
siguiente rango + acciones recomendadas (`RankRequirements`). Config `progression`.
(2/5) **Roles** — `HunterRole` (Cazador/Forajido/Tesoros/Cazarrecompensas/Médico/Buscador)
con prestigio propio por rol en la capability (NBT+sync), `RoleAttributes` (modificadores
de velocidad/armadura + bonus de daño/contrato/regen), `SelectRolePacket`+`RoleSelectScreen`
(elección única desde la Tarjeta), prestigio del Forajido al matar, regen del Médico y
visión del Buscador en `PlayerNenEvents`. Config `role`.
(3/5) **Aura cilíndrica** — `AuraParticleHandler.emitFor` extendido: las partículas de
Ten/Ren forman un anillo del radio del cuerpo que asciende (columna); densidad/altura suben
con Ren (`renIntensity`) y bajan con aura baja; Zetsu las elimina.
**Contorno de aura (rework visual 1/3)** — `nen/system/NenAuraGlow` (servidor, en `PlayerNenEvents`):
mientras el aura está activa (no Zetsu) aplica el "glowing tag" al jugador y lo mete en un equipo de
scoreboard coloreado por su tipo de Nen (`nen_aura_<tipo>`, fuego amigo activado) → contorno del color
del tipo visible para todos. Se limpia al apagar aura/Zetsu/logout (`NenAuraGlow.clear`).
**Carga de Ki en Ren (rework visual 2/3)** — `nen/system/NenAuraVfx` (servidor, `ServerLevel.sendParticles`,
visible para todos): mientras el Ren está activo emite carga estilo Dragon Ball (columna de llamas,
escombros en espiral desde los pies, pulso de choque en el suelo, chispas eléctricas con intensidad
alta); estallido inicial en `RenHandler.activate` (`NenAuraVfx.burst`). El cliente
(`AuraParticleHandler`) ya no emite el Ren (solo el shroud de Ten propio/Gyo).
**Intensidades por técnica (rework visual 3/3)** — `NenAuraVfx.tick` (llamado en `PlayerNenEvents`)
despacha por técnica: Ren (completa), Ken (columna moderada + pulso de suelo), Ryu (columna ligera
parpadeante), En (leve aura + anillo de percepción expansivo al radio del En), Ko (mínimo en el cuerpo
+ concentración densa de aura en la mano). Rework visual de aura completo (1/3 contorno, 2/3 Ki, 3/3 resto).
(4/5) **Contratos** — `HunterComputerItem` + `HunterComputerScreen` (4 categorías:
Cazarrecompensas/Recolección/Exploración/Eliminación masiva) sobre el sistema `Missions`
(reutiliza el slot de misión; nuevo tipo `exterminio`). `HunterContracts` asigna;
`OpenHunterComputerPacket`/`HunterComputerActionPacket`. Recompensa = XP de Cazador; el rol
Cazarrecompensas (`RoleAttributes.contractBonus`) recibe bonus en board, ordenador y mafia.
(5/5) **Creación de personaje** — `CharacterCreationScreen` (test `PersonalityTest` que solo
guarda `personalityLeaning`, no asigna Nen → clan `HunterClan` con bonus de atributo vía
`ClanAttributes` → resumen), auto-abierta en login si `!characterCreated`, o con el ítem
`hunter_profile`. Capability: `hunterClan`/`personalityLeaning`/`characterCreated`. Red:
`OpenCharacterCreationPacket`+`SubmitCharacterPacket`. Config `clan`. **Fase 6 completa**
(5 ramas apiladas: progresion→roles→auras→contratos→creacion).

**Lote de assets (cierre del antiguo PR #49)**: partícula de **aura Ki** (flipbook, las
columnas de Ten/Ren son llamas ascendentes), **9 ítems temáticos** y **10 bloques
temáticos**, todos completos (textura+modelo+blockstate/loot+lang). Rueda de Hatsu: activa
al **soltar** la tecla y arreglado el **cursor clavado al centro** (libera el agarre FPS).

## Roadmap de fases futuras

**Fase 7**: (a definir — siguiente feature en curso).

**Fase 8 — Worldgen + sistema de mena de Nen (rama actual)**: 4 estructuras nuevas
(`worldgen/`, registradas en `ModStructures`, cada una con `structure`+`structure_set` JSON):
**Yacimiento de Nen** (`nen_deposit`, blob subterráneo de mena — ÚNICA fuente de mena),
**Sede de la Asociación** (`association_hq`, examinador + cazadores élite, bóveda de Jenny,
tablón reforzado), **Campo de entrenamiento** (`training_ground`, maniquíes + forja + mentor),
**Refugio mafioso reforzado** (`reinforced_mafia`, jefe + guardias + botín). Sistema de mena:
`nen_ore` (emite luz 5) suelta **Cristal de Nen en bruto** → se funde en **Gema de Nen** →
base de **Núcleo de Aura** (9 gemas, recarga el aura al 100% con cooldown de 2 min vía
`auraCoreCooldownTicks`), **Cristal de Nen refinado** (1 gema + 1 diamante + 1 esmeralda;
bloque de almacenamiento 9x; será ingrediente de armas futuras) y **Esencia de Nen** (sube el
aura MÁX permanente vía nuevo campo `INenCapability.bonusMaxAura`, aplicado en
`NenProgression.recalculate`, con tope `essenceAuraBonusCap`). **Lore**: la mena se ve a través
de los bloques con **En o Gyo** activos — `client/render/NenRenderTypes` (líneas sin depth-test)
+ `NenOreRevealHandler` (`RenderLevelStageEvent`, escaneo cacheado cada 1 s, radio
`oreRevealRadius`). Config nueva en secciones `nen_items` y `ore_reveal`. Texturas de Fase 8
reales (arte del autor, convertido de JPG a PNG con recorte de fondo); el bloque refinado se
deriva del cristal refinado. (Se descartaron `nen_blade`/`nen_hilt` como ítems sueltos: las
armas futuras usarán directamente el cristal refinado.)

**Barra de combate de Hatsu + loadout (rama actual)**: sustituye la antigua rueda radial
(bloqueaba la cámara y se saturaba). Ahora hay **8 ranuras equipables** (`INenCapability.
equippedHatsus`, +NBT/sync vía `SyncNenDataPacket` + `SetLoadoutPacket` C2S). **LALT** alterna
el "modo Nen" de la hotbar (`NenCombatBar`, estado solo-cliente): en modo Nen las **teclas
1-8 lanzan** el hatsu equipado — se interceptan en `ClientTickEvent.Pre` (consume el clic
antes de que vanilla cambie de objeto) y reusan `ActivateHatsuPacket`. Es un **swap real estilo
Mine Piece**: en modo Nen se **oculta la hotbar vanilla** (`RenderGuiLayerEvent.Pre` cancela
`VanillaGuiLayers.HOTBAR`) y la barra de Hatsus ocupa su lugar (`NenHudRenderer`, coste/cooldown
por ranura; vida/hambre/exp siguen visibles); **sin pantalla modal → la cámara no se bloquea**,
y el clic izquierdo sigue siendo puños. **H** abre `HatsuLoadoutScreen`, con
**páginas por categoría** (`HatsuCategory` = tipo de Nen + `EXTRA`; `HatsuTechnique.category()`
por defecto = su tipo) para equipar en calma.

**Casteo cargado de Hatsu (Fase 2, rama actual)**: las técnicas cargables se **mantienen
pulsadas** para cargar y se lanzan al soltar (más carga → más aura y más daño/destrucción).
`HatsuTechnique` añade `maxChargeTicks()` (0 = instantánea), `executeCharged(p,cap,pct)`,
`chargedCostFor()` y `scaledCharged()`. **18 técnicas cargables** (incluye soporte: curaciones y buffs que sanan/duran más al cargar) (ENHANCER: jajanken_rock,
aura_burst, big_bang_impact; TRANSMUTER: lightning_palm, ripper_cyclotron; EMITTER:
nen_punch_ranged, nen_ball, nen_wave, nen_volley, rose_bomb, aura_radiation): daño, radios,
alcance y empuje escalan con la carga. Cliente: `NenCombatBar` guarda
`chargingSlot`/`chargeTicks`; `NenClientGameEvents.onClientTickPre` detecta mantener/soltar por
estado físico de la tecla (respeta rebinds) y manda `ChargedHatsuPacket` (C2S) al soltar; el
servidor deriva la fracción, recorta la carga a la aura disponible y ejecuta. El HUD pinta el
relleno de carga sobre la ranura. Config en sección `hatsu_charge` (`max_ticks`, `cost_mult`,
`damage_mult`). `HatsuImpact.crater(level,pos,radius)` ahora es público para agrandar el cráter.

**Talismanes de Nen (rama anterior)**: 6 talismanes (uno por tipo de Nen) que se **sintonizan**
con clic derecho (1 ranura, campo `INenCapability.attunedTalisman`; sin dependencias tipo
Curios). Dan un set de atributos acorde a la identidad del tipo (`TalismanAttributes`, espejo de
`ClanAttributes`) **escalado por afinidad de hexágono** (`affinity` = 1 − dist/3: mismo 100%,
adyacente 67%, dos pasos 33%, opuesto 0%) + aura máx (vía `NenProgression.recalculate`). Se
reaplican en login/respawn (`PlayerNenEvents`). Se craftean con Cristal de Nen refinado + oro +
tinte del color del tipo. Config en sección `talisman`. Pensados para NO eclipsar el combate a
puños (dan atributos/aura, no armas). Texturas placeholder (amuleto tintado por tipo).

**Progresión y entrenamiento de Nen — Fase 8, capas A–D (rama actual)**: toda la progresión
usa **una sola XP, la de Cazador** (`hunterXP`→`hunterLevel`/rango); la "Nen XP"
(`nenXpSpent`) es solo un **presupuesto anti-farm**, no una segunda moneda. **Capa A**
(`NenXp`): XP de Cazador por **daño de Nen** (limitada por el presupuesto `nenXpSpent` que se
gasta y se rellena solo) y por **mantener técnicas** (goteo). **Capa B**: aura máx **continua**
con el nivel (sin saltos por tier) en `NenProgression.recalculate`. **Capa C** (entrenamiento
activo): **Piedra de Meditación** (`NenMeditation`, regenera aura + XP por intervalo con tope
diario anti-AFK), **Prueba de Ren** (`NenRenTest`, premia el Ren sostenido por hitos y guarda
`renRecordTicks`) y **Sparring no letal** (`NenMentor`/`Sparring`, duelo a KO con shift+
interactuar; XP por victoria + resistencia; `sparCooldownTicks`). Progreso en HUD sincronizado
vía `SyncNenDataPacket`. **Capa D** (logros): `NenAchievements` (11 hitos autocomprobados en
servidor 1×/s desde métricas: nivel, récord de Ren, victorias de sparring, XP de meditación,
Hatsu, misiones) que dan XP de Cazador una vez; persisten en la capability
(`completedAchievements`, `sparWins`, `meditationXpTotal`); visibles con `/nen logros` y en la
`AchievementsScreen` (botón en la Tarjeta de Cazador). Config en secciones `meditation`,
`spar` y valores `xpNen*`/`renTest*`.

**Coliseo del Cielo — Fase 8, capa F (rama actual)**: combates por pisos al estilo Heavens
Arena. `HeavensArena` (servidor) reutiliza el duelo no letal de `NenMentor` (modo "arena bout":
retador desechable que se `discard()` al acabar; `endSpar` delega en `HeavensArena.onBoutEnd`).
`/arena fight` genera un retador del roster de mentores (rango por piso: Principiante/Avanzado/
Maestro) escalado en vida/daño; ganar (KO) sube `INenCapability.arenaFloor` (persistido+sync) y
paga Jenny + XP de Cazador crecientes. `/arena status` informa. Config en sección `arena`.
Pisos de Nen: hasta el piso 251; desde `arena.nen_floor` (200) los retadores son Maestros que
usan Hatsu en el duelo y se exige rango Cazador. Mentores en **modo hostil** aplican un
`ModEntities.CombatProfile` por personaje (vida/daño/velocidad/resistencia/cadencia de Hatsu,
canon y letal); `NenMentor.applyStats(player, hostile)` separa hostil de amistoso (sparring/arena
no usan el perfil letal). Pendiente (F.2): recepcionista NPC + pantalla + estructura de worldgen;
(F.3): tramos de premio, logros de arena, HUD.

**Fase 10 — Lore, Historia Principal y Teléfono de Cazador (en curso, una rama/PR por punto)**:
(1/5) **Cinemática de introducción** — al final de la creación de personaje, pantalla con
"Seguir la historia"/"Avanzar por mi cuenta" (`StoryChoicePacket`). Si la sigue, `story/
IntroSequence` construye una sala sellada (guarda/restaura bloques), spawnea Gon+Netero estáticos
y reproduce diálogos con pausas (`StoryEvents` en `ServerTickEvent.Post`; cancela rotura de
bloques dentro). Al acabar señala el `exam_post` (tag de estructura). Capability nueva:
`storyStage` (NBT). La historia es opcional.
(1/5) **Cinemática de intro** — `story/` (IntroSequence, StoryEvents), `StoryChoicePacket`,
`storyStage` en capability. (4a/5) **Teléfono de Cazador** — paquete `phone/`: ítem `hunter_phone`
bindeado por UUID (dado al aprobar el examen), `HunterPhoneScreen` (6 pestañas estilo Árbol con
acentos "tech": Contactos, GPS, Contratos, Tarjeta, Jugadores, **Intel/Bestiario**),
GPS con cooldowns + brújula HUD (`PhoneCompassOverlay`), duelos de contacto que despawnean
(`PhoneDuels`), y `GonStory` (llamada de Gon por progreso → avanza `storyStage`). Packets
`OpenHunterPhonePacket`/`PhoneActionPacket`/`GpsTargetPacket`; config sección `phone`. **Intel/Bestiario**:
catálogo `phone/Bestiary` (mentores/rivales/amenazas/aliados con tipo de Nen e intel); se descubre al
combatir/cruzarte con la entidad (`Bestiary.discover` desde `CombatNenEvents`) o al recibir contacto de
mentor; persistido en `bestiaryDiscovered` (capability, NBT) y enviado en `OpenHunterPhonePacket`. (4b/5) **Contactos de jugadores**: Shift+clic derecho con el teléfono envía solicitud
(`PhonePlayerContacts` + `ContactCommand` `/hxhcontact accept`); aceptadas se guardan en
`phoneContacts` (capability, NBT) y la pestaña Jugadores abre `/msg`. (5/5) **Gon** integrado en `GonStory` (guía del early game: cómo subir XP/aura + orden de
desbloqueos) + avisos one-shot (`story/Tutorial`) al usar Ren/aprender Hatsu/aceptar misión. **Fase 10 completa (1–5).**
(2/5) **Puesto del Examinador** — estructura `exam_post` (hoy, una entrada de `worldgen/site/Site`): una torre de guardia con un
Examinador FIJO (persistente + `setNoAi` → no se mueve ni despawnea) que inicia el Examen.
(3/5) **Balance del Examen** — Arena de Resistencia a dificultad media (superable con hierro/
diamante): oleadas 5→4 y stats de aspirante por oleada bajados; todo configurable en
`NenConfig` sección `exam.arena` (`waves`, `base_mobs_per_wave`, `mob_base_health`,
`mob_health_per_wave`, `mob_base_attack`, `mob_attack_per_wave`). `HunterExam.totalWaves()` y
`CandidateEntity.applyWaveScaling` leen de config. Pendientes: (1) cinemática de intro
(sala Netero+Gon), (2) estructura Puesto del Examinador, (4) Teléfono de Cazador, (5)
progresión narrativa con Gon (StoryFlags).

**Rework de mentores vía Teléfono (histórico: rehecho en #309, ver el punto 31)**: Netero te presenta a un mentor
principiante de tu tipo (`NeteroStory`, `MentorRoster`); su contacto queda en `mentorContacts`
(capability) y desde el Teléfono lo **invocas** temporalmente (`PhoneLogic.summonMentor`, reusa
`PhoneDuels` para despawn) para comprarle Hatsus. Lealtad por mentor (`mentorLoyalty`, se ve en el
móvil) que sube de **tres formas** (los mentores son muy fuertes, no solo combate): **vencerlo en
sparring** (×rango), **aprenderle un Hatsu** (`mentor_loyalty_per_training`) y **regalarle objetos
valiosos** (clic derecho con oro/esmeralda/diamante/netherita, `mentor_loyalty_per_gift`). Con
lealtad suficiente (`mentor_loyalty_for_intro`) el mentor te presenta a uno de tipo adyacente del
**mismo rango** (`MentorIntro`, acción `mentor_intro`, botón Presentar). Al reunir el **círculo de
un tier** (tu tipo + 2 adyacentes), **Netero abre el tier siguiente** de tu tipo (Principiante →
Avanzado → Maestro; respeta rango de Cazador y el hueco del Especialista Avanzado → salta a Ging).
`MentorRoster` mapea cada tipo×rango (`mentor`/`rankOf`/`tierCircle`). Los mentores fijos del mundo
se mantienen.

**Adaptación de Iron's Spells 'n Spellbooks (MIT, atribución en README) — punto 1/4: casteo**:
modos de casteo de Hatsu en `hatsu/HatsuCastMode` (`INSTANT/CHARGE/CHANNELED/CAST_TIME`; adapta el
`CastType` de Iron's). `HatsuTechnique.castMode()` + hooks (`onChannelTick/onChannelEnd`,
`onCastTick`/`castTimeTicks`). Máquina de estados server-side `hatsu/HatsuCasting` (estado transitorio
en capability `castingHatsu`+`castProgress`, ticked en `PlayerNenEvents`): CHANNELED drena aura/tick y
aplica efecto por tick; CAST_TIME corre barra de conjuro y dispara `execute` al completarse. Red:
`StartCastPacket`/`StopCastPacket`. Cliente: `NenCombatBar` (estado de casteo) + `NenClientGameEvents`
(despacho por `castMode()`) + `NenHudRenderer` (barra de casteo). Config `hatsu_cast`. Demos:
`medical_nen`→CHANNELED, `aura_burst`→CAST_TIME.
**Punto 2/4: proyectiles con estela de aura** — `entity/NenProjectile` (extiende `Projectile`,
`MobCategory.MISC`, sin atributos; registrado en `ModEntities.NEN_PROJECTILE`, render `NoopRenderer`):
bola sin gravedad con estela de aura (`DustParticleOptions`+`AuraParticleOptions`) del color del tipo,
impacto con daño + `HatsuImpact.shockwave`/`blast`; color sincronizado, daño/dueño server-side, NBT.
Helper `NenProjectile.shoot(shooter,nenType,dmg,speed,crater)` (lleva el `NenType`; el impacto usa su
firma de tipo). Demo: `nen_ball` dispara el proyectil (carga = daño+velocidad).
**Punto 3/4: efectos de impacto por tipo** — `hatsu/NenImpact.apply(level,pos,type,source,power)`: firma
de impacto por tipo (Potenciador=empuje+cráter; Emisor=blast+fuego; Transmutador=elemental por
`ElementAffinity`; Conjurador=cadenas; Manipulador=confusión; Especialista=wither+glow). Integrado en
`NenProjectile.impact` y demostrado en melee (`jajanken_rock`) y a distancia (`nen_ball`).
**Punto 4/4: animaciones de activación (GeckoLib)** — `AbstractNenNpc` usa el sistema nativo de
animaciones disparables (`AnimationController.triggerableAnim` en el controlador `action` +
`GeoEntity.triggerAnim(controller,anim)`; la API `triggerAnim(String)` se mantiene). Animaciones nuevas
en `nen_npc.animation.json`: `attack` y `cast`; `NenMentor.castHatsu` reproduce `cast` al lanzar Hatsu.
Las one-shot vuelven solas al estado neutro y re-disparan. (Nota: los proyectiles que extienden
`Projectile` NO llaman a `super.defineSynchedData` — `Entity` la declara abstracta.)
**Adaptación de Iron's Spells completa (1–4/4).**
**VFX/efectos lote 1**: `NenProjectile` configurable (homing `setHoming`, perforación `setPierce`,
gravedad `setGravity`, estela más rica) + `hatsu/NenBeam.cone` (cono/aliento continuo para CHANNELED).
Conversiones: `nen_wave`→CHANNELED cono, `nen_volley`→salva teledirigida, `nen_punch_ranged`→proyectil
perforante. Base reutilizable para seguir añadiendo efectos por tandas.
**VFX/efectos lote 2**: `hatsu/NenControl` (`pull` telequinesis, `ensnare` raíz/atrapamiento).
Conversiones: `ripper_cyclotron`→proyectil perforante, `rose_bomb`→proyectil con gravedad,
`deep_purple`→telequinesis+confusión, `smoky_jail`→atrapamiento en área.
**VFX/efectos lote 3**: `lightning_palm`→CHANNELED (rayo estrecho), `judgment_chain`→proyectil conjurado
teledirigido (encadena), `double_orb`→dos orbes teledirigidos.
**VFX/efectos lote 4**: `hatsu/NenDash.blink` (teletransporte), `NenProjectile.setLifesteal` (robo de
vida). Técnicas nuevas: `blink_step` (TRANSMUTER blink), `blood_lance` (EMITTER lifesteal),
`frost_nova` (TRANSMUTER AoE congela), `aura_ward` (ENHANCER absorción+resistencia). Con lang es/en.
**VFX/efectos lote 5**: `hatsu/NenZone` (zonas persistentes reutilizando `MauEffects.Active`; tipos
FIRE/FROST/POISON/VOID). Técnicas: `flame_field` (EMITTER fuego), `gravity_well` (SPECIALIST agujero
negro); `spore_cloud` ahora despliega zona de veneno. Con lang es/en.
**VFX/efectos lote 6**: `hatsu/NenChain.lightning` (rayo en cadena entre objetivos),
`NenProjectile.spawnAt` (proyectil en posición/velocidad dada). Técnicas: `chain_lightning`
(TRANSMUTER), `star_rain` (EMITTER, proyectiles que caen). Con lang es/en.

**Diseño de Hatsus (`docs/HATSU_DESIGN.md`)**: inventario antiguo, de cuando eran 54 (hoy 62). Hallazgo: todas
funcionan mecánicamente; lo que falta es **identidad visual** (partícula/proyectil/animación/sonido
propios; hoy comparten `burst()`). Incluye plan de rework por tandas (7 icónicas primero, proyectil
de Emisor reutilizable, señuelos reales, teñir Transmutador por elemento). Base para una futura
Fase de rework de Hatsus. Revisión **mecánica** aparte en `docs/HATSU_MECHANICS.md`
(balance/redundancias/exploits/profundidad).

**Fase 8+ (ideas aparcadas, sin orden fijo)**:
- **Votos y Restricciones de Nen** (条件と制約): condiciones autoimpuestas que potencian el
  Nen a cambio de límites/penalizaciones. Encaja con el escalado de daño/aura ya existente.
- **Greed Island / cartas coleccionables**: obtener/almacenar/usar cartas con efectos
  (ya existe `SILVA_CARD`; "Gallery Fake" quedó diferido). Minijuego de colección.
- **Pulido y balance**: equilibrar números de Fase 6 (progresión/roles/contratos en config),
  tooltips/feedback y limpieza de deuda técnica.

**Limitaciones del entorno**: no hay runtime/`runClient` ni acceso a Maven; todo se
verifica solo con CI (compilación). **Pendiente de validar in-game**: worldgen
(generación/colocación de estructuras y spawns por bioma), efectos de técnicas y UI.
**Refinables/diferidos**: `.ogg` reales, Nen Copy con historial, Gallery Fake
persistente, control WASD de mobs, soldados-entidad de Deep Purple, texturas reales
(hoy placeholders copiados de `examiner.png`).

**Flujo de trabajo**: una rama por tarea (`claude/...`), PR draft, CI verde antes de
mergear, y el seguimiento al día (ver «Cómo se trabaja aquí», arriba).

## Identidad

- **Mod**: MyHunterXH — mod de Hunter x Hunter (sistema de Nen completo).
- **Mod ID**: `myhunterxh` · **Paquete raíz**: `com.myhunterxh`
- **Plataforma**: NeoForge 1.21.1 · **Java**: 21 · **Build**: Gradle (ModDevGradle).
- **Dependencias**: GeckoLib 4 (animación de entidades). Patchouli **no** se
  usa: el NenBook usa una GUI propia (`NenGuideScreen`).

## Build y verificación

El entorno de desarrollo bloquea los repos Maven de NeoForge/Minecraft/GeckoLib/
Patchouli: **no se puede compilar localmente**. La verificación se hace vía
**GitHub Actions CI** (`.github/workflows/build.yml`, ejecuta `./gradlew build`).
Los fallos se reciben suscribiéndose a la actividad del PR.

## Estructura de paquetes

```
com.myhunterxh
├── MyHunterXH.java                  ← clase principal (@Mod), id(path) helper
├── common/
│   ├── registry/ {ModItems, ModEffects, ModSounds, ModCapabilities,
│   │              ModEntities}      ← DeferredRegister
│   └── config/ NenConfig           ← TODOS los valores numéricos (NeoForge Config)
├── nen/
│   ├── NenType, HunterRank, NenTechnique          ← enums base
│   ├── capability/ {INenCapability, NenCapability, NenCapabilityProvider}
│   ├── system/ {NenAssignment, NenRegeneration, NenCombat, NenProgression}
│   ├── technique/ {TenHandler, RenHandler, ZetsuHandler}
│   └── skills/ {SkillTree, AuraActivation}
├── entity/ {AbstractNenNpc(GeoEntity), ExaminerEntity, CandidateEntity, NeteroEntity}
├── exam/ {HunterExam, ExamPhase, QuestionBank(50 preguntas), ExamArena}
├── items/ {SilverCupLeafItem, HunterCard, NenBook(Patchouli), NenImbuedItem}
├── events/ {NenEventHandler, PlayerNenEvents, CombatNenEvents, ExamEvents,
│            ModEntityAttributes}
├── network/ {NenPacketHandler, SyncNenDataPacket, NenTechniquePacket,
│             OpenExamQuizPacket, SubmitExamAnswersPacket}
├── commands/ {NenCommand, GuildCommand, GuildManager, NenDuelCommand}
└── client/
    ├── hud/ {NenHudRenderer, AuraParticleHandler}
    ├── entity/ {NenNpcModel, NenNpcRenderer, ModEntityRenderers}
    ├── screen/ {ExamQuizScreen, NenRevealScreen}
    └── {ClientNenData, ClientScreenOpener, NenKeyMappings,
          NenClientModEvents, NenClientGameEvents}
```

Recursos: `assets/myhunterxh/` (lang es_es/en_us, models, textures, geo,
animations, sounds.json, patchouli_books/nen_guide).

## Reglas de desarrollo (obligatorias)

1. **Nunca hardcodear valores numéricos** → todo va en `NenConfig`.
2. **Capability agnóstica de entidad**: `INenCapability` funciona igual para
   `Player` y para NPCs (`LivingEntity`). Serializa a NBT, copia al morir y
   sincroniza cliente↔servidor en cada cambio.
3. **Lógica de combate y de juego solo en servidor**. El cliente solo renderiza
   y envía paquetes; nunca decide daño/estado.
4. **EventHandlers con el side correcto** (cliente vs común).
5. **Commits parciales**: un commit por cada punto/clase completada, mensaje
   descriptivo (`feat(área): ...`).
6. Sonidos: ver el punto 39 de arriba.
7. Entidades nuevas: importar GeckoLib desde el inicio (migrar luego es costoso).
8. **GUIs sin desenfoque de menú (REGLA CONSTANTE)**: toda pantalla propia extiende
   `NenScreen` (no `Screen`). `NenScreen` sustituye el `renderBackground` de vanilla por un
   fondo opaco (`NenUI.screenBackdrop`) y **nunca** aplica el desenfoque de menú
   (`menuBackgroundBlurriness`), que en algunas configuraciones de accesibilidad rompe el
   render 3D dentro de las GUIs (la GUI "no se ve"). Esto habilita modelos/entidades/orbes 3D
   en cualquier pantalla del mod.

## Sistema de Nen — referencia rápida

### Técnicas y keybinds (definitivas, sin conflicto con Minecraft vanilla)
| Técnica | Tecla | Nivel | Tipo | Efecto |
|---------|-------|-------|------|--------|
| Ten | X | 5 | postura | defensa base, no gasta y deja recuperar; golpes ×1,2 |
| Ren | R | 10 | postura | la que más pega (×1,6) y +50 % de aura máxima; −4/s; recarga según lo aguantado |
| Gyo | C | 15 | activable | revela auras ocultas, lo escondido con In y lee al rival; 8 s, recarga 10 s |
| Zetsu | Z | 20 | postura | indetectable, más velocidad, aura ×2; sin defensa |
| Ken | K | 25 | postura | la que más aguanta; −1/s; los golpes no llevan aura |
| In | I | 25 | preparar | esconde el próximo Hatsu; +30 % de su aura, 10 s para lanzarlo, recarga 20 s |
| Ko | G | 30 | golpe | próximo golpe a puño ×6/12/20/40; 40–60 % del aura **máxima**; 10 s para darlo |
| En | N | 35 | overlay | percepción (radio según nivel); mientras, no recupera aura |
| Ryu | Y | 50 | postura | entre Ren y Ken: golpes ×1,4 y más defensa que Ten; −1,5/s |

**Exclusividad del aura** (modelo postura + overlay): solo una **postura** activa a la vez
(Ten/Ren/Zetsu/Ken/Ryu, vía el único campo `activeTechnique`) **más** un único **overlay**
de percepción (En **XOR** Gyo; activar uno cancela el otro). Zetsu apaga ambos overlays;
activar En o Gyo levanta el Zetsu. Postura y overlay sí coexisten (p.ej. Ren+Gyo).

`TOGGLE_AURA` (V) enciende el aura base sin técnica. **J** usa la habilidad nata, tras renacer. **Hatsu**: **LALT** alterna la
**barra de combate** (modo Nen) y **H** abre el **loadout** (ver Fase 8 abajo). Desde el
loadout, el botón «Árbol» abre el **Árbol de Hatsu** (`HatsuTreeScreen`): auto-entrena las
técnicas de tu tipo (+ adyacentes). Lo que pide cada rama lo dice solo `mentor/Learning`, se mire desde el árbol o hablando con el instructor.

### Técnicas Mau (触, instinto innato del tipo)
Mecánica innata de cada tipo de Nen, en `nen/mau/`. Se activa con **Shift + clic derecho
con la mano vacía** (`client/MauInput` → `ActivateMauPacket` C2S → el servidor valida
tipo/cooldown/aura y ejecuta `MauRegistry.forType(type)`). Coste bajo (`mau.aura_cost`) y
cooldown corto (`mau.cooldown_ticks`, reusa el mapa `hatsuCooldowns` con la clave "mau").
Los efectos con duración (rayo del Emisor, zona del Especialista, levitación del
Manipulador) se ticking en `MauEffects` (`ServerTickEvent.Post`). El **Transmutador** tiene
una `ElementAffinity` aleatoria (capability + sync, asignada al revelar el tipo en la Copa)
que determina su proyectil elemental. La afinidad se muestra en HUD (anillo+nombre en el orbe),
Tarjeta y Libro; el Mau usa estela/partículas del elemento + aviso en action bar (veneno deja charco). El **Conjurador** invoca `ConjuredNenPistolItem`
(`nen_pistol`, 5 balas hitscan). **Las Mau no tocan los valores de daño del Nen existentes.**

### Tipo de Nen oculto hasta la Copa
Tras el examen, `cap.setNenType(NenType.UNKNOWN)` (blanco, "???") — el tipo real se decide
y revela al usar la Copa con Hoja (`SilverCupLeafItem`, servidor: `NenAssignment.roll` +
`OpenNenRevealPacket` S2C). El HUD muestra orbe blanco con "???" mientras sea UNKNOWN.

### Arquitectura de habilidades (Hatsu)
Las técnicas **base** (Ten/Ren/Zetsu/Ko/Ken/En/Gyo) tienen keybind fijo y NO van en la
barra. Los **Hatsu** se gestionan con el sistema de **barra de combate + loadout** (ver
Fase 8). El sistema sigue siendo **genérico y extensible**: cada técnica Hatsu nueva solo
se registra (`HatsuRegistry`) y aparece automáticamente en el loadout y la barra.

### Tipos de Nen (color · probabilidad de asignación)
| Tipo | Color | Hex | Prob. |
|------|-------|-----|-------|
| ENHANCER | Dorado | #FFD700 | 35% |
| TRANSMUTER | Azul | #1E90FF | 25% |
| EMITTER | Rojo | #FF2020 | 15% |
| CONJURER | Verde | #32CD32 | 10% |
| MANIPULATOR | Morado | #9B30FF | 10% |
| SPECIALIST | Rosa | #FF69B4 | 5% |

Hexágono de adyacencia (en `NenType.HEXAGON`, distinto del orden de declaración):
ENHANCER → TRANSMUTER → EMITTER → SPECIALIST → MANIPULATOR → CONJURER → (ENHANCER).
Coste por aprender/usar técnica de otro tipo (`NenType.costMultiplier`): mismo 1.0,
adyacente 1.5, dos pasos 2.0, opuesto 2.5. El tipo opuesto exige nivel 80+.

### Sistema de Mentores y Hatsu (Fase 4)
Las técnicas Hatsu se aprenden de **mentores NPC** (`NenMentor`), no directamente.
- `hatsu.HatsuTechnique` (abstracta) + `hatsu.HatsuRegistry`: registro genérico;
  cada técnica nueva se registra en `hatsu.Hatsus.init()` y queda disponible.
- `hatsu.MentorRank` (PRINCIPIANTE/AVANZADO/MAESTRO) exige rango de Cazador mínimo.
- Capability: `learnedHatsu` (aprendidas) y `hatsuCooldowns` (id→ticks), serializadas
  y sincronizadas.
- Flujo: interactuar con mentor → `OpenTrainingPacket` → `TrainingScreen` →
  `LearnHatsuPacket` (valida rango/coste/hexágono, aprende). La **rueda** (LALT,
  `HatsuWheelScreen`) muestra solo lo aprendido; soltar LALT → `ActivateHatsuPacket`
  (consume aura con multiplicador de hexágono + cooldown + XP de Hatsu).
- Mentores concretos: `MentorEntity` (data-driven) + `MentorDef` en `ModEntities`;
  técnicas por rango en `hatsu/techniques/*` registradas en `Hatsus.init()`.
  PRINCIPIANTE: Gon, Killua, Leorio, Kurapika, Illumi, Pairo.
  AVANZADO: Biscuit, Hisoka, Razor, Shizuku, Kortopi, Pouf (+Illumi t2).
  MAESTRO: Uvogin, Silva, Meruem, Neferpitou, Morel, Ging. Gates especiales:
  `MentorDef.minInteractRank` (Ging=3★) y `defeatedMeruem` (duelo previo a aprender
  de Meruem). Pendiente: estructuras de worldgen, spawn natural, hostilidad/carta de
  acceso y el historial de Nen Copy.
- Estructuras **procedurales en código**: ver el punto 53. Cada una es un archivo de `data/myhunterxh/worldgen/structure[_set]` y
  tiene dentro a su mentor. Dojo/Arena/Faro/Kukuroo/Trono/Torre del Viento.
- Spawn natural por biomas (`neoforge:add_spawns` + `ModSpawns`/RegisterSpawnPlacements)
  para mentores sin estructura. Gates: carta de acceso de Silva (`silva_card`) y
  hostilidad de Uvogin (<2★, IA en `MentorEntity`). Mapas en `ModEntities`
  (`mentorRequiresCard`/`mentorHostileBelow`).

### Fase 5 — Población del mundo (en progreso)
NPCs sin diálogo (comportamiento/combate/facciones). `WorldNpcEntity` (data-driven via
`ModWorldNpcs`) para civiles/mafiosos sin Nen; `MafiaBossEntity` mini-boss. Reputación en capability (`reputationAssociation/Mafia/Ants`).
Regla global: los NPC con Nen solo aparecen tras el examen y escalan con el rango del
jugador (`NenSpawnGate` sobre `FinalizeSpawnEvent`, `NpcDef.requiredRank`). NPCs con Nen
activan Ten al aparecer. Estructuras: ver el punto 53.
NPCs avanzados (Soldado/Mercenario/Guardia Real) gateados a 2★/3★.
Misiones: `MissionBoardBlock` (en Puestos) + `mission/Missions` (CAZA/ENTREGA/
EXPLORACIÓN), recompensas (XP, oro, reputación) y fragmentos de estrella en capability.
GUI del tablón: `MissionBoardScreen` + `OpenMissionBoardPacket`/`MissionActionPacket`.
Reputación: `ReputationEffects` (LivingChangeTargetEvent) + `ReputationAllyGoal`;
misiones de mafia via `MafiaMissions` (jefe con rep>50). **Todo refinado y mergeado.**

### Rangos de Cazador (umbral de XP)
| Rango | XP |
|-------|----|
| Sin rango (sin Nen) | 0 |
| Cazador (★0, tras examen) | 0 |
| Cazador ★1 | 500 |
| Cazador ★2 (→ especialización) | 2000 |
| Cazador ★3 (→ sub-especialización Nen) | 6000 |
| Cazador ★4 | 15000 |
| Cazador ★5 (Elite) | 40000 |

### Examen de Cazador (fases)
Registro → Test de conocimiento (10/50 preguntas) → Arena de resistencia
(oleadas) → Ingenio (crafting en laberinto) → Netero entrega la Tarjeta de
Cazador y activa `nenUnlocked`; la Copa con Hoja revela el tipo y da el NenBook.
