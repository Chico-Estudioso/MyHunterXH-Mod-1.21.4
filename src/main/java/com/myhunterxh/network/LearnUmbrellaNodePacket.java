package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Cliente -> servidor: aprende una <b>rama</b> de un Hatsu-paraguas desde el árbol anidado. El servidor
 * valida todos los requisitos del rework (paraguas desbloqueado, rango, técnica previa aprendida y usada
 * lo suficiente, lealtad con el mentor) más materiales y aura, y entonces aprende la técnica.
 */
public record LearnUmbrellaNodePacket(String umbrellaId, String techniqueId) implements CustomPacketPayload {

    public static final Type<LearnUmbrellaNodePacket> TYPE = new Type<>(MyHunterXH.id("learn_umbrella_node"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LearnUmbrellaNodePacket> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeUtf(p.umbrellaId);
                        buf.writeUtf(p.techniqueId);
                    },
                    buf -> new LearnUmbrellaNodePacket(buf.readUtf(128), buf.readUtf(128)));

    public static void handleServer(LearnUmbrellaNodePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sp)) return;
            String techId = payload.techniqueId();
            HatsuTechnique tech = HatsuRegistry.get(techId);
            INenCapability cap = NenCapabilityProvider.get(sp);
            if (tech == null || !cap.isNenUnlocked()) return;

            // Buscamos el nodo dentro del paraguas indicado (necesario para ramas afines).
            HatsuUmbrellas.Umbrella u = HatsuUmbrellas.byId(payload.umbrellaId());
            if (u == null) return;
            HatsuUmbrellas.Node node = null;
            for (HatsuUmbrellas.Node n : u.nodes()) {
                if (n.techniqueId().equals(techId)) { node = n; break; }
            }
            if (node == null) return;

            if (cap.hasLearnedHatsu(techId)) {
                sp.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.already"), true);
                return;
            }
            if (!HatsuUmbrellas.meetsGates(cap, u, node)) {
                sp.displayClientMessage(Component.literal("§cAún no cumples los requisitos de esta rama."), true);
                return;
            }

            HatsuUmbrellas.Requirement req = HatsuUmbrellas.requirementFor(node);
            Item gem = ModItems.NEN_GEM.get();
            Item frag = ModItems.STAR_FRAGMENT.get();
            if (sp.getInventory().countItem(gem) < req.nenGems()
                    || sp.getInventory().countItem(frag) < req.starFragments()) {
                sp.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.materials"), true);
                return;
            }
            float aura = tech.trainingCost();
            if (cap.getCurrentAura() < aura) {
                sp.displayClientMessage(Component.translatable("hatsu_tree.myhunterxh.aura"), true);
                return;
            }

            removeItems(sp, gem, req.nenGems());
            removeItems(sp, frag, req.starFragments());
            cap.consumeAura(aura, false);
            cap.learnHatsu(techId);
            NenCapabilityProvider.sync(sp);

            sp.level().playSound(null, sp.blockPosition(),
                    com.myhunterxh.common.registry.ModSounds.vanilla("item.totem.use"),
                    SoundSource.PLAYERS, 0.7F, 1.3F);
            sp.displayClientMessage(Component.translatable("mentor.myhunterxh.learned",
                    Component.translatable(tech.nameKey())), false);
        });
    }

    private static void removeItems(ServerPlayer player, Item item, int count) {
        var inv = player.getInventory();
        int remaining = count;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            var stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }

    @Override
    public Type<LearnUmbrellaNodePacket> type() {
        return TYPE;
    }
}
