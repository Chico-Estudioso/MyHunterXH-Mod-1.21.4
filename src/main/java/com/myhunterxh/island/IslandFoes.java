package com.myhunterxh.island;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.island.training.IslandTraining;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** Los enemigos de Pórpora: son los mismos en toda la isla, pero cada zona les da su nivel, su vida y su botín. */
public final class IslandFoes {

    private static final double NEARBY = 48;
    /** Ninguno aparece a menos de esto de una población o de un campo. */
    private static final int SITE_MARGIN = 14;

    private IslandFoes() {}

    public static boolean isFoe(String entityName) {
        return entityName.startsWith("porpora_");
    }

    /** Zona de juego de un punto. El centro cuenta como la más dura. */
    public static IslandZone zoneOf(Entity e) {
        IslandZone zone = IslandShape.zoneAt(e.getX(), e.getZ());
        return zone == IslandZone.CENTRO ? IslandZone.ALTIPLANO : zone;
    }

    /** Al aparecer por sí solo: lejos de los lugares seguros y sin amontonarse. */
    public static boolean canAppear(WorldNpcEntity foe, EntitySpawnReason reason) {
        if (IslandSite.near(foe.getX(), foe.getZ(), SITE_MARGIN) != null) return false;
        if (reason != EntitySpawnReason.NATURAL) return true;
        return foe.level().getEntitiesOfClass(WorldNpcEntity.class, foe.getBoundingBox().inflate(NEARBY),
                e -> e != foe && isFoe(e.getType().toShortString())).size() < NenConfig.COMMON.islandMaxFoes.get();
    }

    /** Ajusta nivel, vida y daño a la zona donde aparece. */
    public static void tune(WorldNpcEntity foe, INenCapability cap) {
        int zone = zoneOf(foe).ordinal();
        NenConfig c = NenConfig.COMMON;
        cap.setHunterXP(NenProgression.xpForLevel(c.islandFoeLevel[zone].get()));
        scale(foe.getAttribute(Attributes.MAX_HEALTH), c.islandFoeHealth[zone]);
        scale(foe.getAttribute(Attributes.ATTACK_DAMAGE), c.islandFoeDamage[zone]);
        foe.setHealth(foe.getMaxHealth());
    }

    private static void scale(AttributeInstance attribute, ModConfigSpec.DoubleValue by) {
        if (attribute != null) attribute.setBaseValue(attribute.getBaseValue() * by.get());
    }

    public static int jenny(LivingEntity foe) {
        return NenConfig.COMMON.islandFoeJenny[zoneOf(foe).ordinal()].get();
    }

    /** La carta de la zona, de vez en cuando. */
    public static ItemStack cardDrop(LivingEntity foe) {
        if (foe.getRandom().nextDouble() >= NenConfig.COMMON.islandCardChance.get()) return ItemStack.EMPTY;
        return new ItemStack(ModItems.UTILITY_CARDS.get(IslandTraining.of(zoneOf(foe)).card).get());
    }

    /** Enemigo que se puede encontrar en las zonas que el jugador tiene abiertas, para los contratos. */
    public static String contractTarget(INenCapability cap, net.minecraft.util.RandomSource random) {
        List<String> pool = new java.util.ArrayList<>(List.of("porpora_centinela", "porpora_alquimista"));
        if (IslandAccess.isOpen(cap, IslandZone.BOSQUE)) pool.addAll(List.of("porpora_espectro", "porpora_titiritero"));
        if (IslandAccess.isOpen(cap, IslandZone.SIERRA)) pool.add("porpora_conjurador");
        return pool.get(random.nextInt(pool.size()));
    }

    public static boolean onIsland(Level level) {
        return level.dimension() == Porpora.DIM;
    }

    /** El mismo dato durante la generación, cuando la entidad aún no está en el mundo. */
    public static boolean onIsland(net.minecraft.world.level.ServerLevelAccessor level) {
        ServerLevel server = level.getLevel();
        return onIsland((Level) server);
    }
}
