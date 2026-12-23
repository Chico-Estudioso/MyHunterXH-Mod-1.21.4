package com.myhunterxh.phone;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lógica de servidor del Teléfono de Cazador: GPS (localización con cooldown + brújula) y
 * convocatoria de duelos de contacto. Las llamadas a Gon van por {@link GonStory}.
 */
public final class PhoneLogic {

    private PhoneLogic() {}

    private static final TagKey<Structure> POST_TAG = TagKey.create(Registries.STRUCTURE, MyHunterXH.id("hunter_post"));
    private static final TagKey<Structure> MAFIA_TAG = TagKey.create(Registries.STRUCTURE, MyHunterXH.id("mafia"));
    private static final TagKey<Structure> SPECIAL_TAG = TagKey.create(Registries.STRUCTURE, MyHunterXH.id("special"));

    /** Cooldowns del GPS por jugador y función (millis de epoch). Transitorio (se reinicia al reiniciar). */
    private static final Map<UUID, Map<String, Long>> GPS_COOLDOWNS = new HashMap<>();
    /** Mentor invocado activo por jugador (UUID jugador -> UUID entidad mentor): uno a la vez. */
    private static final Map<UUID, UUID> ACTIVE_SUMMON = new HashMap<>();

    public static void handle(ServerPlayer sp, String action) {
        if (action == null) return;
        if (action.startsWith("call:")) {
            String who = action.substring(5);
            if ("gon".equals(who)) GonStory.call(sp);
            else if ("netero".equals(who)) NeteroStory.call(sp);
            else if ("corredor".equals(who)) UnderworldStory.call(sp);
            else if ("sorede".equals(who)) UnderworldStory.callSorede(sp);
        } else if (action.startsWith("duel:")) {
            summonDuel(sp, action.substring(5));
        } else if (action.startsWith("gps:")) {
            locate(sp, action.substring(4));
        } else if (action.startsWith("mentor_call:")) {
            summonMentor(sp, action.substring(12));
        } else if (action.startsWith("mentor_intro:")) {
            MentorIntro.introduce(sp, action.substring(13));
        }
    }

    // ── Mentores (invocación temporal desde el Teléfono) ─────────────────────────────

