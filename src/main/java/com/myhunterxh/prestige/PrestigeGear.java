package com.myhunterxh.prestige;

import com.myhunterxh.boss.BossArena;
import com.myhunterxh.card.CardEffects;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.GreedIsland;
import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandShape;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.island.training.Trainings;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.PrestigeActionPacket;
import com.myhunterxh.network.PrestigeSyncPacket;
import com.myhunterxh.story.StoryEncounters;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** El Equipo del Cazador visto desde el servidor: fabricarlo y todo lo que se le pide desde su pantalla o con una tecla. */
public final class PrestigeGear {

    /** Nombres con los que se guardan sus recargas, junto a las de los Hatsus. */
    public static final String BEACON_REST = "gear_baliza", BELT_REST = "gear_faja", LOADOUT_REST = "gear_memoria";

    /** Ticks sin que nadie le haga daño para poder viajar o cambiarse. */
    private static final int CALM = 200;
    /** Cuántos bloques se busca hacia arriba si el sitio guardado se ha tapado. */
    private static final int CLIMB = 6;

    private PrestigeGear() {}

    public static boolean isKnown(INenCapability cap, PrestigeTool tool) { return tool.mineral.isKnownWith(cap.innate().rebirths()); }

    public static int minerals(Player p, Mineral m) { return Pouch.count(p, s -> s.is(m.item())); }

    public static boolean canCraft(Player p, INenCapability cap, PrestigeTool tool) {
        return isKnown(cap, tool) && !cap.prestige().owns(tool) && (p.isCreative()
                || minerals(p, tool.mineral) >= tool.amount && HuntForge.count(p, tool.part, tool.grade) >= tool.parts);
    }

    public static void act(ServerPlayer p, PrestigeActionPacket.Kind kind, String arg) {
        if (!p.isAlive() || p.isSpectator()) return;
        INenCapability cap = NenCapabilityProvider.get(p);
        PrestigeState state = cap.prestige();
        switch (kind) {
            case OFFER -> Offering.give(p, arg);
            case CRAFT -> craft(p, cap, PrestigeTool.byId(arg));
            case SWITCH -> {
                PrestigeTool tool = PrestigeTool.byId(arg);
                if (tool != null) state.flip(tool);
            }
            case POUCH -> {
                if (state.owns(PrestigeTool.ZURRON)) p.openMenu(new SimpleMenuProvider((id, inv, who) -> ChestMenu.threeRows(id, inv, state.pouch()),
                        Component.translatable(PrestigeTool.ZURRON.key())));
            }
            case POCKET -> {
                if (!state.owns(PrestigeTool.BOLSILLO)) return;
                if (arg.equals("cofre")) CardEffects.enderBag(p, Component.translatable("container.enderchest"));
                else CardEffects.workshop(p, Component.translatable("container.crafting"));
            }
            case BEACON_SAVE -> save(p, state, number(arg));
            case BEACON_GO -> travel(p, cap, number(arg));
            case LOADOUT -> loadout(p, cap, arg.isEmpty() ? state.loadout() + 1 : number(arg));
            case JUMP -> jump(p, state);
            case POINTS -> refund(p, cap);
            case WEAR -> Keepsakes.wear(p, arg);
        }
        if (state.takeDirty()) PrestigeSyncPacket.send(p);
    }

    private static int number(String arg) {
        return arg.length() == 1 && Character.isDigit(arg.charAt(0)) ? arg.charAt(0) - '0' : -1;
    }

