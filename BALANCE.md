# Balance del Nen — Referencia

> Documento de referencia para afinar el balance. Valores extraídos del código (`NenConfig`,
> `NenTier`, `NenAttributes`, `NenProgression`, `Bosses`, registro de Hatsus). Actualizar al cambiar.

## 1. Posturas de aura (`nen/technique/Stances`)
Solo una a la vez. Al soltar Ren, Ken o Ryu se vuelve a Ten.

| Postura | Nivel | Tu golpe | Defensa | Golpe con aura que te entra | Aura |
|---|---|---|---|---|---|
| **Ten** | 5 | ×1,2 | base | ×1,5 | recupera |
| **Ren** | 10 | **×1,6** | como Ten | ×1,5 | −4/s |
| **Zetsu** | 20 | sin aura | ninguna | ×2,5 | **recupera ×2** |
| **Ken** | 25 | sin aura | **la mejor** | ×1,0 | −1/s |
| **Ryu** | 50 | ×1,4 | a medias entre Ten y Ken | ×1,25 | −1,5/s |

Aura encendida sin postura: ×1,8. Sin Nen o con el aura apagada: ×2,5.

**Cuánto pasa de un golpe de 10** a nivel 30 o más, sin armadura (fórmulas del código):

| | Resistencia 0 | Resistencia 100 |
|---|---|---|
| Ten o Ren | 5,1 | 1,0 |
| Ryu | 3,9 | 0,7 |
| Ken | 2,7 | 0,3 |

Si el golpe lleva aura, se multiplica además por la columna de arriba.

**Ren.** Recarga = 1,5 × lo que lo hayas aguantado, entre 10 y 60 s. Antes era fija: usarlo dos segundos costaba lo mismo que
agotarlo.

**Ko** (nivel 30). Coste: 40 / 45 / 50 / 60 % del aura **máxima** según el tramo. Hay 10 s para dar el golpe; si no, devuelve la
mitad. Solo lo gastan los golpes a puño.

**Gyo** (nivel 15). 8 s encendido y 10 s de recarga: un 44 % del tiempo. Antes, 15 y 30: un 33 %. Con Percepción 100, 12 y 10: un 55 %.

**In** (nivel 25, sección `in`). Un 30 % más del aura que cueste el Hatsu y 20 s de recarga. No multiplica el daño. A un jefe le entra como recién terminado un ataque: su aura para el 70 % en vez del 80 %, o sea,
×1,5. Neferpitou y, desde su segunda fase, Meruem lo ven. Lo que le escondan a quien juega avisa siempre con 40 ticks (50 con Percepción 100), y el Gyo encendido en los 20 primeros deja al otro
abierto 30.

**En** (nivel 35). −0,25/s y, mientras está puesto, no recuperas aura.

| Tramo | Nivel | Ko | Defensa Ten | Defensa Ken |
|---|---|---|---|---|
| Principiante | 0–4 | ×6 | 30 % | 50 % |
| Avanzado | 5–14 | ×12 | 55 % | 75 % |
| Experto | 15–29 | ×20 | 75 % | 90 % |
| Élite | 30+ | ×40 | 90 % | 97 % |

La Resistencia decide qué parte de esa defensa usas: del 55 % (Ten) o el 75 % (Ken) al 100 %.

## 2. Recuperar aura (`NenRegeneration`)
Es una parte del total, así que llenarse tarda lo mismo a cualquier nivel.

| | En combate | Fuera de combate |
|---|---|---|
| Ten, o aura encendida | 4 min | 80 s |
| Zetsu | 2 min | 40 s |
| Aura apagada | 8 min | 2 min 40 s |

El Control, el clan, las mejoras de Hatsu y la Manzana de Nen lo aceleran. Con Aura 30, apagada recupera como encendida.

## 3. Aura y progresión (`NenProgression`)
| Dato | Valor |
|---|---|
| Aura máx. base (nv1) | 100 |
| Aura por nivel | +4.3 (≈311 nv50, ≈527 nv100) |
| Nivel desde XP | `floor(√(xp/4))+1` |
| Daño Nen por nivel | +2%/nivel, máx **+200%** (×3) |
| Nivel por rango | ★1 = 12 · ★2 = 23 · ★3 = 39 · ★4 = 62 |

Con esos niveles, los arcos 2 y 3 van abriendo Zetsu, Ken, Ko y En. El juego avisa al llegar, con su tecla.

## 4. Bonos pasivos al desbloquear Nen (`NenAttributes`)
Escala con `0.30 + 0.70 × (aura/auraMáx)` (salvo vida). Tier = 1–4.
| Tier | +Vida | +Daño | +Armadura | +Dureza | +Resist. empuje |
|---|---|---|---|---|---|
| 1 | +2 | +0.5 | +1.5 | +1.0 | +0.05 |
| 2 | +4 | +1.0 | +3.0 | +2.0 | +0.10 |
| 3 | +6 | +1.5 | +4.5 | +3.0 | +0.15 |
| 4 | +8 | +2.0 | +6.0 | +4.0 | +0.20 |

> El poder real del Nen vive en **resistencias Ten/Ken (30–97%) + Ko (×6–40) + multiplicador vs
> sin-aura (×2.5)**, no en los puntos de armadura (modestos a propósito).

## 5. Daño de Hatsu (`HatsuTechnique`)
**Daño = base × `hatsu.damage_multiplier` (1,75) × carga × maestría × mejoras del Árbol × `auraScale`**, y al llegar, como cualquier golpe
con Nen: × postura de quien ataca × lo expuesto que esté el rival (sin Nen, 2,5) × nivel (+2 % por nivel, hasta ×3) − su defensa.

- **Maestría** (`HatsuMastery`, sección `hatsu_mastery`). Se sube con 40, 120, 300, 700 y 1.500 usos; morir no la quita y renacer, sí.

  | Nivel | 1 | 2 | 3 | 4 | 5 |
  |---|---|---|---|---|---|
  | Daño | +3 % | +6 % | +9 % | +12 % | +15 % |
  | Recarga | −6 % | −12 % | −18 % | −24 % | −30 % |
  | Aura | −4 % | −8 % | −12 % | −16 % | −20 % |
  | Además | | | alcance y mejoras propias, +25 % | | gratis una vez por minuto; al canalizar, los 3 primeros segundos |

  Antes pedía 100, 300, 700, 1.500 y 3.000 usos sin morir ni una vez, y daba +30 % de daño, −15 % de recarga y −20 % de aura. El alcance se aplica en `Aim`.
- `auraScale = min(1,6, 0,8 + 0,4 · aura máxima / 300)`: 0,93 con 100 de aura, 1,2 con 300, 1,5 a nivel 100.
- **Cargar** al máximo da ×3 de daño por ×3 de aura (`hatsu_charge`). No sale más barato: sirve para pegar de golpe y gastar una recarga y no tres.
- **Mantener** gasta cada segundo lo que cuesta la técnica (`channel_cost_mult`, 0,05 por tick; antes, el triple). Los Hatsus propios, el doble.
- **Una ráfaga** cuenta entera (`NenProjectile.setVolley`): Minecraft ignora el golpe que llega menos de medio segundo después de otro.
- **Jajanken** usa la Fuerza, no el arma. El único Hatsu que cuenta el arma es Lanzamiento Guiado.
- **Robar vida** tiene tope por golpe: 5 en Lanza de Sangre y 15 cargada; en un Hatsu propio, hasta 10.

**Control** (sección `hatsu`): a un jefe, clavarlo le dura la tercera parte (0,33) y ni se le corta el Nen ni se le domina. Sin Nen, la defensa
se queda en la mitad. A quien se le ha leído el aura le entra un 25 % más.

**Las cifras de las 62, medidas en la CI**, están en `docs/HATSU_MECHANICS.md`. Referencia para una nueva: de 3 a 6 de daño a un solo
enemigo por punto de aura; menos si además controla o alcanza a muchos.

## 6. Jefes de Greed Island (`Bosses`, `boss/fight/`)
Vida = `(100 + rango×80 + nivel×5) × perfil × hpMult`. `nivel` es el del jugador, con 20 como mínimo (`boss_fight.min_level`), y
`perfil` el del personaje: Illumi 1,2 · Hisoka 1,5 · Razor 1,6 · Pouf 1,4 · Uvogin 2,7 · Neferpitou 2,3 · Meruem 3,0. El daño es
fijo por jefe y cada ataque lo multiplica.

| Jefe | Rango | hpMult isla / plena potencia | Daño isla / plena potencia | XP | Jenny |
|---|---|---|---|---|---|
| Illumi | Princ. | 1,65 / 3,50 | 6,5 / 8 | 200 / 600 | 300 / 900 |
| Hisoka | Avanz. | 1,20 / 2,10 | 7 / 8,5 | 300 / 900 | 450 / 1350 |
| Razor | Avanz. | 1,40 / 2,70 | 8 / 9 | 400 / 1200 | 600 / 1800 |
| Pouf | Avanz. | 1,35 / 2,10 | 7,5 / 8,5 | 500 / 1500 | 750 / 2250 |
| Uvogin | Maestro | 0,80 / 1,30 | 8,5 / 9,5 | 600 / 1800 | 900 / 2700 |
| Neferpitou | Maestro | 0,95 / 1,35 | 8 / 9 | 800 / 2400 | 1200 / 3600 |
| Meruem | Maestro | 1,10 / 1,45 | 8 / 9,5 | 1200 / 3600 | 2000 / 6000 |

