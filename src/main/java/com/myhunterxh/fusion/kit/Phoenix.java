package com.myhunterxh.fusion.kit;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.fusion.Fusion;
import com.myhunterxh.fusion.Fusions;
import com.myhunterxh.fusion.Job;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.fusion.PairKit;
import com.myhunterxh.fusion.Shot;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.MyHunterXH;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fénix: fuego que da vueltas, que ata y que salta, y lo que se rompió vuelve a estar entero. */
public final class Phoenix extends PairKit {

    private static final int FLAMES = 4, CROWN_TICKS = 120, NOOSE_TICKS = 50, MOST_BLOCKS = 256;
    private static final double REACH = 24;

    private record Lost(LivingEntity who, CompoundTag tag) {}

    private int flames, flamesFor;
    /** Por dónde ha pisado en toda la fusión. */
    private final List<Vec3> trail = new ArrayList<>();
    private final Map<BlockPos, BlockState> broken = new LinkedHashMap<>();
    private final List<Lost> lost = new ArrayList<>();
    private ItemStack worn = ItemStack.EMPTY;
    private boolean mended;

    public Phoenix(Fusion f) { super(f); }

    @Override
    protected boolean press(int slot) {
        return switch (slot) {
            case 0 -> crown();
            case 1 -> noose();
            case 2 -> sparks();
            default -> ember();
        };
    }

    // ── Corona ────────────────────────────────────────────────────────────────

