package com.myhunterxh.entity;

import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.ai.FleeGoal;
import com.myhunterxh.entity.ai.HeedGoal;
import com.myhunterxh.entity.ai.NenCombatGoal;
import com.myhunterxh.entity.ai.ReputationAllyGoal;
import com.myhunterxh.entity.ai.SquadGoal;
import com.myhunterxh.happening.HappeningKind;
import com.myhunterxh.happening.Happenings;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import com.myhunterxh.network.OpenShopPacket;
import com.myhunterxh.squad.Camp;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * NPC generico del mundo (civiles y mafiosos sin Nen), data-driven via
 * {@link ModWorldNpcs.NpcDef}: textura, hostilidad, melee/distancia y atributos.
 */
public class WorldNpcEntity extends AbstractNenNpc implements RangedAttackMob {

    /** Cada cuántos ticks pierde un punto de vida un Forzado en combate. */
    private static final int BURNOUT_TICKS = 30;

    /** 0 = es quien parece; 1 = un eco del Sin Nombre; 2 = un eco mayor. */
    private static final EntityDataAccessor<Byte> ECHO = SynchedEntityData.defineId(WorldNpcEntity.class, EntityDataSerializers.BYTE);

    /** Lo que tarda en volver a lo suyo quien ha huido de una pelea. */
    private static final int ALARM_TICKS = 100;
    private Vec3 alarmedFrom = Vec3.ZERO;
    private int alarmedUntil;
    /** El grupo con el que va, si va con alguno. No se guarda: al cerrar se recogen. */
    private Camp squad;

