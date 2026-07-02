# Diseño — Creador de Hatsus (Diseñador de Nen)

> La función estrella: el jugador **diseña su propio Hatsu**. Extremadamente personalizable, balanceado por
> un sistema de **puntos con contrapartes** (cada ventaja exige una desventaja, saldo neto **0**),
> con **eficacia según tu tipo de Nen**, **vista previa animada** en la GUI y **exportar/importar** de técnicas.
>
> Este documento es la base a iterar. El sistema Hatsu ya es **id-string + registro con dispatch
> polimórfico**, así que un Hatsu "custom" reutiliza todo el pipeline existente (aprender, equipar en
> 1–8, cooldown, maestría, coste de aura, modos de casteo).

## Decisiones tomadas

- **Balance**: auto-balanceado por **economía de puntos** (ver abajo). No hay Hatsus "gratis": subir algo
  bueno obliga a poner algo malo.
- **Desbloqueo**: **no es una tecla**. Es una **opción desbloqueable** en el **Árbol de Hatsus (tecla H)**,
  disponible tras **vencer los 3 primeros jefes de Greed Island** (`defeatedBosses` ⊇ {illumi, hisoka,
  razor}). Al pulsar la opción se abre su **propia GUI** (de las más grandes del mod).
- **Slots de Hatsu propio**: empiezas con **1**, hasta un **máximo de 3**; desbloquear el 2º y 3º es barato
  (poca progresión).
- **Juramentos/condiciones**: **sí, desde el diseño** — son el corazón del balance (las contrapartes).

## Economía de puntos (contrapartes)

Cada técnica tiene un **presupuesto de balance** que debe quedar en **0** (o negativo) para poder guardarse:

```
Σ(ventajas) − Σ(desventajas) ≤ 0
```

- Cada **ventaja** (subir daño, alcance, radio, autoguiado, cooldown bajo…) **suma** puntos según su nivel.
- Cada **desventaja/contraparte/juramento** (Sniper, autodaño, condición de uso, carga larga…) **resta** puntos.
- La GUI muestra un **medidor de balance**: verde en 0/negativo (guardable), rojo si sobra poder.
- **Eficacia por tipo de Nen**: el **coste en puntos** de cada ventaja depende de tu tipo. Una ventaja afín a
  tu tipo cuesta **menos** puntos (te sale "más barata" → tu tipo hace esa técnica mejor); una ajena cuesta
  más. Así "los valores de eficacia" dependen del tipo (matriz más abajo).

Ejemplo (del usuario): un **Emisor** que pone **daño muy alto** en una técnica **rápida** genera mucha "deuda";
para saldarla puede aceptar la contraparte **Sniper** (queda **inmóvil mientras castea**), que da muchos puntos.

## Efectos (qué hace la técnica) — paleta

Se pueden combinar **uno o varios** efectos. Cada uno mapea a una primitiva ya existente:

| Efecto | Primitiva | Params clave |
|---|---|---|
| Proyectil | `NenProjectile.shoot` | daño, velocidad, perforación, autoguiado, robo de vida, cráter |
| Rayo/Cono | `NenBeam.cone` | daño/tick, alcance, ángulo (canalizado) |
| Zona (AoE) | `NenZone.spawn` (FIRE/FROST/POISON/VOID) | radio, duración, intervalo, daño |
| Impacto | `NenImpact.apply` | potencia (firma por tipo de Nen) |
| Atracción | `NenControl.pull` | radio, fuerza |
| Enraizar | `NenControl.ensnare` | radio, duración |
| Cadena (rayo) | `NenChain.lightning` | daño, saltos, alcance de salto |
| Blink/Dash | `NenDash.blink` | distancia |

## Parámetros personalizables (ventajas)

Cada parámetro tiene un **nivel base gratis** y niveles superiores que **cuestan puntos**:

- **Daño** (por nivel).
- **Alcance / velocidad de proyectil**.
- **Radio de área / duración**.
- **Perforación** (atraviesa N enemigos).
- **Autoguiado** (homing).
- **Robo de vida** (lifesteal).
- **Cadena** (salta a +N enemigos).
- **Ignora armadura** (%).
- **Cooldown bajo** (baja el enfriamiento).
- **Coste de aura bajo**.
- **Casteo instantáneo** (vs cargado/canalizado; instantáneo cuesta puntos).
- **Efecto elemental extra** (fuego/hielo/veneno/rayo).
- **Cráter/destrucción de bloques**.

## Contrapartes / desventajas / juramentos (dan puntos)

**Desventajas mecánicas** (bajan potencia):
- **Daño bajo**, **alcance corto**, **radio pequeño**, **objetivo único**.
- **Cooldown largo**, **coste de aura alto**, **carga larga obligatoria**.

**Contrapartes de riesgo**:
- **Sniper**: inmóvil mientras castea.
- **Autodaño / retroceso** a ti mismo al lanzar.
- **Sacrificio**: consume vida o aura extra al lanzar.
- **Frágil**: la técnica se cancela si te golpean/mueven durante el cast.

