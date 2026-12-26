package com.myhunterxh.phone;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.coliseum.ColiseumTravel;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.system.HeavensArena;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.party.Parties;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Lo que hace el servidor con cada botón del Teléfono: llamadas, visitas ({@link Visits}), GPS y el Coliseo ({@link ColiseumTravel}). */
public final class PhoneLogic {

    private PhoneLogic() {}

    private static final Map<String, TagKey<Structure>> PLACES = Map.of(
            "village", StructureTags.VILLAGE,
            "post", TagKey.create(Registries.STRUCTURE, MyHunterXH.id("hunter_post")),
            "mafia", TagKey.create(Registries.STRUCTURE, MyHunterXH.id("mafia")),
            "special", TagKey.create(Registries.STRUCTURE, MyHunterXH.id("special")),
            "grounds", TagKey.create(Registries.STRUCTURE, MyHunterXH.id("grounds")));

    /** Cuándo puede volver a buscar cada uno. */
    private static final Map<UUID, Long> NEXT_SEARCH = new HashMap<>();

    public static void handle(ServerPlayer sp, String action) {
        String[] parts = action.split(":", 2);
        if (parts.length < 2) return;
        switch (parts[0]) {
            case "call" -> {
                switch (parts[1]) {
                    case "gon" -> GonStory.call(sp);
                    case "netero" -> NeteroStory.call(sp);
                    case "corredor" -> UnderworldStory.call(sp);
                    case "sorede" -> UnderworldStory.callSorede(sp);
                    default -> { }
                }
            }
            case "visit" -> {
                Teacher t = Teacher.byId(parts[1]);
                if (t != null) Visits.call(sp, t);
            }
            case "gps" -> locate(sp, parts[1]);
            case "party" -> Parties.handle(sp, parts[1]);
            case "coliseum" -> {
                if (parts[1].equals("fight")) HeavensArena.requestBout(sp);
                else ColiseumTravel.handle(sp, parts[1]);
            }
            default -> { }
        }
    }

    private static Component gps(String key, Object... args) { return Component.translatable("phone.myhunterxh.gps." + key, args); }

    private static void locate(ServerPlayer sp, String key) {
        if (key.equals("happening")) { // ya se sabe dónde está
            Happenings.guide(sp);
            return;
        }
        ServerLevel level = sp.serverLevel();
        String name = "screen.myhunterxh.phone.gps." + key;
        BlockPos target;
        if (key.equals("home")) {
            // La cama no espera ni cuesta nada: no hay que buscarla.
            BlockPos bed = sp.getRespawnPosition();
            if (level.dimension() != (bed == null ? net.minecraft.world.level.Level.OVERWORLD : sp.getRespawnDimension())) {
                sp.sendSystemMessage(gps("no_signal"));
                return;
            }
            target = bed != null ? bed : level.getSharedSpawnPos();
        } else {
            TagKey<Structure> tag = PLACES.get(key);
            if (tag == null) return;
            if (!Visits.hasSignal(level)) {
                sp.sendSystemMessage(gps("no_signal"));
                return;
            }
            long now = System.currentTimeMillis(), wait = NEXT_SEARCH.getOrDefault(sp.getUUID(), 0L) - now;
            if (wait > 0) {
                sp.sendSystemMessage(gps("wait", wait / 1000 + 1));
                return;
            }
            NEXT_SEARCH.put(sp.getUUID(), now + NenConfig.COMMON.gpsWaitSeconds.get() * 1000L);
            target = level.findNearestMapStructure(tag, sp.blockPosition(), NenConfig.COMMON.gpsSearchRadiusChunks.get(), false);
            if (target == null) {
                sp.sendSystemMessage(gps("none", Component.translatable(name)));
                return;
            }
        }
        PacketDistributor.sendToPlayer(sp, new GpsTargetPacket(target, false, name));
        sp.sendSystemMessage(gps("found", Component.translatable(name), target.getX(), target.getZ()));
    }
}
