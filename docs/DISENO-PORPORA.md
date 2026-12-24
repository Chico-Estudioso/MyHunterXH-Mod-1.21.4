# Pórpora — la isla del arco 3

Estado: hecho en #297, **sin confirmar en juego** (T28–T34). El Palacio, en el centro, llegó en #299 (T43).

![Mapa de la isla, boceto](img/porpora-mapa.png)

*Boceto de la pantalla. El plano sale del mismo código que genera el terreno.*

## La isla

Una isla fija, igual en todos los mundos, de unos 2 km. Seis zonas en gajos alrededor del centro. Está a 10.000 bloques del
origen: lo que ya se hubiera visitado de Pórpora sigue donde estaba.

| Zona | Paisaje | Se abre al vencer a | Lugares |
|---|---|---|---|
| Pradera de Salida | llanura y ríos | — | Santuario, Mercado de Naipe, Puerto Bruma, La Vuelta |
| Bosque Hueco | bosque cerrado, niebla | Illumi | Villa Pacto, campo de los ecos |
| Sierra de Hierro | montañas con nieve | Hisoka | la cantera |
| Costa de Razor | playa y acantilados | Razor | la pista de la playa |
| Pantano de Aura | ciénaga | Pouf | los seis faroles |
| Altiplano del Vacío | mesetas y cañones | Uvogin | el círculo del viento |
| Centro | el Palacio | cerrado hasta el arco 4 | — |

Entrar en una zona cerrada te devuelve al último sitio abierto, con un aviso de a quién hay que vencer.

![Poblaciones, dibujadas desde los planos](img/porpora-poblaciones.png)

![Campos de entrenamiento, dibujados desde los planos](img/porpora-entrenamientos.png)

![Los diez lugares vistos desde arriba](img/porpora-servidor.png)

*Esto ya no es un boceto: son los diez lugares tal como los genera el servidor, vistos desde arriba. Los colores son los de un
mapa de Minecraft.*

![El Palacio y el renacer, fotos del cliente](img/arco4-renacer.png)

*Arriba, la Tarjeta antes y después de caer ante el Primero; en medio, la elección de la habilidad nata; abajo, las posturas del
Palacio y la Tarjeta de quien ya ha renacido.*

## Cómo se juega

1. Al cerrar el arco 2 recibes la **Llave de la Pórpora**. Úsala: llegas al Santuario.
2. Dentro, la llave abre el **mapa**: guiarte a un lugar, viajar desde una población (200 Jenny), entrenar o volver a casa.
3. Cada campo tiene un maestro. Bronce, plata u oro; se cobra una vez al día por zona.
4. Naipe compra y vende cartas. En Villa Pacto se cogen contratos de la isla.
5. Las cartas de jefe se usan dentro de la isla. Vencer a un jefe abre la zona siguiente.
6. Si mueres, despiertas en el Santuario, salvo que tengas cama en la isla.

Se puede picar y construir, menos en los pueblos y en los campos de entrenamiento.

Enemigos, premios y dinero: [`BALANCE.md`](../BALANCE.md) §11. Todo se cambia en la sección `island` de la configuración.

## Dónde está cada cosa

| Carpeta | Qué hay |
|---|---|
| `dimension/island/` | Forma de la isla, zonas, lugares y planos. **Sin clases de Minecraft**, así que se puede dibujar sin abrir el juego |
| `worldgen/island/` | Lo convierte en terreno, biomas y edificios |
| `island/` | Reglas: fronteras, vecinos, enemigos, mapa, historia |
| `island/training/` | Un archivo por entrenamiento. Uno nuevo hereda de `Training` y se añade a `IslandTraining` |
| `gametest/IslandCheck` | La prueba de la CI: genera la isla en un servidor de verdad y juega los seis entrenamientos |

Para tocar un edificio: `SitePlan`. Para mover un lugar o cambiar qué jefe abre una zona: `IslandSite` e `IslandZone`.

## Para probar

`/hxh isla` te lleva al Santuario. `/hxh isla <lugar>` te lleva a cualquier otro y abre lo que haga falta: `mercado`,
`puerto`, `contratos`, `carrera`, `caceria`, `cantera`, `playa`, `cienaga`, `corriente`.

## Guardianes de Pórpora

| Enemigo | Tipo | Rol |
|---|---|---|
| Centinela | Potenciador | tanque cuerpo a cuerpo |
| Alquimista | Transmutador | a distancia |
| Espectro | Emisor | a distancia |
| Conjurador | Conjurador | a distancia |
| Titiritero | Manipulador | control |
| Vidente | Especialista | el más duro |

El nivel no es suyo: lo pone la zona (30–50).
