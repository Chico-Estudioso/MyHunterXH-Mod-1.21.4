package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.CastAnim;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuCasting;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.TwoStep;
import com.myhunterxh.hatsu.custom.Craft;
import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.HatsuDial;
import com.myhunterxh.hatsu.custom.HatsuDraft;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.hatsu.custom.Teaching;
import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.hatsu.element.Elements;
import com.myhunterxh.items.ConjuredCopy;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.nen.system.MobMinds;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.network.ActivateHatsuPacket;
import com.myhunterxh.network.ChargedHatsuPacket;
import com.myhunterxh.network.StartCastPacket;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Lanza todas las técnicas del mod como las lanza un jugador, contra enemigos de verdad, y mira lo que pasa: las que dañan tienen
 * que dar a quien se apunta y las de utilidad hacer lo que dicen. Deja en el registro una línea {@code HATSU} por técnica con lo
 * medido, que es de donde salen las cifras de los documentos.
 */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HatsuTests {

    private static final String FLOOR = "test_floor";
    private static final int LEVEL = 40;
    /** Ticks que se mira cada técnica: caben las zonas, el muro y una carga entera. */
    private static final int WINDOW = 200;
    private static final int HOLD = 100;

    private HatsuTests() {}

    // ── Escenario ─────────────────────────────────────────────────────────────

    /** Una técnica en marcha: quién la lanza, contra quién y todo lo que se ha visto desde entonces. */
    private static final class Stage {
        final GameTestHelper helper;
        final ServerPlayer p;
        final INenCapability cap;
        final ServerLevel level;
        final Vec3 spot;
        HatsuTechnique tech;
        Mob a, b;
        float lostA, lostB, spent, healed, hurt, fastest, pulled;
        private float lastA, lastB, lastAura, lastHealth;
        /** Los elementos que se han llegado a quedar en alguno de los dos. */
        final EnumSet<Element> worn = EnumSet.noneOf(Element.class);
        final Map<String, Integer> onFoe = new TreeMap<>(), onOther = new TreeMap<>(), onSelf = new TreeMap<>();
        /** Cosas sueltas que se han llegado a ver: «ko», «perdido», «señuelo», «peleados», «soldados», «muro», «recarga». */
        final TreeSet<String> saw = new TreeSet<>();

        Stage(GameTestHelper helper, ServerPlayer p) {
            this.helper = helper;
            this.p = p;
            this.cap = NenCapabilityProvider.get(p);
            this.level = helper.getLevel();
            this.spot = helper.absoluteVec(new Vec3(3.5, 2, 2.5));
        }

        Vec3 at(double x, double y, double z) { return spot.add(x, y, z); }

        void look(Vec3 at) { p.lookAt(EntityAnchorArgument.Anchor.EYES, at); }

        Mob foe(Vec3 at) {
            // Creado y no «aparecido»: si no, alguno saldría bebé o montado en un pollo.
            Mob mob = Objects.requireNonNull(EntityType.HUSK.create(level));
            mob.setPos(at);
            level.addFreshEntity(mob);
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            Objects.requireNonNull(mob.getAttribute(Attributes.ARMOR)).setBaseValue(0);
            health(mob, 1000);
            return mob;
        }

        void health(Mob mob, double health) {
            Objects.requireNonNull(mob.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(health);
            mob.setHealth((float) health);
            mob.setAbsorptionAmount(0);
        }

        /** Otra vida entera por delante de la suya: los golpes más fuertes pasan de lo máximo que deja Minecraft. */
        static void refill(Mob mob) {
            if (!mob.isAlive() || mob.getMaxHealth() < 500) return;
            Objects.requireNonNull(mob.getAttribute(Attributes.MAX_ABSORPTION)).setBaseValue(2000);
            mob.setHealth(mob.getMaxHealth());
            mob.setAbsorptionAmount(2000);
        }

        static float life(LivingEntity e) { return e.getHealth() + e.getAbsorptionAmount(); }

        int count(Item item) { return p.getInventory().countItem(item); }

        /** Todo a cero: quien lanza, dos enemigos delante y nadie más. */
        void reset(HatsuTechnique next) {
            clear();
            tech = next;
            lostA = lostB = spent = healed = hurt = fastest = pulled = 0;
            worn.clear();
            onFoe.clear();
            onOther.clear();
            onSelf.clear();
            saw.clear();
            p.teleportTo(spot.x, spot.y, spot.z);
            p.setDeltaMovement(Vec3.ZERO);
            p.removeAllEffects();
            p.getInventory().clearContent();
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(10); // con hambre no se cura solo
            p.setAbsorptionAmount(0);
            cap.setNenType(tech.type());
            cap.learnHatsu(tech.id());
            cap.getHatsuCooldowns().clear();
            cap.setKoArmed(false);
            cap.setCurrentAura(cap.getMaxAura());
            Stances.enter(p, cap, NenTechnique.TEN);
            a = foe(at(0, 0, 4));
            b = foe(at(1.5, 0, 3.6));
            a.setTarget(p);
            b.setTarget(p);
            look(a.getBoundingBox().getCenter());
            mark();
        }

        void clear() {
            SmokeSoldierEntity.dismiss(p);
            for (Entity e : level.getEntities(p, p.getBoundingBox().inflate(48), e -> !(e instanceof Player))) e.discard();
        }

        void mark() {
            refill(a);
            refill(b);
            lastA = life(a);
            lastB = life(b);
            lastAura = cap.getCurrentAura();
            lastHealth = p.getHealth();
        }

        void observe() {
            for (Element e : Element.values()) if (e.isOn(a) || e.isOn(b)) worn.add(e);
            lostA += Math.max(0, lastA - life(a));
            lostB += Math.max(0, lastB - life(b));
            float aura = cap.getCurrentAura() - lastAura, health = p.getHealth() - lastHealth;
            if (aura < 0) spent -= aura; // lo que sube es lo que se recupera solo
            if (health > 0) healed += health; else hurt -= health;
            fastest = Math.max(fastest, (float) p.getDeltaMovement().length());
            pulled = Math.max(pulled, (float) a.getDeltaMovement().horizontalDistance());
            if (cap.getHatsuCooldown(tech.id()) > 0) saw.add("recarga");
            note(a, onFoe);
            note(b, onOther);
            note(p, onSelf);
            if (cap.isKoArmed()) saw.add("ko");
            if (a.getTarget() == null) saw.add("perdido");
            if (a.getTarget() instanceof SmokeSoldierEntity) saw.add("señuelo");
            if (a.getTarget() == b || b.getTarget() == a) saw.add("peleados");
            if (level.getEntitiesOfClass(SmokeSoldierEntity.class, p.getBoundingBox().inflate(16), LivingEntity::isAlive).size() == 7) saw.add("soldados");
            mark();
        }

        private static void note(LivingEntity e, Map<String, Integer> to) {
            for (MobEffectInstance i : e.getActiveEffects()) {
                String id = i.getEffect().getRegisteredName();
                to.merge(id.substring(id.indexOf(':') + 1), i.getAmplifier() + 1, Math::max);
            }
        }

        // Cada una devuelve lo que falta, o nada.

        String hits(double least) { return lostA >= least ? "" : " daña " + lostA + " y no " + least + ";"; }

        String hitsBoth(double least) { return hits(least) + (lostB > 0 ? "" : " no alcanza al de al lado;"); }

        String foeHas(String... effects) { return has(onFoe, "al enemigo", effects); }

        String selfHas(String... effects) { return has(onSelf, "a quien la lanza", effects); }

        /** «efecto» o «efecto:nivel», que es el mínimo. */
        private static String has(Map<String, Integer> seen, String who, String... effects) {
            StringBuilder out = new StringBuilder();
            for (String e : effects) {
                String[] part = e.split(":");
                int want = part.length > 1 ? Integer.parseInt(part[1]) : 1;
                if (seen.getOrDefault(part[0], 0) < want) out.append(" ").append(who).append(" le falta ").append(e).append(";");
            }
            return out.toString();
        }

        String sees(String... things) {
            StringBuilder out = new StringBuilder();
            for (String t : things) if (!saw.contains(t)) out.append(" no se ve «").append(t).append("»;");
            return out.toString();
        }

        String check(boolean ok, String what) { return ok ? "" : " " + what + ";"; }
    }

    /** Lo que hay que preparar, lo que pasa mientras y lo que tiene que haber pasado. Con {@code taps} 2 se pulsa otra vez al medio segundo. */
    private record Trial(int taps, Consumer<Stage> before, java.util.function.BiConsumer<Stage, Integer> during, Function<Stage, String> after) {}

    private static final Map<String, Trial> TRIALS = new HashMap<>();

    private static void trial(String id, Function<Stage, String> after) { trial(id, s -> {}, after); }

    private static void trial(String id, Consumer<Stage> before, Function<Stage, String> after) {
        TRIALS.put(id, new Trial(1, before, (s, t) -> {}, after));
    }

    /** Un enemigo dispara una flecha a quien lanza la técnica. */
    private static void arrow(Stage s, int tick) {
        if (tick != 20) return;
        Vec3 from = s.a.position().add(0, 1.4, -0.8);
        Arrow arrow = new Arrow(s.level, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setOwner(s.a);
        Vec3 to = s.p.position().add(0, 1.2, 0).subtract(from).normalize();
        arrow.shoot(to.x, to.y, to.z, 1.0F, 0.0F);
        s.level.addFreshEntity(arrow);
    }

    static {
        Consumer<Stage> hurt = s -> s.p.setHealth(6.0F);
        Consumer<Stage> sword = s -> {
            s.p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            s.p.doTick(); // para que cuente lo que lleva en la mano
        };
        Consumer<Stage> small = s -> s.health(s.a, 40);
        // Potenciador
        trial("jajanken_rock", s -> s.hits(7));
        trial("aura_burst", s -> s.hitsBoth(8));
        trial("jajanken_scissors", s -> s.hits(4));
        trial("muscle_reinforce", s -> s.selfHas("resistance:2", "strength:2", "jump_boost"));
        trial("nen_regen_boost", s -> s.sees("ko"));
        trial("aura_ward", s -> s.hits(30));
        trial("cookie_heal", hurt, s -> s.check(s.healed >= 10, "cura " + s.healed) + s.selfHas("absorption:2"));
        trial("big_bang_impact", s -> s.hits(50));
        trial("skin_fortification", s -> s.hits(30));
        trial("nen_roar", s -> s.hitsBoth(24) + s.foeHas("slowness:3", "forced_zetsu"));
        // Transmutador
        trial("lightning_palm", s -> s.hits(40) + s.foeHas("slowness"));
        trial("speed_burst", s -> s.selfHas("speed:4", "strength:2"));
        trial("blink_step", s -> s.check(s.p.position().distanceTo(s.spot) > 3, "no se mueve"));
        trial("electric_dash", s -> s.hits(10) + s.check(s.fastest > 1, "no arranca"));
        trial("bungee_gum", s -> s.foeHas("darkness") + s.check(s.fastest > 1, "no tira"));
        trial("texture_surprise", s -> s.sees("perdido") + s.selfHas("true_invisibility", "invisibility"));
        trial("frost_nova", s -> s.hitsBoth(14) + s.foeHas("slowness:5"));
        trial("chain_lightning", s -> s.hitsBoth(12));
        TRIALS.put("bungee_pull", new Trial(2, s -> {}, (s, t) -> {}, s -> s.sees("recarga") + s.check(s.pulled > 0.5, "el segundo toque no tira")));
        trial("double_orb", s -> s.hitsBoth(40));
        trial("rhythm_echo", s -> s.hitsBoth(45));
        trial("ripper_cyclotron", s -> s.hits(30));
        // Emisor
        trial("nen_punch_ranged", s -> s.hits(14));
        trial("medical_nen", hurt, s -> s.check(s.healed >= 10, "cura " + s.healed));
        trial("nen_wave", s -> s.hitsBoth(35));
        trial("nen_ball", s -> s.hits(24));
        TRIALS.put("devils_gallery", new Trial(1, s -> {}, HatsuTests::arrow, s -> s.hits(0.5) + s.check(s.hurt == 0, "la flecha llega")));
        trial("blood_lance", hurt, s -> s.hits(15) + s.check(s.healed >= 5, "cura " + s.healed));
        trial("flame_field", s -> s.hitsBoth(15));
        trial("nen_volley", s -> s.check(s.lostA + s.lostB >= 20, "daña " + (s.lostA + s.lostB)));
        trial("aura_radiation", s -> s.hitsBoth(14));
        trial("nen_absorption", s -> s.cap.setCurrentAura(s.cap.getMaxAura() * 0.5F), s -> s.hits(10) + s.foeHas("bound") + s.check(s.spent < 20, "no devuelve aura"));
        trial("star_rain", s -> s.hitsBoth(20));
        trial("rose_bomb", s -> s.hitsBoth(45) + s.foeHas("wither"));
        // Conjurador
        trial("nen_chain", s -> s.foeHas("bound", "weakness"));
        TRIALS.put("dowsing_chain", new Trial(2, s -> {}, (s, t) -> {}, s -> s.hits(6) + s.foeHas("bound")));
        trial("judgment_chain", s -> s.hits(12) + s.foeHas("slowness", "weakness"));
        trial("deme_chan", s -> {
            s.p.setHealth(6.0F);
            s.level.addFreshEntity(new ItemEntity(s.level, s.spot.x - 2.5, s.spot.y, s.spot.z + 3, new ItemStack(Items.DIAMOND)));
        }, s -> s.hitsBoth(6) + s.check(s.count(Items.DIAMOND) == 1, "no recoge") + s.check(s.healed >= 3, "cura " + s.healed));
        TRIALS.put("nen_shield", new Trial(1, s -> {}, HatsuTests::arrow, s -> s.selfHas("resistance:3") + s.check(s.hurt == 0, "la flecha llega")));
        trial("gallery_fake", s -> s.look(s.at(-1, -0.5, 1)), s -> s.check(s.count(Items.STONE) == 16 || s.count(Items.STONE) == 64, "copia " + s.count(Items.STONE)));
        trial("copy_object", sword, s -> s.check(s.count(Items.IRON_SWORD) == 2, "no hay copia"));
        TRIALS.put("nen_barrier", new Trial(1, s -> {}, (s, t) -> {
            boolean wall = s.level.getBlockState(BlockPos.containing(s.at(0, 1, -2))).is(Blocks.GREEN_STAINED_GLASS);
            if (wall) s.saw.add("muro"); else if (s.saw.contains("muro")) s.saw.add("recogido");
        }, s -> s.sees("muro", "recogido") + s.selfHas("resistance:2")));
        trial("fake_double", s -> s.sees("perdido", "señuelo"));
        trial("doctor_blythe", hurt, s -> s.check(s.healed >= 10, "cura " + s.healed) + s.selfHas("regeneration"));
        trial("terpsichora", s -> s.selfHas("speed:3", "strength:3", "haste:3"));
        trial("puppeteer_dance", s -> s.hitsBoth(12) + s.sees("peleados"));
        // Manipulador
        trial("needle_curse", small, s -> s.sees("peleados") + s.foeHas("glowing"));
        trial("pin_needle", s -> s.foeHas("bound", "forced_zetsu"));
        trial("hypnotic_needle", small, s -> s.sees("peleados") + s.foeHas("speed:2", "strength:2"));
        trial("scale_powder", s -> s.sees("perdido") + s.foeHas("blindness", "slowness:3"));
        trial("spiritual_message", sword, s -> s.hits(12));
        TRIALS.put("spore_cloud", new Trial(2, s -> {}, (s, t) -> {}, s -> s.hitsBoth(30)));
        trial("deep_purple", s -> s.sees("soldados") + s.hits(20));
        trial("smoky_jail", s -> s.foeHas("bound", "forced_zetsu") + s.hits(60));
        trial("smoke_clone", s -> s.sees("perdido", "señuelo") + s.selfHas("true_invisibility", "speed:2"));
        // Especialista
        trial("nen_vision", s -> s.selfHas("mineral_sense"));
        trial("nen_whisper", s -> s.hitsBoth(12));
        trial("aura_sense", s -> s.hitsBoth(20) + s.foeHas("glowing"));
        trial("gravity_well", s -> s.hitsBoth(20));
        trial("nen_copy", s -> s.cap.setLastHatsu("nen_ball"), s -> s.hits(20));
        trial("aura_reading", s -> s.foeHas("analyzed", "glowing"));
        trial("nen_insight", s -> s.hits(20) + s.foeHas("bound", "weakness:3"));
    }

    /** El paquete, como si llegara de ese jugador. */
    private static IPayloadContext from(ServerPlayer p) {
        return (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(), new Class<?>[] {IPayloadContext.class},
                (self, method, args) -> switch (method.getName()) {
                    case "player" -> p;
                    case "enqueueWork" -> {
                        if (args[0] instanceof Runnable work) work.run();
                        yield CompletableFuture.completedFuture(null);
                    }
                    default -> null;
                });
    }

    static void press(ServerPlayer p, HatsuTechnique tech, boolean charged) {
        switch (tech.castMode()) {
            case CHANNELED, CAST_TIME -> StartCastPacket.handleServer(new StartCastPacket(tech.id()), from(p));
            case CHARGE -> ChargedHatsuPacket.handleServer(new ChargedHatsuPacket(tech.id(), charged ? tech.maxChargeTicks() : 0), from(p));
            default -> ActivateHatsuPacket.handleServer(new ActivateHatsuPacket(tech.id()), from(p));
        }
    }

    private static ServerPlayer player(GameTestHelper helper) {
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setGameMode(GameType.SURVIVAL);
        MockPlayers.ready(p);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        cap.setHunterXP(NenProgression.xpForLevel(LEVEL));
        NenProgression.recalculate(cap);
        cap.setNenActivated(true);
        return p;
    }

    /** Las que se cargan se prueban dos veces: de un toque y con la carga entera. */
    private record Run(HatsuTechnique tech, boolean charged) {}

    @GameTest(template = FLOOR, batch = "hatsus", timeoutTicks = 40_000)
    public static void everyTechniqueWorks(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>(); // se prueban todas antes de quejarse
        List<Run> runs = new ArrayList<>();
        for (HatsuTechnique tech : HatsuRegistry.all()) {
            if (!TRIALS.containsKey(tech.id())) wrong.add(tech.id() + " no tiene prueba");
            else {
                runs.add(new Run(tech, false));
                if (tech.castMode() == HatsuCastMode.CHARGE) runs.add(new Run(tech, true));
            }
        }
        // Las explosiones no pueden llevarse el suelo de la prueba.
        boolean breaks = NenConfig.COMMON.impactBlockDamage.get();
        NenConfig.COMMON.impactBlockDamage.set(false);
        Stage s = new Stage(helper, player(helper));
        Map<String, Float> tapped = new HashMap<>();
        int[] clock = {0};
        helper.onEachTick(() -> {
            int now = clock[0]++, tick = now % WINDOW, index = now / WINDOW;
            if (index >= runs.size()) {
                NenConfig.COMMON.impactBlockDamage.set(breaks);
                s.clear();
                s.p.server.getPlayerList().remove(s.p);
                if (!wrong.isEmpty()) helper.fail(String.join(" | ", wrong));
                helper.succeed();
                return;
            }
            Run run = runs.get(index);
            HatsuTechnique tech = run.tech;
            Trial trial = TRIALS.get(tech.id());
            int start = run.charged ? tech.maxChargeTicks() : 0;
            if (tick == 0) {
                s.reset(tech);
                trial.before.accept(s);
                s.mark();
                if (run.charged) CastAnim.beginCharge(s.p, tech);
            }
            if (tick == start) press(s.p, tech, run.charged);
            if (trial.taps == 2 && tick == start + 10) press(s.p, tech, false);
            if (tick == HOLD) HatsuCasting.release(s.p, s.cap);
            trial.during.accept(s, tick);
            s.p.doTick(); // sin conexión real nadie le hace avanzar
            s.observe();
            if (tick < WINDOW - 1) return;

            String missing = trial.after.apply(s);
            if (s.spent <= 0) missing += " no gasta aura;";
            if (tech.cooldownTicks() > 0) missing += s.sees("recarga");
            // El loadout no miente: el elemento que enseña es el que deja. El veneno no le hace nada a un muerto viviente.
            for (Element e : Elements.of(tech, s.cap)) if (e.stays && e != Element.VENENO && !s.worn.contains(e)) missing += " enseña " + e + " y no lo deja;";
            // Esconder con In uno que no toca a nadie sería gastarlo en nada.
            boolean touches = s.lostA + s.lostB > 0 || !s.onFoe.isEmpty() || !s.onOther.isEmpty();
            if (!touches && s.pulled <= 0.5 && !InHandler.PLAIN.contains(tech.id())) missing += " no toca a nadie y no está en InHandler.PLAIN;";
            // Que se mueva no cuenta aquí: un doble que pasea también empuja al que se cruza.
            if (touches && InHandler.PLAIN.contains(tech.id())) missing += " toca a alguien y está en InHandler.PLAIN;";
            s.saw.remove("recarga");
            // Entre los dos: una salva teledirigida puede irse entera al de al lado, que está igual de cerca.
            float dealt = s.lostA + s.lostB;
            if (run.charged && tapped.get(tech.id()) > 0 && dealt < tapped.get(tech.id()) * 1.2F) missing += " cargarla no sirve: " + dealt + ";";
            if (!run.charged) tapped.put(tech.id(), dealt);
            MyHunterXH.LOGGER.info("HATSU {}{} | {} {} | aura {} | recarga {} s | daño {} y {} | por aura {} | cura {} | enemigo {} | al lado {} | propio {} | {}",
                    tech.id(), run.charged ? "+" : "", tech.type(), tech.rank(), one(s.spent), one(tech.cooldownTicks() / 20.0),
                    one(s.lostA), one(s.lostB), one(s.spent > 0 ? (s.lostA + s.lostB) / s.spent : 0), one(s.healed),
                    s.onFoe, s.onOther, s.onSelf, s.saw);
            if (!missing.isEmpty()) wrong.add(tech.id() + (run.charged ? " cargada:" : ":") + missing);
            if (tech.id().equals(s.cap.getPrimedHatsu())) TwoStep.disarm(s.p, s.cap);
        });
    }

    // ── Los creados ───────────────────────────────────────────────────────────

    /** Un Hatsu propio que probar: con qué nombre sale en el registro y cuántas Calamidades hacen falta. */
    private record Own(String name, int calamities, CustomHatsuData data) {}

    private static Own own(String name, int calamities, HatsuCastMode mode, Consumer<HatsuDraft> dials, CustomEffect... effects) {
        Set<Teaching> taught = calamities == 0 ? Set.of() : EnumSet.allOf(Teaching.class);
        HatsuDraft d = new HatsuDraft(NenType.EMITTER, new Craft(LEVEL, taught, 0));
        d.setCastMode(mode);
        for (CustomEffect e : effects) if (!d.effects().contains(e)) d.toggle(e);
        for (CustomEffect e : CustomEffect.values()) if (d.effects().contains(e) && !List.of(effects).contains(e)) d.toggle(e);
        d.set(HatsuDial.DAMAGE, 99);
        dials.accept(d);
        return new Own(name, calamities, d.build());
    }

    /**
     * Los Hatsus propios más fuertes que deja montar el Creador, sin contar los puntos, al lado de las técnicas más fuertes del mod. Sin
     * Calamidades no pasan de media tabla; con las ocho, por encima de casi todas y por debajo de la más fuerte. Líneas {@code CREADOR}.
     */
    @GameTest(template = FLOOR, batch = "hatsus_propios", timeoutTicks = 12_000)
    public static void ownTechniquesKnowTheirPlace(GameTestHelper helper) {
        CustomEffect[] five = {CustomEffect.PROJECTILE, CustomEffect.BEAM, CustomEffect.IMPACT, CustomEffect.CHAIN, CustomEffect.ZONE};
        CustomEffect[] six = {CustomEffect.PROJECTILE, CustomEffect.BEAM, CustomEffect.IMPACT, CustomEffect.CHAIN, CustomEffect.ZONE, CustomEffect.SEED};
        Consumer<HatsuDraft> longest = d -> d.set(HatsuDial.DURATION, 240), echo = d -> {
            d.set(HatsuDial.ECHO, 0.4);
            d.set(HatsuDial.EMBER, 0.2);
            d.set(HatsuDial.MIRROR, 1);
        };
        List<Own> made = List.of(
                own("proyectil", 0, HatsuCastMode.CHARGE, d -> {}, CustomEffect.PROJECTILE),
                own("cinco proyectiles", 0, HatsuCastMode.CHARGE, d -> d.set(HatsuDial.MULTISHOT, 4), CustomEffect.PROJECTILE),
                own("impacto", 0, HatsuCastMode.CHARGE, d -> {}, CustomEffect.IMPACT),
                own("zona", 0, HatsuCastMode.CHARGE, longest, CustomEffect.ZONE),
                own("todo", 0, HatsuCastMode.CHARGE, longest, five),
                own("rayo canalizado", 0, HatsuCastMode.CHANNELED, d -> {}, CustomEffect.BEAM),
                own("zona canalizada", 0, HatsuCastMode.CHANNELED, longest, CustomEffect.ZONE),
                own("proyectil", 8, HatsuCastMode.CHARGE, echo, CustomEffect.PROJECTILE),
                own("semilla", 8, HatsuCastMode.CHARGE, echo, CustomEffect.SEED),
                own("todo", 8, HatsuCastMode.CHARGE, longest.andThen(echo), six),
                own("rayo canalizado", 8, HatsuCastMode.CHANNELED, echo, CustomEffect.BEAM),
                own("todo canalizado", 8, HatsuCastMode.CHANNELED, longest.andThen(echo), six));
        List<String> wrong = new ArrayList<>(), known = List.of("nen_ball", "ripper_cyclotron", "double_orb", "big_bang_impact", "rose_bomb");
        boolean breaks = NenConfig.COMMON.impactBlockDamage.get();
        NenConfig.COMMON.impactBlockDamage.set(false);
        Stage s = new Stage(helper, player(helper));
        for (Teaching t : Teaching.values()) s.cap.expedition().addBreath(t.realm);
        Map<String, Float> hits = new TreeMap<>();
        int window = 330; // caben la carga, la zona más larga y su eco
        int[] clock = {0};
        helper.onEachTick(() -> {
            int now = clock[0]++, tick = now % window, index = now / window;
            if (index >= known.size() + made.size()) {
                NenConfig.COMMON.impactBlockDamage.set(breaks);
                s.clear();
                s.p.server.getPlayerList().remove(s.p);
                float strongest = known.stream().map(hits::get).max(Float::compare).orElse(0F);
                hits.forEach((name, hit) -> {
                    if (name.startsWith("0 ") && hit > hits.get("ripper_cyclotron")) wrong.add(name + " quita " + hit + " sin ninguna Calamidad");
                    if (name.startsWith("8 ") && hit > strongest) wrong.add(name + " quita " + hit + ", más que la técnica más fuerte (" + strongest + ")");
                });
                if (hits.get("8 todo") < hits.get("ripper_cyclotron")) wrong.add("Ni con todas las Calamidades pasa de " + hits.get("8 todo"));
                if (!wrong.isEmpty()) helper.fail(String.join(" | ", wrong));
                helper.succeed();
                return;
            }
            Own own = index < known.size() ? null : made.get(index - known.size());
            String id = own == null ? known.get(index) : HatsuLookup.slotId(0);
            if (tick == 0) {
                if (own != null) s.cap.setCustomHatsu(id, own.data);
                s.reset(Objects.requireNonNull(HatsuLookup.resolve(s.cap, id)));
                if (s.tech.castMode() == HatsuCastMode.CHARGE) CastAnim.beginCharge(s.p, s.tech);
            }
            if (tick == s.tech.maxChargeTicks()) press(s.p, s.tech, true);
            if (tick == HOLD) HatsuCasting.release(s.p, s.cap);
            s.p.doTick();
            s.observe();
            if (tick < window - 1) return;
            String name = own == null ? id : own.calamities + " " + own.name;
            hits.put(name, s.lostA);
            MyHunterXH.LOGGER.info("CREADOR {} | aura {} | recarga {} s | daño {} y {} | por aura {}", name, one(s.spent), one(s.tech.cooldownTicks() / 20.0),
                    one(s.lostA), one(s.lostB), one(s.spent > 0 ? (s.lostA + s.lostB) / s.spent : 0));
            if (s.lostA <= 0) wrong.add(name + " no hace nada");
        });
    }

    private static String one(double v) { return String.format(Locale.ROOT, "%.1f", v); }

    // ── Sobre bloques y objetos ───────────────────────────────────────────────

    private static void cast(Stage s, String id) {
        HatsuTechnique tech = HatsuRegistry.get(id);
        s.cap.setNenType(tech.type());
        s.cap.learnHatsu(id);
        s.cap.getHatsuCooldowns().clear();
        s.cap.setCurrentAura(s.cap.getMaxAura());
        press(s.p, tech, false);
    }

    /** Lo que hacen con el terreno, lo que se niegan a hacer, y que negarse salga gratis. */
    @GameTest(template = FLOOR, batch = "hatsus_bloques")
    public static void techniquesRespectWhatIsValuable(GameTestHelper helper) {
        Stage s = new Stage(helper, player(helper));
        s.p.teleportTo(s.spot.x, s.spot.y, s.spot.z);
        BlockPos wall = helper.absolutePos(new BlockPos(3, 3, 5));
        s.look(Vec3.atCenterOf(wall));

        // Copiar: material sí; lo que vale por sí mismo, no.
        for (Block no : new Block[] {Blocks.DIAMOND_ORE, Blocks.DIAMOND_BLOCK, Blocks.CHEST, Blocks.OBSIDIAN}) {
            s.level.setBlockAndUpdate(wall, no.defaultBlockState());
            cast(s, "gallery_fake");
            if (!s.p.getInventory().isEmpty()) helper.fail("Se puede copiar " + no);
            if (s.cap.getCurrentAura() < s.cap.getMaxAura() || s.cap.getHatsuCooldown("gallery_fake") > 0) helper.fail("Negarse a copiar cuesta aura");
        }
        s.level.setBlockAndUpdate(wall, Blocks.OAK_PLANKS.defaultBlockState());
        cast(s, "gallery_fake");
        if (s.count(Items.OAK_PLANKS) != 16) helper.fail("Copia " + s.count(Items.OAK_PLANKS) + " tablones");
        s.p.getInventory().clearContent();

        // Midas: un bloque, mena de oro; un cofre no se toca.
        cast(s, "nen_insight");
        if (!s.level.getBlockState(wall).is(Blocks.GOLD_ORE)) helper.fail("El bloque no se vuelve mena de oro");
        s.level.setBlockAndUpdate(wall, Blocks.CHEST.defaultBlockState());
        cast(s, "nen_insight");
        if (!s.level.getBlockState(wall).is(Blocks.CHEST)) helper.fail("Se come un cofre");

        // El pico pica como su dueño: uno de madera no saca hierro; uno de diamante, el cubo entero.
        for (BlockPos pos : BlockPos.betweenClosed(wall.offset(-1, -1, -1), wall.offset(1, 1, 1))) s.level.setBlockAndUpdate(pos, Blocks.IRON_ORE.defaultBlockState());
        s.p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
        cast(s, "spiritual_message");
        if (!s.level.getBlockState(wall).is(Blocks.IRON_ORE)) helper.fail("Un pico de madera saca hierro");
        s.p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        cast(s, "spiritual_message");
        int left = 0;
        for (BlockPos pos : BlockPos.betweenClosed(wall.offset(-1, -1, -1), wall.offset(1, 1, 1))) if (!s.level.getBlockState(pos).isAir()) left++;
        if (left > 9) helper.fail("Quedan " + left + " bloques por picar"); // se apunta a la cara: el cubo va centrado en ella
        if (s.p.getMainHandItem().getDamageValue() == 0) helper.fail("El pico no se gasta");

        // La copia no se desgasta, no se copia otra vez y se deshace a su hora.
        s.p.getInventory().clearContent();
        ItemStack copy = ConjuredCopy.of(new ItemStack(Items.IRON_SWORD), s.level.getGameTime() + 5);
        s.p.setItemInHand(InteractionHand.MAIN_HAND, copy);
        if (!ConjuredCopy.isCopy(copy) || copy.isDamageableItem()) helper.fail("La copia se desgasta o no se reconoce");
        cast(s, "copy_object");
        if (s.count(Items.IRON_SWORD) != 1) helper.fail("Se copia una copia");
        helper.onEachTick(s.p::doTick);
        helper.runAfterDelay(30, () -> {
            if (s.count(Items.IRON_SWORD) != 0) helper.fail("La copia no se deshace");
            s.clear();
            s.p.server.getPlayerList().remove(s.p);
            helper.succeed();
        });
    }

    // ── Reglas comunes ────────────────────────────────────────────────────────

    /** No se apunta a través de una pared, no se hiere a los tuyos y nadie ve a quien no puede ver. */
    @GameTest(template = FLOOR, batch = "hatsus_reglas")
    public static void aimAndMindsFollowTheRules(GameTestHelper helper) {
        Stage s = new Stage(helper, player(helper));
        s.reset(HatsuRegistry.get("aura_radiation"));
        if (Aim.target(s.p, 10) != s.a) helper.fail("No apunta a quien mira");
        List<BlockPos> wall = new ArrayList<>();
        for (int x = 1; x <= 5; x++) for (int y = 2; y <= 4; y++) wall.add(helper.absolutePos(new BlockPos(x, y, 3)));
        for (BlockPos pos : wall) s.level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        if (Aim.target(s.p, 10) != null) helper.fail("Apunta a través de una pared");
        for (BlockPos pos : wall) s.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());

        Wolf pet = Objects.requireNonNull(EntityType.WOLF.spawn(s.level, BlockPos.containing(s.at(-1, 0, 1)), MobSpawnType.EVENT));
        pet.tame(s.p);
        pet.setNoAi(true);
        cast(s, "aura_radiation");
        if (pet.getHealth() < pet.getMaxHealth()) helper.fail("Hiere a tu mascota");
        if (Stage.life(s.a) >= s.a.getMaxHealth() + 2000) helper.fail("No hiere al enemigo");

        // Ciego, pierde a quien no tenga encima; en cuanto lo tiene encima, ya no.
        s.a.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 40));
        if (s.a.getTarget() != null) helper.fail("El ciego te sigue viendo");
        s.a.setTarget(s.p);
        if (s.a.getTarget() != null) helper.fail("El ciego te vuelve a encontrar");
        s.p.teleportTo(s.a.getX(), s.a.getY(), s.a.getZ() - 1);
        s.a.setTarget(s.p);
        if (s.a.getTarget() != s.p) helper.fail("Ni teniéndote encima te nota");

        // Controlado, no te toca a ti; y uno demasiado grande no se deja.
        if (MobMinds.puppet(s.p, s.b, 100, 150)) helper.fail("Controla a quien tiene mil de vida");
        s.health(s.b, 40);
        if (!MobMinds.puppet(s.p, s.b, 100, 150) || !MobMinds.isPuppetOf(s.p, s.b)) helper.fail("No controla a un enemigo corriente");
        s.b.setTarget(s.p);
        if (s.b.getTarget() == s.p) helper.fail("Tu marioneta te ataca");

        // Clavado de verdad: no anda, y se le corta el Nen.
        NenControl.stun(s.a, 40);
        if (s.a.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0) helper.fail("Clavado, y anda");
        if (!NenControl.isSilenced(s.a)) helper.fail("Aturdido, y conserva el Nen");

        // Analizado, recibe más.
        float plain = blow(s, s.b);
        s.b.addEffect(new MobEffectInstance(ModEffects.ANALYZED, 100));
        float read = blow(s, s.b);
        if (Math.abs(read / plain - 1 - NenConfig.COMMON.hatsuAnalyzedBonus.get()) > 0.02) helper.fail("Analizado recibe " + read + " y no " + plain);
        s.clear();
        s.p.server.getPlayerList().remove(s.p);
        helper.succeed();
    }

    private static float blow(Stage s, Mob foe) {
        foe.setHealth(foe.getMaxHealth());
        foe.invulnerableTime = 0;
        foe.hurt(s.p.damageSources().playerAttack(s.p), 4.0F);
        return foe.getMaxHealth() - foe.getHealth();
    }
}
