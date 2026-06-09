package com.myhunterxh.client;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.hud.AuraParticleHandler;
import com.myhunterxh.client.screen.HatsuLoadoutScreen;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.network.ActivateHatsuPacket;
import com.myhunterxh.network.NenTechniquePacket;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Eventos de cliente en el bus de juego: lee las teclas del Nen y emite los paquetes
 * de activacion al servidor, y dibuja las particulas de aura (Gyo) de las entidades
 * cercanas.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class NenClientGameEvents {

    private NenClientGameEvents() {}

    /**
     * En "modo Nen" intercepta las teclas 1-8 ANTES de que Minecraft procese la hotbar
     * (ClientTickEvent.Pre): consume el clic (para que NO cambie de objeto) y lanza el hatsu
     * equipado en esa ranura. Si la ranura está vacía solo bloquea el cambio de objeto.
     */
    @SubscribeEvent
    public static void onClientTickPre(final ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        if (!NenCombatBar.isActive()) return;

        INenCapability cap = mc.player.getData(ModCapabilities.NEN);
        if (cap == null || !cap.isNenUnlocked()) {
            NenCombatBar.setActive(false);
            return;
        }
        List<String> equipped = cap.getEquippedHatsus();
        int slots = Math.min(8, mc.options.keyHotbarSlots.length);
        for (int i = 0; i < slots; i++) {
            boolean pressed = false;
            while (mc.options.keyHotbarSlots[i].consumeClick()) {
                pressed = true;
            }
            if (!pressed) continue;
            String id = i < equipped.size() ? equipped.get(i) : "";
            if (id == null || id.isEmpty()) continue;
            if (cap.getHatsuCooldown(id) <= 0) {
                PacketDistributor.sendToServer(new ActivateHatsuPacket(id));
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(final ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // Barra de combate de Hatsu: alterna el "modo Nen" de la hotbar (las teclas 1-8
        // pasan a lanzar los hatsus equipados). No abre ninguna pantalla -> no bloquea la cámara.
        while (NenKeyMappings.HATSU_BAR.consumeClick()) {
            if (mc.screen == null) {
                INenCapability barCap = mc.player.getData(ModCapabilities.NEN);
                if (barCap != null && barCap.isNenUnlocked()) {
                    NenCombatBar.toggle();
                } else {
                    NenCombatBar.setActive(false);
                }
            }
        }

        // Loadout: abre la pantalla de equipar Hatsus por páginas/categorías.
        while (NenKeyMappings.HATSU_LOADOUT.consumeClick()) {
            if (mc.screen == null) {
                INenCapability loadCap = mc.player.getData(ModCapabilities.NEN);
                if (loadCap != null && loadCap.isNenUnlocked()) {
                    mc.setScreen(new HatsuLoadoutScreen());
                }
            }
        }

        // Bestia de Nen: B conjura/despide; Sneak+B ordena atacar a lo que miras.
        while (NenKeyMappings.NEN_BEAST.consumeClick()) {
            PacketDistributor.sendToServer(new com.myhunterxh.network.NenBeastPacket(
                    mc.player.isShiftKeyDown()
                            ? com.myhunterxh.network.NenBeastPacket.Action.COMMAND_ATTACK
                            : com.myhunterxh.network.NenBeastPacket.Action.TOGGLE));
        }

        // Teclas (consumiendo el click para evitar repeticiones).
        while (NenKeyMappings.TOGGLE_AURA.consumeClick()) {
            PacketDistributor.sendToServer(new NenTechniquePacket(NenTechniquePacket.Action.TOGGLE_AURA));
        }
        while (NenKeyMappings.TEN.consumeClick()) {
            PacketDistributor.sendToServer(new NenTechniquePacket(NenTechniquePacket.Action.TEN));
        }
        while (NenKeyMappings.REN.consumeClick()) {
            PacketDistributor.sendToServer(new NenTechniquePacket(NenTechniquePacket.Action.REN));
        }
        while (NenKeyMappings.ZETSU.consumeClick()) {
            PacketDistributor.sendToServer(new NenTechniquePacket(NenTechniquePacket.Action.ZETSU));
        }
        while (NenKeyMappings.KO.consumeClick()) {
            PacketDistributor.sendToServer(new NenTechniquePacket(NenTechniquePacket.Action.KO));
        }
        while (NenKeyMappings.KEN.consumeClick()) {
            PacketDistributor.sendToServer(new NenTechniquePacket(NenTechniquePacket.Action.KEN));
        }
        while (NenKeyMappings.EN.consumeClick()) {
            PacketDistributor.sendToServer(new NenTechniquePacket(NenTechniquePacket.Action.EN));
        }
        while (NenKeyMappings.GYO.consumeClick()) {
            PacketDistributor.sendToServer(new NenTechniquePacket(NenTechniquePacket.Action.GYO));
        }

        // Partículas de imbue en el item principal (efecto Haki visual).
        if (mc.level != null) {
            ItemStack held = mc.player.getMainHandItem();
            long gt = mc.level.getGameTime();
            if (NenImbuedItem.isImbued(held, gt) && gt % 3 == 0) {
                NenType nt = NenImbuedItem.imbuedType(held);
                DustParticleOptions dust = new DustParticleOptions(nt.getColor(), 0.8F);
                Vec3 pos = mc.player.getEyePosition().subtract(0, 0.6, 0)
                        .add(mc.player.getLookAngle().scale(0.5));
                mc.level.addParticle(dust, pos.x, pos.y, pos.z,
                        (mc.player.getRandom().nextDouble() - 0.5) * 0.15,
                        (mc.player.getRandom().nextDouble() - 0.5) * 0.15,
                        (mc.player.getRandom().nextDouble() - 0.5) * 0.15);
            }
        }

        // Particulas de aura (Gyo) de entidades cercanas.
        if (mc.isPaused()) return;
        double radius = 24.0;
        for (LivingEntity entity : mc.level.getEntitiesOfClass(LivingEntity.class,
                mc.player.getBoundingBox().inflate(radius))) {
            AuraParticleHandler.emitFor(entity);
        }

        // En: resaltado de percepcion de las entidades con aura dentro del radio (solo este cliente).
        INenCapability localCap = mc.player.getData(ModCapabilities.NEN);
        if (localCap != null && localCap.isEnActive()) {
            double enRadius = EnHandler.perceptionRadius(localCap.getHunterLevel());
            for (LivingEntity entity : mc.level.getEntitiesOfClass(LivingEntity.class,
                    mc.player.getBoundingBox().inflate(enRadius))) {
                if (entity == mc.player) continue;
                AuraParticleHandler.emitEnHighlight(entity);
            }
        }

        // Gyo: revela auras ocultas (incluido Zetsu) y el tipo de las entidades cercanas.
        if (localCap != null && GyoHandler.isActive(localCap)) {
            for (LivingEntity entity : mc.level.getEntitiesOfClass(LivingEntity.class,
                    mc.player.getBoundingBox().inflate(radius))) {
                if (entity == mc.player) continue;
                AuraParticleHandler.emitGyoReveal(entity);
            }
        }
    }
}
