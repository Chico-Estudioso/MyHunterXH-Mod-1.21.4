package com.myhunterxh.party;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.GpsTargetPacket;
import com.myhunterxh.network.PartyPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Los grupos del mundo: formarlos, guardarlos y repartir lo que hace cada cual con quien tenga cerca. */
public final class Parties extends SavedData {

    private static final String FILE = "myhunterxh_grupos";

    private record Invite(UUID from, String name, long until) {}
    /** A quién han invitado. No se guarda: dura dos minutos. */
    private static final Map<UUID, Invite> INVITED = new HashMap<>();

    private final List<Party> all = new ArrayList<>();

    public static Parties of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Parties::new, Parties::load), FILE);
    }

    public static Parties load(CompoundTag tag, HolderLookup.Provider registries) {
        Parties out = new Parties();
        for (Tag t : tag.getList("parties", Tag.TAG_COMPOUND)) {
            Party party = Party.load((CompoundTag) t);
            if (party.size() > 1) out.all.add(party);
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Party party : all) list.add(party.save());
        tag.put("parties", list);
        return tag;
    }

    public static Component tr(String key, Object... args) { return Component.translatable("party.myhunterxh." + key, args); }

    // ── Preguntar ─────────────────────────────────────────────────────────────

    public @Nullable Party groupOf(UUID id) {
        for (Party party : all) if (party.has(id)) return party;
        return null;
    }

    /** ¿Van en el mismo grupo? */
    public static boolean together(ServerPlayer a, ServerPlayer b) {
        Party party = a == b ? null : of(a.server).groupOf(a.getUUID());
        return party != null && party.has(b.getUUID());
    }

    /** ¿Se pueden hacer daño? En un duelo, solo entre los dos; si no, cualquiera que no vaya en el mismo grupo. */
    public static boolean canFight(ServerPlayer a, ServerPlayer b) {
        Boolean duel = Duels.allows(a, b);
        return duel != null ? duel : !together(a, b);
    }

    /** Los del grupo que están ahora mismo de su lado: con quien se está en duelo, no. */
    public static List<ServerPlayer> friendsOf(ServerPlayer p) {
        List<ServerPlayer> out = new ArrayList<>(online(p));
        out.removeIf(o -> Duels.between(p, o));
        return out;
    }

    /** Los demás del grupo que están conectados. */
    static List<ServerPlayer> online(ServerPlayer p) {
        Party party = of(p.server).groupOf(p.getUUID());
        if (party == null) return List.of();
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : party.ids()) {
            ServerPlayer o = p.server.getPlayerList().getPlayer(id);
            if (o != null && o != p) out.add(o);
        }
        return out;
    }

    /** Los demás del grupo que están vivos y a menos de {@code reach} bloques. */
    public static List<ServerPlayer> near(ServerPlayer p, double reach) {
        List<ServerPlayer> out = new ArrayList<>(online(p));
        out.removeIf(o -> o.level() != p.level() || !o.isAlive() || o.isSpectator() || o.distanceToSqr(p) > reach * reach);
        return out;
    }

    private static List<ServerPlayer> near(ServerPlayer p) { return near(p, NenConfig.COMMON.partyReach.get()); }

    // ── Formar y deshacer ─────────────────────────────────────────────────────

    /** Lo que hace cada botón del Teléfono y cada orden. */
    public static void handle(ServerPlayer p, String action) {
        int cut = action.indexOf(':');
        String what = cut < 0 ? action : action.substring(0, cut), who = cut < 0 ? "" : action.substring(cut + 1);
        Parties parties = of(p.server);
        Component said = switch (what) {
            case "invite" -> {
                ServerPlayer to = p.server.getPlayerList().getPlayerByName(who);
                yield to == null ? tr("offline", who) : parties.invite(p, to);
            }
            case "accept" -> parties.accept(p);
            case "leave" -> parties.leave(p);
            case "kick" -> parties.kick(p, who);
            case "job" -> shareJob(p);
            case "gps" -> guide(p, who);
            default -> null;
        };
        if (said != null) p.sendSystemMessage(said);
        sync(p);
    }

    /** Devuelve lo que se le dice a quien invita. */
    public Component invite(ServerPlayer from, ServerPlayer to) {
        if (from == to) return tr("self");
        Party mine = groupOf(from.getUUID());
        if (mine != null && mine.has(to.getUUID())) return tr("already", to.getName());
        if (groupOf(to.getUUID()) != null) return tr("taken", to.getName());
        if (mine != null && mine.size() >= NenConfig.COMMON.partySize.get()) return tr("full", NenConfig.COMMON.partySize.get());
        INVITED.put(to.getUUID(), new Invite(from.getUUID(), from.getGameProfile().getName(), now(to) + NenConfig.COMMON.partyInviteSeconds.get() * 20L));
        Component button = tr("accept").copy().withStyle(s -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/grupo aceptar"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, tr("accept.hint"))));
        to.sendSystemMessage(tr("asks", from.getName()).copy().append(" ").append(button));
        to.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
        sync(to);
        return tr("sent", to.getName());
    }

    public Component accept(ServerPlayer p) {
        Invite invite = invited(p);
        INVITED.remove(p.getUUID());
        if (invite == null) return tr("no_invite");
        if (groupOf(p.getUUID()) != null) return tr("have_one");
        ServerPlayer from = p.server.getPlayerList().getPlayer(invite.from);
        Party party = groupOf(invite.from);
        if (party == null) {
            if (from == null) return tr("offline", invite.name);
            party = new Party();
            party.add(from.getUUID(), from.getGameProfile().getName());
            all.add(party);
        } else if (party.size() >= NenConfig.COMMON.partySize.get()) return tr("full", NenConfig.COMMON.partySize.get());
        party.add(p.getUUID(), p.getGameProfile().getName());
        setDirty();
        for (ServerPlayer o : online(p)) {
            o.sendSystemMessage(tr("joined", p.getName()));
            o.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4F, 1.5F);
            sync(o);
        }
        return tr("you_joined");
    }

    public Component leave(ServerPlayer p) {
        Party party = groupOf(p.getUUID());
        if (party == null) return tr("none");
        drop(p.server, party, p.getUUID(), "left");
        return tr("you_left");
    }

    Component kick(ServerPlayer p, String name) {
        Party party = groupOf(p.getUUID());
        UUID who = party == null ? null : party.byName(name);
        if (who == null || who.equals(p.getUUID())) return tr("none");
        if (!party.leads(p.getUUID())) return tr("not_leader");
        ServerPlayer out = p.server.getPlayerList().getPlayer(who);
        drop(p.server, party, who, "kicked");
        if (out != null) out.sendSystemMessage(tr("you_kicked"));
        return null;
    }

    /** Se va alguien. Un grupo de una persona no es un grupo. */
    private void drop(MinecraftServer server, Party party, UUID who, String why) {
        List<UUID> before = party.ids();
        String name = party.name(who);
        party.remove(who);
        boolean over = party.size() < 2;
        if (over) all.remove(party);
        setDirty();
        for (UUID id : before) {
            ServerPlayer o = server.getPlayerList().getPlayer(id);
            if (o == null) continue;
            if (!id.equals(who)) o.sendSystemMessage(tr(over ? "over" : why, name));
            sync(o);
        }
    }

    private static @Nullable Invite invited(ServerPlayer p) {
        Invite invite = INVITED.get(p.getUUID());
        if (invite != null && invite.until < now(p)) INVITED.remove(p.getUUID());
        return INVITED.get(p.getUUID());
    }

    private static long now(ServerPlayer p) { return p.server.getTickCount(); }

    static void clear() { INVITED.clear(); }

    // ── Lo que se reparte ─────────────────────────────────────────────────────

    /** {@code killer} ha vencido a alguien que daba {@code xp}: a los que estén cerca les toca una parte. */
    public static void share(ServerPlayer killer, int xp) {
        int part = (int) Math.round(xp * NenConfig.COMMON.partyXpShare.get());
        if (part <= 0) return;
        for (ServerPlayer o : near(killer)) {
            INenCapability cap = NenCapabilityProvider.get(o);
            if (!cap.isNenUnlocked()) continue;
            cap.addHunterXP(part);
            NenProgression.recalculate(cap);
            NenCapabilityProvider.sync(o);
        }
    }

    /** Lo que cae cerca cuenta para el encargo de todos los que lleven el mismo. */
    public static void countKill(ServerPlayer killer, String entity) {
        Missions.onKill(killer, entity);
        for (ServerPlayer o : near(killer)) Missions.onKill(o, entity);
    }

    /** Los demás que podrían recibir ahora su encargo. */
    static List<ServerPlayer> takers(ServerPlayer p) {
        String type = NenCapabilityProvider.get(p).getMissionType();
        if (!Missions.isShareable(type)) return List.of();
        List<ServerPlayer> out = new ArrayList<>(near(p));
        out.removeIf(o -> !Missions.canTake(NenCapabilityProvider.get(o), type));
        return out;
    }

    private static Component shareJob(ServerPlayer p) {
        List<ServerPlayer> takers = takers(p);
        if (takers.isEmpty()) return tr("job.nobody");
        INenCapability mine = NenCapabilityProvider.get(p);
        // Entre más, cae antes: pide más, y así compartir no es cobrar varias veces por lo mismo.
        int required = (int) Math.ceil(mine.getMissionRequired() * (1 + takers.size() * NenConfig.COMMON.partyJobMore.get()));
        mine.setMissionRequired(required);
        NenCapabilityProvider.sync(p);
        for (ServerPlayer o : takers) {
            INenCapability cap = NenCapabilityProvider.get(o);
            cap.setMissionType(mine.getMissionType());
            cap.setMissionTarget(mine.getMissionTarget());
            cap.setMissionRequired(required);
            cap.setMissionProgress(mine.getMissionProgress());
            cap.setMissionGivesFragment(mine.isMissionGivesFragment() && Missions.givesFragment(cap, mine.getMissionType()));
            NenCapabilityProvider.sync(o);
            o.sendSystemMessage(tr("job.got", p.getName(), Missions.describeActive(cap)));
        }
        return tr("job.shared", takers.size(), required);
    }

    /** La brújula del Teléfono, hacia alguien del grupo. */
    private static @Nullable Component guide(ServerPlayer p, String name) {
        for (ServerPlayer o : online(p)) {
            if (!o.getGameProfile().getName().equalsIgnoreCase(name)) continue;
            if (o.level() != p.level()) return tr("elsewhere", o.getName());
            PacketDistributor.sendToPlayer(p, new GpsTargetPacket(o.blockPosition(), false, o.getGameProfile().getName()));
            return null;
        }
        return tr("offline", name);
    }

    // ── Que se vea ────────────────────────────────────────────────────────────

    /** Le manda cómo está su grupo, y si alguien le ha invitado. */
    static void sync(ServerPlayer p) {
        if (p.connection == null || p.hasDisconnected()) return;
        PacketDistributor.sendToPlayer(p, view(p));
    }

    static PartyPacket view(ServerPlayer p) {
        Invite invite = invited(p);
        Party party = of(p.server).groupOf(p.getUUID());
        List<PartyPacket.Member> out = new ArrayList<>();
        if (party != null) for (UUID id : party.ids()) {
            ServerPlayer o = p.server.getPlayerList().getPlayer(id);
            boolean leads = party.leads(id);
            if (o == null) {
                out.add(new PartyPacket.Member(party.name(id), false, leads, 0, 1, 0, 1, 0xFF808080, -1, ""));
                continue;
            }
            INenCapability cap = NenCapabilityProvider.get(o);
            boolean here = o.level() == p.level();
            out.add(new PartyPacket.Member(party.name(id), true, leads, o.getHealth(), o.getMaxHealth(), cap.getCurrentAura(), cap.getMaxAura(),
                    0xFF000000 | cap.auraColor(), here ? Math.round(o.distanceTo(p)) : -1, o.level().dimension().location().getPath()));
        }
        return new PartyPacket(invite == null ? "" : invite.name, !takers(p).isEmpty(), out);
    }
}
