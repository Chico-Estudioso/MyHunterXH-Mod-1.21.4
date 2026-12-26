package com.myhunterxh.company;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.robe.RobeState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Que se vea a la gente del clan: los pone en el mundo cuando hay alguien cerca y dice a cada cual dónde estar y qué hacer. */
public final class Townsfolk {

    /** A esta distancia del estandarte aparecen, y a esta otra dejan de estar. */
    private static final int NEAR = 80, FAR = 112;
    private static final int DUSK = 12_800, DAWN = 23_200;

    /** Lo que toca ahora: dónde, mirando a dónde, y si se sienta o trabaja. */
    public record Task(Vec3 at, float yaw, boolean sits, boolean works, double pace) {}

    private static final Map<UUID, ClanMemberEntity> SEEN = new HashMap<>();

    private Townsfolk() {}

    // ── Aparecer y marcharse ──────────────────────────────────────────────────

    static void second(ServerLevel level, Clan clan) {
        double near = level.players().stream().mapToDouble(p -> p.distanceToSqr(clan.banner.getCenter())).min().orElse(Double.MAX_VALUE);
        if (near > FAR * FAR) {
            clear(clan);
            return;
        }
        if (near > NEAR * NEAR || !level.isLoaded(clan.banner)) return;
        for (Member m : clan.members) if (m.away == 0) entity(level, clan, m);
        for (Candidate c : clan.board) entity(level, clan, c.who);
        entity(level, clan, clan.mauro);
        Roads.second(level, clan);
    }

    /** Todavía no es del clan: ha venido a ver. */
    private static boolean visits(Clan clan, Member m) { return m == clan.mauro ? !clan.hasMauro : !clan.members.contains(m); }

    /** La túnica del clan es de quien se ha quedado. Mauro va siempre con sus pieles. */
    private static CompoundTag clothes(Clan clan, Member m) { return m == clan.mauro || visits(clan, m) ? RobeState.NO_UNIFORM : clan.uniform; }

    /** Su figura; si no está, la pone donde le toca estar. Null si está fuera o ese sitio no está cargado. */
    static ClanMemberEntity entity(ServerLevel level, Clan clan, Member m) {
        ClanMemberEntity now = SEEN.get(m.id);
        if (now != null && !now.isRemoved()) {
            if (now.job() != m.job || now.visits() != visits(clan, m)) now.dress(m, visits(clan, m));
            now.wear(clothes(clan, m));
            return now;
        }
        SEEN.remove(m.id);
        Task task = m.away != 0 ? null : task(level, clan, m);
        if (task == null || !level.isLoaded(BlockPos.containing(task.at()))) return null;
        ClanMemberEntity e = ModEntities.CLAN_MEMBER.get().create(level);
        if (e == null) return null;
        e.dress(m, visits(clan, m));
        e.wear(clothes(clan, m));
        e.moveTo(task.at().x, task.at().y, task.at().z, task.yaw(), 0);
        level.addFreshEntity(e);
        SEEN.put(m.id, e);
        return e;
    }

    /** Deja de ser cosa del pueblo: su figura, si estaba a la vista, para quien se la lleve. */
    static ClanMemberEntity release(Member m) {
        ClanMemberEntity e = SEEN.remove(m.id);
        return e == null || e.isRemoved() || e.isBusy() ? null : e;
    }

    static ClanMemberEntity figure(Member m) { return SEEN.get(m.id); }

    static void clear(Clan clan) {
        for (Member m : everyone(clan)) {
            ClanMemberEntity e = SEEN.remove(m.id);
            if (e != null) e.discard();
        }
    }

    /** La gente del clan, quien ha venido a ver y Mauro. */
    private static List<Member> everyone(Clan clan) {
        return java.util.stream.Stream.of(clan.members.stream(), clan.board.stream().map(c -> c.who), java.util.stream.Stream.of(clan.mauro)).flatMap(s -> s).toList();
    }

    static void forgetAll() { SEEN.clear(); }

    // ── Qué toca ──────────────────────────────────────────────────────────────

