# Plan — Nueva Era

Todo lo que hay que hacer para la historia completa, la ficha nueva, el mundo de Greed Island y las entidades en
Blockbench. **Primero se prepara, luego se construye.**

- Historia: [`GUION-HISTORIA.md`](GUION-HISTORIA.md) · Ficha: [`DISENO-ATRIBUTOS-FICHA.md`](DISENO-ATRIBUTOS-FICHA.md)
- Caza, minerales y Continente Oscuro: [`DISENO-CAZA-Y-PRESTIGIO.md`](DISENO-CAZA-Y-PRESTIGIO.md)
- Tercer acto: [`DISENO-CONTINENTE-OSCURO.md`](DISENO-CONTINENTE-OSCURO.md)
- Instructores: [`DISENO-INSTRUCTORES.md`](DISENO-INSTRUCTORES.md) · Clan: [`DISENO-CLAN.md`](DISENO-CLAN.md) · Razas: [`DISENO-RAZAS-Y-PRESTIGIO.md`](DISENO-RAZAS-Y-PRESTIGIO.md)
- **Estado al día de cada código (F1, A1…): [`SEGUIMIENTO.md`](SEGUIMIENTO.md)**. Aquí solo va el qué y el porqué.

## Orden propuesto

| Bloque | Qué | Por qué en este orden |
|---|---|---|
| **0. Arreglos** | F1–F7 | Sin esto el arco 2 no se puede jugar bien ni equilibrar |
| **1. Ficha y atributos** | A1–A6 | Marca la dificultad de todo lo que viene detrás |
| **2. Arco 2 completo** | H1–H6 | La base ya está; se alarga con la dificultad ya fijada |
| **3. Ampliar Pórpora** (mundo del arco 3) | M1–M6 | Lo más grande. Necesita los atributos para que entrenar sirva |
| **4. Palacio y renacer** | P1–P6 | Necesita que haya algo que perder |
| **7. La caza** | K1–K6 | Se juega desde el primer día y es lo que alimenta a los minerales |
| **8. Los minerales** | N1–N4 | Necesita piezas de caza que ofrecer |
| **9. El Continente Oscuro** | C1–C9 | El tercer acto. El mundo y la historia van sin entidades |
| **10. Lo que vive ahí** | X1–X3 | Necesita las bestias de Blockbench |
| **11. Instructores y teléfono** | I1–I6 | Rompían la historia y se podían exprimir. Va antes del clan, que usa sus lecciones |
| **12. Tu clan** | L1–L12 | Desde ★1 (#319). Le da sentido a lo que se queda |
| **13. Más allá** | Z1–Z5 | Lo que hay cuando ya lo has hecho todo |
| **14. Razas y prestigio** | R1–R3 | Lo que no es raza ya está. R1 necesita Blockbench |
| **15. Que todo lo que se vende sirva** | Q1–Q5 | Los mercaderes vendían cosas sin uso |
| **16. Detrás de la Segunda Muralla** | S1–S7 | El cuarto acto. Sin entidades, como el tercero |
| **17. El Creador y las Calamidades** | CH1–CH4 | Le da al Creador un sitio en la segunda mitad del juego |
| **18. La túnica del clan** | V1–V5 | Se lleva puesta, la pinta cada uno y la ven los demás |
| **19. La forma híbrida** | Y1–Y4 | Los ataques, hechos (#317). El cuerpo y elegirla al renacer necesitan las bestias de Blockbench |
| **20. Bloque extra, modular** | J1–J2 | El otro bloque de ideas del autor, cuando lo pase |
| **21. El ritmo** | W1–W8 | De ★1 a ★3 se iba demasiado deprisa, y la segunda vida se hacía larga |
| **En paralelo** | E1–E6 (Blockbench) y U1–U4 (pantallas) | Avanzan a la vez que el bloque que las usa |

---

## Bloque 0 — Arreglos

> ✅ **Hechos en #294**, a falta de probarlos en juego. Se deja la tabla como registro.

Salieron al repasar el código para escribir este plan. F1 y F2 son **errores que di por buenos** al entregar el
arco del Inframundo.

| Código | Qué pasa | Arreglo |
|---|---|---|
| **F1** | Los enemigos con Nen salen **siempre a nivel 1**. `WorldNpcEntity.finalizeSpawn` pone nivel 10 y en la línea siguiente `recalculate()` lo recalcula con 0 de XP. Defensa real: 30 %, no el 55–75 % que decía `BALANCE.md` | Nivel propio por enemigo en `NpcDef`, fijado a través de la XP |
| **F2** | **El bando mafia es inalcanzable.** La reputación empieza en −50, solo sube con trabajos del Jefe Mafioso y esos trabajos piden más de 50. El final del arco sale siempre "Asociación" | El Corredor da los primeros encargos (capítulo 2 del guion) |
| **F3** | Llamar varias veces al Corredor genera **jefes repetidos** | Una emboscada activa por jugador |
| **F4** | **Nadie valida el terreno.** La CI solo compila Java: un JSON mal escrito en Pórpora no se detecta hasta abrir el juego | Paso de CI que arranque el servidor de pruebas (`gameTestServer`, ya definido en `build.gradle`) |
| **F5** | El Corazón Escarlata cae de **1 golpe de Ko** a ★3 | Se resuelve con F1; comprobar en juego |
| **F6** | El segundo toque del Bungee Gum no llega con no-muertos ni arañas, y solo hay 3 s | `TwoStep` recuerda a quién se enganchó; 10 s |
| **F7** | El mod **no arranca en un servidor dedicado**: la Tarjeta y el aviso de desbloqueo mencionan clases de cliente | Todo lo de cliente, detrás de clases del paquete `client` |

### Dificultad del arco 2, con números

Fórmulas del código, config por defecto, jugador a su rango y con Ten, sin armadura. No probado en juego.

| Enemigo | Antes: golpes de Ko / de espada | Ahora: golpes de Ko / de espada |
|---|---|---|
| Miembro Púrpura (★1, nivel 8) | 2 / 3 | 3 / 4 |
| Arteria Carmesí (★2, nivel 23) | 2 / 4 | 4 / 11 |
| Corazón Escarlata (★3, nivel 39) | 1 / 5 | 6 / 31 |

---

## Bloque 1 — Ficha y atributos

| Código | Qué |
|---|---|
| **A1** | Datos de atributos en la capability, guardado y sincronización |
| **A2** | Entrenamiento: enganches, tope diario y curva |
| **A3** | Efectos en combate y reajuste de la defensa con Resistencia |
| **A4** | Tarjeta nueva con 4 pestañas y hexágono |
| **A5** | Hexágono de cada enemigo y pestaña Comparar |
| **A6** | Lectura del rival con Gyo durante el combate, y mini bonificaciones |

## Bloque 2 — Arco 2 completo

| Código | Qué |
|---|---|
| **H1** | Motor de capítulos: sustituye los números sueltos de `storyStage` y respeta las partidas ya empezadas |
| **H2** | Capítulos 2 a 5: encargos, cuerpo vacío, Familia Sorède, caravana |
| **H3** | Capítulos 6 y 7: la Vena y el taller del Sangrador |
| **H4** | El Ojo de Aura pasa de trofeo a talismán usable |
| **H5** | Capítulos 8 a 10: subasta como lugar real, uso forzado, fase 2 del jefe |
| **H6** | Decisión final elegida por el jugador y sus 3 consecuencias |

## Bloque 3 — Ampliar Pórpora, el mundo del arco 3

Decidido por el autor (D1): el mundo donde se pasa mucho tiempo y el Palacio están **los dos en Pórpora**. No hace
falta una dimensión nueva: se amplía la que ya hay.

| Código | Qué |
|---|---|
| **M1** | Entrar en Pórpora al empezar el arco 3, no después de los 7 jefes. Las arenas se quedan donde están y se llega a ellas desde Pórpora |
| **M2** | Zonas distintas dentro de Pórpora: llanura, bosque, montaña, costa, ciénaga y altiplano |
| **M3** | Tres poblaciones: mercado, contratos y puerto |
| **M4** | Un entrenamiento por zona, ligado a su atributo |
| **M5** | Enemigos y cartas por zona; zonas que se abren al vencer jefes |
| **M6** | Economía: qué da dinero, cuánto y en qué se gasta |

Aprendido de Pórpora: una fase por PR, F4 hecho antes, y no dar terreno por terminado sin capturas del juego.

## Bloque 4 — Palacio y renacer

| Código | Qué |
|---|---|
| **P1** | Estructura del Palacio en Pórpora y camino de los Guardianes |
| **P2** | El Primero: combate en 3 fases imposible de ganar, sin perder objetos |
| **P3** | Reinicio del personaje: qué se borra y qué se queda. Copia de seguridad previa por si algo falla |
| **P4** | Creador de habilidad nata |
| **P5** | Primeras 3 habilidades natas; el resto, después |
| **P6** | Marca de prestigio en la Tarjeta y límite de rango para usar equipo potente |

`/nen reset` **no sirve** para P3: borra el examen, la XP y la especialización, pero deja Hatsus, cartas, Maus y
reputaciones, y no guarda copia.

## Bloque 7 — La caza

Pedido por el autor el 2026-12-24. Todo el detalle, con las pantallas dibujadas, en [`DISENO-CAZA-Y-PRESTIGIO.md`](DISENO-CAZA-Y-PRESTIGIO.md).
Los bloques 5 y 6 (jefes, cartas y balance) están en el seguimiento.

| Código | Qué |
|---|---|
| **K1** | El cuerpo: queda unos minutos y apunta con qué se le ha vencido. El botín normal no cambia |
| **K2** | Pantalla de despiece y los cinco minijuegos |
| **K3** | Calidad de D a SS: techo por nivel de la presa, cómo ha caído y pulso |
| **K4** | Presas: las de Minecraft, seis alfas en Pórpora y las personas con Nen |
| **K5** | Estudio de cada especie: puntos, instintos y prestigio de rol |
| **K6** | Cuchillos, armas y armaduras que heredan la calidad |

## Bloque 8 — Los minerales

| Código | Qué |
|---|---|
| **N1** | Renacer más de una vez, con ofrenda al Primero |
| **N2** | Cinco minerales, uno por prestigio, que solo reconoce quien ha renacido |
| **N3** | Diez objetos de comodidad y la pantalla Equipo del Cazador |
| **N4** | Temple: cada mineral sube un grado el equipo de caza |

## Bloque 9 — El Continente Oscuro

El tercer acto, pedido por el autor el 2026-12-24. Detalle y mapa en [`DISENO-CONTINENTE-OSCURO.md`](DISENO-CONTINENTE-OSCURO.md).

| Código | Qué |
|---|---|
| **C1** | El mundo exterior: mar, Confín, Puertas, nueve distritos, bloques y biomas |
| **C2** | Lugares: guaridas, sellos, faros, maravillas y restos |
| **C3** | El arco 2 se repite al renacer y, en la tercera vuelta, con la semilla |
| **C4** | El árbol, el fruto y el aire |
| **C5** | La isla recuerda: más dura en cada vuelta |
| **C6** | Las Puertas se abren. Sellos, presión y las cinco guaridas |
| **C7** | Mapa del Continente y viaje entre faros |
| **C8** | Las cartas de Pórpora en los distritos liberados |
| **C9** | Tercer renacer: los cinco Alientos |

## Bloque 10 — Lo que vive ahí

Todo esto espera a Blockbench.

| Código | Qué |
|---|---|
| **X1** | Las nueve bestias de Nen, repartidas por los distritos |
| **X2** | Las cinco calamidades con cuerpo |
| **X3** | Detrás de la Segunda Muralla: Tizne, Numa y Nana. Próxima actualización grande |

## Bloque 11 — Instructores y teléfono

Pedido por el autor el 2026-12-25. Detalle en [`DISENO-INSTRUCTORES.md`](DISENO-INSTRUCTORES.md).

| Código | Qué |
|---|---|
| **I1** | Uno de cada y no mueren: ni sueltos por los biomas ni como fuente de experiencia |
| **I2** | Cuándo enseña cada uno según la historia. Vencer a un jefe abre su rama |
| **I3** | El vínculo, de 0 a 100, y sus cinco nombres |
| **I4** | Seis lecciones, una por atributo |
| **I5** | Teléfono: llegan andando, agenda completa y GPS |
| **I6** | Coliseo con luchadores propios |

## Bloque 12 — Tu clan

Pedido por el autor el 2026-12-25. Detalle en [`DISENO-CLAN.md`](DISENO-CLAN.md).

| Código | Qué |
|---|---|
| **L1** | Fundarlo: ★1, 4.000 Jenny y el Estandarte (antes, 2 renaceres y 250.000) |
| **L2** | La gente: tablón, convencer, caras y forma de ser |
| **L3** | Oficios que se ven y producen con el tiempo |
| **L4** | Obras: once edificios que se levantan bloque a bloque |
| **L5** | Dojo: tú a los instructores, ellos a los alumnos |
| **L6** | Exámenes y rangos |
| **L7** | Misiones, hasta el Continente Oscuro |
| **L8** | Pantalla del clan |
| **L9** | Reclutar fácil: dicen qué piden y cómo conseguirlo, y no se van |
| **L10** | Oficios que se reparten solos y que nunca se paran del todo |
| **L11** | La guía: un consejo y un botón, siempre |
| **L12** | Un pueblo que se forma: hoguera, caminos, faroles y sitio elegido por ellos |

## Bloque 13 — Más allá

Pedido por el autor el 2026-12-25. Hecho en #310: [`DISENO-SIN-NOMBRE.md`](DISENO-SIN-NOMBRE.md).

| Código | Qué |
|---|---|
| **Z1** | Dimensión nueva y sin fin, con los biomas del Continente |
| **Z2** | Enemigos por encima de tu nivel, más fuertes cuanto más lejos |
| **Z3** | Boss Rush |
| **Z4** | Grietas, retos y marcas personales |
| **Z5** | Recompensas que no dan fuerza |

## Bloque 14 — Razas y prestigio

Anotado el 2026-12-25 a petición del autor. Detalle en [`DISENO-RAZAS-Y-PRESTIGIO.md`](DISENO-RAZAS-Y-PRESTIGIO.md).

| Código | Qué |
|---|---|
| **R1** | Al renacer, habilidad nata o cambiar de raza. Ocho razas. Espera a Blockbench |
| **R2** | Más variedad de recompensas en cada prestigio. Hecho en #311: El espejo |
| **R3** | Cuatro habilidades natas más: Ojos encendidos, Mano ladrona, Hilo de vida y Sangre de asesino. Hecho en #311 |

## Bloque 15 — Que todo lo que se vende sirva

Los mercaderes vendían 34 objetos sin uso. Diseño al final de [`DISENO-CIENCIA-QUIMERA.md`](DISENO-CIENCIA-QUIMERA.md). Hecho en #312.

| Código | Qué |
|---|---|
| **Q1** | Cinco preparados que salen de la Mesa de Alquimia |
| **Q2** | Seis vendas de ligamento, y las sedas como regalo |
| **Q3** | Estatuas de esencia que valen por los usos de la técnica anterior |
| **Q4** | Despertar a una Calamidad devolviéndole su Aliento |
| **Q5** | La Mesa en tres pestañas |

## Bloque 16 — Detrás de la Segunda Muralla

El cuarto acto. Diseño en [`DISENO-SEGUNDA-MURALLA.md`](DISENO-SEGUNDA-MURALLA.md) y diálogos en la Parte 4 del [guion](GUION-HISTORIA.md).

| Código | Qué |
|---|---|
| **S1** | Tres puertas que se abren contestando a quien llama desde dentro |
| **S2** | Tres maneras nuevas de aguantar la presión: cambiar, En y compás |
| **S3** | Veintiún recuerdos de los que se quedaron |
| **S4** | Corrientes para subir a las islas del Mar Colgante |
| **S5** | Las guaridas de Tizne, Numa y Nana |
| **S6** | Beyra, sus hojas y la decisión |
| **S7** | El nombre del Primero y el cuarto renacer |

## Bloque 17 — El Creador y las Calamidades

Pedido por el autor el 2026-12-25. El Creador es un buen complemento, pero al final del juego se queda corto y no hay nada que lo haga crecer.

| Código | Qué |
|---|---|
| **CH1** | Cada Calamidad superada le enseña **algo nuevo** al Creador: un concepto, un ajuste o una condición. Una cosa distinta por Calamidad |
| **CH2** | Lo que puede llegar a hacer un Hatsu creado sube con las Calamidades superadas. Con pocas, como ahora. Con casi todas, por encima de la mayoría de las técnicas, y **nunca** por encima de las más fuertes |
| **CH3** | El **voto del tercer acto**: se empieza solo con lo elegido al renacer y con **tres** Hatsus, los tres del Creador |
| **CH4** | El voto se rompe hacia la mitad baja del acto. Vuelve todo lo demás y queda un premio por haberlo cumplido |

## Bloque 18 — La túnica del clan

Pedido por el autor el 2026-12-25. Un traje de cuerpo entero que represente a tu clan, como las capas de los grupos famosos del anime. **Hecho (#314)**: [`DISENO-TUNICA.md`](DISENO-TUNICA.md).

| Código | Qué |
|---|---|
| **V1** | Ranura propia para el traje, junto al talismán. Tapa el cuerpo entero y se mueve con el personaje en todas las animaciones |
| **V2** | Tres cortes de cabeza: solo los ojos, la cara, o la cara y el pelo |
| **V3** | Taller para pintarlo dentro del juego: pincel, cubo, espejo, goma y deshacer. **Un diseño por jugador**, y lo ve todo el mundo |
| **V4** | Pegatinas que se ganan venciendo a jefes, alfas y Calamidades. **Tres como mucho** por traje |
| **V5** | Cada accesorio que se ve se puede esconder sin quitárselo |

## Bloque 19 — La forma híbrida

Pedido por el autor el 2026-12-25. Los ataques están hechos (#317); **el cuerpo y elegirla al renacer esperan a las bestias de Blockbench.** Diseño: [`DISENO-FORMA-HIBRIDA.md`](DISENO-FORMA-HIBRIDA.md).

| Código | Qué |
|---|---|
| **Y1** | Al renacer se puede elegir la forma híbrida con **una** de tus bestias de Nen, **en vez de** una habilidad nata |
| **Y2** | Esa bestia deja de usar Hatsus, o usa uno solo, que tiene que ser tuyo y del Creador |
| **Y3** | Luchando juntos sube la **armonía**. Con ella llena os fundís un rato, y en ese estado hay poderes que no existen fuera |
| **Y4** | Repertorio de cada pareja: cinco golpes comunes y tres ataques propios, basados en Roundabout |

## Bloque 20 — Bloque extra, modular

El autor pasará otro bloque de ideas más adelante. **Queda pendiente** hasta entonces.

| Código | Qué |
|---|---|
| **J1** | Añadir ese bloque cuando lo pase |
| **J2** | Hacerlo **modular**: que sus piezas no dependan de la historia de este mod, para poder llevárselas a otro |

## Bloque 21 — El ritmo

Pedido por el autor el 2026-12-25. Detalle en [`DISENO-RITMO.md`](DISENO-RITMO.md). La trama del primer renacer es un [borrador aparte](GUION-PRIMER-RENACER.md) que ampliará el autor.

| Código | Qué |
|---|---|
| **W1** | La segunda vida, más corta: una sola prueba y ★4 para renacer |
| **W2** | El clan, en la primera vida |
| **W3** | Mauro, el maestro de bestias: trucos, compra de piezas, recetas y el Pabellón de Caza |
| **W4** | Pruebas de estrella: clan, caza, instructor y Coliseo |
| **W5** | Un solo Coliseo en todo el mundo, con viaje rápido por el Teléfono |
| **W6** | La túnica, con la primera estrella |
| **W7** | Ritmo lento, normal o rápido |
| **W8** | Por dentro: una sola fuente de lo que pide cada estrella |

---

## En paralelo: entidades en Blockbench

Hoy todos los NPC comparten **un solo cuerpo** (`nen_npc`) con distinta skin. Solo la bestia cuadrúpeda y el
soldado de humo tienen modelo propio.

| Código | Grupo | Cuántos | Para |
|---|---|---|---|
| **E1** | Corazón Carmesí: Corazón, Arteria, Vena, Sangrador, Forzado, Púrpura | 6 | Arco 2 |
| **E2** | El Primero | 1 | Arco 4. La pieza estrella |
| **E3** | Bestias de Nen: fénix, Kukulkán, kraken, bloop, dragón, grifo, cerbero, hidra, pegaso | 9 | Bestias y *Cuerpo de quimera* |
| **E4** | Guardianes de Pórpora | 6 | Arco 4 |
| **E5** | Los 7 jefes de Greed Island | 7 | Arco 3 |
| **E6** | Mentores y aliados | ~15 | Después |

**Sobre las 9 bestias (E3).** Los archivos te los envié en julio y **no están en el repo**. Dos avisos antes de que
las colorees: en las imágenes, el **dragón, el grifo y el pegaso salen con la cabeza separada del cuello**, y no te
lo dije; y las animaciones nunca se han visto en movimiento.

### Qué tiene que traer cada modelo

| Cosa | Regla |
|---|---|
| Archivos | `nombre.geo.json` + `nombre.animation.json` + `nombre.png`, y el `.bbmodel` original |
| Animaciones mínimas | `idle`, `walk`, `attack` y `cast` (las que ya usa el código) |
| Jefes, además | `phase2` y `death` |
| Huesos | `head`, `body`, `arm_left`, `arm_right`, `leg_left`, `leg_right`; las bestias, los suyos |
| Bestias de Nen | Sin pintar o en gris: el juego las tiñe del color del tipo |
| Presas | Un *locator* por parte que se pueda sacar: `parte_piel`, `parte_garras`, `parte_nucleo`… |

### Qué necesito de tu ordenador

1. Blockbench con el plugin de **GeckoLib** instalado.
2. Una carpeta para los `.bbmodel`, por ejemplo `art/blockbench/` dentro del repo.
3. La app de escritorio de Claude abierta, con esa carpeta compartida. Lo vemos juntos el día que lo conectes.

## En paralelo: pantallas

Hay 23. Se rediseñan por grupos, cada uno con el bloque que lo usa, partiendo de un mismo estilo.

| Código | Grupo | Pantallas |
|---|---|---|
| **U1** | Estilo común: pestañas, botón de volver, tarjetas, colores | Base `NenScreen` / `NenUI` |
| **U2** | Personaje | Tarjeta, Logros, Rol, Creación, Revelación de tipo |
| **U3** | Técnicas | Árbol, Paraguas, Loadout, Mau, Shu, Entrenamiento, Creador, habilidad nata |
| **U4** | Mundo | Teléfono, Ordenador, Tablón, Mafia, Tienda, Banco, Cartas, Gacha, Alquimia, Guía, Test |

---

## Lo que necesito que decidas

Con cada una va lo que haré si no dices nada.

| # | Pregunta | Por defecto |
|---|---|---|
| ~~D1~~ | ¿Dónde está el mundo del arco 3 y dónde el Palacio? | ✅ **Decidido: los dos en Pórpora** |
| **D2** | ¿Vale la tabla de qué se pierde y qué se queda al renacer? | ✅ **Sí, la del guion.** Aprobada por el autor el 2026-12-23 |
| **D3** | La habilidad nata, ¿se elige de una lista, se crea, o mezcla? | Mezcla: núcleo + ajustes |
| **D4** | ¿Te valen los 6 atributos? | Fuerza, Resistencia, Agilidad, Aura, Control, Percepción |
| **D5** | Nombre del enemigo del Palacio | "El Primero", provisional |
| **D6** | ¿Puede bajar la defensa de quien no entrene Resistencia? | Sí, con las cifras del diseño |
| **D7** | ¿El Ojo de Aura es el talismán de la historia? | Sí |
| **D8** | A las personas, ¿se les corta algo o se les registra? | Se les registra |
| ~~D9~~ | ¿Renacer otra vez pide una ofrenda y volver a ★5? | ✅ **Sí, y ★4 para el segundo** (#319) |
| **D10** | ¿Cinco prestigios, cinco minerales y cinco regiones? | Sí |
| **D11** | ¿Lo estudiado de cada presa se queda al renacer? | Sí |
| **D12** | ¿Valen los nombres de minerales, alfas y regiones? | Los del diseño |
| **D18–D20** | El Sin Nombre: su nombre, si se pierde algo al caer y los colores de aura | Lo del [diseño](DISENO-SIN-NOMBRE.md) |
| **D21** | Las cuatro natas nuevas y lo que deja cada renacer | Lo del [diseño](DISENO-RAZAS-Y-PRESTIGIO.md) |
| **D22** | ¿Vale que una estatua ahorre los usos de la técnica anterior? | Sí |
| **D23** | ¿Un preparado o venda puesto a la vez? | Sí |
| **D16–D17** | Razas al renacer: ¿una u otra?, ¿estas ocho? | Lo de [razas](DISENO-RAZAS-Y-PRESTIGIO.md) |
| **D24–D27** | Cuarto acto: el giro de Beyra, si el cuarto renacer lo pide, el nombre del Primero y qué cambian las tres respuestas | Lo del [diseño](DISENO-SEGUNDA-MURALLA.md) |
| ~~D29~~ | El voto del tercer acto: ¿para todo el mundo o solo para quien lo acepte? | ✅ **Decidido: para todo el mundo**, y se puede quitar en la configuración |
| ~~D30~~ | La forma híbrida, ¿ocupa el sitio de la habilidad nata o se suma a ella? | ✅ **Decidido: la sustituye** |
| ~~D28~~ | ¿Qué mod de JoJo es el que tiene permiso de quien lo hizo? | ✅ **Roundabout**, de Hydraheads. Lo que se toma, en el [diseño](DISENO-FORMA-HIBRIDA.md#lo-que-enseña-roundabout) |
| **D13–D15** | Calamidades nuevas, fruto permanente y técnica de cada distrito | Lo del [diseño](DISENO-CONTINENTE-OSCURO.md) |
