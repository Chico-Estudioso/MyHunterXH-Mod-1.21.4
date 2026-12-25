# La forma híbrida

Bloque 19 del [plan](PLAN-NUEVA-ERA.md), códigos **Y1–Y4**. Pedido por el autor el 2026-12-25.

**Solo es diseño.** No se construye hasta tener las bestias de Blockbench. Los números son de partida.

## La idea

Al renacer puedes elegir **fundirte con una de tus bestias de Nen**. Mientras no os fundís, luchas con ella al lado. Cuando estáis en armonía os
fundís un rato: medio tú, medio bestia, con un poder que no tiene nadie más.

Es una transformación de cuerpo como las de fruta, con un poder raro y muy concreto detrás. No hace falta que pegue más: **hace cosas que no se pueden
hacer de otra manera**.

## Cómo se consigue

| Paso | Qué pasa |
|---|---|
| **1. Elegir** | Al renacer, la **pareja** es una habilidad nata más: se elige en vez de las otras, no encima (**D30**, decidido). Luego se escoge una bestia de las que ya tienes |
| **2. El trato** | La bestia deja de usar Hatsus. Puede llevar **uno**, y tiene que ser tuyo, del Creador |
| **3. Luchar juntos** | Sube la **armonía**, de 0 a 100, y se queda para siempre |
| **4. Fundirse** | Desde 40 de armonía, con la **J**, la tecla de la habilidad nata |

Como cualquier nata, tiene tres ajustes que se pagan con puntos al elegirla:

| Ajuste | Qué hace |
|---|---|
| **Lazo** | La armonía sube antes |
| **Aguante** | La fusión dura más |
| **Vuelta** | Menos espera hasta la siguiente |

Durante el voto del tercer acto la pareja no duerme: es lo que has elegido al renacer. El Hatsu que lleva la bestia cuenta como uno de tus tres.
Si en otro renacer eliges otra nata, la armonía con esa bestia se guarda por si vuelves.

### La armonía

| Sube | Cuánto |
|---|---|
| Vencer a alguien al que habéis pegado los dos | +1, y +5 si es un jefe |
| Que uno pare un golpe que iba para el otro | +1 |
| Cumplir lo que le gusta (cada bestia pide una cosa) | +3 al día |

No baja nunca. Con farmeo no sirve: el mismo tipo de enemigo da la mitad cada vez, hasta el día siguiente.

| Armonía | Se abre |
|---|---|
| 40 | Fundirse 30 segundos, con los ataques comunes y los dos primeros de la pareja |
| 60 | El **poder** de la pareja |
| 80 | 60 segundos, y el tercer ataque |
| 100 | El **remate**, uno por fusión |

## Fundidos

- **Dura** 30 o 60 segundos. Después, cinco minutos de espera.
- **Tus Hatsus duermen.** Su barra pasa a ser la de la pareja: tres ataques, el poder y el remate, en las teclas de siempre. Aparte van los golpes comunes y el
  movimiento. Se cambia una caja de herramientas por otra; no se suman.
- **La ráfaga** es la misma para todas: mantienes el clic, medio segundo de arranque y segundo y medio de golpes de la bestia por delante de ti. Solo el último
  puede rematar, y manda al enemigo por los aires. La corta un golpe fuerte (un 10 % de tu vida o más), no cualquier roce.
- **El choque.** Si dos ráfagas se encuentran, sea la de otro jugador fundido o la de un jefe, se traban tres segundos. Gana quien lleve mejor el compás y el otro sale
  despedido. Si empatan, los dos.
- **El remate** gasta lo que quede de fusión.
- Si os tumban fundidos, os separáis con un cuarto de vida en vez de caer.

## Las nueve parejas