    public WorldNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes(ModWorldNpcs.NpcDef def) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, def.health())
                .add(Attributes.MOVEMENT_SPEED, def.speed())
                .add(Attributes.ATTACK_DAMAGE, def.damage())
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ECHO, (byte) 0);
    }

    public int echo() { return entityData.get(ECHO); }
    public void setEcho(boolean greater) { entityData.set(ECHO, (byte) (greater ? 2 : 1)); }

    /** Los ecos no se guardan con el mundo: si te alejas o cierras, se van. */
    @Override
    public boolean shouldBeSaved() { return echo() == 0 && super.shouldBeSaved(); }

    /** Ataca a los jugadores en cuanto los ve. */
    public boolean isHostile() {
        ModWorldNpcs.NpcDef def = def();
        return def != null && def.hostile();
    }

    /** Pelea de lejos. */
    public boolean shoots() {
        ModWorldNpcs.NpcDef def = def();
        return def != null && def.ranged();
    }

    public Camp squad() { return squad; }
    public void setSquad(Camp squad) { this.squad = squad; }

    /** No pelea nunca, ni aunque le peguen: gente corriente y quien vende. */
    public boolean isCivilian() {
        ModWorldNpcs.NpcDef def = def();
        return def != null && !def.hostile() && !def.retaliates();
    }

    /** Lo que vende, o null si no vende nada. */
    private String vendor() {
        return switch (BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath()) {
            case "comerciante_ambulante" -> "comerciante";
            case "mercader_tematico" -> "tematico";
            case "mercado_negro" -> "mercado_negro";
            default -> null;
        };
    }

    /** Hay golpes cerca: se aparta de ahí. */
    public void alarm(Vec3 from) {
        alarmedFrom = from;
        alarmedUntil = tickCount + ALARM_TICKS;
    }

    public boolean isAlarmed() { return tickCount < alarmedUntil; }
    public Vec3 alarmedFrom() { return alarmedFrom; }

    protected ModWorldNpcs.NpcDef def() {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(getType());
        return ModWorldNpcs.npcDef(key.getPath());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        ModWorldNpcs.NpcDef def = def();
        if (def == null) return;
        if (isCivilian()) {
            this.goalSelector.addGoal(1, new FleeGoal(this));
            this.goalSelector.addGoal(5, new HeedGoal(this, vendor() != null));
        }
        if (def.hostile() || def.retaliates()) {
            this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
            if (def.ranged()) {
                this.goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 30, 15.0F));
            } else {
                this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, false));
            }
        }
        if (def.hostile()) {
            this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }
        // Técnicas de combate por tipo cada 4-7 segundos. Quien no tiene Nen no las usa hasta que lo despierta.
        if (def.hostile() || def.retaliates()) {
            this.goalSelector.addGoal(2, new NenCombatGoal(this));
            this.goalSelector.addGoal(1, new SquadGoal(this));
        }
        // Cazadores de Élite con rep > 100: aliados activos que atacan amenazas cercanas.
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(getType());
        if ("cazador_elite".equals(key.getPath())) {
            this.targetSelector.addGoal(3, new ReputationAllyGoal(this));
        }
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(
            net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty,
            net.minecraft.world.entity.MobSpawnType reason,
            net.minecraft.world.entity.SpawnGroupData data) {
        net.minecraft.world.entity.SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        ModWorldNpcs.NpcDef def = def();
        if (def != null && def.hasNen() && def.nenType() != null) {
            com.myhunterxh.nen.capability.INenCapability cap =
                    this.getData(com.myhunterxh.common.registry.ModCapabilities.NEN);
            cap.setNenUnlocked(true);
            cap.setNenType(def.nenType());
            // El nivel se deriva SIEMPRE de la XP: poner solo el nivel no sirve, recalculate() lo pisaría.
            cap.setHunterXP(com.myhunterxh.nen.system.NenProgression.xpForLevel(def.nenLevel()));
            // En Pórpora manda la zona: nivel, vida y daño.
            if (com.myhunterxh.island.IslandFoes.onIsland(level.getLevel()) && com.myhunterxh.island.IslandFoes.isFoe(getType().toShortString())) {
                com.myhunterxh.island.IslandFoes.tune(this, cap);
            }
            com.myhunterxh.nen.system.NenProgression.recalculate(cap);
            cap.setNenActivated(true);
            cap.setActiveTechnique(com.myhunterxh.nen.NenTechnique.TEN);
            cap.setCurrentAura(cap.getMaxAura());
        }
        return result;
    }

    @Override
    public ResourceLocation getTextureLocation() {
        ModWorldNpcs.NpcDef def = def();
        if (echo() > 0) return com.myhunterxh.MyHunterXH.id("textures/entity/echo/" + BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath() + ".png");
        return def != null ? def.texture() : com.myhunterxh.MyHunterXH.id("textures/entity/examiner.png");
    }

    /** Al Forzado le abrieron los nodos a la fuerza: en cuanto pelea, se le va la vida con el aura. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof net.minecraft.server.level.ServerLevel level && getTarget() != null
                && tickCount % BURNOUT_TICKS == 0 && getType() == ModWorldNpcs.FORZADO.get()) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME,
                    getX(), getY(0.6), getZ(), 6, 0.3, 0.5, 0.3, 0.02);
            if (getHealth() > 1.0F) setHealth(getHealth() - 1.0F);
            else kill();
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // Los figurantes de un combate de historia no atienden la tienda.
        if (com.myhunterxh.story.StoryEncounters.belongsToStory(this)) return InteractionResult.PASS;
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(getType());
        String vendor = vendor();
        if (vendor != null && !level().isClientSide() && Happenings.isMerchant(this)) {
            if (!Happenings.isSaved(this)) {
                player.displayClientMessage(HappeningKind.tr("caravan.busy"), true);
                return InteractionResult.SUCCESS;
            }
            vendor = "caravana";
        }
        if (vendor != null && !level().isClientSide() && player instanceof ServerPlayer sp) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new OpenShopPacket(vendor));
            return InteractionResult.SUCCESS;
        }
        boolean civilian = switch (key.getPath()) {
            case "aldeano_cazador", "periodista", "estudiante_medicina" -> true;
            default -> false;
        };
        if (civilian && hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp && com.myhunterxh.company.Clans.invite(sp, this)) return InteractionResult.SUCCESS;
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !isPersistenceRequired();
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        Arrow arrow = new Arrow(level(), this, new ItemStack(Items.ARROW), null);
        // Una flecha quita su daño por su velocidad (1,6): así pega lo mismo que su golpe, y crece con él.
        arrow.setBaseDamage(getAttributeValue(Attributes.ATTACK_DAMAGE) / 1.6);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.3333) - arrow.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + horiz * 0.2, dz, 1.6F, 10.0F);
        level().addFreshEntity(arrow);
    }
}
