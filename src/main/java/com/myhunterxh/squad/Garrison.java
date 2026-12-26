package com.myhunterxh.squad;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.MafiaBossEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.happening.Talk;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.OpenGroundPacket;
import com.myhunterxh.party.Parties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * La gente que guarda un sitio grande. A quien no conocen le piden que pague; a quien es de los suyos lo dejan pasar y le ayudan, y contra
 * quien está a malas van en cuanto lo ven. También se puede entrar sin que nadie se entere.
 */
public final class Garrison extends Band implements Ground {

    /** Ticks en los que otro golpe ya no cuenta como el mismo, y en los que se olvida el primero. */
    private static final int SAME_BLOW = 15, FORGIVEN = 200;

    private final Layout layout;
    private final Memory memory;
    private final Runnable save;
    private final Stash stash;
    private final Map<UUID, Stance> stances = new HashMap<>();
    /** Los ticks que lleva dentro sin permiso quien ya ha sido visto. */
    private final Map<UUID, Integer> trespass = new HashMap<>();
    private final Map<UUID, Long> slips = new HashMap<>();
    /** A quién se le ha dicho ya lo del peaje, y a quién que ese cofre no es suyo. */
    private final Set<UUID> asked = new HashSet<>(), warned = new HashSet<>();

    Garrison(ServerLevel level, Layout layout, Memory memory, int tier, Runnable save) {
        super(level);
        this.layout = layout;
        this.memory = memory;
        this.save = save;
        stash = new Stash(level);
        stash.chest = layout.chest();
        stash.veiled = layout.veiled();
        stash.taken = memory.taken;
        stash.shown = memory.shown;
        RandomSource random = RandomSource.create(layout.center().asLong() ^ memory.turn * 341873128712L);
        random.nextLong();
        for (Layout.Post post : layout.posts()) soldiers.add(new Soldier(post.role(), post.zone(), post.at(), memory.holder.pick(post.role(), layout.place(), tier, random), post.look()));
        for (int i : memory.down) if (i < soldiers.size()) soldiers.get(i).down = true;
    }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    @Override public Layout layout() { return layout; }
    @Override public BlockPos at() { return layout.center(); }
    @Override boolean isInReach(Soldier s, Entity e) { return layout.farFrom(e) < NenConfig.COMMON.groundLeash.get(); }
    @Override boolean isFoe(Player p) { return stance(p) == Stance.FOE; }
    public Faction holder() { return memory.holder; }
    public boolean isWon() { return memory.won; }

    /** Lo que piensan de él. Quien va con alguien a malas está a malas también, mientras vayan juntos. */
    public Stance stance(Player p) {
        return p instanceof ServerPlayer sp ? stances.computeIfAbsent(p.getUUID(), id -> own(sp) != Stance.FOE && Parties.near(sp, 48).stream().anyMatch(o -> own(o) == Stance.FOE) ? Stance.FOE : own(sp)) : Stance.STRANGER;
    }

    private Stance own(ServerPlayer p) {
        if (memory.foes.contains(p.getUUID())) return Stance.FOE;
        Stance known = opinion(memory.holder, NenCapabilityProvider.get(p));
        return known == Stance.STRANGER && memory.paid.contains(p.getUUID()) ? Stance.PAID : known;
    }

    /** Lo que piensan de alguien antes de que haya hecho nada aquí. El aval del Corredor cuenta más que la mala fama con la que se empieza. */
    public static Stance opinion(Faction holder, INenCapability cap) {
        if (!holder.listens()) return Stance.FOE;
        int known = holder.reputation(cap);
        if (known >= NenConfig.COMMON.groundFriend.get() || holder.vouches(cap)) return Stance.FRIEND;
        return known <= NenConfig.COMMON.groundFoe.get() ? Stance.FOE : Stance.STRANGER;
    }

    /** Lo que piden por pasar: parte de lo que te pagan a ti por un encargo. */
    public static int toll(INenCapability cap) { return Math.max(1, (int) Math.round(Missions.pay(cap, "caza", "").jenny() * NenConfig.COMMON.groundToll.get())); }

    private void changed() {
        memory.taken = stash.taken;
        memory.shown = stash.shown;
        stances.clear();
        save.run();
    }

    // ── Un tick ───────────────────────────────────────────────────────────────

