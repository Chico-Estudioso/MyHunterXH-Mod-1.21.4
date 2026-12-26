# La caza, los minerales y el Continente Oscuro

**Qué pidió el autor** 🟦 (2026-12-24):

- Un mineral nuevo por cada renacer, para fabricar objetos que hagan el mod más cómodo y den más poder.
- Que Pórpora vaya creciendo, desde la isla de ahora hasta el Continente Oscuro, muchísimo más grande.
- Que cazar sea interactivo: minijuegos en una pantalla pequeña para sacar cada parte de la presa.
- Que la caza mejore al personaje: habilidades, puntos, fuerza, prestigio, objetos y armaduras.
- Que la calidad dependa de con qué cazas y de lo fuerte que sea la presa.

Lo marcado con 🟨 es propuesta. **La caza (punto 1) y los minerales (punto 2) ya están en el juego**; la expansión, todavía no. La primera lámina son fotos del
juego; las demás imágenes, dibujos. Los números de la caza están en `BALANCE.md` §15.

![Las alfas, los cuerpos, el despiece y el equipo de caza](img/caza-en-juego.jpg)

*Fotos del juego, sacadas por la CI.*

## Cómo encaja todo

El Primero ya lo dice en el guion: *«Empieza otra vez. Y esta vez, tráeme algo que no haya visto»*. Eso une las tres ideas:

1. **Cazas** una presa fuerte y le sacas una pieza de rango alto.
2. **Se la ofreces** al Primero y renaces.
3. Tu aura **reconoce un mineral nuevo** y se abre una región más del Continente.
4. Con ese mineral y las piezas te haces **mejor equipo**, y puedes con presas que antes no.

Desde #306 se puede renacer cinco veces: el Primero vuelve a su sitio cuando te espera.

---

## 1. La caza

![Pantalla de despiece](img/caza-despiece.png)

Al caer una presa, su cuerpo se queda cuatro minutos. Clic derecho con un cuchillo y se abre el despiece. Cada parte es un minijuego y
**solo se intenta una vez**. El botín normal de Minecraft sigue cayendo igual: esto se añade, no quita nada.

- **Los animales y monstruos corrientes solo dejan cuerpo si los has marcado antes** (abajo). Si no, cualquier granja se llenaría. Gon te lo cuenta
  la primera vez.
- **Solo despieza quien la marcó**, la remate quien la remate. Si no hacía falta marca, quien dio el primer golpe.
- **No cae cualquier cosa.** Tiene que estar en la lista (`hunt/PreyBook`) y haberla herido un jugador. Lo que muere con `/kill`, de una caída o a
  manos de otro monstruo no deja cuerpo.
- **Doce cuerpos juntos como mucho**, a 24 bloques. Con el sitio lleno se va el que menos vale y, entre iguales, el más viejo. Cuerpos y duración se
  cambian en la configuración (`max_bodies` y `body_seconds`).
- No dejan cuerpo las crías, los enemigos de un capítulo ni los jefes de Greed Island, porque su arena se cierra.

### La marca de caza

![Dos vacas marcadas, una a medio marcar y otra sin marcar](img/marca-de-caza.jpg)

*Fotos del juego, sacadas por la CI.*

Idea del autor: en vez de que deje cuerpo todo lo que muere, se elige la presa. **No es un efecto.** Es un símbolo sobre ella, del color de tu
aura, que solo ves tú.

| Cómo se marca | Cuándo | Cuánto cuesta |
|---|---|---|
| **Con el Gyo** | Desde el nivel 15 | Aguantarle la mirada con el Gyo encendido. Un círculo se va cerrando a su alrededor y, a los dos segundos, queda marcada. Si se aparta la vista antes, vuelve a empezar, así que no se marca nada sin querer |
| **Con el cuchillo** | Mientras no tengas el Gyo | Clic derecho en el animal vivo. Sin el Gyo cortas a ciegas: **un cuchillo da para cuatro presas** |
| **Marca de manada** | Truco de Mauro, con el Pabellón a nivel 2 y 15 piezas **C** o mejores | Se marcan también las de su especie a 16 bloques. Agachándote, solo la que miras |

- **Dura diez minutos**, aunque se apague el Gyo. Da tiempo a marcarla, esconderse en Zetsu y pillarla por sorpresa. En ese orden: encender el Gyo te
  saca del Zetsu.
- **Seis a la vez como mucho.** Con una más, se va la marca más vieja.
- **No hace falta marcar** a las alfas, los colosos, las personas con Nen ni la presa enorme de los sucesos. Dejan su cuerpo siempre: sería muy
  injusto perder un Warden por un olvido.
