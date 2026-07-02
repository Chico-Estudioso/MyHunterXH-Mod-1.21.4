package com.myhunterxh.quimera;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.items.AuraVialItem;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Carga de viales con <b>Ren</b> (Ciencia Quimera). Un vial de cristal (en la mano o en el suelo),
 * mientras haces Ren cerca, se transforma:
 * <ol>
 *   <li>hasta {@link #REN_T1}: se vuelve un vial de <b>tu tipo</b> (partículas de tu color);</li>
 *   <li>si sigues con Ren, hasta {@link #REN_T2}: se transforma en uno de tus <b>dos tipos afines</b>
 *       (adyacentes) al azar — las partículas muestran cuál va a salir;</li>
 * </ol>
 * Si sueltas el Ren antes de completar la fase afín, el vial se queda en tu tipo y hay que volver a
 * empezar la fase afín (reroll del tipo). Los tipos afines cuestan el <b>doble</b> de aura. Los tipos
 * no afines requieren transfusión (ver mentores). Números tuneables abajo.
 */
public final class AuraVialCharging {

    /** Ticks de Ren para que un vial de cristal se vuelva de tu tipo. */
    public static final int REN_T1 = 60;
    /** Ticks de Ren (totales) para que se transforme en un tipo afín. */
    public static final int REN_T2 = 160;
    private static final float AURA_OWN = 0.5F;  // por tick, fase de tu tipo
    private static final float AURA_ADJ = 1.0F;  // por tick, fase afín (el doble)
    private static final double GROUND_RADIUS = 4.0;

    private static final String TAG_CHARGE = "RenCharge";
    private static final String TAG_TARGET = "RenTarget";

    private AuraVialCharging() {}

    /** Se llama cada tick de servidor por jugador. */
    public static void tick(ServerPlayer player, INenCapability cap) {
        boolean renActive = cap.isNenActivated() && cap.getActiveTechnique() == NenTechnique.REN;
        ServerLevel level = player.serverLevel();

        // Vial en la mano principal (permite reseteo de la fase afín al soltar el Ren).
        ItemStack held = player.getMainHandItem();
        if (isVial(held)) {
            ItemStack result = process(player, cap, level, held, player.getEyePosition(), renActive, true);
            if (result != held) player.setItemInHand(InteractionHand.MAIN_HAND, result);
        }

        // Viales en el suelo cercanos (solo cargan mientras haces Ren cerca).
        if (renActive) {
            for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class,
                    player.getBoundingBox().inflate(GROUND_RADIUS))) {
                ItemStack s = ie.getItem();
                if (!isVial(s)) continue;
                ItemStack result = process(player, cap, level, s, ie.position().add(0, 0.2, 0), true, false);
                if (result != s) ie.setItem(result);
            }
        }
    }

    private static boolean isVial(ItemStack s) {
        return s.is(ModItems.CRYSTAL_VIAL.get()) || s.is(ModItems.AURA_VIAL.get());
    }

    /**
     * Procesa un stack de vial. Devuelve el stack resultante (el mismo, mutado en sus datos, o uno
     * nuevo si se transformó). {@code allowReset} resetea la fase afín al soltar el Ren.
     */
    private static ItemStack process(ServerPlayer player, INenCapability cap, ServerLevel level,
                                     ItemStack stack, Vec3 pos, boolean renActive, boolean allowReset) {
        NenType self = cap.getNenType();
        boolean isCrystal = stack.is(ModItems.CRYSTAL_VIAL.get());
        boolean isOwnAura = !isCrystal && AuraVialItem.typeOf(stack) == self && self != NenType.UNKNOWN;

        CompoundTag data = stack.has(DataComponents.CUSTOM_DATA)
                ? stack.get(DataComponents.CUSTOM_DATA).copyTag() : new CompoundTag();
        int charge = data.getInt(TAG_CHARGE);
        String target = data.getString(TAG_TARGET);

        if (!renActive) {
            // Al soltar el Ren en plena fase afín: vuelve a tu tipo y hay que reintentar (reroll).
            if (allowReset && isOwnAura && !target.isEmpty()) {
                data.remove(TAG_TARGET);
                data.putInt(TAG_CHARGE, REN_T1);
                return write(stack, data);
            }
            return stack;
        }
        if (self == NenType.UNKNOWN) return stack;

        // Fase 1: vial de cristal -> tu tipo.
        if (isCrystal) {
            if (!cap.consumeAura(AURA_OWN, false)) return stack;
            charge++;
            particles(level, pos, self.getColor());
            if (charge >= REN_T1) {
                ItemStack conv = AuraVialItem.create(self, stack.getCount());
                CompoundTag cd = conv.get(DataComponents.CUSTOM_DATA).copyTag();
                cd.putInt(TAG_CHARGE, REN_T1);
                cd.putString(TAG_TARGET, pickAdjacent(self, player.getRandom()).getSerialName());
                conv.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
                return conv;
            }
            data.putInt(TAG_CHARGE, charge);
            return write(stack, data);
        }

        // Fase 2: vial de tu tipo con objetivo afín -> tipo afín.
        if (isOwnAura && !target.isEmpty()) {
            if (!cap.consumeAura(AURA_ADJ, false)) return stack;
            charge++;
            NenType tgt = NenType.byName(target);
            particles(level, pos, tgt.getColor());
            if (charge >= REN_T2) {
                return AuraVialItem.create(tgt, stack.getCount()); // afín final, sin datos de carga
            }
            data.putInt(TAG_CHARGE, charge);
            return write(stack, data);
        }
        return stack;
    }

    private static ItemStack write(ItemStack stack, CompoundTag data) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return stack;
    }

    private static void particles(ServerLevel level, Vec3 pos, int rgb) {
        level.sendParticles(new DustParticleOptions(rgb, 1.0F), pos.x, pos.y, pos.z, 3, 0.15, 0.15, 0.15, 0.0);
    }

    /** Uno de los dos tipos adyacentes (afines) al tuyo, al azar. */
    private static NenType pickAdjacent(NenType self, RandomSource rng) {
        List<NenType> adj = new ArrayList<>();
        for (NenType t : NenType.values()) {
            if (t != NenType.UNKNOWN && self.hexDistance(t) == 1) adj.add(t);
        }
        if (adj.isEmpty()) return self;
        return adj.get(rng.nextInt(adj.size()));
    }
}
