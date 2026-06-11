package com.myhunterxh.hatsu;

import com.myhunterxh.common.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Maestria de Hatsu: cada tecnica mejora con el uso. El nivel (0..5) se deriva del contador
 * de usos por tecnica que ya guarda la capability ({@code abilityUsage}), asi que no hace
 * falta estado nuevo persistido. A mayor nivel: menos coste de aura, menos cooldown y mas
 * dano. Todo el calculo es puro y centralizado aqui.
 *
 * <p>La maestria se gana viviendo: una muerte real reinicia los usos (ver
 * {@code PlayerNenEvents.onRespawn}), de modo que cada vida hay que volver a forjarla.</p>
 */
public final class HatsuMastery {

    private HatsuMastery() {}

    public static final int MAX_LEVEL = 5;

    /** Usos acumulados necesarios para alcanzar los niveles 1..5 (curva exigente). */
    private static final int[] THRESHOLDS = {100, 300, 700, 1500, 3000};

    /** Nivel de maestria (0..MAX_LEVEL) a partir de los usos totales de una tecnica. */
    public static int level(int uses) {
        int lvl = 0;
        for (int t : THRESHOLDS) {
            if (uses >= t) lvl++;
            else break;
        }
        return lvl;
    }

    /** Usos totales para el siguiente nivel, o -1 si ya esta al maximo. */
    public static int usesForNext(int level) {
        return level >= MAX_LEVEL ? -1 : THRESHOLDS[level];
    }

    /** Multiplicador de coste de aura: hasta -20% a nivel 5. */
    public static float costMult(int level) {
        return 1.0F - 0.04F * level;
    }

    /** Multiplicador de cooldown: hasta -15% a nivel 5. */
    public static float cooldownMult(int level) {
        return 1.0F - 0.03F * level;
    }

    /** Multiplicador de dano: hasta +30% a nivel 5. */
    public static float damageMult(int level) {
        return 1.0F + 0.06F * level;
    }

    /**
     * Si el uso {@code usesBefore + 1} cruza un umbral de nivel, avisa al jugador (action bar)
     * y suena un repique. Se llama tras incrementar el contador de usos.
     */
    public static void notifyIfLeveledUp(ServerPlayer player, HatsuTechnique tech, int usesBefore) {
        int before = level(usesBefore);
        int after = level(usesBefore + 1);
        if (after > before) {
            player.displayClientMessage(Component.translatable("mastery.myhunterxh.level_up",
                    Component.translatable(tech.nameKey()), after), true);
            player.level().playSound(null, player.blockPosition(),
                    ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.6F, 1.6F);
        }
    }
}