    /** Lo que tiene que hacer esa figura. Null si ya no pinta nada aquí. */
    public static Task task(ClanMemberEntity e) {
        if (!(e.level() instanceof ServerLevel level) || e.isShade() || e.memberId() == null || SEEN.get(e.memberId()) != e) return null;
        for (Clan clan : Clans.of(level.getServer()).everyone()) {
            Member m = everyone(clan).stream().filter(o -> o.id.equals(e.memberId())).findFirst().orElse(null);
            if (m == null) continue;
            if (m.away == 0 && clan.banner != null) return task(level, clan, m);
            level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + 1, e.getZ(), 12, 0.2, 0.5, 0.2, 0.02);
        }
        return null;
    }

    private static Task task(ServerLevel level, Clan clan, Member m) {
        if (clan.banner == null) return null;
        if (visits(clan, m)) return bySide(level, clan, m);
        long hour = level.getDayTime() % 24_000;
        if (m == clan.mauro) {
            Building lodge = clan.first(BuildingKind.PABELLON);
            if (lodge == null || !lodge.open()) return bySide(level, clan, m);
            Plan plan = Plans.of(lodge.kind, lodge.level);
            return hour > DUSK && hour < DAWN ? at(lodge, plan.rests.get(0), true, false) : at(lodge, plan.stations.get((int) (level.getGameTime() / 1_200) % plan.stations.size()), false, true);
        }
        if (m.hurt > 0) {
            Building ward = clan.first(BuildingKind.ENFERMERIA);
            Task bed = ward == null || !ward.open() ? null : rest(ward, (int) clan.members.stream().filter(o -> o.hurt > 0 && o.id.compareTo(m.id) < 0).count());
            return bed != null ? bed : home(level, clan, m);
        }
        if (hour > DUSK && hour < DAWN) return home(level, clan, m);
        if (!clan.works(m)) return stroll(level, clan, m);
        int index = 0;
        for (Member o : clan.members) {
            if (o == m) break;
            if (o.job == m.job) index++;
        }
        if (m.job == Job.CONSTRUCTOR) {
            for (Building b : clan.buildings) if (b.works) return beside(level, b, index);
        }
        Building b = clan.building(m.workplace);
        if (b == null || !b.open()) return stroll(level, clan, m);
        List<Plan.Spot> spots = Plans.of(b.kind, b.level).stations;
        // En el dojo, los tres primeros puestos son de quien enseña.
        if (m.job == Job.ALUMNO) index += 3;
        return index < spots.size() ? at(b, spots.get(index), false, true) : stroll(level, clan, m);
    }

    private static Task home(ServerLevel level, Clan clan, Member m) {
        Building house = clan.building(m.home);
        if (house == null) house = clan.first(BuildingKind.SEDE);
        int index = 0;
        for (Member o : clan.members) {
            if (o == m) break;
            if (o.home == m.home) index++;
        }
        Task bed = house == null || house.level == 0 || house.works ? null : rest(house, index);
        return bed != null ? bed : bySide(level, clan, m);
    }

    /** Alrededor de la hoguera: ahí espera quien busca sitio, y ahí pasa la noche quien aún no tiene cama. */
    private static Task bySide(ServerLevel level, Clan clan, Member m) {
        if (clan.fire == null) return stroll(level, clan, m);
        double a = Math.toRadians(everyone(clan).indexOf(m) * 137.5);
        Vec3 at = ground(level, clan.fire.offset((int) Math.round(Math.cos(a) * 2.4), 0, (int) Math.round(Math.sin(a) * 2.4)));
        if (Math.abs(at.y - clan.fire.getY()) > 2) return stroll(level, clan, m);
        Vec3 look = clan.fire.getCenter().subtract(at);
        return new Task(at, (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90, true, false, 0.7);
    }

    private static Task rest(Building b, int index) {
        List<Plan.Spot> spots = Plans.of(b.kind, b.level).rests;
        return index < spots.size() ? at(b, spots.get(index), true, false) : null;
    }

    private static Task at(Building b, Plan.Spot s, boolean sits, boolean works) {
        return new Task(Vec3.atBottomCenterOf(b.at(s.x(), s.y(), s.z())), b.turn.rotate(s.face()).toYRot(), sits, works, 0.95);
    }

    /** Quien construye se pone delante de la obra, y va cambiando de lado. */
    private static Task beside(ServerLevel level, Building b, int index) {
        int side = (int) (level.getGameTime() / 300 + index) % 4;
        int x = side == 1 ? b.kind.width : side == 3 ? -1 : b.kind.width / 2 + index, z = side == 0 ? -1 : side == 2 ? b.kind.depth : b.kind.depth / 2;
        Vec3 spot = ground(level, b.at(x, 1, z));
        Direction face = b.turn.rotate(side == 0 ? Direction.SOUTH : side == 1 ? Direction.WEST : side == 2 ? Direction.NORTH : Direction.EAST);
        return new Task(spot, face.toYRot(), false, true, 1.0);
    }

    /** Sin nada que hacer, da vueltas por el pueblo. */
    private static Task stroll(ServerLevel level, Clan clan, Member m) {
        long turn = level.getGameTime() / 500 + (m.seed & 7);
        BlockPos spot = clan.banner;
        for (int i = 0; i < 8; i++) { // por la calle, no por los tejados
            double a = Math.floorMod(m.seed * 31 + turn * 137 + i * 45, 360) * Math.PI / 180, r = 4 + Math.floorMod(m.seed + turn * 7 + i, 7);
            BlockPos to = clan.banner.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
            if (to.equals(clan.fire) || clan.buildings.stream().anyMatch(b -> b.covers(to.getX(), to.getZ(), 1))) continue;
            spot = to;
            break;
        }
        if (spot == clan.banner) spot = clan.banner.south(2);
        Vec3 at = ground(level, spot);
        Vec3 look = clan.banner.getCenter().subtract(at);
        return new Task(at, (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90, false, false, 0.7);
    }

    private static Vec3 ground(ServerLevel level, BlockPos at) {
        return Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at));
    }

    // ── Trabajar ──────────────────────────────────────────────────────────────

    /** El gesto de su oficio. Solo se ve y se oye: lo que produce lo cuenta el reloj. */
    public static void act(ServerLevel level, ClanMemberEntity e) {
        if (e.getRandom().nextInt(4) != 0) return;
        if (e.isMauro()) {
            swing(level, e, dust(Blocks.BONE_BLOCK), SoundEvents.AXE_STRIP, 1.2F);
            return;
        }
        switch (e.job()) {
            case LENADOR -> swing(level, e, dust(Blocks.OAK_LOG), SoundEvents.AXE_STRIP, 0.9F);
            case MINERO -> swing(level, e, dust(Blocks.STONE), SoundEvents.STONE_HIT, 0.8F);
            case HERRERO -> swing(level, e, ParticleTypes.LAVA, SoundEvents.ANVIL_PLACE, 1.6F);
            case CONSTRUCTOR -> swing(level, e, dust(Blocks.SPRUCE_PLANKS), SoundEvents.WOOD_HIT, 1.0F);
            case LABRIEGO -> swing(level, e, dust(Blocks.WHEAT), SoundEvents.CROP_BREAK, 1.0F);
            case SANADOR -> gesture(level, e, "cast", ParticleTypes.HAPPY_VILLAGER, SoundEvents.BREWING_STAND_BREW, 1.2F);
            case MERCADER -> gesture(level, e, "greet", ParticleTypes.HAPPY_VILLAGER, SoundEvents.VILLAGER_TRADE, 1.1F);
            case INSTRUCTOR -> gesture(level, e, e.getRandom().nextBoolean() ? "wind_jab" : "greet", null, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F);
            case ALUMNO -> gesture(level, e, "attack", null, SoundEvents.PLAYER_ATTACK_WEAK, 1.1F);
            default -> { }
        }
    }

    private static ParticleOptions dust(Block block) { return new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()); }

    private static void swing(ServerLevel level, ClanMemberEntity e, ParticleOptions dust, SoundEvent sound, float pitch) {
        gesture(level, e, "attack", null, sound, pitch);
        Vec3 at = e.position().add(Vec3.directionFromRotation(0, e.getYRot()).scale(0.9));
        level.sendParticles(dust, at.x, at.y + 1, at.z, 6, 0.15, 0.2, 0.15, 0.05);
    }

    private static void gesture(ServerLevel level, ClanMemberEntity e, String anim, ParticleOptions glow, SoundEvent sound, float pitch) {
        e.triggerAnim(anim);
        if (glow != null) level.sendParticles(glow, e.getX(), e.getY() + 1.4, e.getZ(), 4, 0.4, 0.3, 0.4, 0);
        level.playSound(null, e.blockPosition(), sound, SoundSource.NEUTRAL, 0.35F, pitch);
    }
}
