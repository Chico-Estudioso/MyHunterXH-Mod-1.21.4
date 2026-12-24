package com.myhunterxh.entity;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Lógica de servidor para conjurar/despedir la {@link NenBeastEntity}. Una sola bestia por
 * jugador: usar el foco con una bestia viva la disipa (toggle); en otro caso la conjura
 * gastando aura y escalándola al nivel y tipo del dueño.
 */
public final class NenBeasts {

    private static final double SEARCH_RADIUS = 96.0;

    private NenBeasts() {}

    /** Alterna la bestia del jugador (conjurar/despedir). Solo servidor. */
    public static void toggle(ServerPlayer player) {
        INenCapability cap = NenCapabilityProvider.get(player);
        if (!cap.isNenUnlocked()) {
            player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.locked"), true);
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) return;

        List<NenBeastEntity> owned = level.getEntitiesOfClass(NenBeastEntity.class,
                player.getBoundingBox().inflate(SEARCH_RADIUS), b -> b.isOwnedBy(player) && !b.isLent());

        if (!owned.isEmpty()) {
            // Toggle off: disipa todas las bestias del jugador.
            for (NenBeastEntity b : owned) b.dissipate();
            player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.dismissed"), true);
            return;
        }

        // Para conjurar hace falta tener el aura activada (no se puede invocar "en frío").
        if (!cap.isNenActivated()) {
            player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.no_aura_active"), true);
            return;
        }

        float cost = NenConfig.COMMON.beastAuraCost.get().floatValue();
        if (!cap.consumeAura(cost, false)) {
            player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.no_aura"), true);
            return;
        }

        NenBeastEntity beast = ModEntities.NEN_BEAST.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (beast == null) return;
        Vec3 pos = player.position().add(player.getLookAngle().scale(1.5)).add(0, 0, 0);
        beast.moveTo(pos.x, player.getY(), pos.z, player.getYRot(), 0);
        beast.initFromOwner(player, cap.getHunterLevel(), cap.getNenType());
        level.addFreshEntity(beast);

        level.playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("entity.illusioner.cast_spell"),
                SoundSource.PLAYERS, 0.7F, 1.3F);
        NenCapabilityProvider.sync(player);
        player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.summoned"), true);
    }

    /** Ordena a la bestia atacar al ser vivo que el dueño esté mirando. Solo servidor. */
    public static void commandAttack(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        List<NenBeastEntity> owned = level.getEntitiesOfClass(NenBeastEntity.class,
                player.getBoundingBox().inflate(SEARCH_RADIUS), b -> b.isOwnedBy(player));
        if (owned.isEmpty()) {
            player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.no_beast"), true);
            return;
        }
        net.minecraft.world.entity.LivingEntity target = lookedAtTarget(player);
        if (target == null) {
            player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.no_target"), true);
            return;
        }
        for (NenBeastEntity b : owned) b.setTarget(target);
        player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.commanded",
                target.getDisplayName()), true);
    }

    /** Ray-trace de entidades vivas en la mirada del jugador (hasta 32 bloques). */
    private static net.minecraft.world.entity.LivingEntity lookedAtTarget(ServerPlayer player) {
        double reach = 32.0;
        Vec3 eye = player.getEyePosition();
        Vec3 dir = player.getViewVector(1.0F);
        Vec3 end = eye.add(dir.scale(reach));
        net.minecraft.world.phys.AABB box = player.getBoundingBox().expandTowards(dir.scale(reach)).inflate(1.0);
        net.minecraft.world.entity.LivingEntity best = null;
        double bestDist = reach * reach;
        for (net.minecraft.world.entity.LivingEntity e : player.level().getEntitiesOfClass(
                net.minecraft.world.entity.LivingEntity.class, box,
                e -> e != player && e.isAlive() && !(e instanceof NenBeastEntity))) {
            net.minecraft.world.phys.AABB eb = e.getBoundingBox().inflate(0.3);
            var hit = eb.clip(eye, end);
            if (hit.isPresent()) {
                double d = eye.distanceToSqr(hit.get());
                if (d < bestDist) { bestDist = d; best = e; }
            }
        }
        return best;
    }

    /**
     * Mantenimiento por segundo de la bestia: drena aura del dueño mientras está activa
     * ("coste de aura mientras está activo"). Si el dueño se queda sin aura, se disipa.
     * Lo invoca {@code PlayerNenEvents} una vez por segundo. Solo servidor.
     */
    public static void upkeep(ServerPlayer player, INenCapability cap) {
        if (!(player.level() instanceof ServerLevel level)) return;
        List<NenBeastEntity> owned = level.getEntitiesOfClass(NenBeastEntity.class,
                player.getBoundingBox().inflate(SEARCH_RADIUS), b -> b.isOwnedBy(player) && !b.isLent());
        if (owned.isEmpty()) return;

        float cost = NenConfig.COMMON.beastUpkeepPerSecond.get().floatValue();
        if (cost > 0 && !cap.consumeAura(cost, false)) {
            for (NenBeastEntity b : owned) b.dissipate();
            player.displayClientMessage(Component.translatable("nen_beast.myhunterxh.exhausted"), true);
            NenCapabilityProvider.sync(player);
        }
    }
}
