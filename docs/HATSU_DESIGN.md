# HATSU_DESIGN.md — Diseño y hoja de ruta de los Hatsu

> Objetivo: que **cada Hatsu tenga su efecto único y su animación**, no solo un nombre.
> **Solo vale para el aspecto.** Lo que hace cada una de las 62 ha cambiado en 0.73.0 y está en `HATSU_MECHANICS.md`.
>
> Estado tras la revisión de 0.31.19: **las 54 técnicas ya funcionan mecánicamente**
> (daño / estados / utilidad / curas, muchas con carga e impactos `HatsuImpact`).
> Lo que falta casi siempre es **identidad visual**: casi todas comparten el mismo
> `burst()` (polvo de color) + sonido genérico. El "rework" consiste sobre todo en darles
> **partícula/proyectil propio, animación de lanzamiento y sonido temático**.

![Seis de las diez posturas de carga](img/hatsu-cargas.jpg)

*Fotos del juego, sacadas por la CI.*

## Leyenda de estado
- ✅ **Mecánica OK** — hace lo que promete su nombre.
- 🎨 **Falta identidad** — funciona pero su efecto visual es genérico (`burst`), sin animación/proyectil propio.
- 🔧 **Arreglado recientemente** — placeholder ya resuelto.
- 🛠️ **Necesita sistema** — su versión ideal requiere mecánica nueva (se anota).

Casi todas están en estado ✅+🎨 (funcionan, pero piden identidad visual). Las marco aparte solo cuando difieren.

---

## ENHANCER (Reforzador) — golpes y aguante
| ID (rango) | Propósito | Efecto actual | Visual a añadir |
|---|---|---|---|
| jajanken_rock (P) | Puñetazo demoledor (Roca) | melee ×4 ATK + empuje + cráter, cargable | ⭐ anim. de puño cargado, onda de polvo/roca, sonido de impacto pesado |
| jajanken_scissors (P) | Corte (Tijera) | golpe cortante a 1 objetivo | estela de corte, partícula de filo |
| aura_burst (P) | Estallido de aura | AoE empuje + shockwave | cúpula de aura expansiva |
| muscle_reinforce (A) | Refuerzo muscular | buff Resistencia+Fuerza (cargable) | aura dorada envolvente sostenida |
| nen_regen_boost (A) | Recarga de aura | restaura 50–100% aura (cargable, coste 0) | remolino de aura hacia el cuerpo |
| cookie_heal (A) | Recuperación (Cookie) | regen+absorción (cargable) | destello de curación |
| big_bang_impact (M) | Golpe al suelo total | AoE r10–14 + shockwave + blast | ⭐ cráter masivo, grietas, cámara temblando |
| skin_fortification (M) | Piel de acero | Resistencia III + Absorción | piel metálica brillante |
| nen_roar (M) | Rugido de aura | AoE daño 8 + slow | onda sónica visible |

## TRANSMUTER (Transmutador) — aura con propiedad (elemento)
| ID (rango) | Propósito | Efecto actual | Visual a añadir |
|---|---|---|---|
| lightning_palm (P) | Palma de rayo (Killua) | golpe + cadena a cercanos | ⭐ rayo encadenado real, chispas |
| speed_burst (P) | Explosión de velocidad | buff velocidad/salto/fuerza | estela de movimiento |
| electric_dash (P) | Embestida eléctrica | dash + daño al pasar | rastro de relámpago |
| bungee_gum (A) | Goma-goma (Hisoka) | te impulsas hacia el objetivo | ⭐ hilo elástico visible jugador→objetivo |
| texture_surprise (A) | Camuflaje de textura | invisibilidad + apaga En | distorsión al activar |
| double_orb (M) | Orbe doble (Silva) | golpea 2 objetivos + suelo elemental | dos orbes orbitando |
| rhythm_echo (M) | Eco/ritmo | de-aggro + ciega + velocidad | ondas concéntricas |
| ripper_cyclotron (M) | Disco giratorio | proyectil daño alto + AoE (cargable) | ⭐ disco de aura que vuela y vuelve |
> Nota: el **Mau** del Transmutador ya reacciona al elemento (0.31.18). El rework debería **teñir la partícula de cada Hatsu de Transmutador con su elemento** (agua/rayo/fuego…).

## EMITTER (Emisor) — aura a distancia
| ID (rango) | Propósito | Efecto actual | Visual a añadir |
|---|---|---|---|
| nen_punch_ranged (P) | Puñetazo a distancia (Leorio) | golpe lejano (cargable) | ⭐ puño de aura que viaja |
| medical_nen (P) | Cura a distancia | cura aliado/propio (cargable) | haz verde de sanación |
| nen_wave (P) | Onda de aura | onda frontal daño (cargable) | abanico de energía |
| nen_ball (A) | Bola de aura (Razor) | bola daño+empuje+blast (cargable) | ⭐ proyectil esférico con cola |
| devils_gallery (A) | Galería del diablo | destruye proyectiles + resistencia | escudo de orbes |
| nen_volley (A) | Ráfaga | múltiples proyectiles (cargable) | lluvia de balas de aura |
| aura_radiation (M) | Radiación (Meruem) | aura dañina AoE + shockwave | campo de radiación pulsante |
| nen_absorption (M) | Absorción | drena aura del objetivo | hilo de aura objetivo→jugador |
| rose_bomb (M) | Bomba Rosa (Meruem) | bomba AoE daño alto (cargable) | ⭐ explosión rosa enorme |

