package com.myhunterxh.company;

import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.mentor.lesson.LessonKind;
import com.myhunterxh.mentor.lesson.Lessons;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.ClanViewPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Lo que se pide desde la pantalla del clan. Todo se comprueba aquí otra vez: el cliente solo propone. */
public final class ClanActions {

    private ClanActions() {}

    /** {@code action}: qué se hace y con qué, separado por barras. {@code at}: el sitio, si hace falta. */
    public static void act(ServerPlayer p, String action, BlockPos at) {
        String[] a = action.split("\\|", -1);
        Clans clans = Clans.of(p.server);
        if (a[0].equals("close")) {
            Clans.close(p);
            return;
        }
        if (a[0].equals("found")) {
            if (p.distanceToSqr(at.getCenter()) > 100) return;
            Component no = clans.found(p, at, arg(a, 1));
            if (no != null) p.displayClientMessage(no, false);
            else Clans.open(p, "");
            return;
        }
        Clan clan = clans.owned(p);
        if (a[0].equals("open")) {
            if (clan == null) p.displayClientMessage(Clan.tr("no_clan"), true);
            else Clans.open(p, "");
            return;
        }
        if (clan == null) return;
        Component note;
        try {
            note = run(p, clan, a, at);
        } catch (IllegalArgumentException e) { // un número o un nombre que no existe: el paquete no es nuestro
            return;
        }
        clans.setDirty();
        ClanViewPacket.refresh(p, clan, note == null ? CommonComponents.EMPTY : note);
    }

    private static String arg(String[] a, int i) { return i < a.length ? a[i] : ""; }

    /** Lo hace, y devuelve lo que hay que decirle. */
    private static Component run(ServerPlayer p, Clan clan, String[] a, BlockPos at) {
        switch (a[0]) {
            case "rename" -> clan.name = Clans.clean(arg(a, 1), p);
            case "flag" -> { return fly(p, clan, Integer.parseInt(arg(a, 1))); }
            case "ad" -> { return Recruiting.advertise(clan, p.getRandom()); }
            case "join" -> {
                Candidate c = candidate(clan, arg(a, 1));
                if (c == null) return null;
                Component no = Recruiting.join(clan, c);
                return no != null ? no : c.who.job == Job.NINGUNO ? Clan.tr("join.idle", c.who.name) : Clan.tr("join.done", c.who.name, c.who.job.label());
            }
            case "job" -> {
                Member m = clan.member(UUID.fromString(arg(a, 1)));
                return m == null ? null : clan.assign(m, Job.valueOf(arg(a, 2)));
            }
            case "free" -> {
                Member m = clan.member(UUID.fromString(arg(a, 1)));
                if (m != null) clan.free(m);
            }
            case "dismiss" -> {
                Member m = clan.member(UUID.fromString(arg(a, 1)));
                if (m == null) return null;
                if (m.away != 0) return Clan.tr("mission.not_ready");
                clan.members.remove(m);
                clan.settle();
                clan.report(0, "left", m.name);
            }
            case "build" -> { return build(p, clan, BuildingKind.valueOf(arg(a, 1)), Rotation.valueOf(arg(a, 2)), at); }
            case "raise" -> { return raise(p, clan, BuildingKind.valueOf(arg(a, 1))); }
            case "upgrade" -> { return upgrade(p, clan, clan.building(Integer.parseInt(arg(a, 1)))); }
            case "escort" -> {
                Member m = clan.member(UUID.fromString(arg(a, 1)));
                return m == null ? null : Escort.ask(p, clan, m);
            }
            case "stay" -> { return Escort.stay(p); }
            case "home" -> { return Escort.home(p, clan); }
            case "pack" -> Escort.openPack(p);
            case "send" -> {
                Mission m = clan.mission(Integer.parseInt(arg(a, 1)));
                if (m == null || !clan.offers.contains(m)) return null;
                List<Member> team = new ArrayList<>();
                for (String id : arg(a, 2).split(",")) {
                    Member who = id.isEmpty() ? null : clan.member(UUID.fromString(id));
                    if (who != null && !team.contains(who)) team.add(who);
                }
                Component no = Dispatch.send(clan, m, team);
                return no != null ? no : Clan.tr("mission.gone");
            }
            case "exam" -> {
                Member m = clan.member(UUID.fromString(arg(a, 1)));
                if (m == null) return null;
                Component no = Dojo.present(clan, m);
                return no != null ? no : Clan.tr("exam.gone", m.name);
            }
            case "teach" -> { return teach(p, clan, clan.member(UUID.fromString(arg(a, 1))), HunterAttribute.valueOf(arg(a, 2))); }
            case "invite" -> {
                Teacher t = Teacher.byId(arg(a, 1));
                INenCapability cap = NenCapabilityProvider.get(p);
                if (t == null || clan.guests.remove(t)) return null;
                if (!Dojo.canInvite(cap, t)) return Clan.tr("dojo.no_bond", t.display(), Bonds.Level.COMPANERO.label());
                if (clan.guests.size() >= clan.levelOf(BuildingKind.DOJO)) return Clan.tr("dojo.guests_full");
                clan.guests.add(t);
            }
            case "deposit" -> {
                INenCapability cap = NenCapabilityProvider.get(p);
                int in = clan.earn(Mth.clamp(Integer.parseInt(arg(a, 1)), 0, cap.getJenny()));
                cap.addJenny(-in);
                NenCapabilityProvider.sync(p);
            }
            case "store" -> {
                int in = Stock.deposit(clan, p.getInventory());
                return in > 0 ? Clan.tr("stored", in) : Clan.tr("stored.nothing");
            }
            case "withdraw" -> {
                int out = Mth.clamp(Integer.parseInt(arg(a, 1)), 0, clan.jenny);
                clan.jenny -= out;
                NenCapabilityProvider.get(p).addJenny(out);
                NenCapabilityProvider.sync(p);
            }
            case "take" -> {
                ResourceLocation id = ResourceLocation.tryParse(arg(a, 1));
                Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
                if (item == null) return null;
                int out = clan.take(item, Math.min(64, item.getDefaultMaxStackSize()));
                if (out > 0) p.getInventory().placeItemBackInInventory(new ItemStack(item, out));
            }
            case "move" -> { return move(p, clan); }
            case "mauro" -> { return Huntmaster.act(p, clan, a); }
            default -> { }
        }
        return null;
    }

