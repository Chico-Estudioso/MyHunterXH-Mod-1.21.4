# 🖌️ Plantillas de arte — cómo usarlas

PNGs **vacíos al tamaño exacto** para que dibujes encima sin preocuparte de la resolución.
Esta carpeta **NO se empaqueta en el mod** (está fuera de `src/`); es solo material de trabajo.

## Flujo

1. Abre el PNG que quieras en tu editor:
   - **Items / bloques / iconos** → [Piskel](https://www.piskelapp.com) (web, gratis). `File → Import` el PNG.
   - **Skins de entidad** → [Blockbench](https://www.blockbench.net) (gratis). Importa la textura sobre el modelo de jugador.
   - **GUIs** → [Photopea](https://www.photopea.com) (web, gratis).
2. Dibuja. Lápiz duro, **sin suavizado**, exporta **PNG con transparencia**.
3. Cuando esté lista, **copia el archivo a su ruta final** (tabla de abajo) y avísame —
   yo me encargo del modelo/registro si hace falta.

## Tamaños

| Carpeta | Tamaño | Va a (ruta final en el mod) |
|---|---|---|
| `item/` | 32×32 | `src/main/resources/assets/myhunterxh/textures/item/<nombre>.png` |
| `block/` | 32×32 | `.../textures/block/<nombre>.png` |
| `entity/` | 64×64 | `.../textures/entity/<nombre>.png` |
| `icon/` | 32×32 | `.../textures/gui/icon/<nombre>.png` *(carpeta nueva)* |
| `gui/` | 256×256 | `.../textures/gui/<nombre>.png` *(carpeta nueva)* |

## Notas por carpeta

- **`item/`** — 19 plantillas (prioridad: `hunter_phone`, `jenny`, `silva_card`, `nen_imbued_token`).
- **`block/`** — `mission_board`.
- **`entity/`** —
  - `_blank_skin_64.png`: lienzo vacío 64×64.
  - `_reference_gon.png`: una skin **ya pintada**, para ver dónde cae cada parte del cuerpo (UV).
  - `silva.png`, `morel.png`, etc.: las skins flojas actuales, **píntalas encima** para mejorarlas.
  - 👉 Lo más fácil: en Blockbench, "modelo de jugador" y pintas sobre el muñeco 3D.
- **`gui/`** — `_blank_gui_256.png` + paneles concretos. Aquí el dibujo a mano → IA funciona bien.
- **`icon/`** — los 6 tipos de Nen (32×32).

## Recordatorio: 3 ajustes para que no quede borroso

1. Lienzo al tamaño exacto (no grande "y luego reduzco").
2. Sin anti-aliasing (lápiz de 1 px).
3. Exportar PNG **con canal alfa** (transparencia), no fondo blanco.

## Lo que se genera con código

- **`fusion_icons/`** — iconos de la forma híbrida.
- **`sounds/`** — los sonidos del mod. `python3 art_templates/sounds/generar.py` los escribe en su sitio; `--lista` dice cuánto dura y cuánto suena cada uno.
- **`player_animations/`** — los gestos y posturas del jugador, en primera y en tercera persona. Se abren con Blockbench.
- **`hud/`** — los corazones que se tiñen según la vida.