    private boolean crown() {
        if (flames > 0) {
            flames--;
            Shot.ahead(f, 1.3).look("star", 0.9F).toward(() -> aimAt(f.someone(20)), 0.25).life(30).onHit((e, t) -> {
                f.hurt(e, 1.4);
                e.igniteForSeconds(3);
            }).fire();
            f.sound("entity.blaze.shoot", 0.7F, 1.4F);
            f.refresh();
            if (flames == 0) f.stop(crownJob);
            return false; // empieza a recargarse al apagarse la corona
        }
        flames = FLAMES;
        flamesFor = 0;
        for (LivingEntity e : f.near(p.position(), 3.6)) {
            f.hurt(e, 2.0);
            f.pushFrom(e, p.position(), 0.7, 0.25);
            e.igniteForSeconds(3);
        }
        f.ring(p.position(), 3.4, 28, 0.6F);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            show(ParticleTypes.FLAME, p.position().add(Math.cos(a) * 3.2, 0.3, Math.sin(a) * 3.2), 2, 0.1, 0.03);
        }
        f.sound("item.firecharge.use", 1.0F, 0.8F);
        f.run(crownJob);
        return false;
    }

    private final Job crownJob = new Job() {
        @Override
        public boolean tick(int t) {
            flamesFor = t;
            for (int i = 0; i < flames; i++) {
                double a = t * 0.22 + Math.PI * 2 * i / FLAMES;
                Vec3 at = p.position().add(Math.cos(a) * 1.6, 1.0, Math.sin(a) * 1.6);
                show(ParticleTypes.FLAME, at, 2, 0.05, 0.01);
                f.glow(at, 0.5F);
            }
            return t < CROWN_TICKS;
        }

        @Override
        public void close() {
            flames = 0;
            f.rest(0);
        }
    };

    @Nullable
    static Vec3 aimAt(@Nullable LivingEntity e) { return e == null ? null : e.getBoundingBox().getCenter(); }

    // ── Lazo ──────────────────────────────────────────────────────────────────

    private boolean noose() {
        LivingEntity e = f.someone(14);
        if (e == null) {
            f.say("nobody");
            return false;
        }
        double top = e.getY() + 2.6;
        int held = Fusion.lasting(e, NOOSE_TICKS);
        NenControl.bind(e, NOOSE_TICKS);
        f.sound("entity.blaze.burn", 1.0F, 0.7F);
        f.run(t -> {
            if (!e.isAlive()) return false;
            if (t < held && !Fusion.isBoss(e)) {
                f.push(e, new Vec3(0, Math.min(0.3, Math.max(0.0, (top - e.getY()) * 0.25)) + 0.04, 0));
                e.resetFallDistance();
            }
            Vec3 middle = e.getBoundingBox().getCenter();
            if (t % 3 == 0) f.line(p.getEyePosition().add(0, -0.4, 0), middle, 0.25F);
            show(ParticleTypes.FLAME, middle, 2, e.getBbWidth() / 2, 0.01);
            if (t % 10 == 0) f.hurt(e, 0.8);
            return t < NOOSE_TICKS - 9;
        });
        return true;
    }

    // ── Chispas ───────────────────────────────────────────────────────────────

    private boolean sparks() {
        f.repeat(16, t -> {
            if (t % 2 != 0) return;
            Vec3 way = look().add(f.random().nextGaussian() * 0.05, f.random().nextGaussian() * 0.035, f.random().nextGaussian() * 0.05).normalize();
            Shot.from(f, p.getEyePosition().add(way.scale(0.6)).add(0, -0.3, 0), way.scale(1.4)).look("orb", 0.55F).life(18).radius(0.45).onHit((e, n) -> {
                f.hurt(e, 0.8);
                f.pushFrom(e, p.position(), 0.35, 0.12);
                e.igniteForSeconds(2);
            }).fire();
            f.sound("entity.blaze.shoot", 0.4F, 1.6F + f.random().nextFloat() * 0.3F);
        });
        return true;
    }

    // ── Rescoldo ──────────────────────────────────────────────────────────────

    /** Han roto un bloque: se apunta en cada Fénix que lo tenga cerca. */
    public static void broke(LevelAccessor where, BlockPos at, BlockState state) {
        if (!(where instanceof ServerLevel level) || state.isAir()) return;
        for (Phoenix k : Fusions.kits(Phoenix.class)) {
            if (k.level() != level || k.broken.size() >= MOST_BLOCKS || !at.closerToCenterThan(k.p.position(), REACH) || !isPlain(level, at, state)) continue;
            k.broken.putIfAbsent(at.immutable(), state);
        }
    }

    /** Bloques de construir: ni menas, ni bloques de guardar, ni nada que lleve algo dentro. Así no salen cosas de la nada. */
    private static boolean isPlain(ServerLevel level, BlockPos at, BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        float hard = state.getDestroySpeed(level, at);
        return !state.hasBlockEntity() && hard >= 0 && hard <= NenConfig.COMMON.impactMaxBlockHardness.get() && state.isCollisionShapeFullBlock(level, at)
                && !state.is(Tags.Blocks.ORES) && !state.is(Tags.Blocks.STORAGE_BLOCKS) && !id.getPath().contains("ore") && !id.getNamespace().equals(MyHunterXH.MOD_ID);
    }

    /** Ha muerto alguien: si era la mascota de un Fénix que está cerca, puede volver. */
    public static void died(LivingEntity who) {
        if (!(who instanceof TamableAnimal pet) || pet.getOwnerUUID() == null || pet.level().isClientSide()) return;
        for (Phoenix k : Fusions.kits(Phoenix.class)) {
            if (k.level() != pet.level() || !pet.getOwnerUUID().equals(k.p.getUUID()) || pet.distanceTo(k.p) > REACH) continue;
            CompoundTag tag = new CompoundTag();
            if (pet.saveAsPassenger(tag)) k.lost.add(new Lost(pet, tag));
        }
    }

    /** Se le ha roto un objeto a quien lleva al Fénix. */
    public static void wornOut(ServerPlayer p, ItemStack was) {
        for (Phoenix k : Fusions.kits(Phoenix.class)) if (k.p == p && was.isDamageableItem()) k.worn = was.copyWithCount(1);
    }

    private boolean ember() {
        boolean any = mendBlocks() | reviveLost() | mendItem();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), this::isMine)) {
            if (e.getHealth() >= e.getMaxHealth()) continue;
            e.heal(e.getMaxHealth() * 0.25F);
            e.clearFire();
            show(ParticleTypes.HEART, e.getEyePosition(), 3, 0.4, 0);
            any = true;
        }
        if (!any) {
            f.say("whole");
            return false;
        }
        f.ring(p.position(), 4, 32, 0.8F);
        show(ParticleTypes.SMALL_FLAME, p.position().add(0, 1, 0), 60, 2.5, 0.02);
        f.sound("block.fire.extinguish", 0.6F, 0.6F);
        f.sound("block.amethyst_block.chime", 1.0F, 0.9F);
        return true;
    }

    /** Tú, los tuyos y quien esté cerca y no se esté pegando contigo. */
    private boolean isMine(LivingEntity e) {
        return Aim.friend(p, e) || e instanceof Player && e.getLastHurtByMob() != p && p.getLastHurtByMob() != e;
    }

    private boolean mendBlocks() {
        int done = 0;
        for (Map.Entry<BlockPos, BlockState> was : broken.entrySet()) {
            BlockPos at = was.getKey();
            BlockState state = was.getValue();
            if (!level().getBlockState(at).canBeReplaced() || !level().mayInteract(p, at) || !level().isUnobstructed(state, at, net.minecraft.world.phys.shapes.CollisionContext.empty())) continue;
            takeBack(state.getBlock().asItem(), at);
            level().setBlockAndUpdate(at, state);
            if (done++ % 4 == 0) show(ParticleTypes.FLAME, Vec3.atCenterOf(at), 4, 0.4, 0.01);
        }
        broken.clear();
        return done > 0;
    }

    /** Lo que soltó al romperse vuelve a estar en su sitio: del suelo o, si ya lo recogió, de su mochila. */
    private void takeBack(Item item, BlockPos at) {
        for (ItemEntity drop : level().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(6), i -> i.getItem().is(item))) {
            drop.getItem().shrink(1);
            if (drop.getItem().isEmpty()) drop.discard();
            else drop.setItem(drop.getItem().copy());
            return;
        }
        if (!p.isCreative()) p.getInventory().clearOrCountMatchingItems(s -> s.is(item), 1, p.inventoryMenu.getCraftSlots());
    }

    private boolean reviveLost() {
        boolean any = false;
        for (Lost l : lost) {
            if (l.who.isAlive()) continue;
            if (!(EntityType.loadEntityRecursive(l.tag, level(), EntitySpawnReason.MOB_SUMMONED, e -> e) instanceof TamableAnimal pet)) continue;
            // Lo que llevara puesto ya ha caído al suelo.
            for (EquipmentSlot s : EquipmentSlot.values()) pet.setItemSlot(s, ItemStack.EMPTY);
            pet.setHealth(pet.getMaxHealth() * 0.5F);
            pet.deathTime = 0;
            pet.clearFire();
            pet.setUUID(java.util.UUID.randomUUID());
            pet.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
            level().addFreshEntity(pet);
            show(ParticleTypes.FLAME, pet.position().add(0, 0.5, 0), 20, 0.4, 0.03);
            any = true;
        }
        lost.clear();
        return any;
    }

    /** Lo último que se le ha roto, casi gastado; o un arreglo a lo que lleva en la mano, una vez por fusión. */
    private boolean mendItem() {
        if (!worn.isEmpty()) {
            worn.setDamageValue(worn.getMaxDamage() * 3 / 4);
            if (!p.getInventory().add(worn)) p.drop(worn, false);
            worn = ItemStack.EMPTY;
            return true;
        }
        ItemStack held = p.getMainHandItem();
        if (mended || !held.isDamaged()) return false;
        mended = true;
        held.setDamageValue(Math.max(0, held.getDamageValue() - held.getMaxDamage() * 15 / 100));
        return true;
    }

    // ── Remate: arde lo que ha pisado ─────────────────────────────────────────

    @Override
    protected int finish() {
        if (trail.isEmpty()) return 0;
        List<Vec3> burning = List.copyOf(trail);
        f.sound("entity.blaze.death", 1.2F, 0.6F);
        f.run(t -> {
            for (int i = t % 3; i < burning.size(); i += 3) show(ParticleTypes.FLAME, burning.get(i).add(0, 0.2, 0), 3, 0.5, 0.03);
            if (t % 15 != 10) return t < 95;
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48), x -> x.isAlive() && !x.isSpectator() && !Aim.friend(p, x))) {
                if (burning.stream().noneMatch(at -> e.getBoundingBox().distanceToSqr(at) < 4)) continue;
                f.hurt(e, 3.5);
                e.igniteForSeconds(4);
                show(ParticleTypes.LAVA, e.position().add(0, 0.5, 0), 6, 0.3, 0);
            }
            return t < 95;
        });
        return 100;
    }

    @Override
    protected void tick() {
        if (f.age() % 4 != 0 || !p.onGround() || f.isFinishing()) return;
        Vec3 at = p.position();
        if (trail.size() < 240 && (trail.isEmpty() || trail.stream().noneMatch(was -> was.distanceToSqr(at) < 2))) trail.add(at);
        if (f.age() % 20 == 0) for (Vec3 was : trail) if (was.distanceToSqr(at) < 400) show(ParticleTypes.SMALL_FLAME, was.add(0, 0.05, 0), 1, 0.2, 0);
    }

    @Override
    protected float open(int slot) { return slot == 0 && flames > 0 ? 1 - flamesFor / (float) CROWN_TICKS : 0; }

    @Override
    protected int count(int slot) { return slot == 0 ? flames : slot == Pair.POWER ? Math.min(99, broken.size()) : 0; }
}