- **No se marca** a las crías, a los animales de alguien, ni a la presa que otra persona ya ha marcado o está cazando.
- **Con el Gyo, el cuchillo dura mucho más**: un uso por cada parte, como antes. Es el motivo para querer el Gyo cuanto antes. El Cuchillo de Nen
  aguanta más también sin él: 18 presas.
- Todo se cambia en la configuración: `common_prey_needs_mark`, `mark_look_ticks`, `mark_seconds`, `mark_max`, `mark_herd_radius` y
  `knife_preys_without_gyo`.

### Los minijuegos

![Los cinco minijuegos y el resultado](img/caza-minijuegos.png)

| Minijuego | Para | Qué haces |
|---|---|---|
| **Corte** | Piel, escamas, plumas, seda | Sigues una línea con el ratón sin salirte |
| **Palanca** | Garras, colmillos, cuernos, huesos | Mantienes y sueltas en la franja verde. Si te pasas, se parte |
| **Aguja** | Veneno, tinta, ojos | Mantienes el pulso dentro de una banda que se mueve |
| **Latido** | Núcleos y corazones | Pulsas al ritmo, cuando el aro toca el centro |
| **Nodos** | El aura que queda en alguien con Nen | Memorizas en qué orden se encienden y los cierras |

Duran unos segundos, y más cuanto mejor es la presa. En la configuración se pueden apagar (`hunt.minigames`): entonces cada parte sale a media nota.

**La nota la pone el servidor.** Tu pantalla solo le manda lo que has hecho con el ratón, y él repite la partida igual. Así nadie se inventa una SS.

### La calidad

Usa las mismas letras que las cartas: D, C, B, A, S y SS.

**1. El techo lo pone la presa.** Por bien que cortes, una vaca no da una S.

| Nivel de la presa | hasta 9 | 10–24 | 25–44 | 45–64 | 65–84 | 85 o más |
|---|---|---|---|---|---|---|
| Techo | D | C | B | A | S | SS |

**2. Cuánto te acercas al techo depende de dos cosas:**

- **Con qué la has vencido.** Cada parte aguanta unas cosas y otras la estropean:

| Parte | La estropea |
|---|---|
| Piel, escamas, plumas, seda | Filo y fuego |
| Garras y cuernos | Fuego y explosiones |
| Caparazón | Fuego, puños y mazas |
| Colmillos y huesos | Puños, Ko y mazas |
| Ojos, veneno, tinta | Flechas y fuego |
| Núcleo y aura | Los Hatsus que hieren solo con aura, y que te viera venir: sale mejor si empezaste en Zetsu |

- **Tu pulso** en el minijuego. El Cuchillo de Nen ensancha las zonas buenas, y la aplicación *Despellejar* del hacha con Shu también, que hasta
  ahora no hacía nada.

Así elegir el Hatsu es parte de la caza: si quieres la piel, no uses fuego.

### Las presas

| Grupo | Cuáles | Partes |
|---|---|---|
| **Menores** | 32 animales y monstruos de Minecraft | 1 a 3 |
| **Alfas** | Una por zona de Pórpora. Crecen contigo casi a la par | 5 |
| **Personas con Nen** | Cazadores, criminales, Guardianes. Diecinueve, y solo si ya han despertado el Nen | Aura, bolsa e insignia |
| **Colosos** | Guardián anciano, Warden, Wither y dragón del End | 4 o 5 |
| **Bestias de Nen** | Las nueve de Blockbench (E3) | 6 o más |

**Las seis alfas no necesitan Blockbench para empezar.** Salen con modelos de Minecraft agrandados y con aura, y se cambian cuando haya modelo.
Además dan uso a objetos que se vendían y no servían para nada. Ahora solo los vende el Mercado Negro, y caros:

Cada alfa tiene su guarida: aparece por su zona, avisa al llegar y vuelve veinte minutos después de caer. Sus ataques se ven venir en el suelo, como los de los
jefes, y por debajo de media vida se enfurece. **Su objeto cae si le sacas bien su parte más conocida** (B o mejor), y hace falta uno para forjar de A en adelante.

