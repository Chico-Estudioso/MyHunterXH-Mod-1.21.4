package com.myhunterxh.nameless;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.Nameless;
import com.myhunterxh.dimension.nameless.NamelessShape;
import com.myhunterxh.dimension.nameless.NamelessShape.Rift;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.NamelessSyncPacket;
import com.myhunterxh.prestige.Pouch;
import com.myhunterxh.prestige.PrestigeGear;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Entrar, salir, volver a un ancla y levantarse después de caer. También, lo que se pulsa en la Brújula sin Norte. */
public final class NamelessTrip {

    /** Lo que mandó por última vez de la grieta más cercana, para no repetirlo. */
    private static final Map<UUID, Long> NEAR = new HashMap<>();

    private NamelessTrip() {}

    public static Component tr(String key, Object... args) { return Component.translatable("nameless.myhunterxh." + key, args); }

    static void title(ServerPlayer p, Component title, Component line) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 16));
        p.connection.send(new ClientboundSetSubtitleTextPacket(line));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    // ── La Brújula ────────────────────────────────────────────────────────────

    /** ¿Ha hecho lo que hace falta? Los renaceres para tenerla; el nivel, además, para usarla. */
    public static boolean isStrong(INenCapability cap) {
        return !cap.innate().mustChoose() && cap.getHunterLevel() >= NenConfig.COMMON.namelessLevel.get();
    }

    /** Una vez por segundo: el Primero se la da a quien vuelve a estar en lo más alto con los renaceres hechos. */
    static void offer(ServerPlayer p, INenCapability cap) {
        if (cap.nameless().hasCompass() || cap.innate().rebirths() < NenConfig.COMMON.namelessRebirths.get() || !isStrong(cap)
                || StoryDialogue.isPlaying(p) || PrestigeGear.isBusy(p)) return;
        cap.nameless().giveCompass();
        Pouch.give(p, new ItemStack(ModItems.NAMELESS_COMPASS.get()));
        p.playNotifySound(ModSounds.vanilla("block.respawn_anchor.charge"), SoundSource.PLAYERS, 1.0F, 0.5F);
        StoryDialogue.play(p, List.of(
                "§8§o(Se te para el aura un segundo entero. Alguien te está mirando desde muy lejos.)",
                "§f[El Primero] Has vuelto a subir. Ya no lo haces por mí, ¿verdad?",
                "§f[El Primero] Más allá del Borde hay un sitio. No es el Continente. Nadie lo ha llamado de ninguna manera, y él tampoco contesta.",
                "§f[El Primero] Recuerda a todo el que has vencido. Y te lo devuelve.",
                "§8§o(Tienes algo en la mano. Una brújula. La aguja no se está quieta.)",
                "§8[Objetivo] §fUsa la §dBrújula sin Norte§f en un sitio tranquilo. Ya no hay nada que terminar: solo lo hondo que quieras llegar."));
    }

    /** Si la ha perdido, el Primero se la vuelve a dar al hablar con él. */
    public static void again(ServerPlayer p) {
        if (NenCapabilityProvider.get(p).nameless().hasCompass() && !p.getInventory().hasAnyMatching(s -> s.is(ModItems.NAMELESS_COMPASS.get()))) {
            Pouch.give(p, new ItemStack(ModItems.NAMELESS_COMPASS.get()));
        }
    }

    /** Por qué no se puede viajar ni empezar nada ahora mismo, o null. */
    static Component unrest(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (!cap.nameless().hasCompass()) return tr("not_yet");
        if (!isStrong(cap)) return tr("weak", NenConfig.COMMON.namelessLevel.get());
        return !p.isAlive() || p.isSpectator() || PrestigeGear.isBusy(p) || Row.of(p) != null ? tr("busy") : null;
    }

    /** Lo que se pulsa en la pantalla. */
    public static void handle(ServerPlayer p, String action) {
        int cut = action.indexOf(':');
        String what = cut < 0 ? action : action.substring(0, cut), id = cut < 0 ? "" : action.substring(cut + 1);
        switch (what) {
            case "favor" -> Row.choose(p, id);
            case "giveup" -> Row.giveUp(p);
            case "buy" -> Ashes.buy(p, id);
            case "wear" -> Ashes.wear(p, id);
            default -> {
                Component no = unrest(p);
                if (no == null) no = go(p, what, id);
                if (no != null) p.displayClientMessage(no, true);
            }
        }
        if (NenCapabilityProvider.get(p).nameless().takeDirty()) sync(p, "");
    }

    private static Component go(ServerPlayer p, String what, String id) {
        boolean here = Nameless.isHere(p.level());
        switch (what) {
            case "enter" -> { if (!here) enter(p); }
            case "leave" -> { if (here) leave(p); }
            case "hub" -> { if (here) arrive(p, null); }
            case "anchor" -> {
                NamelessState.Anchor to = id.matches("-?\\d{1,19}") ? NenCapabilityProvider.get(p).nameless().anchor(Long.parseLong(id)) : null;
                if (to == null) return null;
                if (!here) enter(p);
                arrive(p, to);
            }
            case "row" -> {
                Row.Mode mode = Row.Mode.byId(id);
                return mode == null ? null : Row.start(p, mode);
            }
            default -> { }
        }
        return null;
    }

    // ── Ir y volver ───────────────────────────────────────────────────────────

    private static CompoundTag here(ServerPlayer p) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", p.level().dimension().location().toString());
        tag.putDouble("x", p.getX());
        tag.putDouble("y", p.getY());
        tag.putDouble("z", p.getZ());
        tag.putFloat("yaw", p.getYRot());
        return tag;
    }

    /** Al último sitio donde se quedó o, la primera vez, a la llegada. */
    public static boolean enter(ServerPlayer p) {
        ServerLevel level = p.server.getLevel(Nameless.DIM);
        if (level == null) return false;
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        state.setHome(here(p));
        CompoundTag spot = state.spot();
        if (spot.isEmpty()) arrive(p, null);
        else move(p, level, spot.getDouble("x"), spot.getDouble("y"), spot.getDouble("z"), spot.getFloat("yaw"));
        title(p, tr("name").copy().withColor(0xD8D2C8), tr("depth", NamelessShape.depthAt(p.getX(), p.getZ())));
        return true;
    }

    /** A donde estaba al entrar. */
    static void leave(ServerPlayer p) {
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        state.setSpot(here(p));
        CompoundTag home = state.home();
        ResourceLocation id = ResourceLocation.tryParse(home.getString("dim"));
        ServerLevel to = home.isEmpty() || id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (to != null && !Nameless.isHere(to)) {
            move(p, to, home.getDouble("x"), home.getDouble("y"), home.getDouble("z"), home.getFloat("yaw"));
        } else {
            ServerLevel overworld = p.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            move(p, overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0);
        }
    }

    private static void move(ServerPlayer p, ServerLevel to, double x, double y, double z, float yaw) {
        p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 60, 0.4, 0.8, 0.4, 0.1);
        p.stopRiding();
        p.teleportTo(to, x, y, z, Set.<Relative>of(), yaw, 0, true);
        p.resetFallDistance();
        p.playNotifySound(ModSounds.vanilla("block.portal.travel"), SoundSource.PLAYERS, 0.25F, 1.6F);
        NEAR.remove(p.getUUID());
    }

    /** Junto a un ancla o, con null, en la llegada. */
    static void arrive(ServerPlayer p, NamelessState.Anchor to) {
        ServerLevel level = p.server.getLevel(Nameless.DIM);
        if (level == null) return;
        if (to == null) {
            move(p, level, NamelessShape.ARRIVAL[0], NamelessShape.ARRIVAL[1], NamelessShape.ARRIVAL[2], 180);
            return;
        }
        int x = to.x(), z = to.z() + 5;
        level.getChunk(x >> 4, z >> 4); // sin terreno todavía no hay suelo que medir
        move(p, level, x + 0.5, Math.max(to.floor(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)), z + 0.5, 180);
    }

    /** Ha caído allí: se levanta en el ancla más cercana, con todo encima y sin la racha. */
    static void fall(ServerPlayer p) {
        StoryEncounters.fall(p);
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        int lost = state.streak();
        state.setStreak(0);
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        p.clearFire();
        p.setAirSupply(p.getMaxAirSupply());
        p.getFoodData().eat(20, 1);
        p.invulnerableTime = 60;
        NamelessState.Anchor best = null;
        double least = Math.hypot(p.getX(), p.getZ());
        for (NamelessState.Anchor a : state.anchors()) {
            double d = Math.hypot(p.getX() - a.x(), p.getZ() - a.z());
            if (d < least) {
                least = d;
                best = a;
            }
        }
        arrive(p, best);
        title(p, tr("fallen").copy().withColor(0xD8D2C8), lost > 0 ? tr("fallen.streak", lost) : tr("fallen.nothing"));
    }

    // ── Lo que sabe el cliente ────────────────────────────────────────────────

    /** Lo suyo, la grieta más cercana y cómo va la Fila. {@code open}: qué pantalla abrir, o "". */
    public static void sync(ServerPlayer p, String open) {
        NamelessState state = NenCapabilityProvider.get(p).nameless();
        state.takeDirty();
        CompoundTag tag = state.save();
        Rift near = Nameless.isHere(p.level()) ? Rifts.nearest(state, p.getX(), p.getZ()) : null;
        if (near != null) {
            CompoundTag at = new CompoundTag();
            at.putInt("x", near.x());
            at.putInt("y", near.floor());
            at.putInt("z", near.z());
            at.putInt("depth", near.depth());
            at.putString("trial", Rifts.trial(near).id);
            tag.put("near", at);
        }
        Row row = Row.of(p);
        if (row != null) tag.put("row", row.view());
        PacketDistributor.sendToPlayer(p, new NamelessSyncPacket(tag, open));
    }

    /** Si la grieta más cercana ha cambiado, hay que decírselo. */
    static void look(ServerPlayer p, NamelessState state) {
        Rift near = Rifts.nearest(state, p.getX(), p.getZ());
        Long id = near == null ? Long.MIN_VALUE : near.id();
        if (!id.equals(NEAR.put(p.getUUID(), id))) state.markDirty();
    }

    static void forget(ServerPlayer p) { NEAR.remove(p.getUUID()); }
    static void forgetAll() { NEAR.clear(); }
}
