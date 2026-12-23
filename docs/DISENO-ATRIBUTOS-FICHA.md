# Ficha del Cazador — atributos, hexágono y comparación

**Qué pidió el autor** 🟦: rediseñar la Tarjeta con la ficha técnica del personaje y un hexágono de atributos; que
los atributos se entrenen; que entrenar dé también unos pocos puntos para repartir; mini bonificaciones; que se vea
el esfuerzo, y poder **compararte con el enemigo** para saber qué mejorar y no perder siempre.

Lo que va marcado con 🟨 es propuesta. **Construido en #295**, sin confirmar en juego. Todas las cifras están en
`NenConfig`, sección `attributes`.

![Las cuatro pestañas](img/ficha-pestanas.png)

*Las cuatro pestañas con las medidas del código. Es un dibujo, no una captura del juego.*

![Boceto de la ficha](img/boceto-ficha.png)

*Boceto a tamaño real de GUI. Colores y textos orientativos.*

## Los seis atributos 🟨

| Atributo | Qué mejora | Al 100 |
|---|---|---|
| **Fuerza** | Daño cuerpo a cuerpo y Ko | +30 % |
| **Resistencia** | Vida y cuánto protege tu Ten o Ken | +10 de vida y defensa completa |
| **Agilidad** | Velocidad al moverte y al golpear | +20 % / +15 % |
| **Aura** | Aura máxima | +30 % |
| **Control** | Coste de las técnicas y regeneración | −20 % / +30 % |
| **Percepción** | Alcance de En, duración de Gyo y lo que lees del rival | +50 % |

No es el hexágono de **tipos** de Nen, que sigue igual y dice qué técnicas se te dan bien. Este dice lo fuerte que
eres. Para que no se confundan, el de atributos siempre lleva los nombres escritos en los vértices.

## Cómo suben

Cada atributo va de 0 a 100 y suma dos partes. En el hexágono se ven con dos tonos:

- **Entrenado (hasta 60).** Sube solo, haciendo cosas. Es el esfuerzo.
- **Puntos (hasta 40).** Los repartes tú. Es la decisión.

| Atributo | Se entrena con | Dónde se engancha en el código |
|---|---|---|
| Fuerza | Golpes de Ko y a puño, ganar sparrings | `CombatNenEvents`, `NenMentor` (sparring) |
| Resistencia | Recibir golpes con Ten o Ken, ganar en el Coliseo | `CombatNenEvents`, `HeavensArena` |
| Agilidad | Correr con el aura activa, esquivar (carreras de Greed Island, pendiente) | `AttributeBonuses` |
| Aura | Aguantar Ren, gastar aura en Hatsus | `AttributeBonuses`, `HunterAttributes.onHatsuCast` |
| Control | Lanzar Hatsus, meditar | `ActivateHatsuPacket`, `NenMeditation` |
| Percepción | Mantener En y Gyo, descubrir fichas del bestiario | `AttributeBonuses`, `Bestiary` |

**Contra el farmeo:** tope diario por atributo, como ya hace la meditación, y cuanto más alto está uno, más cuesta.

**Puntos disponibles en una partida:** unos 104 de los 240 que harían falta para llenarlo todo. Se puede ser
completo, pero no perfecto en todo.

| Fuente | Puntos |
|---|---|
| 1 cada 2 niveles de Cazador | 50 |
| 1 por cada 10 de *entrenado*, en cada atributo | 36 |
| 1 por logro de Nen | 11 |
| 1 por jefe de Greed Island | 7 |

## Mini bonificaciones 🟨

Se desbloquean al llegar a 30, 60 y 90 en un atributo.

| Atributo | 30 | 60 | 90 |
|---|---|---|---|
| **Fuerza** | Tus puños empujan más | Ko agrieta el suelo | El primer golpe del combate cuenta como Ko a medias |
| **Resistencia** | Menos retroceso | Un golpe mortal te deja a 1 de vida (cada 10 min) | Ken ya no gasta aura |
| **Agilidad** | Caes mejor | Esquiva corta con doble toque | Tras esquivar, tu siguiente golpe es crítico |
| **Aura** | Regeneras algo con el aura apagada | El colapso dura la mitad | Ren empieza sin recarga una vez por combate |
| **Control** | Ves el coste real antes de lanzar | Una técnica de cada 5 sale a mitad de precio | Puedes moverte mientras canalizas |
| **Percepción** | Gyo muestra la vida del rival | Gyo muestra su hexágono completo | Te avisa antes de un ataque por la espalda |

