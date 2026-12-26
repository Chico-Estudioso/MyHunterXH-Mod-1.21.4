package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.hatsu.element.Elements;
import com.myhunterxh.hatsu.element.Reaction;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Los elementos de los Hatsus y lo que hacen al juntarse. Líneas {@code COMBO} en el registro. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ElementTests {

    private static final String FLOOR = "test_floor";
    private static final int LEVEL = 40;

    private ElementTests() {}

    /** Las tablas no se contradicen: cada pareja da una sola, da igual el orden, y las técnicas apuntadas existen. */
    @GameTest(template = FLOOR)
    public static void theTablesAddUp(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String id : Elements.techniques()) if (HatsuRegistry.get(id) == null) wrong.add(id + " no existe");
        for (Element a : Element.values()) {
            if (Reaction.of(a, a) != null) wrong.add(a + " combina consigo mismo");
            for (Element b : Element.values()) if (Reaction.of(a, b) != Reaction.of(b, a)) wrong.add(a + " y " + b + " dependen del orden");
        }
        for (Reaction r : Reaction.values()) {
            if (Reaction.of(r.on, r.by) != r) wrong.add(r + " no sale con sus dos elementos");
            if (!r.on.stays) wrong.add(r + " pide llevar encima algo que no se queda");
        }
        for (Element e : Element.values()) {
            if (Elements.techniques().stream().noneMatch(id -> Elements.of(id, null) == e) && e != Element.AGUA) wrong.add("Ningún Hatsu lleva " + e);
        }
        if (!wrong.isEmpty()) helper.fail(String.join("; ", wrong));
        helper.succeed();
    }

    // ── Escenario ─────────────────────────────────────────────────────────────

    /** Quien combina, el enemigo que lo lleva y otro a dos pasos. */
    private static final class Yard {
        final GameTestHelper helper;
        final ServerLevel level;
        final ServerPlayer p;
        final Vec3 spot;
        Mob a, b;

        Yard(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            spot = helper.absoluteVec(new Vec3(3.5, 2, 2.5));
            p = MockPlayers.connect(level);
            p.setGameMode(GameType.SURVIVAL);
            MockPlayers.ready(p);
            INenCapability cap = NenCapabilityProvider.get(p);
            cap.setNenUnlocked(true);
            cap.setNenType(NenType.EMITTER);
            cap.setHunterXP(NenProgression.xpForLevel(LEVEL));
            NenProgression.recalculate(cap);
            cap.setNenActivated(true);
            cap.setCurrentAura(cap.getMaxAura());
            Stances.enter(p, cap, NenTechnique.TEN);
            p.setPos(spot);
            fresh();
        }

        Mob foe(Vec3 at) {
            // Vivo: a un muerto viviente el veneno no le hace nada.
            Mob mob = Objects.requireNonNull(EntityType.VINDICATOR.create(level));
            mob.setPos(at);
            level.addFreshEntity(mob);
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            Objects.requireNonNull(mob.getAttribute(Attributes.ARMOR)).setBaseValue(0);
            Objects.requireNonNull(mob.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(1000);
            mob.setHealth(1000);
            return mob;
        }

        void fresh() {
            if (a != null) a.discard();
            if (b != null) b.discard();
            a = foe(spot.add(0, 0, 3));
            b = foe(spot.add(2, 0, 3));
        }

        /** Un golpe de esa técnica, tal como lo daría ella. */
        void strike(LivingEntity who, String technique) {
            who.invulnerableTime = 0;
            HatsuTechnique.asHatsu(technique, () -> who.hurt(p.damageSources().playerAttack(p), 5));
        }

        void check(boolean ok, String text) { if (!ok) helper.fail(text); }

        void done() {
            a.discard();
            b.discard();
            p.server.getPlayerList().remove(p);
            helper.succeed();
        }
    }

    // ── Las siete ─────────────────────────────────────────────────────────────

    /** Cada combinación hace lo que dice el Libro, y ninguna pega más que un Hatsu cargado. */
    @GameTest(template = FLOOR, batch = "elementos", timeoutTicks = 400)
    public static void theSevenWork(GameTestHelper helper) {
        Yard y = new Yard(helper);
        Reaction[] all = Reaction.values();
        int window = 12;
        int[] clock = {0};
        helper.onEachTick(() -> {
            int tick = clock[0] % window, i = clock[0] / window;
            clock[0]++;
            if (i >= all.length) {
                y.done();
                return;
            }
            Reaction r = all[i];
            if (tick == 0) {
                y.fresh();
                y.check(Elements.touch(y.p, y.a, r.on) == null && r.on.isOn(y.a), r.on + " no se queda en quien lo recibe");
            }
            if (tick == 2) y.check(Elements.touch(y.p, y.a, r.by) == r, r.on + " con " + r.by + " no da " + r);
            if (tick != 6) return;
            float hit = 1000 - y.a.getHealth(), beside = 1000 - y.b.getHealth();
            MyHunterXH.LOGGER.info("COMBO {} | {} + {} | a quien lo lleva {} | al de al lado {} | {} | {}", r.id, r.on.id, r.by.id,
                    String.format(Locale.ROOT, "%.1f", hit), String.format(Locale.ROOT, "%.1f", beside), y.a.getActiveEffects(), y.b.getActiveEffects());
            boolean ok = switch (r) {
                case DESCARGA -> beside > hit && hit > 0 && y.a.hasEffect(ModEffects.BOUND) && !y.b.hasEffect(ModEffects.BOUND);
                case TEMPANO -> hit > 0 && beside == 0 && y.a.hasEffect(ModEffects.BOUND) && y.a.hasEffect(ModEffects.CHILLED);
                case VAPOR -> y.a.hasEffect(MobEffects.BLINDNESS) && y.b.hasEffect(MobEffects.BLINDNESS) && !y.a.isOnFire();
                case LLAMARADA -> beside > 0 && y.b.isOnFire();
                case QUIEBRA -> hit > 0 && beside == 0 && !y.a.hasEffect(ModEffects.CHILLED);
                case ESTALLIDO -> hit > 0 && beside > 0 && !y.a.hasEffect(MobEffects.POISON);
                case CONTAGIO -> y.b.hasEffect(MobEffects.POISON);
            };
            y.check(ok, r + " no hace lo suyo: " + hit + " y " + beside + ", " + y.a.getActiveEffects() + " y " + y.b.getActiveEffects());
            // Las combinaciones acompañan: la que más pega se queda por debajo de una bola de aura sin cargar.
            y.check(hit < 159 && beside < 159, r + " quita " + hit + " y " + beside);
        });
    }

    /** Con golpes de verdad: el Hatsu deja lo suyo y el siguiente lo aprovecha. Después hay que esperar, y a los tuyos no les llega. */
    @GameTest(template = FLOOR, batch = "elementos_golpes", timeoutTicks = 200)
    public static void hatsusCarryThem(GameTestHelper helper) {
        Yard y = new Yard(helper);
        y.strike(y.a, "frost_nova");
        y.check(y.a.hasEffect(ModEffects.CHILLED), "Una nova de hielo no deja helado");
        y.strike(y.a, "nen_volley");
        y.check(!y.a.hasEffect(ModEffects.CHILLED), "El fuego no gasta el hielo");
        y.strike(y.b, "judgment_chain");
        y.check(!y.b.hasEffect(ModEffects.CHILLED) && !y.b.isOnFire(), "Una técnica sin elemento deja uno");
        // Acaba de combinar: el siguiente se queda, pero no salta nada.
        y.strike(y.a, "frost_nova");
        y.check(y.a.hasEffect(ModEffects.CHILLED) && Elements.touch(y.p, y.a, Element.GOLPE) == null, "Combina dos veces seguidas");
        Elements.rested(y.a);
        y.check(Elements.touch(y.p, y.a, Element.GOLPE) == Reaction.QUIEBRA, "Descansado no combina");
        // Una combinación no puede traer otra.
        Elements.rested(y.a);
        y.strike(y.a, "frost_nova");
        y.strike(y.a, Elements.SOURCE);
        y.check(y.a.hasEffect(ModEffects.CHILLED), "El daño de una combinación gasta otro elemento");
        // Los tuyos.
        var wolf = Objects.requireNonNull(EntityType.WOLF.create(y.level));
        wolf.setPos(y.spot.add(-1, 0, 3));
        y.level.addFreshEntity(wolf);
        wolf.tame(y.p);
        y.check(Elements.touch(y.p, wolf, Element.HIELO) == null && !wolf.hasEffect(ModEffects.CHILLED), "Hiela a tu lobo");
        wolf.discard();
        // Donde no se puede pelear entre personas, tampoco se moja a nadie.
        ServerPlayer other = MockPlayers.connect(y.level);
        other.setPos(y.spot.add(-2, 0, 3));
        y.level.getServer().setPvpAllowed(false);
        Elements.touch(y.p, other, Element.HIELO);
        y.level.getServer().setPvpAllowed(true);
        y.check(!other.hasEffect(ModEffects.CHILLED), "Hiela a otra persona sin que se pueda pelear");
        y.level.getServer().getPlayerList().remove(other);
        helper.runAfterDelay(5, y::done);
    }
}
