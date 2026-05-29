package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.technique.KenHandler;
import com.myhunterxh.nen.technique.KoHandler;
import com.myhunterxh.nen.technique.TenHandler;
import com.myhunterxh.nen.technique.ZetsuHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Eventos de combate con Nen: aplica los multiplicadores ofensivos del aura, la
 * resistencia de Ten y el reparto de XP de Cazador al matar. Logica de servidor.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class CombatNenEvents {

    private CombatNenEvents() {}

    @SubscribeEvent
    public static void onIncomingDamage(final LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;

        float amount = event.getAmount();

        // Atacante con un item impregnado de Nen: aplica el multiplicador segun la
        // cobertura del objetivo y consume la impregnacion (un solo golpe).
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            // Ko: el golpe armado multiplica el dano y se consume.
            INenCapability attackerCap = NenCapabilityProvider.getOrNull(attacker);
            if (attackerCap != null && attackerCap.isKoArmed()) {
                amount *= KoHandler.damageMultiplier();
                attackerCap.setKoArmed(false);
                if (attacker instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("§6¡Ko!"), true);
                    NenCapabilityProvider.sync(sp);
                }
            }
            // Ren: el aura concentrada potencia el cuerpo fisico (+50% dano base).
            if (attackerCap != null && attackerCap.getActiveTechnique() == NenTechnique.REN) {
                amount *= NenConfig.COMMON.renBoostMultiplier.get().floatValue();
            }

            ItemStack weapon = attacker.getMainHandItem();
            long gameTime = attacker.level().getGameTime();
            if (NenImbuedItem.isImbued(weapon, gameTime)) {
                // Bonus de tipo (Haki-like): depende del tipo de Nen del atacante
                com.myhunterxh.nen.NenType imbueType = NenImbuedItem.imbuedType(weapon);
                amount *= NenImbuedItem.damageMultiplier(imbueType);
                // Además aplica el modificador defensivo del objetivo
                amount = NenCombat.modifyOutgoingDamage(target, amount, true);
                NenImbuedItem.clearImbue(weapon);
                // Sonido de golpe imbuido
                attacker.level().playSound(null, attacker.blockPosition(),
                        com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"),
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.8F);
            }
        }

        // Resistencia de Ten del objetivo frente a dano de Nen.
        INenCapability targetCap = NenCapabilityProvider.getOrNull(target);
        if (targetCap != null) {
            float resist = TenHandler.damageResistance(targetCap);
            if (resist > 0.0F) {
                amount *= (1.0F - resist);
            }
            float ken = KenHandler.damageReduction(targetCap);
            if (ken > 0.0F) {
                amount *= (1.0F - ken);
            }
        }

        if (amount != event.getAmount()) {
            event.setAmount(Math.max(0.0F, amount));
        }
    }

    /** Zetsu: los mobs hostiles no pueden fijar como objetivo a un jugador con el aura suprimida. */
    @SubscribeEvent
    public static void onChangeTarget(final LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Enemy)) return;
        if (!(event.getNewAboutToBeSetTarget() instanceof Player player)) return;

        INenCapability cap = NenCapabilityProvider.getOrNull(player);
        if (cap != null && ZetsuHandler.isSuppressed(cap)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;

        INenCapability cap = NenCapabilityProvider.get(killer);

        // Duelo de Meruem: derrotarlo desbloquea el aprendizaje de sus tecnicas.
        if (event.getEntity() instanceof com.myhunterxh.entity.MentorEntity mentor
                && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(mentor.getType()).getPath().equals("meruem")) {
            cap.setDefeatedMeruem(true);
            killer.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Has derrotado a Meruem. Ahora puede ensenarte."), false);
        }

        if (!cap.isNenUnlocked()) return;

        boolean ren = cap.getActiveTechnique() == com.myhunterxh.nen.NenTechnique.REN;
        boolean nenActive = cap.isNenActivated();
        int xp = NenProgression.xpForKill(nenActive, ren);

        cap.addHunterXP(xp);
        NenProgression.recalculate(cap);

        // Progreso de misiones de caza.
        com.myhunterxh.mission.Missions.onKill(killer,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getKey(event.getEntity().getType()).getPath());

        NenCapabilityProvider.sync(killer);
    }

    /** Shift + clic derecho con un arma: impregna el item con el aura del jugador. */
    @SubscribeEvent
    public static void onImbue(final PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        if (!player.isShiftKeyDown()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        if (!(player instanceof ServerPlayer serverPlayer)) return;
        INenCapability cap = NenCapabilityProvider.get(serverPlayer);
        if (NenImbuedItem.imbue(stack, cap, player.level().getGameTime())) {
            NenCapabilityProvider.sync(serverPlayer);
            player.level().playSound(null, player.blockPosition(),
                    com.myhunterxh.common.registry.ModSounds.vanilla("block.enchantment_table.use"),
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.4F);
            event.setCanceled(true);
        }
    }
}