**Su aura para casi todo.** El 80 % del daño mientras pelea, el 70 % recién terminado un ataque y el 50 % aturdido
(`boss_fight.aura_guard`, `open_guard`, `stagger_guard`). O sea: pegar en la abertura rinde ×1,5 y con el jefe aturdido ×2,5.
Illumi escondido en Zetsu cuenta como aturdido. Hasta 0.85 se quedaba sin nada y cualquier golpe le entraba ×8,3: un Ko o un Hatsu cargado le quitaba más de un tercio de la vida.

**Medido en la CI** (`BossCheck`, versión `b33451a`). Un jugador de prueba juega los catorce combates con espada y Ten, con equipo
de diamante en la isla y de netherita a plena potencia. Tarda 0,35 s en reaccionar, corre lo que corre una persona y no usa Hatsus. «Vidas» es el daño total recibido partido por la vida
máxima; se cura entre golpes, así que mide lo que castiga cada jefe, no cuántas veces mueres.

| Jefe | Isla: duración · vidas · golpe mayor | Plena potencia: duración · vidas · golpe mayor |
|---|---|---|
| Illumi | 63 s · 0,7 · 8 % | 129 s · 3,4 · 11 % |
| Hisoka | 73 s · 1,7 · 8 % | 116 s · 5,4 · 17 % |
| Razor | 77 s · 0,3 · 9 % | 134 s · 1,0 · 11 % |
| Pouf | 92 s · 1,6 · 8 % | 144 s · 5,4 · 10 % |
| Uvogin | 122 s · 1,6 · 18 % | 182 s · 7,0 · 41 % |
| Neferpitou | 115 s · 2,1 · 16 % | 199 s · 8,2 · 21 % |
| Meruem | 174 s · 2,8 · 15 % | 205 s · 7,2 · 23 % |

- **Un golpe fuerte quieto delante** quita entre el 15 y el 20 % de la vida en Ten o Ren, y el 5–6 % en Ken.
- **Entre una pasada y otra** la duración cambia hasta un 20 % y las vidas algo más: son combates con azar. No ajustar nada por una sola.
- **Las cifras anteriores a esta versión no valen** a plena potencia: el jefe empezaba a pelear antes de que el terreno estuviera listo y
  hasta dos de cada tres golpes no le contaban. Ahora el combate espera, y la vida se ha vuelto a ajustar.
- **Illumi está vuelto a medir** en 0.85, tras arreglar lo que le entraba escondido en Zetsu.
- **Razor sale flojo** porque el jugador de prueba devuelve los balones muy bien. A una persona le costará más: es T55.

## 7. Examen de Cazador (`NenConfig` / `HunterExam`) — equilibrado ~tier hierro
- Netero: 120 vida / 6 daño. Oleadas: 14→26 vida, 2.5→5.5 daño (4 oleadas). Duelo final: sobrevivir 90s.

## 8. Bestia Nen (`NenConfig`)
- Vida base 16 (+1.2/nivel) · daño base 4 (+0.15/nivel) · invocar 30 aura · mantenimiento 2/s.

## 9. Corazón Carmesí — arco del Inframundo (intermedio Examen→Greed Island)
Sindicato Nen (`ModWorldNpcs`), banda de poder ★1–★3.
| Enemigo | Nen | Rango | Nivel | Vida | Daño | Vel | Golpes de Ko / de espada para vencerlo |
|---|---|---|---|---|---|---|---|
| Miembro Púrpura | Enhancer | ★1 | 8 | 26 | 5 | 0.28 | 3 / 4 |
| Verdugo Púrpura | Emitter | ★1 | 8 | 24 | 5 | 0.28 | 3 / 4 |
| Forzado | Enhancer | ★1 | 5 | 18 | 7 | 0.33 | 2 / 3 |
| La Vena | Transmuter | ★2 | 20 | 40 | 6 | 0.36 | 4 / 9 |
| El Sangrador | Conjurer | ★2 | 22 | 44 | 6 | 0.28 | 4 / 10 |
| Arteria Carmesí | Manipulator | ★2 | 23 | 48 | 7 | 0.30 | 4 / 11 |
| Corazón Escarlata | Specialist | ★3 | 39 | 68 | 9 | 0.30 | 6 / 31 |

Los golpes salen de las fórmulas del código con la config por defecto, jugador a su rango, con Ten y sin armadura.
**No están medidos en juego.** La del Verdugo es la del Miembro, que tiene casi la misma vida.

> **Historial.** Hasta 0.62 todos los NPC con Nen salían a **nivel 1**: se fijaba el nivel y `recalculate()` lo
> recalculaba con 0 de XP. El nivel se fija siempre a través de la XP (`NenProgression.xpForLevel`).

**Reglas de cada combate** (`story/underworld/`, sección `underworld` de la config). Los golpes de la tabla no las cuentan.

| Combate | Regla |
|---|---|
| Forzado | Pierde 1 de vida cada 1,5 s mientras pelea |
| Caravana (5) | El carretero tiene 100 de vida, recibe el 35 % y recupera el 30 % entre oleadas |
| El Sangrador (7) | Con máquinas en pie recibe el 35 % y cura un 4 % por segundo · 120 s para romperlas |
| Nodos abiertos (9) | Reciben el 8 % hasta que usas el Ojo; con él, el doble. Hasta entonces no puedes morir |
| Corazón Escarlata (10) | Al 45 % vuelve al 75 % y alterna: 10 s abierto (recibe 35 %, pega ×1,3) y 8 s cerrado (recibe 160 %) |

**Ojo de Aura** (`aura_eye`): 20 s con aura máxima ×1,5 y coste ×0,5; 40 s sin regenerar; 300 s de reposo. Sin sellar, ×2 y
60 s. Solo suma el aura nueva: no rellena la que ya habías gastado.

**Premios.** Cada capítulo da 40 XP y 250 Jenny por su número (2.200 XP y 13.750 Jenny entre los diez), más 5.000 al final.

Sus técnicas suben su golpe en proporción (`foe_growth.fury`: el doble Potenciador y Especialista, ×1,8 Transmutador). Antes sumaban un
número fijo, que a un enemigo flojo le triplicaba el daño. `npc_nen_power_max` limita cuánto duran y cuánto frenan.

## 10. Atributos del Cazador (`HunterAttributes`)
Valor = entrenado (máx. 60) + puntos (máx. 40). El efecto es proporcional al valor; la tabla da el de 100.

| Atributo | Efecto a 100 |
|---|---|
| Fuerza | +30 % de daño cuerpo a cuerpo y Ko (no Hatsus) |
| Resistencia | +10 de vida · defensa de aura del 55 % al 100 % |
| Agilidad | +20 % de velocidad · +15 % de velocidad de golpe |
| Aura | +30 % de aura máxima |
| Control | −20 % de coste · +30 % de regeneración |
| Percepción | +50 % de alcance de En y duración de Gyo |

**Entrenar.** El punto n cuesta 4·n de esfuerzo: 60 puntos son 7.320. Con el tope de 240 por día de juego son 31 días como
mínimo por atributo; los primeros 10 puntos (220) caben en uno.

**Daño por golpe con Ten**, jugador a su rango y sin armadura (fórmulas del código, **no medido en juego**):

| Enemigo | Antes | Resistencia 0 | 50 | 100 |
|---|---|---|---|---|
| Miembro Púrpura (★1) | 4,6 | 7,2 | 5,9 | 4,6 |
| Forzado (★1) | — | 9,5 | 7,8 | 6,1 |
| La Vena (★2) | — | 8,8 | 6,2 | 3,7 |
| El Sangrador (★2) | — | 9,0 | 6,4 | 3,8 |
| Arteria Carmesí (★2) | 4,5 | 10,7 | 7,6 | 4,5 |
| Corazón Escarlata (★3) | 2,9 | 14,4 | 8,6 | 2,9 |

La CI comprueba en servidor los extremos a nivel 39: un golpe de 10 se queda en 5,05 con Resistencia 0 y en 1 con 100.

**Veredicto** = tiempo en matarlo ÷ tiempo en que te mata, los dos con Ten, contando arma y armadura. Menos de 0,25 Pan
comido · 0,75 Favorable · 2 Reñido · 6 Peligroso · más, Huye. No cuenta tus Hatsus ni las curas: peca de prudente.

## 11. Isla de Pórpora (`island` en `NenConfig`)
Los enemigos son los mismos en toda la isla; la zona les pone nivel, vida, daño y Jenny.