    private static Candidate candidate(Clan clan, String id) {
        UUID who = UUID.fromString(id);
        for (Candidate c : clan.board) if (c.who.id.equals(who)) return c;
        return null;
    }

    // ── Obras ─────────────────────────────────────────────────────────────────

    /** Por qué no se puede levantar otro de esos, sin mirar todavía el sitio. O null. */
    public static Component refusal(Clan clan, BuildingKind kind) {
        if (clan.banner == null) return Clan.tr("moving");
        if (clan.count(kind) >= kind.most) return Clan.tr("build.most", kind.label());
        if (clan.level() < kind.needs(1)) return Clan.tr("build.level", kind.needs(1));
        // Todo empieza por la Sede.
        if (kind != BuildingKind.SEDE && !clan.has(BuildingKind.SEDE)) return Clan.tr("build.seat_first");
        return kind == BuildingKind.PABELLON && !clan.hasMauro ? Clan.tr("build.mauro_first") : null;
    }

    /** Que elijan ellos dónde: el mejor sitio que haya cerca del estandarte. */
    private static Component raise(ServerPlayer p, Clan clan, BuildingKind kind) {
        Component no = refusal(clan, kind);
        if (no != null) return no;
        if (!p.server.overworld().isLoaded(clan.banner) || p.level().dimension() != Level.OVERWORLD) return Clan.tr("raise.far");
        Plots.Plot plot = Plots.find(p.server.overworld(), clan, kind);
        if (plot == null) return Clan.tr("raise.nowhere", kind.label());
        no = build(p, clan, kind, plot.turn(), plot.origin());
        if (no != null && clan.buildings.stream().noneMatch(b -> b.origin.equals(plot.origin()))) return no;
        BlockPos to = plot.origin().offset(Building.sizeX(kind, plot.turn()) / 2, 0, Building.sizeZ(kind, plot.turn()) / 2).subtract(clan.banner);
        Direction way = Direction.getNearest(to.getX(), 0, to.getZ());
        return Clan.tr("raise.done", kind.label(), Clan.tr("way." + way.getName()), (int) Math.sqrt(to.getX() * to.getX() + to.getZ() * to.getZ()));
    }

    private static Component build(ServerPlayer p, Clan clan, BuildingKind kind, Rotation turn, BlockPos origin) {
        if (p.level().dimension() != Level.OVERWORLD || !p.level().isLoaded(origin)) return null;
        Component no = refusal(clan, kind);
        if (no == null) no = Plots.problem(p.level(), clan, kind, turn, origin);
        if (no == null && !Stock.covers(clan, p.getInventory(), kind.cost(1))) no = Clan.tr("build.cost");
        if (no != null) return no;
        Stock.pay(clan, p.getInventory(), kind.cost(1));
        Building b = new Building(clan.nextId(), kind, origin.immutable(), turn);
        b.begin(1);
        clan.buildings.add(b);
        return Clan.tr("build.started", kind.label());
    }

