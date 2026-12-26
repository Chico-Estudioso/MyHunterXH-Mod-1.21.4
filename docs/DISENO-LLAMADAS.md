# Diseño — Las llamadas

La fase 2 del [bloque de razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md#en-qué-orden). Lo pidió el autor: hilar la historia con el Teléfono, de una forma divertida de ver y con los personajes que ya hay.

No cambia ni una frase de la historia: cambia **cómo se cuenta**.

## Antes y ahora

| Antes | Ahora |
|---|---|
| La historia salía por el chat y se perdía entre mensajes | Quien habla aparece en 3D, a la derecha, y el texto se va escribiendo |
| Daba igual que te llamaran o que los tuvieras delante | Si no están contigo, **suena el Teléfono**. Si están delante, hablan sin más |
| Lo que tocaba después era otra línea del chat | Al acabar, el mismo cuadro te lo apunta: *Qué toca ahora* |
| No se podía volver a leer | Todo queda en el Teléfono, pestaña **Mensajes** |

## Cómo se ve

![Una llamada de Netero, el Corredor, el Primero, un cuaderno, lo que toca ahora y la pestaña Mensajes. Fotos del juego](img/llamadas.jpg)

- **No para el juego** y no hay que pulsar nada: sigues andando, minando o peleando.
- **Al llamarte, suena un segundo** y sale quién es. No hace falta descolgar.
- **Quien habla se mueve**: mira, asiente y gesticula mientras se escribe el texto. Cada voz tiene su tono.
- **La tecla Intro** completa la frase y pasa a la siguiente. Se cambia en los controles.
- **Con una pantalla abierta espera**: al cerrarla sigue por donde iba.
- Quien no tiene cara no la enseña: el Corredor es una sombra, la Voz de la isla son ondas y los diarios, un cuaderno.
- Las acotaciones («*Se levanta.*») salen en cursiva y sin nadie al lado.

## Reglas

- **Llama por Teléfono** quien tenga número (Gon, Netero, el Corredor, los Sorède, Kurapika y tus instructores), si ya tienes el Teléfono, hay cobertura y no está a menos de 24 bloques.
- Suena una vez por conversación, no en cada frase.
- El Teléfono guarda las últimas 60 frases. Se conservan al renacer: son tuyas.
- El ritmo lo sigue llevando el servidor. Pasar de frase solo adelanta la siguiente.
- Las frases de los jefes en plena pelea siguen en el chat: ahí el cuadro estorbaría.
- Quien prefiera el chat lo tiene en la configuración: `story_calls`.

## Cómo se prueba

`SpeechTests`: que cada voz de la historia tenga su sitio, que suene cuando toca, que nadie llame estando delante, que se guarde y que pasar de frase no se salte nada. Y fotos de cada caso.
