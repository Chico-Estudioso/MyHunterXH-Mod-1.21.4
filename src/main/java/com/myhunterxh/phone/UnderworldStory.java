package com.myhunterxh.phone;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * <b>Arco del Inframundo — "La Guerra de las Familias"</b> (continuación de la historia, original de
 * este HxH). Tras el hilo de mentores, Netero te encamina al bajo mundo portuario, en guerra: un
 * sindicato Nen sin rostro, <i>La Mano Vacía</i>, está descabezando a las viejas familias para
 * monopolizar un mercado negro de aura. El jugador navega el inframundo eligiendo bando —trabajar
 * para las familias (reputación Mafia) o reportarlas a la Asociación (reputación Asociación)— y el
 * desenlace cambia según qué reputación domine.
 *
 * <p>El arco se guía por el contacto <b>el Corredor</b> (fixer del bajo mundo), con Kurapika como
 * aliado dentro del diálogo. Reutiliza el {@code storyStage} de la capability (valores ≥ 5) para no
 * añadir estado nuevo: el hilo de mentores solo exige {@code >= 4}, así que no se ve afectado.</p>
 */
public final class UnderworldStory {

    private UnderworldStory() {}

    /** Primer stage del arco (lo fija {@link NeteroStory} al encaminarte al bajo mundo). */
    public static final int START_STAGE = 5;
    private static final int STAGE_KURAPIKA = 6;   // Kurapika te contacta: revela a La Mano Vacía
    private static final int STAGE_INFILTRATE = 7; // te infiltras en el mercado negro
    private static final int STAGE_CLIMAX = 8;     // listo para el golpe final
    private static final int STAGE_RESOLVED = 9;   // arco cerrado (epílogo según bando)

    /** Reputación Mafia de partida (por defecto en la capability); "> base" = ya tocaste el bajo mundo. */
    private static final int MAFIA_BASELINE = -50;

    public static void call(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        int stage = cap.getStoryStage();
        if (stage < START_STAGE) {
            say(sp, "Aún no es tu momento, novato. Cuando la Asociación te mande al bajo mundo, hablamos.");
            return;
        }

        switch (stage) {
            case START_STAGE -> stageStart(sp, cap);
            case STAGE_KURAPIKA -> stageKurapika(sp, cap);
            case STAGE_INFILTRATE -> stageInfiltrate(sp, cap);
            case STAGE_CLIMAX -> stageClimax(sp, cap);
            default -> epilogue(sp, cap); // STAGE_RESOLVED en adelante
        }
    }

    // ── Stage 5: el aviso ────────────────────────────────────────────────────
    private static void stageStart(ServerPlayer sp, INenCapability cap) {
        say(sp, "Así que Netero te envía. El puerto bajo es un polvorín: las viejas familias caen una a una.");
        say(sp, "Dicen que es §fLa Mano Vacía§7 —asesinos de Nen sin rostro— vaciando a las familias de su aura.");
        say(sp, "§7Primero, gánate un nombre aquí abajo. Acepta trabajos de la mafia o repórtalos a la Asociación:");
        say(sp, "§7• Habla con el §fJefe Mafioso§7 en una Guarida para trabajos sucios (reputación Mafia).");
        say(sp, "§7• O cumple §fcontratos de la Asociación§7 y limpia el bajo mundo (reputación Asociación).");
        if (engagedUnderworld(cap)) {
            advance(sp, cap, STAGE_KURAPIKA);
            say(sp, "§7...ya te mueves por aquí. Bien. Alguien quiere verte. Vuelve a llamarme.");
        } else {
            say(sp, "§8[Objetivo] Gana reputación en el bajo mundo (Mafia o Asociación) y vuelve a llamarme.");
        }
    }

    // ── Stage 6: Kurapika ─────────────────────────────────────────────────────
    private static void stageKurapika(ServerPlayer sp, INenCapability cap) {
        say(sp, "El que quería verte es §fKurapika§7. Trabaja de guardaespaldas para la §fFamilia Sorède§7.");
        line(sp, "§e[Kurapika] §fLa Mano Vacía no roba oro: roba §baura§f. Cazan a usuarios de Nen y la extraen.");
        line(sp, "§e[Kurapika] §fVan tras una reliquia —el §bOjo de Aura§f— que multiplicaría su poder. Hay que adelantarse.");
        if (cap.getHunterRank().ordinal() >= HunterRank.STAR_1.ordinal()) {
            advance(sp, cap, STAGE_INFILTRATE);
            say(sp, "§7Tienes rango para esto. La reliquia sale a subasta en el mercado negro. Infíltrate.");
        } else {
            say(sp, "§8[Objetivo] Alcanza rango §fCazador ★1§8 para que te dejen entrar al mercado negro.");
        }
    }