## CONJURER (Conjurador) — objetos y contratos
| ID (rango) | Propósito | Efecto actual | Estado/Visual |
|---|---|---|---|
| nen_chain (P) | Cadena (Kurapika) | slow+weakness | cadena conjurada visible |
| dowsing_chain (P) | Cadena buscadora | detecta seres (glow) | ✅ utilidad; péndulo visual |
| judgment_chain (P) | Cadena del juicio | weakness+glow+slow | cadena al corazón |
| deme_chan (A) | Aspiradora (Shizuku) | aspira items cercanos | ✅ utilidad; vórtice |
| nen_shield (A) | Escudo | Resistencia II | escudo conjurado frontal |
| gallery_fake (A) | Copia de objetos (Kortopi) | **copia el bloque que miras** 🔧 | hologramas verdes |
| copy_object (A) | Copia objeto en mano | duplica 1 item | ✅ utilidad |
| nen_barrier (A) | Barrera | resistencia + fire res | burbuja |
| fake_double (A) | Doble falso | ciega/confunde cercanos (señuelo) | ⭐ clon ilusorio real (entidad señuelo) 🛠️ |
| terpsichora (M) | Terpsícora | buff velocidad/fuerza/dig | aura de danza |
| doctor_blythe (M) | Doctora (Neferpitou) | cura propio+aliados (cargable) | enfermera conjurada |
| puppeteer_dance (M) | Danza del titiritero | slow+ciega+weakness AoE | hilos de marioneta |

## MANIPULATOR (Manipulador) — control
| ID (rango) | Propósito | Efecto actual | Estado/Visual |
|---|---|---|---|
| needle_curse (P) | Aguja (Illumi) | pone al mob a atacar a otro | aguja en la frente |
| pin_needle (P) | Clavar | slow + no salto | aguja inmovilizante |
| hypnotic_needle (A) | Aguja hipnótica | quita target + slow | espiral hipnótica |
| scale_powder (A) | Polvo de escamas (Pouf) | slow AoE | nube de polvo |
| spiritual_message (A) | Mensaje espiritual | detecta mayor Nen + dirección | ✅ utilidad |
| spore_cloud (A) | Nube de esporas | veneno+slow AoE | nube tóxica |
| deep_purple (M) | Deep Purple (Morel) | AoE daño+slow (humo) | ⭐ humo manipulable |
| smoky_jail (M) | Cárcel de humo (Morel) | encierra mobs (slow IX) | jaula de humo |
| smoke_clone (M) | Clon de humo | efectos sobre cercanos | ⭐ clon de humo (entidad) 🛠️ |

## SPECIALIST (Especialista) — únicas
| ID (rango) | Propósito | Efecto actual | Estado/Visual |
|---|---|---|---|
| nen_vision (P) | Visión de Nen (Pairo) | activa En | ✅ utilidad |
| nen_whisper (P) | Susurro | mensaje a jugador lejano | ✅ utilidad |
| aura_sense (P) | Sentido del aura | percibe seres (glow) | ✅ utilidad |
| nen_copy (M) | Copia (Ging) | **relanza tu última técnica gratis** 🔧 | aura imitando la técnica copiada |
| aura_reading (M) | Lectura de aura | lee tipo/nivel/aura del objetivo | ✅ utilidad |
| nen_insight (M) | Perspicacia | revelación/percepción amplia | ✅ utilidad |

---

## Plan de rework propuesto (por tandas)
1. **Paleta + sonido por TIPO**: cada NenType con su familia de partículas y SFX (base coherente barata).
2. **Las 7 icónicas (⭐)** primero: jajanken_rock, lightning_palm, bungee_gum, ripper_cyclotron, nen_ball, rose_bomb, big_bang_impact — proyectil/animación propios.
3. **Proyectiles de Emisor**: una entidad proyectil reutilizable (cola + impacto) para nen_punch_ranged/nen_ball/nen_volley/nen_wave.
4. **Señuelos reales** (🛠️): entidad clon para fake_double / smoke_clone.
5. **Transmutador elemental**: teñir las partículas de sus Hatsu con el `ElementAffinity`.
6. **Resto**: partícula+sonido temático por técnica.

## Cómo encaja con texturas/Blockbench
- Las **animaciones de lanzamiento** del jugador son limitadas en vanilla; el grueso de la
  identidad irá por **partículas + entidades-proyectil + sonido**. Para proyectiles "guapos"
  conviene un **modelo Blockbench** (geo JSON) por familia (bola de aura, disco, etc.).
- Cuando el usuario mande modelos/texturas, se integran en estas entidades.

## Pendiente del usuario
- Marcar **prioridades** (¿empezamos por las 7 icónicas?).
- Enviar **texturas/modelos** de proyectiles y talismanes.
