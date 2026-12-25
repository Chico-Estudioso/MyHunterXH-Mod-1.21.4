package com.myhunterxh.nen.system;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.config.Pace;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.company.Clans;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas.Node;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas.Umbrella;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.mentor.Learning.Need;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.StarState;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.prestige.Pouch;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Las pruebas de estrella: ★2 y ★3 piden la experiencia de siempre y, además, tu clan, cazar, aprender de alguien y subir pisos.
 * Es el <b>único sitio</b> que dice qué se pide. La experiencia y el nivel no esperan nunca: solo espera la estrella. Y si a
 * alguien le sobra experiencia, la prueba cede: se le van perdonando cosas ({@link #spare}).
 *
 * <p>La segunda vida tiene una sola prueba, en ★3 y mucho más corta. Desde la tercera no hay ninguna.</p>
 */
public final class StarTrials {

    public enum Kind {
        CLAN("tu clan"), HUNT("la caza"), TEACHER("tu instructor"), TOWER("el Coliseo");

        /** Cómo se dice dentro de una frase de la historia, que la escribe el servidor. */
        private final String said;

        Kind(String said) { this.said = said; }
    }

    /** Una de las cosas que pide una estrella. {@code goal} es lo que cuenta; {@code detail}, cómo se va llegando; {@code who}, el instructor. */
    public record Task(Kind kind, Need goal, List<Need> detail, String who) {
        Task(Kind kind, Need goal, List<Need> detail) { this(kind, goal, detail, ""); }
    }

    /** Las estrellas que tienen prueba, por orden. */
    private static final HunterRank[] STARS = {HunterRank.STAR_2, HunterRank.STAR_3};
    /** Una técnica que tarda más que esto en recargar pide menos usos, en proporción. */
    private static final int QUICK_TICKS = 100;
    private static final int FEWEST_USES = 10;

    private StarTrials() {}

    private static Component tr(String key, Object... args) { return Component.translatable("trial.myhunterxh." + key, args); }

    private static Need count(Component what, int have, int want) { return new Need(what, Math.min(have, want) + "/" + want, have >= want); }

    /** ¿Se pide algo más que experiencia para esa estrella, en esta vida? */
    public static boolean has(INenCapability cap, HunterRank star) {
        if (!cap.stars().isEnrolled() || !NenConfig.COMMON.starTrials.get()) return false;
        int lives = cap.innate().rebirths();
        return star == HunterRank.STAR_2 ? lives == 0 : star == HunterRank.STAR_3 && lives <= 1;
    }

    private static boolean isHeld(INenCapability cap, HunterRank star) { return has(cap, star) && !cap.stars().hasPassed(star); }

    /** El rango de verdad: el de la experiencia, sin pasar de la primera estrella cuya prueba falte. */
    public static HunterRank rank(INenCapability cap) {
        HunterRank earned = HunterRank.fromXp(cap.getHunterXP(), cap.isNenUnlocked());
        for (HunterRank star : STARS) {
            if (earned.ordinal() >= star.ordinal() && isHeld(cap, star)) return HunterRank.values()[star.ordinal() - 1];
        }
        return earned;
    }

    /** La próxima estrella con una prueba sin superar, o null. */
    public static HunterRank next(INenCapability cap) {
        for (HunterRank star : STARS) if (isHeld(cap, star)) return star;
        return null;
    }

    /** Tiene la experiencia de su próxima estrella y solo le falta la prueba. */
    public static boolean isWaiting(INenCapability cap) {
        HunterRank next = next(cap);
        return next != null && cap.isNenUnlocked() && cap.getHunterXP() >= next.getXpThreshold();
    }

    /** Lo que pide esa estrella y cómo va cada cosa. */
    public static List<Task> tasks(INenCapability cap, HunterRank star) {
        List<Task> out = new ArrayList<>();
        NenConfig c = NenConfig.COMMON;
        StarState s = cap.stars();
        Pace pace = s.pace();
        boolean first = cap.innate().rebirths() == 0, second = star == HunterRank.STAR_2;
        if (first && c.clanRebirths.get() == 0) out.add(second ? founded(s) : count(cap, pace.ask(c.trialTricks.get())));
        out.add(first ? species(s, pace.ask((second ? c.trialSpecies2 : c.trialSpecies3).get())) : hard(s));
        out.add(teacher(cap, first ? second ? 2 : 3 : 1, pace.ask((first && !second ? c.trialUses3 : c.trialUses2).get())));
        int floor = pace.ask((first ? second ? c.trialFloor2 : c.trialFloor3 : c.trialFloorAgain).get());
        out.add(new Task(Kind.TOWER, count(tr("tower"), cap.getArenaFloor(), floor), List.of()));
        return out;
    }

    private static Task founded(StarState s) {
        return new Task(Kind.CLAN, count(tr("clan"), s.clan(), 2),
                List.of(new Need(tr("clan.found"), "", s.clan() >= 1), new Need(tr("clan.join"), "", s.clan() >= 2)));
    }

    private static Task count(INenCapability cap, int tricks) {
        return new Task(Kind.CLAN, count(tr("tricks"), cap.hunt().tricks().size(), tricks), List.of());
    }

    private static Task species(StarState s, int want) { return new Task(Kind.HUNT, count(tr("species"), s.prey().size(), want), List.of()); }

    /** Una presa de las que cuestan, y bien cortada. Las alfas y los colosos valen siempre. */
    private static Task hard(StarState s) {
        int level = NenConfig.COMMON.trialHardLevel.get();
        boolean done = s.prey().entrySet().stream().anyMatch(e -> e.getValue().atLeast(Grade.B) && isHard(PreyBook.byId(e.getKey()), level));
        return new Task(Kind.HUNT, count(tr("hard", level, Grade.B.name()), done ? 1 : 0, 1), List.of());
    }

    private static boolean isHard(Prey prey, int level) { return prey != null && (prey.big() || prey.level() >= level); }

    /** Cuenta el instructor que lleve más avanzado: nadie elige mal. */
    private static Task teacher(INenCapability cap, int want, int uses) {
        Umbrella best = null;
        double top = 0;
        for (Umbrella u : HatsuUmbrellas.all()) {
            double score = 0;
            for (Node n : u.nodes()) {
                int ask = uses(n.techniqueId(), uses), have = practised(cap, n.techniqueId());
                score += have >= ask ? 10 : (cap.hasLearnedHatsu(n.techniqueId()) ? 1 : 0) + have / (double) ask;
            }
            if (score > top) {
                top = score;
                best = u;
            }
        }
        if (best == null) return new Task(Kind.TEACHER, count(tr("teacher.any"), 0, want), List.of());
        Teacher t = Teacher.byId(best.mentorId());
        List<Need> detail = new ArrayList<>();
        int done = 0;
        for (Node n : best.nodes()) {
            Need one = count(Component.translatable("hatsu.myhunterxh." + n.techniqueId()), practised(cap, n.techniqueId()), uses(n.techniqueId(), uses));
            detail.add(one);
            if (one.met()) done++;
        }
        return new Task(Kind.TEACHER, count(tr("teacher", t == null ? best.display() : t.display()), done, want), detail, best.mentorId());
    }

    /** Un Hatsu copiado no cuenta: hay que habérselo aprendido. */
    private static int practised(INenCapability cap, String id) { return cap.hasLearnedHatsu(id) ? cap.stars().practice(id) : 0; }

    /** Los usos que pide esa técnica: menos si tarda en recargar, para que ninguna sea mala elección. */
    public static int uses(String id, int normal) {
        HatsuTechnique tech = HatsuRegistry.get(id);
        if (tech == null || tech.cooldownTicks() <= QUICK_TICKS) return normal;
        return Math.min(normal, Math.max(FEWEST_USES, normal * QUICK_TICKS / tech.cooldownTicks()));
    }

    public static boolean isMet(INenCapability cap, HunterRank star) {
        int left = 0;
        for (Task t : tasks(cap, star)) {
            if (t.goal().met()) continue;
            if (isFirm(t, star)) return false;
            left++;
        }
        return left <= spare(cap, star);
    }

    /** Fundar el clan no se perdona nunca: de ahí sale lo que viene después. */
    public static boolean isFirm(Task t, HunterRank star) { return t.kind() == Kind.CLAN && star == HunterRank.STAR_2; }

    /** Cuántas de las cosas que falten se perdonan ya, por la experiencia que le sobra. */
    public static int spare(INenCapability cap, HunterRank star) {
        double each = star.getXpThreshold() * NenConfig.COMMON.trialYield.get();
        return each <= 0 ? 0 : (int) Math.max(0, (cap.getHunterXP() - star.getXpThreshold()) / each);
    }

    /** La experiencia con la que se perdona una más, o -1 si no se perdona nada. */
    public static int nextSpare(INenCapability cap, HunterRank star) {
        double each = star.getXpThreshold() * NenConfig.COMMON.trialYield.get();
        return each <= 0 ? -1 : (int) Math.ceil(star.getXpThreshold() + each * (spare(cap, star) + 1));
    }

    // ── Servidor ──────────────────────────────────────────────────────────────

    /**
     * Al entrar en el mundo. A quien ya jugaba antes de que existieran las pruebas se le respeta la estrella y se le cuenta lo hecho.
     */
    public static void enroll(INenCapability cap) {
        StarState s = cap.stars();
        if (s.isEnrolled()) return;
        s.setEnrolled(true);
        int earned = HunterRank.fromXp(cap.getHunterXP(), cap.isNenUnlocked()).ordinal();
        for (HunterRank star : STARS) if (earned >= star.ordinal()) s.pass(star);
        for (String id : cap.getLearnedHatsu()) if (cap.getAbilityUsage(id) > 0) s.practise(id, cap.getAbilityUsage(id));
        for (Prey prey : PreyBook.all()) {
            Grade best = cap.hunt().bestOf(prey);
            if (best != null) s.hunted(prey.id(), best);
        }
    }

    /** Una vez por segundo: mira si ha superado alguna. True si hay algo nuevo que contarle a su pantalla. */
    public static boolean check(ServerPlayer p, INenCapability cap) {
        StarState s = cap.stars();
        if (!s.isEnrolled() || !cap.isNenUnlocked()) return false;
        boolean changed = s.note(Clans.step(p), Pace.current());
        for (HunterRank star : STARS) {
            if (!isHeld(cap, star)) continue;
            if (!isMet(cap, star)) break;
            pass(p, cap, star);
            changed = true;
        }
        return changed;
    }

    private static void pass(ServerPlayer p, INenCapability cap, HunterRank star) {
        cap.stars().pass(star);
        NenProgression.recalculate(cap);
        int tokens = star == HunterRank.STAR_2 ? 2 : 3;
        Pouch.give(p, new ItemStack(ModItems.GACHA_TOKEN.get(), tokens));
        boolean now = cap.getHunterRank().ordinal() >= star.ordinal();
        p.sendSystemMessage(tr(now ? "passed" : "passed.early", star.getDisplayName(), tokens).copy().withStyle(ChatFormatting.GOLD));
        p.playNotifySound(ModSounds.vanilla("ui.toast.challenge_complete"), SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    /** Da por superadas las pruebas hasta esa estrella. Para los comandos. */
    public static void grant(INenCapability cap, HunterRank upTo) {
        for (HunterRank star : STARS) if (star.ordinal() <= upTo.ordinal()) cap.stars().pass(star);
    }

    /** Apunta la presa de la que se ha sacado una pieza. */
    public static void hunted(INenCapability cap, String prey, Grade grade) { cap.stars().hunted(prey, grade); }

    /** Lo que falta, para meterlo en una frase: «tu clan 1/2, la caza 3/5». */
    public static String summary(INenCapability cap, HunterRank star) {
        StringBuilder out = new StringBuilder();
        for (Task t : tasks(cap, star)) {
            if (t.goal().met()) continue;
            if (!out.isEmpty()) out.append(", ");
            out.append(t.kind().said).append(' ').append(t.goal().amount());
        }
        return out.toString();
    }

    /** Lo que ha cazado en esta vida: especie y mejor pieza. */
    public static Map<String, Grade> prey(INenCapability cap) { return cap.stars().prey(); }

    public static void refresh(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(p);
    }
}
