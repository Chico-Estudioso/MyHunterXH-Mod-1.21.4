# Diseño del Gacha de Nen

Fuente de los **Maus extra** por tipo (1ª tanda). Decisiones confirmadas con el usuario.

![La máquina de Gacha y un premio](img/gacha.jpg)

*Fotos del juego, sacadas por la CI.*

## Decisiones

- **Moneda**: **Ficha de Gacha** (ítem nuevo, `gacha_token`). La sueltan **mentores/jefes** al derrotarlos.
- **Acceso**: **ítem** *Ficha de Gacha* → **clic derecho abre la GUI** (`GachaScreen`). (Un bloque
  "Máquina de Gacha" es una mejora posterior; no hacía falta para la v1.)
- **Botín**: **solo Maus extra de tu tipo**, por **rareza** (común 6 · rara 3 · épica 1 de peso). Otros
  premios (Jenny/materiales/cosméticos) quedan **para más adelante**.

## Cómo funciona (v1)

1. Consigues **Fichas de Gacha** (mentores sueltan 1 al morir; también en la pestaña creativa para pruebas).
2. Clic derecho a la Ficha → abre el **Gacha de Nen** (`GachaScreen`): ves tus fichas y un botón **TIRAR**.
3. Tirar (`GachaRollPacket`) gasta **1 ficha**; el servidor (`Gacha.roll`) elige un Mau extra de tu tipo
   **aún no desbloqueado**, ponderado por rareza, lo **desbloquea** y devuelve el resultado
   (`GachaResultPacket`), que se **revela** en la GUI.
4. Si ya tienes **todos** los extra de tu tipo, avisa y **no gasta** ficha.

## Piezas (código)

- `gacha/Gacha.java` — coste, contar/consumir fichas, `roll(cap)` (ponderado por rareza).
- `items/GachaTokenItem.java` — la Ficha; clic derecho → `OpenGachaPacket`.
- `network/OpenGachaPacket` (S→C, abre GUI) · `GachaRollPacket` (C→S, tira) · `GachaResultPacket` (S→C, revela).
- `client/screen/GachaScreen.java` — GUI (orbe del tipo + fichas + botón + reveal).
- `common/registry/ModItems` — `GACHA_TOKEN` (+ pestaña creativa). `events/CombatNenEvents` — suelta la ficha.

## Pendiente / mejoras

- **Textura** propia de la Ficha (ahora usa un placeholder de pepita de oro). Ver `TEXTURAS-PENDIENTES.md`.
- Más **fuentes** de fichas (misiones, eventos, jefes de dimensión).
- **Otros premios** en el Gacha (Jenny, materiales, cosméticos) y tiradas múltiples (x10).
- Posible **bloque** "Máquina de Gacha" con animación.
