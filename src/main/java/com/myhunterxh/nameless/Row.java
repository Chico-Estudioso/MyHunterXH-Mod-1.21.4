package com.myhunterxh.nameless;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.BossDef;
import com.myhunterxh.boss.BossMode;
import com.myhunterxh.boss.BossTerms;
import com.myhunterxh.boss.Bosses;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * <b>La Fila</b>: los jefes uno detrás de otro, sin salir de la arena. Entre combate y combate se recupera parte de la vida y se
 * elige un favor de tres. Cada pelea es un combate normal de {@link BossArena} con otras condiciones ({@link Fight}).
 */
public final class Row {

    public enum Mode {
        /** Los siete, en orden. */
        LINE("fila"),
        /** Los siete, barajados y con una carga cada uno. */
        TWISTED("torcida"),
        /** No se acaba: cada uno es más fuerte que el anterior. */
        ENDLESS("sin_fin");

        public final String id;

        Mode(String id) { this.id = id; }

        public Component label() { return Component.translatable("nameless.myhunterxh.row." + id); }

        public static Mode byId(String id) {
            for (Mode m : values()) if (m.id.equals(id)) return m;
            return null;
        }
    }

    /** Medallas, de peor a mejor. La negra es un oro sin una sola carta. */
    public static final int BRONZE = 1, SILVER = 2, GOLD = 3, BLACK = 4;
    /** Segundos para elegir favor; después se coge el primero. */
    private static final int CHOOSE = 45;
    private static final int OFFERED = 3;

    private static final Map<UUID, Row> ACTIVE = new HashMap<>();

    private final Mode mode;
    private final Random random = new Random();
    private final List<BossDef> order = new ArrayList<>();
    private final List<Burden> burdens = new ArrayList<>();
    private final Map<Favor, Integer> favors = new EnumMap<>(Favor.class);
    private List<Favor> offer = List.of();
    private int beaten, ticks, cards, rescued;
    /** Ticks que le quedan para elegir; -1 peleando. */
    private int choosing = -1;

    private Row(Mode mode) {
        this.mode = mode;
        shuffle();
        if (mode == Mode.TWISTED) {
            burdens.addAll(List.of(Burden.values()));
            Collections.shuffle(burdens, random);
        }
    }

    /** Los siete que tocan ahora. Sin fin, cada vuelta en otro orden y sin repetir el último. */
    private void shuffle() {
        List<BossDef> next = new ArrayList<>(Bosses.ordered());
        if (mode == Mode.TWISTED || mode == Mode.ENDLESS && !order.isEmpty()) {
            do Collections.shuffle(next, random); while (!order.isEmpty() && next.getFirst() == order.getLast());
        }
        order.addAll(next);
    }

    /** Entre dos combates, esperando a que elija. */
    public boolean isChoosing() { return choosing >= 0; }

    public static Row of(ServerPlayer p) { return ACTIVE.get(p.getUUID()); }

    // ── Empezar, elegir y acabar ──────────────────────────────────────────────

