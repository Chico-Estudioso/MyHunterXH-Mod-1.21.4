package com.myhunterxh.nameless;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.particle.GlowParticleOptions;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.function.Supplier;

/**
 * Los ecos: quien ya has vencido, en sombra y al nivel del sitio. Son los enemigos con Nen de siempre, siempre a nivel 100, y lo
 * que los hace fuertes es la hondura. No dan experiencia ni botín: dejan ceniza ({@link Ashes}).
 */
public final class Echoes {

    /** Quiénes vuelven, y cuánta vida y golpe tienen comparados con un eco corriente. */
    public enum Kind {
        DELINCUENTE(ModWorldNpcs.DELINCUENTE_NEN, 1.0, 1.0),
        ASESINO(ModWorldNpcs.ASESINO_SUELDO, 0.85, 1.1),
        PURPURA(ModWorldNpcs.CARMESI_PURPURA, 1.0, 1.0),
        RENEGADO(ModWorldNpcs.CAZADOR_RENEGADO, 1.1, 1.1),
        MERCENARIO(ModWorldNpcs.MERCENARIO_ELITE, 1.3, 1.1),
        GUARDIA(ModWorldNpcs.GUARDIA_REAL, 1.4, 1.2),
        CENTINELA(ModWorldNpcs.PORPORA_CENTINELA, 1.5, 1.0),
        ALQUIMISTA(ModWorldNpcs.PORPORA_ALQUIMISTA, 0.9, 0.8),
        ESPECTRO(ModWorldNpcs.PORPORA_ESPECTRO, 0.8, 0.8),
        CONJURADOR(ModWorldNpcs.PORPORA_CONJURADOR, 0.95, 0.8),
        TITIRITERO(ModWorldNpcs.PORPORA_TITIRITERO, 1.1, 1.0),
        VIDENTE(ModWorldNpcs.PORPORA_VIDENTE, 1.2, 1.1);

        private final Supplier<EntityType<WorldNpcEntity>> type;
        final double health, attack;

        Kind(Supplier<EntityType<WorldNpcEntity>> type, double health, double attack) {
            this.type = type;
            this.health = health;
            this.attack = attack;
        }

        public EntityType<WorldNpcEntity> type() { return type.get(); }

        static Kind any(RandomSource random) { return values()[random.nextInt(values().length)]; }
    }

    /** Un atributo de vida no pasa de aquí en Minecraft. */
    private static final double MOST_HEALTH = 1024;
    private static final int NEAREST = 28, SPREAD = 16, TRIES = 5;
    /** Uno de cada tantos grupos lleva un eco mayor. */
    private static final int GREATER = 6;

    private static final String DEPTH = "EchoDepth", GREAT = "EchoGreat";

    private Echoes() {}

    public static boolean isEcho(Entity e) { return e instanceof WorldNpcEntity foe && foe.echo() > 0; }

    public static double health(Kind kind, int depth, boolean greater) {
        NenConfig c = NenConfig.COMMON;
        return Math.min(MOST_HEALTH, c.echoHealth.get() * kind.health * (1 + c.echoHealthGrowth.get() * depth) * (greater ? 2 : 1));
    }

    public static double attack(Kind kind, int depth) {
        NenConfig c = NenConfig.COMMON;
        return c.echoAttack.get() * kind.attack * (1 + c.echoAttackGrowth.get() * Math.min(depth, c.echoAttackCap.get()));
    }

