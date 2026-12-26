package com.myhunterxh.story.underworld;

import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.story.StoryPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Capítulo 6: duelo contra La Vena. Cada pocos segundos chisporrotea y aparece a tu espalda. */
final class VeinDuel extends UnderworldEncounter {

    private static final int DASH_EVERY = 110;
    private static final int DASH_WARNING = 25;

    private WorldNpcEntity vena;
    private int fightTicks = -1;

    VeinDuel(ServerPlayer p, BlockPos center) {
        super(p, center, UnderworldChapter.VENA, "§5La Vena", BossEvent.BossBarColor.BLUE);
    }

    @Override
    protected boolean takesCompany() { return false; } // es cosa de una sola persona

    @Override
    protected void begin(ServerPlayer p) {
        vena = foe(p, ModWorldNpcs.CARMESI_VENA.get(), center.relative(p.getDirection(), 6), "§5La Vena");
        if (vena == null) {
            lose(p, "");
            return;
        }
        freeze(vena, true);
        scene(p, Retold.of(p, "vena", List.of(
                Voices.vena("Así que tú eres quien rompe nuestras cosas."),
                Voices.vena("La sangre tarda un minuto en dar la vuelta al cuerpo. Yo, menos. Cuenta conmigo."))), () -> {
            freeze(vena, false);
            fightTicks = 0;
        });
    }

    @Override
    protected void tick(ServerPlayer p) {
        if (fightTicks < 0) return;
        if (!vena.isAlive()) {
            win(p);
            return;
        }
        int phase = ++fightTicks % DASH_EVERY;
        if (phase >= DASH_EVERY - DASH_WARNING) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, vena.getX(), vena.getY(0.5), vena.getZ(), 6, 0.4, 0.7, 0.4, 0.2);
        } else if (phase == 0) {
            dashBehind(p);
        }
    }

    private void dashBehind(ServerPlayer p) {
        Vec3 look = Vec3.directionFromRotation(0.0F, p.getYRot());
        BlockPos wanted = BlockPos.containing(p.position().subtract(look.scale(2.0)));
        BlockPos spot = StoryPlaces.freeSpot(level, vena.getType(), wanted, null);
        if (spot == null) return;
        level.sendParticles(ParticleTypes.CLOUD, vena.getX(), vena.getY(0.5), vena.getZ(), 15, 0.3, 0.6, 0.3, 0.05);
        vena.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        vena.lookAt(p, 180.0F, 180.0F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, vena.getX(), vena.getY(0.5), vena.getZ(), 25, 0.4, 0.8, 0.4, 0.3);
        level.playSound(null, spot, SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.HOSTILE, 0.8F, 1.6F);
    }

    @Override
    protected void onWin(ServerPlayer p) {
        UnderworldStory.complete(p, UnderworldChapter.VENA, Retold.of(p, "vena_fin", List.of(
                Voices.vena("Más... despacio... Qué raro se ve todo... más despacio..."),
                Voices.corredor("Nadie le había visto la cara a La Vena y seguía en pie. Quédate con algo suyo: te lo has ganado."))));
    }
}
