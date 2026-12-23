package com.myhunterxh.story.underworld;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.system.AuraEye;
import com.myhunterxh.story.StoryEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.List;

/**
 * Capítulo 10: el Corazón Escarlata en dos fases. En la segunda usa el Ojo de Aura como lo usa el jugador: un rato
 * con los nodos abiertos (pega más y casi no recibe) y otro con ellos cerrados (lento y vulnerable).
 */
final class HeartEncounter extends StoryEncounter {

    private static final double ROOM = 6.0;

    private WorldNpcEntity heart;
    private boolean fighting;
    private boolean secondPhase;
    private boolean open;
    private int switchAt;

    HeartEncounter(ServerPlayer p, BlockPos center) {
        super(p, center, "§4Corazón Escarlata", BossEvent.BossBarColor.RED);
    }

    @Override
    protected void begin(ServerPlayer p) {
        AuraEye.take(p); // lo tiene él: si quedaba otro por ahí, no vale aquí
        heart = foe(p, ModWorldNpcs.CARMESI_CORAZON.get(), center, "§4Corazón Escarlata");
        if (heart == null) {
            lose(p, "");
            return;
        }
        freeze(heart, true);
        scene(p, List.of(
                Voices.corazon("¿Sabes por qué rojo? Porque es el único color que todos lleváis dentro."),
                Voices.corazon("Enséñame el tuyo.")), () -> {
            freeze(heart, false);
            ring(p, ModWorldNpcs.CARMESI_PURPURA.get(), center, ROOM, 0, 2);
            fighting = true;
        });
    }

    @Override
    protected void tick(ServerPlayer p) {
        if (!fighting) return;
        if (!heart.isAlive()) {
            win(p);
            return;
        }
        if (!secondPhase) {
            if (heart.getHealth() <= heart.getMaxHealth() * NenConfig.COMMON.heartPhaseAt.get()) beginSecondPhase(p);
            return;
        }
        if (ticks() >= switchAt) switchNodes(p, !open);
        if (open && ticks() % 4 == 0) {
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, heart.getX(), heart.getY(0.5), heart.getZ(), 12, 0.5, 0.9, 0.5, 0.05);
        } else if (!open && ticks() % 10 == 0) {
            level.sendParticles(ParticleTypes.ASH, heart.getX(), heart.getY(0.5), heart.getZ(), 20, 0.4, 0.8, 0.4, 0.0);
        }
    }

    private void beginSecondPhase(ServerPlayer p) {
        secondPhase = true;
        heart.setHealth(heart.getMaxHealth() * NenConfig.COMMON.heartPhaseHeal.get().floatValue());
        p.sendSystemMessage(Component.literal(Voices.scene("Aprieta el talismán contra el pecho.")));
        p.sendSystemMessage(Component.literal(Voices.corazon("Late. ¿Lo oyes? No es mío... ¿De quién es este latido?")));
        switchNodes(p, true);
    }

    private void switchNodes(ServerPlayer p, boolean toOpen) {
        NenConfig c = NenConfig.COMMON;
        open = toOpen;
        int seconds = toOpen ? c.heartOpenSeconds.get() : c.heartClosedSeconds.get();
        switchAt = ticks() + seconds * 20;
        if (toOpen) {
            title("§4Corazón Escarlata §c· NODOS ABIERTOS");
            color(BossEvent.BossBarColor.RED);
            heart.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            level.playSound(null, heart.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 3.0F, 0.7F);
            level.sendParticles(ParticleTypes.SONIC_BOOM, heart.getX(), heart.getY(0.5), heart.getZ(), 1, 0, 0, 0, 0);
            p.displayClientMessage(Component.literal("§cNodos abiertos: aguanta y esquiva"), true);
        } else {
            title("§4Corazón Escarlata §7· NODOS CERRADOS");
            color(BossEvent.BossBarColor.WHITE);
            heart.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, seconds * 20, 1, false, false));
            level.playSound(null, heart.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.5F, 0.6F);
            p.displayClientMessage(Component.literal("§aNodos cerrados: ¡ahora!"), true);
        }
    }

    @Override
    protected float damageToFoe(WorldNpcEntity foe, DamageSource source, float amount) {
        if (foe != heart) return amount;
        // Nada de matarlo antes de que use el talismán, por fuerte que sea el golpe.
        if (!secondPhase) return Math.min(amount, Math.max(0.0F, heart.getHealth() - 1.0F));
        return amount * (open ? NenConfig.COMMON.heartOpenTaken : NenConfig.COMMON.heartClosedTaken).get().floatValue();
    }

    @Override
    protected float damageToPlayer(ServerPlayer p, WorldNpcEntity foe, float amount) {
        return foe == heart && secondPhase && open
                ? amount * NenConfig.COMMON.heartOpenDealt.get().floatValue() : amount;
    }

    @Override
    protected float progress() {
        return heart == null ? 1.0F : heart.getHealth() / heart.getMaxHealth();
    }

    @Override
    protected void onWin(ServerPlayer p) {
        AuraEye.give(p);
        UnderworldStory.finishArc(p);
    }
}
