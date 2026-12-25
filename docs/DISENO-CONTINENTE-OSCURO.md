# Diseño — El Continente Oscuro (tercer acto)

La tercera parte del mod. Empieza al renacer por **segunda** vez y termina cuando puedes hacerlo por **tercera**.

- 🟦 **Decidido** por el autor (2026-12-24). 🟨 **Propuesta** mía: se puede cambiar.
- Historia y diálogos: [`GUION-HISTORIA.md`](GUION-HISTORIA.md), Parte 3. Estado: [`SEGUIMIENTO.md`](SEGUIMIENTO.md), bloque 9.

![El mapa, sacado del propio generador](img/continente-mapa.png)

## El recorrido

```mermaid
flowchart LR
    A[Renaces por<br/>segunda vez] --> B[Mafias:<br/>la semilla]
    B --> C[El árbol y<br/>su fruto]
    C --> D[Greed Island:<br/>te recuerdan]
    D --> E[El Primero abre<br/>las Puertas]
    E --> F[Seis distritos]
    F --> G[Cinco Alientos]
    G --> H[Tercer renacer]
```

🟦 **La meta es renacer por tercera vez**, y tiene que verse siempre: el Primero pide los cinco Alientos de Calamidad, y el mapa y la guía cuentan cuántos llevas.
Lo que hay detrás de la Segunda Muralla es el cuarto acto: [`DISENO-SEGUNDA-MURALLA.md`](DISENO-SEGUNDA-MURALLA.md).

## El mundo

Es la misma dimensión de Pórpora: la isla de siempre queda en el centro y el resto la rodea. **Vale también en partidas ya empezadas**, en el terreno que aún no se
haya generado.

| Desde el centro | Qué hay |
|---|---|
| 0 – 1.900 | La isla de Pórpora, igual que estaba |
| 1.900 – 3.400 | **Mar de Möbius**, con arcos de roca y pecios de la primera expedición |
| 3.400 – 3.800 | **El Confín**: un muro de 130 bloques. No se rompe |
| 3.490, al sur | 🟦 **Las Puertas**: 90 bloques de alto y dos guardianes de piedra |
| 3.800 – 6.500 | Los **seis distritos** del tercer acto |
| 6.500 – 6.760 | **Segunda Muralla**, con tres puertas selladas |
| 6.760 – 9.020 | Los **tres distritos** de la próxima actualización. Ya se ven; no se entra |

Del embarcadero a las Puertas hay unos 5 minutos en barca. A partir de ahí se viaja por los faros.

### Los distritos

![Doce de los lugares](img/continente-lugares.png)

| # | Distrito | Cómo es | Calamidad | Guarida | Maravilla |
|---|---|---|---|---|---|
| 1 | **El Umbral** | Bosque muerto con zarpazos en el suelo | — | — | El Árbol Caído: 230 bloques de tronco hueco |
| 2 | **Tierra Roja** | Volcanes con ríos de lava | **Brion**, la planta | Un laberinto | La Mano |
| 3 | **Dunas de Hueso** | Dunas y costillares | **Hellbell**, la campana | Un campanario de costillas | El Titán |
| 4 | **Selva Muda** | Selva cerrada. No se oye nada | **Ai**, el gas | Un claro con ocho árboles | El Árbol Madre |
| 5 | **La Grieta** | Mesetas partidas por simas, con puentes de roca | **Pap**, la bestia | Un nido en el fondo de una sima | La Aguja |
| 6 | **Blanco Sin Fin** | Sal hasta donde alcanza la vista | **Zobae**, la que no deja morir | Una sala sin paredes | El Ojo |
| 7 | **Las Fraguas** | Ceniza y lagos de lava | Tizne 🟨 | Más adelante | La Cadena |
| 8 | **Mar Colgante** | Islas que flotan sobre un mar | Numa 🟨 | Más adelante | La Ballena |
| 9 | **Tierra Viva** | El suelo es carne | Nana 🟨 | Más adelante | La Boca |

Entre un lugar y otro hay restos sueltos de unas 30 clases, uno cada 176 bloques más o menos.

🟦 **No hay ni una entidad.** Bestias, calamidades y personas esperan a Blockbench. Lo que se encuentra es terreno, ruinas, cofres y cuadernos.

## Cómo se avanza 🟨

Hecho en #308. Cifras: `BALANCE.md` §17.

1. **El aire** 🟦. Desde el Confín hacia fuera no se respira. Hace falta haber comido el fruto del árbol; sin él, te ahogas como bajo el agua.
2. **La presión.** Cada distrito empuja con su Nen. Hay una técnica básica que lo aguanta; sin ella, la presión sube hasta hacer daño. En el campamento, los faros y los
   distritos liberados no hay.
3. **Tres sellos.** Se encienden aguantando a su lado.
4. **La guarida.** Con los tres sellos encendidos se abre. Es una prueba sin enemigos: el Aliento de la calamidad, que hay que aguantar de pie.
5. **Distrito liberado.** Se queda el Aliento, se abre el siguiente y 🟦 **las cartas de Pórpora funcionan ahí**.

| Distrito | Técnica que aguanta | Por qué |
|---|---|---|
| El Umbral | Ten | Lo primero que se aprende: que tu aura no se escape |
| Tierra Roja | Ren | La planta absorbe lo débil |
| Dunas de Hueso | Zetsu | La campana oye el aura |
| Selva Muda | Gyo | El gas no se ve |
| La Grieta | Ken | Cae de todas partes |
| Blanco Sin Fin | Ryu | Hay que repartir lo que queda |

Los **faros** se encienden al llegar. Desde cualquiera se viaja a otro, y cada uno guarda una hoja del cuaderno de la primera expedición: así se cuenta la historia sin
personajes.

## Lo que cambia al renacer

| | Antes | Ahora |
|---|---|---|
| Arco 2 | Se hacía una vez | 🟦 Se repite en cada vuelta. En la tercera hay una semilla en lugar del talismán |
| Pórpora | Igual siempre | 🟦 Te recuerdan: enemigos y jefes son un poco más duros en cada vuelta |
| Tercer renacer | Una pieza de caza S | 🟦 Los cinco Alientos de Calamidad |

## Por dentro

- `dimension/continent/`: forma, lugares, planos y pintura, **sin clases de Minecraft**. Se cambian ahí.
- `worldgen/continent/`: lo que lo pone en el mundo. Un chunk cuesta menos de 3 ms de más.
- `ContinentCheck` genera en la CI los 42 lugares y un resto por distrito, y los compara bloque a bloque con su plano.
- Para verlo: `/hxh continente <lugar>`. Para jugar un distrito con todo lo anterior hecho: `/hxh expedicion <distrito> [guarida]`.
- `expedition/`: las reglas del tercer acto. El orden de los distritos, en `Districts`; lo que lleva hecho cada jugador, en `ExpeditionState`.
- `ExpeditionCheck` lo juega entero en la CI, y las cinco guaridas dos veces: quieto y reaccionando.

## Por confirmar

| # | Pregunta | Por defecto |
|---|---|---|
| **D13** | ¿Te gustan los nombres de las tres calamidades nuevas (Tizne, Numa, Nana)? | Los de aquí |
| **D14** | ¿El fruto se come una vez y vale para siempre? | Sí |
| **D15** | ¿Qué técnica aguanta cada distrito? | Las de la tabla |
