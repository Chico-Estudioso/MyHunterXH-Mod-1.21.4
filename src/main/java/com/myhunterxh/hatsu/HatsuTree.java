package com.myhunterxh.hatsu;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Árbol de Hatsu por tipo: permite auto-entrenar las técnicas del tipo propio (y adyacentes en
 * el hexágono) siguiendo una progresión por tiers (Principiante → Avanzado → Maestro). Para
 * abrir un tier hay que haber aprendido una técnica del tier anterior de ese tipo, además del
 * gate de nivel global (Hatsu nivel 75 / Hatsu Avanzado 100 para Maestro). Aprender cuesta aura
 * (escalada por el hexágono) y, en los tiers altos, materiales del mundo HxH.
 *
 * <p>Las comprobaciones de gating son comunes (cliente para mostrar estados, servidor para
 * validar); solo {@link #learn} muta el estado y corre en servidor.</p>
 */
public final class HatsuTree {

    private HatsuTree() {}

    /** Distancia máxima en el hexágono para que un tipo sea auto-entrenable (propio + adyacentes). */
    public static final int MAX_TYPE_DISTANCE = 1;

    /** Tipos que el jugador puede auto-entrenar en el árbol (propio + adyacentes). */
    public static List<NenType> accessibleTypes(NenType playerType) {
        List<NenType> out = new ArrayList<>();
        if (playerType == null || playerType == NenType.UNKNOWN) return out;
        for (NenType t : NenType.values()) {
            if (t == NenType.UNKNOWN) continue;
            if (playerType.hexDistance(t) <= MAX_TYPE_DISTANCE) out.add(t);
        }
        return out;
    }

    public static boolean typeAccessible(NenType playerType, NenType techType) {
        return playerType != null && playerType != NenType.UNKNOWN
                && playerType.hexDistance(techType) <= MAX_TYPE_DISTANCE;
    }

    /** True si el jugador ya aprendió alguna técnica de ese tipo y rango. */
    public static boolean hasLearnedRank(INenCapability cap, NenType type, MentorRank rank) {
        for (HatsuTechnique tech : HatsuRegistry.all()) {
            if (tech.type() == type && tech.rank() == rank && cap.hasLearnedHatsu(tech.id())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gate de rango: el árbol abre a la vez que los mentores. El tier Principiante está
     * disponible en cuanto puedes usar Hatsu (rango Cazador) y escala con los tiers
     * (Avanzado = ⭐⭐, Maestro = ⭐⭐⭐), exactamente igual que {@code LearnHatsuPacket}.
     */
    public static boolean rankGateMet(INenCapability cap, HatsuTechnique tech) {
        return tech.rank().canTrain(cap.getHunterRank());
    }

    /**
     * Interdependencia con los mentores: un tier (tipo+rango) queda "abierto" en tu árbol
     * cuando ya conoces al menos una técnica de ese tipo y rango. Como el árbol nace bloqueado,
     * esa primera técnica solo puede venir de un mentor → el mentor abre el tier y el árbol
     * entrena el resto. Así ambos sistemas son necesarios.
     */
    public static boolean tierOpenedByMentor(INenCapability cap, HatsuTechnique tech) {
        return hasLearnedRank(cap, tech.type(), tech.rank());
    }

    /** True si todos los gates (sin contar recursos) permiten aprender la técnica. */
    public static boolean unlocked(INenCapability cap, HatsuTechnique tech) {
        return typeAccessible(cap.getNenType(), tech.type())
                && rankGateMet(cap, tech)
                && tierOpenedByMentor(cap, tech);
    }

    /** Coste de aura para aprender (training cost escalado por el hexágono del jugador). */
    public static int auraCost(INenCapability cap, HatsuTechnique tech) {
        return Math.round(tech.trainingCost() * cap.getNenType().costMultiplier(tech.type()));
    }

    /** Materiales requeridos según el tier (vacío en Principiante). */
    public static List<ItemStack> itemCost(MentorRank rank) {
        List<ItemStack> out = new ArrayList<>();
        switch (rank) {
            case PRINCIPIANTE -> { }
            case AVANZADO -> out.add(new ItemStack(ModItems.NEN_GEM.get(), 2));
            case MAESTRO -> {
                out.add(new ItemStack(ModItems.NEN_GEM.get(), 3));
                out.add(new ItemStack(ModItems.STAR_FRAGMENT.get(), 1));
            }
        }
        return out;
    }

    /** Intenta aprender una técnica del árbol. Valida todos los gates y consume recursos. Servidor. */
    public static void learn(ServerPlayer player, String techniqueId) {
        INenCapability cap = NenCapabilityProvider.get(player);
        HatsuTechnique tech = HatsuRegistry.get(techniqueId);
        if (tech == null || !cap.isNenUnlocked()) return;

        if (cap.hasLearnedHatsu(techniqueId)) {
            player.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.already"), true);
            return;
        }
        if (!typeAccessible(cap.getNenType(), tech.type())) {
            player.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.wrong_type"), true);
            return;
        }
        if (!rankGateMet(cap, tech)) {
            player.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.rank"), true);
            return;
        }
        if (!tierOpenedByMentor(cap, tech)) {
            player.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.need_mentor"), true);
            return;
        }

        int aura = auraCost(cap, tech);
        if (cap.getCurrentAura() < aura) {
            player.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.aura"), true);
            return;
        }
        List<ItemStack> items = itemCost(tech.rank());
        if (!hasItems(player, items)) {
            player.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.materials"), true);
            return;
        }

        cap.consumeAura(aura, false);
        for (ItemStack req : items) {
            removeItems(player, req.getItem(), req.getCount());
        }
        cap.learnHatsu(techniqueId);
        NenCapabilityProvider.sync(player);

        player.level().playSound(null, player.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("item.totem.use"),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.3F);
        player.displayClientMessage(Component.translatable("mentor.myhunterxh.learned",
                Component.translatable(tech.nameKey())), false);
    }

    private static boolean hasItems(ServerPlayer player, List<ItemStack> items) {
        for (ItemStack req : items) {
            if (player.getInventory().countItem(req.getItem()) < req.getCount()) return false;
        }
        return true;
    }

    private static void removeItems(ServerPlayer player, net.minecraft.world.item.Item item, int count) {
        var inv = player.getInventory();
        int remaining = count;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
    }
}
