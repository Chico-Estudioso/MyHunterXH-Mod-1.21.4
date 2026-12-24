package com.myhunterxh.prestige;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.items.AuraVialItem;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.PrestigeSyncPacket;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.function.Predicate;

/** Lo que el Equipo del Cazador hace solo. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class PrestigeEvents {

    private PrestigeEvents() {}

    @SubscribeEvent
    public static void onTick(final PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0 || !p.isAlive()) return;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap == null) return;
        PrestigeState state = cap.prestige();
        if (state.hasBuried()) unbury(p, state);
        if (state.uses(PrestigeTool.FAJA)) drink(p, cap);
        if (state.uses(PrestigeTool.FRAGUA) && p.tickCount % (NenConfig.COMMON.forgeRepairSeconds.get() * 20) == 0) repair(p);
        Tracker.tick(p, cap);
        if (state.takeDirty()) PrestigeSyncPacket.send(p);
    }

    // ── Zurrón de ecos ───────────────────────────────────────

    @SubscribeEvent
    public static void onPickup(final ItemEntityPickupEvent.Pre event) {
        ItemEntity item = event.getItemEntity();
        if (!(event.getPlayer() instanceof ServerPlayer p) || item.hasPickUpDelay() || p.isSpectator()) return;
        ItemStack stack = item.getItem();
        int before = stack.getCount();
        if (!Pouch.take(p, stack)) return;
        p.take(item, before - stack.getCount());
        // Lo que no ha cabido lo recoge Minecraft en el tick siguiente: si siguiera en este, lo contaría dos veces.
        event.setCanPickup(TriState.FALSE);
        if (stack.isEmpty()) item.discard();
        else item.setItem(stack.copy());
    }

    // ── Faja de viales ────────────────────────────────────────

    /** Un vial cargado de cualquier tipo. */
    private static final Predicate<ItemStack> VIAL = s -> s.is(ModItems.AURA_VIAL.get()) && AuraVialItem.typeOf(s) != NenType.UNKNOWN;

    /** Bebe un vial si le falta aura. True si lo ha hecho. */
    public static boolean drink(ServerPlayer p, INenCapability cap) {
        float max = cap.getMaxAura();
        if (!cap.isNenUnlocked() || cap.getCurrentAura() >= max * NenConfig.COMMON.beltBelow.get() || cap.getHatsuCooldown(PrestigeGear.BELT_REST) > 0
                || Pouch.spend(p, VIAL, 1) > 0) return false;
        cap.setCurrentAura(Math.min(max, cap.getCurrentAura() + max * NenConfig.COMMON.beltAura.get().floatValue()));
        cap.setHatsuCooldown(PrestigeGear.BELT_REST, NenConfig.COMMON.beltSeconds.get() * 20);
        Pouch.give(p, new ItemStack(ModItems.CRYSTAL_VIAL.get()));
        NenCapabilityProvider.sync(p);
        p.serverLevel().sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY(0.6), p.getZ(), 24, 0.4, 0.5, 0.4, 0.3);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("entity.generic.drink"), SoundSource.PLAYERS, 0.6F, 1.3F);
        return true;
    }

    // ── Fragua de bolsillo ──────────────────────────────────────

    /** Un punto a cada cosa puesta o en la mano que tenga arreglo. */
    private static void repair(ServerPlayer p) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = p.getItemBySlot(slot);
            if (worn.isDamaged() && worn.has(DataComponents.REPAIRABLE)) worn.setDamageValue(worn.getDamageValue() - 1);
        }
    }

    /** Lo que se pica sale ya fundido. Después de la Fortuna, para que cuente todo lo que ha salido; con Toque de seda, no. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(final BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer p) || !event.getState().is(Tags.Blocks.ORES) && !event.getState().is(ModBlocks.NEN_ORE.get())) return;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap == null || !cap.prestige().uses(PrestigeTool.FRAGUA)) return;
        ServerLevel level = event.getLevel();
        var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        if (EnchantmentHelper.getItemEnchantmentLevel(silk, event.getTool()) > 0) return;
        for (ItemEntity drop : event.getDrops()) drop.setItem(smelt(level, drop.getItem()));
    }

    /** En lo que se convierte en un horno, o lo mismo si no se funde. */
    public static ItemStack smelt(ServerLevel level, ItemStack raw) {
        SingleRecipeInput in = new SingleRecipeInput(raw);
        ItemStack out = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, in, level)
                .map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY);
        return out.isEmpty() ? raw : out.copyWithCount(out.getCount() * raw.getCount());
    }

    // ── Botas ingrávidas ───────────────────────────────────────

    @SubscribeEvent
    public static void onFall(final LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap != null && cap.prestige().uses(PrestigeTool.BOTAS)) event.setCanceled(true);
    }

    // ── Sello del alba ────────────────────────────────────────

    /** La muerte va en serio: se guarda todo antes de que caiga al suelo. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(final LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap != null && cap.prestige().owns(PrestigeTool.SELLO)) bury(p, cap.prestige());
    }

    public static void bury(ServerPlayer p, PrestigeState state) {
        if (state.hasBuried()) unbury(p, state);
        Inventory inv = p.getInventory();
        NonNullList<ItemStack> items = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) items.set(i, inv.getItem(i));
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, p.registryAccess());
        state.bury(tag.getList("Items", Tag.TAG_COMPOUND), p.experienceLevel, p.experienceProgress);
        inv.clearContent();
        p.setExperienceLevels(0);
        p.setExperiencePoints(0);
    }

    /** Devuelve lo guardado, cada cosa a su hueco. Si algo lo ocupa ya, a donde quepa. */
    public static void unbury(ServerPlayer p, PrestigeState state) {
        Inventory inv = p.getInventory();
        NonNullList<ItemStack> items = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        CompoundTag tag = new CompoundTag();
        tag.put("Items", state.buried());
        ContainerHelper.loadAllItems(tag, items, p.registryAccess());
        int levels = state.buriedLevels();
        float progress = state.buriedProgress();
        state.forgetBuried();
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) continue;
            if (inv.getItem(i).isEmpty()) inv.setItem(i, s);
            else if (!inv.add(s)) p.drop(s, false);
        }
        p.giveExperienceLevels(levels);
        p.setExperiencePoints((int) (progress * p.getXpNeededForNextLevel()));
    }

    @SubscribeEvent
    public static void onRespawn(final PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        PrestigeState state = NenCapabilityProvider.get(p).prestige();
        if (state.hasBuried()) unbury(p, state);
    }
}
