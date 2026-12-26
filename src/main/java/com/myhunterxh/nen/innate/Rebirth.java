package com.myhunterxh.nen.innate;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.TwoStep;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.expedition.ExpeditionState;
import com.myhunterxh.fusion.FusionState;
import com.myhunterxh.expedition.Vow;
import com.myhunterxh.story.underworld.UnderworldChapter;
import com.myhunterxh.story.underworld.UnderworldStory;
import com.myhunterxh.nen.StarState;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.AuraEye;
import com.myhunterxh.nen.system.ClanAttributes;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.OutlawBounty;
import com.myhunterxh.nen.system.RelicAttributes;
import com.myhunterxh.nen.system.RoleAttributes;
import com.myhunterxh.nen.system.TalismanAttributes;
import com.myhunterxh.nen.technique.Stances;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * El renacer: qué se pierde y qué se queda (la tabla de {@code docs/GUION-HISTORIA.md}). Se parte de alguien recién
 * despertado y se le pone encima <b>solo</b> lo de {@link #KEPT}: un campo nuevo del jugador se pierde salvo que se
 * apunte aquí. Antes de tocar nada se guarda una copia en la carpeta del mundo.
 */
public final class Rebirth {

    /** Lo que se queda, por el nombre con el que se guarda. */
    private static final Set<String> KEPT = Set.of(
            // Quién es
            "nenType", "elementAffinity", "nenUnlocked", "examCompleted", "examPhase",
            "hunterClan", "personalityLeaning", "characterCreated", "hunterRole", "rolePrestige",
            // Lo que ha visto y conseguido
            "bestiaryDiscovered", "completedAchievements", "renRecordTicks", "sparWins", "meditationXpTotal",
            "arenaFloor", "missionsCompleted", "ownedCards", "phoneContacts", "islandTraining", "hunt", "prestige", "expedition", "nameless", "robe", "fusion", "coliseum", "speech",
            // Cómo le gusta jugar
            "quickOff");

    private static final String FOLDER = "myhunterxh_renacer";
    /** En la copia: si llevaba el Ojo de Aura, que es un objeto y no está en sus datos. */
    private static final String EYE = "copiaOjoDeAura";

    private Rebirth() {}

    public static Set<String> kept() { return KEPT; }

    /** Los datos de {@code before} después de renacer. {@code survivor} es el Hatsu propio que se queda, o "". */
    public static CompoundTag reborn(CompoundTag before, String survivor, double jennyKept, HolderLookup.Provider registries) {
        CompoundTag after = new NenCapability().serializeNBT(registries);
        for (String key : KEPT) {
            Tag value = before.get(key);
            if (value != null) after.put(key, value.copy());
        }
        after.putInt("jenny", (int) (before.getInt("jenny") * jennyKept));

        InnateState state = new InnateState();
        state.load(before.getCompound("innate"));
        state.setBuild(null);
        state.setDevoured("", 0);
        state.setStolen("");
        state.setBurn(0, 0, 0);
        state.setRebirths(state.rebirths() + 1);
        state.setFormerLevel(Math.max(state.formerLevel(), before.getInt("hunterLevel")));
        state.setDormantHatsu("");
        state.forget(InnateState.SEEN_RETURN);

        // La armonía con cada bestia se queda; con cuál se funde se vuelve a elegir.
        FusionState bond = new FusionState();
        bond.load(before.getCompound("fusion"));
        bond.setPair(null);
        bond.setWait(0);
        after.put("fusion", bond.save());

        StarState stars = new StarState();
        stars.load(before.getCompound("stars"));
        after.put("stars", stars.nextLife());

        // La historia vuelve a empezar por las mafias. Desde el segundo renacer, con otro objetivo; y esa vez, con un voto.
        ExpeditionState trip = new ExpeditionState();
        trip.load(before.getCompound("expedition"));
        trip.beginLap(state.rebirths());
        if (state.rebirths() == Districts.ACT_THREE && !trip.hasLungs() && trip.vow() == Vow.NONE && NenConfig.COMMON.vow.get()) trip.setVow(Vow.SWORN);

        CompoundTag own = before.getCompound("customHatsus");
        if (own.contains(survivor)) {
            // Pasa al primer hueco: es el único que habrá cuando se vuelva a abrir el Creador.
            String slot = HatsuLookup.slotId(0);
            CompoundTag one = new CompoundTag();
            one.put(slot, own.get(survivor).copy());
            after.put("customHatsus", one);
            ListTag learned = new ListTag();
            learned.add(StringTag.valueOf(slot));
            after.put("learnedHatsu", learned);
            ListTag equipped = learned.copy();
            after.put("equippedHatsus", equipped);
            if (!trip.vow().isSworn()) state.setDormantHatsu(slot); // con el voto es lo único que tiene: sigue despierto
        }
        after.put("innate", state.save());

        after.put("expedition", trip.save());
        after.putInt("storyStage", UnderworldStory.START_STAGE);
        after.putString("storyChapter", UnderworldChapter.ENCARGO.id());
        return after;
    }

    /** El Hatsu propio que sobrevive: el último usado en el combate o, si no usó ninguno, el que más ha usado. */
    public static String survivor(INenCapability cap, String lastUsed) {
        if (cap.getCustomHatsus().containsKey(lastUsed)) return lastUsed;
        return cap.getCustomHatsus().keySet().stream()
                .max(Comparator.<String>comparingInt(id -> cap.getAbilityUsage(id)).thenComparing(Comparator.reverseOrder())).orElse("");
    }

    /** Hace renacer al jugador. Los objetos no se tocan, salvo el Ojo de Aura: ese vuelve con su dueño. */
    public static void run(ServerPlayer p, String lastUsedHatsu) {
        INenCapability cap = NenCapabilityProvider.get(p);
        com.myhunterxh.fusion.Fusions.separate(p);
        Stances.off(p, cap);
        TwoStep.disarm(p, cap);
        cap.setCastingHatsu("");
        cap.setLastHatsu("");
        CompoundTag before = ((NenCapability) cap).serializeNBT(p.registryAccess());
        CompoundTag copy = before.copy();
        copy.putBoolean(EYE, AuraEye.carries(p));
        backup(p, copy);
        AuraEye.take(p);
        ((NenCapability) cap).deserializeNBT(p.registryAccess(), reborn(before, survivor(cap, lastUsedHatsu),
                NenConfig.COMMON.rebirthJenny.get(), p.registryAccess()));
        refresh(p, cap);
    }

    /** Vuelve a calcular todo lo que depende de los datos del jugador. */
    private static void refresh(ServerPlayer p, INenCapability cap) {
        cap.setHunterXP(cap.getHunterXP());
        cap.setAttributePointsEarned(HunterAttributes.pointsEarnedNow(cap));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        RoleAttributes.apply(p, cap);
        ClanAttributes.apply(p, cap.getHunterClan());
        OutlawBounty.apply(p, cap);
        TalismanAttributes.apply(p, cap);
        RelicAttributes.apply(p, cap);
        NenAttributes.update(p, cap);
        HunterAttributes.apply(p, cap);
        p.setHealth(p.getMaxHealth());
        NenCapabilityProvider.sync(p);
        com.myhunterxh.network.HuntSyncPacket.send(p);
        com.myhunterxh.network.PrestigeSyncPacket.send(p);
        com.myhunterxh.network.ExpeditionSyncPacket.send(p);
        com.myhunterxh.nameless.NamelessTrip.sync(p, "");
        com.myhunterxh.fusion.Fusions.sync(p);
    }

    // ── Copia de seguridad ────────────────────────────────────────────────────

    private static Path folder(ServerPlayer p) {
        return p.server.getWorldPath(LevelResource.ROOT).resolve(FOLDER);
    }

    private static void backup(ServerPlayer p, CompoundTag data) {
        try {
            Files.createDirectories(folder(p));
            NbtIo.writeCompressed(data, folder(p).resolve(p.getUUID() + "-" + System.currentTimeMillis() + ".nbt"));
        } catch (IOException e) {
            MyHunterXH.LOGGER.error("No se pudo guardar la copia del renacer de {}", p.getUUID(), e);
        }
    }

    /** Devuelve al jugador a como estaba antes de su último renacer. False si no hay copia o no se puede leer. */
    public static boolean restore(ServerPlayer p) {
        if (!Files.isDirectory(folder(p))) return false;
        Optional<Path> last;
        try (Stream<Path> files = Files.list(folder(p))) {
            last = files.filter(f -> f.getFileName().toString().startsWith(p.getUUID() + "-")).max(Comparator.naturalOrder());
        } catch (IOException e) {
            MyHunterXH.LOGGER.error("No se pudo buscar la copia del renacer de {}", p.getUUID(), e);
            return false;
        }
        if (last.isEmpty()) return false;
        try {
            CompoundTag data = NbtIo.readCompressed(last.get(), NbtAccounter.unlimitedHeap());
            INenCapability cap = NenCapabilityProvider.get(p);
            Stances.off(p, cap);
            ((NenCapability) cap).deserializeNBT(p.registryAccess(), data);
            if (data.getBoolean(EYE)) AuraEye.give(p);
            refresh(p, cap);
            return true;
        } catch (IOException e) {
            MyHunterXH.LOGGER.error("No se pudo leer la copia del renacer {}", last.get(), e);
            return false;
        }
    }
}
