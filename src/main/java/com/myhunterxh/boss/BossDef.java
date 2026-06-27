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
 * @param id          id estable del jefe (clave en la capability y las traducciones)
 * @param type        tipo de entidad mentor a invocar como jefe
 * @param hpMult      multiplicador de vida nerfeado (Greed Island)
 * @param dmgMult     multiplicador de daño nerfeado (Greed Island)
 * @param xpReward    XP de Cazador al vencerlo en normal
 * @param jennyReward Jenny al vencerlo en normal
 * @param empHpMult   multiplicador de vida a máximo poder (Pórpora)
 * @param empDmgMult  multiplicador de daño a máximo poder (Pórpora)
 * @param empXp       XP de Cazador al vencerlo en la Pórpora
 * @param empJenny    Jenny al vencerlo en la Pórpora
 */
public record BossDef(String id, Supplier<EntityType<MentorEntity>> type,
                      double hpMult, double dmgMult, int xpReward, int jennyReward,
                      double empHpMult, double empDmgMult, int empXp, int empJenny) {

    public double hpMult(BossMode mode) {
        return mode == BossMode.EMPOWERED ? empHpMult : hpMult;
    }

    public double dmgMult(BossMode mode) {
        return mode == BossMode.EMPOWERED ? empDmgMult : dmgMult;
    }

    public int xp(BossMode mode) {
        return mode == BossMode.EMPOWERED ? empXp : xpReward;
    }

    public int jenny(BossMode mode) {
        return mode == BossMode.EMPOWERED ? empJenny : jennyReward;
    }
}
