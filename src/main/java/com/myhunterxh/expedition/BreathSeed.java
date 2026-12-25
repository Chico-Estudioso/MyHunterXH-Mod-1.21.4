package com.myhunterxh.expedition;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryDialogue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** La semilla, el árbol que sale de ella y el fruto que permite respirar en el Continente. */
public final class BreathSeed {

    /** Recarga entre un riego y otro. */
    private static final String WATERED = "riego_semilla";
    private static final String FRUIT = "fruto_aliento";
    /** Dónde la ha plantado, para no darle otra mientras crece. */
    private static final String PLANTED = "myhunterxh_semilla";

    private BreathSeed() {}

    // ── La semilla en la mano ─────────────────────────────────────────────────

    public static boolean carries(ServerPlayer p) { return p.getInventory().countItem(ModItems.BREATH_SEED.get()) > 0; }

    public static void give(ServerPlayer p) {
        if (carries(p)) return;
        ItemStack stack = new ItemStack(ModItems.BREATH_SEED.get());
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    public static void take(ServerPlayer p) {
        p.getInventory().clearOrCountMatchingItems(s -> s.is(ModItems.BREATH_SEED.get()), -1, p.inventoryMenu.getCraftSlots());
        p.inventoryMenu.broadcastChanges();
    }

    // ── El brote ──────────────────────────────────────────────────────────────

    /** Se apunta dónde está su brote. */
    public static void planted(ServerPlayer p, BlockPos pos) {
        var kept = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("dim", p.level().dimension().location().toString());
        tag.putLong("pos", pos.asLong());
        kept.put(PLANTED, tag);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        StoryDialogue.play(p, List.of(
                "§8§o(La tierra se cierra sola. Un momento después, asoma.)",
                "§8[Objetivo] §fRiégala con tu aura: §aclic derecho§f sobre el brote, " + BreathSaplingBlock.FEEDS + " veces."));
    }

    /** ¿Sigue en pie lo que plantó? Si ese sitio no está cargado, se da por bueno. */
    public static boolean isGrowing(ServerPlayer p) {
        var tag = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(PLANTED);
        var id = net.minecraft.resources.ResourceLocation.tryParse(tag.getString("dim"));
        if (tag.isEmpty() || id == null) return false;
        GlobalPos at = GlobalPos.of(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id), BlockPos.of(tag.getLong("pos")));
        ServerLevel level = p.server.getLevel(at.dimension());
        if (level == null) return false;
        if (!level.isLoaded(at.pos())) return true;
        BlockState state = level.getBlockState(at.pos());
        return state.getBlock() instanceof BreathSaplingBlock || state.is(com.myhunterxh.common.registry.ContinentBlocks.BREATH_LOG.get());
    }

    /** Le da un poco de aura al brote. True si ha bebido. */
    public static boolean water(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
        INenCapability cap = NenCapabilityProvider.get(p);
        float cost = cap.getMaxAura() * NenConfig.COMMON.seedAura.get().floatValue();
        String no = !cap.isNenUnlocked() ? "asleep" : cap.getHatsuCooldown(WATERED) > 0 ? "full" : cap.getCurrentAura() < cost ? "aura" : null;
        if (no != null) {
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.seed." + no, (cap.getHatsuCooldown(WATERED) + 19) / 20), true);
            return false;
        }
        int fed = state.getValue(BreathSaplingBlock.FED) + 1;
        if (fed >= BreathSaplingBlock.FEEDS && !BreathTree.fits(level, pos)) {
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.seed.room"), true);
            return false;
        }
        cap.setCurrentAura(cap.getCurrentAura() - cost);
        cap.setHatsuCooldown(WATERED, NenConfig.COMMON.seedSeconds.get() * 20);
        NenCapabilityProvider.sync(p);
        level.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.35, 0.4, 0.35, 0.02);
        level.playSound(null, pos, ModSounds.vanilla("block.amethyst_block.resonate"), SoundSource.BLOCKS, 1.0F, 0.7F + fed * 0.12F);
        if (fed < BreathSaplingBlock.FEEDS) {
            level.setBlockAndUpdate(pos, state.setValue(BreathSaplingBlock.FED, fed));
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.seed.drinks", fed, BreathSaplingBlock.FEEDS), true);
            return true;
        }
        BreathTree.grow(level, pos);
        level.playSound(null, pos, ModSounds.vanilla("block.beacon.activate"), SoundSource.BLOCKS, 1.5F, 0.8F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 4, pos.getZ() + 0.5, 140, 2.5, 3.0, 2.5, 0.08);
        if (!cap.expedition().hasLungs()) {
            StoryDialogue.play(p, List.of(
                    "§8§o(Crece de golpe, como si llevara cincuenta años esperando.)",
                    "§8[Objetivo] §fCoge un §afruto§f del árbol y cómetelo."));
        }
        return true;
    }

    // ── El fruto ──────────────────────────────────────────────────────────────

    public static boolean canEat(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        return !cap.expedition().hasLungs() || cap.getHatsuCooldown(FRUIT) <= 0;
    }

    /** La primera vez, respirar. Las siguientes, aire, un poco de aura y la presión a cero. */
    public static void eat(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        p.setAirSupply(p.getMaxAirSupply());
        Expedition.calm(p);
        if (!cap.expedition().hasLungs()) {
            cap.expedition().setLungs(true);
            List<String> lines = new ArrayList<>(List.of(
                    "§8§o(No sabe a nada. Luego respiras, y es como si hasta hoy lo hubieras hecho a medias.)",
                    "§6[Netero] §fSe te nota en la voz. Bien. Ahora solo te falta una puerta."));
            if (cap.expedition().vow().isSworn()) lines.addAll(ActThree.keepVow(p, cap));
            StoryDialogue.play(p, lines);
        } else {
            cap.addAura(cap.getMaxAura() * NenConfig.COMMON.fruitAura.get().floatValue());
            cap.setHatsuCooldown(FRUIT, NenConfig.COMMON.fruitSeconds.get() * 20);
        }
        NenCapabilityProvider.sync(p);
        p.serverLevel().sendParticles(ParticleTypes.GLOW, p.getX(), p.getY(0.7), p.getZ(), 40, 0.4, 0.6, 0.4, 0.05);
    }
}
