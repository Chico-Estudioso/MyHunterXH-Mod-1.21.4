package com.myhunterxh.hatsu;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.mau.MauEffects;
import com.myhunterxh.particle.AuraParticleOptions;
import com.myhunterxh.particle.WaveParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * El Cristal de Pairo: vigila un sitio y revienta. Enseña a los enemigos que haya cerca a través de las paredes y estalla en cuanto
 * uno se le acerca o alguien le pega. Es un cristal del End solo por fuera: su explosión es de Nen, ni rompe bloques ni daña a quien
 * lo puso. Cada jugador tiene uno.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class AuraCrystal implements MauEffects.Active {

    private static final String TAG = "myhunterxh_aura_crystal";
    private static final int LIFE = 600; // 30 s
    private static final double SIGHT = 16.0, TRIP = 2.5, BLAST = 5.0;

    private static final Map<UUID, AuraCrystal> LIVE = new HashMap<>();

    private final ServerPlayer owner;
    private final ServerLevel level;
    private final EndCrystal body;
    private final float damage;
    private final int color;
    private int age;

    private AuraCrystal(ServerPlayer owner, EndCrystal body, float damage, int color) {
        this.owner = owner;
        this.level = owner.serverLevel();
        this.body = body;
        this.damage = damage;
        this.color = color;
    }

    /** Lo pone ahí. Si ese jugador ya tenía otro, el viejo se deshace sin estallar. */
    public static void place(ServerPlayer owner, Vec3 at, float damage, int color) {
        AuraCrystal old = LIVE.remove(owner.getUUID());
        if (old != null) old.body.discard();
        EndCrystal body = new EndCrystal(owner.serverLevel(), at.x, at.y, at.z);
        body.setShowBottom(false);
        body.getPersistentData().putBoolean(TAG, true);
        owner.serverLevel().addFreshEntity(body);
        AuraCrystal crystal = new AuraCrystal(owner, body, damage, color);
        LIVE.put(owner.getUUID(), crystal);
        MauEffects.add(crystal);
    }

    @Override
    public boolean tick() {
        if (LIVE.get(owner.getUUID()) != this) return false;
        if (++age > LIFE || owner.hasDisconnected() || body.isRemoved()) {
            LIVE.remove(owner.getUUID(), this);
            body.discard();
            return false;
        }
        if (age % 10 != 0) return true;
        level.sendParticles(new AuraParticleOptions(color), body.getX(), body.getY() + 1.0, body.getZ(), 3, 0.3, 0.4, 0.3, 0.0);
        for (LivingEntity e : Aim.near(level, body.position(), SIGHT, owner)) {
            if (!Aim.hostile(e)) continue;
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
            if (age >= 20 && e.distanceTo(body) <= TRIP) {
                detonate();
                return false;
            }
        }
        return true;
    }

    @Override
    public void close() { body.discard(); }

    private void detonate() {
        LIVE.remove(owner.getUUID(), this);
        Vec3 at = body.position().add(0, 0.8, 0);
        body.discard();
        HatsuTechnique.asHatsu(() -> {
            for (LivingEntity e : Aim.near(level, at, BLAST, owner)) {
                double far = Math.min(1.0, e.position().distanceTo(at) / BLAST);
                e.hurtServer(level, owner.damageSources().playerAttack(owner), damage * (float) (1.0 - 0.5 * far));
                Vec3 out = e.position().subtract(at).normalize();
                e.push(out.x * 1.2, 0.4, out.z * 1.2);
                e.hurtMarked = true;
            }
        });
        level.sendParticles(new WaveParticleOptions(color, (float) BLAST, true), at.x, at.y - 0.6, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(new AuraParticleOptions(color), at.x, at.y, at.z, 60, 1.6, 1.0, 1.6, 0.05);
        level.playSound(null, at.x, at.y, at.z, com.myhunterxh.common.registry.ModSounds.vanilla("entity.generic.explode"),
                SoundSource.PLAYERS, 1.0F, 1.5F);
    }

    /** Pegarle lo hace estallar, pero con su explosión y no con la del cristal del End. */
    @SubscribeEvent
    public static void onExplosion(final ExplosionEvent.Start event) {
        if (!(event.getExplosion().getDirectSourceEntity() instanceof EndCrystal body) || !body.getPersistentData().getBoolean(TAG)) return;
        event.setCanceled(true);
        LIVE.values().stream().filter(c -> c.body == body).findFirst().ifPresent(AuraCrystal::detonate);
    }

    /** Uno que quedó guardado con el mundo ya no es de nadie. */
    @SubscribeEvent
    public static void onJoin(final EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.loadedFromDisk() && event.getEntity() instanceof EndCrystal body
                && body.getPersistentData().getBoolean(TAG)) {
            event.setCanceled(true);
        }
    }
}