**Juramentos (condiciones HxH — dan muchos puntos)**:
- **Solo con poca vida** (< 30 %).
- **Solo de noche / bajo lluvia / en cierto bioma**.
- **Solo una vez por combate** (o por día).
- **Bloqueo posterior**: no puedes usar otras técnicas durante X s tras lanzarla.
- **Anuncio**: retardo obligatorio (la "declaras") antes de que salga.
- **Especialización**: +poder solo contra cierto tipo de enemigo (estilo Kurapika).

> El catálogo exacto (valores en puntos de cada ventaja/contraparte) se afina en conjunto. Regla: **para cada
> tipo de Nen unas serán mejores (más baratas) que otras**.

## Matriz de eficacia por tipo de Nen (borrador)

Multiplicador de **coste en puntos** por ventaja (barato = afín = tu tipo la hace mejor):

| Ventaja \ Tipo | POT | TRA | EMI | CON | MAN | ESP |
|---|---|---|---|---|---|---|
| Daño melee / robo de vida | **0.7** | 1.0 | 1.3 | 1.2 | 1.1 | 1.0 |
| Proyectil / alcance / autoguiado | 1.3 | 1.0 | **0.7** | 1.2 | 1.1 | 1.0 |
| Efecto elemental | 1.1 | **0.7** | 1.0 | 1.2 | 1.1 | 1.0 |
| Zona persistente / enraizar / duración | 1.2 | 1.1 | 1.1 | **0.7** | 1.0 | 1.0 |
| Control (atracción / confusión) / juramentos | 1.1 | 1.1 | 1.2 | 1.0 | **0.7** | 1.0 |
| Comodín (todo un poco) | 1.0 | 1.0 | 1.0 | 1.0 | 1.0 | **0.85** |

(POT=Potenciador, TRA=Transmutador, EMI=Emisor, CON=Conjurador, MAN=Manipulador, ESP=Especialista.)

## Vista previa animada

La GUI muestra en **bucle** lo que hará la técnica (animación + resumen de efectos/valores) mientras la editas.
- **v1**: previsualización esquemática (partículas + texto de efectos/valores actualizados en vivo).
- **v2**: previsualización 3D del efecto real en una ventana de la GUI.

## Exportar / importar

Cada técnica se serializa a un **texto compartible** (NBT → Base64) que incluye todos los parámetros elegidos
(efectos, valores, contrapartes, tipo, nombre, color/acento de partículas). Importar pega el texto y crea la
técnica. Así la gente comparte sus builds.
- Lo que viaja: definición completa + acento de partículas/color.
- **Fuera de alcance por ahora**: modelos/animaciones 3D totalmente personalizados (requerirían paquetes de
  recursos). El "look" se basa en las paletas de partículas del mod coloreadas por tipo + acento elegido.

## Almacenamiento (capability)

Nuevo estado por jugador, al estilo de `unlockedUmbrellas`/`learnedUpgrades`:
- `customHatsus`: mapa `id (custom:<slot>) → CustomHatsuData` (efectos + params + contrapartes + tipo + nombre
  + acento), serializado a NBT, incluido en `copyFrom` y en `SyncNenDataPacket`.
- `customHatsuSlots`: nº de slots desbloqueados (1–3).
- Flag de desbloqueo del Creador (derivado de `defeatedBosses`).
- El **id** de cada custom (`custom:0/1/2`) se guarda en `learnedHatsu` y en la loadout como cualquier Hatsu,
  así equipar/cooldown/maestría/casteo funcionan sin tocar nada más.

## Casteo (reutiliza el pipeline)

- `CustomHatsuTechnique extends HatsuTechnique`: se construye desde `CustomHatsuData`; sus
  `execute`/`executeCharged`/hooks de canalización despachan a las primitivas según los efectos elegidos, con el
  daño pasando por `scaled()` (mantiene maestría/aura scaling).
- Las técnicas custom se **registran en `HatsuRegistry`** con id namespaced (`custom:<player>:<slot>`) en
  **servidor y cliente** (el cliente necesita `castMode()` para elegir el paquete correcto). Se reconstruyen al
  cargar y al sincronizar.

## Plan por fases

- **Fase 0 (este doc)** — diseño + catálogo + matriz, a iterar con el usuario.
- **Fase 1 — núcleo (sin GUI)**: `CustomEffect` enum, `CustomHatsuData` record + serialización, `CustomHatsuTechnique`,
  persistencia en capability + sync + registro en ambos lados, export/import string. Prueba con 1 técnica de ejemplo.
- **Fase 2 — economía de puntos**: cálculo de coste por ventaja/contraparte + matriz de tipo + validación "saldo ≤ 0".
- **Fase 3 — GUI del Creador**: edición de efectos/params, medidor de balance, guardar/exportar/importar; enlace desde
  el Árbol de Hatsus con el gate de los 3 jefes de GI.
- **Fase 4 — vista previa animada** + slots 2/3 + pulido de juramentos avanzados.

## Pendiente de acordar (para iterar juntos)

1. **Catálogo de ventajas y sus valores en puntos** (uno a uno).
2. **Catálogo de contrapartes/juramentos y sus valores** (uno a uno).
3. **Matriz de eficacia por tipo** (afinar multiplicadores).
4. Qué exactos son "los 3 primeros jefes de Greed Island" para el gate (borrador: illumi, hisoka, razor).
