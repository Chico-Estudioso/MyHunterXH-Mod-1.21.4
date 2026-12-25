# Sondeo de los Hatsus

> Qué hace cada una de las 62 técnicas, si servía de algo y qué se ha cambiado. Sustituye a la lista de mejoras que había aquí.
> Cómo se ven no entra: se rehace con Blockbench. Eso sigue en `HATSU_DESIGN.md`.

## Resultado

**12 estaban bien, a 25 les fallaban los números o algo concreto y 25 no hacían lo que decían o no servían.** Las de atacar
estaban bien en general. Las que fallaban eran, como sospechabas, las de utilidad.

Lo que se repetía:

- **En Minecraft, cegar o confundir a un enemigo no le hace nada**, y eso era lo único que hacían muchas. Ahora el ciego te pierde, el
  confundido se pega con el de al lado y el controlado pelea para ti (`nen/system/MobMinds`).
- **«Clavado» era solo Lentitud.** Ahora no se anda ni se salta (`NenControl.bind`), y hay técnicas que cortan el Nen (`NenControl.silence`).
- **Un golpe que llega justo después de otro no cuenta.** Las ráfagas y los chorros perdían la mitad del daño.
- **Fabricaban diamantes y oro.** Copiar un bloque de diamante o un objeto cualquiera salía casi gratis.
- **Las de área herían a tus mascotas** y a tu bestia de Nen, y varias atravesaban paredes. Ahora todas apuntan por `hatsu/Aim`.
- **Las que apuntaban a un punto pasaban por el lado del enemigo** y estallaban detrás.
- **Lanzarla sin poder usarla** ya no gasta aura y te dice por qué.