## Compararte con el enemigo

Cada enemigo tendrá su hexágono, calculado con **los mismos números con los que pelea**. Así la comparación no
engaña. Se ve en dos sitios:

1. **En combate, con Gyo:** un hexágono pequeño junto al enemigo, el tuyo encima del suyo.
2. **En la Tarjeta, pestaña Comparar:** cualquier rival que ya tengas en el Bestiario.

Debajo, un veredicto y **un consejo concreto**, no solo números:

> **Arteria Carmesí** — *Reñido.* Te gana en **Control** (+18) y **Percepción** (+9).
> Consejo: aguanta 3 combates con Ken o medita 5 minutos antes de volver.

El veredicto compara cuánto tardarías en matarlo con cuánto tardaría él, contando tu arma y tu armadura. No sale de
restar hexágonos: se puede tener más de casi todo y perder.

| Cómo saldría la pelea | Veredicto |
|---|---|
| Ganas de sobra | Pan comido |
| Ganas | Favorable |
| Igualada | Reñido |
| Pierdes si no usas bien tus Hatsus | Peligroso |
| Pierdes seguro | Huye |

Percepción baja = lectura incompleta: con menos de 60 no lees Control ni Percepción, y con menos de 30 tampoco Aura.

## La Tarjeta nueva

Cuatro pestañas en vez de una lista larga: **Ficha** (retrato, identidad y hexágono), **Atributos** (repartir
puntos y ver bonificaciones), **Hazañas** (lo dinámico de ahora) y **Comparar**.

Reglas que ya fijaste y se respetan:

- Nada estático: fuera reputaciones fijas, chips de roles y texto de "Subir XP". Quedaban los **fragmentos de
  estrella**, que también pediste quitar: se van a la pantalla de misiones, donde ya aparecen.
- Extiende `NenScreen` (sin desenfoque) y lleva botón de volver.
- 3D donde aporta: en Comparar el rival sale en grande y sigue al ratón (`NenUI.entityModel`). La única excepción es el
  **jugador**, que va en pequeño: `mc.player` a gran tamaño deja la pantalla en negro (pasó en el Creador).

## Por qué hace falta tocar el balance a la vez

Calculado con las fórmulas del código y la config por defecto, sin contar armadura. **No está probado en juego.**

Hoy el combate funciona casi como un interruptor. A ★3, el Corazón Escarlata te quita **1,6** de vida por golpe si
llevas Ten, y **19,4** si solo tienes el aura encendida. Casi todo depende de si pulsaste una tecla y casi nada de
lo que has entrenado.

Propongo que el atributo **Resistencia** decida cuánto de esa defensa aprovechas: del 55 % con 0 puntos al 100 %
con 100.

| Enemigo (jugador a su rango, con Ten) | Hoy | Con enemigos a su nivel · Resistencia 0 / 50 / 100 |
|---|---|---|
| Miembro Púrpura (★1) | 4,0 por golpe | 7,2 / 5,9 / 4,6 → aguantas 4 / 5 / 6 golpes |
| Arteria Carmesí (★2) | 3,2 por golpe | 10,7 / 7,6 / 4,5 → aguantas 3 / 4 / 6 golpes |
| Corazón Escarlata (★3) | 1,6 por golpe | 14,4 / 8,6 / 2,9 → aguantas 2 / 4 / 10 golpes |

Así entrenar se nota de verdad. "Con enemigos a su nivel" se refiere al arreglo F1 del
[plan](PLAN-NUEVA-ERA.md): hoy todos los enemigos con Nen salen a nivel 1 por un fallo.

## Notas técnicas

- `INenCapability` guarda por atributo el **esfuerzo**, los puntos puestos y el esfuerzo de hoy. Lo entrenado sale del
  esfuerzo, y los puntos ganados se **calculan** de nivel, entrenamiento, logros y jefes: así no se cobran dos veces.
- Los enemigos no tienen atributos. Con valor 0 todos los efectos son neutros y su dificultad no cambia.
- Muchos Hatsus pegan con la misma fuente de daño que un puñetazo. `AttributeBonuses.isMelee` los distingue.
- Aplicación en un único `HunterAttributes`, hermano de `ClanAttributes`, con ids de modificador estables.
- El perfil del enemigo sale de `NpcDef` / `CombatProfile` más su nivel de Nen. No se escribe a mano.
- El hexágono se dibuja con `NenUI.radarGrid` y `NenUI.radarShape`.
- Al renacer (arco 4) los atributos vuelven a 0 y los récords se quedan.