    /** Lo que cuesta lo siguiente que se le puede hacer: arreglarlo o subirlo de nivel. Null si ya está al máximo. */
    public static BuildingKind.Cost next(Building b) {
        if (b.broken) {
            BuildingKind.Cost c = b.kind.cost(b.level);
            return new BuildingKind.Cost(1_000 * b.level, c.wood() / 2, c.stone() / 2, c.iron() / 2);
        }
        return b.level >= BuildingKind.LEVELS ? null : b.kind.cost(b.level + 1);
    }

    /** Por qué no se le puede hacer nada ahora, o null. */
    public static Component refusal(Clan clan, Building b) {
        if (b.works) return Clan.tr("build.busy");
        if (b.broken) return null;
        if (b.level >= BuildingKind.LEVELS) return Clan.tr("build.top");
        return clan.level() < b.kind.needs(b.level + 1) ? Clan.tr("build.level", b.kind.needs(b.level + 1)) : null;
    }

    private static Component upgrade(ServerPlayer p, Clan clan, Building b) {
        if (b == null) return null;
        Component no = refusal(clan, b);
        if (no != null) return no;
        BuildingKind.Cost cost = next(b);
        if (!Stock.covers(clan, p.getInventory(), cost)) return Clan.tr("build.cost");
        Stock.pay(clan, p.getInventory(), cost);
        b.begin(b.broken ? b.level : b.level + 1);
        return Clan.tr("build.started", b.kind.label());
    }

    /** El estandarte que lleva en ese hueco pasa a ser el del clan; con -1, el de siempre. No se gasta. */
    public static Component fly(ServerPlayer p, Clan clan, int slot) {
        boolean bag = slot >= 0 && slot < p.getInventory().getContainerSize();
        ItemStack stack = bag ? p.getInventory().getItem(slot) : ItemStack.EMPTY;
        if (slot != -1 && !(stack.getItem() instanceof BannerItem)) return Clan.tr("flag.gone");
        clan.setFlag(Flag.of(stack, p.registryAccess()));
        Works.fly(p.server.overworld(), clan);
        return Clan.tr("flag.done");
    }

    /** Se recoge el estandarte para plantarlo en otro sitio. La gente, la caja y el Arca se vienen; los edificios se quedan. */
    private static Component move(ServerPlayer p, Clan clan) {
        if (clan.banner == null) return null;
        if (!clan.running.isEmpty()) return Clan.tr("move.away");
        var world = p.server.overworld();
        if (p.level() != world || p.distanceToSqr(clan.banner.getCenter()) > 24 * 24) return Clan.tr("move.near");
        if (world.getBlockState(clan.banner).is(ModBlocks.CLAN_BANNER.get())) world.setBlockAndUpdate(clan.banner, Blocks.AIR.defaultBlockState());
        if (clan.fire != null && world.getBlockState(clan.fire).is(Blocks.CAMPFIRE)) world.setBlockAndUpdate(clan.fire, Blocks.AIR.defaultBlockState());
        clan.banner = clan.fire = null;
        clan.lamps.clear();
        clan.buildings.clear();
        Roads.redo(clan);
        clan.members.forEach(m -> {
            if (m.job != Job.CONSTRUCTOR) m.job = Job.NINGUNO;
            m.chosen = false;
        });
        clan.settle();
        Townsfolk.clear(clan);
        p.getInventory().placeItemBackInInventory(new ItemStack(ModBlocks.CLAN_BANNER.get()));
        clan.report(0, "leaving", clan.name);
        return Clan.tr("move.done");
    }

    // ── Dar clase ─────────────────────────────────────────────────────────────

    private static Component teach(ServerPlayer p, Clan clan, Member m, HunterAttribute attribute) {
        if (m == null) return null;
        Component no = Dojo.refusal(clan, m, attribute, NenCapabilityProvider.get(p));
        if (no != null) return no;
        Building dojo = clan.first(BuildingKind.DOJO);
        BlockPos yard = dojo.at(dojo.kind.width / 2, 1, 5);
        if (p.level().dimension() != Level.OVERWORLD || !yard.closerToCenterThan(p.position(), 14)) return Clan.tr("dojo.come");
        ClanMemberEntity pupil = Townsfolk.entity(p.serverLevel(), clan, m);
        if (pupil == null) return Clan.tr("dojo.come");
        pupil.moveTo(yard.getX() + 0.5, yard.getY(), yard.getZ() + 0.5, pupil.getYRot(), 0);
        for (LessonKind kind : LessonKind.values()) {
            if (kind.attribute != attribute) continue;
            if (Lessons.teach(p, pupil, kind)) ClanViewPacket.shut(p);
            break; // la Percepción tiene dos: aquí se da la primera
        }
        return null;
    }
}
