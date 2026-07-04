# Ciencia Quimera — Alquimia de Aura (documento de diseño)

> Documento **vivo** de diseño para la futura "alquimia" del mod, tematizada con las
> Hormigas Quimera. Recoge lo **decidido** y las **preguntas abiertas**. Es la base del
> PR grande; nada de esto está implementado todavía.

## Visión
Un sistema de **alquimia de aura** que sirva de **sumidero** para recompensas y recursos que
hoy se desperdician (Jenny, cartas repetidas, ingredientes, aura sobrante), y cuya **salida
principal** sean las **mejoras/aplicaciones del Shu (周)**. Además abre la puerta a otras
aplicaciones (consumibles, imbuiciones permanentes, etc.).

Bucle de economía:
> **Gacha (aleatorio)** da ingredientes/planos raros → **Ciencia Quimera (determinista)** los
> convierte en mejoras concretas → mejoras el **Shu** y demás → subes de **rango** y desbloqueas
> más recetas.

## Decidido

### Salida principal: mejoras de Shu
- La salida **principal por defecto** son las **aplicaciones de Shu** (p. ej. minar 3×3, alcance
  extendido, romper guardia, etc.), que dejan de venir "gratis" y pasan a **desbloquearse aquí**.
- Secundariamente, otras aplicaciones (consumibles de aura, buffs, imbuiciones permanentes…).
- **Encaje técnico**: el framework de Shu (interfaz `ShuUtility` + `ShuAttributes`) ya queda
  preparado; la alquimia solo tendrá que **escribir** qué aplicaciones tiene desbloqueadas el
  jugador (guardado en su capability) y el Shu las **lee**.

### Nombre y tema
- **Ciencia Quimera** (temática de las Hormigas Quimera del arco). La "alquimia" del mod.

### Desbloqueo (el bloque)
- Es un **bloque** con su propia función; no es un sistema abstracto.
- Se obtiene al llegar al **desbloqueo de Hatsus** (no al desbloquear Nen): es una recompensa de
  esa etapa de progresión (futura).
- **No crafteable de cero**: rareza tipo "solo se puede replicar teniendo ya uno" (análogo a cómo
  se comporta un bloque que solo obtienes por progreso). Se recibe en el hito de Hatsus.

### UI propia
- Pantalla propia, **clara y legible**, que muestre bien lo que tienes/puedes hacer.
- Incluye un **pequeño inventario** interno para ciertos materiales/procesos.

### Viales de aura
- **Distintos tipos** de vial según el **aura** (probablemente por tipo de Nen y/o calidad).
- Ciertas recetas exigen **auras específicas**, así que necesitas conseguir esos viales.
- En **un solo jugador** (sin otras auras alrededor), se obtienen mediante **transfusiones** u
  operaciones equivalentes (ver preguntas abiertas).

### Mercado / subastas (relacionado, no idéntico)
- Zona de **subastas o mercaderes** para **gastar Jenny** e intercambiar. Va de la mano de la
  economía de la Ciencia Quimera, pero es un sistema **hermano** (posible PR aparte).

## Decisiones (ronda 2)

### Desbloqueo del árbol de Hatsus + entrega del bloque
- Al **desbloquear el Nen** (aprobar el examen) **todavía NO** tienes el árbol de Hatsus. La tecla
  **H** abrirá el árbol de Hatsus **solo tras un poco más de progreso** (algo más de experiencia y
  de aura — no mucho): tener Nen ya no basta para tener Hatsus, hay que avanzar un poco más.
- Al alcanzar ese avance, un **mentor/aviso del juego** te comunica tu próxima función:
  *"puedes desbloquear el árbol de Hatsus"* y, junto con ello, **te entrega directamente el bloque
  de la mesa de alquimia**.
- (Cambio de progresión asociado: gatear la apertura del árbol de Hatsus tras el examen.)

### Conseguir más mesas de alquimia (crafteo auto-replicante)
- Recibes **1 mesa** al desbloquear el árbol de Hatsus.
- Para tener más (proceso lento e intencionado): un crafteo que **requiere una mesa de alquimia en
  el centro** y **produce 2 mesas**. Receta (colocación fina por afinar):
  - **Abajo: 3 obsidiana**.
  - **Centro: mesa de alquimia**.
  - **2 viales de cristal + 1 bloque de diamante**.
  - **Resultado: 2 mesas de alquimia** (necesitas una para hacer más → auto-replicante).

