package com.myhunterxh.boss;

import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.entity.NenMentor;
import net.minecraft.server.level.ServerBossEvent;

import java.util.UUID;

/** Estado de un combate de jefe en curso. */
final class BossFight {

    /** Ticks que se queda uno en la arena después de ganar. */
    static final int LEAVE = 60;

    final UUID playerId;
    final BossDef def;
    final BossMode mode;
    final NenMentor boss;
    final BossBrain brain;
    final ServerBossEvent bar;
    /** El terreno ya está listo y el jefe se mueve: hasta entonces no empieza. */
    boolean running;
    /** El jugador ha caído: se resuelve en el siguiente tick, no en mitad del golpe. */
    boolean fallen;
    /** Cuenta atrás para volver tras ganar; -1 mientras se pelea. */
    int leaving = -1;
    /** Lo que ha durado, sin contar la espera al terreno. */
    int ticks;
    /** Las condiciones de quien lo encarga, o null. */
    final BossTerms terms;
    /** Cartas del Libro que ha usado en este combate. */
    int cardsUsed;

    BossFight(UUID playerId, BossDef def, BossMode mode, NenMentor boss, BossBrain brain, ServerBossEvent bar, BossTerms terms) {
        this.playerId = playerId;
        this.def = def;
        this.mode = mode;
        this.boss = boss;
        this.brain = brain;
        this.bar = bar;
        this.terms = terms;
    }
}
