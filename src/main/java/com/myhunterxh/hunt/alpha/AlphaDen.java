package com.myhunterxh.hunt.alpha;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.island.training.Trainings;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Las guaridas de la isla: una alfa por zona. Sale cerca de quien anda por allí y, si la vencen, tarda en volver. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class AlphaDen extends SavedData {

    private static final String FILE = "myhunterxh_alfas";
    /** Cada cuánto se mira, y una de cuántas veces sale: de media, un minuto después de llegar a la zona. */
    private static final int EVERY = 200, ODDS = 5;
    private static final int NEAR = 34, FAR = 56, SITE_MARGIN = 24;

    /** Hora del mundo a la que puede volver cada una. */
    private final Map<IslandZone, Long> back = new EnumMap<>(IslandZone.class);
    private final Map<IslandZone, UUID> alive = new EnumMap<>(IslandZone.class);

    public static AlphaDen of(ServerLevel island) {
        return island.getDataStorage().computeIfAbsent(new SavedData.Factory<>(AlphaDen::new, AlphaDen::load), FILE);
    }

    private static AlphaDen load(CompoundTag tag, HolderLookup.Provider registries) {
        AlphaDen den = new AlphaDen();
        for (IslandZone z : IslandZone.sectors()) if (tag.contains(z.id)) den.back.put(z, tag.getLong(z.id));
        return den;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        back.forEach((z, at) -> tag.putLong(z.id, at));
        return tag;
    }

    @SubscribeEvent
    public static void onTick(final LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel island) || island.dimension() != Porpora.DIM || island.getGameTime() % EVERY != 0
                || island.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer p : List.copyOf(island.players())) of(island).visit(island, p);
    }

    /**
     * La alfa de un punto. Null fuera de la isla: las zonas se reparten por ángulo y no se acaban nunca, así que sin mirar la distancia también saldrían en
     * el Continente y en las arenas de los jefes, que están en la misma dimensión.
     */
    public static AlphaKind at(double x, double z) {
        if (!IslandShape.isNear(x, z)) return null;
        IslandZone zone = IslandShape.zoneAt(x, z);
        return AlphaKind.of(zone == IslandZone.CENTRO ? IslandZone.ALTIPLANO : zone);
    }

    private void visit(ServerLevel island, ServerPlayer p) {
        AlphaKind kind = at(p.getX(), p.getZ());
        if (kind == null || p.isSpectator() || p.isCreative() || p.getY() > 190 || island.random.nextInt(ODDS) != 0) return;
        IslandZone zone = kind.zone;
        if (!IslandAccess.isOpen(NenCapabilityProvider.get(p), zone) || Trainings.isTraining(p) || StoryEncounters.isFighting(p)) return;
        if (island.getGameTime() < back.getOrDefault(zone, 0L)) return;
        UUID there = alive.get(zone);
        if (there != null && island.getEntity(there) != null) return;
        BlockPos at = lair(island, p, zone);
        if (at != null) appear(island, p, kind, at);
    }

    /** Un sitio de la misma zona, en tierra firme y lejos de los pueblos. Null si no lo encuentra a la primera: ya habrá otra vez. */
    private static BlockPos lair(ServerLevel island, ServerPlayer p, IslandZone zone) {
        for (int i = 0; i < 12; i++) {
            double turn = island.random.nextDouble() * Math.PI * 2, far = NEAR + island.random.nextDouble() * (FAR - NEAR);
            int x = (int) Math.floor(p.getX() + Math.cos(turn) * far), z = (int) Math.floor(p.getZ() + Math.sin(turn) * far);
            if (!island.isLoaded(new BlockPos(x, 64, z)) || IslandSite.near(x, z, SITE_MARGIN) != null) continue;
            BlockPos at = island.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 64, z));
            if (!IslandShape.isNear(x, z) || IslandShape.zoneAt(x, z) != zone || !island.getFluidState(at.below()).isEmpty()) continue;
            return at;
        }
        return null;
    }

    private void appear(ServerLevel island, ServerPlayer p, AlphaKind kind, BlockPos at) {
        AlphaEntity alpha = ModEntities.ALPHAS.get(kind).get().create(island);
        if (alpha == null) return;
        alpha.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, island.random.nextFloat() * 360, 0);
        alpha.tune(AlphaEntity.levelAgainst(kind, NenCapabilityProvider.get(p).getHunterLevel()));
        if (!island.noCollision(alpha)) return;
        island.addFreshEntity(alpha);
        alive.put(kind.zone, alpha.getUUID());
        double dx = at.getX() - p.getX(), dz = at.getZ() - p.getZ();
        String side = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? "east" : "west" : dz > 0 ? "south" : "north";
        p.sendSystemMessage(Component.translatable("hunt.myhunterxh.alpha_near", alpha.getType().getDescription(),
                Component.translatable("hunt.myhunterxh.side." + side)).withStyle(ChatFormatting.GOLD));
        island.playSound(null, p.blockPosition(), ModSounds.vanilla("entity.ravager.roar"), SoundSource.HOSTILE, 0.5F, 0.5F);
    }

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (!(event.getEntity() instanceof AlphaEntity alpha) || !(alpha.level() instanceof ServerLevel world)) return;
        if (world.dimension() == Porpora.DIM) {
            AlphaDen den = of(world);
            den.alive.remove(alpha.kind().zone);
            den.back.put(alpha.kind().zone, world.getGameTime() + NenConfig.COMMON.alphaBackMinutes.get() * 1200L);
            den.setDirty();
        }
        // En el Sin Nombre no se aprende nada: solo hay ceniza.
        if (com.myhunterxh.dimension.Nameless.isHere(world) || !(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        INenCapability cap = NenCapabilityProvider.get(p);
        int worth = (int) Math.round(alpha.alphaLevel() * NenConfig.COMMON.alphaXpPerLevel.get()), xp = cap.addHunterXP(worth);
        com.myhunterxh.party.Parties.share(p, worth);
        NenProgression.recalculate(cap);
        NenCapabilityProvider.sync(p);
        p.displayClientMessage(Component.translatable("hunt.myhunterxh.alpha_down", alpha.getType().getDescription(), xp).withStyle(ChatFormatting.GOLD), true);
    }
}