    /** Null si empieza; si no, por qué no. */
    static Component start(ServerPlayer p, Mode mode) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.nameless().hasCompass()) return NamelessTrip.tr("not_yet");
        Component no = NamelessTrip.unrest(p);
        if (no != null) return no;
        if (mode != Mode.LINE && cap.nameless().medal(Mode.LINE) == 0) return NamelessTrip.tr("row.first", Mode.LINE.label());
        Row row = new Row(mode);
        ACTIVE.put(p.getUUID(), row);
        p.setHealth(p.getMaxHealth());
        cap.setCurrentAura(cap.getMaxAura());
        if (row.next(p)) return null;
        ACTIVE.remove(p.getUUID());
        return NamelessTrip.tr("row.no");
    }

    private boolean next(ServerPlayer p) {
        choosing = -1;
        offer = List.of();
        if (beaten >= order.size()) shuffle();
        BossDef def = order.get(beaten);
        Burden burden = beaten < burdens.size() ? burdens.get(beaten) : null;
        if (!BossArena.start(p, def, BossMode.EMPOWERED, new Fight(burden))) return false;
        NamelessTrip.title(p, Component.literal(mode == Mode.ENDLESS ? "" + (beaten + 1) : (beaten + 1) + " / " + order.size()).withColor(0xF2EAD0),
                burden == null ? def.type().get().getDescription() : Component.empty().append(burden.label()).append(" · ").append(burden.text()));
        int grieta = count(Favor.GRIETA);
        if (grieta > 0) BossArena.wound(p, 1 - 0.12F * grieta);
        send(p, false);
        return true;
    }

    /** Ha elegido uno de los que se le ofrecían. */
    static void choose(ServerPlayer p, String id) {
        Row row = of(p);
        Favor f = Favor.byId(id);
        if (row != null && row.choosing >= 0 && row.offer.contains(f)) row.take(p, f);
    }

    private void take(ServerPlayer p, Favor f) {
        favors.merge(f, 1, Integer::sum);
        p.playNotifySound(ModSounds.vanilla("block.beacon.power_select"), SoundSource.PLAYERS, 0.8F, 1.4F);
        if (!next(p)) finish(p, false);
    }

    int count(Favor f) { return favors.getOrDefault(f, 0); }

    private void beat(ServerPlayer p, int spent, int used) {
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        BossDef def = order.get(beaten);
        beaten++;
        ticks += spent;
        cards += used;
        int pay = NenConfig.COMMON.rowAsh.get();
        if (mode == Mode.ENDLESS) pay += (beaten - 1) * pay / 6;
        Ashes.give(p, mode == Mode.TWISTED ? pay * 3 / 2 : pay);
        if (state.addTrophy(def.id())) Ashes.trophy(p, def.id());
        if (mode != Mode.ENDLESS && beaten >= order.size()) {
            finish(p, true);
            return;
        }
        INenCapability cap = NenCapabilityProvider.get(p);
        p.setHealth(count(Favor.CALMA) > 0 ? p.getMaxHealth()
                : Math.min(p.getMaxHealth(), p.getHealth() + p.getMaxHealth() * NenConfig.COMMON.rowRest.get().floatValue()));
        cap.setCurrentAura(Math.max(cap.getCurrentAura(), cap.getMaxAura() * 0.6F));
        p.getFoodData().eat(20, 1);
        List<Favor> pool = new ArrayList<>(List.of(Favor.values()));
        pool.removeIf(f -> count(f) >= f.most);
        Collections.shuffle(pool, random);
        offer = List.copyOf(pool.subList(0, Math.min(OFFERED, pool.size())));
        if (offer.isEmpty()) {
            if (!next(p)) finish(p, false);
            return;
        }
        choosing = CHOOSE * 20;
        send(p, true);
    }

    /** Se acabó, entera o no. Vuelve a donde estaba y se apunta la marca. */
    private void finish(ServerPlayer p, boolean whole) {
        ACTIVE.remove(p.getUUID());
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        int medal = medal(whole);
        boolean first = medal > state.medal(mode);
        boolean record = (whole || mode == Mode.ENDLESS && beaten > 0) && state.score(mode, mode == Mode.ENDLESS ? beaten : ticks, medal);
        BossArena.goBack(p);
        if (medal > 0 && first) Ashes.give(p, NenConfig.COMMON.rowMedal.get() * medal);
        Component mark = mode == Mode.ENDLESS ? NamelessTrip.tr("row.count", beaten) : Component.literal(time(ticks));
        p.sendSystemMessage(whole ? NamelessTrip.tr("row.won", mode.label(), mark, medalName(medal)) : NamelessTrip.tr("row.lost", mode.label(), beaten));
        if (record) p.sendSystemMessage(NamelessTrip.tr("row.record", mark));
        if (whole) NamelessTrip.title(p, medalName(medal).copy().withColor(medalColor(medal)), Component.empty().append(mode.label()).append(" · ").append(mark));
        Honors.check(p);
        NenCapabilityProvider.sync(p);
        state.markDirty();
    }

    private int medal(boolean whole) {
        if (mode == Mode.ENDLESS) return beaten >= 21 ? GOLD : beaten >= 14 ? SILVER : beaten >= 7 ? BRONZE : 0;
        if (!whole) return 0;
        if (ticks <= limit(mode, true)) return cards == 0 ? BLACK : GOLD;
        return ticks <= limit(mode, false) ? SILVER : BRONZE;
    }

    /** Ticks que hay para el oro o para la plata. La torcida da algo más de tiempo. */
    public static int limit(Mode mode, boolean gold) {
        NenConfig c = NenConfig.COMMON;
        return (int) ((gold ? c.rowGoldSeconds : c.rowSilverSeconds).get() * 20 * (mode == Mode.TWISTED ? 1.15 : 1));
    }

    public static Component medalName(int medal) { return Component.translatable("nameless.myhunterxh.medal." + medal); }

    public static int medalColor(int medal) {
        return switch (medal) {
            case BLACK -> 0x8C7BA8;
            case GOLD -> 0xFFD23C;
            case SILVER -> 0xD8DEE8;
            case BRONZE -> 0xC98A56;
            default -> 0x62626E;
        };
    }

    public static String time(int ticks) { return ticks / 1200 + ":" + String.format(java.util.Locale.ROOT, "%02d", ticks / 20 % 60); }

    /** Rendirse, peleando o eligiendo. */
    static void giveUp(ServerPlayer p) {
        Row row = of(p);
        if (row == null) return;
        if (row.choosing >= 0) row.finish(p, false);
        else BossArena.forfeit(p);
    }

    static void forget(ServerPlayer p) { ACTIVE.remove(p.getUUID()); }

    static void forgetAll() { ACTIVE.clear(); }

    static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        for (Map.Entry<UUID, Row> e : List.copyOf(ACTIVE.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Row row = e.getValue();
            if (p == null || row.choosing < 0) continue;
            if (!com.myhunterxh.dimension.Porpora.isInside(p)) row.finish(p, false); // lo ha sacado otra cosa
            else if (--row.choosing <= 0) row.take(p, row.offer.getFirst());
        }
    }

    /** Ha esquivado un golpe a tiempo. */
    public static void dodged(ServerPlayer p) {
        Row row = of(p);
        int n = row == null ? 0 : row.count(Favor.QUIEBRO);
        if (n == 0) return;
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setCurrentAura(Math.min(cap.getMaxAura(), cap.getCurrentAura() + cap.getMaxAura() * 0.08F * n));
        p.heal(p.getMaxHealth() * 0.04F * n);
    }

    // ── Lo que ve el cliente ──────────────────────────────────────────────────

    /** Cómo va la Fila: lo pinta la pantalla de los favores. */
    public CompoundTag view() {
        CompoundTag tag = new CompoundTag();
        tag.putString("mode", mode.id);
        tag.putInt("beaten", beaten);
        tag.putInt("ticks", ticks);
        tag.putInt("cards", cards);
        tag.putInt("wait", Math.max(0, choosing));
        if (mode != Mode.ENDLESS || beaten < order.size()) tag.putString("next", beaten < order.size() ? order.get(beaten).id() : "");
        if (beaten < burdens.size()) tag.putString("burden", burdens.get(beaten).id);
        ListTag options = new ListTag();
        offer.forEach(f -> options.add(StringTag.valueOf(f.id)));
        tag.put("offer", options);
        CompoundTag have = new CompoundTag();
        favors.forEach((f, n) -> have.putInt(f.id, n));
        tag.put("favors", have);
        return tag;
    }

    private void send(ServerPlayer p, boolean open) { NamelessTrip.sync(p, open ? "favor" : ""); }

    // ── Un combate de la Fila ─────────────────────────────────────────────────

    private final class Fight extends BossTerms {
        private final Burden burden;
        private int sip;

        Fight(Burden burden) { this.burden = burden; }

        /** Sin fin, cada uno es más fuerte que el anterior. El daño deja de crecer antes: si no, llegaría a matar de un golpe. */
        private double climb(boolean blow) {
            if (mode != Mode.ENDLESS) return 1;
            double step = NenConfig.COMMON.rowClimb.get();
            return blow ? 1 + step / 2 * Math.min(beaten, 20) : 1 + step * beaten;
        }

        @Override
        public double health() { return NenConfig.COMMON.rowHealth.get() * climb(false) * (burden == Burden.JEFE_DURO ? 1.3 : 1); }

        @Override
        public double attack() { return NenConfig.COMMON.rowAttack.get() * climb(true); }

        @Override
        public double tempo() { return burden == Burden.JEFE_VELOZ ? 0.78 : 1; }

        @Override
        public float dealt(ServerPlayer p, float amount) {
            int thirst = count(Favor.SED);
            if (thirst > 0 && p.tickCount >= sip) {
                sip = p.tickCount + 10;
                p.heal(p.getMaxHealth() * 0.012F * thirst);
            }
            return amount * (1 + 0.10F * count(Favor.BRASAS));
        }

        @Override
        public float taken(ServerPlayer p, float amount) {
            return amount * (1 - 0.10F * count(Favor.CORAZA)) * (burden == Burden.FRAGIL ? 1.25F : 1);
        }

        @Override
        public int cards(int usual) { return burden == Burden.SIN_CARTAS ? 0 : usual + count(Favor.BARAJA); }

        @Override
        public boolean heals() { return burden != Burden.SIN_CURA; }

        @Override
        public float rescue(ServerPlayer p) {
            if (rescued >= count(Favor.ALIENTO)) return 0;
            rescued++;
            p.invulnerableTime = 40;
            p.displayClientMessage(NamelessTrip.tr("row.rescued"), true);
            p.playNotifySound(ModSounds.vanilla("item.totem.use"), SoundSource.PLAYERS, 0.6F, 1.2F);
            return p.getMaxHealth() * 0.35F;
        }

        @Override
        public void tick(ServerPlayer p) {
            INenCapability cap = NenCapabilityProvider.get(p);
            if (burden == Burden.SIN_KEN && cap.getActiveTechnique() == NenTechnique.KEN) {
                Stances.rest(p, cap);
                p.displayClientMessage(burden.text(), true);
                NenCapabilityProvider.sync(p);
            }
            if (burden == Burden.MEDIA_AURA && cap.getCurrentAura() > cap.getMaxAura() / 2) cap.setCurrentAura(cap.getMaxAura() / 2);
            int spring = count(Favor.MANANTIAL), haste = count(Favor.PRISA);
            if (spring > 0 && p.tickCount % 20 == 0) cap.setCurrentAura(Math.min(cap.getMaxAura(), cap.getCurrentAura() + cap.getMaxAura() * 0.012F * spring));
            if (haste > 0 && p.tickCount % 5 < haste) cap.getHatsuCooldowns().replaceAll((id, left) -> id.startsWith("prep_") ? left : Math.max(1, left - 1));
            if (haste > 0 && p.tickCount % 40 == 0) NenCapabilityProvider.sync(p);
        }

        @Override
        public void won(ServerPlayer p, int spent, int used) { beat(p, spent, used); }

        @Override
        public void lost(ServerPlayer p) { finish(p, false); }
    }
}
