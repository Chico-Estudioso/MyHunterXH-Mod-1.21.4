package com.myhunterxh.boss;

import com.myhunterxh.entity.MentorEntity;
import net.minecraft.world.entity.EntityType;

import java.util.function.Supplier;

/**
 * Definición de un jefe: reutiliza una entidad mentor canónica como antagonista, con dos juegos de
 * stats/recompensas según el modo de combate.
 *
 * <p>En {@link BossMode#NORMAL} (Greed Island) los multiplicadores van <b>nerfeados</b> para un reto
 * de mid-game accesible. En {@link BossMode#EMPOWERED} (Pórpora) el jefe está a <b>máximo poder</b>
 * por Lore, con recompensas mayores y rejugable.</p>
 *
 * <p>El daño es el de un golpe normal suyo ({@code normalAtk}/{@code empAtk}); cada ataque lo multiplica, y encima van el
 * nivel, su Ten y la postura del jugador, como en cualquier golpe con aura. Los números, en {@code BALANCE.md} §6.</p>
 *
 * @param id          id estable del jefe (clave en la capability y las traducciones)
 * @param type        tipo de entidad mentor a invocar como jefe
 * @param hpMult      multiplicador de vida nerfeado (Greed Island)
 * @param normalAtk   daño de un golpe normal (Greed Island)
 * @param xpReward    XP de Cazador al vencerlo en normal
 * @param jennyReward Jenny al vencerlo en normal
 * @param empHpMult   multiplicador de vida a máximo poder (Pórpora)
 * @param empAtk      daño de un golpe normal a máximo poder (Pórpora)
 * @param empXp       XP de Cazador al vencerlo en la Pórpora
 * @param empJenny    Jenny al vencerlo en la Pórpora
 */
public record BossDef(String id, Supplier<EntityType<MentorEntity>> type,
                      double hpMult, double normalAtk, int xpReward, int jennyReward,
                      double empHpMult, double empAtk, int empXp, int empJenny) {

    public double hpMult(BossMode mode) {
        return mode == BossMode.EMPOWERED ? empHpMult : hpMult;
    }

    /** Daño de ataque plano (ATTACK_DAMAGE) del jefe en este modo. */
    public double atk(BossMode mode) {
        return mode == BossMode.EMPOWERED ? empAtk : normalAtk;
    }

    public int xp(BossMode mode) {
        return mode == BossMode.EMPOWERED ? empXp : xpReward;
    }

    public int jenny(BossMode mode) {
        return mode == BossMode.EMPOWERED ? empJenny : jennyReward;
    }
}