| Bestia | Movimiento | Poder | Remate |
|---|---|---|---|
| **Fénix** | Planear sin caer | **Rescoldo:** lo que se rompió o murió hace poco vuelve a estar entero. Bloques, objetos y heridas de los tuyos | Arde el suelo que has pisado en toda la fusión |
| **Kukulkán** | Correr por el aire en línea recta | **Trueque:** cambia de sitio dos cosas a la vista. Tú y un enemigo, dos enemigos, o un proyectil y quien lo tiró | Todo lo que ha volado vuelve a su dueño |
| **Kraken** | Agarrarse a paredes y techos, y soltarse de un salto | **Ocho manos:** quita lo que llevan en las manos y lo usa contra ellos | Las ocho a la vez sobre uno |
| **Bloop** | Hundirse en el suelo y salir por otro lado | **Silencio:** en un círculo no hay sonido, y sin sonido no se lanza Nen. Tampoco tú | El sonido que se ha tragado sale de golpe |
| **Dragón** | Salto con caída que abre el suelo | **Tesoro:** lo que tocas pasa a pesar como una montaña, o como una pluma | Aliento, con el peso que lleves reunido |
| **Grifo** | Picado desde lo alto | **Juicio:** marca una regla («no saltar», «no curarse»). Quien la rompe recibe el golpe. **Tú también estás dentro:** si la rompes, se acaba | Se rompen todas las reglas a la vez |
| **Cerbero** | Tres sombras tuyas corren contigo | **Tres caminos:** haces una cosa, y las otras dos cabezas hacen lo que habrías hecho si no | Las tres muerden el mismo sitio |
| **Hidra** | Dejar atrás una piel que se lleva el golpe | **Otra cabeza:** cada golpe que te dan te da uno para devolver, guardado | Todos los guardados, seguidos |
| **Pegaso** | Doble salto y pisar el aire | **Un paso atrás:** vuelves a donde estabas hace tres segundos, con la vida que tenías. Una silueta tuya enseña todo el rato a dónde volverías | Tres segundos parados para todos menos tú. Lo que pegues cae junto al final |

## Los ataques

Salen de Roundabout, adaptados a cada bestia. La última columna dice dónde están en su código, para quien los construya. En el juego llevan nuestros nombres.

### Los que tienen todas

| Ataque | Qué hace | De dónde |
|---|---|---|
| **Tres golpes** | Un clic, tres golpes seguidos | `StandPowers` |
| **Ráfaga** | Clic mantenido. Va arriba, en «Fundidos» | `StandPowers` |
| **Golpe pesado** | Se carga manteniendo y se suelta. Desde media carga, manda lejos | `PowersStarPlatinum` |
| **Agarrar y lanzar** | Coge a un enemigo que no sea grande, o un bloque, y lo tira | `PowersTheWorld` |
| **Rebote** | En mitad de un salto, contra una pared: sales disparado hacia donde mires | `PowersTheWorld` |

### Los de cada pareja

| Bestia | Ataque | Qué hace | De dónde |
|---|---|---|---|
| **Fénix** | Corona | Un anillo de fuego y cuatro llamas girando a tu alrededor. Cada pulsación suelta una | `PowersMagiciansRed` |
| | Lazo | Una cuerda de fuego que levanta a alguien y lo deja en el aire unos segundos | `PowersMagiciansRed` |
| | Chispas | Una ráfaga de bolas de fuego que empujan | `PowersMagiciansRed` |
| **Kukulkán** | Torbellino | Un remolino donde miras. Frena y sujeta a quien pilla | `PowersWhiteAlbum` |
| | Caída | Desde el aire, bajas de golpe. Si das a alguien, rebotas hacia arriba y puedes repetir | `PowersCatchTheRainbow` |
| | Cortina | Gotas quietas en el aire que paran proyectiles y cortan. La segunda pulsación hace que te siga | `PowersCatchTheRainbow` |
| **Kraken** | Arpón | Un tentáculo que trae a quien alcanza. Contra un bloque, te lleva a ti | `PowersWalkingHeart` |
| | Bajo la arena | Una fila de tentáculos sale del suelo hacia donde miras | `PowersGoldExperience` |
| | Emboscada | Dejas un tentáculo escondido en el suelo o en una pared. Salta cuando pasa alguien | `PowersDiverDown` |
| **Bloop** | Tragar | Aspiras a todo lo que tengas delante, objetos incluidos | `PowersStarPlatinum` |
| | Desde abajo | Te hundes, te mueves por debajo y sales dando golpes | `PowersDiverDown` |
| | Eco | Ves a través de las paredes a todo lo que se mueva. Quien se queda quieto no sale | `PowersManhattanTransfer` |
| **Dragón** | Llamarada | Un chorro de fuego mientras lo mantengas | `PowersMagiciansRed` |
| | Lluvia | Piedras ardiendo que caen hacia ti y pegan a lo que haya en medio. No rompen el terreno | `PowersPlanetWaves` |
| | Fuego enterrado | Un fuego que se mete en el suelo y busca a tu último objetivo | `PowersMagiciansRed` |
| **Grifo** | Embestida | La bestia sale volando por delante y abre heridas a lo que toca. Cuanto más rato vuela, más fuerte pega | `PowersTheWorld` |
| | Zarpazo | Avanzas y lanzas a alguien hacia arriba | `PowersAnubis` |
| | Abanico | Cargas hasta diez plumas y las sueltas de golpe | `PowersTusk` |
| **Cerbero** | Rastro | Te quedas con el olor de alguien y lo ves a través de las paredes, vaya donde vaya | `PowersKingNothing` |
| | Aullido | Todos los de alrededor van a por ti, y dejan en paz a los tuyos | `PowersAnubis` |
| | Dentellada | Te encoges y sales disparado cortando todo lo que cruzas | `PowersAnubis` |
| **Hidra** | Colmillos | Tres dardos seguidos. El tercero baja la guardia | `PowersRatt` |
| | Reguero | Un ácido que se extiende por suelos y paredes | `PowersWhitesnake` |
| | Cabeza suelta | Una cabeza que va, muerde y vuelve. Si la paras a medias, da vueltas en el sitio | `PowersGreenDay` |
| **Pegaso** | Adelanto | Primero ves la silueta de dónde estará cada uno. Si aceptas, ya están ahí | `PowersKingCrimson` |
| | Pluma de luz | Un disparo que atraviesa y rebota una vez | `PowersSilverChariot` |
| | Sin cuerpo | Durante un segundo nada te toca, y tú tampoco puedes pegar | `PowersCatchTheRainbow` |

