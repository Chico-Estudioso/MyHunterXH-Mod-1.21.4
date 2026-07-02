# Diseño — Aplicaciones de Shu (para después de los mercaderes)

> Notas de diseño (mensaje del usuario) + propuestas mías de Shus. **No implementado**; se retoma
> cuando acabemos mercaderes/items. El framework de Shu ya existe (`ShuUtility` + `ShuAttributes`),
> listo para colgar aplicaciones desbloqueables.

## Selección de Shu
- Igual que la GUI de MAU (al lado de donde eliges el MAU), pero para Shu.
- Como el Shu va por **categoría de ítem** (pico, espada, hacha, …), se hace con un **arbolito**
  por categoría, donde eliges qué Shu quieres para ese tipo de ítem.
- **Cooldown grande para cambiar**: al elegir un Shu para una categoría, hay que esperar
  **3-4 minutos** antes de poder cambiarlo por otro.

## Shus por categoría

### Pico (ideas del usuario)
- **Máximo potencial** (el más fuerte: eficiencia/velocidad de minado alta).
- **Minar 3×3**.
- **+2 niveles de Fortuna extra** en la próxima mena (encima de la Fortuna que ya tenga el pico).
- **Picar hacia abajo / en todas las direcciones** un bloque (excavar vena/túnel).

### Pico (ideas mías, propuestas)
- **Autofundido**: los minerales se funden al picar (sales lingotes directamente).
- **Imán**: los drops van directos al inventario.
- **Veta**: mina la vena entera de un mineral conectado (vein miner).
- **Toque de seda temporal** mientras dura el Shu.

### Espada (ideas mías — tocar el daño **poco** o nada; priorizar utilidad)
- **Barrido extendido**: el sweep llega más lejos (reusa el alcance base del Shu; sin subir daño base).
- **Sangrado leve**: poco daño por segundo tras golpear (poco, como pediste).
- **Robo de aura**: lifesteal pequeño al golpear.
- **Aturdimiento/derribo breve** al impactar.
- **Corte que ignora algo de armadura** (utilidad, no daño bruto).
- **Ryu pasivo leve** mientras la empuñas (flujo de aura tenue).

### Hacha (ideas mías)
- **Rompe-guardia**: anula escudos / debilidad breve.
- **Tala en cadena** (fell tree).
- **Derribo** fuerte.

### Otros (pala/azada/caña) — utilidades menores a definir.

## Maestría → Emblemas → Sellos de Shu permanentes
- Al **dominar todos los Shus de una categoría** (p. ej. todos los del pico) en la **Mesa de
  Alquimia**, obtienes un **emblema** de esa categoría.
- Con los **4 emblemas** (pico, espada, hacha, +1) puedes fabricar **Sellos de Shu**:
  - Un **Sello** aplica una **imbuición permanente** a un ítem: el Shu **no se quita cada 10 s**,
    queda **siempre activo**.
  - Cada uso consume **un poco de aura** (no hay que gastar +10 de aura para activarlo cada vez).
  - **Craft caro**: al tener siempre aura, el ítem es **muy difícil de romper** y lleva el **Shu
    siempre activo**.

## Nota MAU (para hablar después)
- Un Potenciador solo puede tener MAUs de tipo Potenciador, etc. Hay que **diseñar qué MAUs** hacer
  por tipo. El MAU es una técnica **extra**: más vistosa que un golpe normal, pero por debajo de un
  Hatsu; algo **útil y llamativo de tu tipo**.
