package com.myhunterxh.entity;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Wound;
import com.myhunterxh.hunt.Wounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.UUID;

/**
 * El cuerpo de una presa. Se queda unos minutos y recuerda cómo cayó; quien la cazó le saca las partes con un cuchillo
 * ({@link Harvest}). No se puede empujar, golpear ni coger.
 */
public class CarcassEntity extends Entity {

    /** Resultado de una parte: sin tocar o echada a perder. De 0 en adelante, la letra que salió. */
    public static final int UNTOUCHED = -2, LOST = -1;

    private static final EntityDataAccessor<String> PREY = SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<CompoundTag> LOOK = SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Falso mientras la criatura todavía está cayendo. */
    private static final EntityDataAccessor<Boolean> READY = SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.BOOLEAN);

    /** Lo que se copia de la criatura para que el cuerpo se parezca: el color de una oveja, el pelaje de un lobo... */
    private static final String[] LOOKS = {"Color", "Sheared", "variant", "Variant", "Type", "RabbitType", "Size"};

    private UUID hunter;
    private int preyLevel = 1;
    private float[] wounds = new float[Wound.COUNT];
    private boolean unseen;
    /** Ya se le ha salvado una parte con Aprovecharlo todo. */
    private boolean salvaged;
    private long seed;
    private int[] results = new int[0];
    private int wait;
    private int life;
    /** Lo que ayuda el cuchillo con el que se abrió la pantalla: los dos lados tienen que jugar con lo mismo. */
    private double steady;

    /** Solo en el cliente: la criatura con la que se dibuja. */
    public LivingEntity puppet;

    public CarcassEntity(EntityType<? extends CarcassEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
    }

    /** Se dibuja tumbado y sobresale de su caja: con esto no desaparece al mirarlo de lado. */
    @Override
    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(2.5); }

    /** Deja el cuerpo de {@code dead} para que {@code hunter} lo aproveche. */
    public static CarcassEntity leave(ServerLevel world, LivingEntity dead, Prey prey, int level, ServerPlayer hunter, Vec3 at, int wait) {
        CarcassEntity body = new CarcassEntity(ModEntities.CARCASS.get(), world);
        body.moveTo(at.x, at.y, at.z, dead.yBodyRot, 0.0F);
        body.hunter = hunter.getUUID();
        body.preyLevel = level;
        body.wounds = Wounds.of(dead);
        body.unseen = Wounds.unseen(dead);
        body.seed = world.random.nextLong();
        body.results = new int[prey.parts().size()];
        Arrays.fill(body.results, UNTOUCHED);
        body.wait = wait;
        body.life = NenConfig.COMMON.huntBodySeconds.get() * 20 + wait;
        CompoundTag all = dead.saveWithoutId(new CompoundTag()), look = new CompoundTag();
        for (String key : LOOKS) if (all.get(key) != null) look.put(key, all.get(key).copy());
        body.entityData.set(LOOK, look);
        body.entityData.set(PREY, prey.id());
        world.addFreshEntity(body);
        return body;
    }

    // ── Lo que recuerda ───────────────────────────────────────

    public Prey prey() { return PreyBook.byId(entityData.get(PREY)); }
    public CompoundTag look() { return entityData.get(LOOK); }
    public boolean isReady() { return entityData.get(READY); }
    public int preyLevel() { return preyLevel; }
    public float[] wounds() { return wounds; }
    public boolean unseen() { return unseen; }
    public long seed() { return seed; }
    public int[] results() { return results.clone(); }
    public int secondsLeft() { return life / 20; }
    public double steady() { return steady; }
    public void setSteady(double value) { steady = value; }
    public boolean belongsTo(Player p) { return p.getUUID().equals(hunter); }

    /** Las partes que ya se han sacado o intentado. */
    public int triedParts() { return (int) Arrays.stream(results).filter(r -> r != UNTOUCHED).count(); }
    public boolean isStarted() { return triedParts() > 0; }

    /** Una sola vez por cuerpo: la parte perdida que se aprovecha de todos modos. */
    public boolean salvage() {
        boolean can = !salvaged;
        salvaged = true;
        return can;
    }

    /** Apunta cómo ha salido una parte. Cuando no queda nada que sacar, el cuerpo se va. */
    public void settle(int part, Grade grade) {
        results[part] = grade == null ? LOST : grade.ordinal();
        for (int r : results) if (r == UNTOUCHED) return;
        life = Math.min(life, 40);
    }

    // ── En el mundo ─────────────────────────────────────────

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PREY, "");
        builder.define(LOOK, new CompoundTag());
        builder.define(READY, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PREY.equals(key)) {
            refreshDimensions();
            puppet = null;
        }
        if (LOOK.equals(key)) puppet = null;
    }

    /** Tumbada, lo que era alto pasa a ser largo. */
    @Override
    public EntityDimensions getDimensions(Pose pose) {
        Prey prey = prey();
        if (prey == null) return super.getDimensions(pose);
        float w = prey.type().getWidth(), h = prey.type().getHeight();
        return EntityDimensions.scalable(Math.min(4.0F, Math.max(w, h * 0.85F)), Math.min(2.5F, Math.max(0.4F, Math.min(w, h))));
    }

    @Override
    protected double getDefaultGravity() { return 0.05; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) return;
        if (isInWater() || isInLava()) {
            setDeltaMovement(getDeltaMovement().scale(0.7).add(0, 0.03, 0)); // flota: si no, no habría quien la alcanzara
        } else {
            applyGravity();
        }
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(onGround() ? 0.4 : 0.95, 0.98, onGround() ? 0.4 : 0.95));
        if (wait > 0 && --wait == 0) entityData.set(READY, true);
        if (--life <= 0 || prey() == null) {
            world.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.3, getZ(), 12, getBbWidth() * 0.3, 0.2, getBbWidth() * 0.3, 0.02);
            discard();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!isReady() || hand == InteractionHand.OFF_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) Harvest.open(p, this);
        return InteractionResult.SUCCESS;
    }

    @Override public boolean isPickable() { return isReady(); }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }

    // ── Guardar ──────────────────────────────────────────

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Prey", entityData.get(PREY));
        tag.put("Look", look().copy());
        if (hunter != null) tag.putUUID("Hunter", hunter);
        tag.putInt("PreyLevel", preyLevel);
        for (Wound w : Wound.values()) tag.putFloat("Wound_" + w.id, wounds[w.ordinal()]);
        tag.putBoolean("Unseen", unseen);
        tag.putBoolean("Salvaged", salvaged);
        tag.putLong("Seed", seed);
        tag.putIntArray("Results", results);
        tag.putInt("Wait", wait);
        tag.putInt("Life", life);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(LOOK, tag.getCompound("Look"));
        entityData.set(PREY, tag.getString("Prey"));
        if (tag.contains("Hunter", Tag.TAG_INT_ARRAY)) hunter = tag.getUUID("Hunter");
        preyLevel = Math.max(1, tag.getInt("PreyLevel"));
        for (Wound w : Wound.values()) wounds[w.ordinal()] = tag.getFloat("Wound_" + w.id);
        unseen = tag.getBoolean("Unseen");
        salvaged = tag.getBoolean("Salvaged");
        seed = tag.getLong("Seed");
        wait = tag.getInt("Wait");
        life = tag.getInt("Life");
        entityData.set(READY, wait <= 0);
        Prey prey = prey();
        int[] saved = tag.getIntArray("Results");
        results = new int[prey == null ? 0 : prey.parts().size()];
        for (int i = 0; i < results.length; i++) results[i] = i < saved.length ? saved[i] : UNTOUCHED;
    }
}
