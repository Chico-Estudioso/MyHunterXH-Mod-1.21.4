package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.NenRegeneration;
import com.myhunterxh.nen.technique.EnHandler;
import com.myhunterxh.nen.technique.GyoHandler;
import com.myhunterxh.nen.technique.KoHandler;
import com.myhunterxh.nen.technique.RenHandler;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Eventos por jugador: tick de aura, interrupcion de Ren, comprobacion de Colapso
 * y sincronizacion al entrar/reaparecer. Solo actua en el servidor.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class PlayerNenEvents {

    private PlayerNenEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(final PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        INenCapability cap = NenCapabilityProvider.get(serverPlayer);
        if (!cap.isNenUnlocked()) return;

        boolean changed = false;

        // Duracion/cooldown del buff de Ren.
        changed |= RenHandler.tick(serverPlayer, cap);

        // Cooldown de Ko.
        changed |= KoHandler.tick(cap);

        // Duracion/cooldown de Gyo.
        changed |= GyoHandler.tick(cap);

        // Cooldowns de tecnicas Hatsu (el sync periodico actualiza el HUD/rueda).
        if (!cap.getHatsuCooldowns().isEmpty()) {
            cap.getHatsuCooldowns().replaceAll((id, t) -> t - 1);
            cap.getHatsuCooldowns().values().removeIf(t -> t <= 0);
        }

        // Regeneracion/consumo de aura.
        changed |= NenRegeneration.tick(serverPlayer, cap);

        // Colapso de aura si el aura activa cae a 0.
        if (cap.isNenActivated() && cap.getCurrentAura() <= 0.0F) {
            NenCombat.checkCollapse(serverPlayer, cap);
            changed = true;
        }

        // En: aplica Glowing a entidades cercanas cada segundo para que el jugador las vea
        // a través de paredes/oscuridad. También visible para otros con Gyo activo.
        if (serverPlayer.tickCount % 20 == 0 && cap.isEnActive()) {
            double enRadius = EnHandler.perceptionRadius(cap.getHunterLevel());
            for (LivingEntity nearby : serverPlayer.serverLevel().getEntitiesOfClass(
                    LivingEntity.class, serverPlayer.getBoundingBox().inflate(enRadius),
                    e -> e != serverPlayer)) {
                nearby.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
            }
        }

        // Limpia el tinte/imbuición de la mano cuando el aura del item ha expirado.
        net.minecraft.world.item.ItemStack held = serverPlayer.getMainHandItem();
        if (held.has(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA)
                && !com.myhunterxh.items.NenImbuedItem.isImbued(held, serverPlayer.level().getGameTime())) {
            com.myhunterxh.items.NenImbuedItem.clearImbue(held);
        }

        // Sincroniza periodicamente o cuando hay cambios relevantes.
        if (changed || serverPlayer.tickCount % 20 == 0) {
            NenCapabilityProvider.sync(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLogin(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            INenCapability cap = NenCapabilityProvider.get(player);
            NenProgression.recalculate(cap);
            NenCapabilityProvider.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(final PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // copyOnDeath ya preserva los datos; recalculamos derivados y sincronizamos.
            INenCapability cap = NenCapabilityProvider.get(player);
            NenProgression.recalculate(cap);
            NenCapabilityProvider.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(final PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NenCapabilityProvider.sync(player);
        }
    }
}
