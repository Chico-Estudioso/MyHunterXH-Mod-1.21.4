package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.items.AuraVialItem;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.PrestigeActionPacket.Kind;
import com.myhunterxh.network.TrackerPacket;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.MineralVeins;
import com.myhunterxh.prestige.Offering;
import com.myhunterxh.prestige.Pouch;
import com.myhunterxh.prestige.PrestigeEvents;
import com.myhunterxh.prestige.PrestigeGear;
import com.myhunterxh.prestige.PrestigeState;
import com.myhunterxh.prestige.PrestigeTool;
import com.myhunterxh.prestige.Tracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;

/** Pruebas de los minerales del prestigio: la ofrenda, las vetas, el Equipo del Cazador y el temple. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PrestigeTests {

    private static final String FLOOR = "test_floor";

    private PrestigeTests() {}

    // ── Ayudas ────────────────────────────────────────────────

    /** Alguien que ha renacido {@code rebirths} veces y ya ha elegido su habilidad nata. */
    private static ServerPlayer reborn(GameTestHelper helper, int rebirths) {
        helper.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setPos(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        p.setGameMode(GameType.SURVIVAL);
        p.setClientLoaded(true);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        cap.innate().setRebirths(rebirths);
        cap.innate().setBuild(new InnateBuild(InnateAbility.PULSO, new int[] {1, 1, 0}, Set.of(), com.myhunterxh.nen.ElementAffinity.NONE));
        return p;
    }

    private static void bye(GameTestHelper helper, ServerPlayer p) {
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    private static int count(ServerPlayer p, Item item) { return Pouch.count(p, s -> s.is(item)); }

    private static ItemEntity drop(ServerPlayer p, ItemStack stack) {
        ItemEntity item = new ItemEntity(p.level(), p.getX(), p.getY(), p.getZ(), stack);
        item.setNoPickUpDelay();
        p.level().addFreshEntity(item);
        return item;
    }

    // ── Lo que se guarda ──────────────────────────────────────────

    /** El equipo pasa entero por el guardado, por la muerte y por renacer. */
    @GameTest(template = FLOOR)
    public static void gearSurvivesEverything(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        NenCapability cap = new NenCapability();
        cap.innate().setRebirths(2);
        PrestigeState s = cap.prestige();
        s.add(PrestigeTool.ZURRON);
        s.add(PrestigeTool.FAJA);
        s.add(PrestigeTool.MEMORIA);
        s.flip(PrestigeTool.FAJA);
        s.flip(PrestigeTool.MEMORIA); // no se puede apagar
        s.offer("minecraft:cow");
        s.setBeacon(1, new PrestigeState.Beacon(helper.getLevel().dimension().location(), new BlockPos(10, 70, -4), 90));
        s.swap(List.of("nen_ball", "", ""), 2);
        s.pouch().setItem(5, HuntPartItem.create(PartKind.HIDE, "minecraft:cow", Grade.B, 7));

        CompoundTag full = cap.serializeNBT(registries);
        NenCapability read = new NenCapability(), died = new NenCapability(), again = new NenCapability();
        read.deserializeNBT(registries, full);
        died.copyFrom(cap);
        again.deserializeNBT(registries, Rebirth.reborn(full, "", 0.5, registries));
        for (NenCapability after : List.of(read, died, again)) {
            PrestigeState t = after.prestige();
            String who = after == read ? "guardar" : after == died ? "morir" : "renacer";
            if (!t.save(registries).equals(s.save(registries))) helper.fail("Al " + who + " cambia el equipo: " + t.save(registries));
            if (!t.uses(PrestigeTool.ZURRON) || t.uses(PrestigeTool.FAJA) || !t.owns(PrestigeTool.FAJA) || !t.uses(PrestigeTool.MEMORIA)) helper.fail("Al " + who + " cambia qué está encendido");
            if (!t.hasOffered("minecraft:cow") || t.beacon(1) == null || t.loadout() != 2 || !t.loadout(0).contains("nen_ball")) helper.fail("Al " + who + " se pierde algo");
            if (t.pouch().getItem(5).getCount() != 7) helper.fail("Al " + who + " se vacía el zurrón");
        }
        if (again.innate().rebirths() != 3) helper.fail("El segundo renacer cuenta " + again.innate().rebirths());
        helper.succeed();
    }

    // ── La ofrenda ────────────────────────────────────────────

    /** La tercera vez no pide partes, sino los Alientos del Continente, y la cuarta, un nombre. Cada vez pide más, nunca dos veces la misma especie, y no hay sexta. */
    @GameTest(template = FLOOR)
    public static void theFirstAsksForMore(GameTestHelper helper) {
        Grade[] asked = {null, Grade.A, null, null, Grade.SS, null};
        for (int i = 0; i < asked.length; i++) if (PrestigeState.asked(i) != asked[i]) helper.fail("Con " + i + " renaceres pide " + PrestigeState.asked(i));
        ServerPlayer p = reborn(helper, 1);
        INenCapability cap = NenCapabilityProvider.get(p);
        ItemStack poor = HuntPartItem.create(PartKind.HIDE, "minecraft:hoglin", Grade.B, 1), good = HuntPartItem.create(PartKind.HIDE, "minecraft:hoglin", Grade.A, 1);
        if (Offering.accepts(cap, poor) || !Offering.accepts(cap, good) || Offering.accepts(cap, new ItemStack(Items.DIAMOND))) helper.fail("No acepta lo que debe");
        cap.prestige().offer("minecraft:hoglin");
        if (Offering.accepts(cap, good)) helper.fail("Acepta dos veces la misma especie");
        cap.prestige().add(PrestigeTool.ZURRON);
        cap.prestige().pouch().setItem(0, HuntPartItem.create(PartKind.SILK, "minecraft:spider", Grade.S, 2));
        p.getInventory().add(poor);
        List<ItemStack> choices = Offering.choices(p);
        if (choices.size() != 1 || !HuntPartItem.preyOf(choices.get(0)).equals("minecraft:spider")) helper.fail("Para ofrecer salen " + choices);
        // Lejos del Palacio o sin rango no pasa nada, y no se gasta.
        PrestigeGear.act(p, Kind.OFFER, Offering.idOf(choices.get(0)));
        if (cap.innate().rebirths() != 1 || cap.prestige().pouch().getItem(0).getCount() != 2) helper.fail("Se puede ofrecer desde cualquier sitio");
        // Todo lo que pide un objeto sale de alguna presa.
        for (PrestigeTool tool : PrestigeTool.values()) {
            if (PreyBook.all().stream().noneMatch(prey -> prey.parts().stream().anyMatch(tool.part::accepts))) helper.fail(tool.id + " pide una parte que no da nadie");
        }
        bye(helper, p);
    }

    // ── Las vetas ─────────────────────────────────────────────

    /** Nacen dentro de la piedra, una sola vez por trozo, y a quien no las reconoce le salen como piedra. */
    @GameTest(template = FLOOR)
    public static void veinsHideInTheStone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LevelChunk chunk = level.getChunk(60, 60); // lejos de las demás pruebas
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (BlockPos pos : BlockPos.betweenClosed(x0, level.getMinY() + 1, z0, x0 + 15, -19, z0 + 15)) {
            level.setBlock(pos, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        List<BlockPos> vein = MineralVeins.seed(level, chunk, Mineral.ECOLITA, 1);
        MyHunterXH.LOGGER.info("MINERAL veta de {} en {}", vein.size(), vein.isEmpty() ? "ninguna parte" : vein.get(0));
        if (vein.size() < 2 || vein.size() > 5) helper.fail("Una veta de " + vein.size());
        for (BlockPos pos : vein) {
            if (!level.getBlockState(pos).is(Mineral.ECOLITA.ore())) helper.fail("La veta no está donde dice");
            for (Direction d : Direction.values()) if (level.getBlockState(pos.relative(d)).isAir()) helper.fail("La veta asoma");
        }
        if (!MineralVeins.seed(level, chunk, Mineral.ECOLITA, 1).isEmpty()) helper.fail("Se siembra dos veces el mismo trozo");

        ServerPlayer p = reborn(helper, 0);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        for (Mineral m : Mineral.values()) {
            for (int rebirths : new int[] {m.prestige - 1, m.prestige}) {
                NenCapabilityProvider.get(p).innate().setRebirths(rebirths);
                List<ItemStack> drops = Block.getDrops(m.ore().defaultBlockState(), level, p.blockPosition(), null, p, pick);
                boolean mineral = drops.stream().anyMatch(s -> s.is(m.item()));
                if (drops.isEmpty() || mineral != rebirths >= m.prestige) helper.fail(m.id + " con " + rebirths + " renaceres da " + drops);
            }
            if (m.ore().defaultDestroyTime() != m.base().defaultDestroyTime() || m.ore().getExplosionResistance() != m.base().getExplosionResistance()) {
                helper.fail(m.id + " se distingue de su piedra al picarla");
            }
        }
        bye(helper, p);
    }

    // ── El equipo ─────────────────────────────────────────────

    /** El zurrón recoge lo suyo sin perder ni inventar nada, y lo que se fabrica sale de él. */
    @GameTest(template = FLOOR)
    public static void thePouchCollects(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, 1);
        INenCapability cap = NenCapabilityProvider.get(p);
        PrestigeState state = cap.prestige();
        Item ecolita = Mineral.ECOLITA.item();
        // Sin él, al inventario.
        drop(p, new ItemStack(ecolita, 6)).playerTouch(p);
        if (p.getInventory().countItem(ecolita) != 6) helper.fail("Sin zurrón no se recoge en el inventario");
        p.getInventory().add(HuntPartItem.create(PartKind.HIDE, "minecraft:cow", Grade.C, 1));
        if (PrestigeGear.canCraft(p, cap, PrestigeTool.ZURRON)) helper.fail("Se fabrica con una pieza de menos");
        p.getInventory().add(HuntPartItem.create(PartKind.HIDE, "minecraft:cow", Grade.B, 1));
        PrestigeGear.act(p, Kind.CRAFT, PrestigeTool.ZURRON.id);
        if (!state.owns(PrestigeTool.ZURRON) || !p.getInventory().isEmpty()) helper.fail("El zurrón no se fabrica con lo que pide");

        drop(p, new ItemStack(ecolita, 6)).playerTouch(p);
        drop(p, new ItemStack(Items.DIRT, 3)).playerTouch(p);
        if (state.pouch().countItem(ecolita) != 6 || p.getInventory().countItem(ecolita) != 0) helper.fail("El zurrón no recoge el mineral");
        if (state.pouch().countItem(Items.DIRT) != 0 || p.getInventory().countItem(Items.DIRT) != 3) helper.fail("El zurrón se queda con la tierra");
        state.pouch().addItem(HuntPartItem.create(PartKind.BONE, "minecraft:cow", Grade.C, 2));
        PrestigeGear.act(p, Kind.CRAFT, PrestigeTool.BALIZA.id);
        if (!state.owns(PrestigeTool.BALIZA) || !state.pouch().isEmpty()) helper.fail("No se fabrica con lo del zurrón");
        PrestigeGear.act(p, Kind.CRAFT, PrestigeTool.FAJA.id);
        if (PrestigeGear.isKnown(cap, PrestigeTool.FAJA)) helper.fail("Se conoce un mineral antes de tiempo");

        // Lleno a medias, y con el inventario también casi lleno: ni uno más ni uno menos.
        for (int i = 0; i < PrestigeState.POUCH; i++) state.pouch().setItem(i, new ItemStack(ecolita, i == 0 ? 60 : 64));
        p.getInventory().clearContent();
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, i == 0 ? new ItemStack(ecolita, 61) : new ItemStack(Items.STONE, 64));
        int before = count(p, ecolita) + 10;
        ItemEntity item = drop(p, new ItemStack(ecolita, 10));
        for (int i = 0; i < 4 && item.isAlive(); i++) item.playerTouch(p);
        int after = count(p, ecolita) + (item.isAlive() ? item.getItem().getCount() : 0);
        if (after != before || !item.isAlive() || item.getItem().getCount() != 3) helper.fail("Había " + before + " y quedan " + after + ", con " + item.getItem().getCount() + " en el suelo");
        item.discard();
        bye(helper, p);
    }

    /** Faja, fragua, botas, memoria, baliza y mano hacen lo suyo, y nada más. */
    @GameTest(template = FLOOR)
    public static void theToolsWork(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, 5);
        ServerLevel level = helper.getLevel();
        INenCapability cap = NenCapabilityProvider.get(p);
        PrestigeState state = cap.prestige();
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura() * 0.1F);
        p.getInventory().add(AuraVialItem.create(NenType.EMITTER, 2));
        for (PrestigeTool tool : PrestigeTool.values()) state.add(tool);

        // Faja: un vial, devuelve el frasco y descansa.
        if (!PrestigeEvents.drink(p, cap)) helper.fail("La faja no bebe con el aura al 10 %");
        double want = 0.1 + NenConfig.COMMON.beltAura.get();
        if (Math.abs(cap.getCurrentAura() / cap.getMaxAura() - want) > 0.01) helper.fail("La faja deja el aura al " + cap.getCurrentAura() / cap.getMaxAura());
        if (count(p, ModItems.CRYSTAL_VIAL.get()) != 1 || count(p, ModItems.AURA_VIAL.get()) != 1) helper.fail("La faja no cambia un vial lleno por uno vacío");
        cap.setCurrentAura(1);
        if (PrestigeEvents.drink(p, cap)) helper.fail("La faja no descansa");

        // Fragua: lo picado sale fundido, y con Toque de seda se respeta.
        if (!PrestigeEvents.smelt(level, new ItemStack(Items.RAW_IRON, 3)).is(Items.IRON_INGOT) || !PrestigeEvents.smelt(level, new ItemStack(Items.DIAMOND)).is(Items.DIAMOND)) {
            helper.fail("La fragua no funde bien");
        }
        BlockPos ore = helper.absolutePos(new BlockPos(2, 3, 3));
        level.setBlockAndUpdate(ore, Blocks.IRON_ORE.defaultBlockState());
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
        p.gameMode.destroyBlock(ore);
        var found = level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(ore).inflate(2));
        if (found.stream().noneMatch(i -> i.getItem().is(Items.IRON_INGOT)) || found.stream().anyMatch(i -> i.getItem().is(Items.RAW_IRON))) helper.fail("La mena picada no sale fundida: " + found);
        found.forEach(Entity::discard);

        // Botas: ninguna caída hace daño. Apagadas, sí.
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        p.causeFallDamage(12, 1, level.damageSources().fall());
        if (p.getHealth() < p.getMaxHealth()) helper.fail("Las botas no quitan el daño de caída");
        PrestigeGear.act(p, Kind.SWITCH, PrestigeTool.BOTAS.id);
        p.causeFallDamage(12, 1, level.damageSources().fall());
        if (p.getHealth() >= p.getMaxHealth()) helper.fail("Con las botas apagadas la caída no duele");

        // Memoria: cada barra vuelve como estaba, sin lo que ya no se sabe.
        cap.learnHatsu("nen_ball");
        cap.setEquippedHatsus(List.of("nen_ball"));
        PrestigeGear.act(p, Kind.LOADOUT, "");
        if (state.loadout() != 1 || cap.getEquippedHatsus().contains("nen_ball")) helper.fail("La segunda barra no sale vacía");
        PrestigeGear.act(p, Kind.LOADOUT, "0");
        if (state.loadout() != 1) helper.fail("Las barras se cambian sin descanso");
        cap.setHatsuCooldown(PrestigeGear.LOADOUT_REST, 0);
        PrestigeGear.act(p, Kind.LOADOUT, "0");
        if (state.loadout() != 0 || !cap.getEquippedHatsus().get(0).equals("nen_ball")) helper.fail("La primera barra no vuelve: " + cap.getEquippedHatsus());

        // Baliza: lleva a donde se guardó, y descansa.
        Vec3 home = p.position();
        PrestigeGear.act(p, Kind.BEACON_SAVE, "2");
        p.setPos(home.add(3, 0, 0));
        if (PrestigeGear.travel(p, cap, 1)) helper.fail("Se viaja a un hueco vacío");
        if (!PrestigeGear.travel(p, cap, 2) || p.position().distanceTo(home) > 1.2) helper.fail("La baliza lleva a " + p.position() + " y no a " + home);
        if (PrestigeGear.travel(p, cap, 2)) helper.fail("La baliza no descansa");

        // Mano: vuelven todos los puntos.
        cap.setAttributePointsEarned(10);
        int free = HunterAttributes.pointsFree(cap);
        cap.setAttributePoints(HunterAttribute.FUERZA, 7);
        if (HunterAttributes.pointsFree(cap) != free - 7) helper.fail("Los puntos no se gastan");
        PrestigeGear.act(p, Kind.POINTS, "");
        if (HunterAttributes.pointsFree(cap) != free || cap.getAttributePoints(HunterAttribute.FUERZA) != 0) helper.fail("La mano no devuelve los puntos");
        bye(helper, p);
    }

    /** Con el Sello del alba, morir no deja nada en el suelo y todo vuelve a su sitio. */
    @GameTest(template = FLOOR)
    public static void theSealKeepsEverything(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, 5);
        NenCapabilityProvider.get(p).prestige().add(PrestigeTool.SELLO);
        p.getInventory().setItem(4, new ItemStack(Items.DIAMOND, 9));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        NenCapabilityProvider.sync(p); // da los logros que ya le tocan, que también suben experiencia
        p.setExperiencePoints(0);
        p.setExperienceLevels(12);
        ServerLevel level = helper.getLevel();
        p.die(level.damageSources().genericKill());
        var box = helper.getBounds().inflate(3);
        if (!level.getEntitiesOfClass(ItemEntity.class, box, i -> i.getItem().is(Items.DIAMOND) || i.getItem().is(Items.IRON_CHESTPLATE)).isEmpty()) helper.fail("Se cae algo al morir");
        if (!NenCapabilityProvider.get(p).prestige().hasBuried()) helper.fail("El sello no guarda nada");
        ServerPlayer back = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        if (back.getInventory().getItem(4).getCount() != 9 || !back.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)
                || !back.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD)) helper.fail("No vuelve cada cosa a su hueco: " + back.getInventory().items);
        if (back.experienceLevel != 12) helper.fail("Vuelve con " + back.experienceLevel + " niveles");
        if (NenCapabilityProvider.get(back).prestige().hasBuried()) helper.fail("El sello lo devolvería otra vez");
        bye(helper, back);
    }

    /** El ojo ve la presa sin estudiar y, mientras se caza, dice qué saldría de ella. */
    @GameTest(template = FLOOR)
    public static void theEyeTracks(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, 3);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.prestige().add(PrestigeTool.OJO);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 5));
        TrackerPacket seen = Tracker.look(p, cap);
        if (!seen.near().equals("minecraft:cow") || !seen.foe().isEmpty()) helper.fail("El ojo ve " + seen);
        cow.setHealth(1000);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
        cow.hurtServer(helper.getLevel(), p.damageSources().playerAttack(p), 2);
        p.setLastHurtMob(cow);
        seen = Tracker.look(p, cap);
        if (!seen.foe().equals("minecraft:cow") || seen.grades().length != PreyBook.byId("minecraft:cow").parts().size()) helper.fail("Cazando, el ojo ve " + seen);
        bye(helper, p);
    }

    // ── El temple ─────────────────────────────────────────────

    /** Cada grado pide su mineral, sube todos los números lo mismo y se para en el quinto. */
    @GameTest(template = FLOOR)
    public static void temperingAddsUp(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, 5);
        NenCapabilityProvider.get(p).prestige().add(PrestigeTool.BOLSILLO); // la forja, a cuestas
        int cost = NenConfig.COMMON.temperCost.get();
        for (String id : List.of("beast_chestplate", "fang_dagger")) {
            p.getInventory().clearContent();
            ItemStack piece = HuntForge.byId(id).preview(Grade.S);
            p.getInventory().setItem(0, piece);
            double[] base = numbers(piece);
            HuntForge.temper(p, 0);
            if (HuntGrade.temper(p.getInventory().getItem(0)) != 0) helper.fail("Se templa sin mineral");
            for (Mineral m : Mineral.values()) {
                p.getInventory().setItem(1, new ItemStack(m.item(), cost));
                HuntForge.temper(p, 0);
                ItemStack now = p.getInventory().getItem(0);
                if (HuntGrade.temper(now) != m.prestige || !p.getInventory().getItem(1).isEmpty()) helper.fail(id + ": el grado " + m.prestige + " no sale con " + m.id);
                if (HuntGrade.of(now) != Grade.S) helper.fail(id + " pierde su letra al templarse");
            }
            if (HuntForge.nextTemper(p.getInventory().getItem(0)) != null) helper.fail("Hay un sexto grado");
            double[] top = numbers(p.getInventory().getItem(0));
            double power = HuntForge.temperPower(5);
            MyHunterXH.LOGGER.info("TEMPLE {}: de {} a {} y de {} a {} usos (×{})", id, base[0], top[0], base[1], top[1], power);
            if (Math.abs(top[0] / base[0] - power) > 0.02 || Math.abs(top[1] / base[1] - power) > 0.02) helper.fail(id + ": +5 no multiplica por " + power);
        }
        bye(helper, p);
    }

    /** Defensa o daño, y usos. */
    private static double[] numbers(ItemStack piece) {
        double[] sum = {0, piece.getOrDefault(DataComponents.MAX_DAMAGE, 0)};
        piece.getAttributeModifiers().modifiers().forEach(e -> {
            if (e.attribute().equals(Attributes.ARMOR)) sum[0] += e.modifier().amount();
            else if (e.modifier().id().equals(Item.BASE_ATTACK_DAMAGE_ID)) sum[0] += e.modifier().amount() + 1;
        });
        return sum;
    }
}