![El árbol de mejoras de Hatsus, rehecho en #302](img/arbol-hatsus.png)

*Fotos del juego, sacadas por la CI.*

## Cómo se ha medido

`HatsuTests` lanza cada técnica en la CI como la lanza un jugador, contra dos enemigos sin Nen, y falla si no hace lo que dice. Va con
nivel 40, en Ten, a puño y sin entrenar. Deja una línea `HATSU` por técnica.

- **Aura** es lo que gasta de un toque; en las que se mantienen, cinco segundos. **Por aura** es el daño a un solo enemigo entre el aura gastada.
- Contra alguien con el aura encendida entra bastante menos: sin Nen se recibe más del doble.
- En las zonas se supone que el enemigo no se mueve de dentro.
- Es un robot contra enemigos quietos. Dice si funciona, no si es divertida.

**P** Principiante · **A** Avanzado · **M** Maestro. **=** estaba bien · **±** números o un fallo concreto · **↻** rehecha

## Potenciador

| Técnica | | Aura | Recarga | Daño | Por aura | | Qué le pasaba |
|---|---|---|---|---|---|---|---|
| Estallido de Aura `aura_burst` | P | 20 | 5 s | 54 | 2,7 | = | — |
| Jajanken: Piedra `jajanken_rock` | P | 25 | 3 s | 97 (292) | 3,9 | ± | Multiplicaba el daño del arma: con una espada de netherita era, con diferencia, lo mejor del mod. Ahora cuenta la Fuerza, no el arma |
| Jajanken: Tijeras `jajanken_scissors` | P | 18 | 2 s | 69 | 3,9 | ± | Igual que Piedra, y además a todos los de delante cada 2 s. Ahora cuenta la Fuerza |
| Tormenta de Golpeos `aura_ward` | A | 29 | 12 s | 206 (481) | 7 | = | — |
| Curar con Galleta `cookie_heal` | A | 29 | 12 s | — | — | = | — |
| Refuerzo Muscular `muscle_reinforce` | A | 34 | 30 s | — | — | ± | Se podía llevar puesta siempre. Dura menos y recarga 30 s |
| Entrenamiento de Ko `nen_regen_boost` | A | 44 | 20 s | — | — | ↻ | Era el Ko, pero gratis. Ahora cuesta aura y es un segundo Ko que no gasta la recarga del primero |
| Big Bang Impact `big_bang_impact` | M | 84 | 12 s | 337 (1012) | 4 | = | — |
| Rugido de Nen `nen_roar` | M | 44 | 12 s | 163 | 3,7 | ± | Se quedaba corto para una de Maestro. Pega más y corta el Nen 2 s |
| Quiebra Montañas `skin_fortification` | M | 49 | 15 s | 202 (607) | 4,1 | ± | Pedía tener En puesto para pegar bien. Ya no |

## Transmutador

| Técnica | | Aura | Recarga | Daño | Por aura | | Qué le pasaba |
|---|---|---|---|---|---|---|---|
| Paso Relámpago `blink_step` | P | 12 | 4 s | — | — | ± | Podía meterte dentro de una pared. Busca un hueco y, si no lo hay, no gasta |
| Descarga Eléctrica `electric_dash` | P | 18 | 6 s | 70 | 4 | = | — |
| Palma del Rayo `lightning_palm` | P | 69 | 3 s | 330 | 4,8 | ± | La mitad de los golpes se perdían. Ahora cuentan todos y frena |
| Impulso de Velocidad `speed_burst` | P | 15 | 15 s | — | — | ± | Se podía llevar puesta siempre. Dura de 10 a 12 s y recarga 15 |
| Bungee Gum `bungee_gum` | A | 23 | 4 s | — | — | = | — |
| Tirón de Bungee `bungee_pull` | A | 24 | 6 s | — | — | = | — |
| Cadena de Rayo `chain_lightning` | A | 27 | 8 s | 80 | 2,9 | ± | Al que estaba solo le daba una vez y no dos |
| Nova de Escarcha `frost_nova` | A | 27 | 7,5 s | 92 | 3,3 | = | — |
| Texture Surprise `texture_surprise` | A | 20 | 20 s | — | — | ↻ | Quien ya te perseguía te seguía viendo. Ahora te pierde de verdad |
| Doble Orbe `double_orb` | M | 49 | 10 s | 315 (946) | 6,4 | ↻ | Los orbes salían abiertos y casi nunca daban los dos. Ahora se juntan donde miras |
| Dragón Dive `rhythm_echo` | M | 39 | 10 s | 225 | 5,7 | ± | Era la que más pegaba por aura entre las de Maestro. Baja, pero alcanza a los de alrededor |
| Ripper Cyclotron `ripper_cyclotron` | M | 39 | 10 s | 209 (628) | 5,4 | = | — |

## Emisor

| Técnica | | Aura | Recarga | Daño | Por aura | | Qué le pasaba |
|---|---|---|---|---|---|---|---|
| Nen Médico `medical_nen` | P | 42 | 5 s | — | — | ↻ | Gastaba 75 de aura por segundo y curaba siempre al jugador más cercano, estuviera herido o no. Ahora gasta 12 y elige al que peor esté, tú incluido |
| Puño de Nen a distancia `nen_punch_ranged` | P | 20 | 3 s | 90 (266) | 4,6 | = | — |
| Onda de Nen `nen_wave` | P | 102 | 4,5 s | 291 | 2,9 | ± | La mitad de los golpes se perdían. Ahora cuentan y mantiene a todos a raya |
| Lanza de Sangre `blood_lance` | A | 29 | 7 s | 105 (311) | 3,6 | ± | Un toque te curaba entero cada 7 s. Tiene tope: 5 de vida, o 15 cargada |
| Galería del Diablo `devils_gallery` | A | 90 | 8 s | 11 | 0,1 | ↻ | Solo borraba los proyectiles. Ahora los devuelve a quien los lanzó |
| Campo de Llamas `flame_field` | A | 31 | 11 s | 202 (403) | 6,5 | ± | Rendía cuatro veces más que el resto por aura. Quema a la mitad de ritmo, y cargarla ahora sí sube el daño |
| Bola de Nen `nen_ball` | A | 30 | 5 s | 159 (473) | 5,4 | = | — |
| Volea de Nen `nen_volley` | A | 34 | 8 s | 159 (630) | 4,7 | ± | Solo contaba una de las estrellas que llegaban juntas. Ahora cuentan todas |
| Radiación de Aura `aura_radiation` | M | 49 | 8 s | 135 (406) | 2,8 | ± | Se quedaba corta para lo que cuesta. Pega un 50 % más |
| Absorción de Nen `nen_absorption` | M | 6,3 | 12 s | 69 | 11 | ± | A quien no tuviera Nen no le sacaba nada, y vaciaba a los jefes. Las dos cosas, corregidas. El coste es lo que queda tras recuperar lo que saca |
| Bomba Rosa `rose_bomb` | M | 88 | 15 s | 376 (1121) | 4,3 | ± | La más cara del mod rendía poco. Pega más y a todos los de 6 bloques |
| Lluvia de Estrellas `star_rain` | M | 44 | 12 s | 191 | 4,3 | ↻ | Caían en corro y dejaban el centro vacío: a quien apuntabas no le daban. Ahora hay una en el centro |

## Conjurador

| Técnica | | Aura | Recarga | Daño | Por aura | | Qué le pasaba |
|---|---|---|---|---|---|---|---|
| Varita del Choque `dowsing_chain` | P | 14 | 3 s | 66 | 4,8 | ± | Clavaba tanto rato y tan barato que dejaba sin sentido a la Cadena de Nen. 2 s |
| Cadena del Juicio `judgment_chain` | P | 21 | 8 s | 81 | 3,8 | = | — |
| Cadena de Nen `nen_chain` | P | 20 | 6 s | 22 | 1,1 | ± | Frenaba, sin llegar a sujetar. Ahora clava de verdad 4 s |
| Copiar Objeto `copy_object` | A | 29 | 20 s | — | — | ↻ | Duplicaba cualquier cosa. Ahora presta una copia de tu equipo que no se desgasta y se deshace en 3-6 min |
| Deme-chan `deme_chan` | A | 43 | 6 s | 56 | 1,3 | ↻ | Quitaba vida también a tus aliados y mascotas, y gastaba 45 de aura por segundo. Ahora gasta 10, arrastra a los enemigos hacia ti y te saca el veneno |
| Doble Falso `fake_double` | A | 24 | 15 s | — | — | ↻ | El doble era un muñeco de nieve y los enemigos volvían a por ti. Ahora van a por él |
| Gallery Fake `gallery_fake` | A | 20 | 10 s | — | — | ↻ | Duplicaba bloques de diamante. Ahora copia material de obra, de 16 a 64 |
| Barrera de Nen `nen_barrier` | A | 29 | 18 s | — | — | ↻ | El muro era de piedra de verdad y se quedaba para siempre. Ahora es más ancho y se deshace a los 8 s |
| Escudo de Nen `nen_shield` | A | 81 | 15 s | — | — | ↻ | Hacía casi lo mismo que Galería del Diablo. Ahora para lo que venga de frente, aparta y cubre más que ninguna |
| Doctor Blythe `doctor_blythe` | M | 34 | 25 s | — | — | ± | Regeneración de 30 s cada 15 s: no se acababa nunca. También cura a mascotas y bestia |
| Danza del Titiritero `puppeteer_dance` | M | 44 | 20 s | 81 | 1,9 | ↻ | Cegaba y frenaba, como otras cinco. Ahora se pegan entre ellos |
| Terpsichora `terpsichora` | M | 49 | 24 s | — | — | ± | Duraba 8 s de cada 15. Ahora 12 de cada 24, y pega más mientras dura |

## Manipulador

| Técnica | | Aura | Recarga | Daño | Por aura | | Qué le pasaba |
|---|---|---|---|---|---|---|---|
| Aguja Manipuladora `needle_curse` | P | 25 | 12 s | — | — | ↻ | El enemigo cambiaba de idea al momento. Ahora pelea para ti 8 s |
| Aguja de Alfileres `pin_needle` | P | 29 | 7 s | — | — | ↻ | Un enemigo con Nen lo seguía usando. Ahora lo clava 3 s y se lo corta 4 |
| Aguja Hipnótica `hypnotic_needle` | A | 54 | 25 s | — | — | ↻ | Mataba de golpe a cualquier criatura normal, y el control se perdía enseguida. Ahora dura 15 s y pega más; a los grandes los aturde |
| Polvo de Escamas `scale_powder` | A | 29 | 12 s | — | — | ↻ | Cegar a un enemigo no le hacía nada. Ahora el ciego te pierde |
| Lanzamiento Guiado `spiritual_message` | A | 25 | 6 s | 94 | 3,8 | ↻ | Daba igual la espada que llevaras: pegaba siempre lo mismo. Ahora cuenta la tuya, y el pico excava como si picaras tú |
| Nube de Esporas `spore_cloud` | A | 34 | 9 s | 174 | 5,1 | ± | Cuesta menos y abarca más |
| Deep Purple `deep_purple` | M | 69 | 45 s | 156 | 2,3 | ↻ | Eran golems de hierro, iguales a nivel 1 que a 100, y se acumulaban sin fin. Ahora crecen contigo, duran medio minuto y son siete como mucho |
| Clon de Humo `smoke_clone` | M | 34 | 20 s | — | — | ↻ | El clon caía de un golpe y volvían a por ti. Ahora pelean con él mientras tú te vas |
| Cárcel de Humo `smoky_jail` | M | 59 | 18 s | 206 | 3,5 | ↻ | Frenaba y poco más. Ahora encierra: ni se mueve ni usa Nen, y se asfixia |

## Especialista

| Técnica | | Aura | Recarga | Daño | Por aura | | Qué le pasaba |
|---|---|---|---|---|---|---|---|
| El Cristal `aura_sense` | P | 19 | 15 s | 114 | 5,9 | ↻ | Dejaba un cristal del End, que al estallar también te hería a ti. Ahora vigila, avisa y solo daña a tus enemigos |
| Percepción de Minerales `nen_vision` | P | 9,7 | 5 s | — | — | ↻ | Marcaba las menas con partículas, que la piedra tapa. Ahora se ven a través, cada una de su color |
| Onda de Vacío `nen_whisper` | P | 18 | 3 s | 78 (233) | 4,4 | ± | Estallaba detrás del enemigo si no había pared. Ahora llega a quien miras; cuesta un poco más |
| Lectura de Aura `aura_reading` | M | 14 | 20 s | — | — | ↻ | Te daba un libro con tres datos. Ahora ves su ficha y le entra un 25 % más de daño |
| Pozo de Gravedad `gravity_well` | M | 44 | 13 s | 172 | 3,9 | ± | Pegaba el doble de lo que toca para algo que además los retiene |
| Copia de Nen `nen_copy` | M | 29 | 30 s | 323 | 11 | ± | De las que se mantienen solo sacaba un instante. Ahora funciona con todas; recarga 30 s. Medida copiando Bola de Nen a media carga |
| Mano de Midas `nen_insight` | M | 39 | 20 s | 140 | 3,6 | ↻ | Volvía oro nueve bloques de terreno cada vez. Ahora baña en oro a un enemigo, o un solo bloque |

Entre paréntesis, con la carga entera. Las que llevan **=** solo cambian en que ya no hieren a los tuyos ni atraviesan paredes.

## Por comprobar jugando

- Que controlar a un enemigo se note útil y no una trampa (T73).
- Que los señuelos aguanten lo suficiente (T74).
- Las distancias de las que se mantienen: Onda, Palma y Deme-chan (T72).
