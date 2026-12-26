# Razas al renacer y recompensas de prestigio

Bloque 14 del [plan](PLAN-NUEVA-ERA.md), pedido por el autor el 2026-12-25.

- **Las recompensas de cada renacer están hechas** (#311), menos las que son una raza. También hay cuatro habilidades natas más para elegir.
- **Las razas de aquí son la primera idea.** Las que se van a hacer están en [`DISENO-RAZAS.md`](DISENO-RAZAS.md): se eligen al crear el personaje, no al renacer.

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

Cada prestigio da un mineral, sus herramientas y el temple. Además deja algo **que se ve o que ahorra tiempo**: quien lleva cinco renaceres tiene más cosas
que hacer, no golpes más fuertes.

| Prestigio | Ya daba | Deja además |
|---|---|---|
| 1 | Habilidad nata, primer mineral | Título **Quien volvió** y aura **Rescoldo** |
| 2 | Segundo mineral | Postura de reposo **Brazos cruzados** |
| 3 | Tercer mineral, Continente abierto | Posturas **Manos a la espalda** y **Sentarse** · *Primera raza (falta Blockbench)* |
| 4 | Cuarto mineral | **Estela de ascuas** al correr y **Dos usos de Shu** en cada herramienta de trabajo |
| 5 | Quinto mineral | Título **Cinco vidas**, aura **Aurora**, **Estela de relámpago** y **Firma** · *Las dos últimas razas (falta Blockbench)* |

![El espejo, una estela, una postura de reposo y la firma](img/prestigio-espejo.jpg)

*Fotos del juego, sacadas por la CI.*

- Todo se pone y se quita en **El espejo**, un botón del Equipo del Cazador. De cada clase se lleva una cosa, y ahí salen también los títulos y auras del Sin Nombre.
- **Postura de reposo:** sale sola al quedarse quieto un momento. Cualquier cosa que hagas la quita, y no te esconde.
- **Dos usos de Shu:** solo pico, hacha, pala, azada y caña. En las armas sigue siendo uno, para que no pegue más. Cada uso tiene su propia espera al cambiarlo.
- **Firma:** quien te ve lanzar un Hatsu creado por ti lee su nombre sobre tu cabeza. Si vas invisible, no sale.
- A quien ya había renacido se le entrega lo suyo al entrar.

**Reglas para que no se desorbite**

1. Ninguna raza sube el daño máximo que se puede hacer. Cambian cuándo y cómo.
2. Una raza no sirve de atajo: la presión de los distritos, el aire y los jefes piden lo mismo a todas.
3. Lo que se añade por prestigio se nota en comodidad, aspecto y formas de jugar.
4. Se mide como todo: `BossCheck` y las líneas `ENEMIGO` con cada raza antes de darla por buena.

## Para decidir

| # | Pregunta | Por defecto |
|---|---|---|
| **D21** | ¿Valen las cuatro natas nuevas y lo que deja cada renacer? | Sí, ya está hecho así |
| **D16** | ¿Raza **o** habilidad nata, o las dos? | O una u otra |
| **D17** | ¿Valen estas ocho razas? | Sí |
