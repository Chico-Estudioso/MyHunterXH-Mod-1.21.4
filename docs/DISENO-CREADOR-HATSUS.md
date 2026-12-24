# Diseño — Creador de Hatsus (Diseñador de Nen)

> La función estrella: el jugador **diseña su propio Hatsu**. Extremadamente personalizable, balanceado por
> un sistema de **puntos con contrapartes** (cada ventaja exige una desventaja, saldo neto **0**),
> con **eficacia según tu tipo de Nen**, **vista previa animada** en la GUI y **exportar/importar** de técnicas.
>
> Este documento es la base a iterar. El sistema Hatsu ya es **id-string + registro con dispatch
> polimórfico**, así que un Hatsu "custom" reutiliza todo el pipeline existente (aprender, equipar en
> 1–8, cooldown, maestría, coste de aura, modos de casteo).

## Cómo es la pantalla (desde #300)

![El Creador, fotos del cliente](img/creador-hatsus.png)

- **Izquierda, el escenario** (`client/ui/HatsuStage`): tu personaje, con las posturas de carga del juego (`CastPoses`), lanza en
  bucle contra un aspirante. Lo que sale de la mano se dibuja en 2D con los ajustes de la técnica. Debajo, la estela y lo que
  cuesta de verdad: aura, recarga y carga.
- **Derecha, tres pestañas**: Efectos (y cómo se lanza), Ajustes y Contrapartes. Una franja explica lo que hay bajo el ratón.
- **Abajo, la balanza**: lo gastado, lo pagado con contrapartes (marca verde) y el tope de tu nivel.

Dónde vive cada regla:

| Qué | Dónde |
|---|---|
| Ajustes: límites, paso, punto de partida y qué efectos los usan | `HatsuDial` |
| Técnica a medio hacer, y limpieza de cualquier código que llegue al servidor | `HatsuDraft` |
| Lo que cuesta cada ventaja | `AdvantageDim` |
| Contrapartes, lo que dan y a qué técnicas les quitan algo | `Counterpart` |
| Cuentas y validación | `HatsuBalance` |

Un ajuste nuevo es una línea en `HatsuDial` y otra en `AdvantageDim`, más su texto. Pruebas: `gametest/HatsuCreatorTests`.

## Decisiones tomadas

- **Balance**: auto-balanceado por **economía de puntos** (ver abajo). No hay Hatsus "gratis": subir algo
  bueno obliga a poner algo malo.
- **Desbloqueo**: **no es una tecla**. Es una **opción desbloqueable** en el **Árbol de Hatsus (tecla H)**,
  disponible tras **vencer a uno de los 3 primeros jefes de Greed Island** (Illumi, Hisoka o Razor; decidido por el
  autor el 2026-12-24). Hasta entonces el botón sale apagado y dice qué falta. Al pulsarla se abre su **propia GUI**
  (de las más grandes del mod). Quien ya tenía un Hatsu propio de antes conserva el Creador. Reglas en
  `hatsu/custom/HatsuCreatorUnlock`.
- **Slots de Hatsu propio**: **1** al abrirse, 2 a nivel 8 y **3** a nivel 16.
- **Juramentos/condiciones**: **sí, desde el diseño** — son el corazón del balance (las contrapartes).

## Economía de puntos (contrapartes)

Cada técnica tiene un **presupuesto de balance** que debe quedar en **0** (o negativo) para poder guardarse:

```
Σ(ventajas) − Σ(desventajas) ≤ 0
```

- Cada **ventaja** (subir daño, alcance, radio, autoguiado, cooldown bajo…) **suma** puntos según su nivel.
- Cada **desventaja/contraparte/juramento** (Sniper, autodaño, condición de uso, carga larga…) **resta** puntos.
- La GUI muestra un **medidor de balance**: verde en 0/negativo (guardable), rojo si sobra poder.
- **Eficacia por tipo (afinidad del hexágono)**: cada ventaja lleva **uno o dos "tipos de origen"**. Su coste en
  puntos se multiplica por la **distancia en el hexágono** entre tu tipo y ese origen:
  **d0 (tu tipo) ×0.7 · adyacente ×0.9 · dos pasos ×1.15 · opuesto ×1.4**. **Ninguna baja de ×0.7.**
  Las ventajas **"mitad y mitad"** tienen **dos orígenes adyacentes** y usan la **menor** distancia (baratas si estás
  cerca de *cualquiera* de los dos) → muchísima variedad y combinaciones. Las ventajas **neutras** (daño, cooldown,
  coste) no tienen origen: coste plano. El **Especialista** es comodín: trata toda distancia como ≤ 1.
  Hexágono del mod: **ENH — TRA — EMI — ESP — MAN — CON —** (vuelta a ENH).

Ejemplo (del usuario): un **Emisor** que pone **daño muy alto** en una técnica **rápida** genera mucha "deuda";
para saldarla puede aceptar la contraparte **Sniper** (queda **inmóvil mientras castea**), que da muchos puntos.

## Techo de poder por rango de Cazador

Regla de balance clave: **por defecto un Hatsu propio NO debe ser más fuerte que los Hatsus ya existentes**. Son
"normalitos", con sus desventajas, buenos para **situaciones concretas**, y molan por ser **tuyos**. Solo con
**rango de Cazador alto** se pueden diseñar Hatsus muy rotos.

- Hay un **presupuesto máximo de ventajas** y unos **topes de cada parámetro** (daño, alcance, radio…) que **escalan
  con el rango/nivel de Cazador**. A rango bajo, presupuesto y topes modestos → técnicas de tier normal. A rango alto,
  presupuesto y topes altos → técnicas potentes (hasta "rotas").
