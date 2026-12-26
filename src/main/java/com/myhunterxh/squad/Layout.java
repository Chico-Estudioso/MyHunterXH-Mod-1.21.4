package com.myhunterxh.squad;

import com.myhunterxh.worldgen.SiteDrawing;
import com.myhunterxh.worldgen.SitePiece;
import com.myhunterxh.worldgen.island.IslandSitePiece;
import com.myhunterxh.worldgen.site.BridgePlan;
import com.myhunterxh.worldgen.site.SitePen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Cómo es un sitio grande una vez puesto en el mundo: lo que ocupa, dónde va cada cual y dónde están sus cofres.
 *
 * @param inside lo que se considera estar dentro sin permiso
 * @param gate   delante de la entrada, a unos pasos de quien la guarda
 */
public record Layout(Place place, BlockPos center, BoundingBox box, BoundingBox inside, BlockPos gate, List<Post> posts, @Nullable BlockPos chest, BlockState chestState, @Nullable BlockPos veiled) {

    /** Un puesto: qué hace ahí, con quién se da la voz y hacia dónde mira. */
    public record Post(String role, String zone, BlockPos at, Vec3 look) {}

    /** {@code pieces}: las del edificio, con la principal la primera. */
    public static Layout of(Place place, List<SitePiece> pieces) {
        SitePiece main = pieces.getFirst();
        List<Post> posts = new ArrayList<>();
        BlockPos chest = null, veiled = null;
        BlockState chestState = Blocks.CHEST.defaultBlockState();
        for (SitePiece piece : pieces) {
            for (SiteDrawing.Person p : piece.drawing().people) {
                BlockPos at = piece.at(p.x(), p.y(), p.z());
                posts.add(new Post(p.who(), p.name(), at, Vec3.atCenterOf(at).add(Vec3.directionFromRotation(0, p.yaw() + 90.0F * piece.turn().ordinal()).scale(8)).add(0, 0.6, 0)));
            }
            for (SiteDrawing.Chest c : piece.drawing().chests) {
                BlockPos at = piece.at(c.x(), c.y(), c.z());
                if (c.loot() == SitePen.Loot.VEILED) veiled = at;
                else if (c.loot() == SitePen.Loot.CAMP) {
                    chest = at;
                    chestState = IslandSitePiece.state("chest[facing=" + c.facing() + "]").rotate(piece.turn());
                }
            }
        }
        BoundingBox all = BoundingBox.encapsulatingBoxes(pieces.stream().map(SitePiece::getBoundingBox).toList()).orElseThrow();
        // Por debajo del puente se puede pasar en barca sin que nadie diga nada.
        int half = main.half(), wide = half > 0 ? BridgePlan.SIDE - 1 : place.yard, deep = half > 0 ? half + BridgePlan.TOLL : place.yard;
        BlockPos low = half > 0 ? main.at(-wide, 2 - main.water(), -deep) : main.at(-wide, -place.site.depth, -deep);
        return new Layout(place, main.at(0, 0, 0), all, BoundingBox.fromCorners(low, main.at(wide, place.site.height, deep)), main.at(0, 0, half > 0 ? -half - 26 : -place.site.reach - 6), posts, chest, chestState, veiled);
    }

    /** A cuántos bloques está de su borde, sin contar la altura. Muy por debajo no cuenta: está en una cueva. */
    double farFrom(Entity e) {
        if (e.getY() < box.minY() - 12) return Double.MAX_VALUE;
        double dx = Math.max(0, Math.max(box.minX() - e.getX(), e.getX() - box.maxX() - 1)), dz = Math.max(0, Math.max(box.minZ() - e.getZ(), e.getZ() - box.maxZ() - 1));
        return Math.hypot(dx, dz);
    }

    boolean isInside(Entity e) { return inside.isInside(e.blockPosition()); }
}