    private static void summonMentor(ServerPlayer sp, String mentorId) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        MentorRoster.Entry e = MentorRoster.byId(mentorId);
        if (e == null || !cap.getMentorContacts().contains(mentorId)) {
            sp.sendSystemMessage(Component.literal("§cEse contacto de mentor no está disponible."));
            return;
        }
        ServerLevel level = sp.serverLevel();
        // Solo un mentor invocado a la vez: si ya hay uno vivo, no se permite otra llamada (ni repetir).
        UUID prev = ACTIVE_SUMMON.get(sp.getUUID());
        if (prev != null) {
            net.minecraft.world.entity.Entity existing = level.getEntity(prev);
            if (existing != null && existing.isAlive()) {
                sp.sendSystemMessage(Component.literal(
                        "§cYa tienes un mentor invocado. Espera a que se marche para llamar a otro."));
                return;
            }
        }
        BlockPos pos = sp.blockPosition().relative(sp.getDirection(), 3);
        Mob mentor = e.entity().get().spawn(level, pos, EntitySpawnReason.EVENT);
        if (mentor == null) return;
        mentor.setPersistenceRequired();
        long deadline = level.getGameTime() + NenConfig.COMMON.phoneDuelDespawnSeconds.get() * 20L;
        mentor.getPersistentData().putBoolean("PhoneSummon", true);
        ACTIVE_SUMMON.put(sp.getUUID(), mentor.getUUID());
        PhoneDuels.track(mentor.getUUID(), level.dimension().location().toString(), deadline);
        // Sonido de "llamada" al invocar.
        level.playSound(null, sp.blockPosition(),
                com.myhunterxh.common.registry.ModSounds.vanilla("block.bell.use"),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.4F);
        sp.sendSystemMessage(Component.literal("§b[Teléfono] §f" + e.display()
                + " ha venido a entrenarte. Interactúa con él (clic derecho) para comprar Hatsus. Se irá pronto."));
    }

    // ── GPS ──────────────────────────────────────────────────────────────────────

    private static int cooldownSeconds(String key) {
        return switch (key) {
            case "village" -> NenConfig.COMMON.gpsVillageCooldownSeconds.get();
            case "home" -> NenConfig.COMMON.gpsHomeCooldownSeconds.get();
            case "post" -> NenConfig.COMMON.gpsPostCooldownSeconds.get();
            case "mafia" -> NenConfig.COMMON.gpsMafiaCooldownSeconds.get();
            case "special" -> NenConfig.COMMON.gpsSpecialCooldownSeconds.get();
            default -> 60;
        };
    }

    private static String label(String key) {
        return switch (key) {
            case "village" -> "Aldea";
            case "home" -> "Casa";
            case "post" -> "Puesto de Cazadores";
            case "mafia" -> "Guarida de la Mafia";
            case "special" -> "Estructura especial";
            default -> "Objetivo";
        };
    }

    private static void locate(ServerPlayer sp, String key) {
        long now = System.currentTimeMillis();
        Map<String, Long> map = GPS_COOLDOWNS.computeIfAbsent(sp.getUUID(), k -> new HashMap<>());
        long until = map.getOrDefault(key, 0L);
        if (now < until) {
            long secs = (until - now) / 1000L + 1;
            sp.sendSystemMessage(Component.literal("§7GPS en recarga: " + secs + "s"));
            return;
        }

        ServerLevel level = sp.serverLevel();
        BlockPos from = sp.blockPosition();
        int radius = NenConfig.COMMON.gpsSearchRadiusChunks.get();
        BlockPos target;
        if ("home".equals(key)) {
            // Cama del jugador si la tiene; si no, el spawn del mundo.
            BlockPos bed = sp.getRespawnPosition();
            target = bed != null ? bed : level.getSharedSpawnPos();
        } else {
            TagKey<Structure> tag = switch (key) {
                case "village" -> StructureTags.VILLAGE;
                case "post" -> POST_TAG;
                case "mafia" -> MAFIA_TAG;
                default -> SPECIAL_TAG;
            };
            target = level.findNearestMapStructure(tag, from, radius, false);
        }

        if (target == null) {
            sp.sendSystemMessage(Component.literal("§7No se encontró " + label(key) + " cerca."));
            return;
        }
        map.put(key, now + cooldownSeconds(key) * 1000L);
        PacketDistributor.sendToPlayer(sp, new GpsTargetPacket(target, false, label(key)));
        sp.sendSystemMessage(Component.literal("§b[GPS] §fRumbo a " + label(key)
                + " (" + target.getX() + ", " + target.getZ() + "). Sigue la brújula."));
    }

    // ── Duelos de contacto ─────────────────────────────────────────────────────────

    private static void summonDuel(ServerPlayer sp, String contactId) {
        PhoneContacts.Contact c = PhoneContacts.Contact.byId(contactId);
        if (c == null || !c.duel) return;
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (!PhoneContacts.unlocked(cap, c)) {
            sp.sendSystemMessage(Component.literal("§cAún no tienes ese contacto."));
            return;
        }
        ServerLevel level = sp.serverLevel();
        BlockPos pos = sp.blockPosition().relative(sp.getDirection(), 4);

        Mob duelist = switch (c) {
            case HISOKA -> ModEntities.HISOKA.get().spawn(level, pos, EntitySpawnReason.EVENT);
            case KURAPIKA -> ModEntities.KURAPIKA.get().spawn(level, pos, EntitySpawnReason.EVENT);
            default -> null;
        };
        if (duelist == null) return;

        // Escalado al nivel del jugador (± margen).
        int lvl = cap.getHunterLevel();
        applyAttr(duelist, Attributes.MAX_HEALTH, 40.0 + lvl * 3.0);
        duelist.setHealth(duelist.getMaxHealth());
        applyAttr(duelist, Attributes.ATTACK_DAMAGE, 5.0 + lvl * 0.4);
        duelist.setPersistenceRequired();
        duelist.setTarget(sp);

        // Marca de duelo de teléfono: desaparece al morir o pasado el tiempo.
        long deadline = level.getGameTime() + NenConfig.COMMON.phoneDuelDespawnSeconds.get() * 20L;
        duelist.getPersistentData().putBoolean("PhoneDuel", true);
        PhoneDuels.track(duelist.getUUID(), level.dimension().location().toString(), deadline);

        sp.sendSystemMessage(Component.literal("§d[" + c.displayName + "] §f¡Veamos de qué eres capaz!"));
    }

    private static void applyAttr(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
        var inst = mob.getAttribute(attr);
        if (inst != null) inst.setBaseValue(value);
    }
}
