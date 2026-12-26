package com.myhunterxh.story.palace;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.PalacePlan;
import com.myhunterxh.entity.AbstractNenNpc.Posture;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.AuraEye;
import com.myhunterxh.particle.WaveParticleOptions;
import com.myhunterxh.story.Speech;
import com.myhunterxh.story.StoryEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * El combate contra el Primero. No se puede ganar, y el jugador conserva el control todo el rato: primero se deja
 * pegar sentado, después se levanta y da tres golpes, con tiempo para curarse entre uno y otro. El tercero no mata:
 * ahí empieza el renacer.
 */
final class PrimeroEncounter extends StoryEncounter {

    /** Segundos mínimos sentado, aunque le peguen deprisa: hay que darse cuenta de que no baja. */
    private static final int MIN_PATIENCE = 10;
    /** Dos golpes más seguidos que esto cuentan como uno. */
    private static final int HIT_GAP = 8;
    /** Lo que tarda en caer cada golpe desde que aparece delante. */
    private static final int WINDUP = 14;
    /** Vida que deja cada golpe, en parte de la que se tenga (y como mucho de la máxima). */
    private static final float[] LEFT = {0.5F, 0.25F, 0.0F};

    private enum Phase { TALK, SEATED, RISING, REST, WINDUP }

    private final Map<String, Integer> usesBefore = new HashMap<>();
    private WorldNpcEntity first;
    private Phase phase = Phase.TALK;
    private int since;
    private int hits;
    private int lastHit = -100;
    private int blows;
    private boolean fallen;
    private boolean saidKo, saidOwn, saidNodes;
    private String ownHatsu = "";

    PrimeroEncounter(ServerPlayer p, BlockPos center) {
        super(p, center, "§f???", BossEvent.BossBarColor.WHITE);
    }

    @Override
    protected boolean takesCompany() { return false; } // es cosa de una sola persona

    @Override
    protected void begin(ServerPlayer p) {
        IslandSite site = IslandSite.PALACIO;
        BlockPos seat = new BlockPos(site.x, site.floor + PalacePlan.SEAT_Y, site.z + PalacePlan.SEAT_Z);
        first = foe(p, ModWorldNpcs.EL_PRIMERO.get(), seat, "§f???");
        if (first == null) {
            lose(p, "");
            return;
        }
        first.setNoAi(true);
        first.moveTo(seat.getX() + 0.5, seat.getY(), seat.getZ() + 0.9, 0.0F, 0.0F);
        first.setYHeadRot(0.0F);
        first.setPosture(Posture.SIT);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.getCustomHatsus().keySet().forEach(id -> usesBefore.put(id, cap.getAbilityUsage(id)));

        scene(p, List.of(
                PalaceStory.scene("Una sala enorme y vacía. Alguien está sentado en los escalones, no en el trono."),
                PalaceStory.first("Has tardado. Lo solté hace mucho para ver quién me lo traía."),
                PalaceStory.first("Ladrones, reyes, hormigas. Todos lo usaron para ser más. Tú también. No pasa nada."),
                PalaceStory.first("Enséñame lo que has construido.")), () -> {
            PalaceStory.read(p, first);
            title("§fEl Primero");
            first.setCustomName(Component.literal("§fEl Primero"));
            enter(Phase.SEATED);
            p.displayClientMessage(Component.literal("§fAtácale con todo lo que tengas"), true);
        });
    }

    private void enter(Phase next) {
        phase = next;
        since = ticks();
    }