### Viales y transfusiones (funciona en single)
- Cada usuario de Nen tiene **1 tipo** + **2 afinidades** (los tipos adyacentes).
- **Autoextracción de tu propia aura**:
  - **Tu tipo**: coste de aura **normal**.
  - **Tus 2 afinidades**: cuesta el **doble** de aura por la misma cantidad de vial (afines pero
    más costosos).
  - **Tipos no adyacentes**: **no** puedes autoextraerlos → necesitas **transfusión**.
- **Transfusión**: al **desafiar a un mentor (desafío CAO)**, ese mentor puede darte un **vial de
  su aura** (su tipo). Los desafíos CAO tienen **cooldown**.
  - Acceso a mentores de tipos lejanos: solo subiendo al **máximo la amistad** con un personaje
    relacionado, que te desbloquea el **contacto** de otro. Ej.: siendo **Potenciador** tienes a
    **Killua** (Transmutador, adyacente); al maximizar amistad con Killua te da el contacto de
    **Gon** o **Illumi**; **Illumi** (Manipulador) → al desafiarlo te da un vial de aura
    Manipuladora.
  - Un **vial rinde ~3 usos** de esa aura (p. ej. combinándolo con **drenar vida de varios mobs**,
    con su propio cooldown); agotado, necesitas otro desafío CAO. Nada de aura infinita.
- **PR hermano** (aparte): las técnicas de tipo **no adyacente** al tuyo rinden **menos**
  (efecto/daño/duración). Encaja con el sistema de afinidades de las transfusiones.

### Mercado (NPCs)
- **Tres mercaderes PNJ**: (1) **mercader ambulante**, (2) **otro mercader** temático, (3)
  **mercado negro**. Cada uno con su catálogo de objetos. Los tres son personajes.
- **Futuro (NO ahora)**: tienda por jugador vía una especie de **GPS** para subastar entre
  jugadores. Se pospone hasta resolver su funcionamiento en single.

### Aplicaciones de Shu (primera tanda) — DIFERIDA
- Se definirá **cuando gran parte de la alquimia esté hecha**. De momento el **Shu se queda como
  está** (básico, ya implementado). Primero alquimia; luego, aplicaciones de Shu.

## Encaje en la hoja de ruta (revisado — al día)

**Ya hecho / en curso desde el plan anterior:**
- ✅ **Shu** (A) — básico implementado; aplicaciones de Shu ampliadas después.
- ✅ **Creador de Hatsus** (era E) — **construido y fusionado** (doc `DISENO-CREADOR-HATSUS.md`).
- ✅ **Sistema de Mau** (parte de C) — registro + **UI de selección** (`MauSelectScreen`) + desbloqueo
  (`MauUnlocks`/`unlockMau`) + Shift+clic derecho. Hay **1 Mau por tipo**. Ver `DISENO-MAU.md`.
- 🟡 **Efectos y entidades 3D** (parte de B) — en progreso (proyectiles, auras, orbe de carga, y primeras
  criaturas cableadas: soldado de humo, bestia). Ver `PLAN-3D-GECKOLIB.md`.

**Pendiente:**
- ⬜ **Gacha** (D) — por construir. **Bloquea** la obtención de los Maus extra (encaja con ingredientes raros).
- ⬜ **Ciencia Quimera** — por construir. Otorga el **Mau base por tipo**; se apoya en la etapa de desbloqueo de Hatsus (bloque).
- ⬜ **Maus adicionales por tipo** — diseñar/registrar (Ciencia Quimera da el base; Gacha, el resto). Ver `DISENO-MAU.md`.
- 🟡 **Cableado de criaturas 3D** — a medias a propósito (modelos diseñados sin cablear). Ver `PLAN-3D-GECKOLIB.md`.

**Orden sugerido de aquí en adelante:** Gacha → Maus extra (diseño + desbloqueos) → Ciencia Quimera → seguir 3D/criaturas.

## Notas de implementación (preliminares)
- **Desbloqueos de Shu**: `Set<String>` de aplicaciones activas en la capability del jugador; el
  Shu (`ShuUtility`/`ShuAttributes`) consulta ese set. Sincronizado cliente/servidor para el HUD.
- **Bloque + BlockEntity + Menu/Screen** para la UI e inventario interno.
- **Viales**: items con componente de datos (tipo de aura + calidad), como ya se hace con la
  imbuición/tinte.
- **Recetas**: sistema propio data-driven (JSON en `data/`), no el crafteo vanilla, para poder
  gatear por rango/puntos y consumir aura.