El **Juicio** del Grifo se queda con las tres reglas de `PowersCalifornia`: no pisar un sitio, no alejarse y no pegarte. Quien rompe una, además del golpe, te olvida un momento.

### Lo que dejan encima

| Estado | Qué hace |
|---|---|
| **Desangrarse** | Tres niveles. Con el primero te curas la mitad, con el segundo un cuarto y con el tercero nada |
| **Desequilibrio** | Quien dispara falla mucho más |
| **Derretirse** | Se acumula. Con mucho encima, también frena |
| **Al descubierto** | Se acumula. Cada nivel hace que todo te duela un 15 % más |

En un jefe, cada uno dura un tercio, como dice la regla 2.

### Lo que se ve

| Efecto | Para qué | De quién |
|---|---|---|
| Una burbuja que crece y deja el mundo en gris | El tiempo parado del Pegaso | GoldenGate9, licencia CC BY-SA 4.0 |
| La pantalla ondula y cada enemigo tiene su silueta | Adelanto y Un paso atrás | Roundabout |
| El cuerpo se deshace | Sin cuerpo | NotSoGreeeen, dominio público |
| El aire se dobla como una lente | Golpe pesado y Silencio | Roundabout |

Los cuatro están hechos para otra versión de Minecraft: hay que rehacer cómo se cargan. Todos se podrán quitar en la configuración, junto a `visuals_3d`.

## Reglas para que no se desorbite

1. En una fusión entera no se quita más de lo que quitarían tus dos mejores técnicas en ese mismo tiempo. Tener más ataques da más maneras de pelear, no más daño.
2. En combates de jefe, lo que para el tiempo, mueve de sitio o quita el arma dura un tercio.
3. Contra otros jugadores no se paran segundos ni se quitan objetos.
4. Cada poder tiene una manera de esquivarlo, y se ve venir.
5. Lo que para el tiempo se carga antes, y un golpe mientras se carga lo corta. Lo pegado con el tiempo parado no quita más de un 30 % de la vida de nadie.
6. Dar un paso atrás no devuelve recargas, objetos ni bloques, y no levanta a quien haya muerto.

La CI jugará cada pareja contra los catorce jefes, como hace con los Hatsus y el Creador.

## Lo que hace falta de Blockbench

| Pieza | Para qué |
|---|---|
| La bestia suelta: `idle`, `walk`, `attack`, `cast` | Luchar a tu lado y la ráfaga |
| **Piezas de fusión** con los huesos del jugador (`head`, `body`, `right_arm`…) | Alas, cuernos, garras o cola sobre tu personaje. Van encima de la túnica y de la armadura, y siguen todas las animaciones |
| Que las piezas de `right_arm` y `left_arm` se aguanten **solas** | En primera persona solo se ven los brazos: es lo que más va a mirar quien juega |
| Una animación `fuse` de dos segundos | El momento de fundirse |

