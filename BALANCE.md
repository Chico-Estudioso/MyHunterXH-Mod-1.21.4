# Balance del Nen — Referencia

> Documento de referencia para afinar el balance. Valores extraídos del código (`NenConfig`,
> `NenTier`, `NenAttributes`, `NenProgression`, `Bosses`, registro de Hatsus). Actualizar al cambiar.

## 1. Tiers y resistencias (`NenTier`)
| Tier | Nivel Cazador | Ko (puño) | Resist. TEN | Resist. KEN/REN |
|---|---|---|---|---|
| Principiante | 0–4 | ×6 | 30% | 50% |
| Avanzado | 5–14 | ×12 | 55% | 75% |
| Experto | 15–29 | ×20 | 75% | 90% |
| Élite | 30+ | ×40 | 90% | 97% |

## 2. Multiplicadores de daño en combate (`NenConfig` / `CombatNenEvents`)
- Daño saliente según defensa del objetivo: sin Nen **×2.5** · Ten ×1.5 · Ren ×1.0 · solo aura ×1.8.
- **Ten ofensivo ×1.2** (nuevo), **Ryu ×1.3**, **Ren ×1.5** — y cuentan como "golpe de Nen" (aplican el
  multiplicador vs-objetivo + escalado por nivel + escalado por aura).
- Ko: daño = tier (×6/12/20/40), cd 20s. **Coste = fracción del aura MÁXIMA escalada por tier**
  (40/45/50/60% Princ→Élite); requiere tener esa aura para activarlo. Antes era 40% del aura *actual*
  (fijo), que decaía a trivial: ahora es tensión de recurso real y creciente con el poder.
- Ken: −40% daño, 0.3 aura/s. Ryu drena 1.5/s. Ren drena 4/s.

## 3. Aura y progresión (`NenProgression`)
| Dato | Valor |
|---|---|
| Aura máx. base (nv1) | 100 |
| Aura por nivel | +4.3 (≈311 nv50, ≈527 nv100) |
| Nivel desde XP | `floor(√(xp/4))+1` |
| Daño Nen por nivel | +2%/nivel, máx **+200%** (×3) |
| Regen pasiva | 0.5/s · Ren 1.2/s · meditación 6/tick |
| Mult. regen por tramo | nv1-10 ×1 · 11-25 ×1.2 · 26-50 ×1.5 · 51-75 ×1.8 · 76-100 ×2.2 |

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
**Daño final = base × `hatsuDamageMultiplier`(1.75) × escala_nivel(×1–3) × carga(×1–3) × maestría × `auraScale`.**
- `auraScale(maxAura) = min(1.6, 0.8 + 0.4·maxAura/300)` → ≈0.93 a 100 de aura, 1.2 a 300, ~1.5 a nv100.
- Carga: hasta ×3 a full (config `hatsuChargeDamageMult` 2.0). Coste con carga hasta ×3 (`hatsuChargeCostMult` 2.0).

### Hatsus destacables (id · daño base · coste · cd)
| Tier | Técnica | Daño | Coste | Cd |
|---|---|---|---|---|
| Princ. | jajanken_rock | 25 | 60 | 50 |
| Princ. | nen_punch_ranged | 20 | 60 | 45 |
| Avanz. | nen_ball | 30 | 100 | 75 |
| Avanz. | blood_lance (robo vida) | 30 | 140 | 80 |
| Avanz. | frost_nova (AoE) | 28 | 200 | 80 |
| Maestro | big_bang_impact | **30** | **85** | 120 |
| Maestro | rose_bomb | **26** | **90** | 120 |
| Maestro | terpsichora | 50 | 300 | 120 |
| Maestro | gravity_well | 45 | 260 | 120 |

> Big Bang/Rosa: además de daño masivo, hacen **cráter con profundidad** (radio ~8-12) fuera de arenas.

## 6. Bosses de Greed Island (`Bosses`)
Vida = `(100 + rango×80 + nivel×5) × perfil × hpMult`, con `nivel` = el del jugador y `perfil` = el del
personaje (`CombatProfile`: Illumi 1.2, Uvogin 2.7, Meruem 3.0…). **Daño = plano por jefe** (no multiplicador).
Los jefes no tienen Nen activo: no resisten nada y reciben el ×2.5 de «objetivo sin Nen».
| Boss | Rango | hpMult | Daño normal | Daño Pórpora | XP | Jenny |
|---|---|---|---|---|---|---|
| Illumi | Princ. | 0.60 | 5 | 12 | 200 | 300 |
| Hisoka | Avanz. | 0.65 | 6 | 14 | 300 | 450 |
| Razor | Avanz. | 0.70 | 6 | 14 | 400 | 600 |
| Pouf | Avanz. | 0.70 | 6 | 14 | 500 | 750 |
| Uvogin | Maestro | 0.75 | 8 | 18 | 600 | 900 |
| Neferpitou | Maestro | 0.80 | 8 | 18 | 800 | 1200 |
| Meruem | Maestro | 0.85 | 11 | 26 | 1200 | 2000 |

## 7. Examen de Cazador (`NenConfig` / `HunterExam`) — equilibrado ~tier hierro
- Netero: 120 vida / 6 daño. Oleadas: 14→26 vida, 2.5→5.5 daño (4 oleadas). Duelo final: sobrevivir 90s.

## 8. Bestia Nen (`NenConfig`)
- Vida base 16 (+1.2/nivel) · daño base 4 (+0.15/nivel) · invocar 30 aura · mantenimiento 2/s.

## 9. Corazón Carmesí — arco del Inframundo (intermedio Examen→Greed Island)
Sindicato Nen (`ModWorldNpcs`), banda de poder ★1–★3.
| Enemigo | Nen | Rango | Vida | Daño | Vel |
|---|---|---|---|---|---|
| Miembro Púrpura | Enhancer | ★1 | 26 | 5 | 0.28 |
| Verdugo Púrpura | Emitter | ★1 | 24 | 5 | 0.28 |
| Arteria Carmesí | Manipulator | ★2 | 48 | 7 | 0.30 |
| Corazón Escarlata | Specialist | ★3 | 68 | 9 | 0.30 |

> **⚠️ Corrección (2026-12-23).** Aquí ponía que estos enemigos tenían un 55–75 % de resistencia y ×2–4 de vida
> efectiva. **Es falso.** Todos los NPC con Nen salen a **nivel 1**: `finalizeSpawn` pone nivel 10 y
> `recalculate()` lo recalcula acto seguido con 0 de XP. Además solo usan Ten, nunca Ken. Su defensa real es del
> **30 %**. Tampoco es cierto que el Corazón Escarlata pegue menos que Illumi: pega 9 y Illumi 5.
>
> **Efecto:** el arco sale demasiado fácil. A ★3 con Ten, el Corazón Escarlata cae de 1 golpe de Ko y quita 1,6 de
> vida por golpe. Arreglo y cifras nuevas: F1 y F5 en `docs/PLAN-NUEVA-ERA.md`.

## Pendientes de balance (ideas)
- Posible buff visible del desbloqueo (si en juego no "se nota" el salto a tier diamante).
- Afinar vida de Meruem: con su perfil ronda 1160 a nivel 39 (la nota anterior de ~245 no contaba el perfil).
- Revisar coste/daño de Hatsus poco usados.
