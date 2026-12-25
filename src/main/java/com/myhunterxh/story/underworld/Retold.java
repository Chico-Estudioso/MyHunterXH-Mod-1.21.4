package com.myhunterxh.story.underworld;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;

import com.myhunterxh.nen.capability.NenCapabilityProvider;

import static com.myhunterxh.story.underworld.Voices.*;

/**
 * El arco 2 contado otra vez. La historia se repite en cada renacer, pero no se dice igual: en la segunda vuelta hay quien
 * duda si te conoce, y en la tercera lo que buscan todos es una semilla. Lo que aquí no aparece se cuenta como siempre.
 */
final class Retold {

    private Retold() {}

    /** Las líneas de esa escena en la vuelta de este jugador, o {@code first} si no cambia nada. */
    static List<String> of(ServerPlayer p, String scene, List<String> first) {
        List<String> other = switch (Lap.of(NenCapabilityProvider.get(p))) {
            case FIRST -> null;
            case AGAIN -> again(scene);
            case SEED -> seed(scene);
        };
        return other == null ? first : other;
    }

    /** Lo mismo, para un texto suelto. */
    static String text(ServerPlayer p, String scene, String first) { return of(p, scene, List.of(first)).getFirst(); }

    /** Segunda vuelta: el mismo encargo, y una sensación rara. */
    private static List<String> again(String scene) {
        return switch (scene) {
            case "encargo" -> List.of(
                    corredor("Así que te manda Netero. ¿Hemos hablado antes? No... Me acordaría."),
                    corredor("El puerto bajo es un polvorín. Es el §cCorazón Carmesí§f: el núcleo viste de rojo; su gente, de púrpura. No roban oro: roban §baura§f."),
                    corredor("Hazte un nombre con el §fJefe Mafioso§f de una guarida o con los contratos de la Asociación. Ya sabes cómo va. No sé por qué he dicho eso."));
            case "cuerpo" -> List.of(
                    scene("Un hombre contra la pared, vivo, con la mirada perdida."),
                    corredor("Ese es Dante. No le queda aura ni para tener frío."),
                    scene("Dante te mira. Durante un segundo parece que te reconoce."),
                    forzado("Me dijeron... que no dolería... Tú también estabas, ¿no?..."));
            case "kurapika" -> List.of("Trabajo para la Familia Sorède. Custodiaban lo que el Corazón Carmesí está buscando. "
                    + "¿Nos conocemos? Me miras como si ya supieras lo que voy a decir.");
            case "caravana" -> List.of(
                    sorede("Tres cajas y un carretero que no sabe callarse. Que lleguen los cuatro."),
                    "§6[Carretero] §fMe dijeron que sería un paseo. Oye, ¿tú no me has salvado ya una vez? Da igual, serán los nervios.");
            case "vena" -> List.of(
                    vena("Así que tú eres quien rompe nuestras cosas."),
                    vena("Qué raro. Esa guardia ya la he visto. Y no me gustó cómo acababa."));
            case "taller" -> List.of(
                    scene("Máquinas que respiran. En cada una, un frasco lleno de algo que brilla."),
                    sangrador("No toques nada. Cada frasco es una persona, y... ¿Por qué llevo un mes soñando con tu cara?"),
                    corredor("Mientras esas máquinas funcionen, lo que le quites se lo devuelven. ¡Rómpelas!"));
            case "corazon" -> List.of(
                    corazon("¿Sabes por qué rojo? Porque es el único color que todos lleváis dentro."),
                    corazon("El tuyo ya lo he visto. No sé cuándo. Enséñamelo otra vez."));
            case "corazon_fin" -> List.of(
                    corazon("Otra vez tú..."),
                    scene("No parece saber por qué lo ha dicho."),
                    corazon("Se vuelve a dejar llevar..."));
            default -> null;
        };
    }

