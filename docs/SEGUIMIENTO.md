# Seguimiento — MyHunterXH

**La página para saber en qué punto está todo.** Se actualiza en **cada PR**, sin excepción.

Última actualización: **2026-12-23**

## Ahora mismo

| | |
|---|---|
| **En curso** | Preparar la Nueva Era: guion, plan y diseño de la ficha |
| **⛔ Bloqueo** | **La CI no arranca.** GitHub la rechaza por un pago fallido o por el límite de gasto (Settings → Billing & plans). Sin ella no se puede compilar ni comprobar código |
| **Siguiente** | Bloque 0, arreglos F1–F5 |
| **Esperando al autor** | Decisiones D1–D7 · acceso a Blockbench · probar en juego lo de la tabla T |

## Cómo se lee

| Marca | Significa |
|---|---|
| ⬜ | Sin empezar |
| 🎨 | Diseñado, sin código |
| 🔨 | En marcha |
| 🔀 | En `main` y compila, **sin confirmar en juego** |
| ✅ | Probado en juego por el autor |
| ⛔ | Bloqueado |

Que la CI salga verde solo significa que **compila**. Nada pasa a ✅ sin que el autor lo confirme.

---

## Nueva Era

El detalle de cada código está en [`PLAN-NUEVA-ERA.md`](PLAN-NUEVA-ERA.md).

### Preparación (#293)

| Código | Qué | Estado |
|---|---|---|
| G1 | [Guion de la historia](GUION-HISTORIA.md) | 🎨 Por revisar |
| G2 | [Plan y listado de trabajo](PLAN-NUEVA-ERA.md) | 🎨 Por revisar |
| G3 | [Ficha, atributos y comparación](DISENO-ATRIBUTOS-FICHA.md) + boceto | 🎨 Por revisar |

### Bloque 0 — Arreglos

| Código | Qué | Estado | PR |
|---|---|---|---|
| F1 | Los enemigos con Nen salen a nivel 1 | ⬜ | |
| F2 | El bando mafia es inalcanzable | ⬜ | |
| F3 | Jefes repetidos al llamar al Corredor | ⬜ | |
| F4 | Que la CI valide terreno y datos | ⬜ | |
| F5 | El Corazón Escarlata cae de un golpe | ⬜ | |

### Bloque 1 — Ficha y atributos

| Código | Qué | Estado | PR |
|---|---|---|---|
| A1 | Datos, guardado y sincronización | 🎨 | |
| A2 | Entrenamiento | 🎨 | |
| A3 | Efectos en combate | 🎨 | |
| A4 | Tarjeta nueva | 🎨 | |
| A5 | Comparar con enemigos | 🎨 | |
| A6 | Lectura con Gyo y mini bonificaciones | 🎨 | |

### Bloque 2 — Arco 2 completo

| Código | Qué | Estado | PR |
|---|---|---|---|
| H1 | Motor de capítulos | 🎨 | |
| H2 | Capítulos 2–5 | 🎨 | |
| H3 | Capítulos 6–7 | 🎨 | |
| H4 | Talismán usable | 🎨 | |
| H5 | Capítulos 8–10 | 🎨 | |
| H6 | Decisión final | 🎨 | |

### Bloque 3 — Mundo de Greed Island

| Código | Qué | Estado | PR |
|---|---|---|---|
| M1 | Dimensión nueva | ⬜ | |
| M2 | Terreno y biomas | ⬜ | |
| M3 | Poblaciones | ⬜ | |
| M4 | Entrenamientos por zona | 🎨 | |
| M5 | Enemigos, cartas y apertura de zonas | ⬜ | |
| M6 | Economía | ⬜ | |

### Bloque 4 — Palacio y renacer

| Código | Qué | Estado | PR |
|---|---|---|---|
| P1 | Palacio | 🎨 | |
| P2 | Combate contra el Primero | 🎨 | |
| P3 | Reinicio del personaje | 🎨 | |
| P4 | Creador de habilidad nata | 🎨 | |
| P5 | Primeras habilidades natas | 🎨 | |
| P6 | Prestigio y límite de equipo | 🎨 | |

