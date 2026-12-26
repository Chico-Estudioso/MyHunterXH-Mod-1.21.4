package com.myhunterxh.mentor;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.items.AuraVialItem;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.phone.Bestiary;
import com.myhunterxh.quimera.Essences;
import com.myhunterxh.story.underworld.UnderworldEnding;
import com.myhunterxh.story.Speaker;
import com.myhunterxh.story.Speech;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * El vínculo con cada instructor: un número de 0 a 100. Aquí están todas sus reglas: cuándo te enseña alguien, cómo sube, qué da y
 * quién te presenta a quién. Lo que hace falta para aprender una rama está en {@link Learning}.
 */
public final class Bonds {

    public static final int MAX = 100;

    /** Cómo te trata. */
    public enum Level {
        DESCONOCIDO, CONOCIDO, ALUMNO, DISCIPULO, COMPANERO;

        public int need() { return this == DESCONOCIDO ? 0 : NenConfig.COMMON.bondLevels[ordinal() - 1].get(); }
        public Component label() { return Component.translatable("mentor.myhunterxh.bond." + name().toLowerCase(java.util.Locale.ROOT)); }
        /** Qué se gana al llegar. */
        public Component perk() {
            int percent = (int) Math.round(100 * (this == COMPANERO ? NenConfig.COMMON.bondCooldown : NenConfig.COMMON.bondAura).get());
            return Component.translatable("mentor.myhunterxh.bond." + name().toLowerCase(java.util.Locale.ROOT) + ".perk", percent);
        }
        public Level next() { return this == COMPANERO ? null : values()[ordinal() + 1]; }
    }

    private Bonds() {}

    // ── Consultar (servidor y cliente) ────────────────────────────────────────

    public static int points(INenCapability cap, Teacher t) { return Mth.clamp(cap.getMentorLoyalty(t.id), 0, MAX); }

    public static Level level(INenCapability cap, Teacher t) { return levelFor(points(cap, t)); }

    static Level levelFor(int points) {
        Level out = Level.DESCONOCIDO;
        for (Level l : Level.values()) if (points >= l.need()) out = l;
        return out;
    }

    public static boolean is(INenCapability cap, Teacher t, Level least) { return points(cap, t) >= least.need(); }

    /** ¿Tiene su número? El de un jefe, solo después de vencerlo. */
    public static boolean knows(INenCapability cap, Teacher t) {
        return t.gate == Teacher.Gate.BOSS ? beaten(cap, t) : cap.getMentorContacts().contains(t.id);
    }

    private static boolean beaten(INenCapability cap, Teacher t) { return t.gate == Teacher.Gate.BOSS && cap.hasDefeatedBoss(t.id); }

    /** ¿Ha pasado su prueba? */
    public static boolean passed(INenCapability cap, Teacher t) { return cap.hasCompletedTrust(t.id) || beaten(cap, t); }

    /** Cuánto lleva de su prueba. */
    public static int trialProgress(INenCapability cap, Teacher t) {
        if (passed(cap, t)) return t.times;
        return t.trial == Teacher.Trial.LESSONS ? Math.min(t.times, cap.bonds().lessons(t)) : 0;
    }

    public static boolean isIslandOpen(INenCapability cap) { return UnderworldEnding.of(cap) != null || !cap.getDefeatedBosses().isEmpty(); }

    /** Por qué no le enseña todavía, o null si le enseña. */
    public static Component refusal(Player p, INenCapability cap, Teacher t) {
        if (!cap.isNenUnlocked() || cap.getNenType() == NenType.UNKNOWN) return why("type");
        if (t.gate == Teacher.Gate.BOSS) return beaten(cap, t) ? null : why("boss");
        if (!t.rank().canTrain(cap.getHunterRank())) return why("rank", t.rank().getMinHunterRank().getDisplayName());
        if (t.gate == Teacher.Gate.CARD && !passed(cap, t) && !p.getInventory().contains(new ItemStack(ModItems.SILVA_CARD.get()))) return why("card");
        if (t.gate == Teacher.Gate.ISLAND && !isIslandOpen(cap)) return why("island");
        return null;
    }

    /** Lo siguiente que hay que hacer para que abra su rama. */
    public static Component hint(Player p, INenCapability cap, Teacher t) {
        if (t.gate != Teacher.Gate.BOSS && !knows(cap, t)) return Component.translatable("mentor.myhunterxh.unknown", t.where());
        Component no = refusal(p, cap, t);
        return no != null ? no : passed(cap, t) ? Component.translatable("mentor.myhunterxh.trial.done") : t.trialText();
    }

    private static Component why(String key, Object... args) { return Component.translatable("mentor.myhunterxh.refuse." + key, args); }

    /** El día de juego. Es el mismo en todas las dimensiones. */
    public static long today(Player p) { return p.level().getDayTime() / 24000L; }

    public static boolean left(Player p, INenCapability cap, Teacher t, BondState.Daily what) { return !cap.bonds().done(t, what, today(p)); }

    // ── Lo que da ─────────────────────────────────────────────────────────────