| Zona | Nivel | Vida | Daño | Jenny | Ko para tumbarlo | Golpe con Ten: Resistencia 0 / 40 / 80 |
|---|---|---|---|---|---|---|
| Pradera | 30 | ×0,6 | ×0,45 | 40 | 3–5 | 9,0 / 6,1 / 3,2 |
| Bosque | 34 | ×0,7 | ×0,5 | 60 | 4–5 | 10,6 / 7,2 / 3,8 |
| Sierra | 38 | ×0,8 | ×0,55 | 85 | 4–5 | 12,2 / 8,3 / 4,4 |
| Costa | 42 | ×0,9 | ×0,62 | 115 | 4–6 | 14,4 / 9,8 / 5,1 |
| Pantano | 46 | ×1 | ×0,7 | 150 | 4–6 | 16,9 / 11,5 / 6,1 |
| Altiplano | 50 | ×1,1 | ×0,8 | 200 | 4–6 | 20,2 / 13,7 / 7,2 |

Calculado con las fórmulas del código (**no medido en juego**) para un jugador de nivel 45 a 84 sin armadura, con 28 de vida
más la de su Resistencia. El golpe es el del Centinela, el que más pega; el Ko, de Espectro a Centinela con Fuerza 30.

**Entrenamientos** (bronce / plata / oro): 50 / 100 / 150 de esfuerzo fuera del tope diario, y 200 / 400 / 700 Jenny, un 25 %
más por cada zona. Las marcas:

| | Bronce | Plata | Oro |
|---|---|---|---|
| Carrera (337 bloques) | 90 s | 72 s | 58 s |
| Ecos (100 s) | 4 | 6 | 8 |
| Rocas (60 s) | 6 | 9 | 12 |
| Balonazos (60 s), aguante que queda | 1 % | 35 % | 65 % |
| Faroles (120 s), aura que queda | 1 % | 25 % | 45 % |
| Viento (40 s), segundos con Ren | 12 | 20 | 27 |

El oro de la carrera pide ir a saltos: corriendo sin saltar son unos 60 s.

**Dinero.** Entra por enemigos (40–200), entrenamientos (hasta 700–1.575 por zona y día) y contratos de la isla (los del
tablón ×1,25: 3.437 Jenny a ★3 por seis enemigos). Sale por cartas (150–2.000), viajes (200) y las tiendas de siempre. Naipe
recompra las cartas a una cuarta parte, así que nunca se gana dinero comprando y vendiendo; la CI lo comprueba.

## 12. Cartas (`cards` en `NenConfig`)
41 cartas, de rareza G a SS. Cuanto más rara, menos sale al azar (pesos de G a SS: 100, 80, 60, 40, 25, 15, 8, 3, 1; las de jefe no salen).

- **Contra un jefe, dos por combate** (`per_boss_fight`), sin contar las de adorno.
- **Vencer a un jefe da dos** (`boss_reward`). Naipe vende las de rareza C o peor; las A y B solo salen de jefes y del Gacha.
- **Las que cambian un combate**: Muro (para un golpe, 60 s), Espejo (devuelve el 40 % durante 10 s), Aliento (toda la vida),
  Fénix (te levanta con media vida, una vez, 5 min) y Guardián Prestado (60 s).
- **Recarga** (`cards.recharge`), por carta y no para todas a la vez. De G a SS: 15 s, 1, 2, 3, 5, 8, 12, 15 y 20 min. El Espejo dura
  10 s y tarda 8 min. Las de jefe no recargan.
- **Una carta no sustituye a un Hatsu**: se gasta, y no hay ninguna que haga daño directo.

## 13. Enemigos corrientes (`FoeGrowth`, `foe_growth` en `NenConfig`)
Suben **un nivel por cada cinco tuyos** desde que empiezan a salir. Su vida crece con `nivel^0,4`: deprisa al principio y luego casi nada,
así que tu fuerza los deja atrás. Se miden al empezar la pelea, y al renacer vuelven a empezar.

**Medido en la CI** (`FoeTests`, líneas `ENEMIGO`): golpes de espada que aguantan · parte de tu vida que quita uno suyo. Tú, en Ten y con los
seis atributos a tu nivel: hierro hasta el 12, diamante hasta el 39 y netherita después, sin encantar.

| Enemigo | Su nivel | Tú 1 | Tú 12 | Tú 23 | Tú 39 | Tú 62 | Tú 100 |
|---|---|---|---|---|---|---|---|
| Matón Callejero | 1 → 21 | 2 · 4,6 % | 2 · 3,3 % | 2 · 1,7 % | 2 · 1,4 % | 2 · 2,8 % | 1 · 2,7 % |
| Mafioso Armado | 2 → 22 | 2 · 3,7 % | 2 · 2,6 % | 2 · 1,4 % | 1 · 1,1 % | 1 · 2,2 % | 1 · 2,0 % |
| Guardia de la Mafia | 4 → 24 | 3 · 8,2 % | 2 · 5,5 % | 2 · 2,5 % | 2 · 4,4 % | 2 · 3,9 % | 1 · 3,6 % |
| Jefe Mafioso | 8 → 28 | 8 · 16,8 % | 6 · 10,7 % | 5 · 9,2 % | 4 · 7,3 % | 4 · 6,2 % | 3 · 5,4 % |
| Delincuente con Nen | 3 → 23 | 4 · 10,1 % | 4 · 7,3 % | 3 · 3,4 % | 3 · 2,9 % | 2 · 2,6 % | 2 · 2,4 % |
| Asesino a Sueldo | 11 → 29 | — | 5 · 9,1 % | 4 · 3,8 % | 3 · 2,8 % | 3 · 2,5 % | 2 · 2,2 % |
| Miembro Púrpura | 8 → 26 | — | 4 · 10,6 % | 3 · 4,4 % | 3 · 3,3 % | 2 · 3,1 % | 2 · 2,8 % |
| Cazador Renegado | 21 → 36 | — | — | 7 · 5,4 % | 6 · 3,8 % | 5 · 3,3 % | 4 · 2,5 % |
| Mercenario de Élite | 23 → 38 | — | — | 8 · 6,5 % | 7 · 4,5 % | 5 · 3,8 % | 5 · 2,9 % |
| Guardia Real | 38 → 50 | — | — | — | 15 · 6,1 % | 11 · 4,9 % | 9 · 3,6 % |

- **El Nen** lo despiertan al nivel 12 suyo (`awaken_level`): el Matón, cuando tú llegas al 54.
- **La regla**: los del principio caen de un golpe a nivel 100; los que ya salen fuertes, no. `FoeTests` falla si se rompe.
- **En Pórpora manda la zona** (§11): solo crecen para quien le saca más de 20 niveles.
- No crecen los de la historia ni los de un combate de jefe.
- Los números de partida están en `ModWorldNpcs` y son los que tiene a su nivel de salida.

## 14. Ritmo de la progresión
Llegar a nivel 100 pide 39.204 de experiencia; a ★1, 484.

| De dónde sale | Antes | Ahora |
|---|---|---|
| Daño de Nen, como mucho | 480 por minuto | 120 por minuto |
| Coliseo entero, hasta el piso 251 | ≈323.000 | ≈36.600 |
| Lanzar un Hatsu | siempre | solo en combate |
| Estrella de misiones | 2.000 fijos | 25 % de lo que separa tu rango del siguiente, tope 2.000 |
| Entrega y exploración | sin espera | una cada 10 min |
| Sparring | cada 30 s | cada minuto |
| Vencer a un enemigo del mod | fijo | + medio punto por nivel suyo |

