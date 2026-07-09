package com.myhunterxh.gacha;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.mau.MauRegistry;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Gacha de Nen: gastas <b>Fichas de Gacha</b> ({@link ModItems#GACHA_TOKEN}) para tirar y desbloquear
 * un <b>Mau extra de tu tipo</b> (ponderado por rareza). Fuente de los Maus extra de la 1ª tanda.
 * Toda la lógica es de servidor (esta clase solo son utilidades puras + lectura de inventario).
 */
public final class Gacha {

    /** Coste en fichas por tirada. */
    public static final int ROLL_COST = 1;

    private Gacha() {}

    /** Fichas de Gacha en el inventario del jugador. */
    public static int tokens(Player p) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) {
            if (s.is(ModItems.GACHA_TOKEN.get())) n += s.getCount();
        }
        return n;
    }

    /** Consume {@code amount} fichas del inventario. Devuelve true si se consumieron. */
    public static boolean consumeTokens(Player p, int amount) {
        if (tokens(p) < amount) return false;
        int need = amount;
        for (ItemStack s : p.getInventory().items) {
            if (need <= 0) break;
            if (s.is(ModItems.GACHA_TOKEN.get())) {
                int take = Math.min(need, s.getCount());
                s.shrink(take);
                need -= take;
            }
        }
        return true;
    }

    /**
     * Elige un Mau <b>extra</b> (ni base ni Quimera) <b>de tu tipo</b> aún no desbloqueado, ponderado
     * por rareza (común más probable). Devuelve su id, o {@code null} si ya los tienes todos.
     */
    public static String roll(INenCapability cap) {
        NenType type = cap.getNenType();
        String defaultId = type.getSerialName();
        String quimeraId = defaultId + "_quimera";
        List<String> pool = new ArrayList<>();
        for (String id : MauRegistry.allIds()) {
            if (MauRegistry.requiredType(id) != type) continue;
            if (id.equals(defaultId) || id.equals(quimeraId)) continue; // solo los extra
            if (cap.getUnlockedMaus().contains(id)) continue;           // no repetir
            int weight = switch (MauRegistry.rarityOf(id)) {
                case COMUN -> 6;
                case RARA -> 3;
                case EPICA -> 1;
            };
            for (int i = 0; i < weight; i++) pool.add(id);
        }
        if (pool.isEmpty()) return null;
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }
}
