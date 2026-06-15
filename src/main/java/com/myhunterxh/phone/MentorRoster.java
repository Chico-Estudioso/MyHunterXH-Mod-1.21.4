package com.myhunterxh.phone;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Roster de mentores para el sistema de contactos del Teléfono (rework de mentores).
 * Mapea, por tipo de Nen y rango (Principiante/Avanzado/Maestro), el mentor canónico que
 * Netero y las presentaciones entre mentores van desbloqueando. El especialista no tiene
 * mentor Avanzado (hueco intencionado del canon): se salta al Maestro (Ging).
 */
public final class MentorRoster {

    private MentorRoster() {}

    /** Un contacto de mentor: id estable, nombre visible, tipo de Nen, rango y su entidad. */
    public record Entry(String id, String display, NenType type, MentorRank rank,
                        Supplier<EntityType<MentorEntity>> entity) {}

    private static final List<Entry> ROSTER = List.of(
            // PRINCIPIANTE
            new Entry("gon", "Gon", NenType.ENHANCER, MentorRank.PRINCIPIANTE, ModEntities.GON),
            new Entry("killua", "Killua", NenType.TRANSMUTER, MentorRank.PRINCIPIANTE, ModEntities.KILLUA),
            new Entry("leorio", "Leorio", NenType.EMITTER, MentorRank.PRINCIPIANTE, ModEntities.LEORIO),
            new Entry("kurapika", "Kurapika", NenType.CONJURER, MentorRank.PRINCIPIANTE, ModEntities.KURAPIKA),
            new Entry("illumi", "Illumi", NenType.MANIPULATOR, MentorRank.PRINCIPIANTE, ModEntities.ILLUMI),
            new Entry("pairo", "Pairo", NenType.SPECIALIST, MentorRank.PRINCIPIANTE, ModEntities.PAIRO),
            // AVANZADO (sin especialista)
            new Entry("biscuit", "Biscuit", NenType.ENHANCER, MentorRank.AVANZADO, ModEntities.BISCUIT),
            new Entry("hisoka", "Hisoka", NenType.TRANSMUTER, MentorRank.AVANZADO, ModEntities.HISOKA),
            new Entry("razor", "Razor", NenType.EMITTER, MentorRank.AVANZADO, ModEntities.RAZOR),
            new Entry("shizuku", "Shizuku", NenType.CONJURER, MentorRank.AVANZADO, ModEntities.SHIZUKU),
            new Entry("pouf", "Pouf", NenType.MANIPULATOR, MentorRank.AVANZADO, ModEntities.POUF),
            // MAESTRO
            new Entry("uvogin", "Uvogin", NenType.ENHANCER, MentorRank.MAESTRO, ModEntities.UVOGIN),
            new Entry("silva", "Silva", NenType.TRANSMUTER, MentorRank.MAESTRO, ModEntities.SILVA),
            new Entry("meruem", "Meruem", NenType.EMITTER, MentorRank.MAESTRO, ModEntities.MERUEM),
            new Entry("neferpitou", "Neferpitou", NenType.CONJURER, MentorRank.MAESTRO, ModEntities.NEFERPITOU),
            new Entry("morel", "Morel", NenType.MANIPULATOR, MentorRank.MAESTRO, ModEntities.MOREL),
            new Entry("ging", "Ging", NenType.SPECIALIST, MentorRank.MAESTRO, ModEntities.GING));

    /** Mentor principiante del tipo dado (o null). */
    public static Entry beginner(NenType type) {
        return mentor(type, MentorRank.PRINCIPIANTE);
    }

    /** Mentor de un tipo de Nen y rango concretos (o null si ese hueco no existe). */
    public static Entry mentor(NenType type, MentorRank rank) {
        if (type == null || rank == null) return null;
        for (Entry e : ROSTER) {
            if (e.type() == type && e.rank() == rank) return e;
        }
        return null;
    }

    /** Busca un contacto de mentor por su id. */
    public static Entry byId(String id) {
        if (id == null) return null;
        for (Entry e : ROSTER) {
            if (e.id().equals(id)) return e;
        }
        return null;
    }

    /** Tipo de Nen al que pertenece un mentor (o null). */
    public static NenType typeOf(String id) {
        Entry e = byId(id);
        return e == null ? null : e.type();
    }

    /** Rango de un mentor (o null). */
    public static MentorRank rankOf(String id) {
        Entry e = byId(id);
        return e == null ? null : e.rank();
    }

    /**
     * El "círculo" de un tier: el mentor de tu tipo más los de tus dos tipos adyacentes que
     * existan en el roster para ese rango (1 a 3 entradas). Reunirlo desbloquea el tier siguiente.
     */
    public static List<Entry> tierCircle(NenType type, MentorRank rank) {
        List<Entry> out = new ArrayList<>();
        if (type == null || rank == null) return out;
        Entry own = mentor(type, rank);
        if (own != null) out.add(own);
        for (NenType t : NenType.values()) {
            if (t == NenType.UNKNOWN || !type.isAdjacentTo(t)) continue;
            Entry e = mentor(t, rank);
            if (e != null) out.add(e);
        }
        return out;
    }
}
