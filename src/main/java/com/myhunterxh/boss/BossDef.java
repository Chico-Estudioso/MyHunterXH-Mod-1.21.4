package com.myhunterxh.boss;

import com.myhunterxh.entity.MentorEntity;
import net.minecraft.world.entity.EntityType;

import java.util.function.Supplier;

/**
 * Definición de un jefe de Greed Island: reutiliza una entidad mentor canónica como antagonista,
 * con un refuerzo de vida/daño propio del combate de jefe y la recompensa por derrotarlo.
 *
 * @param id           id estable del jefe (clave en la capability y en las traducciones)
 * @param type         tipo de entidad mentor a invocar como jefe
 * @param hpMult       multiplicador de vida sobre el perfil canon del personaje
 * @param dmgMult      multiplicador de daño sobre el perfil canon del personaje
 * @param xpReward     XP de Cazador al vencerlo
 * @param jennyReward  Jenny al vencerlo
 */
public record BossDef(String id, Supplier<EntityType<MentorEntity>> type,
                      double hpMult, double dmgMult, int xpReward, int jennyReward) {
}
