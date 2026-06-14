# HATSU_MECHANICS.md — Revisión MECÁNICA de los Hatsu (qué mejorar de gameplay)

> Complementa a `HATSU_DESIGN.md` (que trata animaciones/efectos/texturas). Aquí **solo
> mecánicas**: balance, redundancias, exploits, profundidad de juego. Estado: las 54 funcionan;
> esto es la lista de mejoras de *gameplay* para priorizar.

## Problemas transversales (afectan a varias técnicas)
1. **Redundancia de "Lentitud AoE"**: demasiadas técnicas hacen básicamente lo mismo
   (`scale_powder`, `smoky_jail`, `deep_purple`, `spore_cloud`, `aura_burst`, `puppeteer_dance`,
   `nen_chain`…). Cada una debería tener una **firma de control distinta** (raíz, levitación,
   sueño, miedo, redirección…), no solo Slowness.
2. **Golpeo automático (hitscan) vs proyectil real**: las técnicas a distancia del Emisor y
   varias del Transmutador usan `targetInFront` (impacto garantizado al que mires). Convertir las
   ofensivas en **proyectiles esquivables** da habilidad y juego limpio en PvP.
3. **EXPLOITS de duplicación** ⚠️: `copy_object` duplica **cualquier** ítem por aura barata y
   `gallery_fake` te da el **bloque real** que miras → romper economía/dupe. Mecánica a corregir:
   que las copias sean **temporales/“falsas”** (desaparecen) o **cuesten materiales**, y nunca
   dupliquen ítems valiosos.
4. **Especialista demasiado informativo**: casi todo es "revelar/leer". Deberían dar **pago de
   combate** (p. ej. tras escanear, el objetivo recibe +daño tuyo un rato).
5. **Carga (charge) desigual**: ~18 son cargables; varias "grandes" instantáneas (p. ej.
   `ripper_cyclotron`, `double_orb`, `deep_purple`) ganarían con versión cargada.
6. **Falta de interacción con el tipo**: las técnicas de Transmutador no usan su `ElementAffinity`
   (salvo `double_orb`). Podrían escalar/variar según el elemento.

---

## ENHANCER
| ID | Mecánica actual | Mejora mecánica |
|---|---|---|
| jajanken_rock | melee ×4 ATK + cráter (carga) | Añadir **lanzamiento hacia arriba** (juggle) a plena carga; bonus si el objetivo está aturdido |
| jajanken_scissors | corte a 1 objetivo | **Ignora armadura** y aplica **sangrado** (DoT) — diferenciarla de Roca |
| aura_burst | empuje AoE + 2 daño | Daño muy bajo: subirlo y añadir **stun breve** en el centro |
| muscle_reinforce | Resist+Fuerza (carga) | Añadir **resistencia a empuje**; que el daño recibido recargue algo de aura |
| nen_regen_boost | restaura 50–100% aura | Bien; añadir **cura pequeña** y limpiar 1 debilitación |
| cookie_heal | regen+absorción | OK; que **limpie veneno/wither** |
| big_bang_impact | AoE r10–14 + onda | OK; **eleva** a los enemigos y rompe terreno frágil en el radio |
| skin_fortification | Resist III + Absorción | OK; mientras dure, **refleja** algo del daño cuerpo a cuerpo |
| nen_roar | AoE daño + slow | Cambiar slow por **miedo** (mobs huyen) + empuje — firma propia |

## TRANSMUTER (debería usar su elemento)
| ID | Mecánica actual | Mejora mecánica |
|---|---|---|
| lightning_palm | golpe + cadena | A plena carga, **paraliza** (no se mueve) al primario |
| speed_burst | buff velocidad/salto/fuerza | Añadir **frames de esquiva** breves (resist alta 1s) al activar |
| electric_dash | dash + daño | Dejar **rastro electrificado** que daña a quien lo cruce 2s |
| bungee_gum | te impulsas al objetivo | **Marca elástica**: el objetivo queda atado y es **atraído de vuelta** a ti (o tú a él) |
| texture_surprise | invis + apaga En | Dejar un **señuelo** en tu sitio al volverte invisible |
| double_orb | golpea 2 + suelo elemental | Que **el nº de orbes y el efecto** escalen con el elemento/carga |
| rhythm_echo | de-aggro + ciega | OK; añadir **confusión** (redirige el ataque del enemigo) |
| ripper_cyclotron | daño alto a 1 (hitscan) | Volverlo **disco-proyectil que atraviesa** varios y **vuelve** (ida y vuelta) |

