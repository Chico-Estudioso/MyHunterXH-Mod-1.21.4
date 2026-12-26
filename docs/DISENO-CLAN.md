# Tu clan

Bloque 12 del [plan](PLAN-NUEVA-ERA.md). Adapta a Hunter × Hunter la aldea de Cari&Company, del repositorio Caricraft del autor.

## La idea

Un sitio tuyo, con gente que se queda. **Vive en el mundo, no en ti**: al renacer, cuando todo el mundo te ha olvidado, sigue donde lo dejaste, con tu nombre en la
puerta. Desde #319 se funda en la primera vida y hace falta para la segunda estrella: el porqué, en [`DISENO-RITMO.md`](DISENO-RITMO.md).

| Qué | Cómo |
|---|---|
| Cuándo | Con **★1** |
| Cuánto | **4.000 Jenny**: unos tres encargos de ★1 |
| Dónde | Se planta el **Estandarte del Clan** en el mundo normal. Lo que hay a 48 bloques es vuestro |
| Quién lo cuenta | Netero, al llegar a ★1. Te da el estandarte; si lo pierdes, se fabrica |
| Con qué se empieza | 6.000 Jenny en la caja y dos personas que ya te seguían: una construye y la otra aprende rápido |
| Mudarse | Desde la Sede. Te llevas el estandarte, la gente, la caja y el Arca; lo construido se queda |

![Recién fundado, el pueblo crecido, la guía, la gente, los encargos y el dojo](img/clan.jpg)

*Fotos del juego, sacadas por la CI.*

## La guía: qué hacer ahora

La pestaña **Sede** enseña siempre **un solo consejo** y un botón que lo hace. Si no sabes por dónde seguir, púlsalo.

```mermaid
flowchart LR
    A[¿Falta dinero,<br/>comida o un puesto?] -- no --> B[¿Alguien quiere<br/>quedarse?]
    B -- no --> C[¿Toca clase<br/>o examen?]
    C -- no --> D[¿Un encargo<br/>a medida?]
    D -- no --> E[La siguiente obra:<br/>levantarla o qué falta]
```

Se queda con lo primero que toque, y cada cosa va con su porqué. La CI juega sesenta días con alguien que **solo pulsa ese botón**: si el pueblo se
atasca, la prueba falla.

## La gente

### Cómo se recluta

1. **Vienen a verte.** Llegan hasta tres personas, se las ve junto a la **hoguera** del pueblo y salen en la pestaña Gente. También puedes invitar a alguien
   del mundo: clic derecho en un aldeano cazador, periodista o estudiante de medicina, y va para allá. Una persona al día.
2. **Cada una dice qué pide**, con una marca verde si ya lo tienes y, si no, **cómo se consigue**. Todo el mundo pide una cama. Algunos, además, una o dos cosas de esta lista:

   | Pide | Se cumple con |
   |---|---|
   | Trabajo | Un puesto libre |
   | Seguridad | Una enfermería, o alguien con una estrella |
   | Dinero | Que haya caja para varios días de jornales |
   | Compañía | Ser ya cuatro |
   | Aventura | Un dojo, o un encargo bien hecho |

3. **Le dices que se quede.** Si lo tienes todo, es gratis. Si falta algo que no sea la cama, puedes convencerle con **2.500 Jenny** por cada cosa.

Lo que **no** puede pasar:

- Que pidan algo que aún no se puede construir. Y siempre hay alguien que **solo pide una cama**.
- Que se vayan por tardar, se enfaden o se gasten los intentos: esperan lo que haga falta.
- Que no te guste nadie y no haya más que hacer: **buscar a otra gente** es gratis una vez al día.

### Mauro, el maestro de bestias

