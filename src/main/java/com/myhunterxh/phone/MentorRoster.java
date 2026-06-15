package com.myhunterxh.phone;

import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.nen.NenType;
import net.minecraft.world.entity.EntityType;

import java.util.function.Supplier;

/**
 * Roster de mentores para el sistema de contactos del Teléfono (Fase: rework de mentores).
 * De momento mapea el mentor PRINCIPIANTE de cada tipo de Nen; los tiers Avanzado/Maestro se
 * añadirán en sub-PRs posteriores.
 */
public final class MentorRoster {

    private MentorRoster() {}

    /** Un contacto de mentor: id estable, nombre visible y su tipo de entidad. */
    public record Entry(String id, String display, Supplier<EntityType<MentorEntity>> entity) {}

    /** Mentor principiante del tipo dado (o null si UNKNOWN). */
    public static Entry beginner(NenType type) {
        return switch (type) {
            case ENHANCER -> new Entry("gon", "Gon", ModEntities.GON);
            case TRANSMUTER -> new Entry("killua", "Killua", ModEntities.KILLUA);
            case EMITTER -> new Entry("leorio", "Leorio", ModEntities.LEORIO);
            case CONJURER -> new Entry("kurapika", "Kurapika", ModEntities.KURAPIKA);
            case MANIPULATOR -> new Entry("illumi", "Illumi", ModEntities.ILLUMI);
            case SPECIALIST -> new Entry("pairo", "Pairo", ModEntities.PAIRO);
            default -> null;
        };
    }

    /** Busca un contacto de mentor por su id (entre los principiantes conocidos). */
    public static Entry byId(String id) {
        if (id == null) return null;
        for (NenType t : NenType.values()) {
            Entry e = beginner(t);
            if (e != null && e.id().equals(id)) return e;
        }
        return null;
    }

    /** Tipo de Nen al que pertenece un mentor principiante (o null). */
    public static NenType typeOf(String id) {
        if (id == null) return null;
        for (NenType t : NenType.values()) {
            Entry e = beginner(t);
            if (e != null && e.id().equals(id)) return t;
        }
        return null;
    }
}