    @Override
    protected void tick(ServerPlayer p) {
        if (fallen) {
            win(p);
            return;
        }
        int now = ticks() - since;
        if (ticks() % 5 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, first.getX(), first.getY(0.5), first.getZ(), 2, 0.5, 0.8, 0.5, 0.01);
        }
        switch (phase) {
            case SEATED -> {
                comment(p);
                // Hasta que no se da cuenta de que no le hace nada, sigue mirando.
                boolean enough = now >= NenConfig.COMMON.firstPatienceSeconds.get() * 20
                        || hits >= NenConfig.COMMON.firstPatienceHits.get() && now >= MIN_PATIENCE * 20;
                if (enough) rise(p);
            }
            case REST -> {
                face(p);
                if (now >= NenConfig.COMMON.firstRestSeconds.get() * 20) approach(p);
            }
            case WINDUP -> {
                face(p);
                if (now >= WINDUP) strike(p);
            }
            default -> { }
        }
    }

    // ── Fase 1: sentado ───────────────────────────────────────────────────────

    @Override
    protected float damageToFoe(WorldNpcEntity foe, DamageSource source, float amount) {
        if (phase == Phase.SEATED && source.getEntity() instanceof ServerPlayer p && ticks() - lastHit >= HIT_GAP) {
            lastHit = ticks();
            hits++;
            level.sendParticles(ParticleTypes.WHITE_ASH, foe.getX(), foe.getY(0.6), foe.getZ(), 12, 0.3, 0.4, 0.3, 0);
            if (hits == 3) p.displayClientMessage(Component.literal("§7Tus golpes conectan. Su vida no baja."), true);
        }
        return 0.0F;
    }

    /** Comenta lo que hace el jugador, una vez cada cosa. */
    private void comment(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        // El golpe de Ko pone su recarga en ese mismo instante.
        int koRest = cap.getKoCooldownTicks();
        if (!saidKo && ticks() - lastHit <= 1 && koRest > NenConfig.COMMON.koCooldownTicks.get() - 5) {
            saidKo = true;
            say(p, "Todo en un punto. Valiente. Y pequeño.");
        }
        for (String id : cap.getCustomHatsus().keySet()) {
            int uses = cap.getAbilityUsage(id);
            if (uses > usesBefore.getOrDefault(id, 0)) {
                usesBefore.put(id, uses);
                ownHatsu = id;
                if (!saidOwn) {
                    saidOwn = true;
                    say(p, "Este es tuyo. De verdad tuyo. Guárdalo bien.");
                }
            }
        }
        if (!saidNodes && AuraEye.isOpen(cap)) {
            saidNodes = true;
            say(p, "Eso ya era mío.");
        }
    }

    private static void say(ServerPlayer p, String line) {
        Speech.tell(p, PalaceStory.first(line));
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 0.6F);
    }

    // ── Fase 2: de pie ────────────────────────────────────────────────────────

    private void rise(ServerPlayer p) {
        enter(Phase.RISING);
        first.setPosture(Posture.NONE);
        level.playSound(null, first.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.sendParticles(new WaveParticleOptions(0xFFFFFF, 14.0F, true), first.getX(), first.getY() + 0.1, first.getZ(), 1, 0, 0, 0, 0);
        scene(p, List.of(PalaceStory.scene("Se levanta."), PalaceStory.first("Ahora yo.")), () -> approach(p));
    }

    /** Desaparece y vuelve a aparecer delante del jugador. */
    private void approach(ServerPlayer p) {
        Vec3 from = first.position();
        Vec3 to = beside(p);
        level.sendParticles(ParticleTypes.END_ROD, from.x, from.y + 1, from.z, 30, 0.2, 0.6, 0.2, 0.05);
        first.moveTo(to.x, to.y, to.z, first.getYRot(), 0.0F);
        level.sendParticles(ParticleTypes.END_ROD, to.x, to.y + 1, to.z, 30, 0.2, 0.6, 0.2, 0.05);
        level.playSound(null, first.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
        face(p);
        first.triggerAnim("cast");
        enter(Phase.WINDUP);
    }

    /** Un sitio libre a un paso del jugador, mejor delante de él; si no cabe en ninguno, donde ya está. */
    private Vec3 beside(ServerPlayer p) {
        for (int turn : new int[]{0, 45, -45, 90, -90, 135, -135, 180}) {
            Vec3 dir = Vec3.directionFromRotation(0.0F, p.getYRot() + turn);
            Vec3 spot = p.position().add(dir.scale(1.8));
            if (level.noCollision(first, first.getDimensions(first.getPose()).makeBoundingBox(spot))) return spot;
        }
        return first.position();
    }

    private void face(LivingEntity to) {
        Vec3 d = to.position().subtract(first.position());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        first.setYRot(yaw);
        first.setYBodyRot(yaw);
        first.setYHeadRot(yaw);
    }

    private void strike(ServerPlayer p) {
        float left = LEFT[blows++];
        first.triggerAnim("attack");
        level.broadcastDamageEvent(p, level.damageSources().mobAttack(first));
        Vec3 push = p.position().subtract(first.position()).multiply(1, 0, 1).normalize();
        p.setDeltaMovement(push.x * 1.6, 0.45, push.z * 1.6);
        p.hurtMarked = true;
        level.sendParticles(new WaveParticleOptions(0xFFFFFF, 5.0F, true), p.getX(), p.getY() + 0.1, p.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 1.5F, 0.7F);
        p.setHealth(Math.max(1.0F, Math.min(p.getHealth(), p.getMaxHealth() * left)));
        if (blows >= LEFT.length) {
            win(p);
            return;
        }
        p.displayClientMessage(Component.literal(blows == 1 ? "§fTe deja respirar. Cúrate."
                : "§fOtra vez. No parece tener prisa."), true);
        enter(Phase.REST);
    }

    /** Caiga por lo que caiga, aquí no se muere: es el tercer golpe. */
    @Override
    protected boolean savesPlayer(ServerPlayer p) {
        fallen = true;
        return true;
    }

    /** La barra no baja: es lo que hay que ver. */
    @Override
    protected float progress() { return 1.0F; }

    @Override
    protected void onWin(ServerPlayer p) {
        PalaceStory.fall(p, ownHatsu);
    }
}