Con **una** bestia entera se puede construir todo el sistema. Las otras ocho son su poder y su dibujo. Propuesta para empezar: el **Pegaso** o el
**Fénix**, que son las que menos cuerpo nuevo piden.

## En el código

En su propio paquete, `fusion/`, sin nada de la historia de este mod: una pareja es una línea en una lista, con su movimiento, sus tres ataques, su poder y su remate. Así
sirve para las piezas reutilizables que pide el bloque 20.

Al renacer es una entrada más en `InnateAbility`: hereda la pantalla de elegir, los tres ajustes, la tecla y el voto. Lo único nuevo que hay que apuntar en
`Rebirth.KEPT` es la armonía.

## Lo que enseña Roundabout

[Roundabout](https://github.com/Hydraheads/RoundaboutMod), de Hydraheads, es el mod de JoJo que dijo el autor (**D28**). Mirado el 2026-12-25.

**La licencia lo permite.** Es propia, no una estándar: deja usar, modificar y compartir cualquier cosa del mod. A cambio pide no atribuírselo, **citar a quien lo
hizo** y respetar lo que pida sobre la distribución. El autor de MyHunterXH le ha escrito para darle las gracias.

**Cómo se cita.** Una mención general, el día que entre lo primero: en «Atribuciones» del `README` y en los créditos del mod. El texto:

> Los ataques y efectos de la forma híbrida están basados en [Roundabout](https://github.com/Hydraheads/RoundaboutMod), de Hydraheads y su equipo. Gracias.

**Una excepción.** La burbuja del tiempo parado es de **GoldenGate9** y tiene su propia licencia, CC BY-SA 4.0. Si se usa, hay que nombrar a GoldenGate9 aparte, decir qué se
ha cambiado y dejar ese archivo con la misma licencia. No afecta al resto del mod.

**Lo de la serie no entra.** Quien hizo Roundabout avisa de que JoJo no es suyo, así que su permiso no cubre nombres, caras, voces ni música. Las parejas son nuestras.

**No se copia tal cual.** Está hecho para Minecraft 1.20.1 y con más de 500 *mixins*. Aquí hay dos. Cada ataque se rehace con lo que ya tenemos: `NenBeam` para los chorros,
`NenProjectile` para lo que vuela, `NenControl` para sujetar y arrastrar, `Aim` para apuntar. Además, en algunos ataques suyos es el cliente quien dice a quién ha dado; aquí
eso lo decide siempre el servidor.

| Cómo lo hace | Qué nos llevamos |
|---|---|
| La ráfaga tarda casi segundo y medio en arrancar, dura otro y medio, y **cualquier golpe la corta**. Su propio código dice que contra criaturas se corta siempre | La forma, pero con menos arranque y que solo la corte un golpe fuerte. Aquí se pelea sobre todo contra jefes y grupos |
| Solo el último golpe de la ráfaga puede matar | Igual: así el final siempre se ve |
| Dos ráfagas que se cruzan se traban tres segundos y gana quien avance más | El choque |
| Parar el tiempo: se carga y se puede cortar, el daño se guarda y cae al final, con un tope del 30 % de la vida a jugadores, y la espera crece con lo que se use | Las reglas 5 y 6, y el remate del Pegaso |
| Volver seis segundos atrás: mueve a todos los que haya cerca y enseña una silueta de dónde acabarán. No devuelve bloques, objetos ni recargas | La silueta, y qué se devuelve y qué no. El nuestro son tres segundos y solo tú |
| Una regla que se rompe también si la incumple quien la puso | El Juicio del Grifo |
| Andar por las paredes cambia la gravedad: 73 archivos solo para eso | **No.** El Kraken se agarra y se suelta, que ya se puede hacer sin tocar la gravedad |
| Parar el tiempo congela el mundo: 27 archivos | **No.** Se para a quien haya cerca, no al mundo |
| Tiene su propia guardia, con su barra | **No hace falta.** Para eso está el Ken |
| Lo que se lleva puesto se dibuja dos veces: una sobre el cuerpo y otra para la primera persona | Se pide así desde el principio en los modelos |
