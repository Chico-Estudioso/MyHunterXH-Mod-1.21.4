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
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/** Los enemigos de Pórpora: son los mismos en toda la isla, pero cada zona les da su nivel, su vida y su botín. */
public final class IslandFoes {

    private static final double NEARBY = 48;
    private static final double AREA = 128;
    /** Ninguno aparece a menos de esto de una población o de un campo. */
    private static final int SITE_MARGIN = 14;

    private static final String HOME = "PorporaHome";

    private IslandFoes() {}

    public static boolean isFoe(String entityName) {
        return entityName.startsWith("porpora_");
    }

    /** Zona de juego de un punto. El centro cuenta como la más dura. */
    public static IslandZone zoneOf(Entity e) {
        IslandZone zone = IslandShape.zoneAt(e.getX(), e.getZ());
        return zone == IslandZone.CENTRO ? IslandZone.ALTIPLANO : zone;
    }

    /** Zona donde apareció: manda en su nivel y en su botín, aunque luego cruce andando a otra. */
    public static IslandZone homeOf(Entity e) {
        String id = e.getPersistentData().getString(HOME);
        for (IslandZone zone : IslandZone.values()) if (zone.name().equals(id)) return zone;
        return zoneOf(e);
    }

    /** Al aparecer por sí solo: lejos de los lugares seguros y sin amontonarse. */
    public static boolean canAppear(WorldNpcEntity foe, EntitySpawnReason reason) {
        if (IslandSite.near(foe.getX(), foe.getZ(), SITE_MARGIN) != null) return false;
        if (reason != EntitySpawnReason.NATURAL) return true;
        // Dos topos: que no haya grupos grandes y que no se llene toda la zona.
        return around(foe, NEARBY) < NenConfig.COMMON.islandMaxFoes.get() && around(foe, AREA) < NenConfig.COMMON.islandMaxFoesArea.get();
    }

    private static int around(WorldNpcEntity foe, double blocks) {
        return foe.level().getEntitiesOfClass(WorldNpcEntity.class, foe.getBoundingBox().inflate(blocks),
                e -> e != foe && isFoe(e.getType().toShortString())).size();
    }

    /** Ajusta nivel, vida y daño a la zona donde aparece. */
    public static void tune(WorldNpcEntity foe, INenCapability cap) {
        foe.getPersistentData().putString(HOME, zoneOf(foe).name());
        int zone = homeOf(foe).ordinal();
        NenConfig c = NenConfig.COMMON;
        cap.setHunterXP(NenProgression.xpForLevel(c.islandFoeLevel[zone].get()));
        double memory = memory(foe.level().getNearestPlayer(foe, AREA));
        scale(foe.getAttribute(Attributes.MAX_HEALTH), c.islandFoeHealth[zone].get() * memory);
        scale(foe.getAttribute(Attributes.ATTACK_DAMAGE), c.islandFoeDamage[zone].get() * memory);
        foe.setHealth(foe.getMaxHealth());
    }

    private static void scale(AttributeInstance attribute, double by) {
        if (attribute != null) attribute.setBaseValue(attribute.getBaseValue() * by);
    }

    /** La isla recuerda a quien ya ha renacido: por cuánto se multiplican la vida y el daño de lo que le pone delante. */
    public static double memory(Player player) {
        return player == null ? 1 : 1 + NenCapabilityProvider.get(player).innate().rebirths() * NenConfig.COMMON.islandMemory.get();
    }

    public static int jenny(LivingEntity foe) {
        return NenConfig.COMMON.islandFoeJenny[homeOf(foe).ordinal()].get();
    }

    /** La carta de la zona, de vez en cuando. */
    public static ItemStack cardDrop(LivingEntity foe) {
        if (foe.getRandom().nextDouble() >= NenConfig.COMMON.islandCardChance.get()) return ItemStack.EMPTY;
        return new ItemStack(ModItems.UTILITY_CARDS.get(IslandTraining.of(homeOf(foe)).card).get());
    }

    /** Enemigo que se puede encontrar en las zonas que el jugador tiene abiertas, para los contratos. */
    public static String contractTarget(INenCapability cap, net.minecraft.util.RandomSource random) {
        List<String> pool = contractTargets(cap);
        return pool.get(random.nextInt(pool.size()));
    }

    /** Todos los que pueden tocar en un contrato, según lo que llevas abierto. */
    public static List<String> contractTargets(INenCapability cap) {
        List<String> pool = new java.util.ArrayList<>(List.of("porpora_centinela", "porpora_alquimista"));
        if (IslandAccess.isOpen(cap, IslandZone.BOSQUE)) pool.addAll(List.of("porpora_espectro", "porpora_titiritero"));
        if (IslandAccess.isOpen(cap, IslandZone.SIERRA)) pool.add("porpora_conjurador");
        return pool;
    }

    public static boolean onIsland(Level level) {
        return level.dimension() == Porpora.DIM;
    }
}