    private static boolean perk(INenCapability cap, String techniqueId, Level least) {
        HatsuUmbrellas.Umbrella u = HatsuUmbrellas.forTechnique(techniqueId);
        Teacher t = u == null ? null : Teacher.byId(u.mentorId());
        return t != null && is(cap, t, least);
    }

    /** Las técnicas de quien te tiene por discípulo cuestan menos aura. */
    public static float costMult(INenCapability cap, String techniqueId) {
        return perk(cap, techniqueId, Level.DISCIPULO) ? 1.0F - NenConfig.COMMON.bondAura.get().floatValue() : 1.0F;
    }

    /** Y las de quien te tiene por compañero se recargan antes. */
    public static float cooldownMult(INenCapability cap, String techniqueId) {
        return perk(cap, techniqueId, Level.COMPANERO) ? 1.0F - NenConfig.COMMON.bondCooldown.get().floatValue() : 1.0F;
    }

    // ── Subir ─────────────────────────────────────────────────────────────────

    /** Apunta su número. Avisa solo si no lo tenía. */
    public static void meet(ServerPlayer p, INenCapability cap, Teacher t) {
        if (cap.getMentorContacts().contains(t.id)) return;
        cap.addMentorContact(t.id);
        Bestiary.discoverId(p, t.id);
        p.sendSystemMessage(Component.translatable("phone.myhunterxh.new_contact", t.display()));
        p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7F, 1.6F);
    }

    public static void add(ServerPlayer p, INenCapability cap, Teacher t, int amount) {
        int before = points(cap, t), now = Math.min(MAX, before + amount);
        if (now <= before) return;
        cap.addMentorLoyalty(t.id, now - cap.getMentorLoyalty(t.id));
        p.displayClientMessage(Component.translatable("mentor.myhunterxh.bond_up", t.display(), now, MAX), true);
        Level old = levelFor(before), level = levelFor(now);
        for (Level l = old.next(); l != null && l.ordinal() <= level.ordinal(); l = l.next()) {
            p.sendSystemMessage(Component.translatable("mentor.myhunterxh.bond_level", t.display(), l.label(), l.perk()));
            p.playNotifySound(ModSounds.vanilla("entity.player.levelup"), SoundSource.PLAYERS, 0.7F, 1.4F);
            if (l == Level.CONOCIDO || l == Level.ALUMNO) introduce(p, cap, t);
        }
    }

    /** Hasta qué distancia del hexágono llega un tipo. El Especialista no tiene casi nadie cerca: llega un paso más lejos. */
    public static int reach(NenType type) { return type == NenType.SPECIALIST ? 2 : 1; }

    /** Le da el número de un colega de su rango y de un tipo vecino. A los de la isla solo se les conoce venciéndolos. */
    private static void introduce(ServerPlayer p, INenCapability cap, Teacher from) {
        Arrays.stream(Teacher.values())
                .filter(t -> t != from && t.rank() == from.rank() && t.gate != Teacher.Gate.BOSS && !knows(cap, t))
                .filter(t -> from.type().hexDistance(t.type()) <= reach(from.type()))
                .min(Comparator.comparingInt((Teacher t) -> cap.getNenType().hexDistance(t.type())).thenComparing(Teacher::ordinal))
                .ifPresent(t -> {
                    say(p, from, "introduce", t.display());
                    meet(p, cap, t);
                });
    }

    /** A quién le presentaría Netero en un rango: el más cercano a su tipo que no esté en la isla y aún no conozca. */
    public static Teacher next(INenCapability cap, MentorRank rank) {
        return Arrays.stream(Teacher.values()).filter(t -> t.rank() == rank && t.gate != Teacher.Gate.BOSS && !knows(cap, t))
                .min(Comparator.comparingInt((Teacher t) -> cap.getNenType().hexDistance(t.type())).thenComparing(Teacher::ordinal)).orElse(null);
    }

    public static Stream<Teacher> known(INenCapability cap, MentorRank rank) {
        return Arrays.stream(Teacher.values()).filter(t -> t.rank() == rank && knows(cap, t));
    }

    /** Pasa su prueba. Queda hablar con él para que abra su rama. */
    static void pass(ServerPlayer p, INenCapability cap, Teacher t) {
        if (cap.hasCompletedTrust(t.id)) return;
        cap.addCompletedTrust(t.id);
        meet(p, cap, t);
        p.sendSystemMessage(Component.translatable("mentor.myhunterxh.trial_passed", t.display()));
        p.playNotifySound(ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.6F, 1.2F);
        add(p, cap, t, NenConfig.COMMON.bondTrial.get());
    }

    // ── Lección, duelo, regalo, pago y jefe ───────────────────────────────────

    /** Lección terminada. Con cero no pasa nada: se puede repetir. */
    public static void lessonDone(ServerPlayer p, Teacher t, int grade) {
        if (grade <= 0) {
            say(p, t, "lesson_failed");
            return;
        }
        NenConfig cfg = NenConfig.COMMON;
        INenCapability cap = NenCapabilityProvider.get(p);
        long day = today(p);
        cap.bonds().mark(t, BondState.Daily.LESSON, day);
        cap.bonds().addLesson(t);
        int xp = 0;
        if (cap.bonds().countLesson(day) <= cfg.lessonsWithXp.get()) {
            int level = Math.min(99, cap.getHunterLevel());
            xp = (int) Math.round(cfg.lessonXp[grade - 1].get() * (NenProgression.xpForLevel(level + 1) - NenProgression.xpForLevel(level)));
            xp = cap.addHunterXP(xp);
            NenProgression.recalculate(cap);
        }
        HunterAttributes.train(p, cap, t.lesson.attribute, cfg.lessonEffort[grade - 1].get());
        p.sendSystemMessage(Component.translatable(xp > 0 ? "mentor.myhunterxh.lesson_done_xp" : "mentor.myhunterxh.lesson_done",
                Component.translatable("training.myhunterxh.grade" + grade), Component.translatable(t.lesson.attribute.key()), xp));
        add(p, cap, t, cfg.bondLesson[grade - 1].get());
        if (t.trial == Teacher.Trial.LESSONS && cap.bonds().lessons(t) >= t.times) pass(p, cap, t);
        NenCapabilityProvider.sync(p);
    }

    /** Duelo terminado. El vínculo, una vez al día con cada uno; la ficha y el vial, con la primera victoria del día. */
    public static void duelDone(ServerPlayer p, INenCapability cap, Teacher t, boolean win) {
        NenConfig cfg = NenConfig.COMMON;
        long day = today(p);
        if (!cap.bonds().done(t, BondState.Daily.DUEL, day)) {
            cap.bonds().mark(t, BondState.Daily.DUEL, day);
            add(p, cap, t, (win ? cfg.bondDuelWin : cfg.bondDuelLose).get());
        }
        if (!win) return;
        if (t.trial == Teacher.Trial.DUEL) pass(p, cap, t);
        if (!cap.bonds().firstWin(day)) return;
        give(p, new ItemStack(ModItems.GACHA_TOKEN.get()));
        give(p, AuraVialItem.create(t.type(), 1));
        p.sendSystemMessage(Component.translatable("mentor.myhunterxh.first_win",
                Component.translatable("nen.myhunterxh.type." + t.type().getSerialName())));
    }

    private static void give(ServerPlayer p, ItemStack stack) { if (!p.getInventory().add(stack)) p.drop(stack, false); }

    private static final List<Item> GIFTS = List.of(Items.GOLD_INGOT, Items.EMERALD, Items.DIAMOND, Items.NETHERITE_INGOT);

    /** Lo que vale un objeto como regalo. 0 = no es un regalo. */
    public static int giftValue(Teacher t, ItemStack stack) {
        if (stack.is(t.favourite())) return NenConfig.COMMON.bondFavourite.get();
        if (stack.is(Essences.silk(t.type()))) return NenConfig.COMMON.bondSilk.get();
        int i = GIFTS.indexOf(stack.getItem());
        return stack.isEmpty() || i < 0 ? 0 : NenConfig.COMMON.bondGift[i].get();
    }

    /** Le da lo que lleva en la mano. False si no es un regalo. */
    public static boolean gift(ServerPlayer p, INenCapability cap, Teacher t, ItemStack held) {
        int value = giftValue(t, held);
        if (value <= 0) return false;
        if (!left(p, cap, t, BondState.Daily.GIFT)) {
            say(p, t, "gift_again");
            return true;
        }
        say(p, t, held.is(t.favourite()) ? "gift_favourite" : "gift", held.getHoverName());
        held.shrink(1);
        cap.bonds().mark(t, BondState.Daily.GIFT, today(p));
        add(p, cap, t, value);
        NenCapabilityProvider.sync(p);
        return true;
    }

    /** Lo que cobra quien no hace favores. */
    public static int price() { return NenConfig.COMMON.trialPrice.get(); }

    public static void pay(ServerPlayer p, INenCapability cap, Teacher t) {
        if (t.trial != Teacher.Trial.PAY || passed(cap, t) || cap.getJenny() < price()) return;
        cap.addJenny(-price());
        say(p, t, "paid");
        pass(p, cap, t);
        NenCapabilityProvider.sync(p);
    }

    /** Ha vencido a un jefe de Greed Island: a partir de ahora, si le llama, viene. */
    public static void bossBeaten(ServerPlayer p, INenCapability cap, String bossId) {
        Teacher t = Teacher.byId(bossId);
        if (t == null || t.gate != Teacher.Gate.BOSS || cap.hasCompletedTrust(t.id)) return;
        say(p, t, "beaten");
        pass(p, cap, t);
        NenCapabilityProvider.sync(p);
    }

    /** Algo que dice un instructor. */
    public static void say(ServerPlayer p, Teacher t, String key, Object... args) {
        Speech.tell(p, Speaker.of(t), Component.translatable("mentor.myhunterxh.says", t.display(), Component.translatable("mentor.myhunterxh.say." + key, args)));
    }
}
