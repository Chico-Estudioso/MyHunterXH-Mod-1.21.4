package com.myhunterxh.entity;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenTrainingPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Mentor de Nen: NPC que ensena tecnicas Hatsu. Al interactuar, abre el menu de
 * entrenamiento. Si el jugador le ataca, entra en modo hostil y usa técnicas de Nen
 * para defenderse (golpe melee + ráfaga de aura periódica).
 */
public abstract class NenMentor extends AbstractNenNpc {

    private static final EntityDataAccessor<Boolean> HOSTILE =
            SynchedEntityData.defineId(NenMentor.class, EntityDataSerializers.BOOLEAN);

    /** Cooldown en ticks entre ráfagas de aura (4 segundos). */
    private static final int AURA_BLAST_COOLDOWN = 80;

    private int auraBlastTimer = 0;

    protected NenMentor(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    // ── Datos sincronizados ────────────────────────────────────────────────────

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HOSTILE, false);
    }

    public boolean isMentorHostile() {
        return this.entityData.get(HOSTILE);
    }

    private void setHostile(boolean hostile) {
        this.entityData.set(HOSTILE, hostile);
    }

    // ── IA ────────────────────────────────────────────────────────────────────

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        // Objetivos: responder a quien le haya herido, luego al jugador más cercano
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                entity -> isMentorHostile()));
        // Comportamiento pacífico en metas de menor prioridad (stroll, look)
        super.registerGoals();
    }

    // ── Combate ───────────────────────────────────────────────────────────────

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && source.getEntity() instanceof Player attacker) {
            if (!isMentorHostile()) {
                setHostile(true);
                attacker.displayClientMessage(
                        Component.literal("§c" + getDisplayName().getString() + ": ¡Te arrepentirás de esto!"), true);
                level().playSound(null, blockPosition(),
                        ModSounds.vanilla("entity.lightning_bolt.thunder"), SoundSource.HOSTILE, 0.5F, 1.4F);
            }
            this.setTarget(attacker);
        }
        return result;
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (!isMentorHostile()) return;

        auraBlastTimer--;
        if (auraBlastTimer > 0) return;

        // Ráfaga de aura: daño en área de 4 bloques alrededor del mentor
        LivingEntity target = getTarget();
        if (target == null) return;

        double dist = distanceTo(target);
        if (dist > 8.0) return;

        auraBlastTimer = AURA_BLAST_COOLDOWN;

        int nenArgb = 0xFF000000 | getMentorType().getColor();
        float blastDamage = 4.0F + getMentorRank().ordinal() * 2.0F;

        List<LivingEntity> nearby = level().getEntitiesOfClass(LivingEntity.class,
                new AABB(getX() - 4, getY() - 2, getZ() - 4, getX() + 4, getY() + 2, getZ() + 4));
        for (LivingEntity entity : nearby) {
            if (entity instanceof Player) {
                entity.hurt(damageSources().magic(), blastDamage);
            }
        }

        level().playSound(null, blockPosition(),
                ModSounds.vanilla("entity.ender_dragon.flap"), SoundSource.HOSTILE, 0.6F, 1.6F);

        // Partículas del tipo de Nen en el servidor (usa broadcastBreakEvent como hook visual)
        triggerAnim("attack");
    }

    // ── Interacción ───────────────────────────────────────────────────────────

    /** Rango de mentor (define el rango de Cazador mínimo del alumno). */
    public abstract MentorRank getMentorRank();

    /** Tipo de Nen del mentor (afecta al coste por hexágono de adyacencia). */
    public abstract NenType getMentorType();

    /** Ids de las técnicas Hatsu que este mentor puede enseñar (orden de menú). */
    public abstract List<String> getTaughtTechniqueIds();

    /** Rango mínimo de Cazador para que el mentor hable contigo. */
    public HunterRank getMinInteractRank() {
        return HunterRank.HUNTER;
    }

    /** True si el mentor exige la carta de acceso (Silva). */
    public boolean requiresAccessCard() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isMentorHostile()) {
            // Mentor en modo hostil: no abre menú
            player.displayClientMessage(
                    Component.literal("§c" + getDisplayName().getString() + " no quiere hablar contigo ahora."), true);
            return InteractionResult.SUCCESS;
        }
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            INenCapability cap = NenCapabilityProvider.get(serverPlayer);
            if (!cap.isNenUnlocked() || cap.getHunterRank().ordinal() < getMinInteractRank().ordinal()) {
                serverPlayer.displayClientMessage(
                        Component.literal("Este mentor no te considera digno todavía."), true);
                return InteractionResult.SUCCESS;
            }
            if (requiresAccessCard() && !serverPlayer.getInventory()
                    .contains(com.myhunterxh.common.registry.ModItems.SILVA_CARD.get().getDefaultInstance())) {
                serverPlayer.displayClientMessage(
                        Component.literal("Necesitas la Carta de Acceso para entrar."), true);
                return InteractionResult.SUCCESS;
            }
            triggerAnim("greet");
            PacketDistributor.sendToPlayer(serverPlayer, new OpenTrainingPacket(this.getId()));
        }
        return InteractionResult.SUCCESS;
    }
}