## EMITTER (pasar ofensivas a proyectil real)
| ID | Mecánica actual | Mejora mecánica |
|---|---|---|
| nen_punch_ranged | golpe lejano (hitscan) | **Proyectil** esquivable; a plena carga, traspasa |
| medical_nen | cura aliado/propio | OK; **limpia debilitaciones** del objetivo |
| nen_wave | cono frontal | OK; **empuje** escalado con carga |
| nen_ball | bola daño+blast (hitscan) | **Proyectil** con área de impacto real |
| devils_gallery | destruye proyectiles + resist | Mejor: **reflejar** los proyectiles al atacante |
| nen_volley | múltiples impactos | **Proyectiles** dispersos (algunos pueden fallar) |
| aura_radiation | AoE daño | Añadir **DoT (wither)** acumulativo — el "aura tóxica" de Meruem |
| nen_absorption | drena aura | OK; **curarte** una fracción del aura drenada |
| rose_bomb | AoE daño alto | **Detonación retardada** (1–2s) para más daño y juego de posicionamiento |

## CONJURER
| ID | Mecánica actual | Mejora mecánica |
|---|---|---|
| nen_chain | slow+weakness a 1 | **Raíz** (inmoviliza del todo) en vez de solo slow |
| dowsing_chain | detecta seres (glow) | Que apunte a la **estructura/mena más cercana** (utilidad real de búsqueda) |
| judgment_chain | weakness+glow+slow | **Condición**: si el objetivo usa Nen/ataca, recibe daño extra (cadena del juicio) |
| deme_chan | aspira ítems | OK; **mayor radio** y atrae también XP |
| nen_shield | Resist II | Redundante con barrier → hacerlo **bloqueo direccional que refleja** de frente |
| gallery_fake | copia bloque que miras ⚠️ | Que la copia sea **temporal** (se desvanece) o cueste material — evitar dupe |
| copy_object | duplica ítem en mano ⚠️ | **Copia "falsa"** que desaparece a los X s, o prohibir ítems valiosos — evitar dupe |
| nen_barrier | Resist + fire res | OK; **burbuja** que también frena proyectiles |
| fake_double | ciega cercanos | **Señuelo real** (entidad) que atrae aggro unos segundos |
| terpsichora | triple buff | OK (fuerte); quizá coste/cd un poco más alto |
| doctor_blythe | cura equipo | OK; **revive parcial** de aliado a punto de morir (absorción de emergencia) |
| puppeteer_dance | slow+ciega+weakness AoE | **Control real**: forzar a 1 mob a luchar para ti un rato |

## MANIPULATOR
| ID | Mecánica actual | Mejora mecánica |
|---|---|---|
| needle_curse | redirige el target del mob | OK; que el mob luche **a tu favor** un tiempo (aliado temporal) |
| pin_needle | slow + sin salto | **Raíz total** corta (clavado) |
| hypnotic_needle | quita target + slow | Diferenciar: **encanta** (ataca a sus aliados) |
| scale_powder | slow AoE | Cambiar a **levitación**/sueño — firma propia (no otro slow) |
| spiritual_message | detecta mayor Nen | OK utilidad; marcar al objetivo con glow para el equipo |
| spore_cloud | veneno+slow AoE | OK; nube **persistente** que tickea (AreaEffectCloud) |
| deep_purple | AoE daño+slow | Versión **cargable**; el humo persiste y daña |
| smoky_jail | slow IX (cárcel) | **Atrapar de verdad**: muro de humo sólido temporal alrededor |
| smoke_clone | efectos en cercanos | **Clon real** (entidad señuelo) que copia tu aspecto |

## SPECIALIST (dar pago de combate, no solo info)
| ID | Mecánica actual | Mejora mecánica |
|---|---|---|
| nen_vision | activa En | Diferenciar del En base: **ver auras a través de bloques** un rato |
| nen_whisper | mensaje lejano | OK (utilidad/RP) |
| aura_sense | glow a cercanos | Revelar **tipo y nivel de Nen** de los marcados, no solo glow |
| nen_copy | relanza tu última técnica | OK; opción de **copiar la del objetivo** al que miras (si la conoces) |
| aura_reading | lee stats del objetivo | Tras leer, el objetivo recibe **+daño tuyo** un rato (analizado) |
| nen_insight | percepción amplia | Definir: **marca puntos débiles** del objetivo → +crítico contra él |

---

## Orden de ataque sugerido (mecánico)
1. **Arreglar exploits** (copy_object / gallery_fake) — prioridad de balance.
2. **Quitar redundancias de slow** dando firma propia a 4–5 de control.
3. **Proyectiles del Emisor** (entidad reutilizable) — mejora skill + PvP.
4. **Pago de combate del Especialista**.
5. **Profundidad del Transmutador por elemento**.
6. Retoques finos (juggle, raíces, DoT, detonación retardada…).

> Después, con `HATSU_DESIGN.md`, se les añade la capa de **animaciones/partículas/sonido**.
