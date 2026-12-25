package com.myhunterxh.items;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Mecanica de items impregnados de Nen. El item registrado sirve de "token"; la logica
 * estatica impregna cualquier ItemStack guardando en sus datos el tipo de aura y el
 * tick de expiracion. El multiplicador de dano se aplica en el siguiente golpe.
 */
public class NenImbuedItem extends Item {

    private static final String TAG_TYPE = "ImbueType";
    private static final String TAG_EXPIRY = "ImbueExpiry"; // gametime tick

    public NenImbuedItem(Properties properties) {
        super(properties);
    }

    /**
     * Impregna {@code stack} con el aura del usuario. Consume el aura configurada
     * (no impregna si no hay suficiente). Devuelve true si tuvo exito.
     */
    public static boolean imbue(ItemStack stack, INenCapability cap, long gameTime) {
        float cost = NenConfig.COMMON.imbueAuraCost.get().floatValue();
        if (!cap.isNenUnlocked() || !cap.isNenActivated()) return false;
        if (!cap.consumeAura(cost, false)) return false;

        long expiry = gameTime + NenConfig.COMMON.imbueDurationTicks.get();
        CompoundTag tag = currentTag(stack);
        tag.putString(TAG_TYPE, cap.getNenType().getSerialName());
        tag.putLong(TAG_EXPIRY, expiry);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return true;
    }

    /** Si lleva aura puesta, aunque ya haya caducado. Se pregunta muy a menudo: no copia nada. */
    @SuppressWarnings("deprecation")
    public static boolean hasImbue(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.getUnsafe().contains(TAG_TYPE);
    }

    /** El color con el que se pinta: el del tipo de Nen que lleva puesto, o blanco si no lleva. Lo usa el cliente. */
    @SuppressWarnings("deprecation")
    public static int tint(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.getUnsafe().contains(TAG_TYPE)) return -1;
        return 0xFF000000 | NenType.byName(data.getUnsafe().getString(TAG_TYPE)).getColor();
    }

    /**
     * Impregna el ítem de forma <b>permanente</b> (Sello de Shu): el Shu no expira. No consume aura al
     * aplicarlo; el flujo de aura por uso se gestionará aparte.
     */
    public static void imbuePermanent(ItemStack stack, NenType type) {
        CompoundTag tag = currentTag(stack);
        tag.putString(TAG_TYPE, type.getSerialName());
        tag.putLong(TAG_EXPIRY, Long.MAX_VALUE);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** True si la impregnación es permanente (Sello de Shu). */
    public static boolean isPermanent(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;
        CompoundTag tag = data.copyTag();
        return tag.contains(TAG_EXPIRY) && tag.getLong(TAG_EXPIRY) == Long.MAX_VALUE;
    }

    public static boolean isImbued(ItemStack stack, long gameTime) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;
        CompoundTag tag = data.copyTag();
        return tag.contains(TAG_EXPIRY) && tag.getLong(TAG_EXPIRY) >= gameTime;
    }

    public static NenType imbuedType(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return NenType.ENHANCER;
        return NenType.byName(data.copyTag().getString(TAG_TYPE));
    }

    /** Limpia la impregnacion (tras consumir el golpe o expirar). */
    public static void clearImbue(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return;
        CompoundTag tag = data.copyTag();
        tag.remove(TAG_TYPE);
        tag.remove(TAG_EXPIRY);
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    /**
     * Multiplicador de daño base según el tipo de Nen del portador.
     * ENHANCER obtiene el mayor boost (especialista en potencia física),
     * el resto escala según afinidad.
     */
    public static float damageMultiplier(NenType type) {
        return switch (type) {
            case ENHANCER   -> 1.50F;
            case SPECIALIST -> 1.45F;
            case TRANSMUTER -> 1.40F;
            case EMITTER    -> 1.30F;
            case CONJURER   -> 1.25F;
            case MANIPULATOR-> 1.20F;
            case UNKNOWN    -> 1.0F; // tipo aun no revelado: sin bono de afinidad
        };
    }

    /**
     * Factor de canalización del Ko según el conductor en la mano:
     * 1.0 = mano vacía (conductor perfecto), 0.7 = arma imbuida, 0.25 = acero crudo.
     * Penaliza usar armas vanilla con Ko, incentivando el combate a puño.
     */
    public static float channelingFactor(ItemStack weapon, long gameTime) {
        if (weapon.isEmpty()) return 1.0f;
        if (isImbued(weapon, gameTime)) return NenConfig.COMMON.channelingFactorImbued.get().floatValue();
        return NenConfig.COMMON.channelingFactorVanilla.get().floatValue();
    }

    /** Ticks restantes de imbuición (0 si no está imbuido o ha expirado). */
    public static long remainingTicks(ItemStack stack, long gameTime) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return 0;
        CompoundTag tag = data.copyTag();
        if (!tag.contains(TAG_EXPIRY)) return 0;
        long expiry = tag.getLong(TAG_EXPIRY);
        return Math.max(0, expiry - gameTime);
    }

    private static CompoundTag currentTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }
}