    private static void craft(ServerPlayer p, INenCapability cap, PrestigeTool tool) {
        if (tool == null || !canCraft(p, cap, tool)) return;
        if (!p.isCreative()) {
            Pouch.spend(p, s -> s.is(tool.mineral.item()), tool.amount);
            HuntForge.spend(p, tool.part, tool.parts, tool.grade);
        }
        cap.prestige().add(tool);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("block.amethyst_block.resonate"), SoundSource.PLAYERS, 1.0F, 1.2F);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("block.smithing_table.use"), SoundSource.PLAYERS, 0.8F, 1.1F);
        p.sendSystemMessage(Component.translatable("prestige.myhunterxh.made", Component.translatable(tool.key()).withColor(tool.mineral.color)));
    }

    // ── Baliza de eco ────────────────────────────────────────

    /** En medio de un combate o de un entrenamiento no se viaja ni se cambia nada. */
    public static boolean isBusy(ServerPlayer p) {
        return BossArena.isInFight(p.getUUID()) || StoryEncounters.isFighting(p) || Trainings.isTraining(p) || GreedIsland.isInside(p)
                || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < CALM;
    }

    private static boolean refuse(ServerPlayer p, String why, Object... args) {
        p.displayClientMessage(Component.translatable("prestige.myhunterxh.no." + why, args).withStyle(ChatFormatting.RED), true);
        return false;
    }

    private static void save(ServerPlayer p, PrestigeState state, int slot) {
        if (!state.owns(PrestigeTool.BALIZA) || slot < 0 || slot >= PrestigeState.BEACONS) return;
        if (isBusy(p)) {
            refuse(p, "busy");
            return;
        }
        state.setBeacon(slot, new PrestigeState.Beacon(p.level().dimension().location(), p.blockPosition(), p.getYRot()));
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("block.beacon.activate"), SoundSource.PLAYERS, 0.7F, 1.5F);
    }

    /** Lleva al sitio guardado. False si no se puede, y dice por qué. */
    public static boolean travel(ServerPlayer p, INenCapability cap, int slot) {
        PrestigeState.Beacon to = cap.prestige().beacon(slot);
        if (!cap.prestige().owns(PrestigeTool.BALIZA) || to == null) return false;
        int rest = cap.getHatsuCooldown(BEACON_REST);
        if (rest > 0) return refuse(p, "resting", (rest + 19) / 20);
        if (isBusy(p)) return refuse(p, "busy");
        ServerLevel level = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, to.dimension()));
        if (level == null) return refuse(p, "gone");
        if (level.dimension() == Porpora.DIM && !IslandShape.isNear(to.pos().getX(), to.pos().getZ())) return refuse(p, "closed"); // al Continente se va por sus faros
        if (level.dimension() == Porpora.DIM) { // tras renacer, sus zonas vuelven a estar cerradas
            IslandZone zone = IslandShape.zoneAt(to.pos().getX(), to.pos().getZ());
            if (!IslandAccess.canEnter(cap) || !IslandAccess.isOpen(cap, zone)) return refuse(p, "closed");
        }
        Vec3 at = free(p, level, to.pos());
        if (at == null) return refuse(p, "covered");
        smoke(p);
        Porpora.rememberReturn(p, level);
        p.stopRiding();
        p.teleportTo(level, at.x, at.y, at.z, Set.<Relative>of(), to.yaw(), 0.0F, true);
        p.resetFallDistance();
        smoke(p);
        cap.setHatsuCooldown(BEACON_REST, NenConfig.COMMON.beaconSeconds.get() * 20);
        NenCapabilityProvider.sync(p);
        return true;
    }

    private static Vec3 free(ServerPlayer p, ServerLevel level, BlockPos pos) {
        for (int up = 0; up <= CLIMB; up++) {
            Vec3 at = Vec3.atBottomCenterOf(pos.above(up));
            if (level.noCollision(p.getDimensions(Pose.STANDING).makeBoundingBox(at)) && level.getFluidState(pos.above(up + 1)).isEmpty()) return at;
        }
        return null;
    }

    private static void smoke(ServerPlayer p) {
        p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY(0.5), p.getZ(), 40, 0.3, 0.7, 0.3, 0.05);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("block.beacon.power_select"), SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    // ── Memoria de combate ─────────────────────────────────────

    /** Guarda la barra de ahora y saca otra. */
    public static void loadout(ServerPlayer p, INenCapability cap, int to) {
        PrestigeState state = cap.prestige();
        if (!state.owns(PrestigeTool.MEMORIA)) return;
        to = Math.floorMod(to, PrestigeState.LOADOUTS);
        if (to == state.loadout() || !cap.getCastingHatsu().isEmpty()) return;
        int rest = cap.getHatsuCooldown(LOADOUT_REST);
        if (rest > 0) {
            refuse(p, "resting", (rest + 19) / 20);
            return;
        }
        List<String> bar = new ArrayList<>();
        // Al renacer se olvidan los Hatsus, pero las barras guardadas siguen: lo que ya no sabe queda vacío.
        for (String id : state.swap(cap.getEquippedHatsus(), to)) bar.add(cap.hasLearnedHatsu(id) ? id : "");
        cap.setEquippedHatsus(bar);
        cap.setHatsuCooldown(LOADOUT_REST, NenConfig.COMMON.loadoutSeconds.get() * 20);
        NenCapabilityProvider.sync(p);
        p.playNotifySound(ModSounds.vanilla("item.armor.equip_chain"), SoundSource.PLAYERS, 0.8F, 1.3F);
        p.displayClientMessage(Component.translatable("prestige.myhunterxh.loadout", to + 1).withColor(Mineral.PURPURITA.color), true);
    }

    // ── Botas ingrávidas y Mano del origen ──────────────────────────────

    private static void jump(ServerPlayer p, PrestigeState state) {
        if (!state.uses(PrestigeTool.BOTAS) || p.onGround()) return;
        p.resetFallDistance();
        p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 8, 0.25, 0.02, 0.25, 0.02);
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("entity.breeze.jump"), SoundSource.PLAYERS, 0.5F, 1.5F);
    }

    /** Devuelve todos los puntos de ficha para repartirlos otra vez. */
    public static void refund(ServerPlayer p, INenCapability cap) {
        if (!cap.prestige().owns(PrestigeTool.MANO)) return;
        if (isBusy(p)) {
            refuse(p, "busy");
            return;
        }
        for (HunterAttribute a : HunterAttribute.values()) cap.setAttributePoints(a, 0);
        NenProgression.recalculate(cap);
        HunterAttributes.apply(p, cap);
        p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
        NenCapabilityProvider.sync(p);
        p.displayClientMessage(Component.translatable("prestige.myhunterxh.refunded", HunterAttributes.pointsFree(cap)).withColor(Mineral.ALBORITA.color), true);
    }
}
