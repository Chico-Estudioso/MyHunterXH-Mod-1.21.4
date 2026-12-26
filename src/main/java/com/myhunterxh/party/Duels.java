package com.myhunterxh.party;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.Dust;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.Sparring;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Un duelo entre dos personas: cuenta atrás, un círculo y nadie muere. No da nada: es para probarse. */
public final class Duels {

    private static final int COUNTDOWN = 60;

    private static final class Duel {
        final ServerPlayer a, b;
        final Vec3 center;
        final float healthA, healthB;
        int ticks;

        Duel(ServerPlayer a, ServerPlayer b) {
            this.a = a;
            this.b = b;
            this.center = a.position().add(b.position()).scale(0.5);
            this.healthA = a.getHealth();
            this.healthB = b.getHealth();
        }

        ServerPlayer other(ServerPlayer p) { return p == a ? b : a; }
        float before(ServerPlayer p) { return p == a ? healthA : healthB; }
        boolean isOn() { return ticks >= COUNTDOWN; }
    }

    private record Challenge(UUID from, long until) {}

    private static final Map<UUID, Duel> BY = new HashMap<>();
    private static final Map<UUID, Challenge> ASKED = new HashMap<>();

    private Duels() {}

    private static Component tr(String key, Object... args) { return Component.translatable("duel.myhunterxh." + key, args); }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    public static boolean isDueling(ServerPlayer p) { return BY.containsKey(p.getUUID()); }

    /** ¿Se están peleando estos dos entre sí? */
    static boolean between(ServerPlayer a, ServerPlayer b) {
        Duel d = BY.get(a.getUUID());
        return d != null && d == BY.get(b.getUUID());
    }

    /** ¿Puede {@code from} hacerle daño a {@code to}? Null: no es asunto de ningún duelo. */
    static @Nullable Boolean allows(ServerPlayer from, ServerPlayer to) {
        Duel mine = BY.get(from.getUUID()), his = BY.get(to.getUUID());
        if (mine == null && his == null) return null;
        return mine == his && mine.isOn();
    }

    // ── Retar ─────────────────────────────────────────────────────────────────

    /** Por qué no pueden pelear ahora, o null. */
    private static @Nullable Component refusal(ServerPlayer a, ServerPlayer b) {
        if (a == b) return tr("self");
        if (!a.server.isPvpAllowed()) return tr("no_pvp");
        if (a.level() != b.level() || a.distanceTo(b) > NenConfig.COMMON.duelRadius.get()) return tr("far", b.getName());
        for (ServerPlayer p : List.of(a, b)) {
            if (isDueling(p) || !p.isAlive() || p.isCreative() || p.isSpectator() || Sparring.isSparring(p) || BossArena.isInFight(p.getUUID()) || StoryEncounters.isFighting(p)) {
                return tr("busy", p.getName());
            }
        }
        return null;
    }

    /** Devuelve lo que se le dice a quien reta. */
    public static Component challenge(ServerPlayer from, ServerPlayer to) {
        Component no = refusal(from, to);
        if (no != null) return no;
        ASKED.put(to.getUUID(), new Challenge(from.getUUID(), from.server.getTickCount() + NenConfig.COMMON.partyInviteSeconds.get() * 20L));
        Component button = tr("accept").copy().withStyle(s -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/nenduel accept"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, tr("accept.hint"))));
        to.sendSystemMessage(tr("challenge_received", from.getName()).copy().append(" ").append(button));
        return tr("challenge_sent", to.getName());
    }

    /** Devuelve lo que se le dice a quien acepta, o null si empieza. */
    public static @Nullable Component accept(ServerPlayer p) {
        Challenge asked = ASKED.remove(p.getUUID());
        if (asked == null || asked.until < p.server.getTickCount()) return tr("none_pending");
        ServerPlayer from = p.server.getPlayerList().getPlayer(asked.from);
        if (from == null) return tr("challenger_offline");
        Component no = refusal(p, from);
        if (no != null) return no;
        Duel d = new Duel(from, p);
        for (ServerPlayer each : List.of(from, p)) {
            BY.put(each.getUUID(), d);
            each.sendSystemMessage(tr("accepted", d.other(each).getName(), Math.round(NenConfig.COMMON.duelRadius.get())));
        }
        return null;
    }

    // ── Pelear ────────────────────────────────────────────────────────────────

    static void tick() {
        for (Duel d : Set.copyOf(BY.values())) step(d);
    }

    private static void step(Duel d) {
        for (ServerPlayer p : List.of(d.a, d.b)) {
            if (p.hasDisconnected() || p.isRemoved() || p.level() != d.other(p).level()) {
                end(d, d.other(p), "gone");
                return;
            }
        }
        if (d.ticks <= COUNTDOWN && d.ticks % 20 == 0) {
            boolean go = d.ticks == COUNTDOWN;
            Component text = go ? tr("go").copy().withStyle(ChatFormatting.GOLD) : Component.literal("" + (COUNTDOWN - d.ticks) / 20);
            for (ServerPlayer p : List.of(d.a, d.b)) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 18, 6));
                p.connection.send(new ClientboundSetTitleTextPacket(text));
                p.playNotifySound(go ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.7F, go ? 1.4F : 1.0F);
            }
        }
        d.ticks++;
        double radius = NenConfig.COMMON.duelRadius.get();
        if (d.ticks % 10 == 0) ring(d, radius);
        if (!d.isOn()) return;
        for (ServerPlayer p : List.of(d.a, d.b)) {
            if (p.position().subtract(d.center).horizontalDistance() > radius) {
                end(d, d.other(p), "out");
                return;
            }
        }
        if (d.ticks > NenConfig.COMMON.duelMaxSeconds.get() * 20) end(d, null, "tie");
    }

    private static void ring(Duel d, double radius) {
        ServerLevel level = d.a.serverLevel();
        int points = (int) (radius * 3);
        for (int i = 0; i < points; i++) {
            double turn = Math.PI * 2 * i / points;
            for (ServerPlayer p : List.of(d.a, d.b)) {
                level.sendParticles(p, Dust.of(NenCapabilityProvider.get(d.other(p)).auraColor(), 1.4F), true, d.center.x + Math.cos(turn) * radius, p.getY() + 0.3, d.center.z + Math.sin(turn) * radius,
                        1, 0, 0.3, 0, 0);
            }
        }
    }

    /** Un golpe mortal en un duelo no mata: lo acaba. True si era uno. */
    static boolean falls(ServerPlayer p) {
        Duel d = BY.get(p.getUUID());
        if (d == null) return false;
        end(d, d.other(p), "down");
        return true;
    }

    private static void end(Duel d, @Nullable ServerPlayer winner, String how) {
        for (ServerPlayer p : List.of(d.a, d.b)) {
            BY.remove(p.getUUID(), d);
            if (p.hasDisconnected() || p.isRemoved()) continue;
            for (MobEffectInstance e : List.copyOf(p.getActiveEffects())) if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) p.removeEffect(e.getEffect());
            p.clearFire();
            p.setHealth(Math.max(1.0F, Math.min(p.getMaxHealth(), d.before(p))));
            p.sendSystemMessage(winner == null ? tr("tie") : tr(p == winner ? "won" : "lost", d.other(p).getName(), tr("how." + how)));
            p.playNotifySound(p == winner ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 1.0F);
        }
    }

    /** Se va del mundo a mitad: pierde. */
    static void left(ServerPlayer p) {
        Duel d = BY.get(p.getUUID());
        if (d != null) end(d, d.other(p), "gone");
    }

    static void clear() {
        BY.clear();
        ASKED.clear();
    }
}
