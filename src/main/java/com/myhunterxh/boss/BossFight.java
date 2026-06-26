package com.myhunterxh.boss;

import com.myhunterxh.entity.NenMentor;
import net.minecraft.server.level.ServerBossEvent;

import java.util.UUID;

/** Estado de un combate de jefe en curso: jugador, definición, entidad del jefe y su barra. */
final class BossFight {

    final UUID playerId;
    final BossDef def;
    final NenMentor boss;
    final ServerBossEvent bar;

    BossFight(UUID playerId, BossDef def, NenMentor boss, ServerBossEvent bar) {
        this.playerId = playerId;
        this.def = def;
        this.boss = boss;
        this.bar = bar;
    }
}
