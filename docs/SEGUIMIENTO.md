# Seguimiento — MyHunterXH

**La página para saber en qué punto está todo.** Se actualiza en **cada PR**, sin excepción.

Última actualización: **2026-12-26**

## Ahora mismo

| | |
|---|---|
| **Recién hecho** | Fase 5 del bloque de razas y mundo: [el puente, la fortaleza, el cuartel y el bosque de bestias](DISENO-LUGARES.md) (#329). Antes, la fase 4: [campamentos, aura de un grupo y botín](DISENO-ESCUADRONES.md) (#329). Antes, la fase 3 del bloque de razas y mundo: [los edificios y los bloques de antes](DISENO-ESTRUCTURAS.md), rehechos (#328). Antes, la fase 2: [las llamadas](DISENO-LLAMADAS.md), la historia en 3D y fuera del chat. Antes, la fase 1: [interruptores, gestos, corazones y estandarte del clan](DISENO-AJUSTES.md) (las dos, #327). Antes, la [marca de caza](DISENO-CAZA-Y-PRESTIGIO.md#la-marca-de-caza): eliges a qué presa vas (#326). Antes, [alguien de tu clan va contigo](DISENO-ACOMPANANTE.md) y [un mundo que se mueve](DISENO-MUNDO-VIVO.md) (#325). Antes, [jugar con amigos](DISENO-GRUPO.md) y los [elementos que se combinan](DISENO-ELEMENTOS.md) (#324). Antes, el [choque de Hatsus](DISENO-CHOQUE.md) (#323) |
| **Siguiente** | La [fase 6](PROPUESTA-RAZAS-Y-MUNDO.md#en-qué-orden): el creador de personaje y las seis razas, con su carnet y su mesa. [Diseño listo](DISENO-RAZAS.md), en tres PR. **No se construye nada hasta que el autor lo confirme** |
| **Después** | [La Caldera](DISENO-LA-CALDERA.md), la montaña con la fábrica dentro, y las fases 7 a 11: tu origen y lo demás. **No empezar lo que dependa de una decisión sin confirmar** · la escena de la R2, en cuanto confirme L2–L5 · la bestia que habla ([borrador](GUION-BESTIAS.md)) · la trama del primer renacer, cuando el autor la amplíe ([borrador](GUION-PRIMER-RENACER.md)) · lo que falta de la forma híbrida (Y1 y Y2) con la primera bestia de Blockbench |
| **Esperando al autor** | **[Todas las decisiones, en una página](DECISIONES.md).** Para empezar la fase 6 hacen falta R6, R7, R8 y R13 a R17 · que avise para preparar el próximo ejecutable: hasta entonces se sigue en la 1.21.1 sin publicar (2026-12-26) · acceso a Blockbench · probar T11 y T13–T265 |

## Cómo se lee

| Marca | Significa |
|---|---|
| ⬜ | Sin empezar |
| 🎨 | Diseñado, sin código |
| 🔨 | En marcha |
| 🔀 | En `main` y compila, **sin confirmar en juego** |
| ✅ | Probado en juego por el autor |
| ❌ | Probado y falla |
| ⛔ | Bloqueado |

Que la CI salga verde solo significa que **compila y el servidor arranca**. Nada pasa a ✅ sin que el autor lo confirme.

---

## Nueva Era

El detalle de cada código está en [`PLAN-NUEVA-ERA.md`](PLAN-NUEVA-ERA.md).

### Preparación (#293)

| Código | Qué | Estado |
|---|---|---|
| G1 | [Guion de la historia](GUION-HISTORIA.md) | 🎨 Por revisar |
| G2 | [Plan y listado de trabajo](PLAN-NUEVA-ERA.md) | 🎨 Por revisar |
| G3 | [Ficha, atributos y comparación](DISENO-ATRIBUTOS-FICHA.md) + boceto | 🎨 Por revisar |

### Bloque 0 — Arreglos

| Código | Qué | Estado | PR |
|---|---|---|---|
| F1 | Los enemigos con Nen salen a nivel 1 | 🔀 | #294 |
| F2 | El bando mafia es inalcanzable | 🔀 | #294 |
| F3 | Jefes repetidos al llamar al Corredor | 🔀 | #294 |
| F4 | Que la CI valide terreno y datos | 🔀 | #294 |
| F5 | El Corazón Escarlata cae de un golpe | 🔀 | #294 |
| F6 | El segundo toque del Bungee Gum no llega | 🔀 | #294 |
| F7 | El mod no arranca en un servidor dedicado | 🔀 | #294 |

### Bloque 1 — Ficha y atributos

| Código | Qué | Estado | PR |
|---|---|---|---|
| A1 | Datos, guardado y sincronización | 🔀 | #295 |
| A2 | Entrenamiento | 🔀 | #295 |
| A3 | Efectos en combate | 🔀 | #295 |
| A4 | Tarjeta nueva | 🔀 | #295 |
| A5 | Comparar con enemigos | 🔀 | #295 |
| A6 | Lectura con Gyo y mini bonificaciones | 🔀 | #295 |

### Bloque 2 — Arco 2 completo

| Código | Qué | Estado | PR |
|---|---|---|---|
| H1 | Motor de capítulos | 🔀 | #296 |
| H2 | Capítulos 2–5 | 🔀 | #296 |
| H3 | Capítulos 6–7 | 🔀 | #296 |
| H4 | Talismán usable | 🔀 | #296 |
| H5 | Capítulos 8–10 | 🔀 | #296 |
| H6 | Decisión final | 🔀 | #296 |

### Bloque 3 — Ampliar Pórpora

| Código | Qué | Estado | PR |
|---|---|---|---|
| M1 | Entrar en Pórpora al empezar el arco 3 | 🔀 | #297 |
| M2 | Zonas distintas dentro de Pórpora | 🔀 | #297 |
| M3 | Poblaciones | 🔀 | #297 |
| M4 | Entrenamientos por zona | 🔀 | #297 |
| M5 | Enemigos, cartas y apertura de zonas | 🔀 | #297 |
| M6 | Economía | 🔀 | #297 |

### Bloque C — Combate y repaso

Pedido por el autor antes del arco 4.

| Código | Qué | Estado | PR |
|---|---|---|---|
| C1 | Animaciones al cargar y soltar, en primera y tercera persona | 🔀 | #298 |
| C2 | Balance de las posturas, el Ko y la recuperación de aura | 🔀 | #298 |
| C3 | Repaso de la historia de los arcos 1 a 3 | 🔀 | #298 |
| C4 | Pantallas en negro o que no caben | 🔀 | #298 |
| C5 | Iconos de los objetos sin textura (provisionales) | 🔀 | #298 |
| C6 | La CI abre el juego y hace fotos | 🔀 | #298 |

### Bloque 4 — Palacio y renacer

| Código | Qué | Estado | PR |
|---|---|---|---|
| P1 | Palacio | 🔀 | #299 |
| P2 | Combate contra el Primero | 🔀 | #299 |
| P3 | Reinicio del personaje | 🔀 | #299 |
| P4 | Creador de habilidad nata | 🔀 | #299 |
| P5 | Primeras habilidades natas | 🔀 | #299 |
| P6 | Prestigio y límite de equipo | 🔀 | #299 |

### Bloque 5 — Jefes y cartas

| Código | Qué | Estado | PR |
|---|---|---|---|
| J1 | Motor de combate de los jefes: avisos, aberturas, fases | 🔀 | #301 |
| J2 | Los siete jefes, cada uno a su manera | 🔀 | #301 |
| J3 | Siete arenas indestructibles | 🔀 | #301 |
| J4 | Perder devuelve la carta y te deja donde estabas | 🔀 | #301 |
| J5 | El Creador se abre con Illumi, Hisoka o Razor | 🔀 | #301 |
| J6 | Veinte cartas nuevas para Greed Island y Pórpora | 🔀 | #302 |
| J7 | El Libro de cartas, como álbum | 🔀 | #302 |

### Bloque 6 — Balance del mundo

| Código | Qué | Estado | PR |
|---|---|---|---|
| B1 | Enemigos corrientes que crecen con el jugador | 🔀 | #303 |
| B2 | Recarga por carta | 🔀 | #303 |
| B3 | Ritmo de la progresión | 🔀 | #303 |
| B4 | El balance nuevo llega a las partidas que ya existen | 🔀 | #303 |
| B5 | Sondeo de Hatsus, sobre todo los de utilidad | 🔀 | #304 |

### Bloque 7 — La caza

Diseño y pantallas: [`DISENO-CAZA-Y-PRESTIGIO.md`](DISENO-CAZA-Y-PRESTIGIO.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| K1 | El cuerpo de la presa | 🔀 | #305 |
| K2 | Pantalla de despiece y cinco minijuegos | 🔀 | #305 |
| K3 | Calidad de D a SS | 🔀 | #305 |
| K4 | Presas: Minecraft, seis alfas y personas con Nen | 🔀 | #305 |
| K5 | Estudio, puntos e instintos | 🔀 | #305 |
| K6 | Cuchillos, armas y armaduras de caza | 🔀 | #305 |

### Bloque 8 — Los minerales de cada renacer

| Código | Qué | Estado | PR |
|---|---|---|---|
| N1 | Renacer más de una vez, con ofrenda | 🔀 | #306 |
| N2 | Cinco minerales | 🔀 | #306 |
| N3 | Diez objetos de comodidad y Equipo del Cazador | 🔀 | #306 |
| N4 | Temple del equipo de caza | 🔀 | #306 |

### Bloque 9 — El Continente Oscuro (tercer acto)

Diseño y mapa: [`DISENO-CONTINENTE-OSCURO.md`](DISENO-CONTINENTE-OSCURO.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| C1 | El mundo exterior: mar, Confín, Puertas y nueve distritos | 🔀 | #307 |
| C2 | Guaridas, sellos, faros, maravillas y restos | 🔀 | #307 |
| C3 | El arco 2 se repite; en la tercera vuelta, con la semilla | 🔀 | #308 |
| C4 | El árbol, el fruto y el aire | 🔀 | #308 |
| C5 | La isla recuerda | 🔀 | #308 |
| C6 | Las Puertas, los sellos, la presión y las guaridas | 🔀 | #308 |
| C7 | Mapa del Continente y viaje entre faros | 🔀 | #308 |
| C8 | Cartas en los distritos liberados | 🔀 | #308 |
| C9 | Tercer renacer con los cinco Alientos | 🔀 | #308 |

### Bloque 10 — Lo que vive ahí

| Código | Qué | Estado |
|---|---|---|
| X1 | Bestias de Nen en los distritos | ⛔ Falta Blockbench |
| X2 | Las cinco calamidades con cuerpo | ⛔ Falta Blockbench |
| X3 | Detrás de la Segunda Muralla | 🎨 Próxima actualización grande |

### Bloque 11 — Instructores y teléfono

Diseño: [`DISENO-INSTRUCTORES.md`](DISENO-INSTRUCTORES.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| I1 | Uno de cada, y no mueren | 🔀 | #309 |
| I2 | Cuándo enseña cada uno, según la historia | 🔀 | #309 |
| I3 | El vínculo | 🔀 | #309 |
| I4 | Seis lecciones | 🔀 | #309 |
| I5 | Teléfono: llamadas, agenda y GPS | 🔀 | #309 |
| I6 | Coliseo con luchadores propios | 🔀 | #309 |

### Bloque 12 — Tu clan

Diseño: [`DISENO-CLAN.md`](DISENO-CLAN.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| L1 | Fundarlo | 🔀 | #309 |
| L2 | La gente | 🔀 | #309 |
| L3 | Oficios | 🔀 | #309 |
| L4 | Obras | 🔀 | #309 |
| L5 | Dojo | 🔀 | #309 |
| L6 | Exámenes y rangos | 🔀 | #309 |
| L7 | Misiones y expediciones | 🔀 | #309 |
| L8 | Pantalla del clan | 🔀 | #309 |
| L9 | La guía: un solo consejo y un botón que lo hace | 🔀 | #313 |
| L10 | Reclutar sin adivinanzas: cada persona dice qué pide y cómo se consigue | 🔀 | #313 |
| L11 | Los oficios se reparten solos y nada para el pueblo del todo | 🔀 | #313 |
| L12 | Hoguera, caminos con farolas y obras que enseñan lo que falta | 🔀 | #313 |

### Bloque 13 — Más allá

| Código | Qué | Estado | PR |
|---|---|---|---|
| Z1 | El [Sin Nombre](DISENO-SIN-NOMBRE.md): un mundo sin fin con los nueve suelos, distinto en cada partida | 🔀 | #310 |
| Z2 | Los ecos: quien ya has vencido, a nivel 100 y más fuerte cuanto más hondo | 🔀 | #310 |
| Z3 | La Fila (Boss Rush): en orden, torcida y sin fin, con diez favores, siete cargas y medallas | 🔀 | #310 |
| Z4 | Grietas: oleadas, cacería, círculo y recuerdo. Cerrarlas deja un ancla | 🔀 | #310 |
| Z5 | Ceniza: 16 títulos, 14 colores de aura, 7 trofeos y lo que ya se usa | 🔀 | #310 |

### Bloque 14 — Razas y prestigio

Diseño en [`DISENO-RAZAS-Y-PRESTIGIO.md`](DISENO-RAZAS-Y-PRESTIGIO.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| R1 | Cambiar de raza al renacer | ⛔ Falta Blockbench | |
| R2 | Más variedad en cada prestigio: El espejo | 🔀 | #311 |
| R3 | Cuatro habilidades natas más | 🔀 | #311 |

### Bloque 15 — Que todo lo que se vende sirva

Diseño al final de [`DISENO-CIENCIA-QUIMERA.md`](DISENO-CIENCIA-QUIMERA.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| Q1 | Preparados: cinco cosas de comer y beber | 🔀 | #312 |
| Q2 | Vendas de ligamento, y las sedas como regalo | 🔀 | #312 |
| Q3 | Estatuas de esencia: valen por los usos de la técnica anterior | 🔀 | #312 |
| Q4 | Despertar a una Calamidad con su Aliento | 🔀 | #312 |
| Q5 | La Mesa de Alquimia, en tres pestañas | 🔀 | #312 |

### Bloque 16 — Detrás de la Segunda Muralla (cuarto acto)

Diseño en [`DISENO-SEGUNDA-MURALLA.md`](DISENO-SEGUNDA-MURALLA.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| S1 | Tres puertas que se abren contestando a quien llama | 🔀 | #313, #315 |
| S2 | Tres maneras nuevas de aguantar la presión | 🔀 | #315 |
| S3 | Veintiún recuerdos | 🔀 | #313, #315 |
| S4 | Corrientes para subir a las islas | 🔀 | #315 |
| S5 | Guaridas de Tizne, Numa y Nana | 🔀 | #313, #315 |
| S6 | Beyra y la decisión | 🔀 | #315 |
| S7 | El cuarto renacer | 🔀 | #315 |

### Bloque 17 — El Creador y las Calamidades

| Código | Qué | Estado | PR |
|---|---|---|---|
| CH1 | Cada Calamidad enseña algo nuevo al Creador | 🔀 | #314 |
| CH2 | Lo que puede dar un Hatsu creado sube con las Calamidades | 🔀 | #314 |
| CH3 | El voto del tercer acto: tres Hatsus, los tres tuyos | 🔀 | #314 |
| CH4 | Cumplir el voto y su premio | 🔀 | #314 |
| CH5 | Lo que enseñan Tizne, Numa y Nana | 🔀 | #315 |

### Bloque 18 — La túnica del clan

| Código | Qué | Estado | PR |
|---|---|---|---|
| V1 | Hueco propio, y que siga todas las animaciones | 🔀 | #314 |
| V2 | Tres cortes de cabeza | 🔀 | #314 |
| V3 | El taller: pintar, motivos y deshacer | 🔀 | #314 |
| V4 | Diecisiete pegatinas, tres por túnica | 🔀 | #314 |
| V5 | Esconder lo que se lleva puesto | 🔀 | #314 |
| V6 | Que la lleve también la gente de tu clan | 🔀 | #315 |

### Bloque 19 — La forma híbrida

| Código | Qué | Estado | PR |
|---|---|---|---|
| Y1 | Elegir la pareja al renacer, en vez de una habilidad nata ([diseño](DISENO-FORMA-HIBRIDA.md)) | ⛔ Falta una bestia de Blockbench | |
| Y2 | La bestia suelta, luchando a tu lado con un solo Hatsu tuyo | ⛔ Falta Blockbench | |
| Y3 | Fundirse con la J, la armonía que abre cada cosa, la barra y la ficha | 🔀 Falta cómo **sube** la armonía: es luchando con la bestia (Y2) | #317 |
| Y4 | Los ataques, el poder, el remate y el movimiento de las nueve parejas | 🔀 Sin el cuerpo | #317 |

### Bloque 20 — Bloque extra, modular

| Código | Qué | Estado | PR |
|---|---|---|---|
| J1–J2 | El próximo bloque de ideas del autor, en piezas que sirvan para otro mod | ⬜ Lo mandará más adelante | |

### Bloque 21 — El ritmo

Diseño: [`DISENO-RITMO.md`](DISENO-RITMO.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| W1 | La segunda vida, más corta: una sola prueba y ★4 para renacer | 🔀 | #319 |
| W2 | El clan, en la primera vida: con ★1 y 4.000 Jenny | 🔀 | #319 |
| W3 | Mauro, el maestro de bestias, y su Pabellón de Caza | 🔀 | #319 |
| W4 | Pruebas de estrella: ★2 y ★3 piden clan, caza, instructor y Coliseo | 🔀 | #319 |
| W5 | Un solo Coliseo en todo el mundo, con viaje rápido | 🔀 | #319 |
| W6 | La túnica, con la primera estrella | 🔀 | #319 |
| W7 | Ritmo lento, normal o rápido | 🔀 | #319 |
| W8 | Una sola fuente de lo que pide cada estrella | 🔀 | #319 |
| — | El giro del primer renacer | 🎨 [Borrador](GUION-PRIMER-RENACER.md): lo ampliará el autor | |

### Bloque 22 — Menos peajes

Sale de la [comparativa con NAMHS](COMPARATIVA-NAMHS.md), propuestas 1 a 4 y parte de la 10.

| Código | Qué | Estado | PR |
|---|---|---|---|
| X1 | Morir no borra la maestría de los Hatsus | 🔀 | #320 |
| X2 | Dominar un Hatsu se nota: más comodidad que daño | 🔀 | #320 |
| X3 | La prueba de estrella cede si sobra experiencia | 🔀 | #320 |
| X4 | Buscador del Libro de Nen y de dónde sale cada objeto | 🔀 | #320 |
| X5 | Nadie aparece dentro de tu casa | 🔀 | #320 |

### Bloque 23 — A la 1.21.1

Pedido por el autor: bajar de la 1.21.4 a la 1.21.1, que es donde están los mods de NeoForge, sin que se quede nada por el camino. Versión **0.7.0**.

| Código | Qué | Estado | PR |
|---|---|---|---|
| V1 | Todo el código, con las reglas y los números de antes | 🔀 | #321 |
| V2 | Objetos, armaduras, huevos y recetas | 🔀 | #321 |
| V3 | Lo que se dibuja: jugador, túnica, bestias, pantallas y efecto de la fusión | 🔀 | #321 |
| V4 | Las mismas pruebas y las mismas fotos que en la 1.21.4 | 🔀 | #321 |
| V5 | Jugar en red de verdad: dos personas en un servidor con el `.jar` | 🔀 | #322 |
| V6 | Llevarse bien con los mods más usados de la 1.21.1 | 🔀 | #322 |

### Bloque 24 — In y Gyo

La propuesta 5 de la [comparativa](COMPARATIVA-NAMHS.md). Diseño: [`DISENO-IN-GYO.md`](DISENO-IN-GYO.md). Versión **0.7.1**.

| Código | Qué | Estado | PR |
|---|---|---|---|
| O1 | El In: esconder el próximo Hatsu, y quién te descubre | 🔀 | #322 |
| O2 | La punzada, y Hisoka, Illumi y Pouf escondiendo ataques | 🔀 | #322 |
| O3 | El Gyo, más corto y más a mano, y premiar que se encienda a tiempo | 🔀 | #322 |
| O4 | Engaños: la barra de Hisoka, los pasos de Illumi, tres enemigos corrientes y tu doble | 🔀 | #322 |
| O5 | La lección de Hisoka | 🔀 | #322 |

### Bloque 25 — El choque de Hatsus

La propuesta 6 de la [comparativa](COMPARATIVA-NAMHS.md). Diseño: [`DISENO-CHOQUE.md`](DISENO-CHOQUE.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| KH1 | El choque: compás, esfera, ganar, perder y empatar | 🔀 | #323 |
| KH2 | Los siete jefes, en nueve ataques | 🔀 | #323 |
| KH3 | Instructores enfadados y rivales del Coliseo que cargan un Hatsu | 🔀 | #323 |
| KH4 | Entre dos personas | 🔀 | #323 |
| KH5 | Un rival del Coliseo siempre llega a pegar | 🔀 | #323 |

### Bloque 26 — Los elementos

La propuesta 7 de la [comparativa](COMPARATIVA-NAMHS.md). Diseño: [`DISENO-ELEMENTOS.md`](DISENO-ELEMENTOS.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| EL1 | Qué elemento lleva cada Hatsu, y mojar, quemar, helar y envenenar | 🔀 | #324 |
| EL2 | Las siete combinaciones | 🔀 | #324 |
| EL3 | Que se vea: loadout, Libro de Nen y letrero | 🔀 | #324 |

### Bloque 27 — Jugar con amigos

La propuesta 9 de la [comparativa](COMPARATIVA-NAMHS.md). Diseño: [`DISENO-GRUPO.md`](DISENO-GRUPO.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| JA1 | El grupo: formarlo, guardarlo, verse y no hacerse daño | 🔀 | #324 |
| JA2 | Repartir la experiencia y compartir encargos | 🔀 | #324 |
| JA3 | Los combates de historia en compañía | 🔀 | #324 |
| JA4 | El duelo entre dos personas | 🔀 | #324 |

### Bloque 28 — Un mundo que se mueve

La propuesta 10 de la [comparativa](COMPARATIVA-NAMHS.md). Diseño: [`DISENO-MUNDO-VIVO.md`](DISENO-MUNDO-VIVO.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| MV1 | Los sucesos: cuándo, dónde, aviso, GPS del Teléfono y `/suceso` | 🔀 | #325 |
| MV2 | Los cuatro: presa enorme, caravana, «Se busca» y roca del cielo | 🔀 | #325 |
| MV3 | Lo que se dice de ti: precios, tablón y saludos | 🔀 | #325 |
| MV4 | La gente que no pelea huye, y ningún Hatsu le apunta | 🔀 | #325 |

### Bloque 29 — Alguien de tu clan va contigo

La propuesta 11 de la [comparativa](COMPARATIVA-NAMHS.md). Diseño: [`DISENO-ACOMPANANTE.md`](DISENO-ACOMPANANTE.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| AC1 | Pedírselo, que te siga, espere y vuelva a casa | 🔀 | #325 |
| AC2 | Que pelee a tu lado sin rematar, y lo suyo según su tipo | 🔀 | #325 |
| AC3 | Que nadie muera, y que aprenda | 🔀 | #325 |
| AC4 | La mochila | 🔀 | #325 |

### Bloque 30 — La marca de caza

Idea del autor. Diseño: [`DISENO-CAZA-Y-PRESTIGIO.md`](DISENO-CAZA-Y-PRESTIGIO.md#la-marca-de-caza).

| Código | Qué | Estado | PR |
|---|---|---|---|
| MA1 | Marcar con el Gyo aguantando la mirada hasta que se cierra un círculo, y que solo lo marcado deje cuerpo | 🔀 | #326 |
| MA2 | El cuchillo marca mientras no haya Gyo, y así solo da para cuatro presas | 🔀 | #326 |
| MA3 | Marca de manada, truco de Mauro | 🔀 | #326 |

### Bloque 31 — Interruptores, gestos, corazones y estandarte

Fase 1 del bloque de [razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md). Diseño: [`DISENO-AJUSTES.md`](DISENO-AJUSTES.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| AJ1 | Apagar la Mau y el Shu, sin saltarse la recarga | 🔀 | #327 |
| AJ2 | Un gesto para cada Mau y otro para el Shu, en primera y en tercera persona | 🔀 | #327 |
| AJ3 | Los corazones en una fila que cambia de color | 🔀 | #327 |
| AJ4 | El estandarte del clan, hecho en el telar y colgado en todos sus edificios | 🔀 | #327 |

### Bloque 32 — Las llamadas

Fase 2 del bloque de [razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md). Diseño: [`DISENO-LLAMADAS.md`](DISENO-LLAMADAS.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| LL1 | Quien habla en la historia sale en 3D y el texto se va escribiendo, sin parar el juego | 🔀 | #327 |
| LL2 | Si no está delante, suena el Teléfono | 🔀 | #327 |
| LL3 | Intro para pasar de frase, sin saltarse nada | 🔀 | #327 |
| LL4 | Pestaña Mensajes: lo dicho se puede volver a leer | 🔀 | #327 |
| LL5 | Timbre, descolgar, colgar y una voz con su tono para cada persona | 🔀 | #327 |
| LL6 | Que cerrar la partida no se quede en «Guardando mundo» (fallo de Minecraft) | 🔀 | #327 |

### Bloque 33 — Los edificios y los bloques de antes

Fase 3 del bloque de [razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md). Diseño: [`DISENO-ESTRUCTURAS.md`](DISENO-ESTRUCTURAS.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| ES1 | Los diecisiete edificios más viejos, con plano nuevo | 🔀 | #328 |
| ES2 | Buscan un sitio llano y seco, y miran hacia cualquier lado | 🔀 | #328 |
| ES3 | Los que ya estaban en una partida se conservan y la historia los sigue encontrando | 🔀 | #328 |
| ES4 | Dieciocho bloques con textura nueva | 🔀 | #328 |
| ES5 | La CI recorre los planos a pie y fotografía los edificios en un mundo normal | 🔀 | #328 |

### Bloque 34 — Los campamentos

Fase 4 del bloque de [razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md). Diseño: [`DISENO-ESCUADRONES.md`](DISENO-ESCUADRONES.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| CA1 | Tres tamaños de campamento que se montan sobre el terreno y se recogen sin dejar rastro | 🔀 | #329 |
| CA2 | Pelean por turnos, se dan la voz y, sin quien los mande, se rinden | 🔀 | #329 |
| CA3 | Entrar sin que te vean y vaciar el cofre a escondidas | 🔀 | #329 |
| CA4 | El aura de un grupo, con el Gyo | 🔀 | #329 |
| CA5 | Un botín que va con lo difícil que era | 🔀 | #329 |

### Bloque 35 — Los sitios con guardia

Fase 5 del bloque de [razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md). Diseño: [`DISENO-LUGARES.md`](DISENO-LUGARES.md).

| Código | Qué | Estado | PR |
|---|---|---|---|
| LU1 | La gente de un campamento vale también para un edificio | 🔀 | #329 |
| LU2 | Pasar, pagar o pelear, según tu reputación | 🔀 | #329 |
| LU3 | El puente, que mide el río antes de salir | 🔀 | #329 |
| LU4 | La fortaleza y el cuartel | 🔀 | #329 |
| LU5 | El bosque de bestias | 🔀 | #329 |
| LU6 | GPS, orden, pruebas y fotos | 🔀 | #329 |

### En paralelo

| Código | Qué | Estado |
|---|---|---|
| E1 | Modelos del Corazón Carmesí | ⛔ Falta Blockbench |
| E2 | Modelo del Primero | ⛔ Falta Blockbench |
| E3 | 9 bestias de Nen | ⛔ Archivos fuera del repo; 3 con la cabeza suelta |
| E4 | Modelos de los Guardianes | ⛔ Falta Blockbench |
| E5 | Modelos de los 7 jefes | ⛔ Falta Blockbench |
| E6 | Modelos de mentores | ⛔ Falta Blockbench |
| U1 | Estilo común de pantallas (`NenScreen`, `PickScreen`) | 🔀 #302 |
| U2 | Pantallas de personaje | 🔀 #302 |
| U3 | Pantallas de técnicas | 🔀 Creador #300; el resto #302 |
| U4 | Pantallas de mundo | 🔀 #302 |
| U5 | Icono para cada técnica (62) y uno por tipo de Nen | 🔀 #294 |
| U6 | Indicador de aura y técnicas de abajo a la izquierda | 🔀 #309 |
| U7 | Sonidos propios: aura y posturas, Hatsus por tipo, forma híbrida, examen y Copa | 🔀 #318 |

---

## T — Pruebas en juego

El autor confirmó el 2026-12-23 que había probado prácticamente todo y que iba bien, **salvo el Bungee Gum** (T11).

| Código | Qué probar | PR | Estado | Qué mirar |
|---|---|---|---|---|
| T1 | ¿Se crea un mundo nuevo y se entra en Pórpora? | #283–#285 | ✅ | Lo primero: si el terreno tiene un error, puede impedir cargar el mundo |
| T2 | Relieve, árboles y mena de Pórpora | #284 | ✅ | Montañas, cuevas raras, árboles flotando |
| T3 | Campamentos y minas | #285 | ✅ | Que salgan sobre el suelo y con enemigos |
| T4 | Santuario de aparición | #286 | ✅ | Que no quede enterrado ni aparezcas atascado |
| T5 | 9 cartas de bestia y cosméticas | #287 | ✅ | Uso desde el Libro |
| T6 | Arco 2: de Netero al Corazón Escarlata | #288–#290 | ✅ | Con F1–F3 abiertos sale demasiado fácil |
| T7 | Ko nuevo: 40–60 % del aura máxima | #291 | ✅ | ¿Se nota la decisión o molesta? |
| T8 | Gacha con premios variados | #280, #292 | ✅ | Que la ficha se gaste y llegue el premio |
| T9 | Los Maus: rarezas, extras y Quimera | #276–#282 | ✅ | Coste y recarga por rareza |
| T10 | Árbol de Hatsus al subir de nivel | #269 | ✅ | Que se abra |
| T11 | Técnicas en dos toques | #272, #274 | ❌ | Fallaba el segundo toque. Rehecho en #294: volver a probar |
| T12 | Creador de Hatsus con el Examinador en 3D | #275 | ✅ | Que no salga en negro |
| T13 | Iconos de las técnicas | #294 | 🔀 | Que se vean en la barra, el loadout y los dos árboles |
| T14 | Trabajos de la mafia en el arco 2 | #294 | 🔀 | Habla con el Corredor y ve a una Guarida: no te atacan y hay trabajos |
| T15 | Dificultad del Corazón Carmesí | #294 | 🔀 | ¿Miembros fáciles, Arteria seria y Corazón duro? Con #295 depende de tu Resistencia |
| T16 | Tarjeta nueva: las cuatro pestañas | #295 | 🔀 | Que nada se corte ni se pise, con tu escala de GUI, y que el rival en 3D se vea bien en Comparar |
| T17 | Entrenar y repartir puntos | #295 | 🔀 | ¿Se sube a buen ritmo? ¿Se nota cada atributo? |
| T18 | Defensa según Resistencia | #295 | 🔀 | **Lo más importante.** Con Resistencia baja recibes bastante más daño que antes, también de mentores y jefes |
| T19 | Gyo leyendo al rival | #295 | 🔀 | Que el panel no estorbe y que el veredicto no engañe |
| T20 | Mini bonificaciones | #295 | 🔀 | `/hxh atributo todos 100` y probar esquiva, golpe mortal, Ko y Ren |
| T21 | Arco 2 seguido, del capítulo 1 al 10 | #296 | 🔀 | ¿Se entiende siempre qué toca? `/hxh capitulo <n>` salta a uno concreto |
| T22 | Los siete combates del arco | #296 | 🔀 | ¿Alguno es imposible o un paseo? Sobre todo la caravana (5) y La Vena (6) |
| T23 | El taller (capítulo 7) | #296 | 🔀 | Que quepan las cuatro máquinas y que 2 minutos sean justos |
| T24 | Casa de subastas | #296 | 🔀 | Que salga bien apoyada en el suelo y que se pueda pelear dentro |
| T25 | Ojo de Aura | #296 | 🔀 | ¿Merece la pena? ¿Molesta el latido rojo de la pantalla? |
| T26 | Preguntas con el personaje en 3D | #296 | 🔀 | Que no salga en negro y que quepa todo con tu escala de GUI |
| T27 | Elegir cada final | #296 | 🔀 | Que se note el premio de cada uno |
| T28 | Entrar en la isla nueva | #297 | 🔀 | `/hxh isla`. También con una partida que ya tuviera Pórpora: la isla está lejos de lo que había |
| T29 | Las seis zonas | #297 | 🔀 | ¿Se distinguen? ¿Bonitas o raras? `/hxh isla <lugar>` lleva a cada una |
| T30 | Las poblaciones | #297 | 🔀 | Mercado, Villa Pacto y Puerto Bruma: hablar con todos |
| T31 | Los seis entrenamientos | #297 | 🔀 | **Lo más importante.** ¿Divierten? ¿Bronce fácil y oro difícil? |
| T32 | Mapa de la isla | #297 | 🔀 | Usa la llave dentro. Que quepa con tu escala de GUI y que el personaje no salga en negro |
| T33 | Enemigos por zona | #297 | 🔀 | ¿La pradera es floja y el altiplano duro? ¿Hay demasiados? |
| T34 | Dinero | #297 | 🔀 | ¿Se gana a buen ritmo? ¿Apetece comprar cartas? |
| T35 | Cargar técnicas | #298 | 🔀 | **Lo más importante.** ¿Se nota la fuerza? Prueba Jajanken (R), Palma del Rayo y Nen Ball, en primera y tercera persona |
| T36 | Cada postura para lo suyo | #298 | 🔀 | ¿Eliges Ren para atacar y Ken para aguantar, o te quedas siempre en una? |
| T37 | Recuperar aura | #298 | 🔀 | ¿Vuelve a buen ritmo? ¿Sirve de algo ponerse en Zetsu? |
| T38 | Ko con 10 segundos | #298 | 🔀 | ¿Da tiempo a acercarse? |
| T39 | Examen entero | #298 | 🔀 | Cae a propósito una vez: no debes perder nada y el terreno debe quedar igual |
| T40 | El Teléfono dice qué toca | #298 | 🔀 | ¿En algún momento no sabes qué hacer? |
| T41 | Creador, tienda y mentor | #298 | 🔀 | Que quepan con tu escala de GUI |
| T42 | Objetos con icono nuevo | #298 | 🔀 | Si alguno no te convence, dímelo o cámbialo: están en `textures/item/` |
| T43 | El Palacio | #299 | 🔀 | Tras vencer a Meruem, o con `/hxh isla palacio`. ¿Impresiona al llegar? ¿Se arrodillan los Guardianes? |
| T44 | El Primero | #299 | 🔀 | ¿Se entiende que no se puede ganar, o parece un fallo? ¿Dura lo justo? |
| T45 | Renacer | #299 | 🔀 | Compara antes y después con la tabla del guion. `/hxh renacer restaurar` lo deshace |
| T46 | Las tres habilidades natas | #299 | 🔀 | `/hxh nata` deja elegir otra vez. ¿Alguna se queda corta o se pasa? |
| T47 | Pulso perfecto con retraso | #299 | 🔀 | En un servidor: ¿el aro y el golpe van a la vez? |
| T48 | Volver a subir | #299 | 🔀 | ¿Se hace pesado hasta el nivel de antes? |
| T49 | Objetos que piden rango | #299 | 🔀 | Recién renacido, con un talismán o una Esencia de Nen |
| T50 | Creador de Hatsus nuevo | #300 | 🔀 | ¿Se entiende sin explicaciones? ¿Cabe con tu escala de GUI? ¿Se ve bien tu personaje? |
| T51 | Lo que enseña el escenario | #300 | 🔀 | Guarda una técnica y lánzala: ¿se parece a lo que habías visto? |
| T52 | Hatsus propios canalizados | #300 | 🔀 | Ahora van a un golpe cada medio segundo. Con daño 4 y coste 20 son 14 de daño y 60 de aura por segundo. ¿Se quedan cortos? |
| T53 | Francotirador al cargar | #300 | 🔀 | Te tiene que dejar clavado mientras cargas |
| T54 | Illumi, Hisoka y Razor | #301 | 🔀 | ¿Da tiempo a leer el aviso y apartarse? ¿Cuántos intentos te ha costado cada uno? |
| T55 | Devolver el balón a Razor | #301 | 🔀 | Pégale al balón cuando te llegue. ¿Sale con naturalidad? |
| T56 | Shaiapouf, Uvogin y Neferpitou | #301 | 🔀 | ¿Entiendes sin que te lo expliquen que Pouf se sabe tu postura y que Uvogin se estampa? |
| T57 | Meruem | #301 | 🔀 | ¿Se siente como el jefe final? ¿La última fase es justa? |
| T58 | Máximo poder en Pórpora | #301 | 🔀 | Con tu equipo de verdad. El bot no usa Hatsus, así que ahí los números dicen poco |
| T59 | Arenas que no se rompen | #301 | 🔀 | Prueba lo más bestia que tengas. Si algo hace un agujero, dime qué técnica |
| T60 | Perder y volver | #301 | 🔀 | ¿Vuelves a tu sitio, con la vida llena y la carta? Prueba también a salir del juego a mitad |
| T61 | Cartas contra un jefe | #302 | 🔀 | Muro, Espejo, Aliento y Fénix. ¿Ayudan sin ganarte el combate? ¿Dos por combate es poco o mucho? |
| T62 | Cartas para el camino | #302 | 🔀 | Imán, Taller, Bolsa, Banquete, Santuario. ¿Cuáles usarías de verdad? |
| T63 | Soldados de Humo y Guardián Prestado | #302 | 🔀 | ¿Pelean bien a tu lado? ¿Estorban? |
| T64 | El Libro como álbum | #302 | 🔀 | ¿Apetece llenarlo? ¿Se ve claro lo que te falta? |
| T65 | Pantallas de técnicas y personaje | #302 | 🔀 | Árbol, equipar, Mau, Shu, mentor y rol. ¿Se entiende qué pide cada cosa? |
| T66 | Pantallas de mundo | #302 | 🔀 | Teléfono, tablón, Ordenador, mafia, tienda, banco, Gacha, alquimia y Libro de Nen |
| T67 | Enemigos corrientes | #303 | 🔀 | ¿Molestan lo justo? `/nen addxp <n>` sube de nivel (6.400 es nivel 41 y 40.000, el 100). Prueba el mismo Matón en los tres |
| T68 | Recarga de cartas | #303 | 🔀 | ¿El Espejo cada 8 minutos es poco o mucho? ¿Se lee bien en el Libro cuánto falta? |
| T69 | Ritmo de la progresión | #303 | 🔀 | **Lo más importante.** ¿A qué nivel llegas en una tarde? ¿Se disfruta o se hace largo? |
| T70 | Tu partida de siempre | #303 | 🔀 | Los números nuevos entran solos. Si habías tocado la configuración, está al lado, terminada en `.anterior` |
| T71 | Jajanken sin espada que valga | #304 | 🔀 | ¿Sigue apeteciendo la Piedra? Con espada pega mucho menos que antes; a puño, algo más |
| T72 | Las que se mantienen | #304 | 🔀 | Palma, Onda, Nen Médico, Deme-chan, Escudo y Galería del Diablo. ¿Compensa quedarse con la tecla pulsada? |
| T73 | Dominar enemigos | #304 | 🔀 | Las dos agujas y Danza del Titiritero con un grupo. ¿Se nota que pelean para ti? |
| T74 | Desaparecer | #304 | 🔀 | Clon de Humo, Doble Falso y Texture Surprise. ¿Te dejan en paz de verdad? ¿Demasiado? |
| T75 | Copias | #304 | 🔀 | Copiar Objeto y Gallery Fake. ¿De 3 a 6 minutos es poco? ¿Echas de menos algo que no deje copiar? |
| T76 | El Cristal y la Lectura de Aura | #304 | 🔀 | Déjalo en un pasillo y espera. Y lee a un jefe antes de pegarle |
| T77 | Despiezar una vaca | #305 | 🔀 | Hierro, pedernal y palo: el cuchillo. Clic derecho en una vaca para marcarla, mátala y haz clic derecho en el cuerpo. ¿Se entiende sin explicarlo? |
| T78 | Los cinco minijuegos | #305 | 🔀 | **Lo más importante.** ¿Divierten a la décima vez? ¿Alguno es demasiado fácil o injusto? |
| T79 | Con qué matas | #305 | 🔀 | La misma presa a espada, a puño y con fuego. ¿Se nota y se entiende en la pantalla qué has estropeado? |
| T80 | Las seis alfas | #305 | 🔀 | Una por zona de Pórpora; o `/summon myhunterxh:alpha_tiger`. ¿Duran lo justo? ¿Da tiempo a ver venir los golpes? |
| T81 | El Cuaderno y los instintos | #305 | 🔀 | Clic derecho al aire con el cuchillo. ¿Apetece completarlo? |
| T82 | La forja | #305 | 🔀 | Clic derecho en la Forja de Nen. ¿Compensa frente a la netherita? |
| T83 | Registrar a una persona | #305 | 🔀 | Un Cazador Renegado, por ejemplo. ¿Se queda corto, está bien o es raro? |
| T84 | Cuerpos por todas partes | #305 | 🔀 | Caza un rato seguido. ¿Molestan? ¿Va peor el juego? |
| T85 | Encontrar un mineral | #306 | 🔀 | `/hxh prestigio 1` y busca Ecolita muy hondo, con Gyo. ¿Cuesta lo justo? ¿Se ve bien? |
| T86 | El disfraz | #306 | 🔀 | Con dos jugadores: que el que no ha renacido vea piedra corriente donde el otro ve la mena |
| T87 | Equipo del Cazador | #306 | 🔀 | Tecla U, o la banda de tu habilidad nata en la Tarjeta. ¿Se entiende? ¿Cabe con tu escala de GUI? |
| T88 | Los diez objetos | #306 | 🔀 | **Lo más importante.** `/hxh prestigio 5 equipo` te los da todos. ¿Cuáles usas de verdad y cuál sobra? |
| T89 | Doble salto | #306 | 🔀 | Botas ingrávidas. ¿Sale con naturalidad? ¿Molesta con los élitros? |
| T90 | El Ojo rastreador | #306 | 🔀 | ¿Ayuda o estorba en la pantalla? Se apaga desde su ficha |
| T91 | Morir con el Sello | #306 | 🔀 | Que vuelva cada cosa a su hueco, también con otros mods de inventario |
| T92 | Templar | #306 | 🔀 | Cuarta pestaña de la forja. ¿Se nota un +5? |
| T93 | La ofrenda | #306 | 🔀 | Con ★5, los jefes vencidos y una pieza A, vuelve al Palacio. ¿Apetece renacer otra vez? |
| T94 | Un paseo por el Continente | #307 | 🔀 | `/hxh continente` y un lugar. ¿Da sensación de grande y de peligro? ¿Va fluido? |
| T95 | Las Puertas desde el mar | #307 | 🔀 | `/hxh continente puertas`. ¿Impresionan? |
| T96 | Las nueve maravillas | #307 | 🔀 | `maravilla_…`. ¿Cuál se queda corta? |
| T97 | Una partida antigua | #307 | 🔀 | Que la isla siga igual y que el Continente salga alrededor |
| T98 | Renacer por segunda vez | #308 | 🔀 | `/hxh prestigio 2`. Al llegar a ★1, Netero avisa de lo que viene. ¿Queda claro cuál es la meta? |
| T99 | Las mafias con la semilla | #308 | 🔀 | `/hxh prestigio 2` y `/hxh capitulo 1`. ¿Se siente distinto o repetido? |
| T100 | El árbol | #308 | 🔀 | Planta la semilla, riégala cinco veces, coge un fruto. ¿Se entiende sin leer nada? |
| T101 | La isla que recuerda | #308 | 🔀 | ¿Un 10 % más por renacer se nota y no cansa? |
| T102 | Cruzar el mar | #308 | 🔀 | Del puerto a las Puertas en barco: unos cinco minutos. ¿Emociona o aburre? |
| T103 | La presión | #308 | 🔀 | `/hxh expedicion umbral`. ¿El aviso de arriba se entiende? ¿Agobia lo justo? |
| T104 | Las cinco guaridas | #308 | 🔀 | **Lo más importante.** `/hxh expedicion <distrito> guarida`. ¿Se sabe qué pide cada una? ¿Alguna es injusta? |
| T105 | El mapa del Continente | #308 | 🔀 | Rueda, arrastrar y pinchar un sitio. ¿Cabe con tu escala de GUI? ¿Da ganas de ir? |
| T106 | Cartas en un distrito | #308 | 🔀 | Antes de liberarlo no deben funcionar; después, sí |
| T107 | El tercer renacer | #308 | 🔀 | Con los cinco Alientos, en el Palacio |
| T108 | Una partida que ya había renacido | #308 | 🔀 | Que las mafias esperen con la semilla y no se pierda nada |
| T109 | Llamar a un instructor | #309 | 🔀 | ¿Llega andando sin que lo veas aparecer? ¿Se va bien a los cinco minutos? |
| T110 | Las seis lecciones | #309 | 🔀 | **Lo más importante de los instructores.** ¿Se entienden sin explicación? ¿El oro es difícil pero posible? |
| T111 | Pegarle a Gon hasta el final | #309 | 🔀 | Hinca la rodilla, no muere y no da experiencia |
| T112 | Vencer a un jefe y que te enseñe | #309 | 🔀 | Tras ganar a Hisoka o a Razor, su rama se puede aprender y sale en la agenda |
| T113 | Quien ya tenía partida | #309 | 🔀 | Que no se pierdan contactos ni técnicas aprendidas |
| T114 | Fundar el clan | #309, #319 | 🔀 | Con ★1. ¿4.000 Jenny es mucho, poco o lo justo? |
| T115 | Colocar un edificio | #309 | 🔀 | Se ve entero antes de pagar. Girar con la rueda. Que no se coma una casa tuya |
| T116 | Ver el pueblo | #309 | 🔀 | `/hxh clan pueblo 2`. ¿Da gusto mirarlo de día? ¿Y de noche, cada uno en su cama? |
| T117 | Convencer a alguien | #309 | 🔀 | ¿Se entiende qué le importa? ¿Dan ganas de tener más gente? |
| T118 | Dar clase a tu instructor | #309 | 🔀 | En el patio del dojo |
| T119 | Un examen y un encargo | #309 | 🔀 | Con `/hxh clan dia 1` vuelven. ¿Hacen gracia los informes? |
| T120 | Renacer con clan | #309 | 🔀 | Todo sigue en su sitio |
| T121 | El indicador de aura | #309 | 🔀 | ¿Se ve de un vistazo qué tienes puesto? ¿Molesta que el chat pase por encima? Con tu escala de interfaz |
| T122 | Que el Primero te dé la Brújula | #310 | 🔀 | Con tres renaceres, al volver al nivel 100. ¿Se entiende qué es? |
| T123 | Andar por el Sin Nombre | #310 | 🔀 | `/hxh sinnombre 6`. ¿Da ganas de seguir? ¿Va fluido volando entre comarcas? |
| T124 | Los ecos | #310 | 🔀 | **Con tus Hatsus**, a hondura 1, 5 y 10. ¿Desde cuándo cuesta de verdad? |
| T125 | Las cuatro grietas | #310 | 🔀 | `/hxh sinnombre grieta circle` (o `waves`, `hunt`, `memory`). ¿El haz se ve de lejos? |
| T126 | La Fila | #310 | 🔀 | **Lo más importante.** `/hxh sinnombre fila fila`. ¿Los favores cambian cómo juegas? ¿8 minutos es un buen oro? |
| T127 | La Fila torcida y la sin fin | #310 | 🔀 | ¿Las cargas se notan o fastidian? |
| T128 | Caer allí | #310 | 🔀 | Con cosas encima. No se pierde nada y te levantas en el ancla |
| T129 | Títulos, auras y trofeos | #310 | 🔀 | `/hxh sinnombre todo`. ¿El color se ve bien en Ren? ¿Los trofeos quedan bien en el pueblo? |
| T130 | Dos jugadores | #310 | 🔀 | Que cada uno vea su grieta, y el aura y el título del otro (el aura en 3D de los demás no se veía hasta ahora) |
| T131 | Ojos encendidos | #311 | 🔀 | `/hxh nata` y elegirla. ¿Compensa la vida que cuesta? ¿Se ven los ojos desde fuera? |
| T132 | Mano ladrona | #311 | 🔀 | Bajarle la vida a un enemigo de Nen y pulsar J mirándolo. Agachado + J roba otra vez. ¿Se entiende? |
| T133 | Hilo de vida | #311 | 🔀 | Con un lobo o con otro jugador. ¿El nudo salva cuando toca? |
| T134 | Sangre de asesino | #311 | 🔀 | Golpear por la espalda a quien no te ha visto. ¿El aviso se nota? |
| T135 | El espejo | #311 | 🔀 | `/hxh prestigio 5`, Equipo del Cazador, El espejo |
| T136 | Posturas de reposo | #311 | 🔀 | Quedarse quieto. ¿Tardan demasiado en salir? ¿Molestan? |
| T137 | Dos usos de Shu | #311 | 🔀 | Un pico con Veta y Fortuna a la vez |
| T138 | Estelas y firma, con dos jugadores | #311 | 🔀 | Que el otro las vea |
| T139 | Los cinco preparados | #312 | 🔀 | ¿Se nota cada uno? ¿Cinco minutos es buen rato? ¿Se entiende el disco de la derecha? |
| T140 | Vendas de ligamento | #312 | 🔀 | Un Hatsu de otro tipo, con y sin su venda: mirar el coste en la barra |
| T141 | Una estatua en el árbol de Hatsus | #312 | 🔀 | Llevarla encima y aprender sin los usos. ¿El precio (1.000, 3.000 y 8.000) está bien? |
| T142 | Regalar una seda | #312 | 🔀 | A un instructor de ese tipo |
| T143 | Despertar a una Calamidad | #312 | 🔀 | **Lo más importante.** Con su Aliento en la mano, en el altar de una guarida ya superada. ¿Es difícil de verdad? ¿El premio compensa? |
| T144 | La Mesa con pestañas | #312 | 🔀 | Que se encuentre todo |
| T145 | Seguir la guía del clan | #313 | 🔀 | **Lo más importante.** Un rato haciendo solo lo que dice la Sede. ¿Se entiende siempre qué toca y por qué? |
| T146 | Reclutar | #313 | 🔀 | Que se vea qué pide cada persona. Ir sin algo y convencerla con dinero |
| T147 | No tocar los oficios | #313 | 🔀 | Que nadie se quede sin hacer nada habiendo un puesto, y que lo elegido a mano no se mueva |
| T148 | El pueblo creciendo | #313 | 🔀 | Hoguera, caminos y farolas entre edificios. ¿Es bonito? |
| T149 | Romper algo del pueblo | #313 | 🔀 | Un yunque o una cama: tienen que reponerlo |
| T150 | Tus Hatsus de antes | #314 | 🔀 | **Lo más importante.** Los que ya tenías pegan distinto. ¿Siguen valiendo la pena? |
| T151 | Lo que enseña cada Calamidad | #314 | 🔀 | Semilla, Eco, Marca, Coraza y Pacto de sangre. `/hxh expedicion` para llegar antes |
| T152 | Los candados del Creador | #314 | 🔀 | Que se entienda qué falta y quién lo enseña, sin destripar la historia antes de tiempo |
| T153 | El voto | #314 | 🔀 | `/hxh voto`. Las mafias con tres Hatsus tuyos y la nata: ¿reto o castigo? |
| T154 | Cumplir el voto | #314 | 🔀 | Comer el fruto: vuelve todo, y el título está en El espejo |
| T155 | Pintar la túnica | #314 | 🔀 | `/hxh tunica`. ¿Es fácil? ¿Echas en falta alguna herramienta? |
| T156 | La túnica en movimiento | #314 | 🔀 | Andar, correr, nadar, montar, planear, agacharse y lanzar técnicas. Que nada atraviese la tela |
| T157 | Que la vean los demás | #314 | 🔀 | Con otra persona: que vea tu diseño, y los cambios al momento |
| T158 | Las pegatinas | #314 | 🔀 | Que salgan las hazañas de antes, y colocarlas arrastrando |
| T159 | Esconder la armadura | #314 | 🔀 | Con y sin túnica. La protección tiene que ser la misma |
| T160 | La Llamada | #315 | 🔀 | `/hxh expedicion fraguas puerta`. ¿Da tiempo a ver la serie y a contestarla? Fallar a propósito también |
| T161 | La presión de las Fraguas | #315 | 🔀 | Cambiar de postura antes de la costra. ¿Se entiende sin leer nada? |
| T162 | La presión del Mar Colgante | #315 | 🔀 | Aguantar con el En puesto: mientras tanto no recuperas aura. ¿Agobia? |
| T163 | La presión de la Tierra Viva | #315 | 🔀 | Quieto en cada latido. ¿Se oye venir? |
| T164 | Buscar recuerdos | #315 | 🔀 | Con el mapa y el sonido. Cinco de siete por distrito: ¿se hace largo? |
| T165 | Las corrientes | #315 | 🔀 | **Lo que menos seguro tengo.** Entrar desde el agua, subir y caer en la isla |
| T166 | Tizne, Numa y Nana | #315 | 🔀 | `/hxh expedicion <distrito> guarida`. ¿Difíciles o injustas? |
| T167 | Despertar a las tres | #315 | 🔀 | Con su Aliento en la mano, en su altar |
| T168 | La cuerda de nudos | #315 | 🔀 | Llevarla encima, abrir el mapa y viajar desde cualquier sitio del Continente |
| T169 | Beyra y el cuarto renacer | #315 | 🔀 | `/hxh expedicion tierra_viva fin`, la Boca, la pregunta y el Palacio. Y volver luego a la Boca |
| T170 | Brasa, Reflejo y Compás | #315 | 🔀 | Las tres en el Creador. ¿El Compás se oye? |
| T171 | El clan con tu túnica | #315 | 🔀 | Vestuario → Qué se ve → La gente de tu clan. Trabajando, sentados y durmiendo |
| T172 | Fundirse y separarse | #317 | 🔀 | `/hxh fusion dragon` y la J. ¿Se entiende la barra? Agachado y J, la ficha. `/hxh fusion fuera` para quitarlo |
| T173 | Los golpes de todas | #317 | 🔀 | Clic, clic mantenido, clic derecho mantenido y soltar, 6 dos veces, y Espacio contra una pared en el aire |
| T174 | Las nueve parejas | #317 | 🔀 | Fenix, kukulkan, kraken, bloop, dragon, grifo, cerbero, hidra y pegaso. ¿Cuál aburre? ¿Cuál no se entiende? |
| T175 | El choque de ráfagas | #317 | 🔀 | Contra Hisoka o Neferpitou cuando sueltan la suya. Clic al compás del aro |
| T176 | Tres segundos parados | #317 | 🔀 | `/hxh fusion pegaso` y el 5. ¿Se ve bien el gris? ¿Da tiempo a colocarse? |
| T177 | Dos jugadores fundidos | #317 | 🔀 | Que se vean los efectos del otro, y el choque entre los dos |
| T178 | Las posturas, de oído | #318 | 🔀 | X, R, K, Y, Z, C, N y G. ¿Se distinguen sin mirar? ¿Alguna cansa o suena demasiado fuerte? |
| T179 | La voz de cada tipo | #318 | 🔀 | Hatsus de los seis tipos. ¿Tapa el sonido de la propia técnica? |
| T180 | La forma híbrida, de oído | #318 | 🔀 | Fundirse, los tres golpes, la ráfaga y el golpe pesado. Que la ráfaga no parezca una metralleta |
| T181 | La prueba de ★2 | #319 | 🔀 | `/hxh estrella 1` y ábrela desde la Tarjeta, en Hazañas. ¿Se hace sola jugando o parece una lista de tareas? |
| T182 | La prueba de ★3 | #319 | 🔀 | `/hxh estrella 2`. ¿10 especies, 80 usos y el piso 15 cansan? |
| T183 | La segunda vida | #319 | 🔀 | `/hxh prestigio 1` y llegar a ★3. ¿Se nota más corta? El Primero espera con ★4 |
| T184 | Mauro llega | #319 | 🔀 | Planta el estandarte y mira la hoguera. ¿Se entiende qué hay que enseñarle? |
| T185 | Los trucos de Mauro | #319 | 🔀 | Sobre todo el Rastro (agáchate y usa el cuchillo) y el Cebo. ¿Se nota cada uno? |
| T186 | Venderle piezas | #319 | 🔀 | Hasta 20 al día. ¿Compensa frente a guardarlas? |
| T187 | El Pabellón de Caza | #319 | 🔀 | `/hxh clan pueblo 2` |
| T188 | Encontrar el Coliseo | #319 | 🔀 | Teléfono, pestaña Coliseo, y andando. En un mundo viejo también. ¿Está en buen sitio? |
| T189 | Pelear dentro | #319 | 🔀 | Subir en el ascensor, los pisos 5 y 15, y perder a propósito: sales con media vida |
| T190 | El viaje rápido | #319 | 🔀 | Ir, volver al mismo sitio y la espera. Con cuatro victorias seguidas no hay espera |
| T191 | La túnica de Gon | #319 | 🔀 | Al llegar a ★1. Las tres pegatinas nuevas |
| T192 | Los tres ritmos | #319 | 🔀 | Mods → MyHunterXH → Configuración, o `/hxh ritmo` |
| T193 | Dominar un Hatsu | #320 | 🔀 | En el loadout (H), lo que da y lo que falta. A nivel 5, el coste de la barra en verde y a 0. Morir no baja nada |
| T194 | La prueba que cede | #320 | 🔀 | En Hazañas, con más experiencia de la que pide la estrella: qué se perdona y con cuánta la siguiente |
| T195 | El buscador del Libro | #320 | 🔀 | Escribir «talisman», «cadena» o «coliseo». Las teclas y la cruz de borrar |
| T196 | Una casa tranquila | #320 | 🔀 | Varias noches en casa y en la aldea del clan sin que salga nadie dentro |
| T197 | La 0.7.0 en la 1.21.1 | #321 | 🔀 | Mundo nuevo, con GeckoLib para la 1.21.1. Vale lo pendiente de arriba: no hay que probarlo dos veces |
| T198 | El In | #322 | 🔀 | Con la I, contra alguien que no te haya visto: que se quede buscando. Contra quien ya va a por ti: que diga que no se gasta |
| T199 | La punzada | #322 | 🔀 | Hisoka, Illumi y Pouf. Si da tiempo a encender el Gyo, y si se nota de qué lado viene |
| T200 | El Gyo a tiempo | #322 | 🔀 | Encenderlo nada más notar la punzada: el jefe se queda abierto |
| T201 | El Gyo de 8 y 10 segundos | #322 | 🔀 | En general, y los sellos de la Selva Muda: esperan mientras se recarga |
| T202 | Enemigos que esconden | #322 | 🔀 | Cazador Renegado, Asesino a Sueldo y Vidente de Pórpora. Que no cansen |
| T203 | El doble | #322 | 🔀 | Con Manipulador o Especialista, lanzar con In mientras te persiguen |
| T204 | *Lo que no ves* | #322 | 🔀 | La lección de Hisoka |
| T205 | In entre jugadores | #322 | 🔀 | Con otra persona: que no vea tu Hatsu sin Gyo y que su barrera no lo devuelva |
| T206 | El choque contra un jefe | #323 | 🔀 | `/hxh choque` en mitad del combate, con un Hatsu cargándose. ¿Da tiempo a soltar? ¿El compás es cómodo? |
| T207 | Perder y empatar | #323 | 🔀 | Dejar pasar los aros, y acertar tres. ¿Duele lo justo? |
| T208 | Los rivales que cargan | #323 | 🔀 | Un instructor enfadado o el Coliseo a partir del piso 200. Salir del círculo a tiempo, y chocar |
| T209 | El choque entre jugadores | #323 | 🔀 | Con otra persona, los dos cargando y mirándoos |
| T210 | Los sonidos del choque | #323 | 🔀 | Soltar, empezar, cada compás y el final |
| T211 | Encadenar golpes en el Coliseo | #323 | 🔀 | Que el rival se plante y entre si no le dejas pegar |
| T212 | Las siete combinaciones | #324 | 🔀 | Con Hatsus de verdad: Nova de Escarcha y un golpe, Bola de Nen y Onda de Nen, lluvia y Palma del Rayo. ¿Se entiende qué ha pasado? |
| T213 | Combinar contra un jefe | #324 | 🔀 | Que ayude sin ser obligatorio |
| T214 | El elemento de cada Hatsu | #324 | 🔀 | En el loadout (H) y en el Libro de Nen, capítulo «Elementos» |
| T215 | Ir en grupo | #324 | 🔀 | Con otra persona: invitar desde el Teléfono, veros a la izquierda y probar a pegaros |
| T216 | Un encargo entre dos | #324 | 🔀 | Compartirlo desde el Teléfono y que os cuente a los dos |
| T217 | Un capítulo en compañía | #324 | 🔀 | «El cuerpo vacío» o «La caravana» entre dos. ¿Aguantan lo justo? |
| T218 | Un duelo | #324 | 🔀 | `/nenduel`: que nadie muera y que el círculo se vea |
| T219 | Un suceso, sin buscarlo | #325 | 🔀 | Jugar normal hasta que salga uno. ¿El aviso molesta o apetece? ¿Queda muy lejos? |
| T220 | La presa enorme | #325 | 🔀 | `/hxh suceso prey`. Que se vea venir la embestida, y despiezarla después |
| T221 | La caravana | #325 | 🔀 | `/hxh suceso caravan`. ¿Da tiempo a salvarla? Comprarle luego a mitad de precio |
| T222 | Se busca | #325 | 🔀 | `/hxh suceso wanted`. ¿Más duro que los de siempre, pero sin pasarse? |
| T223 | La roca del cielo | #325 | 🔀 | `/hxh suceso rock`. Picarla y ver que al irse no deja agujero |
| T224 | Lo que se dice de ti | #325 | 🔀 | `/hxh rumor mal` y `bien`: precios, tablón y cómo reacciona la gente |
| T225 | La gente huye | #325 | 🔀 | Pelear en una aldea con gente cerca, y lanzar Hatsus: que no les den |
| T226 | Alguien va contigo | #325 | 🔀 | `/hxh clan contigo emitter`, o desde su ficha. Andar, correr, nadar y subir montañas: ¿estorba o se pierde? |
| T227 | Pelear a su lado | #325 | 🔀 | ¿Se nota que ayuda, sin quitarte la pelea? El último golpe es siempre tuyo |
| T228 | Lo suyo | #325 | 🔀 | Probar los seis tipos. Con alguien Transmutador, combinar con tu rayo |
| T229 | Que no pueda más | #325 | 🔀 | Dejar que le peguen hasta que se vaya a casa, y ver que la mochila sigue |
| T230 | Entrar donde no puede | #325 | 🔀 | Un jefe, el Coliseo y la isla: que se aparte y vuelva al salir |
| T231 | Marcar con el cuchillo | #326 | 🔀 | Partida nueva: clic derecho en una vaca, cazarla y despiezarla, cuatro veces. ¿Se entiende, y dan ganas de tener el Gyo? |
| T232 | Marcar con el Gyo | #326 | 🔀 | Encenderlo y aguantarle la mirada a un animal hasta que se cierre el círculo. ¿Se ve bien? ¿Dos segundos es mucho o poco? ¿Se marca algo sin querer? |
| T233 | Marcar y atacar por sorpresa | #326 | 🔀 | Marcarla, pasar a Zetsu y atacar: el cuerpo dice que no te vio venir |
| T234 | Marca de manada | #326 | 🔀 | Aprenderla con Mauro y mirar a una vaca de un rebaño. Agachándote, solo esa |
| T235 | Apagar la Mau y el Shu | #327 | 🔀 | En sus pantallas, arriba a la derecha. Apagados, usar agachado un cofre o algo de otro mod. ¿Hace lo suyo? |
| T236 | Shu solo en armas | #327 | 🔀 | Agachado: comer, disparar un arco y abrir un cofre con la espada ya recubierta |
| T237 | Los gestos de la Mau | #327 | 🔀 | Con F5 y en primera persona. ¿Se nota cuál es cuál? ¿Alguno estorba al pelear? |
| T238 | El gesto del Shu | #327 | 🔀 | Recubrir una espada y atacar a medias: el golpe no espera |
| T239 | Muchos corazones | #327 | 🔀 | Con más de diez, y luego con más de veinte. ¿Se entiende el color? ¿Se lee el número? |
| T240 | El estandarte del clan | #327 | 🔀 | Hacer uno en el telar y elegirlo en la Sede. Mirar las fachadas y dentro de una casa. En un clan que ya existía, también |
| T241 | Te llama Gon | #327 | 🔀 | En una partida nueva, tras el examen. ¿Se ve bien quién es? ¿Tapa algo? ¿Da tiempo a leer? |
| T242 | Pasar de frase | #327 | 🔀 | Con Intro, en una conversación larga. ¿Estorba esa tecla? |
| T243 | Hablar en persona | #327 | 🔀 | Con alguien de la historia delante: no tiene que sonar el Teléfono |
| T244 | Hablar en mitad de algo | #327 | 🔀 | Con el inventario abierto cuando te hablan: al cerrarlo, sigue donde iba |
| T245 | Pestaña Mensajes | #327 | 🔀 | Volver a leer una conversación. También después de renacer |
| T246 | Las voces | #327 | 🔀 | ¿Gusta el soniquete al escribirse el texto, o cansa? ¿Y el timbre? |
| T247 | Un edificio en el mundo | #328 | 🔀 | `/locate structure myhunterxh:association_hq` y los demás, en una partida nueva. ¿Queda bien puesto? ¿Desentona alguno? |
| T248 | Entrar en todos | #328 | 🔀 | Subir al faro, a la torre del viento y a la Sede. ¿Se atasca alguien por el camino? |
| T249 | La historia en la guarida, el taller y la subasta | #328 | 🔀 | `/hxh capitulo 3`, `7` y `8`: tiene que empezar al entrar en la sala y caber la pelea |
| T250 | Una partida de antes | #328 | 🔀 | Abrir una que ya tuviera edificios: se quedan como estaban y el GPS los encuentra |
| T251 | Los bloques | #328 | 🔀 | ¿Gustan? ¿Alguno estaba mejor antes? Pórpora entera cambia de cara |
| T252 | El humo | #329 | 🔀 | Andar por el mundo hasta ver uno. ¿Se ve de lejos? ¿Salen muchos, pocos? |
| T253 | Un campamento | #329 | 🔀 | ¿Queda bien en el terreno? Al irse, ¿vuelve todo a como estaba? |
| T254 | Pelear contra diez | #329 | 🔀 | ¿Se nota que van por turnos? ¿Es difícil o es lioso? |
| T255 | Entrar a escondidas | #329 | 🔀 | En Zetsu, hasta el cofre y salir |
| T256 | Quien manda | #329 | 🔀 | Tumbar primero a quien manda la compañía: los heridos se rinden |
| T257 | El aura de un grupo | #329 | 🔀 | Con el Gyo, de lejos y con un monte en medio. ¿Se entiende el color? |
| T258 | El botín | #329 | 🔀 | ¿Compensa? ¿Es demasiado? |
| T259 | El puente | #329 | 🔀 | `/hxh lugar puente`. ¿Encaja con el río? ¿Se llega andando a las dos orillas? |
| T260 | Pagar | #329 | 🔀 | Hablar con cualquiera de la guardia, pagar y cruzar |
| T261 | Sin pagar | #329 | 🔀 | Entrar igual: seis segundos. ¿Da tiempo a salir? |
| T262 | Por debajo | #329 | 🔀 | En Zetsu, por la pasarela del puente, el desagüe de la fortaleza y el hueco del cuartel |
| T263 | La fortaleza y el cuartel | #329 | 🔀 | ¿Son difíciles o imposibles? ¿Va fluido con tanta gente? |
| T264 | Con buena reputación | #329 | 🔀 | 50 con la mafia o la Asociación: te curan, te dan algo y te ayudan |
| T265 | El bosque de bestias | #329 | 🔀 | `/hxh lugar bosque`. ¿Impone? ¿Se tumba a la alfa? |

---

## Diario

Lo más nuevo arriba. Una entrada por sesión de trabajo.

### 2026-12-26 — El diseño de las razas

- **Pedido por el autor:** los autómatas se mejoran por piezas, una tribu caníbal, un carnet y una mesa por raza, el control de sangre de los vampiros y un Hatsu que se despierta solo en todos los de una raza. Y dejar claro cómo se hará antes de crear nada.
- **Pedido después:** que las seis se mejoren por piezas como los autómatas, cada pieza con su pega, y un rayo que cuesta vida como Hatsu de los humanos.
- **Pedido también:** una montaña con un valle y una aldea industrial dentro, tres como mucho en el mundo. Propuesta en [`DISENO-LA-CALDERA.md`](DISENO-LA-CALDERA.md). Y saber qué decisiones quedan y dónde: [`DECISIONES.md`](DECISIONES.md).
- **Hecho:** [`DISENO-RAZAS.md`](DISENO-RAZAS.md), con bocetos de los carnets, las mesas y las formas. No hay código.
- **Propuesto, sin confirmar:** dos clases de forma (de viaje y de pelea), adelantar las piezas para que el carnet no salga vacío, y que solo los autómatas guarden lo que se quitan.

### 2026-12-26 — Los sitios con guardia (#329)

- **Arreglado de paso:** las alfas de Pórpora podían salir en el Continente y en las arenas de los jefes. Es de antes y dependía de la suerte: lo cazó el recorrido largo de la CI, donde una mató al jugador de prueba en la Tierra Viva. Lo vigila `HuntTests.alphasStayOnTheIsland`.
- **Hecho:** LU1 a LU6, la quinta fase del bloque. Con esta se acaba lo que no necesitaba decisiones.
- **Decidido:** son estructuras y no biomas. Un bioma nuevo pide más ordenador y choca con otros mods de terreno.
- **Decidido:** la gente no la pone el edificio, sino quien se acerca. Si no, el puente tendría siempre a los mismos.
- **Decidido:** con los salteadores no se habla. Si todos cobraran, daría igual quién tuviera el puente.
- **Decidido:** un golpe suelto se perdona. Muchos Hatsus dan en área.
- **Decidido:** solo en el mundo normal. Que haya gente en el Continente es la R10, sin confirmar.
- **Encontrado:** con buena reputación, la gente de un campamento dejaba de atacarte en mitad de la pelea.
- **Sin probar en juego:** T259–T265.

### 2026-12-26 — Los campamentos (#329)

- **Hecho:** CA1 a CA5, la cuarta fase del bloque.
- **Decidido:** por turnos. Doce pegando a la vez, o matan a cualquiera o hay que dejarlos en nada.
- **Decidido:** el color de un grupo sale de las mismas cuentas que el de una persona. Dos sistemas distintos acabarían diciendo cosas distintas.
- **Decidido:** el botín va con lo difícil que era para quien lo abre, y no con el tamaño del campamento. Volver con nivel 100 a por matones no es un negocio.
- **Decidido:** solo en el mundo normal. Que haya gente en el Continente es la R10, sin confirmar.
- **Sin probar en juego:** T252–T258.

### 2026-12-26 — Los edificios y los bloques de antes (#328)

- **Hecho:** ES1 a ES5, la tercera fase del bloque y la primera grande. Doce estructuras con doce piezas pasan a ser una de cada: el edificio lo dice su JSON y el plano no tiene nada de Minecraft.
- **No cambia lo que hacen:** misma gente, mismos bloques útiles, mismos biomas y la misma distancia entre ellos.
- **Decidido:** en una partida empezada no se toca lo que ya había salido. Derribar una guarida con alguien dentro no es una mejora.
- **Decidido:** si no hay sitio llano, no sale. Buscarlo puede hacer que el más cercano quede algo más lejos.
- **Encontrado:** los cofres de la guarida llevaban vacíos desde el principio.
- **Sin probar en juego:** T247–T251.

### 2026-12-26 — Las llamadas (#327)

- **Hecho:** LL1 a LL5, la segunda fase del bloque. Todo lo que se decía por el chat en la historia pasa por el mismo sitio: `story/Speech`.
- **No cambia ni una frase.** Solo cómo se cuentan.
- **Decidido:** no hay que descolgar. Una llamada que hay que coger, en mitad de una pelea, acaba perdida.
- **Decidido:** con una pantalla abierta, espera. Antes, lo dicho con el inventario abierto pasaba de largo.
- **Decidido:** lo que gritan los jefes en plena pelea sigue en el chat.
- **Arreglado de paso:** el examinador explicaba el examen con el test ya abierto delante. Ahora habla y luego se abre.
- **Pruebas:** `SpeechTests` lee los nombres del propio código: si alguien nuevo habla y no está en `Speaker`, la CI falla.
- **Sin probar en juego:** T241–T246.
- **El cuelgue al cerrar, arreglado:** volvió a salir en la CI y `ClosingWatch` dijo dónde. Al cerrar, `ChunkMap.processUnloads` no tiene límite de tiempo: el hilo principal da vueltas esperando un trozo a medio
  generar, y ese trozo lo necesita a él para terminar. `mixin/ClosingMixin` le pone el límite de un tick normal. `ServerSmokeTests.closingNeverSpins` lo repite siempre.

### 2026-12-26 — Interruptores, gestos, corazones y estandarte (#327)

- **Hecho:** AJ1 a AJ4, la primera de las once fases del bloque de razas y mundo.
- **Confirmado por el autor:** el orden (R12) y que un personaje de la aventura vea al jugador renacer (R2, que es la L1). Falta que confirme L2–L5 para construir esa escena.
- **Decidido:** la recarga de la Mau la sigue llevando el servidor, así que apagarla y encenderla no la acorta. Era lo que preocupaba al autor.
- **Decidido:** el gesto del Shu se corta si atacas. Una animación que frena un golpe es un castigo por usar el Shu.
- **Decidido:** el estandarte sale del telar de Minecraft, sin editor propio. Ya hay uno muy bueno, y quien lo hizo antes ya lo tiene. Elegirlo no lo gasta.
- **Arreglado:** la Mau también abría el cofre, el clic se perdía con la Mau recargando, el Shu no dejaba comer ni disparar agachado, y recubrir un arma con el Sello le quitaba lo permanente.
- **Pruebas:** `AdjustTests` (interruptores, qué admite Shu, corazones, de dónde cuelga cada estandarte) y `ClanTests.village`, que lo cambia en un pueblo entero.
- **Sin probar en juego:** T235–T240.

### 2026-12-26 — La marca de caza (#326)

- **Hecho:** MA1 a MA3, a partir de una idea del autor: marcar con el Gyo a la presa que se quiere, y más adelante en área. También es suyo el círculo que se va cerrando, para no marcar sin querer.
- **Decidido por el autor:** mientras no se tenga el Gyo se marca con el cuchillo, y el cuchillo solo da para cuatro presas. Así dan ganas de llegar al Gyo.
- **Decidido:** el gasto va en el despiece y no en la marca. Marcar y que se te escape no cuesta nada, y el cuchillo no se rompe con el cuarto cuerpo a medias.
- **Decidido:** las alfas, los colosos, las personas con Nen y las presas enormes dejan cuerpo sin marca. Perder un Warden por un olvido no enseña nada.
- **Decidido:** la marca de manada solo coge a la misma especie, y nadie pasa de seis marcas. Si cogiera todo, volvería la saturación que se quería evitar.
- **Cambia:** ya no basta con llevar el cuchillo encima, y el cuerpo es de quien marca, no de quien da el primer golpe.
- **Pruebas:** `HuntTests.gyoMarksWhatYouLookAt` y `aKnifeLastsFourPreys`, y la foto `caza-marca`.
- **Sin probar en juego:** T231–T234.
- **Del autor, sin construir:** un bloque grande sobre razas, el origen del personaje, escuadrones, lugares y pulido. Está [estructurado](PROPUESTA-RAZAS-Y-MUNDO.md) con doce decisiones. Confirmadas la R1 (se reinicia lo que la gente piensa, no las personas), la R3 y la R5.

### 2026-12-26 — Alguien de tu clan va contigo (#325)

- **Hecho:** AC1 a AC4. Va en el mismo PR que el mundo que se mueve.
- **Decidido:** pega una parte de lo que pegas tú y no remata nunca. Así ayuda a cualquier nivel, no hace falta equiparla y no se puede dejar cazando sola.
- **Decidido:** pide licencia de Cazador. Le da un motivo a presentar a tu gente al examen.
- **Decidido:** otra persona cubre su puesto. Si no, llevarse a quien construye dejaría el clan parado.
- **Decidido:** no entra donde pelear es cosa tuya: jefes, Coliseo, examen y combates de la historia.
- **Pruebas:** `EscortTests` (cuánto pega, que no remate, que no muera, los seis tipos, lo que aprende, la mochila y el puesto), y tres fotos.
- **Arreglado en la caza,** a raíz de una pregunta del autor: el tope de doce cuerpos juntos no contaba para las personas con Nen, y al llegar a él se perdía el cuerpo nuevo. `HuntTests.theGroundDoesNotFillUp` lo vigila.
- **Sin probar en juego:** T226–T230.

### 2026-12-26 — Un mundo que se mueve (#325)

- **Hecho:** MV1 a MV4.
- **Decidido:** un suceso no existe hasta que alguien se acerca, y se recoge al irse. No deja a nadie suelto por el mundo ni se guarda en el disco.
- **Decidido:** el asalto a la caravana empieza al llegar, y lo que aguanta quien vende se cuenta en golpes. Así siempre se llega a tiempo, a cualquier nivel.
- **Decidido:** la roca se posa encima del suelo, sin cráter. Al deshacerse se lleva solo sus bloques.
- **Decidido:** ningún Hatsu apunta a quien no pelea. Con lo que se dice de ti en juego, darles sin querer sería injusto.
- **Pruebas:** `HappeningTests` (los cuatro de principio a fin, que no quede nada, los precios y la gente), y ocho fotos.
- **Sin probar en juego:** T219–T225.

### 2026-12-26 — Jugar con amigos (#324)

- **Hecho:** JA1 a JA4. Va en el mismo PR que los elementos.
- **Se adelanta a la 8:** los textos de la bestia que habla son historia y los confirma el autor. Queda el [borrador](GUION-BESTIAS.md), con cinco preguntas (B1–B5).
- **Decidido:** ir en grupo da para más, pero nadie pega más fuerte. Los jefes, el Coliseo, el examen y las guaridas siguen siendo de una sola persona: ahí se sube de estrella.
- **Decidido:** quien acompaña en la historia y va por otro capítulo ayuda, pero no se le adelanta nada.
- **Quitado:** `/guild`. No se guardaba y no hacía nada más que apuntar nombres.
- **Pruebas:** `PartyTests` (formarlo, no hacerse daño, repartir y el duelo), `StoryGameTests.companyFightsToo` (un capítulo entre cuatro) y grupo y duelo entre dos clientes de verdad en `ConnectedCheck`.
- **Sin probar en juego:** T215–T218.

### 2026-12-26 — Lo que llevas encima (#324)

- **Hecho:** EL1 a EL3. Veinticinco Hatsus llevan elemento, y los del Creador.
- **Decidido:** una combinación hace un daño fijo que crece con el aura, y cada enemigo aguanta una cada cuatro segundos. Así acompaña a los Hatsus y no los sustituye.
- **Decidido:** ni la forma híbrida combina ni los enemigos lo hacen contra ti. Entre jugadores, sí.
- **Pruebas:** `ElementTests` (la tabla, las siete y que los Hatsus lo lleven de verdad) y `HatsuTests` (lo que un Hatsu dice que deja, lo deja).
- **Sin probar en juego:** T212–T214.

### 2026-12-26 — Dos que se cruzan (#323)

- **Pedido por el autor:** el choque de Hatsus, y al acabar, las propuestas 7 a 11. Las razas y el creador de personaje se los está pensando.
- **Hecho:** KH1 a KH5.
- **Cambiado sobre la idea:** no choca con una bola que ya va volando: no se entendería cuándo toca soltar. Choca cuando los dos sueltan a la vez.
- **Encontrado de paso:** la CI de `main` falló una vez porque en el piso 5 del Coliseo el rival no llegaba a pegar. Era del juego: encadenando golpes, el empujón no lo dejaba acercarse. Ahora, si pasa dos segundos y
  medio sin acertar, aguanta los empujones hasta que acierta.
- **Y otro:** al acabar un choque, también el de la forma híbrida, lo que el jefe tenía a punto de caer caía sin avisar. Ahora vuelve a avisar.
- **Pruebas:** `ClashTests` (el compás, dos personas, un rival y cuándo no se choca), `ClashCheck` (los nueve ataques de jefe: ganar, perder y empatar) y un choque entre dos clientes de verdad en `ConnectedCheck`.
- **Sin probar en juego:** T206–T211.

### 2026-12-26 — Lo que ves puede ser mentira (#322)

- **Pedido por el autor:** el In y el Gyo, la propuesta 5 de la comparativa.
- **Hecho:** O1 a O5.
- **Decidido por mi cuenta, por confirmar:** I1 a I4 del [diseño](DISENO-IN-GYO.md#lo-que-decides-tú).
- **Encontrado de paso:** los sellos de la Selva Muda pedían 16 segundos de Gyo y duraba 15, así que sin Percepción no se encendían nunca. Ahora esperan mientras se recarga.
- **Pruebas:** `InTests` y `ExpeditionTests.aSealWaitsForTheGyo`. `BossCheck` enciende el Gyo al notar la punzada, y falla si aun así se come lo escondido.
- **Pedido por el autor:** comprobarlo todo antes de publicar, para que la 1.21.1 quede igual o mejor que la 1.21.4 (V5).
- **El hueco que quedaba:** en una partida de un jugador Minecraft no escribe los mensajes entre el juego y el servidor, así que los 87 del mod no los había probado nadie, tampoco en la 1.21.4. Ahora cada
  uno se escribe y se vuelve a leer con datos inventados (`WireTests`) y también en las pruebas del cliente (`network/Wire`), y la CI mete a dos clientes de verdad en un servidor con el `.jar` (`client/dev/ConnectedCheck`).
- **Al viajar lejos se espera quieto a que aparezca el terreno** (`client/GroundWait`), que es lo que hacen las versiones de después.
- **Lo que ha salido al comprobarlo:** los 87 mensajes llegan bien, y dos personas en un servidor se ven, se pegan, pelean con un jefe, viajan y vuelven sin perder nada. Los nombres largos del Continente
  salían cortados por los lados (`client/hud/TitleFit`), y el viaje al despertar en el Palacio no esperaba al terreno.
- **El polen escondido de Pouf podía caerte encima sin avisar:** si al soltarlo te quedaba un poco de Gyo, no había punzada, el Gyo se apagaba y la nube ya no se veía. Ahora lo que has visto lo sigues viendo, y si
  no puedes mirar va a la vista (`InTests.whatYouSawStaysInSight`). Vale también para Hisoka, Illumi y los enemigos corrientes.
- **Tres fallos eran del jugador de prueba:** tomaba por nueva una zona ya marcada, se quedaba parado delante en vez de rodearla, y entre un seto y la nube cambiaba de salida a cada paso y no salía. Los límites siguen iguales.
- **Con otros mods:** Sodium pide NeoForge 21.1.262. El mod se compila con esa, y el `.jar` se sigue probando en la 21.1.213.
  Con ellos puestos, la mena no se veía a través de la roca: pintan más tarde lo que va al búfer compartido. Ahora lleva el suyo. El resto de las fotos sale igual.
- **El cuelgue al cerrar no es del mod:** un servidor y un cliente se quedaron en «Saving worlds». Se abrieron y cerraron 563 mundos, la mitad sin el mod ni GeckoLib, y el único que se colgó fue uno sin ellos (1 de 178, generando
  terreno justo antes de cerrar). Minecraft espera para siempre a soltar un trozo de terreno que se quedó a medias (`ChunkMap.scheduleUnload`). Si vuelve a pasar en la CI, `ClosingWatch` dice dónde. *(Arreglado en #327.)*
- **Sin explicar:** Pap le dio cinco veces a quien esquiva en una partida larga, y en las siguientes, ninguna. Si vuelve a pasar, la línea `ALIENTO … golpes` dice con qué y desde dónde.
- **Sin probar en juego:** T198–T205.

### 2026-12-26 — A la 1.21.1 (#321)

- **Pedido por el autor:** bajar a la 1.21.1 con la versión 0.7.0 y que no se quede nada sin portar.
- **Hecho:** V1 a V4.
- **Lo que cambia para quien juega:** nada de reglas ni de números. Un árbol del Continente cambia de madera, porque el roble pálido no existe en la 1.21.1.
- **Mundos:** uno de la 1.21.4 no se abre en la 1.21.1.
- **Encontrado al comparar las fotos:** en un mundo plano, el Coliseo se levantaba en lo alto de un cerro de cien bloques. La 1.21.1 dice siempre que el mar está a 63, sea como sea el mundo. Arreglado, y la prueba lo mira.
- **Encontrado al comparar los números:** contra Numa, el jugador de prueba perdía en 5 segundos sin recibir un golpe. Venía de la corriente que sube a las islas, y la 1.21.1 conserva la velocidad al viajar:
  seguía subiendo hasta salirse de la guarida. Ahora se llega quieto a cualquier sitio, como en la 1.21.4.
- **Buscándolo salió otro:** las versiones de después esperan a que tu cliente tenga el terreno; la 1.21.1 no. Todos los viajes largos pasan ahora por `dimension/Landing`, que carga antes lo que se va a pisar y lo
  sostiene diez segundos, y hay una prueba de ello. *(Corregido en #322: la caída del mundo solo le pasaba a la cámara de las fotos de la CI. A quien juega, el servidor lo devuelve a su sitio.)*
- **En estudio:** una pasada de la CI se quedó diez minutos en «Guardando mundo» al salir recién llegado a Tierra Viva. No se ha repetido. La CI entra y sale ahora seis veces del Continente
  con el terreno a medias y, si vuelve a pasar, dice en qué está parado.
- **Repaso final:** los 188 registros, los 4.169 textos de cada idioma, las 50 recetas, el botín, las estructuras y los 594 ajustes son los mismos en las dos versiones. Faltaba probar el `.jar` que se descarga
  la gente: la CI lo instala ahora en un NeoForge recién puesto, en un mundo normal, y busca y genera las quince estructuras de los biomas de Minecraft.
- **Las fotos del Continente** pedían ver a 12 chunks sin avisar al servidor, que mandaba 4: siempre habían salido recortadas. Ahora avisan, y fallan si falta terreno.
- **Pedido por el autor:** publicar también la 0.7.0. El [texto](versiones/0.7.0.md) está listo; publicarla solo lo puede hacer su cuenta.
- **Sin probar en juego:** T197.

### 2026-12-25 — Menos peajes (#320)

- **Pedido por el autor:** empezar por las propuestas pequeñas de la [comparativa](COMPARATIVA-NAMHS.md); después, publicar lo que hay para la 1.21.4, bajar a la 1.21.1 y hacer el In y el Gyo.
- **Hecho:** X1 a X5.
- **Decidido por mi cuenta, por confirmar:** a nivel 3 un Hatsu llega más lejos y sus mejoras duran más; a nivel 5 sale gratis una vez por minuto; y fundar el clan no se perdona nunca, porque de ahí sale lo que viene después.
- **Encontrado de paso:** tres descripciones decían que ciertos objetos los sueltan enemigos que no los sueltan.
- **Pruebas:** `ComfortTests` y `StarTests.theTrialYields`. Ningún objeto del mod se puede quedar sin decir de dónde sale.
- **Medido:** los combates del Coliseo duran de 7 a 13 segundos y el rival ya llega a pegar ([`BALANCE.md`](../BALANCE.md) §14).
- **La versión 0.64.4 está lista, pero sin publicar:** las sesiones de Claude no pueden crear versiones en GitHub.
- **Sin probar en juego:** T193–T196.

### 2026-12-25 — El ritmo (#319)

- **Pedido por el autor:** frenar de ★1 a ★3 con cosas que hacer, adelantar el clan y la túnica, un experto en bestias en el clan, un solo Coliseo al que se viaje con el Teléfono y
  una segunda vida más corta. También, que los documentos lleven imágenes.
- **Decidido por el autor:** el diseño entero ([`DISENO-RITMO.md`](DISENO-RITMO.md)) y que el maestro de bestias se llame **Mauro**. La trama del primer renacer la ampliará el autor: de ella no hay
  nada en el juego.
- **Encontrado de paso:** el Coliseo no tenía edificio; perder en él te dejaba a un golpe de morir; los usos de un Hatsu se perdían al morir, así que las pruebas llevan su propia
  cuenta; y la segunda técnica de Illumi pedía ★2, justo la estrella que ahora pide dos técnicas.
- **Partidas que ya existen:** quien tenía una estrella la conserva, y el Coliseo se levanta también en mundos viejos.
- **Pruebas:** `StarTests`, `HuntmasterTests` y `ColiseumTests`. `ColiseumCheck` le busca sitio a la torre en un mundo nuevo, la compara con su plano, hace el viaje y pelea en cinco pisos.
- **Sin probar en juego:** T181–T192.

![El Coliseo: por fuera, el vestíbulo, un combate y el mostrador](img/coliseo.jpg)

### 2026-12-25 — El aura se oye (#318)

- **Pedido por el autor:** seguir, y decir qué queda.
- **Por qué esto:** de lo que queda, casi todo espera a Blockbench o al autor. Los sonidos no. Había ocho registrados desde el principio, sin archivo y sin que nadie los usara.
- **Hecho:** 29 sonidos en `art_templates/sounds/generar.py`, sin copiar audio de nadie, puestos en el juego en lugar de los de Minecraft. Nada de esto cambia el balance.
- **Pruebas:** `SoundTests` mira que cada sonido tenga archivo, esté en mono y lleve subtítulo en los dos idiomas, y que cada postura suene a lo suyo.
- **Sin oír:** están hechos mirando su espectrograma. El oído lo pone el autor, y cambiar uno es tocar su función y volver a generar.
- **De paso:** comentarios viejos que daban por pendientes cosas ya hechas (Despellejar, los Maus Quimera y la Mesa de Alquimia).
- **Sin probar en juego:** T178–T180.

### 2026-12-25 — Dos en uno (#317)

- **Pedido por el autor:** programar ya los ataques de la forma híbrida y dejar los modelos de Blockbench para más adelante.
- **Hecho:** Y3 y Y4 sin el cuerpo. Las nueve parejas con sus tres ataques, su poder, su remate y su movimiento, los golpes de todas, el choque de ráfagas, los cuatro estados,
  la barra y la ficha.
- **Roundabout:** se le cita de forma general en el README y en los créditos del mod, como se acordó. El mundo en gris del tiempo parado es un efecto propio, así que no hace falta
  citar aparte el de la burbuja: tiene otra licencia y no se ha copiado nada de él.
- **Lo que salió al jugarlo en la CI:** un zarpazo que se pasaba de largo, la lluvia del Dragón tapada por el techo, el peso que no llegaba a tirar al suelo y la cabeza suelta de la
  Hidra, que moría en la primera pared. Fundido tampoco se podían devolver los balones de Razor: ahora lo hacen los golpes y la ráfaga. Y contra un jefe, siete de las nueve parejas
  quitaban menos que la espada sola. Arreglado todo; los números, en `BALANCE.md` §25.
- **La vara de medir también fallaba:** a la espada no se le contaba lo que Neferpitou se cura y hay que volver a quitarle. Contra ella, fundirse parecía el doble de bueno, y no lo era.
- **Un fallo que ya estaba en el juego:** Illumi escondido en Zetsu se quedaba sin nada de aura y le entraba todo ocho veces más fuerte. Lo destapó el Bloop, que lo tumbó en veinte segundos.
  Ahora cuenta como aturdido.
- **Decidido por mi cuenta:** un minuto fundido quita casi lo mismo que las dos mejores técnicas y la espada juntas, y nunca más. Contra un jefe, de media, algo más que la espada sola.
- **Falta:** el modelo de cada bestia. Sin él no se elige al renacer, no hay bestia suelta (Y2) y la armonía no sube sola: se pone con el comando.
- **Sin probar en juego:** T172–T177.

### 2026-12-25 — Tres decisiones y un mod por dentro (#316)

- **Decidido por el autor:** el voto del tercer acto es para todo el mundo (D29), la forma híbrida **sustituye** a la habilidad nata (D30) y el mod de JoJo es
  Roundabout (D28).
- **Mirado:** Roundabout entero. Su licencia deja reutilizarlo citando a quien lo hizo, y el autor le ha escrito para darle las gracias. Se le citará de forma general cuando
  entre lo primero. La burbuja del tiempo parado es de otra persona y tiene licencia propia: se cita aparte.
- **Diseñado:** cinco golpes comunes, tres ataques por pareja (27), cuatro estados y cuatro efectos de pantalla sacados de Roundabout
  ([lista](DISENO-FORMA-HIBRIDA.md#los-ataques)). Aún no hay código.
- **Cambia el diseño:** la pareja es una nata más, con sus tres ajustes y su tecla. Hay choque de ráfagas, las reglas del Grifo también atan a quien las pone y las piezas
  tienen que verse bien en primera persona.
- **Pendiente:** el próximo bloque de ideas, que mandará más adelante.

### 2026-12-25 — Los que se quedaron (#315)

- **Hecho:** S1–S7, CH5 y V6. El cuarto acto entero, desde que se renace por tercera vez hasta que se puede hacer por cuarta.
- **Encontrado de paso:** con los recuerdos donde estaban, juntar cinco eran más de nueve mil bloques andando. Ahora son unos tres mil quinientos por distrito.
- **Decidido por mí:** Tizne, Numa y Nana también enseñan algo al Creador, pero son maneras de usar un Hatsu. No suben el tope de daño: ese lo dan las cinco de dentro.
- **Cambia:** el cuarto renacer pide el nombre del Primero en vez de una pieza de caza. A quien ya hubiera renacido cuatro veces no se le pide nada.
- **Añadido por mi cuenta:** la gente de tu clan puede llevar tu túnica, sin tus pegatinas. Era para representar al clan, y solo la llevaba quien juega.
- **Comprobado en la CI:** juega el acto entero, de la puerta de las Fraguas al cuarto renacer. Así salió que la mirada de Numa no se podía esquivar desde el
  borde: arreglado, y ahora la CI falla si una guarida da golpes inevitables. Los números, en `BALANCE.md` §24.
- **Diseñado, sin código:** la forma híbrida con una bestia Nen (bloque 19), en [`DISENO-FORMA-HIBRIDA.md`](DISENO-FORMA-HIBRIDA.md). Espera a los modelos y a D28 y D30.
- **Sin probar en juego:** T160–T171.

### 2026-12-25 — Tu túnica (#314)

- **Pedido por el autor:** un traje de cuerpo entero que pinte cada uno, que lo vea todo el mundo, con pegatinas ganadas y accesorios que se esconden. V1–V5.
- **Documento:** [`DISENO-TUNICA.md`](DISENO-TUNICA.md).
- **Decidido por mi cuenta:** la puede tener cualquiera con una Gema de Nen, sin esperar a fundar un clan, porque las primeras pegatinas salen de Greed Island. No da estadísticas.
- **Sin probar en juego:** T155–T159. Lo de verla entre dos jugadores no lo puede comprobar la CI.

### 2026-12-25 — Un voto y cinco maestras (#314)

- **Pedido por el autor:** que cada Calamidad mejore el Creador de Hatsus, y que el tercer acto empiece solo con lo elegido al renacer y tres Hatsus
  del Creador. CH1–CH4.
- **Lo que salió al mirar el Creador por dentro:** un solo proyectil con el daño al máximo quitaba más que la Rosa en Miniatura, por la cuarta parte del
  aura y la quinta de la recarga. Era lo contrario de lo pedido, así que se ha rehecho la cuenta. **Los Hatsus que ya estaban creados pegan distinto.**
- **Arreglado de paso:** el Impacto no hacía daño y la Cadena con «Un solo objetivo» no daba a nadie.
- **Decidido por mi cuenta, por confirmar:** el voto es para todo el mundo y se puede quitar en la configuración (D29); se cumple al comer el fruto; y
  qué enseña cada Calamidad.
- **Sin probar en juego:** T150–T154.

### 2026-12-25 — El clan se lleva solo (#313)

- **Pedido por el autor:** que reclutar sea fácil, que no haya problemas de trabajo y que la aldea se forme bien. L9–L12.
- **Cómo se ha depurado:** la CI juega sesenta días de clan **pulsando solo el botón de la guía**. Lo que encontró, y ya está arreglado:
  - El pueblo crecía sin levantar nunca el dojo: se gastaba lo ahorrado en lo barato. Ahora se ahorra para lo que toca.
  - Quien aprendía se iba de encargo y no aprendía. Ahora va en último lugar, y solo si no hay para los jornales.
  - Con el dojo antes que el mercado, el dinero se acababa. Ahora va antes lo que da dinero.
- **Ya no puede pasar:** que alguien pida algo que aún no se puede tener, que el pueblo entero se pare por falta de dinero, ni que haya gente sin
  oficio con un puesto libre.
- **El cuarto acto, a medias:** guion y diseño escritos, y los lugares de detrás de la Segunda Muralla ya construidos. **Siguen cerrados.**
- **Apuntado del mismo mensaje:** bloques 17 a 20 del plan. El Creador y las Calamidades va a continuación.
- **Decidido por mi cuenta, por confirmar:** las cifras de `BALANCE.md` §19 y D24–D27.
- **Sin probar en juego:** T145–T149.

### 2026-12-25 — Que todo lo que se vende sirva (#312)

- **Hecho:** Q1–Q5. Los mercaderes vendían **34 objetos que no hacían nada**, algunos a 6.000 Jenny. Ya no queda ninguno.
- **La regla:** el dinero compra tiempo y comodidad, no golpes más fuertes. Nada de esto hace falta para la historia.
- **La CI lo juega:** cinco Calamidades despiertas, cada una con quien reacciona a tiempo. Cifras en `BALANCE.md` §22.
- **Arreglado de paso:** la tienda de ceniza enseñaba con precio 0, y un botón de comprar que no hacía nada, los colores de aura que no se venden.
- **Lo cazó una foto:** la tienda decía de los trofeos de alfa que «no se fabrica nada» con ellos, y la Forja de Caza los pide desde la letra A. Otros
  diez objetos que se compran o se venden tampoco decían para qué sirven. Ya lo dicen todos, y la CI falla si alguno se queda sin explicación.
- **Decidido por mi cuenta, por confirmar:** D22 y D23, los precios de las estatuas y el premio de despertar a una Calamidad.
- **Sin probar en juego:** T139–T144.

### 2026-12-25 — Renacer con más variedad (#311)

- **Hecho:** R2 y R3, lo que quedaba del bloque del autor sin necesitar Blockbench. Las razas (R1) siguen esperando los modelos.
- **Siete de las ocho natas del guion.** Falta Cuerpo de quimera, que es un modelo.
- **Lo que deja cada renacer no pega más fuerte:** títulos, auras, posturas, estelas, un segundo uso de Shu en las herramientas y tu Hatsu con nombre a la vista.
- **Decidido por mi cuenta, por confirmar:** D21, y las cifras de `BALANCE.md` §21.
- **Sin probar en juego:** T131–T138.

### 2026-12-25 — El Sin Nombre (#310)

- **Hecho:** Z1–Z5. Es el último punto del bloque que pidió el autor: una dimensión para después de acabarlo todo.
- **Enemigos sin esperar a Blockbench:** son *ecos* de los que ya existen, en sombra y con los ojos encendidos. Por eso encajan en la historia: el sitio recuerda a quien has vencido.
- **Nada de lo que da pega más fuerte.** Se entra con el nivel al máximo y se sale con títulos, colores de aura, trofeos, fichas, cartas y minerales.
- **La Fila usa los mismos combates de jefe**, con otras condiciones (`BossTerms`): quien arregle un ataque lo arregla en los dos sitios.
- **La CI lo juega** (`EcoCheck`): doce ecos a cuatro honduras, caer, las cuatro grietas y la Fila entera. Cifras en `BALANCE.md` §20.
- **Decidido por mi cuenta, por confirmar:** D18 a D20, los precios y los tiempos de las medallas.
- **Sin probar en juego:** T122–T130.

### 2026-12-25 — Instructores, tu clan y el indicador de aura (#309)

- **Hecho:** I1–I6, L1–L8 y U6. Anotadas las razas y el lote de recompensas de prestigio (bloque 14), que esperan a Blockbench.
- **Catorce cosas que estaban mal** en los instructores, con su porqué, en [`DISENO-INSTRUCTORES.md`](DISENO-INSTRUCTORES.md). Las gordas: matar a Gon era la forma más rápida
  de subir de nivel, Meruem te lo presentaban como profesor antes de pisar la isla, y las ramas se podían aprender sin cumplir lo que pedían.
- **El clan adapta la aldea de Cari&Company** (repositorio Caricraft, del autor): el tablón, convencer a la gente, los oficios que se ven y se cuentan aparte, y las obras.
- **La CI lo juega**: las seis lecciones quieto y jugando, el pueblo entero a tres niveles andando a cada puesto, y sesenta días de economía. Cifras en `BALANCE.md` §18 y §19.
- **En pantalla, «clan» es el tuyo**; lo que se elige al crear el personaje pasa a llamarse *linaje*.
- **El indicador de aura** tiene un dibujo por técnica, tu vértice del hexágono y, con letras, qué llevas puesto y cuánto ganas o gastas. El chat pasa por encima en vez de taparlo.
- **Decidido por mi cuenta, por confirmar:** D16 y D17, el precio del clan, que un día suyo sean 20 minutos y que solo cuente contigo conectado.
- **Sin probar en juego:** T109–T121.

### 2026-12-25 — El tercer acto (#308)

- **Hecho:** C3–C9. Se juega entero: segundo renacer, mafias con la semilla, árbol, Pórpora que recuerda, Puertas, seis distritos, cinco guaridas y tercer renacer.
- **La meta se dice en cada paso**: el aviso de Netero, el objetivo del HUD («Alientos n/5»), la cabecera del mapa, cada guarida ganada y el Primero.
- **Sin entidades**: las Calamidades no se ven. Su guarida es el suelo que marca, el gas, el tirón, y el nombre en la barra de arriba.
- **La CI lo juega**: abre las Puertas, enciende sellos y pasa las cinco guaridas dos veces, quieto (tiene que perder) y reaccionando (tiene que ganar). Cifras en
  `BALANCE.md` §17.
- **Decidido por mi cuenta, por confirmar:** D13–D15, el 10 % más por renacer, que al morir en el Continente se vuelva al último faro, y que los frutos se puedan volver a coger.
- **Sin probar en juego:** T98–T108.

### 2026-12-24 — El mundo del Continente Oscuro (#307)

- **Hecho:** C1 y C2, y el guion de todo el tercer acto. Pórpora deja de acabarse en el mar: la rodean el Confín, seis distritos y otros tres detrás de la
  Segunda Muralla, casi 20 km de lado a lado.
- **Todavía no se llega jugando.** El mar te devuelve a la orilla hasta que esté la historia (C3–C9). Para verlo: `/hxh continente <lugar>`.
- **Vale en partidas ya empezadas**: la isla no cambia ni un bloque y el terreno nuevo sale donde aún no se hubiera generado.
- **Sin entidades**, como pediste: nada de bestias ni de personas hasta Blockbench.
- **La forma se dibujó fuera del juego** antes de meterla. La CI genera los 42 lugares en un servidor y los compara con sus planos.
- **Decidido por mi cuenta, por confirmar:** nombres de distritos y calamidades nuevas (D13), que no se rompan el Confín ni las guaridas, y que las maravillas y el
  terreno sí se puedan picar.
- **Sin probar en juego:** T94–T97.

### 2026-12-24 — Los minerales de cada renacer (#306)

- **Hecho:** N1–N4. Se renace hasta cinco veces, cada una con su mineral, dos objetos y un grado más de temple.
- **El Primero vuelve al Palacio** cuando te espera, sentado en su escalón. Te pide una pieza que no haya visto; nunca es a la fuerza.
- **Las vetas salen también en mundos que ya existían**: las pone el mod alrededor de quien reconoce el mineral, no el generador.
- **Los demás ven piedra**, y piedra es lo que sacan si la pican. La mena es igual de dura que la roca que la rodea.
- **Encontrado de paso:** la cabeza de la vaca salía cortada en la pantalla de despiece. Corregido.
- **Y algo más viejo:** con Gyo o En, la mena de Nen no se veía a través de la roca, aunque el mod lo prometía. Lo enseñó la foto de la CI. Corregido, y
  ahora la CI falla si vuelve a pasar.
- **Decidido por mi cuenta, por confirmar:** los objetos de comodidad no dan fuerza, que va toda en el temple (un 5 % por grado). Y dentro de la montaña
  del Palacio se puede picar por debajo de la altura 90, porque ahí está la Alborita.
- **Lo que no sé:** si buscar cada mineral se hace corto o largo. Los números salen del código, no de jugarlo (T85).
- **Sin probar en juego:** T85–T93.

### 2026-12-24 — La caza, construida (#305)

- **Hecho:** K1–K6. Cuerpos, cinco minijuegos, calidad de D a SS, 61 presas, cuaderno con estudios e instintos, seis alfas y la forja.
- **La nota la pone el servidor**, repitiendo la partida que has jugado. Nadie puede inventarse una pieza SS.
- **Los minijuegos están medidos con un robot**: quien juega perfecto saca siempre más de 90 y quien no toca nada, casi cero. Si divierten, solo
  lo sabes tú (T78).
- **Decidido por mi cuenta, por confirmar:** los animales corrientes solo dejan cuerpo si llevas un cuchillo; solo despieza quien cazó; y de la A en
  adelante la forja pide el objeto único de una alfa.
- **Cambia respecto al papel:** el punto de ficha es uno por alfa o coloso y uno por cada tres especies corrientes. A uno por especie salían 61
  puntos gratis.
- **Las alfas son animales de Minecraft agrandados** hasta que estén los modelos de Blockbench.
- **Sin probar en juego:** T77–T84.

### 2026-12-24 — La caza, los minerales y el Continente Oscuro, en papel (#305)

- **Pedido:** un mineral por cada renacer, Pórpora creciendo hasta el Continente Oscuro, y una caza con minijuegos en la que la calidad dependa del
  arma y de la presa.
- **Hecho:** el diseño entero, cinco láminas con las pantallas y el mapa, y los bloques K, N y X en el plan. **Sin código del juego todavía.**
- **Lo que une las tres ideas** ya estaba en el guion: el Primero te pide que vuelvas con algo que no haya visto. Esa pieza sale de la caza, y al
  ofrecerla aparece el mineral siguiente.
- **Encontrado de paso:** hoy solo se puede renacer una vez, así que lo primero de los minerales es hacerlo repetible.
- **Resuelve algo pendiente:** las garras, colmillos, pieles y alientos que las tiendas venden sin que sirvan para nada pasan a ser piezas de caza.
- **Por confirmar:** D8–D12, con lo que haré si no dices nada.

### 2026-12-24 — Sondeo de los Hatsus (#304)

- **Hecho:** B5. Las 62 técnicas, revisadas, medidas y con la descripción al día. La tabla, en [`HATSU_MECHANICS.md`](HATSU_MECHANICS.md).
- **Tenías razón con las de utilidad**: 25 de las 62 no hacían lo que decían o no servían. El motivo de casi todas es que en Minecraft cegar o
  confundir a un enemigo no le hace nada.
- **Las de atacar estaban bien, con excepciones.** La grande: Jajanken multiplicaba el arma, así que con una espada de netherita la primera
  técnica del juego ganaba a todas. Ahora cuenta la Fuerza.
- **Encontrado de paso:** Copiar Objeto y Gallery Fake sacaban diamantes casi gratis, y Mano de Midas, oro.
- **La CI lanza las 62** como un jugador y falla si alguna no hace lo suyo. Mide con un robot de nivel 40 a puño contra enemigos quietos:
  dice que funcionan, no que sean divertidas.
- **Decidido por mi cuenta, por confirmar:** a los jefes no se los domina ni se les corta el Nen; las copias duran de 3 a 6 minutos; robar vida
  tiene tope.
- **Sin probar en juego:** T71–T76.

### 2026-12-24 — Enemigos que crecen contigo y otro ritmo (#303)

- **Hecho:** B1–B4.
- **Los de la calle caen de un golpe a nivel 100**, como pediste; los que ya salen fuertes, no. La CI los pega de verdad en seis niveles
  distintos y falla si eso se rompe. La tabla, en `BALANCE.md` §13.
- **Encontrado de paso:** los cambios de balance de los últimos PR **no llegaban a una partida que ya existiera**, porque el archivo de
  configuración se quedaba con los números viejos. Puede que lo que probaste hasta ahora fuera con el balance antiguo.
- **También:** el Coliseo daba él solo ocho veces la experiencia que pide el nivel 100, y se podía subir lanzando Hatsus al aire.
- **Decidido por mi cuenta, por confirmar:** un nivel de enemigo por cada cinco tuyos, y recargas de 15 segundos a 20 minutos según la rareza.
- **Lo que no sé:** cuánto se tarda de verdad en subir. Los topes salen del código; el tiempo, jugando (T69).
- **Sin probar en juego:** T67–T70.

### 2026-12-24 — Veinte cartas y todas las pantallas (#302)

![Las veinte cartas nuevas](img/cartas-nuevas.png)

![Algunas de las pantallas rehechas](img/pantallas.png)

- **Hecho:** J6, J7 y U1–U4. Veinte cartas, el Libro como álbum y otras veinte pantallas rehechas sobre las mismas piezas.
- **La CI prueba cada carta** (`CardTests`): que haga lo que dice y que no se gaste cuando no sirve. Y retrata cada pantalla.
- **Decidido por mi cuenta, por confirmar:** dos cartas como mucho por combate con un jefe, y Naipe no vende las de rareza A y B. Así
  una carta ayuda sin ganar el combate por ti.
- **Encontrado de paso:** «Despellejar», del hacha, no hace nada; ahora sale como «Próximamente». `HatsuTreeScreen`, el árbol antiguo,
  ya no se abre desde ningún sitio: lo dejo hasta que digas si se borra.
- **Por decidir:** el Mercado Negro entero y las 24 sedas y estatuas del Mercader Temático se venden por entre 200 y 6000 Jenny y **no sirven para
  nada todavía**. Ahora la tienda lo avisa. Falta darles recetas o quitarlas de la venta.
- **Sin probar en juego:** T61–T66.

### 2026-12-24 — Los siete jefes, de otra manera (#301)

![Las arenas y los avisos](img/jefes-arenas.png)

- **Hecho:** J1–J5. Motor de combate propio, un estilo por jefe, siete arenas que no se rompen y el Creador abierto al vencer a
  Illumi, Hisoka o Razor.
- **La CI juega los catorce combates enteros** en cada cambio y apunta duración, daño y de qué ataques no dio tiempo a salir. Las
  cifras están en `BALANCE.md` §6.
- **Fallos que encontró jugando:** los animales de Pórpora aparecían dentro de las arenas; las explosiones dejaban objetos por el suelo;
  a Meruem a plena potencia no se le podía ganar, porque su drenaje te dejaba sin aura una y otra vez; la roca y el rugido de
  Uvogin, la cola de Neferpitou y el remate de Hisoka caían antes de poder salir corriendo. Corregidos.
- **El más escondido:** a plena potencia los combates duraban cada vez una cosa. El jefe atacaba antes de que el terreno de alrededor
  estuviera listo, y mientras tanto los golpes no le quitaban vida. Ahora el combate espera, y la vida a plena potencia está
  reajustada: Illumi, el más corto, ronda el minuto y medio; Meruem, algo menos de cuatro minutos.
- **De paso:** en Pórpora, las jennys y la carta de un enemigo salen de la zona donde apareció, no de donde muere.
- **Por revisar:** Minecraft ignora los golpes que llegan a menos de medio segundo del anterior. Con espada, sumar Agilidad, clan
  Netero y reliquia puede pasarse de rápido y perder golpes. Sin comprobar en juego.
- **Arenas:** unos 4.200 bloques cada una y ninguno roto en los siete combates.
- **Sin probar en juego:** T54–T60. El jugador de prueba no usa Hatsus: con los tuyos, los combates durarán menos.
- **Por decidir:** repetir los jefes a plena potencia solo se puede con un comando, `/porpora challenge <jefe>`. Propongo que lo haga
  su propia carta cuando ya hayas vencido a los siete.

### 2026-12-24 — El Creador de Hatsus, rehecho (#300)

- **Hecho:** pantalla nueva con el estilo del resto del mod. A la izquierda, tu personaje carga y lanza en bucle lo que estás
  montando; a la derecha, tres pestañas (qué hace, con cuánta fuerza, a cambio de qué); abajo, la balanza.
- **Solo se enseña lo que cuenta:** los ajustes que tu técnica no usa no aparecen ni cuestan puntos, y una contraparte que no
  le quita nada sale apagada y no da puntos.
- **Fallos encontrados al escribir lo que hace cada cosa:** las técnicas canalizadas se repetían enteras veinte veces por segundo y se
  libraban de casi todas las contrapartes; «Francotirador» no te clavaba al cargar; un código retocado a mano podía traer
  valores imposibles. Corregidos y con prueba en la CI.
- **El conjuro pega el doble** (`hatsu_cast.custom_cast_time_damage`): costaba lo mismo que un toque de la cargada, hacía lo
  mismo y tardaba dos segundos.
- **Los Hatsus ya guardados siguen valiendo.** Al volver a guardarlos se les aplican las cuentas nuevas.
- **Por decidir:** el diseño dice que el Creador se abre al vencer a Illumi, Hisoka y Razor, pero el primer hueco ha estado
  siempre abierto. Lo he dejado como estaba. Y «Al instante» cuesta 5 puntos por hacer lo mismo que un toque de la cargada.
- **Sin probar en juego:** T50–T53.

### 2026-12-24 — El Palacio y el renacer (#299)

- **Hecho:** P1–P6 en un solo PR. Con esto la Parte 1 se puede jugar de principio a fin.
- **Tres habilidades natas de las ocho del guion:** Devorador, Señor del elemento y Pulso perfecto. Son las que cambian más
  cómo se juega y no necesitan modelos. Las otras cinco siguen en la lista del guion.
- **Copia de seguridad:** antes de borrar nada se guarda en la carpeta del mundo, en `myhunterxh_renacer/`. Con
  `/hxh renacer restaurar` se vuelve atrás.
- **Añadido por mi cuenta, por confirmar:** la experiencia cuenta doble hasta tu nivel de antes, el rol se conserva y los
  puntos que dan los logros vuelven. Todo está en `NenConfig`, sección `rebirth`, o en `Rebirth.KEPT`.
- **La CI juega el arco entero:** entra en el Palacio, comprueba que los Guardianes se arrodillan, pierde contra el Primero,
  renace, restaura la copia, vuelve a renacer, elige habilidad y despierta en casa.
- **Aspecto provisional:** el Primero usa el modelo normal con una piel propia hasta tener Blockbench (E2).
- **Sin probar en juego:** T43–T49.

### 2026-12-24 — Cargar de verdad y repaso (#298)

- **Pedido:** mejores animaciones al cargar, revisar el balance y la historia, y seguir con el arco 4. Este PR es lo primero;
  el arco 4 va en el siguiente.
- **Hecho:** C1–C6.
- **Sin bibliotecas externas:** nadie tiene que instalar otro mod. Las animaciones son archivos de Blockbench y se retocan
  siguiendo [`blockbench/LEEME.md`](blockbench/LEEME.md).
- **La CI ahora abre el juego de verdad** y hace unas 75 fotos: las diez posturas, el HUD y 25 pantallas. Así salieron el fondo
  pintado dos veces (la causa del «Creador en negro»), los objetos sin icono y las pantallas que no cabían.
- **Decidido por el autor:** qué se pierde y qué se conserva al renacer (D2).
- **Cambia cómo se juega:** el Ren ya no defiende más que el Ten. Quien lo usara de escudo tiene ahora el Ken.
- **Sin probar en juego:** T35–T42. Las fotos no dicen si el golpe se siente bien ni si el ritmo es bueno.

### 2026-12-23 — Ampliar Pórpora (#297)

- **Hecho:** M1–M6 en un solo PR. La dimensión pasa a ser una isla fija con seis zonas, tres poblaciones, seis
  entrenamientos, mapa propio y enemigos que cambian de nivel según la zona.
- **Partidas con Pórpora ya visitada:** lo viejo sigue donde estaba, pero la isla se genera en otro sitio y la llave lleva
  a ella. Quien ya hubiera vencido a algún jefe entra sin tener que cerrar el arco 2.
- **Se entra antes:** la llave llega al cerrar el arco 2. Solo los retos a máximo poder siguen pidiendo los siete jefes.
- **La CI genera la isla de verdad:** un servidor dedicado levanta los diez lugares, mira que estén todos los vecinos, juega
  los seis entrenamientos con un jugador simulado, lo mata, comprueba que despierta en el santuario y lo manda a casa.
  No dice si es bonito ni si divierte.
- **Lo que ha encontrado esa prueba:** los balonazos de la playa eran imposibles de esquivar y los enemigos se amontonaban
  (59 en 130 bloques). Corregido: ahora Razor apunta a donde vas y se esquiva cambiando de dirección.
- **Encontrado de paso:** los guardias de las estructuras aparecían desde un hilo que no era seguro y se borraban al
  alejarse. Ahora se quedan en su estructura.
- **Enemigos de Pórpora:** estaban a nivel 1. Ahora van del 30 al 50 según la zona, con menos vida y daño para compensar.
- **Aspecto provisional:** los maestros y vecinos usan los modelos que ya había.
- **Sin probar en juego:** T28–T34.

### 2026-12-23 — Arco 2 completo (#296)

![Boceto de las pantallas del arco 2](img/arco2-pantallas.png)

*Boceto de entonces: el Teléfono de ahora es otro.*

- **Hecho:** H1–H6 en un solo PR. Diez capítulos, siete combates con reglas propias, casa de subastas, Ojo de Aura
  usable, pantalla de preguntas con el personaje en 3D y tres finales a elegir.
- **Partidas empezadas:** se deduce el capítulo del paso por el que iban. Quien ya había cerrado el arco puede llamar al
  Corredor para recibir el Ojo y elegir final.
- **La CI juega el arco entero:** un robot recorre los diez capítulos en un servidor de verdad y comprueba que ninguno
  se atasca, que no quedan restos en el mundo y que perder no cambia de capítulo. No dice nada de la dificultad.
- **Encontrado de paso:** la Guarida Mafiosa no tenía forma de salir, y 12 huevos de aparición no tenían modelo.
- **Dos cambios respecto al guion:** en el capítulo 9 el golpe mortal te deja con un hilo de vida en vez de matarte, y
  Netero te devuelve el Ojo sellado en el momento.
- **Aspecto provisional:** Forzado, La Vena y El Sangrador usan skins recoloreadas hasta tener Blockbench (E1).
- **Sin probar en juego:** T21–T27.

### 2026-12-23 — Ficha y atributos (#295)

- **Hecho:** A1–A6 en un solo PR. Atributos, entrenamiento, puntos, 18 mini bonificaciones, Tarjeta de cuatro pestañas,
  comparación con rivales y lectura con Gyo.
- **Cambia el balance:** la Resistencia decide cuánta defensa de aura aprovechas (D6, con las cifras del diseño). Los
  jugadores con poca Resistencia reciben más daño. Cifras en `BALANCE.md` §10.
- **Los rivales no tienen números a mano:** su hexágono sale de la vida, el daño y el nivel con los que pelean.
- **Encontrado de paso:** la barra de Hatsus comparaba tu aura con el coste base y no con el real. Arreglado.
- **Pendiente:** soldados, mercenarios, Guardia Real y Guardianes de Pórpora siguen a nivel 1 de Nen. No tienen nivel
  asignado; se decide al ampliar Pórpora (M5).
- **Sin probar en juego:** T16–T20.

### 2026-12-23 — Bungee Gum, iconos y arreglos del arco 2 (#294)

- **Hecho:** F1–F7 y U5. El segundo toque fallaba porque "pegado" se deducía del Veneno, y los no-muertos y las arañas
  son inmunes. Ahora se recuerda a quién se enganchó, hay 10 s, no hay que volver a apuntar y no cobra dos veces.
- **Encontrado de paso:** Copia de Nen nunca habría rematado un Bungee Gum copiado. Arreglado.
- **Encontrado por la prueba nueva:** el mod **no cargaba en un servidor dedicado** (F7), por dos clases que mencionaban
  código de cliente. En un jugador no se notaba. Además, Gradle daba por bueno un servidor que no arrancaba: ahora la
  CI exige ver las pruebas pasadas.
- **Decidido por el autor:** D1. El mundo del arco 3 y el Palacio están los dos en Pórpora. Guion y plan adaptados.
- **Provisional:** D2, lo que se pierde y se queda al renacer. Se sigue con la tabla del guion hasta hablarlo.
- **La CI vuelve a funcionar:** el repositorio es público. Ahora también arranca un servidor de Minecraft.
- **Comprobado en servidor (CI):** arranca, las estructuras se generan, los enemigos salen a su nivel, hay trabajos de
  la mafia desde el principio del arco 2 y cada técnica tiene icono.
- **Sin probar en juego:** T11 (rehecho) y T13–T15.

### 2026-12-23 — Preparar la Nueva Era (#293)

- **Hecho:** guion de los 4 arcos y el renacer, plan de trabajo con códigos, diseño de la ficha con boceto y este
  seguimiento.
- **Encontrado:** F1 y F2. La dificultad del arco 2 que se documentó en julio **estaba mal**; corregida en
  `BALANCE.md` §9.
- **Cambia la forma de trabajar:** commits a nombre del autor y seguimiento en cada PR.
- **Sin tocar:** no hay código del juego en este cambio.
- **Bloqueo:** la CI de #293 sale en rojo sin llegar a ejecutarse, por la facturación de GitHub. La última que corrió
  bien fue la de `main` el 2026-07-19.

### 2026-07-20 — Bestias de Nen en 3D

- 9 modelos con animación de reposo y ataque, enviados al autor. No se subieron al repo.

### 2026-07-18 a 2026-07-20 — Pórpora, Inframundo, Ko y Gacha

- Pórpora 3–5 (#285–#287), arco del Inframundo (#288–#290), coste de Ko (#291) y premios del Gacha (#292).