### En paralelo

| Código | Qué | Estado |
|---|---|---|
| E1 | Modelos del Corazón Carmesí | ⛔ Falta Blockbench |
| E2 | Modelo del Primero | ⛔ Falta Blockbench |
| E3 | 9 bestias de Nen | ⛔ Archivos fuera del repo; 3 con la cabeza suelta |
| E4 | Modelos de los Guardianes | ⛔ Falta Blockbench |
| E5 | Modelos de los 7 jefes | ⛔ Falta Blockbench |
| E6 | Modelos de mentores | ⛔ Falta Blockbench |
| U1 | Estilo común de pantallas | ⬜ |
| U2 | Pantallas de personaje | ⬜ |
| U3 | Pantallas de técnicas | ⬜ |
| U4 | Pantallas de mundo | ⬜ |

---

## T — Hecho y pendiente de probar en juego

Todo esto está en `main` y compila, pero no consta que se haya jugado. Si ya probaste algo, dímelo y lo marco.

| Código | Qué probar | PR | Estado | Qué mirar |
|---|---|---|---|---|
| T1 | ¿Se crea un mundo nuevo y se entra en Pórpora? | #283–#285 | 🔀 | Lo primero: si el terreno tiene un error, puede impedir cargar el mundo |
| T2 | Relieve, árboles y mena de Pórpora | #284 | 🔀 | Montañas, cuevas raras, árboles flotando |
| T3 | Campamentos y minas | #285 | 🔀 | Que salgan sobre el suelo y con enemigos |
| T4 | Santuario de aparición | #286 | 🔀 | Que no quede enterrado ni aparezcas atascado |
| T5 | 9 cartas de bestia y cosméticas | #287 | 🔀 | Uso desde el Libro |
| T6 | Arco 2: de Netero al Corazón Escarlata | #288–#290 | 🔀 | Con F1–F3 abiertos sale demasiado fácil |
| T7 | Ko nuevo: 40–60 % del aura máxima | #291 | 🔀 | ¿Se nota la decisión o molesta? |
| T8 | Gacha con premios variados | #280, #292 | 🔀 | Que la ficha se gaste y llegue el premio |
| T9 | Los Maus: rarezas, extras y Quimera | #276–#282 | 🔀 | Coste y recarga por rareza |
| T10 | Árbol de Hatsus al subir de nivel | #269 | 🔀 | Que se abra |
| T11 | Técnicas en dos toques | #272, #274 | 🔀 | Cuenta atrás de 3 s |
| T12 | Creador de Hatsus con el Examinador en 3D | #275 | 🔀 | Que no salga en negro |

---

## Diario

Lo más nuevo arriba. Una entrada por sesión de trabajo.

### 2026-12-23 — Preparar la Nueva Era (#293)

- **Hecho:** guion de los 4 arcos y el renacer, plan de trabajo con códigos, diseño de la ficha con boceto y este
  seguimiento.
- **Encontrado:** F1 y F2. La dificultad del arco 2 que se documentó en julio **estaba mal**; corregida en
  `BALANCE.md` §9.
- **Cambia la forma de trabajar:** commits a nombre del autor y seguimiento en cada PR.
- **Sin tocar:** no hay código del juego en este cambio.
- **Bloqueo:** la CI de #293 sale en rojo sin llegar a ejecutarse, por la facturación de GitHub. La última que corrió
  bien fue la de `main` el 2026-07-19.

### 2026-07-20 — Bestias de Nen en 3D

- 9 modelos con animación de reposo y ataque, enviados al autor. No se subieron al repo.

### 2026-07-18 a 2026-07-20 — Pórpora, Inframundo, Ko y Gacha

- Pórpora 3–5 (#285–#287), arco del Inframundo (#288–#290), coste de Ko (#291) y premios del Gacha (#292).