- Los valores se **anclan a los Hatsus existentes**: el daño/coste de un custom a un presupuesto dado es comparable
  (no superior) al de un Hatsu de mentor de coste parecido.
- El balance por puntos (saldo ≤ 0) sigue vigente **encima** del techo: aunque a rango alto tengas presupuesto para
  mucho, seguirás necesitando contrapartes para saldar las ventajas.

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

## Ventajas (catálogo) — cada una con su(s) tipo(s) de origen

Cada parámetro tiene un **nivel base gratis**; subirlo **cuesta puntos** (× afinidad de tu tipo al origen). Las de
**dos orígenes** son híbridas ("mitad y mitad"). Neutras = sin origen (coste plano).

**Ofensa**
- **Daño +N** — *neutra*.
- **Perforación** (atraviesa N) — *EMI*.
- **Robo de vida** — *ENH*.
- **Ignora armadura %** — *ENH+MAN*.
- **Cadena** (+N saltos) — *EMI+ESP*.
- **Cráter/destrucción** — *ENH+TRA*.
- **Crítico garantizado** — *ENH+TRA*.

**Alcance / movilidad**
- **Alcance largo** — *EMI*.
- **Proyectil rápido** — *EMI*.
- **Autoguiado (homing)** — *EMI+MAN*.
- **Multi-proyectil (abanico)** — *EMI*.
- **Blink/Dash incluido** — *TRA+ESP*.
- **Ataque en carrera** (te impulsa hacia el objetivo) — *ENH+TRA*.

**Área / duración**
- **Radio grande** — *CON+EMI*.
- **Duración larga (zona)** — *CON*.
- **Efecto elemental** (fuego/hielo/veneno/rayo) — *TRA*.
- **Zona que te sigue** — *CON+MAN*.
- **Doble efecto elemental** — *TRA+EMI*.

**Control**
- **Atracción (pull)** — *MAN*.
- **Enraizar (ensnare)** — *MAN+CON*.
- **Confusión / aturdir** — *MAN*.
- **Empuje fuerte (knockback)** — *ENH*.
- **Silencio de Nen** (bloquea el Hatsu del rival un instante) — *MAN+ESP*.

**Utilidad**
- **Cooldown bajo** — *neutra*.
- **Coste de aura bajo** — *neutra*.
- **Casteo instantáneo** (vs cargado) — *neutra (cara)*.
- **Curación propia al lanzar** — *CON+ENH*.
- **Buff propio breve** (fuerza/velocidad) — *ENH+TRA*.
- **Escudo breve al lanzar** — *CON+ENH*.
- **Marca al objetivo** (recibe +daño un rato) — *MAN+EMI*.

## Contrapartes / desventajas / juramentos (dan puntos) — catálogo ampliado

Cuantas más y más variadas, más combinaciones. Se agrupan por "cuánto dan" (aprox.).

**Desventajas mecánicas** (bajan potencia — dan pocos/medios puntos):
- **Daño bajo**, **alcance corto**, **radio pequeño**, **objetivo único**, **proyectil lento**.
- **Sin perforación**, **sin autoguiado**, **efecto más corto** (menos duración).
- **Cooldown largo**, **coste de aura alto**, **carga larga obligatoria**.

**Contrapartes de riesgo / manejo** (dan puntos medios):
- **Sniper**: inmóvil mientras castea.
- **Autodaño**: te haces daño al lanzar.
- **Retroceso**: te empuja hacia atrás al lanzar.
- **Sacrificio de aura** extra / **Sacrificio de vida** al lanzar.
- **Frágil**: se cancela si te golpean/mueven durante el cast.
- **Sobrecalentamiento**: cada uso encadenado cuesta más aura.
- **Imprecisa**: dispersión aleatoria del disparo.
- **Fuego amigo**: también daña a ti/aliados en el área.
- **Ayuno de Nen**: no regeneras aura durante X s tras usarla.
- **Sin arma**: solo funciona a mano vacía.

**Juramentos / condiciones (HxH — dan muchos puntos)**:
- **Solo con poca vida** (< 30 %) / **Solo con vida casi llena** (> 90 %).
- **Solo de noche** / **solo de día** / **solo bajo lluvia o tormenta** / **solo en cierto bioma**.
- **Solo una vez por combate** / **X usos por día**.
- **Bloqueo posterior**: no puedes usar otras técnicas durante X s tras lanzarla.
- **Anuncio**: retardo obligatorio (la "declaras") antes de que salga.
- **Especialización**: +poder solo contra cierto tipo de enemigo, normal/menos contra el resto (estilo Kurapika).
- **Compromiso de aura**: solo rinde a full con Ren/aura activa.

> Los **valores exactos en puntos** de cada ventaja/contraparte se afinan en conjunto (el sistema de afinidad de arriba
> ya reparte "unas mejores que otras" por tipo automáticamente). Estos valores viven en tablas fáciles de tocar, no
> hardcodeadas por técnica.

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
- `customHatsuSlots`: nº de slots desbloqueados (0 con el Creador cerrado, hasta 3).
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
  el Árbol de Hatsus, abierto al vencer a uno de los tres primeros jefes.
- **Fase 4 — vista previa animada** + slots 2/3 + pulido de juramentos avanzados.

## Pendiente de acordar (para iterar juntos)

1. **Catálogo de ventajas y sus valores en puntos** (uno a uno).
2. **Catálogo de contrapartes/juramentos y sus valores** (uno a uno).
3. **Matriz de eficacia por tipo** (afinar multiplicadores).
4. ~~Qué jefes abren el Creador~~ → uno de Illumi, Hisoka o Razor.