    /** Tercera vuelta: la semilla. */
    private static List<String> seed(String scene) {
        return switch (scene) {
            case "encargo" -> List.of(
                    corredor("Te manda Netero, claro. ¿Te debo un favor? Juraría que te debo un favor."),
                    corredor("El §cCorazón Carmesí§f se está comiendo a las familias. Esta vez no es por el aura. Buscan una §asemilla§f."),
                    corredor("Una. En todo el mundo. Y se están matando por ella. Hazte un nombre con el §fJefe Mafioso§f o con la Asociación y preguntaré dónde está."));
            case "puerto_fin" -> List.of(
                    corredor("Ya hay quien baja la voz cuando pasas. Bien. Has tardado menos que la otra vez. ¿Qué otra vez?"),
                    corredor("Llámame. Han encontrado a alguien en una guarida. No está muerto, pero no sé cómo llamarlo."));
            case "cuerpo_viaje" -> List.of("En una guarida hay alguien que no puede respirar. Aquí, al aire libre. Ve y míralo tú, porque yo no quiero.");
            case "cuerpo" -> List.of(
                    scene("Un hombre contra la pared, vivo, con la boca abierta. Intenta coger aire y no encuentra."),
                    corredor("Ese es Dante. No le falta aura. Le falta §oaire§f. Tiene los pulmones secos como una hoja vieja."),
                    corredor("Llevaba un frasco vacío. En la etiqueta solo ponía «fuera»."),
                    scene("Algo se mueve al fondo. Alguien tiembla, envuelto en un aura que se le escapa por todas partes."),
                    forzado("Huélelo... Solo un poco... Dijeron que después ya no haría falta respirar..."));
            case "cuerpo_fin" -> List.of(
                    corredor("Están probando con gente. Les dan a respirar aire de fuera y apuntan cuánto aguantan."),
                    corredor("¿Fuera de dónde? Buena pregunta. Conozco a quien lo sabe. Llámame."));
            case "kurapika" -> List.of("La Familia Sorède guardaba una semilla. Pregunta lo que quieras, aunque hablas como si ya supieras lo que voy a decir. ¿Nos conocemos?");
            case "sorede_fin" -> List.of(
                    kurapika("Los Sorède sacan esta semana lo que les queda. La semilla va en una de las cajas, y la caravana va sin escolta."),
                    kurapika("Te doy su número. Diles que vas de mi parte... y que me debes una. O dos. No sé por qué he dicho dos."));
            case "caravana" -> List.of(
                    sorede("Tres cajas y un carretero que no sabe callarse. Que lleguen los cuatro. Sobre todo la pequeña."),
                    "§6[Carretero] §fLa caja pequeña lleva todo el camino tirando hacia el mar. ¿Las cajas hacen eso?");
            case "caravana_fin" -> List.of(
                    "§6[Carretero] §fLa caja pequeña está abierta. Eh. ¡Está abierta!",
                    sorede("Ha sido durante la última oleada. Ni la vimos. Los Sorède no olvidan lo que ha hecho, pero la semilla ya no está."),
                    corredor("Solo hay alguien tan rápido. Es del núcleo y quiere conocerte. Llámame."));
            case "vena" -> List.of(
                    vena("¿Buscas esto? Pesa menos que una moneda y no se está quieta."),
                    vena("Dicen que donde crece se puede respirar. Yo no lo necesito: nunca me paro a hacerlo. Cuenta conmigo."));
            case "vena_fin" -> List.of(
                    vena("Ya no... la tengo... Hace un minuto que la he entregado... Qué raro se ve todo... más despacio..."),
                    corredor("La tienen en el taller. Quédate con algo de La Vena: te lo has ganado."));
            case "taller_viaje" -> List.of("Tienen la semilla en un taller, en un refugio de la mafia. La están regando con aura de otros. Llévate algo que rompa cosas.");
            case "taller" -> List.of(
                    scene("Máquinas que respiran. Todos los tubos van a parar a una maceta."),
                    sangrador("Diez personas de aura le he dado. ¡Diez! Y no abre."),
                    corredor("Claro que no. Se la ha quitado a otros. ¡Rompe esas máquinas! Mientras funcionen, lo que le quites se lo devuelven."));
            case "taller_fin" -> List.of(
                    sangrador("No quería crecer... Solo bebe... de quien se la da..."),
                    corredor("La maceta está vacía. En el papel pone un número de lote: la han mandado a subasta. No crece, así que la venden."),
                    corredor("Entre los papeles hay también una fórmula para la Mesa de Alquimia. Con viales, no con personas. Llámame cuando estés presentable."));
            case "subasta_viaje" -> List.of("Esta noche se subasta una semilla que no crece. La casa acepta Jenny, joyas y silencio.");
            case "subasta" -> List.of(
                    subastador("Pieza final de la noche. Una semilla. No crece, no arde y no aceptamos devoluciones."),
                    corredor("Ahí está. Y la sala entera mira al mismo sitio menos tres. Tú decides."));
            case "subasta_pregunta" -> List.of("Se abre la puja por la semilla. ¿Alguien da la primera cifra?");
            case "subasta_apagon" -> List.of(arteria("Que nadie se mueva. El corazón quiere echar raíces."));
            case "subasta_fin" -> List.of(
                    arteria("Quédatela... Solo se la estás... guardando..."),
                    subastador("Adjudicada, supongo. La casa no olvida un favor: el mercado negro te venderá lo que pidas."),
                    corredor("La tienes. ¿Late? No me digas que late. No la enseñes y no la plantes todavía."));
            case "nodos" -> List.of(
                    corredor("Cuelga. Cuelga y corre, vienen a por la... ya están ahí."),
                    scene("Seis capas púrpura. En tu mano, la semilla se abre una rendija."));
            case "nodos_pista" -> List.of(
                    kurapika("La semilla. ¿No la notas? Es lo mismo que el Ojo: abre lo que está cerrado."),
                    corredor("Pues que abra. ¡Ya!"),
                    "§8[Objetivo] §fSostén la §asemilla§f y haz clic derecho.");
            case "nodos_fin" -> List.of(
                    kurapika("Respira. Tus nodos se están cerrando: durante un rato no vas a recuperar aura."),
                    scene("Alguien aplaude, despacio. Ya sabes quién es antes de girarte."),
                    corazon("A mí no se me ha abierto nunca. A ti, sí. Qué injusto."),
                    corazon("Me la llevo. Si no quiere crecer en la tierra, crecerá en mí."),
                    corredor("A la casa de subastas otra vez. Le gusta el teatro. Llámame cuando te recuperes."));
            case "corazon_viaje" -> List.of("Te espera en la casa de subastas. Dicen que ha dejado de comer y que bebe mucha agua. Ten cuidado con el suelo.");
            case "corazon" -> List.of(
                    scene("Tiene la camisa abierta. En el pecho, algo verde ha echado raíz."),
                    corazon("¿Sabes por qué rojo? Porque es buena tierra."));
            case "corazon_fase2" -> List.of(
                    scene("Le salen raíces por la espalda. Se hunden en el suelo y buscan."),
                    corazon("Tiene sed... No, no es sed. Es que §oecha de menos§f algo."));
            case "corazon_fin" -> List.of(
                    corazon("No era... para mí..."),
                    scene("La raíz se suelta sola. La semilla cae en tu mano, limpia."),
                    corazon("Quiere volver... a su casa..."));
            case "decision" -> List.of("Ha caído, y la semilla sigue viva. No la vas a soltar, y haces bien. Pero alguien tiene que saber que la llevas. "
                    + "También tenía el Ojo de Aura, así que decide por los dos.");
            case "final_asociacion" -> List.of(
                    "§6[Netero] §fEntonces es verdad. La última vez que vi una, la llevaba alguien que ya no podía hablar.",
                    "§6[Netero] §fPlántala donde quieras vivir. Y riégala tú. Con lo tuyo.");
            case "final_familias" -> List.of(
                    sorede("Cuatro generaciones guardándola y nunca supimos para qué. Plántela. Nosotros no nos atrevimos."),
                    corredor("El puerto bajo es tuyo. Si necesitas algo que no exista, llámame."));
            case "final_propio" -> List.of(
                    kurapika("Entonces no lo pierdas. Ni una cosa ni la otra."),
                    corredor("Yo no he visto ninguna semilla. Y voy a cobrar por no haberla visto."));
            default -> null;
        };
    }
}
