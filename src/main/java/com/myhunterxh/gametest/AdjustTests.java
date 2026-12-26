package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.company.BuildingKind;
import com.myhunterxh.company.Flag;
import com.myhunterxh.company.Plan;
import com.myhunterxh.company.Plans;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.QuickUse;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HeartRow;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.ActivateMauPacket;
import com.myhunterxh.shu.ShuTouch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Los ajustes de la fase 1: apagar la Mau y el Shu, los corazones en una fila y de dónde cuelga el estandarte del clan. */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AdjustTests {

    private static final String FLOOR = "test_floor";

    private AdjustTests() {}

    private static ServerPlayer hunter(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(helper.absoluteVec(new Vec3(3.5, 2, 2.5)));
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenActivated(true);
        cap.setNenType(NenType.ENHANCER);
        cap.setHunterXP(NenProgression.xpForLevel(20));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        return p;
    }

    /** Apagada, ni gasta ni salta la recarga; y lo elegido sobrevive a guardar, a morir y a renacer. */
    @GameTest(template = FLOOR)
    public static void mauCanBeSwitchedOff(GameTestHelper helper) {
        ServerPlayer p = hunter(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        QuickUse.MAU.set(cap, true);
        if (!QuickUse.MAU.isOff(cap) || QuickUse.SHU.isOff(cap)) helper.fail("Apagar la Mau no apaga solo la Mau");
        float aura = cap.getCurrentAura();
        ActivateMauPacket.fire(p);
        if (cap.getCurrentAura() != aura || cap.getHatsuCooldown(ActivateMauPacket.MAU_COOLDOWN_KEY) != 0) helper.fail("Apagada, la Mau sale igual");

        QuickUse.MAU.set(cap, false);
        ActivateMauPacket.fire(p);
        int wait = cap.getHatsuCooldown(ActivateMauPacket.MAU_COOLDOWN_KEY);
        aura = cap.getCurrentAura();
        if (wait <= 0) helper.fail("Encendida, la Mau no sale");
        QuickUse.MAU.set(cap, true);
        QuickUse.MAU.set(cap, false);
        ActivateMauPacket.fire(p);
        if (cap.getHatsuCooldown(ActivateMauPacket.MAU_COOLDOWN_KEY) != wait || cap.getCurrentAura() != aura) helper.fail("Apagarla y encenderla se salta la recarga");

        QuickUse.SHU.set(cap, true);
        NenCapability copy = new NenCapability();
        copy.copyFrom(cap);
        if (!QuickUse.SHU.isOff(copy)) helper.fail("Se pierde al morir");
        CompoundTag saved = ((NenCapability) cap).serializeNBT(p.registryAccess());
        NenCapability loaded = new NenCapability();
        loaded.deserializeNBT(p.registryAccess(), saved);
        if (!QuickUse.SHU.isOff(loaded) || QuickUse.MAU.isOff(loaded)) helper.fail("Se pierde al guardar la partida");
        if (!com.myhunterxh.nen.innate.Rebirth.kept().contains("quickOff")) helper.fail("Se pierde al renacer");
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** El Shu recubre lo que se empuña y nada más; y el clic vuelve a ser del objeto en cuanto ya lo lleva. */
    @GameTest(template = FLOOR)
    public static void shuOnlyTakesWeapons(GameTestHelper helper) {
        for (Item item : new Item[] {Items.IRON_SWORD, Items.DIAMOND_PICKAXE, Items.TRIDENT, Items.BOW, Items.FISHING_ROD, Items.MACE}) {
            if (!ShuTouch.suits(new ItemStack(item))) helper.fail("El Shu no recubre " + item);
        }
        // El cuchillo tampoco: agachado, con él se sigue un rastro.
        for (Item item : new Item[] {ModItems.HUNTING_KNIFE.get(), Items.BREAD, Items.DIRT, Items.ENDER_PEARL, Items.WATER_BUCKET, ModItems.HUNTER_PHONE.get(), ModItems.NEN_PISTOL.get()}) {
            if (ShuTouch.suits(new ItemStack(item))) helper.fail("El Shu recubre " + item);
        }
        ServerPlayer p = hunter(helper);
        INenCapability cap = NenCapabilityProvider.get(p);
        p.getInventory().setItem(p.getInventory().selected, new ItemStack(Items.IRON_SWORD));
        ItemStack sword = p.getMainHandItem();
        long now = p.level().getGameTime();
        if (use(p) != null || NenImbuedItem.isImbued(sword, now)) helper.fail("Recubre sin agacharse");
        p.setShiftKeyDown(true);
        QuickUse.SHU.set(cap, true);
        if (use(p) != null || NenImbuedItem.isImbued(sword, now)) helper.fail("Apagado, el Shu recubre igual");
        QuickUse.SHU.set(cap, false);
        float aura = cap.getCurrentAura();
        if (use(p) == null || !NenImbuedItem.isImbued(sword, now)) helper.fail("El Shu no recubre la espada");
        if (cap.getCurrentAura() >= aura) helper.fail("El Shu no gasta aura");
        aura = cap.getCurrentAura();
        if (use(p) != null || cap.getCurrentAura() != aura) helper.fail("Con el aura recién puesta, el clic se lo vuelve a comer el Shu");
        NenImbuedItem.clearImbue(sword);
        NenImbuedItem.imbuePermanent(sword, NenType.ENHANCER);
        if (use(p) != null || !NenImbuedItem.isPermanent(sword)) helper.fail("El Shu borra el Sello");
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** El clic derecho con lo que lleva en la mano, como lo ve el servidor: null si nadie se lo queda. */
    private static InteractionResult use(ServerPlayer p) { return CommonHooks.onItemRightClick(p, InteractionHand.MAIN_HAND); }

    /** Diez huecos: los de la capa de arriba, y donde no llega, los de la de abajo. */
    @GameTest(template = FLOOR)
    public static void heartsFitInOneRow(GameTestHelper helper) {
        if (HeartRow.needed(20) || !HeartRow.needed(21)) helper.fail("La fila única empieza donde no es");
        for (int health = 0; health <= 200; health++) {
            int half = 0;
            for (int i = 0; i < HeartRow.HEARTS; i++) {
                HeartRow.Cell c = HeartRow.at(health, i);
                if (c.under() != HeartRow.layer(health) - 1) helper.fail("Con " + health + " de vida, debajo asoma la capa " + c.under());
                // Una fila se llena de izquierda a derecha y cada corazón vale dos.
                half += c.over() < 0 ? 0 : c.half() ? 1 : 2;
            }
            if (HeartRow.layer(health) * HeartRow.PER_LAYER + half != health) helper.fail("Con " + health + " de vida se dibujan " + (HeartRow.layer(health) * HeartRow.PER_LAYER + half));
        }
        for (int layer = 0; layer < 12; layer++) {
            int a = HeartRow.color(layer, 0), b = HeartRow.color(layer + 1, 0);
            int far = Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
            if (far < 60) helper.fail("La capa " + (layer + 1) + " no se distingue de la anterior");
        }
        helper.succeed();
    }

    /** En cada plano hay sitio para él: con pared detrás, sin nada delante y sin taparse con lo de abajo. */
    @GameTest(template = FLOOR)
    public static void everyBuildingFliesTheFlag(GameTestHelper helper) {
        for (BuildingKind kind : BuildingKind.values()) for (int level = 1; level <= BuildingKind.LEVELS; level++) {
            Plan plan = Plans.of(kind, level);
            if (plan.flags.isEmpty()) helper.fail(kind + " no lleva estandarte");
            for (Plan.Spot s : plan.flags) {
                String where = kind + " " + level + " en " + s.x() + "," + s.y() + "," + s.z();
                BlockState here = plan.get(s.x(), s.y(), s.z()), under = plan.get(s.x(), s.y() - 1, s.z());
                Direction back = s.face().getOpposite();
                BlockState wall = plan.get(s.x() + back.getStepX(), s.y(), s.z() + back.getStepZ());
                if (here != null && !here.isAir()) helper.fail("El estandarte pisa un bloque: " + where);
                if (wall == null || !wall.isSolid()) helper.fail("El estandarte no tiene de dónde colgar: " + where);
                if (under != null && under.isSolidRender(helper.getLevel(), BlockPos.ZERO)) helper.fail("La tela se mete en un bloque: " + where);
            }
        }
        Flag usual = Flag.open(Flag.NONE, helper.getLevel().registryAccess());
        if (usual.patterns().layers().size() != 4) helper.fail("El estandarte de siempre ha perdido el dibujo: " + usual);
        Flag again = Flag.open(Flag.of(usual.stack(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        if (!again.equals(usual)) helper.fail("Un estandarte guardado no es el mismo: " + again);
        helper.succeed();
    }
}