    /** Convierte a uno recién aparecido en un eco de esa hondura. */
    public static void make(WorldNpcEntity foe, Kind kind, int depth, boolean greater) {
        foe.setEcho(greater);
        foe.getPersistentData().putInt(DEPTH, depth);
        foe.getPersistentData().putBoolean(GREAT, greater);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health(kind, depth, greater));
        foe.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(attack(kind, depth));
        foe.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(56);
        if (greater) {
            foe.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.6);
            foe.getAttribute(Attributes.SCALE).setBaseValue(1.3);
        }
        foe.setHealth(foe.getMaxHealth());
        INenCapability cap = NenCapabilityProvider.get(foe);
        cap.setHunterXP(NenProgression.xpForLevel(100));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        smoke(foe, greater ? 40 : 16);
    }

    private static void smoke(LivingEntity foe, int n) {
        if (!(foe.level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, foe.getX(), foe.getY(0.5), foe.getZ(), n, 0.35, 0.6, 0.35, 0.01);
        level.sendParticles(ParticleTypes.ASH, foe.getX(), foe.getY(0.5), foe.getZ(), n * 2, 0.6, 0.8, 0.6, 0.02);
    }

    // ── Aparecer ──────────────────────────────────────────────────────────────

    /** Una vez por segundo con cada jugador que está allí. */
    static void tick(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || !p.isAlive() || StoryEncounters.isFighting(p) || Math.hypot(p.getX(), p.getZ()) < NamelessShape.CALM) return;
        RandomSource random = p.getRandom();
        if (random.nextInt(NenConfig.COMMON.echoSeconds.get()) != 0) return;
        ServerLevel level = p.serverLevel();
        int room = NenConfig.COMMON.echoMost.get() - level.getEntitiesOfClass(WorldNpcEntity.class, p.getBoundingBox().inflate(96), e -> e.echo() > 0).size();
        if (room >= 2) group(p, Math.min(room, 2 + random.nextInt(3)), random.nextInt(GREATER) == 0);
    }

    /** Un grupo a la vista pero sin estar encima. Si no hay dónde estar de pie, esta vez no sale. */
    static void group(ServerPlayer p, int count, boolean greater) {
        ServerLevel level = p.serverLevel();
        RandomSource random = p.getRandom();
        BlockPos middle = null;
        for (int i = 0; i < TRIES && middle == null; i++) {
            double angle = random.nextDouble() * Math.PI * 2, far = NEAREST + random.nextInt(SPREAD);
            middle = ground(level, p.getX() + Math.cos(angle) * far, p.getZ() + Math.sin(angle) * far, p.getY());
        }
        if (middle == null) return;
        int depth = NamelessShape.depthAt(middle.getX(), middle.getZ());
        for (int i = 0; i < count; i++) {
            BlockPos at = i == 0 ? middle : ground(level, middle.getX() + random.nextInt(9) - 4, middle.getZ() + random.nextInt(9) - 4, middle.getY());
            if (at == null) continue;
            Kind kind = Kind.any(random);
            WorldNpcEntity foe = kind.type().spawn(level, at, EntitySpawnReason.EVENT);
            if (foe == null) continue;
            make(foe, kind, depth, greater && i == 0);
            foe.setTarget(p);
        }
        level.playSound(null, middle, ModSounds.vanilla(greater ? "entity.warden.emerge" : "block.respawn_anchor.deplete"), SoundSource.HOSTILE,
                greater ? 0.7F : 0.5F, 0.6F);
    }

    /** Suelo firme cerca de esa altura y fuera de la llegada y de las grietas, o null. */
    private static BlockPos ground(ServerLevel level, double x, double z, double near) {
        BlockPos at = BlockPos.containing(x, near, z);
        if (!level.hasChunkAt(at) || Nameless.shape().occupied(at.getX(), at.getZ(), 8)) return null;
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
        if (Math.abs(top.getY() - near) > 26 || !level.getFluidState(top.below()).isEmpty() || !level.getFluidState(top).isEmpty()) return null;
        return top;
    }

    // ── Caer ──────────────────────────────────────────────────────────────────

    /** Se deshace. Quien lo ha vencido se lleva la ceniza. */
    static void onDown(LivingEntity foe, ServerPlayer killer) {
        boolean greater = foe.getPersistentData().getBoolean(GREAT);
        smoke(foe, greater ? 60 : 24);
        if (killer == null) return;
        NamelessState state = NenCapabilityProvider.get(killer).nameless();
        state.setStreak(state.streak() + 1);
        int counts = state.reach(foe.getPersistentData().getInt(DEPTH));
        Ashes.give(killer, Ashes.withStreak(Ashes.ofEcho(counts, greater), state.streak()));
        if (greater) {
            if (killer.getRandom().nextInt(4) == 0) killer.sendSystemMessage(NamelessTrip.tr("bought", Ashes.card(killer, com.myhunterxh.card.CardRarity.D)));
            ((ServerLevel) foe.level()).sendParticles(new GlowParticleOptions(NenCapabilityProvider.get(foe).getNenType().getColor(), 1.2F),
                    foe.getX(), foe.getY(0.6), foe.getZ(), 30, 0.5, 0.8, 0.5, 0.02);
        }
        if (state.streak() % 25 == 0) killer.sendSystemMessage(NamelessTrip.tr("streak", state.streak()));
        Honors.check(killer);
    }
}
