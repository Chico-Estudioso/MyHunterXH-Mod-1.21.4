package com.myhunterxh.company;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.nen.NenType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Atajos para probar el clan sin esperar: {@code /hxh clan ...}. Los usan también las pruebas de la CI. */
public final class ClanDebug {

    private static final List<BuildingKind> TOWN = List.of(BuildingKind.SEDE, BuildingKind.DOJO, BuildingKind.CASA, BuildingKind.CASA, BuildingKind.HUERTO,
            BuildingKind.MERCADO, BuildingKind.ASERRADERO, BuildingKind.FRAGUA, BuildingKind.MINA, BuildingKind.ENFERMERIA, BuildingKind.CASA, BuildingKind.CASA,
            BuildingKind.CASA, BuildingKind.EMBARCADERO, BuildingKind.PABELLON);

    private ClanDebug() {}

    /**
     * {@code fundar}: aquí, gratis y sin haber renacido. {@code pueblo <nivel>}: con todo levantado y gente en cada puesto.
     * {@code contigo <tipo>}: alguien con licencia y de ese tipo se va contigo.
     * {@code dia|fama|jenny <n>}, {@code obras}: que pasen días, que suba, y que se acabe lo que haya a medias. {@code borrar}: como si nada.
     */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("clan").requires(s -> s.hasPermission(2))
                .then(Commands.literal("fundar").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    found(p, p.blockPosition());
                    Clans.open(p, "");
                    return 1;
                }))
                .then(Commands.literal("borrar").executes(c -> {
                    forget(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("obras").executes(c -> with(c, 0, (clan, n) -> {
                    for (Building b : clan.buildings) if (b.works) Works.rush(c.getSource().getServer().overworld(), clan, b);
                })))
                .then(number("pueblo", BuildingKind.LEVELS, (c, n) -> with(c, n, (clan, level) -> town(c.getSource().getServer().overworld(), clan, level))))
                .then(Commands.literal("contigo").then(Commands.argument("tipo", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(NenType.hexagon().stream().map(t -> t.name().toLowerCase(Locale.ROOT)), b))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(c, "tipo");
                            return with(c, 0, (clan, n) -> NenType.hexagon().stream().filter(t -> t.name().equalsIgnoreCase(name)).findFirst().ifPresent(t -> company(p, clan, t)));
                        })))
                .then(number("dia", 200, (c, n) -> with(c, n, (clan, days) -> pass(clan, days, c.getSource().getLevel().random))))
                .then(number("fama", 10_000, (c, n) -> with(c, n, Clan::addFame)))
                .then(number("jenny", 1_000_000, (c, n) -> with(c, n, (clan, jenny) -> clan.jenny += jenny)));
    }

    @FunctionalInterface
    private interface Numbered { int run(CommandContext<CommandSourceStack> c, int n) throws CommandSyntaxException; }

    private static LiteralArgumentBuilder<CommandSourceStack> number(String name, int most, Numbered run) {
        return Commands.literal(name).then(Commands.argument("n", IntegerArgumentType.integer(1, most)).executes(c -> run.run(c, IntegerArgumentType.getInteger(c, "n"))));
    }

    private static int with(CommandContext<CommandSourceStack> c, int n, BiConsumer<Clan, Integer> what) throws CommandSyntaxException {
        Clans clans = Clans.of(c.getSource().getServer());
        Clan clan = clans.owned(c.getSource().getPlayerOrException());
        if (clan == null) {
            c.getSource().sendFailure(Clan.tr("no_clan"));
            return 0;
        }
        what.accept(clan, n);
        clans.setDirty();
        c.getSource().sendSuccess(() -> Component.literal(clan.name + ": nivel " + clan.level() + ", " + clan.members.size() + " personas, " + clan.jenny + " Jenny"), false);
        return 1;
    }

    // ── Lo que hacen ──────────────────────────────────────────────────────────

    /** Funda ahí, sin pagar ni pedir nada. */
    public static Clan found(ServerPlayer p, BlockPos at) {
        forget(p);
        p.server.overworld().setBlockAndUpdate(at, ModBlocks.CLAN_BANNER.get().defaultBlockState());
        return Clans.of(p.server).create(p, at, "");
    }

    /** Lo que quedaría de los clanes al volver a abrir el mundo. */
    public static Clans reopened(Clans clans, net.minecraft.core.HolderLookup.Provider registries) {
        return Clans.load(clans.save(new net.minecraft.nbt.CompoundTag(), registries), registries);
    }

    /** Alguien del clan, con licencia y de ese tipo, que se va contigo. */
    public static Member company(ServerPlayer p, Clan clan, NenType type) {
        Member m = clan.members.get(0);
        m.stars = Math.max(0, m.stars);
        m.type = type;
        m.hurt = 0;
        if (m.away != Member.ESCORT) Escort.ask(p, clan, m);
        return m;
    }

    public static void forget(ServerPlayer p) { Clans.of(p.server).forget(p); }

    public static void pass(Clan clan, int days, RandomSource random) {
        for (long i = (long) days * Clan.DAY; i > 0; i--) clan.second(random);
    }

    /** Lo levanta ya terminado, si cabe en algún sitio alrededor del estandarte, con la puerta hacia él. Null si no cabe. */
    public static Building raise(ServerLevel level, Clan clan, BuildingKind kind, int to) {
        Plots.Plot plot = Plots.find(level, clan, kind);
        if (plot == null) return null;
        Building b = new Building(clan.nextId(), kind, plot.origin(), plot.turn());
        clan.buildings.add(b);
        for (int l = 1; l <= to; l++) {
            b.begin(l);
            Works.rush(level, clan, b);
        }
        return b;
    }

    /** Un clan ya hecho: todos los edificios a ese nivel, con gente y con el Arca llena. */
    public static void town(ServerLevel level, Clan clan, int to) {
        clan.fame = Math.max(clan.fame, Clan.fameFor(new int[] {4, 7, 9}[to - 1]));
        clan.hasMauro = true;
        Works.camp(level, clan); // como al fundarlo de verdad: la hoguera es lo primero
        for (BuildingKind kind : TOWN) if (clan.count(kind) < kind.most) raise(level, clan, kind, to);
        // Con la gente que ya hay en la semilla: repetirla daría a los nuevos el identificador de otros.
        RandomSource random = RandomSource.create(clan.owner.getLeastSignificantBits() + clan.members.size());
        while (clan.members.size() < Math.min(clan.most(), clan.beds())) clan.members.add(Member.fresh(Names.free(clan, random), clan.level(), random));
        clan.settle();
        Job[] order = {Job.CONSTRUCTOR, Job.LABRIEGO, Job.INSTRUCTOR, Job.ALUMNO, Job.MINERO, Job.HERRERO, Job.MERCADER, Job.ALUMNO, Job.LENADOR, Job.SANADOR, Job.ALUMNO, Job.INSTRUCTOR, Job.LABRIEGO, Job.ALUMNO};
        for (int i = 0; i < clan.members.size(); i++) clan.assign(clan.members.get(i), order[i % order.length]);
        for (Goods.Ware w : Goods.wares()) clan.store(w.item(), 128);
        clan.jenny = Math.max(clan.jenny, 40_000);
        clan.settle();
        Roads.rush(level, clan);
        Dispatch.refresh(clan, random);
    }

    /** Quién del clan no está a la vista, con su oficio y qué le ha pasado. */
    public static List<String> missing(ServerLevel level, Clan clan, List<ClanMemberEntity> seen) {
        List<String> out = new ArrayList<>();
        for (Member m : clan.members) {
            if (seen.stream().anyMatch(e -> m.id.equals(e.memberId()))) continue;
            ClanMemberEntity e = Townsfolk.figure(m);
            out.add(m.job + (m.away != 0 ? " fuera" : "") + (e == null ? " sin figura" : e.isRemoved() ? " quitado: " + e.getRemovalReason() : " en " + e.blockPosition().subtract(clan.banner)));
        }
        return out;
    }

    /** Gente nueva, que todavía no es del clan. */
    public static List<Member> people(Clan clan, int n, RandomSource random) {
        return java.util.stream.IntStream.range(0, n).mapToObj(i -> Member.fresh(Names.free(clan, random) + i, clan.level(), random)).toList();
    }

    /** Un clan recién fundado, sobre el papel. */
    public static Clan start(RandomSource random) {
        Clan clan = new Clan(new java.util.UUID(random.nextLong(), random.nextLong()), "Papel");
        clan.banner = BlockPos.ZERO;
        Clans.settlers(clan, random);
        return clan;
    }

    /** Lo que no ha quedado como en el plano, o donde nadie se puede poner. Vacío si todo está bien. */
    public static List<String> faults(ServerLevel level, Building b) {
        Plan plan = Plans.of(b.kind, b.level);
        List<String> out = new java.util.ArrayList<>();
        for (int y = 0; y < plan.height; y++) for (int z = 0; z < plan.depth; z++) for (int x = 0; x < plan.width; x++) {
            var want = plan.get(x, y, z);
            var now = level.getBlockState(b.at(x, y, z));
            if (want != null && !want.isAir() && !now.is(want.getBlock())) out.add("falta " + want.getBlock() + " en " + x + "," + y + "," + z + " (hay " + now.getBlock() + ")");
        }
        java.util.stream.Stream.concat(plan.stations.stream(), plan.rests.stream()).forEach(s -> {
            BlockPos at = b.at(s.x(), s.y(), s.z());
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty() || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) out.add("no cabe nadie en " + s);
            if (level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) out.add("sin suelo en " + s);
        });
        return out;
    }

    /** ¿Se puede ir andando desde el estandarte hasta ahí? */
    public static boolean reaches(ServerLevel level, Clan clan, Member who, BlockPos to) {
        var e = Townsfolk.entity(level, clan, who);
        if (e == null) return false;
        e.moveTo(clan.banner.getX() + 1.5, clan.banner.getY(), clan.banner.getZ() + 1.5, 0, 0);
        e.setOnGround(true);
        var path = e.getNavigation().createPath(to, 0, 96);
        return path != null && path.canReach();
    }

    /** Los sitios a los que tiene que poder llegar la gente de ese edificio. */
    public static List<BlockPos> spots(Building b) {
        Plan plan = Plans.of(b.kind, b.level);
        return java.util.stream.Stream.concat(plan.stations.stream(), plan.rests.stream()).map(s -> b.at(s.x(), s.y(), s.z())).toList();
    }
}