Llega a la hoguera **en cuanto plantas el estandarte**. Para quedarse pide una sola cosa: que le enseñes algo que hayas cazado tú. No ocupa cama, no cobra y no se le puede
despedir. Enseña nueve trucos para cazar, compra las piezas y mejora con el **Pabellón de Caza**. Todo está en [`DISENO-RITMO.md`](DISENO-RITMO.md#mauro-el-maestro-de-bestias-w3).

### Cómo es la gente

Cada miembro tiene su cara, su forma de ser, un tipo de Nen que no sabe que tiene y seis atributos. Las caras las pinta el cliente a partir
de una semilla, así que no hay dos iguales y no hacen falta texturas.

### El trabajo

| Oficio | Dónde | Qué trae al día |
|---|---|---|
| Labriego | Huerto | Comida para todos y lo que sobre |
| Leñador | Aserradero | Madera |
| Minero | Mina | Hierro, oro, carbón y algo de Nen en bruto |
| Herrero | Fragua | Lingotes y piezas a partir de lo que saca la mina |
| Sanador | Enfermería | Los heridos se recuperan en la mitad de tiempo |
| Mercader | Mercado | Vende lo que sobra: Jenny |
| Constructor | Sede | Levanta las obras |

- **Se reparten solos.** Quien entra se pone a lo que más falta. Al abrir un edificio, alguien va. Primero comer y construir; luego el dojo y el dinero.
- **Si eliges tú, manda lo tuyo.** A quien le pones un oficio a mano no se le mueve. Con «Que elija solo» vuelve a repartirse con los demás.
- **Nunca se para del todo.** Con hambre se trabaja a la mitad, y sin cobrar también. En cuanto entran comida o dinero, vuelven a lo suyo sin esperar al día siguiente.
- **Quien no tiene puesto ayuda** en las obras. Si nadie construye, arrima el hombro todo el mundo, más despacio.
- **Su ficha dice qué le pasa** en una frase: qué hace, a cuánto rinde y, si no rinde, por qué.

**El trabajo se ve y se cuenta aparte.** Se les ve ir a su puesto, picar, talar o martillear, y al caer la noche volver a casa. Quien aún no tiene cama la pasa junto a la
hoguera. No tocan tu mundo: lo que producen sale del **tiempo**, estés delante o no. Un día del clan son 20 minutos y solo cuenta mientras estás conectado.

## Las obras

- **Que elijan ellos dónde:** buscan un sitio llano cerca del estandarte y empiezan. Es lo cómodo.
- **Elegir yo dónde:** se coloca con un plano, y se ve el edificio entero en su sitio antes de pagar.
- **El material sale del Arca y de tu mochila.** «Dejar lo que sirva» mete en el Arca de una vez los troncos, la piedra, el hierro, el carbón y la comida que lleves.

Los constructores lo levantan bloque a bloque. Tres niveles cada uno: más camas, más puestos o mejores resultados.

Sede · Casa · Huerto · Aserradero · Mina · Fragua · Mercado · Enfermería · **Dojo** · **Pabellón de Caza** (Mauro) · **Embarcadero** (las expediciones).

**El pueblo se va formando.** Primero, la hoguera. Con cada edificio sale un camino de tierra desde su puerta hasta el estandarte, con un farol cada pocos pasos.

**Son bloques normales:** se pueden decorar. Las explosiones no les hacen nada. Si se rompe el puesto de trabajo, lo reponen solos y gratis en medio minuto; si has puesto
algo en su sitio, la guía te dice cuál es.

## El dojo

```
Tú  ──lección──▶  Instructores  ──cada día──▶  Alumnos  ──examen──▶  Cazadores
```

1. **Tú instruyes a los instructores.** La misma lección que te dan a ti tus mentores, al revés. Según salga, sube su maestría en ese atributo,
   de 0 a 5. Una clase al día con cada uno, y hace falta que **tú** sepas: 15 en el atributo por cada nivel de maestría.
2. **Ellos entrenan a los alumnos**, solos, cada día. Un alumno no pasa de lo que sabe su instructor: maestría 1 llega a 25 en ese atributo,
   maestría 5 a 100.
3. **Tú los presentas al examen.** Tres pruebas, como la tuya: conocimiento, arena e ingenio. Antes de pagar la inscripción se ve qué opciones
   tiene en cada una. Aprobar el primero revela su tipo de Nen. Los siguientes son las estrellas, de ★1 a ★5.
4. Un instructor tuyo con vínculo de **Amistad** puede dar clase: es un instructor con maestría 5 en lo suyo.

## Las misiones

Cinco encargos al día en el tablón. Se manda a uno, dos o tres. Se ve la probabilidad y de dónde sale: atributos que pide, rango, tipos que
se complementan. Tardan entre 10 minutos y dos horas de juego.

| Rango | Qué | Ejemplo |
|---|---|---|
| Sin rango | Recados | Llevar un paquete al puerto bajo |
| ★0 – ★1 | Encargos | Escoltar una caravana, buscar a alguien |
| ★2 – ★3 | Contratos | Limpiar una guarida, cazar una bestia de rango A |
| ★4 | Peligros | Una alfa, un taller del Corazón |
| ★3 – ★5 | **Expediciones al Continente Oscuro** | Uno de los distritos cuyo faro has encendido tú |

Salga bien o mal, vuelven con un informe de lo que pasó. **Nadie muere.** Si sale mal vuelven heridos y pasan días en la enfermería; en el
Continente pueden perderse y tardar el doble.

## Que no rompa la progresión

- Todo lo que da el clan son cosas que ya consigues por tu cuenta, a un ritmo menor que jugando. Un clan de diez, bien llevado, deja al día
  (20 minutos) menos que **un** encargo de ★5.
- Nada de lo que da es fuerza: ni atributos, ni experiencia de Cazador, ni Hatsus.
- Lo que se acumula tiene un tope: el Arca se llena.
- La Fama del clan sube su nivel (1 a 10), y el nivel abre edificios y sitio para más gente.
- Ya existe «clan» como tu origen (Zoldyck, Freecs…). No se toca: en pantalla, uno es *tu linaje* y el otro *tu clan*.
