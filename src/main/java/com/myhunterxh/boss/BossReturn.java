package com.myhunterxh.boss;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;

import java.util.Set;

/**
 * De dónde vino quien entra a pelear con un jefe, y qué carta gastó. Va en el NBT del jugador: si el combate se corta (se
 * desconecta o se cierra el servidor), al volver a entrar aparece donde estaba y con su carta.
 */
final class BossReturn {

    private static final String TAG = "myhunterxh_boss_return";

    private BossReturn() {}

    private static CompoundTag kept(ServerPlayer p) {
        CompoundTag all = p.getPersistentData();
        CompoundTag kept = all.getCompound(ServerPlayer.PERSISTED_NBT_TAG);
        all.put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        return kept;
    }

    static void save(ServerPlayer p, String card) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", p.level().dimension().location().toString());
        tag.putDouble("x", p.getX());
        tag.putDouble("y", p.getY());
        tag.putDouble("z", p.getZ());
        tag.putFloat("yaw", p.getYRot());
        tag.putFloat("pitch", p.getXRot());
        tag.putString("card", card);
        kept(p).put(TAG, tag);
    }

    /** Ya ha ganado: la carta está bien gastada. */
    static void cardSpent(ServerPlayer p) {
        CompoundTag tag = kept(p).getCompound(TAG);
        tag.putString("card", "");
        kept(p).put(TAG, tag);
    }

    /** Se ha ido por su cuenta: solo se le devuelve la carta. */
    static void giveBackCard(ServerPlayer p) {
        CompoundTag kept = kept(p);
        String card = kept.getCompound(TAG).getString("card");
        kept.remove(TAG);
        giveBack(p, card);
    }

    private static void giveBack(ServerPlayer p, String card) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (card.isEmpty() || cap.getCardCount(card) > 0) return;
        cap.addCard(card, 1);
        NenCapabilityProvider.sync(p);
    }

    /** Lo devuelve a donde estaba, con la carta si no llegó a ganar. False si no venía de ningún combate. */
    static boolean restore(ServerPlayer p) {
        CompoundTag kept = kept(p);
        if (!kept.contains(TAG)) return false;
        CompoundTag tag = kept.getCompound(TAG);
        kept.remove(TAG);
        giveBack(p, tag.getString("card"));
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("dim"));
        ServerLevel dest = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (dest == null) dest = p.server.overworld();
        p.teleportTo(dest, tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"), Set.<Relative>of(),
                tag.getFloat("yaw"), tag.getFloat("pitch"), true);
        return true;
    }
}
