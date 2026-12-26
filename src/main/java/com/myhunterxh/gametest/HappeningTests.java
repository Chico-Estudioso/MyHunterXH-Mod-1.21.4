package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.CarcassEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.happening.Happening;
import com.myhunterxh.happening.HappeningKind;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.happening.Talk;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.Stances;
import com.myhunterxh.shop.ShopCatalog;
import com.myhunterxh.shop.ShopEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Un mundo que se mueve: los cuatro sucesos de principio a fin, lo que se dice de cada cual y la gente que se aparta de los golpes. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HappeningTests {

    private static final String FLOOR = "test_floor";
    /** Lo que tarda en aparecer lo que haya, y en darse cuenta de que ha acabado. */
    private static final int BEAT = 4;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
    private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_SWORD};
    private static final Item[] DIAMOND = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD};
    private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SWORD};

    private HappeningTests() {}

    // ── Escenario ─────────────────────────────────────────────────────────────

    static ServerPlayer join(GameTestHelper helper, int level) {
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        p.setGameMode(GameType.SURVIVAL);
        MockPlayers.ready(p);
        INenCapability cap = cap(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        at(p, level);
        return p;
    }

    /** Como iría de verdad a ese nivel. Igual que en {@code FoeTests}. */
    private static void at(ServerPlayer p, int level) {
        INenCapability cap = cap(p);
        Item[] gear = level >= 62 ? NETHERITE : level >= 23 ? DIAMOND : IRON;
        for (int i = 0; i < gear.length; i++) p.setItemSlot(SLOTS[i], new ItemStack(gear[i]));
        p.doTick();
        cap.setHunterXP(NenProgression.xpForLevel(level));
        int attribute = Math.min(85, level), trained = Math.min(attribute, NenConfig.COMMON.attrTrainedMax.get());
        for (HunterAttribute a : HunterAttribute.values()) {
            cap.setAttributeEffort(a, HunterAttributes.effortFor(trained));
            cap.setAttributePoints(a, attribute - trained);
        }
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        cap.setNenActivated(true);
        Stances.enter(p, cap, NenTechnique.TEN);
        NenAttributes.update(p, cap);
        HunterAttributes.apply(p, cap);
        p.setHealth(p.getMaxHealth());
    }

    private static INenCapability cap(ServerPlayer p) { return NenCapabilityProvider.get(p); }
    private static Talk.Word word(ServerPlayer p) { return cap(p).talk().word(p.level().getGameTime()); }

    /** Solo esta sala: un poco más allá está la de al lado, con su gente. */
    private static AABB room(GameTestHelper helper) { return helper.getBounds().inflate(2); }

    private static List<Mob> mobs(GameTestHelper helper) { return helper.getLevel().getEntitiesOfClass(Mob.class, room(helper), Mob::isAlive); }

    private static Happening open(GameTestHelper helper, ServerPlayer p, HappeningKind kind) {
        return Happenings.open(p, kind, helper.absolutePos(new BlockPos(4, 2, 4)), true);
    }

    private static void kill(ServerPlayer p, LivingEntity e) {
        for (int i = 0; i < 40 && e.isAlive(); i++) {
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), 100000);
        }
    }

    private static void bye(GameTestHelper helper, ServerPlayer p) {
        mobs(helper).forEach(m -> m.discard());
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean right, String wrong) { if (!right) helper.fail(wrong); }

    // ── Los cuatro ────────────────────────────────────────────────────────────

    /** Enorme, con el nivel de quien la encuentra, y al caer deja un cuerpo que se despieza con ese nivel. */
    @GameTest(template = FLOOR)
    public static void giantPreyIsButcheredAtItsLevel(GameTestHelper helper) {
        ServerPlayer p = join(helper, 40);
        p.getInventory().add(new ItemStack(ModItems.HUNTING_KNIFE.get()));
        open(helper, p, HappeningKind.PREY);
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            List<Mob> all = mobs(helper);
            check(helper, all.size() == 1, "Presas: " + all);
            Mob beast = all.getFirst();
            beast.setNoAi(true);
            int level = Happenings.giantLevel(beast);
            check(helper, level == cap(p).getHunterLevel(), "Nivel " + level);
            check(helper, beast.getScale() > 1.2 && beast.hasCustomName(), "No es enorme: " + beast.getScale());
            check(helper, Happenings.of(p) != null, "Se ha acabado nada más empezar");
            kill(p, beast);
        }).thenExecuteAfter(BEAT, () -> {
            check(helper, Happenings.of(p) == null, "No se acaba al vencerla");
            List<CarcassEntity> bodies = helper.getLevel().getEntitiesOfClass(CarcassEntity.class, room(helper));
            check(helper, bodies.size() == 1 && bodies.getFirst().preyLevel() == cap(p).getHunterLevel(), "Cuerpos: " + bodies.stream().map(CarcassEntity::preyLevel).toList());
            bodies.forEach(b -> b.discard());
            bye(helper, p);
        });
    }

    /** Aguanta lo mismo le pegue quien le pegue, no atiende hasta que está a salvo, y solo entonces hace precio. */
    @GameTest(template = FLOOR)
    public static void caravanIsWorthSaving(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        open(helper, p, HappeningKind.CARAVAN);
        ShopEntry bread = ShopCatalog.COMERCIANTE.getFirst();
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            List<Mob> all = mobs(helper);
            all.forEach(m -> m.setNoAi(true));
            WorldNpcEntity merchant = (WorldNpcEntity) all.stream().filter(Happenings::isMerchant).findFirst().orElseThrow();
            List<Mob> foes = all.stream().filter(m -> m != merchant).toList();
            check(helper, foes.size() == NenConfig.COMMON.happenCaravanFoes.get(), "La asaltan " + foes.size());
            check(helper, foes.stream().allMatch(f -> f.getTarget() == merchant), "No van a por quien vende");
            for (float hit : new float[] {1, 5000}) {
                merchant.setHealth(merchant.getMaxHealth());
                merchant.invulnerableTime = 0;
                merchant.hurt(foes.getFirst().damageSources().mobAttack(foes.getFirst()), hit);
                float lost = merchant.getMaxHealth() - merchant.getHealth(), want = merchant.getMaxHealth() / NenConfig.COMMON.happenCaravanBlows.get();
                check(helper, lost > 0 && lost < want * 1.6, "Un golpe de " + hit + " le quita " + lost + " y tocaba " + want);
            }
            check(helper, !Happenings.isSaved(merchant) && !Happenings.canBargain(p), "Hace precio antes de estar a salvo");
            foes.forEach(f -> kill(p, f));
        }).thenExecuteAfter(BEAT, () -> {
            check(helper, Happenings.canBargain(p), "No hace precio a quien la ha salvado");
            check(helper, word(p) == Talk.Word.GOOD, "No se habla bien de quien la salva");
            long now = p.level().getGameTime();
            check(helper, ShopCatalog.price("caravana", bread, cap(p), now) == bread.basePriceJenny() / 2, "No es la mitad: " + ShopCatalog.price("caravana", bread, cap(p), now));
            mobs(helper).forEach(m -> m.discard());
            bye(helper, p);
        });
    }

    /** Si acaban con quien vende, se ha perdido, y no se dice nada de nadie. */
    @GameTest(template = FLOOR)
    public static void caravanCanBeLost(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        open(helper, p, HappeningKind.CARAVAN);
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            List<Mob> all = mobs(helper);
            all.forEach(m -> m.setNoAi(true));
            Mob merchant = all.stream().filter(Happenings::isMerchant).findFirst().orElseThrow(), foe = all.stream().filter(m -> !Happenings.isMerchant(m)).findFirst().orElseThrow();
            int hits = 0;
            for (; hits < 200 && merchant.isAlive(); hits++) {
                merchant.invulnerableTime = 0;
                merchant.hurt(foe.damageSources().mobAttack(foe), 5000);
            }
            check(helper, hits >= NenConfig.COMMON.happenCaravanBlows.get() * 0.6 && hits < 200, "Aguanta " + hits + " golpes");
        }).thenExecuteAfter(BEAT, () -> {
            check(helper, Happenings.of(p) == null, "No se da por perdida");
            check(helper, word(p) == Talk.Word.NONE, "Se dice algo de quien no ha hecho nada");
            check(helper, mobs(helper).isEmpty(), "Quedan sueltos: " + mobs(helper));
            bye(helper, p);
        });
    }

    /** Paga y da que hablar. */
    @GameTest(template = FLOOR)
    public static void wantedPays(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        open(helper, p, HappeningKind.WANTED);
        int xp = cap(p).getHunterXP(), jenny = cap(p).getJenny();
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            List<Mob> all = mobs(helper);
            check(helper, all.size() == 1 && all.getFirst().hasCustomName(), "Se busca a " + all);
            all.getFirst().setNoAi(true);
            kill(p, all.getFirst());
        }).thenExecuteAfter(BEAT, () -> {
            check(helper, Happenings.of(p) == null && word(p) == Talk.Word.GOOD, "No se acaba, o no se habla bien");
            check(helper, cap(p).getHunterXP() > xp && cap(p).getJenny() > jenny, "No paga");
            helper.getLevel().getEntitiesOfClass(CarcassEntity.class, room(helper)).forEach(b -> b.discard());
            bye(helper, p);
        });
    }

    /** Se posa sin romper nada, y al deshacerse se lleva solo lo suyo. */
    @GameTest(template = FLOOR)
    public static void rockLeavesNoTrace(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        var level = helper.getLevel();
        BlockPos chest = helper.absolutePos(new BlockPos(4, 2, 3)), built = helper.absolutePos(new BlockPos(4, 3, 5));
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        open(helper, p, HappeningKind.ROCK);
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            check(helper, level.getBlockState(chest).is(Blocks.CHEST), "Aplasta lo que había");
            List<BlockPos> ore = blocks(helper, ModBlocks.NEN_ORE.get());
            check(helper, ore.size() == NenConfig.COMMON.happenRockOre.get(), "Mena: " + ore.size());
            check(helper, !level.getBlockState(built).isAir(), "La roca no llega hasta ahí");
            ore.forEach(at -> level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
            level.setBlockAndUpdate(built, Blocks.OAK_PLANKS.defaultBlockState()); // alguien la pica y construye en su sitio
        }).thenExecuteAfter(24, () -> {
            check(helper, Happenings.of(p) == null, "No se acaba al quedarse sin mena");
            check(helper, blocks(helper, Blocks.BLACKSTONE).isEmpty() && blocks(helper, Blocks.MAGMA_BLOCK).isEmpty(), "Quedan restos");
            check(helper, level.getBlockState(chest).is(Blocks.CHEST), "Se lleva el cofre: " + level.getBlockState(chest));
            check(helper, level.getBlockState(built).is(Blocks.OAK_PLANKS), "Se lleva lo construido: " + level.getBlockState(built));
            level.removeBlock(chest, false);
            level.removeBlock(built, false);
            bye(helper, p);
        });
    }

    private static List<BlockPos> blocks(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(6, 6, 6)))) {
            if (helper.getLevel().getBlockState(at).is(block)) out.add(at.immutable());
        }
        return out;
    }

    // ── Lo que no puede pasar ─────────────────────────────────────────────────

    /** Al irse se recoge, al volver está otra vez, y lo que venga del disco no entra. */
    @GameTest(template = FLOOR)
    public static void nothingIsLeftBehind(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        Vec3 near = p.position();
        open(helper, p, HappeningKind.WANTED);
        helper.startSequence().thenExecuteAfter(BEAT, () -> {
            check(helper, mobs(helper).size() == 1, "No aparece");
            Mob foe = mobs(helper).getFirst();
            foe.setNoAi(true);
            check(helper, NeoForge.EVENT_BUS.post(new EntityJoinLevelEvent(foe, helper.getLevel(), true)).isCanceled(), "Vuelve del disco cuando su suceso ya no existe");
            check(helper, !NeoForge.EVENT_BUS.post(new EntityJoinLevelEvent(foe, helper.getLevel(), false)).isCanceled(), "No deja que aparezca");
            p.setPos(near.add(120, 0, 0));
        }).thenExecuteAfter(BEAT, () -> {
            check(helper, mobs(helper).isEmpty(), "Se queda suelto al alejarse");
            check(helper, Happenings.of(p) != null, "Se olvida al alejarse");
            p.setPos(near);
        }).thenExecuteAfter(BEAT, () -> {
            check(helper, mobs(helper).size() == 1, "No vuelve al acercarse");
            mobs(helper).forEach(m -> m.setNoAi(true));
            kill(p, mobs(helper).getFirst());
        }).thenExecuteAfter(BEAT, () -> {
            helper.getLevel().getEntitiesOfClass(CarcassEntity.class, room(helper)).forEach(b -> b.discard());
            bye(helper, p);
        });
    }

    /** El que toca solo sale a la distancia que dice, con uno a la vez y sin repetir el último. */
    @GameTest(template = FLOOR)
    public static void oneAtATimeAndFarEnough(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        HappeningKind last = null;
        for (int i = 0; i < 6; i++) {
            Happening h = Happenings.start(p, null);
            check(helper, h != null, "No encuentra dónde");
            double far = Math.sqrt(p.blockPosition().distSqr(h.at()));
            check(helper, far >= NenConfig.COMMON.happenFrom.get() - 2 && far <= NenConfig.COMMON.happenTo.get() + 2, "Sale a " + far);
            check(helper, h.kind != last, "Sale dos veces seguidas " + last);
            check(helper, Happenings.start(p, null) == null, "Salen dos a la vez");
            check(helper, cap(p).talk().waits() == NenConfig.COMMON.happenEvery.get() * 60, "Espera " + cap(p).talk().waits());
            last = h.kind;
            Happenings.drop(p);
        }
        BlockPos o = BlockPos.ZERO;
        for (var way : List.of(new Object[] {"s", o.south(50)}, new Object[] {"n", o.north(50)}, new Object[] {"e", o.east(50)}, new Object[] {"w", o.west(50)},
                new Object[] {"se", o.south(50).east(50)}, new Object[] {"nw", o.north(50).west(48)})) {
            String wind = Happenings.wind(o, (BlockPos) way[1]);
            check(helper, wind.equals(way[0]), "Dice " + wind + " y cae al " + way[0]);
        }
        bye(helper, p);
    }

    // ── Lo que se dice ────────────────────────────────────────────────────────

    /** Matar a quien no pelea sube los precios; se olvida solo, lo último es lo que cuenta y al renacer nadie se acuerda. */
    @GameTest(template = FLOOR)
    public static void wordGetsAround(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        ShopEntry entry = ShopCatalog.COMERCIANTE.get(4);
        long now = p.level().getGameTime();
        int normal = ShopCatalog.price("comerciante", entry, cap(p), now);
        WorldNpcEntity villager = helper.spawn(ModWorldNpcs.ALDEANO_CAZADOR.get(), new BlockPos(3, 2, 3));
        kill(p, villager);
        check(helper, word(p) == Talk.Word.BAD, "Nadie se entera");
        int dear = ShopCatalog.price("comerciante", entry, cap(p), now);
        check(helper, dear == Math.round(normal * (1 + NenConfig.COMMON.talkBad.get())), "De " + normal + " a " + dear);
        check(helper, cap(p).talk().word(now + Math.round(NenConfig.COMMON.talkDays.get() * 24000) + 1) == Talk.Word.NONE, "No se olvida nunca");
        Happenings.say(p, Talk.Word.GOOD);
        check(helper, word(p) == Talk.Word.GOOD && ShopCatalog.price("comerciante", entry, cap(p), now) < normal, "Lo último no es lo que cuenta");

        var registries = p.registryAccess();
        NenCapability back = new NenCapability(), after = new NenCapability();
        var saved = ((NenCapability) cap(p)).serializeNBT(registries);
        back.deserializeNBT(registries, saved);
        check(helper, back.talk().word(now) == Talk.Word.GOOD, "No se guarda");
        after.deserializeNBT(registries, Rebirth.reborn(saved, Rebirth.survivor(cap(p), ""), 0.5, registries));
        check(helper, after.talk().word(now) == Talk.Word.NONE, "Se acuerdan de alguien que ha renacido");
        helper.getLevel().getEntitiesOfClass(CarcassEntity.class, room(helper)).forEach(b -> b.discard());
        bye(helper, p);
    }

    /** Con todas las rebajas a la vez, comprar para vender no da dinero. */
    @GameTest(template = FLOOR)
    public static void nobodyLivesOffResale(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        cap(p).addReputationAssociation(5000);
        Happenings.say(p, Talk.Word.GOOD);
        long now = p.level().getGameTime();
        List<String> wrong = new ArrayList<>();
        for (String vendor : List.of("comerciante", "caravana", "tematico", "mercado_negro", "naipe")) {
            for (ShopEntry buy : ShopCatalog.forVendor(vendor)) {
                double each = (double) ShopCatalog.price(vendor, buy, cap(p), now) / buy.stack().getCount();
                for (String to : List.of("comerciante", "naipe")) {
                    for (ShopEntry sell : ShopCatalog.sellListFor(to)) {
                        if (!ItemStack.isSameItem(sell.stack(), buy.stack())) continue;
                        double back = (double) sell.basePriceJenny() / sell.stack().getCount();
                        if (back > each) wrong.add(buy.stack().getItem() + " cuesta " + each + " en " + vendor + " y se vende por " + back);
                    }
                }
            }
        }
        check(helper, wrong.isEmpty(), String.join(" | ", wrong));
        bye(helper, p);
    }

    // ── La gente ──────────────────────────────────────────────────────────────

    /** Quien no pelea se aparta de una pelea, y ningún Hatsu le apunta. Quien sí pelea, ni una cosa ni la otra. Sola: huye también de los golpes de la sala de al lado. */
    @GameTest(template = FLOOR, batch = "apartarse")
    public static void peopleKeepClear(GameTestHelper helper) {
        ServerPlayer p = join(helper, 30);
        WorldNpcEntity villager = helper.spawn(ModWorldNpcs.ALDEANO_CAZADOR.get(), new BlockPos(3, 2, 3)), thug = helper.spawn(ModWorldNpcs.MATON.get(), new BlockPos(2, 2, 3));
        thug.setNoAi(true);
        check(helper, villager.isCivilian() && !thug.isCivilian(), "No distingue quién pelea");
        check(helper, Aim.friend(p, villager) && !Aim.friend(p, thug), "Un Hatsu apunta a quien no pelea, o perdona a quien sí");
        check(helper, !villager.isAlarmed(), "Se asusta sin motivo");
        thug.hurt(p.damageSources().playerAttack(p), 1);
        check(helper, villager.isAlarmed(), "No se entera de una pelea al lado");
        double before = villager.distanceTo(thug);
        helper.startSequence().thenExecuteAfter(40, () -> {
            check(helper, villager.distanceTo(thug) > before + 0.8, "No se aparta: de " + before + " a " + villager.distanceTo(thug) + ", y huye de " + villager.alarmedFrom().subtract(thug.position()));
            bye(helper, p);
        });
    }

    // ── Cuánto dura y cuánto pega ─────────────────────────────────────────────

    /** Lo que se nota jugando, medido con golpes de verdad: la presa y a quien se busca, a cinco niveles. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void theyAreAMatch(GameTestHelper helper) {
        ServerPlayer p = join(helper, 1);
        List<String> wrong = new ArrayList<>();
        GameTestSequence seq = helper.startSequence();
        for (HappeningKind kind : List.of(HappeningKind.PREY, HappeningKind.WANTED)) {
            for (int level : new int[] {1, 12, 23, 62, 100}) {
                seq.thenExecuteAfter(BEAT, () -> {
                    at(p, level);
                    open(helper, p, kind);
                }).thenExecuteAfter(BEAT, () -> {
                    Mob foe = mobs(helper).getFirst();
                    foe.setNoAi(true);
                    float hit = kind == HappeningKind.PREY ? Happenings.giantDamage(level) : (float) foe.getAttributeValue(Attributes.ATTACK_DAMAGE);
                    p.setHealth(p.getMaxHealth());
                    p.invulnerableTime = 0;
                    p.hurt(p.damageSources().mobAttack(foe), hit);
                    double bite = (p.getMaxHealth() - p.getHealth()) / p.getMaxHealth();
                    p.setHealth(p.getMaxHealth());
                    int blows = 0;
                    for (; blows < 200 && foe.isAlive(); blows++) {
                        foe.invulnerableTime = 0;
                        foe.hurt(p.damageSources().playerAttack(p), (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    }
                    MyHunterXH.LOGGER.info("SUCESO {} {} con {} | {} golpes | quita {} %", kind.id, EntityType.getKey(foe.getType()).getPath(), level, blows, String.format(Locale.ROOT, "%.1f", 100 * bite));
                    if (blows < 2 || blows > 60) wrong.add(kind.id + " a nivel " + level + " aguanta " + blows);
                    if (bite < 0.005 || bite > 0.3) wrong.add(kind.id + " a nivel " + level + " quita " + bite);
                    helper.getLevel().getEntitiesOfClass(CarcassEntity.class, room(helper)).forEach(b -> b.discard());
                });
            }
        }
        seq.thenExecuteAfter(BEAT, () -> {
            check(helper, wrong.isEmpty(), String.join(" | ", wrong));
            helper.getLevel().getEntitiesOfClass(CarcassEntity.class, room(helper)).forEach(b -> b.discard());
            bye(helper, p);
        });
    }
}
