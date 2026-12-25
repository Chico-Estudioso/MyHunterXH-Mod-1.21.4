# Razas al renacer y recompensas de prestigio

Bloque 14 del [plan](PLAN-NUEVA-ERA.md). **Solo está anotado.** Las razas necesitan cuerpo propio y ese sale de Blockbench; no se construye
nada hasta tener los modelos. Pedido por el autor el 2026-12-25.

## La idea

Cada vez que renaces eliges **una de dos cosas**:

- una **habilidad nata**, como ahora; o
- **cambiar de raza**: otro cuerpo, con una habilidad suya, algo que se le da mejor y algo que se le da peor.

No se suman. Una raza no es «la buena»: es otra manera de jugar. Se puede volver a ser humano en el siguiente renacer, y las razas que ya
has sido se guardan, así que cambiar entre ellas no cuesta otra vuelta.

## Lote de razas

Los números son de partida, para tener de qué hablar.

| Raza | Para quién | Habilidad | Mejor | Peor | Modelo |
|---|---|---|---|---|---|
| **Humana** | Quien quiere la nata | La que elijas | — | — | El tuyo |
| **Hormiga Quimera** | Quien caza | **Fagogénesis:** comerse la pieza vencida da un rasgo de ella hasta el día siguiente | Salto y golpes sin arma | No se regenera comiendo comida normal | Antenas, cola, placas |
| **Kiriko** | Quien explora y engaña | **Muda:** tomar la forma de cualquier ser de tu tamaño. Los enemigos de esa especie no te atacan | Velocidad a cuatro patas | Menos defensa sin armadura | Zorro alto, dos posturas |
| **Autómata de Nen** | Quien planifica | **Cuerda:** guarda aura en frío y la suelta toda de golpe | No respira, ni come, ni se envenena | La vida no vuelve sola: se repara con gemas | Madera y juntas |
| **Coloso** | Quien aguanta | **Pie firme:** el primer golpe de cada enemigo no hace nada | Vida y empuje | Lento, y no cabe por una puerta | Humano a 1,4 de tamaño |
| **Hija del Agua** | Quien vive en la costa | **Marea:** el agua cura y conduce tu Nen | Nada y respira bajo el agua | En el desierto y en el Pantano pierde aura | Aletas y branquias |
| **Alma Atada** | Quien arriesga | **Segunda voluntad:** al caer, diez segundos como espectro para acabar la pelea y volver | Atraviesa a los enemigos con Zetsu | Mitad de vida | Cuerpo translúcido |
| **Hijo del Confín** | Quien llega al final | **Pulmón viejo:** en el Continente todo cuesta menos aura | Aguanta la presión sin técnica en un distrito | En el mundo normal su aura se recupera más despacio | Piel de corteza |
| **Ojos Escarlata** | Quien pelea al límite | **Escarlata:** por debajo de un tercio de vida, tus golpes cuentan como de tu tipo opuesto también | Todos los tipos un paso más cerca | Al apagarse, un minuto sin Nen | Humano con ojos nuevos |

**Qué hace falta de cada una:** `raza_<id>.geo.json` con los huesos del jugador (`head`, `body`, `right_arm`, `left_arm`, `right_leg`,
`left_leg`) y los suyos aparte, para que la armadura y las posturas de aura que ya hay sigan sirviendo.

**Orden propuesto:** Hormiga Quimera, Coloso y Ojos Escarlata primero. Son las que menos cuerpo nuevo piden.

## Recompensas de cada renacer

Hoy cada prestigio da un mineral, sus herramientas y el temple. Se añade **variedad, no fuerza**: el que lleva cinco renaceres tiene más
cosas que hacer, no golpes más fuertes.

| Prestigio | Ya da | Se añadiría |
|---|---|---|
| 1 | Habilidad nata, primer mineral | Un título y un color de aura |
| 2 | Segundo mineral | **Fundar tu clan** (bloque 12, ya con código) |
| 3 | Tercer mineral, Continente abierto | Primera **raza** y una postura de reposo |
| 4 | Cuarto mineral | Una estela al correr y otra ranura de Shu |
| 5 | Quinto mineral | Nombre propio para un Hatsu creado, visible para todos, y las dos últimas razas |

**Reglas para que no se desorbite**

1. Ninguna raza sube el daño máximo que se puede hacer. Cambian cuándo y cómo.
2. Una raza no sirve de atajo: la presión de los distritos, el aire y los jefes piden lo mismo a todas.
3. Lo que se añade por prestigio se nota en comodidad, aspecto y formas de jugar.
4. Se mide como todo: `BossCheck` y las líneas `ENEMIGO` con cada raza antes de darla por buena.

## Para decidir

| # | Pregunta | Por defecto |
|---|---|---|
| **D16** | ¿Raza **o** habilidad nata, o las dos? | O una u otra |
| **D17** | ¿Valen estas ocho razas? | Sí |
