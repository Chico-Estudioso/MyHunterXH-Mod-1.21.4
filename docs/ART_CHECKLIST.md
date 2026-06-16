# 🎨 Checklist de arte — MyHunterXH

Lista de todo lo que hay que dibujar, con **ruta exacta**, **tamaño en píxeles** y estado.
Pensado para dibujar a mano como concepto y luego pasar a pixelart final en la medida correcta.

## Convenciones del proyecto

| Categoría | Tamaño estándar | Formato | Carpeta |
|---|---|---|---|
| Items normales | **32×32** | PNG RGBA (con transparencia) | `src/main/resources/assets/myhunterxh/textures/item/` |
| Items "héroe" (carta, libro…) | 128×128 | PNG RGBA | item/ |
| Bloques | **32×32** | PNG RGBA | `.../textures/block/` |
| Entidades (skins) | **64×64** (layout de jugador) | PNG RGBA | `.../textures/entity/` |
| Iconos de tipo de Nen | **32×32** | PNG RGBA | `.../textures/gui/icon/` (nueva) |
| GUI (paneles) | hoja **256×256** | PNG RGBA | `.../textures/gui/` (nueva) |
| Logo / icono del mod | ver sección | PNG RGBA | raíz de recursos |

> **Regla de oro:** lo que va dentro del juego (items, bloques, skins, iconos) → **pixelart directo en la rejilla**.
> El dibujo a mano → IA va perfecto para **logo, fondos de GUI y arte conceptual**, pero NO para texturas en rejilla
> (la IA no respeta los píxeles y queda borroso/desalineado).
>
> ⚠️ **El VFX de técnicas NO necesita dibujos**: es por partículas y reutiliza `textures/particle/nen_aura_*`.

---

## 🔴 1. Arreglos críticos

- [ ] `item/hunter_phone.png` — **32×32** — *no existe*; ahora reutiliza el icono del ordenador.
- [ ] `item/jenny.png` — **32×32** — está a **1024×1024** (enorme, se ve mal en el slot); rehacer pixelart.
- [ ] `item/silva_card.png` — **32×32** — placeholder casi en blanco (107 B), subir de 16×16 a 32×32.
- [ ] `item/nen_imbued_token.png` — **32×32** — placeholder casi en blanco (124 B), subir de 16×16.
- [ ] `block/mission_board.png` — **32×32** — placeholder (107 B); igualar a `reinforced_mission_board`.

## 🟠 2. Items con poco detalle (repintar, 32×32)

- [ ] `item/aura_vial.png`
- [ ] `item/nen_dice.png`
- [ ] `item/nen_pistol.png`
- [ ] `item/conjure_blueprint.png`
- [ ] `item/hunter_profile.png`
- [ ] `item/hunter_license_gold.png`
- [ ] `item/hunter_computer.png`
- [ ] `item/star_fragment.png`
- [ ] `item/chain_jail_link.png`
- [ ] Talismanes (6): `talisman_enhancer` · `talisman_transmuter` · `talisman_emitter` · `talisman_conjurer` · `talisman_manipulator` · `talisman_specialist`

> Ya están razonablemente bien (no urge): `aura_core`, `aura_gem`, `nen_gem`, `raw_nen_crystal`,
> `refined_nen_crystal`, `nen_essence`, `nen_bandages`, `phantom_brooch`, `hunter_card`, `nen_book`, `silver_cup_leaf`.

## 🟠 3. Skins de entidad con poco detalle (repintar, 64×64)

- [ ] `entity/silva.png` (411 B)
- [ ] `entity/morel.png` (655 B)
- [ ] `entity/maton_callejero.png` (692 B)
- [ ] `entity/delincuente_nen.png` (888 B)
- [ ] `entity/jefe_mafioso.png` (943 B)
- [ ] `entity/pairo.png` (1.3 KB) — revisar
- [ ] `entity/leorio.png` (1.3 KB) — revisar

> El resto de skins tienen detalle suficiente. Lista completa de entidades al final.

## 🟢 4. Arte de GUI (no existe ninguno — gran oportunidad)

Hoja recomendada **256×256** por pantalla. Carpeta nueva `textures/gui/`.
Dibujar el panel/fondo; los botones e iconos van encima.

