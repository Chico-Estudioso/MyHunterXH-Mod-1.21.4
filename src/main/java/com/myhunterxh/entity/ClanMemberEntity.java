package com.myhunterxh.entity;

import com.myhunterxh.coliseum.ColiseumCrowd;
import com.myhunterxh.coliseum.ColiseumTravel;
import com.myhunterxh.company.Clans;
import com.myhunterxh.company.Escort;
import com.myhunterxh.company.Huntmaster;
import com.myhunterxh.company.Job;
import com.myhunterxh.company.Member;
import com.myhunterxh.company.Townsfolk;
import com.myhunterxh.mentor.lesson.Coach;
import com.myhunterxh.mentor.lesson.Lesson;
import com.myhunterxh.MyHunterXH;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

/**
 * Alguien del clan, a la vista. Es solo la figura: quién es y qué hace está en {@link com.myhunterxh.company.Clan}, y qué toca ahora lo
 * dice {@link Townsfolk} o, si va contigo, {@link Escort}. No se guarda ni se le puede hacer daño: lo que aguanta yendo contigo se cuenta aparte. La cara la pinta el cliente con su semilla.
 */
public class ClanMemberEntity extends AbstractNenNpc implements Coach {

    private static final EntityDataAccessor<Optional<UUID>> DATA_ID = SynchedEntityData.defineId(ClanMemberEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Long> DATA_SEED = SynchedEntityData.defineId(ClanMemberEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_JOB = SynchedEntityData.defineId(ClanMemberEntity.class, EntityDataSerializers.INT);
    /** La túnica de quien fundó el clan, o nada. */
    private static final EntityDataAccessor<CompoundTag> DATA_ROBE = SynchedEntityData.defineId(ClanMemberEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Lo mira {@code NenNpcModel}; la de verdad la pinta el cliente. */
    private static final ResourceLocation PLAIN = MyHunterXH.id("textures/entity/examiner.png");

    private Lesson lesson;
    private boolean shade;
    private int stuck;
    /** Lo más cerca que ha estado de donde va, y a dónde iba. */
    private double nearest;
    private net.minecraft.world.phys.Vec3 bound = net.minecraft.world.phys.Vec3.ZERO;
    private boolean visits;
    /** Su puesto en el Coliseo, o -1 si es del clan. */
    private int post = -1;
    /** Va con quien fundó el clan, o null. */
    private Escort escort;

    public ClanMemberEntity(EntityType<? extends ClanMemberEntity> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ID, Optional.empty());
        builder.define(DATA_SEED, 0L);
        builder.define(DATA_JOB, 0);
        builder.define(DATA_ROBE, new CompoundTag());
    }

    @Override
    protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); }

    public void dress(Member m) { dress(m, false); }

    /** {@code visitor}: ha venido a ver el clan y aún no es de nadie. */
    public void dress(Member m, boolean visitor) {
        visits = visitor;
        entityData.set(DATA_ID, Optional.of(m.id));
        entityData.set(DATA_SEED, m.seed);
        entityData.set(DATA_JOB, m.job.ordinal());
        setCustomName(m.seed == Huntmaster.SEED ? Component.translatable("clan.myhunterxh.mauro.sign", m.name)
                : visitor ? Component.translatable("clan.myhunterxh.visitor", m.name) : Component.literal(m.name));
    }

    /** Trabaja o mira en el Coliseo: de ahí no se mueve. */
    public void postAt(int post, long seed, Component name, Posture posture) {
        this.post = post;
        entityData.set(DATA_SEED, seed);
        setCustomName(name);
        setPosture(posture);
    }

    public int post() { return post; }

    /** Deja el pueblo: lo que hace a partir de ahora lo dice {@link Escort}. */
    public void escort(Escort with) {
        escort = with;
        setCustomNameVisible(true);
    }

    public boolean isEscort() { return escort != null; }

    /** Se pone esa túnica, o ninguna si está vacía. */
    public void wear(CompoundTag robe) { entityData.set(DATA_ROBE, robe); }

    public CompoundTag robe() { return entityData.get(DATA_ROBE); }

    public boolean visits() { return visits; }

    /** El maestro de bestias, y no alguien del montón. */
    public boolean isMauro() { return entityData.get(DATA_SEED) == Huntmaster.SEED; }

    public UUID memberId() { return entityData.get(DATA_ID).orElse(null); }
    public long seed() { return entityData.get(DATA_SEED); }
    public Job job() { return Job.values()[entityData.get(DATA_JOB)]; }

    @Override
    public ResourceLocation getTextureLocation() { return PLAIN; }

    // ── Lo que toca ───────────────────────────────────────────────────────────

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (escort != null) {
            if (!escort.tick(this)) discard();
            return;
        }
        if (lesson != null || tickCount % 10 != 0) return;
        if (post >= 0) {
            if (!ColiseumCrowd.stays(this)) discard();
            return;
        }
        Townsfolk.Task task = Townsfolk.task(this);
        if (task == null) {
            discard();
            return;
        }
        double dx = task.at().x - getX(), dz = task.at().z - getZ();
        if (dx * dx + dz * dz > 1.2 || Math.abs(task.at().y - getY()) > 1.5) {
            setPosture(Posture.NONE);
            if (getNavigation().isDone() || tickCount % 40 == 0) getNavigation().moveTo(task.at().x, task.at().y, task.at().z, task.pace());
            double left = task.at().distanceToSqr(position());
            if (bound.distanceToSqr(task.at()) > 4 || left < nearest - 1) { // va a otro sitio, o se va acercando
                bound = task.at();
                nearest = left;
                stuck = 0;
            }
            if (++stuck > 24) { // doce segundos sin acercarse: algo le corta el paso
                teleportTo(task.at().x, task.at().y, task.at().z);
                stuck = 0;
            }
            return;
        }
        stuck = 0;
        getNavigation().stop();
        setPosture(task.sits() ? Posture.SIT : Posture.NONE);
        setYRot(task.yaw());
        setYHeadRot(task.yaw());
        yBodyRot = task.yaw();
        if (task.works() && level() instanceof net.minecraft.server.level.ServerLevel level) Townsfolk.act(level, this);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND && lesson == null) {
            triggerAnim("greet");
            if (escort != null && p.isShiftKeyDown() && escort.isOf(p)) Escort.openPack(p);
            else if (post < 0) Clans.talk(p, memberId());
            else ColiseumTravel.greet(p);
        }
        return InteractionResult.SUCCESS;
    }

    // ── Clases ────────────────────────────────────────────────────────────────

    @Override
    public void setLesson(Lesson value) {
        lesson = value;
        if (value != null) setPosture(Posture.NONE);
    }

    @Override
    public void makeShade(Lesson of, AbstractNenNpc real) {
        shade = true;
        lesson = of;
        ClanMemberEntity who = (ClanMemberEntity) real;
        entityData.set(DATA_SEED, who.seed());
        entityData.set(DATA_JOB, who.job().ordinal());
    }

    public boolean isShade() { return shade; }

    @Override
    public boolean isBusy() { return lesson != null; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (escort != null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return source.getEntity() instanceof LivingEntity from && escort.takes(this, from);
        if (lesson != null && source.getEntity() == lesson.player && lesson.hasBegun()) lesson.hit(this);
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean isPushable() { return false; }
}