    @Override
    public boolean tick() {
        long time = level.getGameTime();
        // A quien se ha quedado en un trozo sin cargar se le vuelve a poner al volver.
        for (Soldier s : soldiers) if (!s.down && s.npc != null && s.npc.isRemoved() && s.npc.getRemovalReason() != Entity.RemovalReason.KILLED) s.npc = null;
        if (time % 20 == 0) {
            ServerPlayer near = Grounds.nearest(level, layout);
            double far = near == null ? Double.MAX_VALUE : layout.farFrom(near);
            if (far > NenConfig.COMMON.groundSee.get() + 24 || level.getDifficulty() == Difficulty.PEACEFUL) {
                clean();
                return false;
            }
            if (far <= NenConfig.COMMON.groundSee.get()) post(near);
        }
        leave();
        if (time % 10 == 0) {
            if (stash.shimmer(level::setBlockAndUpdate, this::value) != null) changed();
            stances.clear();
        }
        if (memory.won) return true;
        if (time % 10 == 0) {
            gate();
            help();
        }
        fight(time);
        if (!soldiers.isEmpty() && soldiers.stream().allMatch(s -> s.down)) won();
        return true;
    }

    /** Pone a los que falten, si su sitio ya se mueve. */
    private void post(ServerPlayer near) {
        boolean all = true;
        for (Soldier s : soldiers) {
            if (s.down || s.npc != null) continue;
            if (level.isPositionEntityTicking(s.spot)) spawn(s, near, layout.place().id);
            else all = false;
        }
        if (!all || memory.worth >= 0) return;
        memory.worth = worth(verdict(near));
        stash.mend(layout.chestState());
    }

    private double value(ServerPlayer p) { return memory.worth < 0 ? 1.0 : worthFor(p, memory.worth); }

    // ── Paso o no paso ────────────────────────────────────────────────────────

    private @Nullable Soldier sees(ServerPlayer p) {
        for (Soldier s : soldiers) if (s.stands() && notices(s, p)) return s;
        return null;
    }

    /** A quien no conocen: fuera le piden que pague, y dentro le dan unos segundos para irse. Si nadie lo ve, nadie dice nada. */
    private void gate() {
        for (ServerPlayer p : level.players()) {
            UUID id = p.getUUID();
            if (stance(p) != Stance.STRANGER || layout.farFrom(p) > 24) {
                trespass.remove(id);
                continue;
            }
            boolean in = layout.isInside(p);
            if (!in) trespass.remove(id);
            Soldier by = sees(p);
            if (by == null) continue;
            if (!in) {
                if (asked.add(id)) say(p, by, "ask", toll(NenCapabilityProvider.get(p)));
                continue;
            }
            int grace = NenConfig.COMMON.groundGrace.get(), been = trespass.merge(id, 10, Integer::sum);
            if (been == 10) {
                say(p, by, "warn", grace);
                p.playNotifySound(ModSounds.vanilla("entity.vindicator.ambient"), SoundSource.HOSTILE, 0.8F, 0.9F);
            } else if (been > grace * 20) offend(p);
        }
    }

    private void say(ServerPlayer p, Soldier by, String key, Object... args) {
        if (by.npc != null) by.npc.getLookControl().setLookAt(p);
        p.sendSystemMessage(tr("say", memory.holder.label(), tr(key, args)));
    }

    /** Desde ahora van a por él, y se sabrá. */
    private void offend(ServerPlayer p) {
        if (!memory.foes.add(p.getUUID())) return;
        trespass.remove(p.getUUID());
        INenCapability cap = NenCapabilityProvider.get(p);
        memory.holder.shift(cap, -NenConfig.COMMON.groundAnger.get());
        NenCapabilityProvider.sync(p);
        p.sendSystemMessage(tr("offended", memory.holder.label()));
        changed();
    }

    /** Un golpe suelto se perdona: con un Hatsu es fácil dar a quien no quieres. */
    @Override
    boolean struck(ServerPlayer p) {
        if (stance(p) == Stance.FOE) return true;
        long now = level.getGameTime(), first = slips.getOrDefault(p.getUUID(), -FORGIVEN - 1L);
        if (now - first > FORGIVEN) {
            slips.put(p.getUUID(), now);
            p.displayClientMessage(tr("careful"), true);
            return false;
        }
        if (now - first < SAME_BLOW) return false;
        offend(p);
        return true;
    }

    @Override
    void lost(Soldier s) {
        memory.down.add(soldiers.indexOf(s));
        if (s.npc != null && !s.npc.isAlive() && s.npc.getLastHurtByMob() instanceof ServerPlayer p && stance(p) != Stance.FOE) offend(p);
        changed();
    }

    /** A uno de los suyos le echan una mano contra lo que le esté pegando. */
    private void help() {
        for (ServerPlayer p : level.players()) {
            if (layout.farFrom(p) > 16 || stance(p) != Stance.FRIEND) continue;
            LivingEntity by = p.getLastHurtByMob();
            if (by == null || !by.isAlive() || by instanceof Player || of(by) != null || p.tickCount - p.getLastHurtByMobTimestamp() > 100) continue;
            for (Soldier s : soldiers) if (s.stands() && s.npc.getTarget() == null && s.npc.distanceTo(by) < 20) wake(s, by);
        }
    }