**Pruebas de estrella** (`nen/system/StarTrials`, sección `star_trials`; #319). La experiencia se gana siempre: lo que espera es la estrella.

| | ★2 | ★3 | Segunda vida (solo ★3) |
|---|---|---|---|
| Clan | Fundarlo y que Mauro se quede | 4 de sus trucos | — |
| Caza | 5 especies | 10 especies | 1 presa de nivel 25 o más, con una pieza **B** |
| Instructor | 2 técnicas del mismo, 40 usos en combate | 3 técnicas, 80 usos | 1 técnica, 40 usos |
| Coliseo | Piso 5 | Piso 15 | Piso 20 |

- Una técnica que tarda mucho en recargar pide menos usos, nunca menos de 10. `StarTests` comprueba que ninguna pida más de 25 minutos de recargas.
- **La prueba cede** (`yield`, 0,25): por cada cuarto de experiencia de más se perdona una de las cosas que falten. En ★2, con 2.500, 3.000 y 3.500; en ★3, con 7.500, 9.000, 10.500 y 12.000.
  Fundar el clan no se perdona.
- Desde la tercera vida no hay pruebas. Quien ya tenía la estrella la conserva.
- **La segunda vida** acaba en ★4: de 33.038 de experiencia pasa a 8.038. La primera pide 13.924 hasta el Palacio: de 2,4 veces a 0,6.
- **La estrella de misiones** da el 10 % del tramo de ★1 a ★3, no el 25 %.
- **El ritmo del mundo** (`Pace`): Lento, experiencia ×0,7 y pruebas ×1,5. Rápido, ×1,6 y ×0,5.

**Rivales del Coliseo** (`HeavensArena`, sección `arena`). Son un duelo de entrenamiento con vida ×2 y golpe ×0,3, y encima lo que suma el piso: +4 % de vida y +3 % de golpe por cada uno.
Aguantan el 70 % de los empujones (`knockback_resist`). Antes no aguantaban ninguno: con la espada salían volando a cada golpe, no llegaban a tocarte y caían en 4 a 7 segundos con tu vida
intacta. Lo que pasa de 1.024 de vida, el tope de Minecraft, se resta de los golpes, como en los jefes. `ColiseumCheck` juega los pisos 1, 5, 10, 15 y 20: líneas `COLISEO` de la CI.

| Piso | Nivel de quien pelea | Dura | Su golpe mayor quita | Acabas con | Vida del rival | Jenny |
|---|---|---|---|---|---|---|
| 1 | 12 | 7 s | 5 % | 90 % | 332 | 75 |
| 5 | 18 | 8 s | 4 % | 91 % | 456 | 175 |
| 10 | 23 | 11 s | 4 % | 94 % | 826 | 300 |
| 15 | 30 | 12 s | 3 % | 95 % | 1.056 | 425 |
| 20 | 39 | 13 s | 3 % | 86 % | 1.350 | 550 |

Medido en la CI con un jugador simulado que no esquiva ni usa Hatsus. Los pisos cansan, pero no asustan: si jugando saben a poco, sube `dmg_base`.

Son los topes que salen del código. **Cuánto se tarda de verdad está sin medir**: depende de cómo juegue cada uno (T69).

**Partidas que ya existían** (`BalanceUpdate`): al arrancar, cada número que siga en su valor de fábrica anterior pasa al nuevo. Lo que hayas
cambiado a mano se respeta. La primera vez no hay con qué comparar: se ponen todos al día y el archivo viejo queda como `.anterior`.

## 15. La caza (`hunt/`, sección `hunt` en `NenConfig`)
**La letra de una pieza.** El techo lo pone el nivel de la presa: hasta 9, D · 10, C · 25, B · 45, A · 65, S · 85, SS. Luego
`nota = pulso × (1 − 0,6 × parte de la vida quitada con lo que la estropea)`: desde 0,88 sale el techo; desde 0,68, una menos; desde 0,45, dos; desde
0,20, tres. Por debajo, se pierde.

| Presa de techo A, con un pulso perfecto | Piel | Colmillo | Núcleo |
|---|---|---|---|
| A puño | A | D | A si no te vio venir; si no, B |
| A espada | D | A | igual |
| Con un arma de caza de filo | B | A | igual |
| Con Hatsus de aura pura (Bola, Onda…) | A | A | D |

- **Un arma de caza** deja limpio el 60 % de su daño (`weapon_clean`).
- **Que te viera venir** cuenta como un 45 % estropeado para el núcleo y el aura.
- **Los minijuegos**, medidos en la CI con 25 partidas por nivel: quien juega perfecto saca 94 o más; quien no toca nada, 3 como mucho.

**Las seis alfas.** Su nivel es el tuyo menos 10, sin bajar del de su zona. Medido en la CI (`HuntTests`, líneas `ALFA`) como en §13: golpes de espada que
aguantan · parte de tu vida que quita uno suyo. Sus ataques especiales pegan entre ×0,8 y ×1,5 de eso, y todos avisan en el suelo.

| Alfa | Su nivel | Tú 30 | Tú 45 | Tú 60 | Tú 80 | Tú 100 |
|---|---|---|---|---|---|---|
| Cucaracha de Fuego (Pradera) | 30 → 90 | 30 · 10,0 % | 27 · 8,9 % | 28 · 9,3 % | 26 · 8,5 % | 27 · 10,0 % |
| Lobo Hueco (Bosque) | 34 → 90 | 29 · 11,5 % | 25 · 9,4 % | 25 · 9,8 % | 23 · 9,0 % | 24 · 10,5 % |
| Tigre Blanco (Sierra) | 38 → 90 | 34 · 13,7 % | 28 · 11,0 % | 28 · 10,7 % | 26 · 9,8 % | 27 · 11,5 % |
| Tortuga de Guerra (Costa) | 42 → 90 | 47 · 12,2 % | 40 · 9,8 % | 38 · 8,9 % | 35 · 8,1 % | 36 · 9,5 % |
| Acechador (Pantano) | 46 → 90 | 35 · 14,6 % | 30 · 11,7 % | 27 · 9,8 % | 25 · 9,0 % | 25 · 10,5 % |
| Gusano Reptante (Altiplano) | 50 → 90 | 44 · 16,5 % | 37 · 13,2 % | 32 · 10,3 % | 30 · 9,4 % | 30 · 11,0 % |

Cuentan solo la espada: con Ko y Hatsus duran menos. Quien llega pronto a una zona del fondo encuentra una pelea larga, y es a propósito.

**El equipo.** La letra es la peor de las piezas; de A en adelante gasta además el objeto único de una alfa. En el Mercado Negro cuestan de 2.500 a 4.000
Jenny, y cualquier comerciante los compra por 300.

| Armadura entera | D | C | B | A | S | SS |
|---|---|---|---|---|---|---|
| Defensa (la de netherita es 20) | 10 | 14 | 17 | 20 | 21 | 23 |
| Dureza por pieza (la de netherita, 3) | 0 | 0 | 1 | 2 | 3 | 3,5 |
| Fiera: daño de los golpes | 2,4 % | 4,8 % | 7,2 % | 10,4 % | 13,1 % | 16 % |
| Escama: resistencia al empuje | 0,09 | 0,18 | 0,27 | 0,39 | 0,49 | 0,6 |
| Seda: velocidad | 2,4 % | 4,8 % | 7,2 % | 10,4 % | 13,1 % | 16 % |
| Espectro: aura máxima | 3 % | 6 % | 9 % | 13 % | 16,4 % | 20 % |

| Arma (golpes por segundo) | D | C | B | A | S | SS |
|---|---|---|---|---|---|---|
| Daga de Colmillo (2,0) | 4 | 4,5 | 5,5 | 6,5 | 7,25 | 8 |
| Hoja de Garra (1,6) | 5 | 6 | 7 | 8 | 9 | 10 |
| Lanza de Cuerno (1,2, un bloque más lejos) | 6 | 7 | 8,5 | 9,5 | 10,5 | 12 |

- La espada de netherita pega 8 a 1,6: **la alcanza la letra A** y la pasan la S y la SS.
- **La Fiera no multiplica los Hatsus**: solo el golpe de tu mano, y Lanzamiento Guiado, que pega con tu arma.
- **Tras renacer** pide estrellas: C ★1, B ★2, A ★3, S ★4 y SS ★5. La D, ninguna.

**Lo que da cazar**: experiencia por pieza (2, 4, 8, 16, 30, 50, de D a SS), Jenny de una bolsa (20, 50, 120, 250, 500, 900) y reputación por una insignia
(1, 2, 4, 7, 10, 15). Estudiar da un punto de ficha por alfa o coloso y otro por cada tres especies corrientes: **27 como mucho**.

## 16. Los minerales del renacer (`prestige/`, sección `prestige` en `NenConfig`)
**Volver a renacer** pide los siete jefes vencidos otra vez, ★5 (40.000 de experiencia) y una pieza: A, S, S y SS, siempre de una especie que no se haya
ofrecido. Por el techo de §15, una A sale de presas de nivel 45, una S de 65 y una SS de 85. La habilidad nata gana un punto por cada renacer desde el segundo.

**Cuánto hay.** Medio mundo tiene veta (`vein_chance` 0,5 por trozo de 16×16), y cada una da de 3 a 5. **Cuánto se gasta**: 12, 12, 16, 16 y 20 en los dos
objetos de cada mineral, y 2 por grado y pieza en el temple. Un equipo entero (cuatro armaduras y un arma) son 10 más de cada uno. Entre 6 y 8 vetas por mineral.

**El temple** multiplica todos los números de la pieza: ×1,05 por grado, **×1,25 a +5** (medido en la CI, líneas `TEMPLE`).

| Equipo entero de letra SS | +0 | +5 |
|---|---|---|
| Defensa (Minecraft no pasa de 30) | 23 | 28,8 |
| Fiera, daño de los golpes | 16 % | 20 % |
| Espectro, aura máxima | 20 % | 25 % |
| Hoja de Garra, daño | 10 | 12,5 |

Los porcentajes de Fiera multiplican el golpe de la mano, igual que en §15: no tocan los Hatsus.

**Los objetos no dan fuerza, dan comodidad.** Los que podrían pasarse tienen freno:

| Objeto | Freno |
|---|---|
| Faja de viales | Por debajo del 20 % de aura, un vial devuelve el 25 % del máximo cada 45 s. Los viales hay que fabricarlos |
| Baliza de eco | Un viaje cada 5 minutos. Ni en combate, ni entrenando, ni en Greed Island, ni a una zona cerrada |
| Memoria de combate | 5 s entre cambios. Las recargas de los Hatsus siguen contando: no se lanza dos veces el mismo |
| Fragua de bolsillo | Un punto de reparación cada 6 s. Con Toque de seda no funde |
| Mano del origen | No se usa en combate |

## 17. El tercer acto (`expedition/`, sección `expedition` en `NenConfig`)

**Pórpora te recuerda**: vida y daño de enemigos y jefes ×(1 + 0,10 por renacer). En la tercera vuelta, ×1,2. Va encima de `FoeGrowth` (§13) y de los números de §6.

**La semilla**: cada riego cuesta el 15 % del aura máxima y espera 20 s; son cinco, así que un árbol tarda minuto y medio. Un fruto devuelve el 35 % del aura cada
60 s: menos que un vial, y no se fabrica.

**El aire** sin el fruto: se aguanta la mitad que bajo el agua (7,5 s) y luego quita un 10 % de la vida máxima por segundo. Unos 17 s de margen en total.

**Cada distrito aprieta más que el anterior.** Sin su técnica, la presión se llena; llena, quita un 4 % de vida y un 5 % de aura por segundo, y **la postura no la
frena**: si no, Ken serviría para todos. Con la técnica se vacía en 12 s.

| Distrito | Técnica | Se llena en | Cada sello |
|---|---|---|---|
| El Umbral | Ten | 120 s | 10 s |
| Tierra Roja | Ren | 105 s | 12 s |
| Dunas de Hueso | Zetsu | 95 s | 14 s |
| Selva Muda | Gyo | 85 s | 16 s, que se paran mientras se recarga |
| La Grieta | Ken | 75 s | 18 s |
| Blanco Sin Fin | Ryu | 65 s | 20 s |

**Las guaridas** miden reacción, no nivel: el daño es una parte de tu vida máxima, así que ni sobra ni falta por llevar mejor equipo. Un golpe entero es fallar la
técnica que piden; las marcas del suelo quitan la mitad.

| Guarida | Dura | Un golpe entero, antes de tu defensa |
|---|---|---|
| Brion | 70 s | 30 % |
| Hellbell | 75 s | 34 % |
| Ai | 80 s | 38 % |
| Pap | 85 s | 42 % |
| Zobae | 95 s | 46 % |

Jugadas en el servidor de pruebas (`ExpeditionCheck`), una vez sin moverse y otra reaccionando a lo que avisa:

| Guarida | Sin moverse | Reaccionando |
|---|---|---|
| Brion | pierde en 44 s, 16 golpes | gana, 0 golpes |
| Hellbell | pierde en 62 s, 14 golpes | gana, 0 golpes |
| Ai | pierde en 42 s, 11 golpes | gana, 0 golpes |
| Pap | pierde en 28 s, 11 golpes | gana, 0 golpes |
| Zobae | pierde en 102 s, 28 golpes: levanta dos veces a quien cae | gana, 0 golpes |

Todo se puede esquivar, y nadie gana quedándose quieto. Una persona fallará algo: ahí está la dificultad, y es lo que falta por ver jugando (T104).

**Premio** por liberar: 2.500 de experiencia y 400 Jenny por el número del distrito. Los seis suman 52.500. Quien llega
con nivel 60 sube a 65, 74, 86, 99 y 100: el quinto distrito ya lo deja en lo más alto.

## 18. Instructores (`mentor/`, secciones `phone` y `bond` en `NenConfig`)

El vínculo va de 0 a 100. Todo es una vez al día con cada instructor, así que se sube volviendo, no repitiendo.

| Qué | Vínculo |
|---|---|
| Lección de bronce, plata u oro | 4, 6 u 8 |
| Duelo ganado o perdido | 5 o 2 |
| Regalo: oro, esmeralda, diamante, netherita | 1, 2, 3, 6 |
| Lo que más le gusta | 5 |
| Pasar su prueba | 10, una sola vez |
| Aprender una rama suya | 5 |

| Trato | Desde | Qué da |
|---|---|---|
| Conocido y Alumno | 10 y 25 | Te presenta a un colega de su rango |
| Discípulo | 50 | Sus técnicas cuestan un 10 % menos de aura |
| Compañero | 80 | Y se recargan un 10 % antes |

Haciéndolo todo bien cada día son 18: Compañero en unos cinco días de juego con uno solo, y nadie puede tener a los dieciocho a la vez sin dedicarse a ello.

**Experiencia de una lección**: 3, 5 u 8 % de lo que pide tu nivel, y solo las dos primeras del día. Como mucho, un nivel cada seis o siete días: es un empujón, no la
forma de subir. Matar a un instructor ya no existe: hinca la rodilla y no da nada.

**Las lecciones**, 30 segundos cada una, jugadas en el servidor de pruebas (líneas `LECCION`) por alguien que lo hace bien y por alguien que no se mueve:

| Lección | Bronce, plata y oro | Jugada | Sin moverse |
|---|---|---|---|
| Golpes | 16, 25, 34 | 46 | 0 |
| Aguante | 20, 25, 29 | 29 | 9 |
| Pilla | 6, 10, 15 | 18 a 23 | 0 |
| Posturas | 6, 8, 10 | 10 | 0 |
| Descarga | 9, 14, 20 | 26 | 0 |
| Sombras | 4, 6, 8 | 7 | 0 |
| Lo que no ves | 8, 12, 16 | 18 a 21 | 0 |

Quedarse quieto no da nada en ninguna. El oro se alcanza en seis; en Sombras, quien prueba se queda en plata. Falta ver cómo le sale a una persona (T110).

## 19. Tu clan (`company/`, sección `own_clan` en `NenConfig`)

Fundarlo pide **★1** y **4.000 Jenny** (hasta #318, 2 renaceres y 250.000). Con todo lo que se gana en la primera vida, unos 60.000, sobra. No da fuerza a quien juega: solo cosas que ya se consiguen jugando, más despacio. Un día del
clan son 20 minutos conectado.

**Lo que paga un encargo**, a repartir con quien va, y lo que tiene que sumar el grupo en sus dos atributos para ir justo:

| Quién lo dirige | Encargo | Suma | Minutos | Jenny |
|---|---|---|---|---|
| Cualquiera | Paquete, cola, gato, mudanza | 14 a 16 | 10 a 12 | 220 a 260 |
| ★0 | Caravana, desaparecido | 26 | 18 | 500 |
| ★1 | Mensajero, escolta | 42 | 24 | 850 |
| ★2 | Guarida, bestia | 58 | 32 | 1.300 |
| ★3 | Subasta, ruinas | 76 | 40 | 1.700 |
| ★4 | Alfa, taller | 94 | 50 | 2.600 |
| ★3 a ★5 | Las seis expediciones al Continente | 84 a 126 | 60 a 120 | 2.800 a 8.000 |

**Sin dinero o sin comida se rinde la mitad**, nunca nada. En cuanto entra dinero se cobra y se vuelve a lo de siempre.

**Reclutar:** si tienes lo que pide, gratis. Lo que falte se compensa con 2.500 Jenny cada cosa. Buscar a otra gente es gratis una vez al día; las
demás, 1.000.

**Sesenta días jugados en el servidor de pruebas.** Un día del clan son 20 minutos conectado: sesenta, unas 20 horas. Primero, alguien que **solo pulsa el
botón de la guía** y no pone dinero, con tres semillas (líneas `CLAN guía`):

| Día | Nivel | Gente | Mejor cazador | Qué hay |
|---|---|---|---|---|
| 10 | 2 a 3 | 4 a 6 | — | Sede, huerto y una o dos casas |
| 30 | 4 a 5 | 6 | — | Mina y mercado; en una, ya el dojo |
| 60 | 7 | 10 | ★1 | Dojo, aserradero, fragua, cuatro casas y, en dos, la enfermería |

En las tres, **cero días** sin comer o sin cobrar.

Después, alguien que decide por su cuenta y regala dinero a la caja los diez primeros días (líneas `CLAN`), con dos semillas. El neto diario ya lleva los
jornales descontados, pero no las obras ni los exámenes:

| Regalo al día | Nivel | Gente | Mejor cazador | Neto al día | Jornales |
|---|---|---|---|---|---|
| Nada | 6 | 4 | ★1 | 510 a 590 | 240 |
| 3.000 | 7 a 8 | 8 a 9 | ★3 | 490 a 1.240 | 470 a 550 |
| 8.000 | 7 a 8 | 11 a 12 | ★3 | 450 a 670 | 650 a 750 |

- **Nunca quiebra**, ni sin regalarle nada. Y seguir la guía sale mejor que ir por libre sin poner dinero.
- **No es un negocio.** Ni en el mejor caso pasa de 1.240 al día, y un solo encargo tuyo a ★5 da unos 7.000. Los 4.000 de fundarlo vuelven en unas horas de juego.
- El dinero regalado compra **tiempo**: con 80.000 en total, a los 20 días ya son 9.
- Ninguna de las nueve partidas llegó a las expediciones de ★4 y ★5 en sesenta días. Es la meta larga.

**Mauro** (`company/Huntmaster`, claves `huntmaster_*`; #319). Compra hasta 20 piezas por día del clan, y cada nivel de su pabellón paga un 15 % más:

| Pieza | D | C | B | A | S | SS |
|---|---|---|---|---|---|---|
| Jenny | 8 | 25 | 70 | 200 | 500 | 1.200 |

Una presa corriente da piezas D y C: vender el tope del día deja entre 160 y 500 Jenny, menos que un encargo.

Falta ver cómo se siente jugando.

## 20. El Sin Nombre (`nameless/`, sección `nameless` en `NenConfig`)

Pide **3 renaceres** y **nivel 100**. Nada de lo que da pega más fuerte.

**Un eco** tiene siempre nivel 100. Su vida es 40 y su golpe 8, por lo que valga su clase (de 0,8 a 1,5), y crecen con la hondura:

| Por hondura | Vida | Golpe |
|---|---|---|
| Eco | +11 %, sin tope | +5 %, hasta la 30 |
| Alfa de una cacería | +10 % | +2 %, hasta la 30 |
| Jefe de un recuerdo | +10 % | +3 %, hasta la 30 |

El golpe parece poco y no lo es. A nivel 100 se multiplica por 5,4 antes de llegar a quien lo recibe, y la armadura cede cuanto más
grande es el impacto: el doble de golpe quita el triple. Con 17, que fue la primera cifra, un eco de la llegada tumbaba de uno. Por eso
también se queda en la mitad la furia con la que los de su tipo pegan el doble.

**La Fila** usa a los siete jefes a máximo poder con el 80 % de su vida. Entre combate y combate se recupera un 34 % de la vida. Sin fin, cada uno tiene un
12 % más de vida y un 6 % más de golpe que el anterior (el golpe, hasta el vigésimo). Oro por debajo de 8:00 y plata por debajo de 12:00.

| Ceniza | Cuánta |
|---|---|
| Un eco | 2 + la mitad de la hondura; un eco mayor, por cuatro |
| La racha | +1 % por eco sin caer, hasta +50 % |
| Cerrar una grieta | 15 + 3 por hondura, y una carta |
| Un jefe de la Fila | 18; en la torcida, 27; sin fin, un sexto más por cada uno |
| Primera vez que se gana una medalla | 40 por medalla |

Cuesta de 45 (una carta) a 900 (el aura sin luz). Todos los títulos y colores que se compran suman 6.350.

**Medido en servidor**, con alguien a nivel 100, netherita y los atributos a 70, que solo usa la espada, no sale de Ten y no esquiva nada:

| Tres ecos a hondura | Tiempo | Golpes por eco | Vidas que quitan | Mayor golpe |
|---|---|---|---|---|
| 1 | 13 s | 8 | 0,7 | 10 % |
| 5 | 19 s | 11 | 1,4 | 12 % |
| 10 | 25 s | 15 | 2,3 | 15 % |
| 20 | 38 s | 23 | 4,7 | 20 % |

| Grieta | Hondura | Tiempo | Vidas que quita |
|---|---|---|---|
| Oleadas | 1 | 63 s | 3,0 |
| Cacería | 1 | 15 s | 1,6 |
| Círculo | 1 | 51 s | 1,5 |
| Recuerdo (Razor) | 3 | 100 s | 0,5 |

La Fila entera, así y sin haber entrenado ningún atributo, sale entre 11 y 15 minutos según los favores: plata o bronce. El oro pide usar lo que
se tiene. Uvogin sigue siendo quien más pega: su golpe grande quita un 70 % a quien no ha entrenado Resistencia.

## 21. Las natas nuevas y lo que deja cada renacer (`nen/innate/`, `prestige/Keepsake`)
Las cifras van de lo que da el dial sin puntos a lo que da con tres. Son de partida: las pruebas de la CI comprueban que se aplican, **no que estén equilibradas**.

| Nata | Dial 1 | Dial 2 | Dial 3 | Recarga | Lo que la frena |
|---|---|---|---|---|---|
| **Ojos encendidos** | Dura 12–27 s | Lo ajeno pega +5–20 % | Gasta 18–6 % de vida máxima | 120 s | Se acumula hasta el 50 % y no vuelve hasta el amanecer |
| **Mano ladrona** | Roba por debajo del 25–55 % de vida | Lo robado cuesta el 150–105 % | Deja sin Nen 4–10 s | La de la técnica, y 20 s como poco | Una sola a la vez. Ni a instructores ni a quien no tiene Nen |
| **Hilo de vida** | Cura un 10–25 % | Alcanza 6–12 bloques | Un nudo cada 12–6 min | 40 s | Cuesta el 12 % del aura máxima. El nudo no actúa en combates de jefe |
| **Sangre de asesino** | Golpe sin ser visto +40–100 % | Lo malo dura 25–70 % menos | Se esconde 3–6 s | 60 s | Un golpe: en cuanto te ven, se acabó. A un jefe hay que esconderse antes |

- **Ojos encendidos no sube el techo.** Una técnica del tipo opuesto cuesta 2,5 veces: encendidos cuesta lo normal. Lo propio ni se abarata ni pega más.
- **El golpe sin ser visto** multiplica ese golpe y ninguno más. Un enemigo cualquiera deja de contar en cuanto te tiene por objetivo.
- **El segundo uso de Shu** solo entra en herramientas. En espada, arco, tridente y maza sumaría daño, y por eso no está.
- Todo lo demás que deja un renacer es aspecto.

## 22. Ciencia Quimera (`quimera/`, `expedition/Offering`)
Todo está en la sección `quimera` de la configuración. Son de partida.

| Qué | Cifra |
|---|---|
| Preparado / venda | 5 min / 3 min, y uno a la vez |
| Pan de Aura | +25 % de esfuerzo. El tope diario es el de siempre: llega antes, no más lejos |
| Lente de plata | +50 % de alcance del En |
| Té de jazmín | Meditar ×2, con el mismo tope diario |
| Gominola | 2 usos de Shu por cada uno |
| Venda | Un paso menos en el hexágono: ×2,5 pasa a ×2, ×2 a ×1,5 y ×1,5 a ×1. Nunca por debajo de lo propio, ni con Ojos encendidos |
| Estatuas | 1.000, 3.000 y 8.000 Jenny |
| Seda de regalo | 4 de vínculo. Lo que más le gusta da 5 |
| Calamidad despierta | Hay que aguantar un 40 % más, quita un 35 % más y va todo el rato como al final |
| Premio | 3 de cada mineral que reconoces, 2 fichas y 1 fragmento de estrella, por un Aliento de 6.000 Jenny |

Lo que tarda en la CI quien reacciona a tiempo, a nivel 80:

| Calamidad | Normal | Despierta |
|---|---|---|
| Ai | 87 s | 119 s |
| Brion | 80 s | 108 s |
| Hellbell | 85 s | 115 s |
| Pap | 93 s | 126 s, y cayó hasta el 79 % de vida |
| Zobae | 104 s | 142 s |

Quien juega en la CI no falla casi nunca, así que esto dice cuánto dura y que se puede ganar, no lo difícil que es. Eso queda para T143.

## 23. El Creador de Hatsus, las Calamidades y el voto (`hatsu/custom/`, `expedition/Vow`)

Objetivo del autor: un Hatsu propio puede quedar por encima de la mayoría de las técnicas, nunca de las más fuertes, y solo con muchas Calamidades.

Medido en la CI a nivel 40, cargado del todo, contra un enemigo que se lo come entero (líneas `CREADOR`):

| Técnica | Daño | Aura | Recarga |
|---|---|---|---|
| **Rosa en Miniatura** | 1.064 | 269 | 15 s |
| **Big Bang** | 992 | 254 | 12 s |
| Creador, cinco Calamidades, seis efectos y eco | 970 | 170 | 10 s |
| **Orbe doble** | 925 | 150 | 10 s |
| Creador, cinco Calamidades, Semilla con eco | 768 | 134 | 8 s |
| Creador, cinco Calamidades, canalizado (5 s) | 625 | 255 | 14 s |
| Creador, cinco Calamidades, proyectil con eco | 616 | 107 | 6,4 s |
| **Ciclotrón** | 584 | 120 | 10 s |
| Creador, sin Calamidades, zona larga | 555 | 98 | 5,8 s |
| Creador, sin Calamidades, cinco efectos | 541 | 95 | 5,6 s |
| **Bola de Nen** | 456 | 90 | 5 s |
| Creador, sin Calamidades, proyectil | 367 | 66 | 3,9 s |

- Antes, ese mismo proyectil sin Calamidades quitaba unos 1.350 por 60 de aura cada 3 s: más que ninguna técnica del mod.
- La CI falla si un Hatsu propio sin Calamidades pasa del Ciclotrón, si con las cinco pasa de la técnica más fuerte, o si con las cinco no llega ni al Ciclotrón.
- **El voto** multiplica por 1,3 (`vow_strength`). En ese tramo no hay otra técnica con la que compararse. Se quita con `vow = false`.
- Cada Calamidad da 3 puntos y sube 2 el tope de daño. Cumplir el voto da 4 puntos.

## 24. El cuarto acto (`expedition/`, sección `expedition` en `NenConfig`)

**La presión**, a continuación de la tabla de §17. Sigue quitando un 4 % de vida y un 5 % de aura por segundo cuando se llena:

| Distrito | Se aguanta | Se llena en |
|---|---|---|
| Las Fraguas | Con cualquier postura, un máximo de 14 s seguidos | 60 s |
| Mar Colgante | Con el En, que mientras tanto no deja recuperar aura | 55 s |
| Tierra Viva | Quieto en cada latido, uno cada 5 s. Moverse sube un 34 %; quedarse quieto baja lo mismo | Tres latidos seguidos |

**Las puertas**: series de 3, 4 y 5 técnicas, y 8 s para contestar cada una. Mientras se contesta, el Ren se recarga en 1 s como mucho. Fallar solo enseña otra serie.

**Las guaridas**, con las mismas reglas que las otras cinco:

| Guarida | Dura | Un golpe entero, antes de tu defensa |
|---|---|---|
| Tizne | 85 s | 44 % |
| Numa | 90 s | 46 % |
| Nana | 100 s | 48 % |

Medido en la CI a nivel 80, con alguien que ve cada aviso y tarda un tercio de segundo en moverse:

| Guarida | Quieto | Esquivando | Despierta, esquivando |
|---|---|---|---|
| Tizne | Cae en 23 s, con 9 golpes | Gana en 95 s, 0 golpes | Gana en 154 s, 0 golpes |
| Numa | Cae en 22 s, con 7 golpes | Gana en 99 s, 0 golpes | Gana en 134 s, 0 golpes |
| Nana | Cae en 59 s, con 10 golpes | Gana en 111 s, 0 golpes | Gana en 151 s, 0 golpes |

Los tiempos incluyen la escena del principio. Cero golpes no quiere decir fácil: quiere decir que ningún golpe es inevitable. La primera medida de Numa daba 5 porque su mirada
no dejaba salir a tiempo desde el borde: ahora es más estrecha (90°, y 110° al final), avisa 2,5 s antes y no cae a la vez que otra tanda. Si quien esquiva recibe más de dos golpes, la CI falla.

La presión, medida igual: aguantándola bien no sube en ninguno de los tres. Sin hacer caso duele a los 64 s en las Fraguas, a los 55 s en el Mar Colgante y a los 12 s en la Tierra Viva,
donde se paga de una vez en cada latido (20 % de vida). La Llamada, fallando una serie, se abre en 8, 11 y 13 s contestando sin dudar.

**Lo que se gana** no pega más fuerte: experiencia y Jenny por número de distrito (del séptimo al noveno), 5.000 Jenny por juntar los siete recuerdos de uno, títulos, colores
y un viaje más cómodo. En el Creador, la Brasa es lo único que suma daño: hasta un 20 %, solo al repetir y nunca en el mismo lanzamiento.

## 25. La forma híbrida (`fusion/`, sección `fusion` en `NenConfig`)

**Las dos reglas.** Un minuto fundido no quita más que un minuto con la espada y las dos mejores técnicas, y contra un jefe, de media, quita más que la espada sola. La CI falla si se rompe
cualquiera de las dos. El margen es estrecho: la espada sola ya hace el 73 % de lo primero.

Se mide en **puntos**. Un punto es un golpe de base 1, que ya lleva el multiplicador de la fusión (`fusion.damage`, 1,35) y crece con el aura, la postura y el nivel igual que un Hatsu.

**Contra un muñeco, un minuto con todo abierto.** Sin fundirse salen 364 puntos: 265 de la espada de diamante y el resto de Doble Orbe y Pozo de Gravedad.

| Fénix | Kukulkán | Kraken | Bloop | Dragón | Grifo | Cerbero | Hidra | Pegaso |
|---|---|---|---|---|---|---|---|---|
| 91 % | 86 % | 97 % | 97 % | 90 % | 87 % | 97 % | 99 % | 94 % |

**Contra los jefes**, cada uno al nivel con el que se llega a él. Es la media de cuatro tandas. Entre paréntesis, lo que quita la
espada sola en ese mismo tiempo; con un `+`, el jefe potenciado:

| Pareja | | | | | | | Frente a la espada |
|---|---|---|---|---|---|---|---|
| Fénix | Illumi: 100 % (85) | Neferpitou: 52 % (57) | Pouf+: 38 % (36) | Hisoka: 70 % (73) | Meruem: 35 % (31) | Uvogin+: 32 % (30) | ×1,05 |
| Kukulkán | Hisoka: 80 % (73) | Meruem: 38 % (30) | Uvogin+: 38 % (29) | Razor: 80 % (73) | Illumi+: 58 % (45) | Neferpitou+: 47 % (43) | ×1,16 |
| Kraken | Razor: 71 % (71) | Illumi+: 50 % (46) | Neferpitou+: 39 % (42) | Pouf: 62 % (50) | Hisoka+: 43 % (45) | Meruem+: 28 % (24) | ×1,06 |
| Bloop | Pouf: 58 % (49) | Hisoka+: 45 % (44) | Meruem+: 30 % (24) | Uvogin: 52 % (43) | Razor+: 44 % (40) | Illumi: 100 % (90) | ×1,13 |
| Dragón | Uvogin: 51 % (45) | Razor+: 40 % (42) | Illumi: 100 % (91) | Neferpitou: 49 % (56) | Pouf+: 42 % (35) | Hisoka: 68 % (71) | ×1,03 |
| Grifo | Neferpitou: 55 % (54) | Pouf+: 40 % (33) | Hisoka: 62 % (69) | Meruem: 35 % (29) | Uvogin+: 33 % (28) | Razor: 67 % (70) | ×1,04 |
| Cerbero | Meruem: 33 % (29) | Uvogin+: 32 % (28) | Razor: 68 % (70) | Illumi+: 50 % (45) | Neferpitou+: 37 % (42) | Pouf: 66 % (49) | ×1,09 |
| Hidra | Illumi+: 51 % (43) | Neferpitou+: 39 % (41) | Pouf: 62 % (49) | Hisoka+: 43 % (44) | Meruem+: 26 % (24) | Uvogin: 49 % (43) | ×1,10 |
| Pegaso | Hisoka+: 49 % (46) | Meruem+: 29 % (25) | Uvogin: 55 % (45) | Razor+: 43 % (42) | Illumi: 100 % (82) | Neferpitou: 56 % (57) | ×1,11 |

De media, ×1,09. Dragón y Grifo son las que menos sacan (×1,03 y ×1,04): lo que dan es sobre todo otra manera de pelear. Un jefe no pelea dos veces igual y la misma pareja baila
un 15 % de una tanda a otra, así que las diferencias pequeñas de la última columna son suerte. La CI pide que la media no baje de 1, y que ninguna se salga de entre 0,8 y 1,5.

Neferpitou se cura a mitad del combate, así que hay que quitarle más de una vida entera (entre 1,3 y 1,9). Se cuenta igual para la espada que para la fusión.
Las de Illumi son de una sola tanda: la única desde que se arregló su Zetsu (sección 6).

Se rinde menos que contra el muñeco porque un jefe se mueve, y fuera de su alcance se pierde más con una ráfaga que con un tajo.

**Los golpes de todas**, en puntos: tres seguidos de 1,5, 1,5 y 2,5 (uno cada 8 ticks como mucho); ráfaga de 1,5 s, 0,42 por golpe y 3,2 al cerrar, cada 5 s; golpe pesado de 1,5 a 6,0
según se cargue, cada 3 s; lanzar a alguien, 3,0. Son dos tercios o más de lo que quita una pareja (en el Bloop, la mitad): los ataques
propios están para lo que hacen, no para pegar más.

**Lo que se abre con la armonía:** a los 40, fundirse y dos ataques; a los 60, el poder; a los 80, el tercer ataque y pasar de 30 a 60 s; a los 100, el remate. Después, cinco minutos de espera.

**Topes que no cambian con el nivel**

| | |
|---|---|
| Contra un jefe | Lo que para, mueve, desarma o deja un estado dura un tercio |
| Tres segundos (Pegaso) | Lo pegado con el tiempo parado quita como mucho un 30 % de la vida, y la carga se puede cortar |
| Un paso atrás (Pegaso) | No devuelve recargas, objetos ni bloques, ni resucita |
| Al descubierto | Todo duele un 15 % más por nivel |
| Si te tumban fundido | Os separáis y sigues con un 25 % de la vida |

## 26. El choque de Hatsus (`hatsu/clash/`, sección `clash` en `NenConfig`)

| | |
|---|---|
| Compases | 5, uno cada 12 ticks. Contra un jefe herido o a máximo poder, o un maestro, cada 10 |
| Lo que acierta un jefe | 3. Meruem en su última fase y los jefes a máximo poder, 4 |
| Lo que acierta un rival | 3. Un principiante, 2 |
| Carga mínima | La mitad. Con la carga entera se empieza con 1 |
| Ganar | Tu Hatsu, con su daño de siempre, y el jefe abierto 45 ticks |
| Perder | La mitad del ataque, y tu postura y tu defensa cuentan como siempre |
| Descanso | 20 s |

**Los Hatsus cargados de los rivales** salen uno de cada tres, tardan 36 ticks y pegan ×1,5. Como se pueden esquivar, quien se aparte recibe menos que antes.

**La paciencia del rival del Coliseo** (`arena.patience_ticks`, 50): si pasa ese tiempo sin acertar, aguanta todos los empujones hasta que acierta.

## 27. Los elementos (`hatsu/element/`, sección `elements` en `NenConfig`)

El daño es el de un Hatsu que pegara esa base: crece con el aura, y cuentan la postura, la armadura y la guardia de un jefe. No depende de lo que pegue el Hatsu que la trae.

| Combinación | Base a quien la lleva | Base a los de cerca | Además |
|---|---|---|---|
| Descarga | 2,5 | 5 | 20 ticks clavado |
| Témpano | 2 | | 50 ticks clavado |
| Vapor | 2 | | 60 ticks de ceguera a todos |
| Llamarada | 3 | 3 | Arden todos |
| Quiebra | 7 | | |
| Estallido | 5 | 5 | |
| Contagio | | | 100 ticks de Veneno II a todos |

Radio de 5 bloques. Lo que alguien lleva encima dura 120 ticks. Cada enemigo combina una vez cada 80. A un jefe le dura un tercio lo que clava, ciega o envenena.

## 28. Jugar con amigos (`party/`, sección `party` en `NenConfig`)

Ir en grupo no da vida, daño ni aura.

| | |
|---|---|
| Experiencia a quien está a menos de 48 bloques | 35 % de lo que da el enemigo, antes de los extras de quien lo vence. Nada por un jefe ni por otra persona |
| Encargo compartido | Lo que pedía × (1 + 0,5 por cada persona que lo recibe), hacia arriba. Cada cual cobra lo suyo, según su estrella |
| Aguante de los enemigos de la historia | El daño que reciben se divide entre 1 + 0,6 por cada persona de compañía que siga en pie |
| Daño de los enemigos de la historia | El mismo |
| Duelo | Círculo de 24 bloques de radio, 3 s de cuenta atrás y tablas a los 5 minutos |

Entre dos tardan un 20 % menos que en solitario, si los dos pegan igual (1,6 de aguante entre 2). Entre cuatro, un 30 % menos (2,8 entre 4).

## 29. Un mundo que se mueve (`happening/`, sección `happenings` en `NenConfig`)

| | |
|---|---|
| Cada cuánto | 40 minutos en la superficie, desde el examen. Dura 15. A entre 120 y 240 bloques |
| Presa enorme | 0,7 de la vida y 0,6 del golpe de una alfa de tu nivel (§22). La embestida, 1,6 veces ese golpe |
| Se busca | Un enemigo de tu tramo, con el doble de vida y 1,15 veces su golpe. Paga encargo y medio de caza |
| Caravana | 3 asaltantes de un tramo menos. Quien vende aguanta 40 golpes. Paga un encargo de caza sin experiencia, y 3 minutos a mitad de precio |
| Roca del cielo | 10 bloques de mena |
| Se habla bien | 0,9 del precio, 3 días de Minecraft. Se suma a la rebaja de reputación (0,6 como mucho): 0,54 |
| Se habla mal | 1,25 del precio, lo mismo |

La mitad de precio de la caravana es de lo que vale el objeto, y no se suma a las otras.

Medido en la CI (`HappeningTests`, líneas `SUCESO`), con el equipo que se lleva a ese nivel y en Ten:

| Nivel | Presa enorme: golpes para vencerla | Quita, de tu vida | «Se busca»: golpes | Quita |
|---|---|---|---|---|
| 1 | 4 | 21,6 % | 7 | 12 % |
| 12 | 6 | 18,1 % | 7 | 8,7 % |
| 23 | 9 | 7,4 % | 6 o 7 | 4,4 a 5 % |
| 62 | 20 | 6,6 % | 22 | 5,7 % |
| 100 | 20 | 6,8 % | 17 | 4,1 % |

## 30. Alguien de tu clan va contigo

Diseño: [`docs/DISENO-ACOMPANANTE.md`](docs/DISENO-ACOMPANANTE.md). Los números, en `own_clan` de la configuración (`escort_*`).

| | Sin entrenar | Los seis atributos a 100 |
|---|---|---|
| Pega, de lo que pegas tú | 10 % | 25 % |
| Golpes que aguanta | 8 | 20 |

Un golpe por segundo. Si no has pegado desde el anterior, la misma parte de lo que pegas a mano. No baja a nadie de 1 de vida.

| | |
|---|---|
| Lo suyo | Cada 12 segundos |
| Especialista | Devuelve un 5 % del aura máxima |
| Recuperarse | Un golpe cada 2 segundos sin pelear |
| Descanso si no puede más | Un día del clan, la mitad con enfermería |
| Aprender | Un punto cada 12 enemigos, 3 al día como mucho |

Medido en la CI (`EscortTests`, líneas `ESCOLTA`): entrenada al máximo y a nivel 40, pegas 210 y pega casi 52, un 25 %. Alguien recién llegado aguanta 9 o 10 golpes: ya trae algo entrenado.

## 31. Los campamentos y el aura de un grupo

Diseño: [`docs/DISENO-ESCUADRONES.md`](docs/DISENO-ESCUADRONES.md). Los números, en `squads` de la configuración.

| | |
|---|---|
| Atacan a la vez | 3 de cerca y 2 de lejos. Los demás rodean |
| Quien manda una compañía | El doble de vida y un 20 % más de golpe. Los suyos pegan un 15 % más mientras siga en pie |
| Se rinden | Por debajo de media vida, si ha caído quien manda |
| Te ven | A 20 bloques de frente, 6 en Zetsu |
| Dar la voz | 2 segundos |

**El botín va con lo difícil que era para ti:** de 0,4 veces (pan comido) a 1,6 (huye). La base es lo que te pagan por un encargo de caza: la mitad en un destacamento, entera en un escuadrón y el doble en una compañía. A escondidas, la mitad de todo.

**Medido en la CI** (líneas `ESCUADRON`, dos pasadas). Quien pelea va a puño y va a por el más cercano, sin esquivar, sin Hatsus y sin curarse, así que es lo peor que puede pasar:

| | Nivel | Son | Veredicto | Dura | Vida que quitan en total |
|---|---|---|---|---|---|
| Destacamento | 12 | 3 o 4 | Pan comido | 4 o 5 s | 7 a 9 % |
| Destacamento | 30 | 4 | Favorable | 8 o 9 s | 45 a 47 % |
| Escuadrón | 23 | 8 | Entre favorable y reñido | 17 o 18 s | 37 a 70 % |
| Escuadrón | 45 | 6 o 7 | Reñido | 36 s | 183 a 193 % |
| Compañía | 39 | 10 | Reñido | 30 a 36 s | 106 a 146 % |
| Compañía | 80 | 10 a 12 | Peligroso | 49 a 51 s | 214 a 310 % |

El color dice la verdad: en «pan comido» y «favorable» se gana hasta sin esquivar, y desde «reñido» hay que pelear bien, tumbarlos de uno en uno o curarse.

## 32. Los sitios con guardia

Diseño: [`docs/DISENO-LUGARES.md`](docs/DISENO-LUGARES.md). Los números, en `grounds`; la pelea y el botín, en `squads`.

| | |
|---|---|
| Eres de los suyos | Desde 50 de reputación con quien manda |
| Van a por ti nada más verte | Desde −20. Con las familias se empieza en −50: van a por ti hasta que el Corredor te avale (arco 2) o te ganes la reputación |
| Peaje | 0,3 veces lo que te pagan por un encargo de caza |
| Dentro sin pagar | 6 segundos para salir |
| Ponerlos en tu contra | −10 con ellos |
| Echarlos | +10 con los de enfrente |
| Descansar con ellos | Medio botín de destacamento, una vez por turno |
| Bestias corrientes del bosque | A 0,6 veces tu nivel, con el 35 % de la vida y del golpe de una presa enorme |
| La alfa | Como una presa enorme de tu nivel |

## Pendientes de balance (ideas)
- Posible buff visible del desbloqueo (si en juego no "se nota" el salto a tier diamante).
- Afinar vida de Meruem: con su perfil ronda 1160 a nivel 39 (la nota anterior de ~245 no contaba el perfil).
