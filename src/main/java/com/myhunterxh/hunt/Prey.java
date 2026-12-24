package com.myhunterxh.hunt;

import com.myhunterxh.hunt.alpha.AlphaKind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.List;

/**
 * Una especie que se puede cazar.
 *
 * @param id    su entidad, con espacio de nombres
 * @param level el nivel que cuenta para el techo; las alfas y las personas usan el suyo del momento
 * @param parts lo que se le puede sacar, en el orden de la pantalla
 */
public record Prey(String id, Kind kind, int level, List<PartKind> parts) {

    public enum Kind { MINOR, PERSON, ALPHA, COLOSSUS }

    /** Lo que hay que sacar en cada parte para completar su estudio: una A, o su techo si no llega. */
    public Grade goal() {
        if (kind == Kind.ALPHA) return Grade.A;
        Grade top = Grade.ceiling(level);
        return top.atLeast(Grade.A) ? Grade.A : top;
    }

    public EntityType<?> type() { return BuiltInRegistries.ENTITY_TYPE.getValue(ResourceLocation.parse(id)); }

    public Component name() { return type().getDescription(); }

    public AlphaKind alpha() { return kind == Kind.ALPHA ? AlphaKind.byId(id.substring(id.indexOf(':') + 1)) : null; }

    public Instinct instinct() {
        AlphaKind a = alpha();
        return a == null ? null : a.instinct;
    }

    /** Las presas grandes valen un premio por sí solas; de las demás hacen falta varias. */
    public boolean big() { return kind == Kind.ALPHA || kind == Kind.COLOSSUS; }
}