| Zona | Alfa | Pieza que ya existe | Instinto |
|---|---|---|---|
| Pradera | Cucaracha de fuego | Pata de Cucaracha de Fuego | **Ascua**: al arder, unos segundos sin que te haga daño |
| Bosque | Lobo hueco | Fragmento de la Noche | **Rastro**: ves a los heridos a través de las paredes |
| Sierra | Tigre blanco | Garras de Tigre Blanco, Piel Blanca Plateada | **Zarpa**: el primer golpe desde Zetsu pega más |
| Costa | Tortuga de guerra | Hilo del Destino Leve | **Caparazón**: agachado, los proyectiles te hacen menos |
| Pantano | Acechador | Mandíbula del Acechador | **Trepar**: subes paredes |
| Altiplano | Gusano reptante | Diente del Gusano Reptante | **Temblor**: notas lo que se mueve bajo tierra |

**A las personas no se les corta nada** 🟨. Se les registra: descoser la insignia, forzar la bolsa y cerrar los nodos antes de que se disipe el aura. La bolsa
da Jenny y la insignia se entrega con clic derecho a cambio de reputación.
Pega con la historia, da minijuegos propios y evita que el mod se ponga macabro. Si lo prefieres más crudo, dímelo.

### Qué ganas tú

![La ofrenda y el estudio de una presa](img/caza-ofrenda-estudio.png)

| Lo que pediste | Cómo |
|---|---|
| **Puntos** | Completar el *estudio* de una especie es sacar todas sus partes en A, o en su techo si no llega. Cada alfa y cada coloso dan 1 punto de ficha; las demás, 1 por cada tres |
| **Habilidades** | El estudio de una alfa o una bestia da su **instinto**. Llevas uno; dos con prestigio 2 y tres con prestigio 4 |
| **Fuerza** | Armas y armaduras hechas con las piezas |
| **Prestigio** | Cada punto de estudio sube también el prestigio de tu rol, y las piezas raras serán lo que pida el Primero |

**Lo estudiado se queda al renacer.** Es el progreso que no se pierde. Todo está en el **Cuaderno de Caza**: clic derecho al aire con el cuchillo.

### El equipo de caza

Se hace en la **Forja de Nen**. El equipo hereda **la letra más baja** de las piezas que uses.

| Equipo | Se hace con | Su punto fuerte |
|---|---|---|
| Armadura de fiera | Pieles y garras | Fuerza |
| Armadura de escama | Escamas y caparazón | Defensa |
| Armadura de seda | Seda y plumas | Agilidad |
| Armadura de espectro | Núcleos y aura | Aura |
| Cuchillos | Hierro y cristal de Nen (los cinco minerales, más adelante) | Mejor pulso |
| Armas de caza | Colmillos, garras y cuernos | Estropean menos la pieza |

Dos reglas: un arma no puede hacer que sobren los Hatsus, y el equipo bueno **pide estrellas** después de renacer, como ya pasa con los viales.

---

## 2. Los minerales

![Equipo del Cazador](img/prestigio-equipo.png)

Cinco prestigios, cinco minerales. Están en el mundo desde el principio, pero **parecen piedra corriente** hasta que tu aura los reconoce. Con Gyo o En
se ven a través de la roca, igual que la mena de Nen.

| Prestigio | Mineral 🟨 | Dónde | Objetos de comodidad |
|---|---|---|---|
| 1 | **Ecolita** | Mundo normal, muy hondo | **Zurrón de ecos**: 27 huecos aparte que recogen solos piezas y minerales. **Baliza de eco**: guarda 3 sitios y te lleva |
| 2 | **Brasalma** | Nether | **Faja de viales**: bebe sola cuando te falta aura. **Fragua de bolsillo**: funde lo que picas y repara lo que llevas |
| 3 | **Purpurita** | Pórpora: Sierra y Altiplano | **Memoria de combate**: tres equipaciones de Hatsus y una tecla para cambiar. **Ojo rastreador**: te dice dónde hay presas y qué estás estropeando |
| 4 | **Vacuita** | Islas exteriores del End | **Bolsillo del vacío**: mesa, forja, alquimia y cofre de ender en cualquier sitio. **Botas ingrávidas**: doble salto y sin daño por caída |
| 5 | **Alborita** | Continente Oscuro; hasta que exista, bajo el Palacio | **Sello del alba**: al morir no pierdes nada. **Mano del origen**: reparte tus puntos y cambia de rol cuando quieras |

Los diez se colocan en la pantalla **Equipo del Cazador**. Funcionan siempre, **no ocupan inventario** y no hay que elegir entre ellos.

**El poder va aparte, en el temple.** Cada mineral sube un grado una pieza del equipo de caza, hasta +5. La pieza pone la base y el mineral la remata, así que
hay que cazar y renacer: con una sola de las dos cosas no basta.

### Volver a renacer 🟨