    // ── Stage 7: infiltración ─────────────────────────────────────────────────
    private static void stageInfiltrate(ServerPlayer sp, INenCapability cap) {
        say(sp, "El mercado negro es un nido de escorpiones. Muévete con cabeza y no confíes en nadie.");
        boolean ready = cap.getHunterRank().ordinal() >= HunterRank.STAR_2.ordinal()
                || cap.getReputationMafia() >= 25;
        if (ready) {
            advance(sp, cap, STAGE_CLIMAX);
            say(sp, "§7La Mano Vacía atacará la subasta para llevarse el Ojo de Aura. Estarás allí. Prepárate para el golpe.");
        } else {
            say(sp, "§8[Objetivo] Gánate su confianza: rango §fCazador ★2§8 o §freputación Mafia ≥ 25§8.");
        }
    }

    // ── Stage 8: el golpe final ──────────────────────────────────────────────
    private static void stageClimax(ServerPlayer sp, INenCapability cap) {
        if (cap.getHunterRank().ordinal() < HunterRank.STAR_3.ordinal()) {
            say(sp, "El Sin Rostro que lidera La Mano Vacía es letal. Aún no estás a su altura.");
            say(sp, "§8[Objetivo] Alcanza rango §fCazador ★3§8 antes del enfrentamiento final.");
            return;
        }
        advance(sp, cap, STAGE_RESOLVED);
        resolveEnding(sp, cap);
    }

    /** Desenlace ramificado según qué reputación domine, con recompensa. */
    private static void resolveEnding(ServerPlayer sp, INenCapability cap) {
        boolean mafiaSide = cap.getReputationMafia() > cap.getReputationAssociation();
        if (mafiaSide) {
            say(sp, "Lo hiciste a la manera de las familias: caos, sangre y un trono vacío que ahora es tuyo por derecho.");
            line(sp, "§e[Kurapika] §fNo apruebo tus métodos... pero La Mano Vacía ha caído. El Ojo de Aura está a salvo.");
            say(sp, "§6El bajo mundo te teme y te respeta. La Familia Sorède te debe una.");
        } else {
            say(sp, "Lo hiciste a la manera de la Asociación: limpio, justo, sin caer en su juego. Netero estará orgulloso.");
            line(sp, "§e[Kurapika] §fGracias a ti, el Ojo de Aura no caerá en manos equivocadas. Tienes mi respeto, Cazador.");
            say(sp, "§6Has desmantelado La Mano Vacía y devuelto la paz al puerto bajo.");
        }
        grantReward(sp, cap, mafiaSide);
        say(sp, "§7Con esto dejas de ser un novato. El siguiente paso es §fGreed Island§7: los verdaderos "
                + "monstruos te esperan allí. Consigue una carta de jefe.");
    }

    private static void epilogue(ServerPlayer sp, INenCapability cap) {
        boolean mafiaSide = cap.getReputationMafia() > cap.getReputationAssociation();
        if (mafiaSide) {
            say(sp, "El puerto bajo es tuyo. Si necesitas trabajo sucio, ya sabes dónde encontrarme.");
        } else {
            say(sp, "El puerto respira tranquilo gracias a ti. Sigue tu camino, Cazador.");
        }
        say(sp, "§7Has probado que estás a la altura. El siguiente escalón es §fGreed Island§7: consigue una "
                + "carta de jefe y demuestra tu valía contra los grandes.");
    }

    // ── Utilidades ────────────────────────────────────────────────────────────

    private static boolean engagedUnderworld(INenCapability cap) {
        return cap.getReputationMafia() > MAFIA_BASELINE || cap.getReputationAssociation() > 0;
    }

    private static void grantReward(ServerPlayer sp, INenCapability cap, boolean mafiaSide) {
        int jenny = 5000;
        cap.addJenny(jenny);
        // Recompensa: una Ficha de Gacha (premio del bajo mundo).
        ItemStack token = new ItemStack(ModItems.GACHA_TOKEN.get());
        if (!sp.getInventory().add(token)) sp.drop(token, false);
        NenCapabilityProvider.sync(sp);
        sp.sendSystemMessage(Component.literal("§b[Teléfono] §fRecompensa del arco del Inframundo: §e"
                + jenny + " Jenny §fy una §dFicha de Gacha§f."));
    }

    private static void advance(ServerPlayer sp, INenCapability cap, int stage) {
        if (cap.getStoryStage() >= stage) return;
        cap.setStoryStage(stage);
        NenCapabilityProvider.sync(sp);
    }

    /** Voz del Corredor (fixer del bajo mundo). */
    private static void say(ServerPlayer sp, String s) {
        sp.sendSystemMessage(Component.literal("§8[Corredor] §f" + s));
    }

    /** Voz de otro personaje dentro del diálogo (Kurapika, etc.), ya con su propio prefijo/color. */
    private static void line(ServerPlayer sp, String s) {
        sp.sendSystemMessage(Component.literal(s));
    }
}
