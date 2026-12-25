# La forma híbrida

Bloque 19 del [plan](PLAN-NUEVA-ERA.md), códigos **Y1–Y3**. Pedido por el autor el 2026-12-25.

**Solo es diseño.** No se construye hasta tener las bestias de Blockbench. Los números son de partida.

## La idea

Al renacer puedes elegir **fundirte con una de tus bestias de Nen**. Mientras no os fundís, luchas con ella al lado. Cuando estáis en armonía os
fundís un rato: medio tú, medio bestia, con un poder que no tiene nadie más.

Es una transformación de cuerpo como las de fruta, con un poder raro y muy concreto detrás. No hace falta que pegue más: **hace cosas que no se pueden
hacer de otra manera**.

## Cómo se consigue

| Paso | Qué pasa |
|---|---|
| **1. Elegir** | Al renacer, una puerta más: habilidad nata, raza (cuando las haya) o **pareja**. Se elige una bestia de las que ya tienes |
| **2. El trato** | La bestia deja de usar Hatsus. Puede llevar **uno**, y tiene que ser tuyo, del Creador |
| **3. Luchar juntos** | Sube la **armonía**, de 0 a 100, y se queda para siempre |
| **4. Fundirse** | Desde 40 de armonía, con su tecla |

### La armonía

| Sube | Cuánto |
|---|---|
| Vencer a alguien al que habéis pegado los dos | +1, y +5 si es un jefe |
| Que uno pare un golpe que iba para el otro | +1 |
| Cumplir lo que le gusta (cada bestia pide una cosa) | +3 al día |

No baja nunca. Con farmeo no sirve: el mismo tipo de enemigo da la mitad cada vez, hasta el día siguiente.

| Armonía | Se abre |
|---|---|
| 40 | Fundirse 30 segundos |
| 60 | El **poder** de la pareja |
| 80 | 60 segundos |
| 100 | El **remate**, uno por fusión |

## Fundidos

- **Dura** 30 o 60 segundos. Después, cinco minutos de espera.
- **Tus Hatsus duermen.** En su lugar hay cuatro cosas: la ráfaga, el movimiento, el poder y el remate. Se cambia una caja de herramientas por otra; no se suman.
- **La ráfaga** es la misma para todas: golpes seguidos de la bestia por delante de ti mientras mantienes el clic.
- **El remate** gasta lo que quede de fusión.
- Si os tumban fundidos, os separáis con un cuarto de vida en vez de caer.

## Las nueve parejas

| Bestia | Movimiento | Poder | Remate |
|---|---|---|---|
| **Fénix** | Planear sin caer | **Rescoldo:** lo que se rompió o murió hace poco vuelve a estar entero. Bloques, objetos y heridas de los tuyos | Arde el suelo que has pisado en toda la fusión |
| **Kukulkán** | Correr por el aire en línea recta | **Trueque:** cambia de sitio dos cosas a la vista. Tú y un enemigo, dos enemigos, o un proyectil y quien lo tiró | Todo lo que ha volado vuelve a su dueño |
| **Kraken** | Agarrarse a paredes y techos | **Ocho manos:** quita lo que llevan en las manos y lo usa contra ellos | Las ocho a la vez sobre uno |
| **Bloop** | Hundirse en el suelo y salir por otro lado | **Silencio:** en un círculo no hay sonido, y sin sonido no se lanza Nen. Tampoco tú | El sonido que se ha tragado sale de golpe |
| **Dragón** | Salto con caída que abre el suelo | **Tesoro:** lo que tocas pasa a pesar como una montaña, o como una pluma | Aliento, con el peso que lleves reunido |
| **Grifo** | Picado desde lo alto | **Juicio:** marca una regla («no saltar», «no curarse»). Quien la rompe recibe el golpe | Se rompen todas las reglas a la vez |
| **Cerbero** | Tres sombras tuyas corren contigo | **Tres caminos:** haces una cosa, y las otras dos cabezas hacen lo que habrías hecho si no | Las tres muerden el mismo sitio |
| **Hidra** | Dejar atrás una piel que se lleva el golpe | **Otra cabeza:** cada golpe que te dan te da uno para devolver, guardado | Todos los guardados, seguidos |
| **Pegaso** | Doble salto y pisar el aire | **Un paso atrás:** vuelves a donde estabas hace tres segundos, con la vida que tenías | Tres segundos parados para todos menos tú |

Los poderes son nuestros. Si se mira otro mod para ver cómo resuelve algo, primero hace falta saber cuál es y ver su licencia (**D28**).

## Reglas para que no se desorbite

1. En una fusión entera no se quita más de lo que quitarían tus dos mejores técnicas en ese mismo tiempo.
2. En combates de jefe, lo que para el tiempo, mueve de sitio o quita el arma dura un tercio.
3. Contra otros jugadores no se paran segundos ni se quitan objetos.
4. Cada poder tiene una manera de esquivarlo, y se ve venir.

La CI jugará cada pareja contra los catorce jefes, como hace con los Hatsus y el Creador.

## Lo que hace falta de Blockbench

| Pieza | Para qué |
|---|---|
| La bestia suelta: `idle`, `walk`, `attack`, `cast` | Luchar a tu lado y la ráfaga |
| **Piezas de fusión** con los huesos del jugador (`head`, `body`, `right_arm`…) | Alas, cuernos, garras o cola sobre tu personaje. Van encima de la túnica y de la armadura, y siguen todas las animaciones |
| Una animación `fuse` de dos segundos | El momento de fundirse |

Con **una** bestia entera se puede construir todo el sistema. Las otras ocho son su poder y su dibujo. Propuesta para empezar: el **Pegaso** o el
**Fénix**, que son las que menos cuerpo nuevo piden.

## En el código

En su propio paquete, `fusion/`, sin nada de la historia de este mod: una pareja es una línea en una lista, con su movimiento, su poder y su remate. Así
sirve para las piezas reutilizables que pide el bloque 20.