    // ── Hablar con ellos ──────────────────────────────────────────────────────

    /** Le ha hablado a uno. Devuelve false si no hay nada que decir. */
    boolean talk(ServerPlayer p, WorldNpcEntity npc) {
        Stance stance = stance(p);
        // Quien manda en una familia tiene lo suyo que ofrecer.
        if (memory.won || stance == Stance.FOE || npc.getTarget() != null || of(npc) == null || npc instanceof MafiaBossEntity && memory.holder.vouches(NenCapabilityProvider.get(p))) return false;
        npc.getLookControl().setLookAt(p);
        INenCapability cap = NenCapabilityProvider.get(p);
        PacketDistributor.sendToPlayer(p, new OpenGroundPacket(npc.getId(), layout.place(), memory.holder, stance, toll(cap), cap.getJenny(), memory.holder.reputation(cap), memory.gifted.contains(p.getUUID())));
        return true;
    }

    /** Lo que ha elegido en su pantalla. */
    void answer(ServerPlayer p, WorldNpcEntity npc, String action) {
        Stance stance = stance(p);
        INenCapability cap = NenCapabilityProvider.get(p);
        if (action.equals("pay") && stance == Stance.STRANGER) {
            int price = toll(cap);
            if (cap.getJenny() < price) {
                p.displayClientMessage(tr("poor"), true);
                return;
            }
            cap.addJenny(-price);
            memory.paid.add(p.getUUID());
            for (ServerPlayer o : Parties.near(p, 48)) memory.paid.add(o.getUUID());
            p.playNotifySound(ModSounds.vanilla("entity.villager.yes"), SoundSource.NEUTRAL, 0.8F, 0.9F);
            changed();
        } else if (action.equals("rest") && stance == Stance.FRIEND && memory.gifted.add(p.getUUID())) {
            for (ItemStack stack : Spoils.roll(Spoil.SMALL, NenConfig.COMMON.groundGift.get(), cap, level.random)) p.getInventory().placeItemBackInInventory(stack);
            p.setHealth(p.getMaxHealth());
            p.getFoodData().eat(20, 1.0F);
            cap.setCurrentAura(cap.getMaxAura());
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY(1), p.getZ(), 10, 0.5, 0.5, 0.5, 0);
            p.playNotifySound(ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.5F, 1.4F);
            changed();
        } else return;
        NenCapabilityProvider.sync(p);
        talk(p, npc);
    }

    // ── Lo que guardan ────────────────────────────────────────────────────────

    @Override
    public boolean opens(ServerPlayer p, BlockPos pos) {
        boolean waiting = stash.isWaiting(pos);
        if (!waiting && !stash.isFound(pos)) return false;
        if (!memory.won && stance(p) != Stance.FOE && sees(p) != null) {
            if (warned.add(p.getUUID())) {
                p.displayClientMessage(tr("not_yours"), true);
                return true;
            }
            offend(p);
        }
        if (!waiting) return false;
        boolean guarded = soldiers.stream().anyMatch(s -> s.stands() && s.spot.closerThan(pos, 20));
        stash.fill(p, layout.place().spoil, value(p) * (guarded ? NenConfig.COMMON.squadStolen.get() : 1.0));
        if (guarded) p.displayClientMessage(tr("stolen"), true);
        changed();
        return false;
    }

    private void won() {
        memory.won = true;
        stash.mend(layout.chestState());
        if (stash.chest != null) {
            Vec3 c = Vec3.atCenterOf(stash.chest);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 0.5, c.z, 12, 0.4, 0.3, 0.4, 0);
        }
        for (ServerPlayer p : level.players()) {
            if (layout.farFrom(p) > 48) continue;
            p.sendSystemMessage(tr("won", layout.place().label()));
            p.playNotifySound(ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.6F, 1.0F);
            if (own(p) != Stance.FOE) continue;
            memory.holder.beaten(NenCapabilityProvider.get(p), NenConfig.COMMON.groundFame.get());
            Happenings.say(p, memory.holder == Faction.BANDITS || memory.holder == Faction.FAMILY ? Talk.Word.GOOD : Talk.Word.BAD);
            NenCapabilityProvider.sync(p);
        }
        changed();
    }

    @Override public void clean() { dismiss(); }

    static Component tr(String key, Object... args) { return Component.translatable("ground.myhunterxh." + key, args); }
}
