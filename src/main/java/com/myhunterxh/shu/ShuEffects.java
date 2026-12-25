package com.myhunterxh.shu;

import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.prestige.Keepsake;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Utilidades compartidas de las aplicaciones de Shu. */
public final class ShuEffects {

    private ShuEffects() {}

    /**
     * Aplicación de Shu activa para el ítem que empuña el jugador, o {@code null} si no aplica
     * (no es una categoría, no tiene Shu activo, o no hay app elegida para esa categoría).
     */
    public static ShuApp active(ServerPlayer player, ItemStack stack) {
        return active((Player) player, stack);
    }

    /**
     * Versión válida en ambos lados (la capability va sincronizada), útil p.ej. para la velocidad
     * de minado, que el cliente calcula localmente.
     */
    public static ShuApp active(Player player, ItemStack stack) {
        List<ShuApp> all = all(player, stack);
        return all.isEmpty() ? null : all.get(0);
    }

    /** Todos los usos activos de lo que empuña: uno o, en una herramienta y con el cuarto renacer, dos. */
    public static List<ShuApp> all(Player player, ItemStack stack) {
        ShuCategory cat = ShuCategory.of(stack);
        if (cat == null || !NenImbuedItem.isImbued(stack, player.level().getGameTime())) return List.of();
        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        if (cap == null) return List.of();
        List<ShuApp> out = new ArrayList<>(2);
        add(out, cat, cap.getShuApp(cat.key()));
        if (hasSecond(cap, cat)) add(out, cat, cap.getShuApp(cat.secondKey()));
        return out;
    }

    private static void add(List<ShuApp> out, ShuCategory cat, String id) {
        ShuApp app = ShuApp.byId(id);
        if (app != null && app.category() == cat && app.isImplemented() && !out.contains(app)) out.add(app);
    }

    public static boolean has(Player player, ItemStack stack, ShuApp app) { return all(player, stack).contains(app); }

    /** ¿Le cabe un segundo uso a esa clase de herramienta? */
    public static boolean hasSecond(INenCapability cap, ShuCategory cat) { return cat.isTool() && Keepsake.DOS_USOS.isOwned(cap); }
}
