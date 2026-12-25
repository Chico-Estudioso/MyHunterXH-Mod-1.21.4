package com.myhunterxh.company;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.ClanViewPacket;
import com.myhunterxh.story.Tutorial;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Los clanes del mundo: fundarlos, guardarlos y hacerles pasar el tiempo. El de cada cual solo avanza con esa persona conectada. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Clans extends SavedData {

    private static final String FILE = "myhunterxh_clanes";
    public static final int NAME_MAX = 24;
    /** Quién tiene la pantalla abierta: se le manda el clan cada poco. */
    private static final Set<UUID> WATCHING = new HashSet<>();

    private final Map<UUID, Clan> all = new HashMap<>();

    public static Clans of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Clans::new, Clans::load), FILE);
    }

    private static Clans load(CompoundTag tag, HolderLookup.Provider registries) {
        Clans c = new Clans();
        for (Tag t : tag.getList("clans", Tag.TAG_COMPOUND)) {
            Clan clan = Clan.load((CompoundTag) t);
            c.all.put(clan.owner, clan);
        }
        return c;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        all.values().forEach(c -> list.add(c.save()));
        tag.put("clans", list);
        return tag;
    }

    /** El que ha fundado, o null. */
    public Clan owned(ServerPlayer p) { return all.get(p.getUUID()); }

    Collection<Clan> everyone() { return all.values(); }

    /** El que tiene ahí su estandarte, o null. */
    public Clan at(BlockPos banner) {
        for (Clan c : all.values()) if (banner.equals(c.banner)) return c;
        return null;
    }

    // ── Fundar ────────────────────────────────────────────────────────────────

    /** Por qué no puede plantar ahí el estandarte de su clan, o null. */
    Component refusal(ServerPlayer p, BlockPos at) {
        Clan mine = owned(p);
        INenCapability cap = NenCapabilityProvider.get(p);
        if (mine != null && mine.banner != null) return Clan.tr("found.already", mine.name);
        if (p.level().dimension() != Level.OVERWORLD) return Clan.tr("found.where");
        for (Clan c : all.values()) if (c.banner != null && c.banner.distSqr(at) < 4.0 * Clan.RADIUS * Clan.RADIUS) return Clan.tr("found.near", c.name);
        if (mine != null) return null;
        if (cap.innate().rebirths() < NenConfig.COMMON.clanRebirths.get()) return Clan.tr("found.rebirths", NenConfig.COMMON.clanRebirths.get());
        return cap.getJenny() < NenConfig.COMMON.clanCost.get() ? Clan.tr("found.cost", NenConfig.COMMON.clanCost.get()) : null;
    }

    Component found(ServerPlayer p, BlockPos at, String name) {
        Component no = refusal(p, at);
        if (no != null) return no;
        if (!p.level().getBlockState(at).is(ModBlocks.CLAN_BANNER.get())) return Clan.tr("found.where");
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.addJenny(-NenConfig.COMMON.clanCost.get());
        NenCapabilityProvider.sync(p);
        create(p, at, name);
        return null;
    }

    /** El clan recién fundado, con las dos personas que ya venían detrás: una construye y otra cultiva. */
    Clan create(ServerPlayer p, BlockPos at, String name) {
        Clan clan = new Clan(p.getUUID(), clean(name, p));
        clan.banner = at.immutable();
        clan.rebirths = NenCapabilityProvider.get(p).innate().rebirths();
        settlers(clan, p.getRandom());
        clan.report(1, "founded", clan.name);
        all.put(clan.owner, clan);
        setDirty();
        return clan;
    }

    static void settlers(Clan clan, RandomSource random) {
        for (Job job : new Job[] {Job.CONSTRUCTOR, Job.NINGUNO}) {
            Member m = Member.fresh(Names.free(clan, random), 3, random);
            m.job = job;
            clan.members.add(m);
        }
        clan.settle();
        Recruiting.fill(clan, random);
        Dispatch.refresh(clan, random);
    }

    static String clean(String name, ServerPlayer p) {
        String s = net.minecraft.util.StringUtil.filterText(name).strip();
        if (s.length() > NAME_MAX) s = s.substring(0, NAME_MAX);
        return s.isEmpty() ? p.getGameProfile().getName() : s;
    }

    /** Solo para las pruebas: como si no lo hubiera fundado nunca. */
    void forget(ServerPlayer p) {
        Clan clan = all.remove(p.getUUID());
        if (clan != null) Townsfolk.clear(clan);
        setDirty();
    }

    // ── Pantalla ──────────────────────────────────────────────────────────────

    /** Al usar el estandarte. */
    public static void use(ServerPlayer p, BlockPos at) {
        Clans clans = of(p.server);
        Clan here = clans.at(at), mine = clans.owned(p);
        if (here != null && here != mine) {
            p.displayClientMessage(Clan.tr("theirs", here.name, here.members.size(), here.level()), true);
        } else if (here != null) {
            open(p, "");
        } else if (mine != null && mine.banner == null) {
            Component no = clans.refusal(p, at);
            if (no != null) {
                p.displayClientMessage(no, true);
                return;
            }
            mine.banner = at.immutable();
            mine.report(1, "moved", mine.name);
            clans.setDirty();
            open(p, "");
        } else {
            Component no = clans.refusal(p, at);
            ClanViewPacket.found(p, at, no == null ? CommonComponents.EMPTY : no);
        }
    }

    /** Le abre su clan. {@code focus}: a quién o qué enseñar primero. */
    public static void open(ServerPlayer p, String focus) {
        Clan clan = of(p.server).owned(p);
        if (clan == null) return;
        WATCHING.add(p.getUUID());
        ClanViewPacket.open(p, clan, focus);
    }

    static void close(ServerPlayer p) { WATCHING.remove(p.getUUID()); }

    // ── El tiempo ─────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onServerTick(final ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        Clans clans = of(server);
        for (Clan clan : List.copyOf(clans.all.values())) {
            ServerPlayer owner = server.getPlayerList().getPlayer(clan.owner);
            if (owner == null) {
                Townsfolk.clear(clan);
                continue;
            }
            clans.second(server.overworld(), owner, clan);
        }
    }

    private void second(ServerLevel world, ServerPlayer owner, Clan clan) {
        INenCapability cap = NenCapabilityProvider.get(owner);
        clan.rebirths = Math.max(clan.rebirths, cap.innate().rebirths());
        cap.expedition().litBeacons().forEach(site -> clan.routes.add(site.realm.id));
        clan.second(world.random);
        if (clan.banner != null) {
            Works.second(world, clan);
            Townsfolk.second(world, clan);
        }
        for (Report r : new ArrayList<>(clan.news)) {
            owner.sendSystemMessage(Clan.tr("chat", clan.name, r.text()));
        }
        clan.news.clear();
        setDirty();
        if (WATCHING.contains(owner.getUUID()) && clan.clock % 2 == 0) ClanViewPacket.refresh(owner, clan, CommonComponents.EMPTY);
    }

    /** A quien vuelve por segunda vez, Netero le habla del estandarte y le manda uno. */
    static void invite(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (cap.innate().rebirths() < NenConfig.COMMON.clanRebirths.get() || p.level().dimension() != Level.OVERWORLD || of(p.server).owned(p) != null) return;
        if (!Tutorial.once(p, "clan", "tutorial.myhunterxh.clan")) return;
        p.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(ModBlocks.CLAN_BANNER.get()));
    }

    @SubscribeEvent
    public static void onLogin(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) invite(p);
    }

    @SubscribeEvent
    public static void onChangeDimension(final PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) invite(p);
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) close(p);
    }

    @SubscribeEvent
    public static void onServerStopped(final ServerStoppedEvent event) {
        WATCHING.clear();
        Townsfolk.forgetAll();
    }
}
