package com.myhunterxh.island;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryChoices;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.palace.PalaceStory;
import com.myhunterxh.nen.system.AuraEye;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Las escenas del arco 3 que pasan en la isla: la entrada y lo que dice Meruem al caer. Ahí empieza el arco 4. */
public final class IslandStory {

    private static final String VOICE = "§a[Voz de la isla] §f";

    private IslandStory() {}

    /** Al llegar. La primera vez habla la isla; después, nada. */
    static void arrive(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.getIslandAnswer().isEmpty()) return;
        if (cap.innate().isReborn()) {
            cap.setIslandAnswer("recuerda");
            NenCapabilityProvider.sync(p);
            StoryDialogue.play(p, List.of(
                    VOICE + "Le damos la bienvenida a Greed Island. Es usted el jugador número...",
                    VOICE + "No. A ti ya te he contado.",
                    "§8[Objetivo] §fLa isla te recuerda: sus enemigos y sus jefes son un poco más duros cada vez que renaces."), IslandStory::firstSteps);
            return;
        }
        boolean eye = AuraEye.carries(p);
        // Se guarda antes de hablar: si se desconecta a media escena, no se repite.
        cap.setIslandAnswer(eye ? "?" : "nada");
        NenCapabilityProvider.sync(p);
        String welcome = VOICE + "Le damos la bienvenida a Greed Island. Aquí todo se gana, todo se pierde y todo cabe en un libro.";
        if (!eye) {
            StoryDialogue.play(p, List.of(welcome, VOICE + "Que disfrute de su estancia."), IslandStory::firstSteps);
            return;
        }
        StoryDialogue.play(p, List.of(welcome), IslandStory::askToDeclare);
    }

    private static void askToDeclare(ServerPlayer p) {
        StoryChoices.ask(p, "porpora_vidente", "Voz de la isla",
                "Aviso al jugador: el objeto que lleva encima no figura en el catálogo. ¿Desea declararlo?",
                List.of(new StoryChoices.Option("declarado", "Declararlo", "Es un talismán. Se llama Ojo de Aura."),
                        new StoryChoices.Option("oculto", "No llevo nada", "Mentir a una isla.")),
                IslandStory::answered, () -> answered(p, "silencio"));
    }

    private static void answered(ServerPlayer p, String answer) {
        NenCapabilityProvider.get(p).setIslandAnswer(answer);
        StoryDialogue.play(p, List.of(VOICE + "...Entendido. Que disfrute de su estancia."), IslandStory::firstSteps);
    }

    private static void firstSteps(ServerPlayer p) {
        StoryDialogue.play(p, List.of(
                "§8[Objetivo] §fUsa la llave para ver el §bmapa de la isla§f. Entrena, gana Jenny y vence a los siete jefes."));
    }

    /** Meruem, la primera vez que cae. */
    public static void afterMeruem(ServerPlayer p) {
        if (NenCapabilityProvider.get(p).innate().isReborn()) {
            StoryDialogue.play(p, List.of(
                    "§2[Meruem] §fA ti ya te he visto caer. No me acuerdo de cuándo.",
                    "§2[Meruem] §fHueles a él. Y aun así has vuelto a subir hasta aquí. Eso él no lo hizo nunca."), PalaceStory::pulse);
            return;
        }
        StoryDialogue.play(p, List.of(
                "§8§o(Meruem cae. No suelta una carta: se sienta.)",
                "§2[Meruem] §fHe perdido. Extraño... y aun así no eres tú quien me da miedo.",
                "§2[Meruem] §fLo que llevas ahí tiene dueño. Yo lo sentí nacer. Por eso me escondí en un juego.",
                "§2[Meruem] §fVe. A mí ya no me hace falta seguir escondido."), PalaceStory::pulse);
    }
}