| Para llegar a | Hay que ofrecer |
|---|---|
| Prestigio 1 | Nada. Es la historia: te lo quita él |
| Prestigio 2 | Una pieza A |
| Prestigio 3 | Una pieza S |
| Prestigio 4 | Una S de otra especie |
| Prestigio 5 | Una SS |

- Además hay que volver a ★5 (★4 para el segundo, desde #319: la segunda vida se hacía larga), y **nunca es a la fuerza**: del segundo en adelante eliges tú.
- Se pierde y se queda lo mismo que ahora, según la tabla del guion.
- Vuelves a elegir habilidad nata, con más puntos para montarla cada vez.
- Minerales, piezas y objetos no se tocan.

### Cómo ha quedado (#306)

- Además de ★5 hay que haber vencido otra vez a los siete jefes, porque son los que abren el Palacio.
- Las vetas no las pone el generador del mundo: aparecen alrededor de quien reconoce el mineral. Así salen también en mundos que ya existían.
- Ningún objeto pide cosas del Gacha: solo mineral y piezas de caza.
- La Baliza no funciona en Greed Island, para no saltarse el camino de las cartas.
- La Alborita está dentro de la montaña del Palacio. Por eso ahí se puede picar por debajo de la altura 90.

---

## 3. De la isla al Continente

Esta parte ha cambiado: ahora es el **tercer acto**, con historia propia y seis distritos. Está en [`DISENO-CONTINENTE-OSCURO.md`](DISENO-CONTINENTE-OSCURO.md).

---|---|---|
| **0. La isla** | La de ahora, con sus seis alfas | 2 km |
| **1. Las Seis Bestias** | Seis islotes alrededor, con una bestia de Nen en cada uno: grifo, fénix, Kukulkán, cerbero, hidra y pegaso | A 2,5 km |
| **2. El mar interior** | El barco de Puerto Bruma. En el agua viven el kraken y el bloop; el dragón guarda la llegada | 10 km de lado a lado |
| **3. El Continente Oscuro** | **Rodea el mar por completo y no tiene borde.** Cuanto más te alejas, más fuerte es todo | Sin límite |

El Continente se reparte en cinco regiones, y cada prestigio abre una. Cada una tiene sus presas y, al fondo, una **calamidad**: los cinco Alientos de Calamidad
ya existen como objetos y hoy no sirven para nada.

| Región 🟨 | Se abre con | Al fondo |
|---|---|---|
| I · Tierra Roja | Prestigio 1 | Brion |
| II · Dunas de Hueso | Prestigio 2 | Hellbell |
| III · Selva Muda | Prestigio 3 | Ai |
| IV · La Grieta | Prestigio 4 | Pap |
| V · Blanco Sin Fin | Prestigio 5 | Zobae |

**Se puede hacer sin otra dimensión.** La forma de la isla es una función de `x` y `z`, y fuera de ella solo hay mar: el Continente es otra función a partir de los
5 km del centro. Hay que mover una cosa: los retos de jefe a pleno poder se montan en el cielo, a unos 10 km, y caerían encima. Es un cambio pequeño.

---

## Orden de trabajo 🟨

| Bloque | Qué | Necesita Blockbench |
|---|---|---|
| **7. La caza** (K1–K6) | Cuerpo, minijuegos, calidad, presas, estudio y equipo | No |
| **8. Los minerales** (N1–N4) | Ofrenda, cinco minerales, diez objetos y temple | No |
| **9. El Continente** (C1–C9) | Mundo e historia del tercer acto | No |

Primero la caza porque se puede jugar desde el primer día, mientras que un mineral de prestigio no lo ve nadie hasta acabar la Parte 1.

### Lo que tienen que traer las nueve bestias (E3)

Además de lo que pide el plan, un **punto con nombre** en cada parte que se pueda sacar: `parte_piel`, `parte_garras`, `parte_nucleo`… De ahí salen los números que
se ven sobre el modelo. En Blockbench es un *locator*: tarda segundos en ponerse.

## Por confirmar

Con cada una va lo que haré si no dices nada.

| # | Pregunta | Por defecto |
|---|---|---|
| **D8** | ¿A las personas se les corta algo o se les registra? | Se les registra |
| ~~**D9**~~ | ¿Renacer otra vez pide una ofrenda y volver a ★5? | ✅ **Sí, y ★4 para el segundo** (#319) |
| **D10** | ¿Cinco prestigios, cinco minerales y cinco regiones? | Sí |
| **D11** | ¿Lo estudiado se queda al renacer? | Sí |
| **D12** | ¿Te gustan los nombres de minerales, alfas y regiones? | Los de aquí |
