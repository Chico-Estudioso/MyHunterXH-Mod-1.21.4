package com.myhunterxh.company;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;

/** Un edificio del clan: qué es, dónde está y por dónde va la obra. */
public final class Building {

    public final int id;
    public final BuildingKind kind;
    /** La esquina de menor x y z de la huella, a la altura del suelo. */
    public final BlockPos origin;
    public final Rotation turn;
    /** Nivel terminado, y el que se está levantando o arreglando mientras hay obra. */
    public int level, target;
    public boolean works;
    /** Por qué bloque del plano van. */
    public int step;
    /** Bloques que ya tocan y aún no se han puesto (por ejemplo, porque no hay nadie cerca). */
    double due;
    /** Falta su puesto de trabajo: quien trabaja aquí para. */
    public boolean broken;
    /** Cuánto lleva roto, en repasos: al rato lo reponen solos. */
    int mend;
    /** Qué estandarte tiene colgado: el {@code flagId} del clan más uno, o 0 si ninguno. */
    int hung;

    public Building(int id, BuildingKind kind, BlockPos origin, Rotation turn) {
        this.id = id;
        this.kind = kind;
        this.origin = origin;
        this.turn = turn;
    }

    /** Sirve para algo. */
    public boolean open() { return level > 0 && !broken; }

    /** Empieza a levantarse ese nivel (o a arreglarse, si es el que ya tiene). */
    public void begin(int level) {
        target = level;
        step = 0;
        due = 0;
        works = true;
    }

    public void finish() {
        level = target;
        works = broken = false;
        step = 0;
        hung = 0;
        due = 0;
    }

    /** Medidas ya giradas. */
    public int sizeX() { return sizeX(kind, turn); }
    public int sizeZ() { return sizeZ(kind, turn); }
    public static int sizeX(BuildingKind kind, Rotation turn) { return sideways(turn) ? kind.depth : kind.width; }
    public static int sizeZ(BuildingKind kind, Rotation turn) { return sideways(turn) ? kind.width : kind.depth; }
    private static boolean sideways(Rotation turn) { return turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90; }

    /** Un punto del plano, en el mundo. */
    public BlockPos at(int x, int y, int z) {
        int w = kind.width - 1, d = kind.depth - 1;
        return switch (turn) {
            case NONE -> origin.offset(x, y, z);
            case CLOCKWISE_90 -> origin.offset(d - z, y, x);
            case CLOCKWISE_180 -> origin.offset(w - x, y, d - z);
            case COUNTERCLOCKWISE_90 -> origin.offset(z, y, w - x);
        };
    }

    /** ¿Cae esa columna dentro de la huella, más {@code margin}? */
    public boolean covers(int x, int z, int margin) {
        return x >= origin.getX() - margin && x < origin.getX() + sizeX() + margin && z >= origin.getZ() - margin && z < origin.getZ() + sizeZ() + margin;
    }

    public BlockPos middle() { return origin.offset(sizeX() / 2, 1, sizeZ() / 2); }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        tag.putString("kind", kind.id);
        tag.putLong("origin", origin.asLong());
        tag.putInt("turn", turn.ordinal());
        tag.putInt("level", level);
        tag.putInt("target", target);
        tag.putInt("step", step);
        tag.putDouble("due", due);
        tag.putBoolean("broken", broken);
        tag.putBoolean("works", works);
        tag.putInt("hung", hung);
        return tag;
    }

    static Building load(CompoundTag tag) {
        BuildingKind kind = BuildingKind.byId(tag.getString("kind"));
        if (kind == null) return null;
        Building b = new Building(tag.getInt("id"), kind, BlockPos.of(tag.getLong("origin")), Rotation.values()[tag.getInt("turn") & 3]);
        b.level = tag.getInt("level");
        b.target = tag.getInt("target");
        b.step = tag.getInt("step");
        b.due = tag.getDouble("due");
        b.broken = tag.getBoolean("broken");
        b.works = tag.getBoolean("works");
        b.hung = tag.getInt("hung");
        return b;
    }
}