- [ ] `gui/mission_board.png` — Tablón de misiones
- [ ] `gui/hunter_card.png` — Carta de cazador
- [ ] `gui/nen_guide.png` — Guía de Nen
- [ ] `gui/shop.png` — Tienda
- [ ] `gui/bank.png` — Banco (Jenny)
- [ ] `gui/hunter_phone.png` — Teléfono del cazador
- [ ] `gui/hunter_computer.png` — Ordenador del cazador
- [ ] `gui/character_creation.png` — Creación de personaje
- [ ] `gui/hatsu_tree.png` — Árbol de Hatsu
- [ ] `gui/hatsu_loadout.png` — Loadout de Hatsu
- [ ] `gui/exam_quiz.png` — Examen tipo test
- [ ] `gui/achievements.png` — Logros
- [ ] `gui/mafia_mission.png` — Misiones de la mafia
- [ ] `gui/role_select.png` — Selección de rol
- [ ] `gui/training.png` — Entrenamiento
- [ ] `gui/nen_reveal.png` — Revelación de tipo de Nen

## 🟢 5. Iconos de tipo de Nen (no existen, 32×32)

Carpeta nueva `textures/gui/icon/`.

- [ ] `gui/icon/enhancer.png` — Potenciador
- [ ] `gui/icon/transmuter.png` — Transmutador
- [ ] `gui/icon/emitter.png` — Emisor
- [ ] `gui/icon/conjurer.png` — Conjurador
- [ ] `gui/icon/manipulator.png` — Manipulador
- [ ] `gui/icon/specialist.png` — Especialista

## 🟢 6. Iconos de técnica (opcional, 32×32)

Para la rueda/guía Hatsu. Son muchas técnicas; hacerlo por tandas (empezar por las de principiante).
Pídeme la lista exacta de nombres de técnica cuando queráis atacar esto.

## 🟢 7. Branding del mod

- [ ] `logo.png` — banner del mod (sugerido ~**256×128**, transparente). Hand-drawn → IA OK.
- [ ] `pack.png` / icono del mod — **128×128** cuadrado. Hand-drawn → IA OK.

---

## 📐 Plantilla de UV para skins de entidad (64×64)

Las entidades usan el **layout moderno de skin de jugador (64×64)**. No se puede dibujar "libre":
cada parte del cuerpo ocupa una zona fija de la imagen. Lo más práctico:

1. **Usa una skin existente como plantilla** (p. ej. copia `entity/gon.png`) y pinta encima.
2. O usa **Blockbench** (gratis) → "Crear modelo de jugador" → pintas sobre el modelo 3D y exporta el 64×64 perfecto.
3. Concepto a mano del personaje (de frente y de espaldas) → se traslada a las zonas del UV.

Mapa de zonas (cada cara de cubo, en píxeles dentro del 64×64):

```
CABEZA (cubo 8×8×8)            CUERPO (8×12×4)
  arriba   (8,0)  8×8            frente (20,20) 8×12
  abajo    (16,0) 8×8            espalda(32,20) 8×12
  derecha  (0,8)  8×8            ...
  frente   (8,8)  8×8          BRAZO DER. (4×12×4)  zona (44,16)+
  izq.     (16,8) 8×8          BRAZO IZQ. (4×12×4)  zona (36,48)+
  espalda  (24,8) 8×8          PIERNA DER.(4×12×4)  zona (0,16)+
SOMBRERO/2ª capa: (40,0) 8×8    PIERNA IZQ.(4×12×4) zona (16,48)+
```

> Regla práctica: **frente del cuerpo = (20,20)**, **cara frontal de la cabeza = (8,8)**.
> Para no liarte con coordenadas, dibuja sobre una skin existente o en Blockbench.

---

## 📋 Inventario completo (referencia)

**Bloques (13):** todos con textura. Solo `mission_board` necesita repintado.

**Entidades (39):** aldeano_cazador, asesino_sueldo, biscuit, candidate, cazador_elite,
cazador_experimentado, cazador_novel, cazador_renegado, comerciante_ambulante, delincuente_nen,
estudiante_medicina, examiner, ging, gon, guardia_mafia, guardia_real, hisoka, illumi, jefe_mafioso,
killua, kortopi, kurapika, leorio, mafioso_armado, maton_callejero, mercenario_elite, meruem, morel,
neferpitou, nen_beast, netero, pairo, periodista, pouf, razor, shizuku, silva, soldado_peligroso, uvogin.
*(`nen_projectile` no lleva textura: se dibuja con partículas.)*

**Items (29):** los listados arriba. Resto ya correctos.
