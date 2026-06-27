package com.myhunterxh.boss;

import com.myhunterxh.entity.NenMentor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Estado de un combate de jefe en curso: jugador, definición, modo, entidad, barra y retorno. */
final class BossFight {

    final UUID playerId;
    final BossDef def;
    final BossMode mode;
    final NenMentor boss;
    final ServerBossEvent bar;
    final ResourceKey<Level> returnDim;
    final Vec3 returnPos;
    final float returnYaw;
    final float returnPitch;

    BossFight(UUID playerId, BossDef def, BossMode mode, NenMentor boss, ServerBossEvent bar,
              ResourceKey<Level> returnDim, Vec3 returnPos, float returnYaw, float returnPitch) {
        this.playerId = playerId;
        this.def = def;
        this.mode = mode;
        this.boss = boss;
        this.bar = bar;
        this.returnDim = returnDim;
        this.returnPos = returnPos;
        this.returnYaw = returnYaw;
        this.returnPitch = returnPitch;
    }
}
