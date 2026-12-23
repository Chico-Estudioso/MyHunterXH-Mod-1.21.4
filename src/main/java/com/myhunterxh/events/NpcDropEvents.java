package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.island.IslandFoes;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Set;
import java.util.function.Supplier;

/**
 * Drops de los NPCs del mundo HxH: Jenny (va directo a la cartera del matador, integrada con
 * la economia de la capability) y coleccionables tematicos que caen al suelo. Solo servidor;
 * el reparto se decide por el nombre de registro de la entidad.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class NpcDropEvents {

    private NpcDropEvents() {}

    private static final Set<String> MENTORS = Set.of(
            "gon", "killua", "leorio", "kurapika", "illumi", "pairo",
            "biscuit", "hisoka", "razor", "shizuku", "kortopi", "pouf",
            "uvogin", "silva", "meruem", "neferpitou", "morel", "ging");
    private static final Set<String> CONJURERS = Set.of("kurapika", "shizuku", "kortopi", "neferpitou");

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        LivingEntity ent = event.getEntity();
        if (!(ent.level() instanceof ServerLevel level)) return;
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(ent.getType());
        if (!MyHunterXH.MOD_ID.equals(key.getNamespace())) return; // solo entidades del mod
        String name = key.getPath();

        RandomSource rng = ent.getRandom();
        ServerPlayer killer = event.getSource().getEntity() instanceof ServerPlayer sp ? sp : null;

        // Jenny a la cartera del matador (economia de la capability).
        boolean islander = IslandFoes.isFoe(name) && IslandFoes.onIsland(level);
        int jenny = islander ? IslandFoes.jenny(ent) : jennyFor(name, rng);
        if (jenny > 0 && killer != null) {
            INenCapability cap = NenCapabilityProvider.get(killer);
            cap.addJenny(jenny);
            NenCapabilityProvider.sync(killer);
        }

        dropCollectibles(name, ent, level, rng);
        ItemStack card = islander && killer != null ? IslandFoes.cardDrop(ent) : ItemStack.EMPTY;
        if (!card.isEmpty()) ent.spawnAtLocation(level, card);
    }

    /** Jenny segun el tipo de NPC (0 = no suelta; mentores dan XP aparte). */
    private static int jennyFor(String name, RandomSource rng) {
        return switch (name) {
            case "cazador_novel" -> 1 + rng.nextInt(3);          // 1-3
            case "cazador_experimentado" -> 2 + rng.nextInt(4);  // 2-5
            case "cazador_elite" -> 4 + rng.nextInt(5);          // 4-8
            case "maton_callejero", "mafioso_armado", "guardia_mafia" -> 1 + rng.nextInt(5); // 1-5
            case "delincuente_nen", "asesino_sueldo", "cazador_renegado",
                 "soldado_peligroso", "mercenario_elite", "guardia_real" -> 2 + rng.nextInt(5); // 2-6
            case "jefe_mafioso" -> 10 + rng.nextInt(11);         // 10-20
            default -> 0;
        };
    }

    private static void dropCollectibles(String name, LivingEntity ent, ServerLevel level, RandomSource rng) {
        switch (name) {
            case "cazador_elite" -> {
                if (rng.nextFloat() < 0.50f) drop(ent, level, ModItems.AURA_GEM, 1);
                if (rng.nextFloat() < 0.30f) drop(ent, level, ModItems.STAR_FRAGMENT, 1);
                if (rng.nextFloat() < 0.05f) drop(ent, level, ModItems.HUNTER_LICENSE_GOLD, 1);
            }
            case "cazador_experimentado" -> { if (rng.nextFloat() < 0.25f) drop(ent, level, ModItems.AURA_GEM, 1); }
            case "cazador_novel" -> { if (rng.nextFloat() < 0.15f) drop(ent, level, ModItems.AURA_GEM, 1); }
            case "jefe_mafioso" -> { if (rng.nextFloat() < 0.15f) drop(ent, level, ModItems.PHANTOM_BROOCH, 1); }
            case "cazador_renegado" -> {
                if (rng.nextFloat() < 0.40f) drop(ent, level, ModItems.CHAIN_JAIL_LINK, 1 + rng.nextInt(2));
            }
            case "mercenario_elite", "guardia_real" -> {
                if (rng.nextFloat() < 0.20f) drop(ent, level, ModItems.STAR_FRAGMENT, 1);
            }
            default -> { }
        }
        // Mentores: 1-2 Gemas de Nen + un coleccionable tematico.
        if (MENTORS.contains(name)) {
            drop(ent, level, ModItems.NEN_GEM, 1 + rng.nextInt(2));
            if (name.equals("kurapika") && rng.nextFloat() < 0.50f) {
                drop(ent, level, ModItems.CHAIN_JAIL_LINK, 1);
            } else if (CONJURERS.contains(name) && rng.nextFloat() < 0.35f) {
                drop(ent, level, ModItems.CONJURE_BLUEPRINT, 1);
            } else if (rng.nextFloat() < 0.25f) {
                drop(ent, level, ModItems.AURA_GEM, 1);
            }
        }
    }

    private static void drop(LivingEntity ent, ServerLevel level, Supplier<? extends Item> item, int count) {
        ItemEntity ie = new ItemEntity(level, ent.getX(), ent.getY() + 0.5, ent.getZ(),
                new ItemStack(item.get(), count));
        ie.setDefaultPickUpDelay();
        level.addFreshEntity(ie);
    }
}
