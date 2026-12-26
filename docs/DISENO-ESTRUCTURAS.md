# Diseño — Los edificios del mundo

La fase 3 del [bloque de razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md#en-qué-orden). Lo pidió el autor: los edificios y los bloques de antes del Continente eran demasiado básicos para cómo está hoy el resto del mod.

**Se cambia cómo son, no qué hacen.** La gente, los tablones, la forja, el banco, los capítulos de la historia y dónde sale cada uno son los mismos.

## Los diecisiete

| Edificio | Antes | Ahora |
|---|---|---|
| **Puesto del Examen** | Una caseta | Una torre de guardia con su patio, sus estandartes y la mesa del examen |
| **Puesto de Cazadores** | Una caseta con un tablón | Un albergue con porche, chimenea, camas y almacén |
| **Sede de la Asociación** | Una caja grande | Un palacete con cuatro torres, vestíbulo, escalinata, biblioteca y cámara del banco |
| **Campo de entrenamiento** | Un suelo con maniquíes | Una pista vallada, con maniquíes, dianas, piedras de meditación y la forja bajo techo |
| **Guarida de la mafia** | Un sótano vacío, con los cofres vacíos | Una taberna de tapadera y, debajo, la sala del jefe. Los cofres ya llevan algo |
| **Taller del refugio** | Una caja reforzada | Un almacén con muelle de carga, tuberías y la nave donde se saca el aura |
| **Casa de subastas** | Una sala con bancos | Un teatro, con fachada, palcos, telón y escenario |
| **Las casas de los instructores** | Las seis salían del mismo plano | Seis edificios distintos: dojo (Biscuit), circo (Hisoka), faro (Morel), mansión (Silva), templo (Kortopi) y torre del viento (Ging) |
| **Campamento militar** | Cuatro tiendas sueltas | Una empalizada con torres, tiendas, cocina y la tienda del mando |
| **Yacimiento de Nen** | Una bola de mena | Una geoda hueca, con agujas de cristal y lo que dejó quien la encontró |
| **Campamento de Pórpora** | Tiendas moradas | Un fortín de cristal con su altar |
| **Mina de Pórpora** | Un agujero | Una cantera en espiral, con su grúa y sus vagonetas |

![Los diecisiete, más el sótano de la guarida, en un mundo cualquiera. Fotos del juego](img/estructuras.jpg)

## Cómo se colocan

- **Buscan el sitio más llano y seco** de su trozo de terreno. Si no hay ninguno que valga, ahí no salen: antes quedaban colgando de un monte o metidos en un lago.
- **Miran hacia cualquier lado.** Antes, todos tenían la puerta en el mismo.
- **El terreno se adapta** a su suelo, también en los que tienen sótano, y debajo llevan cimientos.
- **En una partida que ya existe**, los edificios que ya habían salido se quedan como están: el GPS y la historia los siguen encontrando. Los nuevos salen en el terreno que aún no se ha visitado.

## Los bloques

![Los dieciocho bloques, antes y después. Texturas del juego](img/bloques-nuevos.png)

Dieciocho, a 16×16 como los de Minecraft, y con la cara de arriba distinta cuando tiene sentido: los tablones, la forja, la cámara, el maniquí, las lámparas, la piedra de meditación y el tronco. La hierba de Pórpora ya cae por los lados.

## Para tocarlos

| Qué | Dónde |
|---|---|
| Qué edificios hay, cuánto ocupan y qué cuesta aguantan | `worldgen/site/Site` |
| Los planos | `worldgen/site/*Plans`: Asociación, hampa, instructores y lo salvaje. Sin clases de Minecraft |
| Piezas sueltas que se repiten (tejados, muros, tiendas) | `worldgen/site/Kit` |
| Ponerlos en el mundo | `SiteStructure` (dónde) y `SitePiece` (cómo). Uno para todos |
| Lo que llevan los cofres | `SitePiece.fill` |
| Las texturas | `art_templates/world_blocks/generar.py` |

- **Un plano no se da por bueno a ojo.** `SiteWalk` lo recorre a pie desde fuera y dice si alguien está metido en una pared, si no se llega a un cofre o si algo estorba en la sala donde se pelea. Lo mira `SiteTests` en la CI.
- **Las fotos** salen de un mundo normal, con sus montes: `client/dev/SiteCheck`, parte `edificios` de las pruebas del cliente. Deja una línea `EDIFICIO` por cada uno.
