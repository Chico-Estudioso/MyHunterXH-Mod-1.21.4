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

## Preguntas abiertas
1. **Obtención del bloque**: ¿se **entrega automáticamente** al desbloquear tu primer Hatsu, lo
   **da un mentor**, o se **compra una vez**? ¿"replicable solo con otro igual" significa una
   receta que consume 1 para dar 2, o simplemente que no hay receta normal?
2. **Viales de aura**:
   - ¿Los tipos son **por tipo de Nen** (6) + niveles de **calidad**, u otra taxonomía?
   - En single, ¿qué es una **"transfusión"**? Opciones: drenar aura de mobs/mentores, convertir
     tu propia aura + catalizador para **cambiar de tipo**, o capturar aura en combate.
3. **Recetas**: ¿formato tipo **cuadrícula** (como crafteo), **por ranuras temáticas** (aura +
   catalizador + base), o **árbol de mejoras** (gastas puntos/materiales en nodos)?
4. **Progresión**: ¿las recetas se gatean por **rango de Cazador**, por **puntos** (de rangos/
   gacha), o por ambos? ¿De dónde salen los "puntos"?
5. **Mercado/subastas**: ¿parte de **este** PR o **separado**? ¿Subasta entre jugadores (servidor)
   o mercaderes PNJ (funciona en single)?
6. **Aplicaciones de Shu concretas** que serán la "primera tanda" de desbloqueos (para dimensionar
   el MVP): minar 3×3, alcance extendido, ¿cuáles más?

## Encaje en la hoja de ruta
- **PR grande**, hermano del **gacha (D)** por compartir economía. Orden sugerido:
  **A (Shu) → B (entidades) → C (GUI MAU) → D (gacha) + Ciencia Quimera → E (creador de Hatsus)**.
- Dependencia real: la Ciencia Quimera se luce cuando exista la **etapa de desbloqueo de Hatsus**
  (para el bloque) y el **gacha** (para los ingredientes raros).

## Notas de implementación (preliminares)
- **Desbloqueos de Shu**: `Set<String>` de aplicaciones activas en la capability del jugador; el
  Shu (`ShuUtility`/`ShuAttributes`) consulta ese set. Sincronizado cliente/servidor para el HUD.
- **Bloque + BlockEntity + Menu/Screen** para la UI e inventario interno.
- **Viales**: items con componente de datos (tipo de aura + calidad), como ya se hace con la
  imbuición/tinte.
- **Recetas**: sistema propio data-driven (JSON en `data/`), no el crafteo vanilla, para poder
  gatear por rango/puntos y consumir aura.
