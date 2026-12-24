package com.myhunterxh.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.card.CardCategory;
import com.myhunterxh.card.CardDef;
import com.myhunterxh.card.CardEvents;
import com.myhunterxh.card.CardRarity;
import com.myhunterxh.card.CardUse;
import com.myhunterxh.card.Cards;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.NenBeastEntity;
import com.myhunterxh.entity.SmokeSoldierEntity;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Pruebas de las cartas: que no falte nada y que cada una haga lo que dice. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CardTests {

    private static final String FLOOR = "test_floor";

    private CardTests() {}

    private static JsonObject json(String path) {
        try (var in = CardTests.class.getResourceAsStream("/assets/" + MyHunterXH.MOD_ID + "/" + path)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException(path, e);
        }
    }

    /** Cada carta tiene objeto, dibujo y textos en los dos idiomas. */
    @GameTest(template = FLOOR)
    public static void cardsAreComplete(GameTestHelper helper) {
        List<String> missing = new ArrayList<>();
        JsonObject es = json("lang/es_es.json"), en = json("lang/en_us.json");
        for (CardDef c : Cards.all()) {
            boolean boss = c.category() == CardCategory.BOSS;
            String art = boss ? "boss_emblem_" + c.id().substring(5) : "card_emblem_" + c.id();
            if (Cards.displayItem(c.id()) == null) missing.add(c.id() + " (objeto)");
            else if (!es.has(Cards.displayItem(c.id()).getDescriptionId())) missing.add(c.id() + " (nombre)");
            if (CardTests.class.getResource("/assets/" + MyHunterXH.MOD_ID + "/textures/item/" + art + ".png") == null) missing.add(c.id() + " (dibujo)");
            if (json("items/" + (boss ? "boss_card_" + c.id().substring(5) : "card_" + c.id()) + ".json") == null) missing.add(c.id() + " (modelo)");
            for (JsonObject lang : new JsonObject[] {es, en}) {
                if (!lang.has("card.desc.myhunterxh." + c.id())) missing.add(c.id() + " (texto)");
            }
            if (!boss && c.effect() == null) missing.add(c.id() + " (efecto)");
        }
        if (!missing.isEmpty()) helper.fail("Cartas a medias: " + missing);
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper, int x) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(x + 0.5, 2, 2.5));
        p.teleportTo(at.x, at.y, at.z);
        p.setClientLoaded(true);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.CONJURER);
        cap.setMaxAura(100);
        return p;
    }

    /** Usa una carta y comprueba si se ha gastado. */
    private static void use(GameTestHelper helper, ServerPlayer p, String id, boolean works) {
        INenCapability cap = NenCapabilityProvider.get(p);
        int before = cap.getCardCount(id);
        cap.addCard(id, 1);
        boolean done = CardUse.use(p, id);
        if (done != works) helper.fail(id + (works ? " no hace nada" : " funciona cuando no debía"));
        if (cap.getCardCount(id) != before + (works ? 0 : 1)) helper.fail(id + (works ? " no se gasta" : " se gasta sin servir"));
    }

    /** Cada carta hace lo suyo, y la que no sirve de nada en ese momento no se gasta. */
    @GameTest(template = FLOOR)
    public static void cardsDoWhatTheySay(GameTestHelper helper) {
        ServerPlayer p = player(helper, 2);
        var level = helper.getLevel();
        // Sin nada que arreglar, ninguna de estas se gasta.
        for (String id : new String[] {"cleanse", "repair", "breath", "sanctuary"}) use(helper, p, id, false);

        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        use(helper, p, "cleanse", true);
        if (p.hasEffect(MobEffects.POISON)) helper.fail("La Purga no quita el veneno");

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(sword.getMaxDamage() - 1);
        p.setItemSlot(EquipmentSlot.MAINHAND, sword);
        use(helper, p, "repair", true);
        if (sword.getDamageValue() > sword.getMaxDamage() * 0.51) helper.fail("Las Manos de Herrero dejan la espada en " + sword.getDamageValue());

        p.setHealth(3.0F);
        use(helper, p, "breath", true);
        if (p.getHealth() < p.getMaxHealth()) helper.fail("El Aliento no cura del todo");

        ItemEntity loose = new ItemEntity(level, p.getX() + 10, p.getY() + 1, p.getZ(), new ItemStack(Items.DIAMOND));
        level.addFreshEntity(loose);
        use(helper, p, "magnet", true);
        if (loose.distanceTo(p) > 1) helper.fail("El Imán no trae el objeto");
        loose.discard();

        p.getFoodData().setFoodLevel(3);
        use(helper, p, "feast", true);
        if (p.getFoodData().getFoodLevel() < 20) helper.fail("El Banquete no quita el hambre");

        use(helper, p, "beast_smoke", true);
        List<SmokeSoldierEntity> smoke = level.getEntitiesOfClass(SmokeSoldierEntity.class, p.getBoundingBox().inflate(6));
        if (smoke.size() != 3) helper.fail("Salen " + smoke.size() + " soldados de humo");
        use(helper, p, "insight", true);
        if (!smoke.getFirst().hasEffect(MobEffects.GLOWING)) helper.fail("La Mirada no enseña a nadie");
        smoke.forEach(net.minecraft.world.entity.Entity::discard);

        use(helper, p, "beast_guardian", true);
        List<NenBeastEntity> beasts = level.getEntitiesOfClass(NenBeastEntity.class, p.getBoundingBox().inflate(6));
        if (beasts.size() != 1 || !beasts.getFirst().isLent()) helper.fail("El Guardián no viene prestado");
        beasts.forEach(net.minecraft.world.entity.Entity::discard);

        for (CardDef c : Cards.all()) {
            boolean checked = List.of("cleanse", "repair", "breath", "sanctuary", "magnet", "feast", "beast_smoke", "insight", "beast_guardian",
                    "return").contains(c.id());
            if (c.category() != CardCategory.BOSS && !checked) use(helper, p, c.id(), true);
        }
        p.closeContainer();
        use(helper, p, "return", true);
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Muro, Espejo, Fénix y Lección: lo que hacen mientras duran. */
    @GameTest(template = FLOOR)
    public static void lastingCardsWork(GameTestHelper helper) {
        var level = helper.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = player(helper, 4);
        Zombie foe = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 5, 2, 5);
        p.setHealth(p.getMaxHealth());

        use(helper, p, "ward", true);
        p.invulnerableTime = 0;
        p.hurtServer(level, level.damageSources().mobAttack(foe), 6.0F);
        if (p.getHealth() < p.getMaxHealth()) helper.fail("El Muro no para el golpe");
        if (p.hasEffect(ModEffects.CARD_WARD)) helper.fail("El Muro no se gasta");
        p.invulnerableTime = 0;
        p.hurtServer(level, level.damageSources().mobAttack(foe), 6.0F);
        if (p.getHealth() >= p.getMaxHealth()) helper.fail("El Muro para dos golpes");

        use(helper, p, "mirror", true);
        float had = foe.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(level, level.damageSources().mobAttack(foe), 6.0F);
        if (foe.getHealth() >= had) helper.fail("El Espejo no devuelve daño");

        if (CardEvents.lesson(p, 100) != 100) helper.fail("La Lección cuenta sin haberla usado");
        use(helper, p, "lesson", true);
        if (CardEvents.lesson(p, 100) != 150) helper.fail("La Lección da " + CardEvents.lesson(p, 100));

        use(helper, p, "beast_phoenix", true);
        p.removeEffect(ModEffects.CARD_MIRROR);
        p.invulnerableTime = 0;
        p.hurtServer(level, level.damageSources().mobAttack(foe), 1000.0F);
        if (!p.isAlive() || p.getHealth() < p.getMaxHealth() * 0.45F) helper.fail("El Fénix no levanta: " + p.getHealth());
        if (p.hasEffect(ModEffects.CARD_PHOENIX)) helper.fail("El Fénix sirve más de una vez");
        foe.discard();
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** La misma carta no se repite hasta que recarga, aunque queden copias. Otra distinta sí se puede usar. */
    @GameTest(template = FLOOR)
    public static void cardsRecharge(GameTestHelper helper) {
        ServerPlayer p = player(helper, 2);
        INenCapability cap = NenCapabilityProvider.get(p);
        use(helper, p, "mirror", true);
        p.removeEffect(ModEffects.CARD_MIRROR);
        use(helper, p, "mirror", false);
        use(helper, p, "ward", true);

        int left = CardUse.recharging(cap, Cards.byId("mirror"));
        if (left <= NenConfig.COMMON.cardSeconds("mirror") * 20 * 5) helper.fail("El Espejo se recarga en " + left + " ticks");
        // Salir y volver a entrar no la salta.
        NenCapability loaded = new NenCapability();
        loaded.deserializeNBT(p.registryAccess(), ((NenCapability) cap).serializeNBT(p.registryAccess()));
        if (CardUse.recharging(loaded, Cards.byId("mirror")) != left) helper.fail("La recarga no se guarda");
        // Cuanto más rara, más tarda.
        for (int i = 1; i < CardRarity.values().length; i++) {
            if (NenConfig.COMMON.cardRechargeSeconds(CardRarity.values()[i]) < NenConfig.COMMON.cardRechargeSeconds(CardRarity.values()[i - 1])) {
                helper.fail("Una carta " + CardRarity.values()[i] + " se recarga antes que una más común");
            }
        }
        cap.setHatsuCooldown(CardUse.rechargeKey("mirror"), 0);
        use(helper, p, "mirror", true);
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** Al azar salen todas las que no son de jefe, y nunca por debajo de la rareza pedida. */
    @GameTest(template = FLOOR)
    public static void randomCardsRespectRarity(GameTestHelper helper) {
        RandomSource random = RandomSource.create(7);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < 20_000; i++) {
            seen.add(Cards.random(random, CardRarity.G).id());
            CardDef good = Cards.random(random, CardRarity.C);
            if (good.rarity().compareTo(CardRarity.C) < 0 || good.category() == CardCategory.BOSS) helper.fail("Sale " + good.id());
        }
        long all = Cards.all().stream().filter(c -> c.category() != CardCategory.BOSS).count();
        if (seen.size() != all) helper.fail("Solo salen " + seen.size() + " de " + all);
        helper.succeed();
    }
}
