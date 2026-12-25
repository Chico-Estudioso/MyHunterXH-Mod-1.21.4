package com.myhunterxh.hatsu.custom;

import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.NenZone;
import com.myhunterxh.nen.NenType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Un Hatsu propio a medio hacer: lo que se toca en el Creador. {@link #build} lo devuelve siempre en orden, con cada
 * ajuste dentro de sus límites y a cero lo que no usa. El servidor pasa por aquí todo lo que le llega, así que un código
 * retocado a mano no puede colar valores imposibles.
 */
public final class HatsuDraft {

    public static final int NAME_LENGTH = 28;
    private static final String NAMELESS = "Hatsu propio";

    private final NenType type;
    private final Craft craft;
    private String name = NAMELESS;
    private HatsuCastMode castMode = HatsuCastMode.CHARGE;
    private NenZone.Kind zoneKind = NenZone.Kind.FIRE;
    private AnimStyle animStyle = AnimStyle.SPIRAL;
    private final Set<CustomEffect> effects = EnumSet.noneOf(CustomEffect.class);
    private final Set<Counterpart> oaths = EnumSet.noneOf(Counterpart.class);
    private final Map<HatsuDial, Double> dials = new EnumMap<>(HatsuDial.class);

    /** Una técnica nueva: un proyectil sencillo que se carga. No cuesta ningún punto. */
    public HatsuDraft(NenType type) { this(type, Craft.NOVICE); }

    public HatsuDraft(NenType type, Craft craft) {
        this.type = type;
        this.craft = craft;
        effects.add(CustomEffect.PROJECTILE);
        for (HatsuDial dial : HatsuDial.values()) dials.put(dial, dial.start());
    }

    /** Para seguir con una ya hecha. El tipo es siempre el de quien la va a usar, aunque el código sea de otro. */
    public static HatsuDraft from(CustomHatsuData data, NenType owner, Craft craft) {
        HatsuDraft draft = new HatsuDraft(owner, craft);
        draft.name = data.name();
        draft.castMode = data.castMode();
        draft.zoneKind = data.zoneKind();
        draft.animStyle = data.animStyle();
        data.effects().stream().filter(e -> craft.knows(e.teaching)).forEach(draft.effects::add);
        if (!data.effects().contains(CustomEffect.PROJECTILE)) draft.toggle(CustomEffect.PROJECTILE); // el de partida
        for (Counterpart oath : data.counterparts()) draft.addOath(oath);
        for (HatsuDial dial : HatsuDial.values()) if (dial.usedBy(draft.effects) && dial.usedBy(data.effects())) draft.set(dial, dial.of(data));
        return draft;
    }

    public NenType type() { return type; }
    public Craft craft() { return craft; }
    public String name() { return name; }
    public HatsuCastMode castMode() { return castMode; }
    public NenZone.Kind zoneKind() { return zoneKind; }
    public AnimStyle animStyle() { return animStyle; }
    public Set<CustomEffect> effects() { return Collections.unmodifiableSet(effects); }
    public Set<Counterpart> oaths() { return Collections.unmodifiableSet(oaths); }
    public double get(HatsuDial dial) { return dials.get(dial); }

    public void setName(String name) { this.name = name; }
    public void setCastMode(HatsuCastMode mode) { this.castMode = mode; }
    public void setZoneKind(NenZone.Kind kind) { this.zoneKind = kind; }
    public void setAnimStyle(AnimStyle style) { this.animStyle = style; }
    public void set(HatsuDial dial, double value) { if (craft.knows(dial.teaching)) dials.put(dial, dial.snap(value, craft)); }

    /** Pone o quita un efecto. El último no se puede quitar: una técnica tiene que hacer algo. */
    public boolean toggle(CustomEffect effect) {
        if (!craft.knows(effect.teaching)) return false;
        if (effects.add(effect)) return true;
        return effects.size() > 1 && effects.remove(effect);
    }

    /** Pone o quita una contraparte. */
    public void toggle(Counterpart oath) {
        if (!oaths.remove(oath)) addOath(oath);
    }

    private void addOath(Counterpart oath) {
        if (!craft.knows(oath.teaching)) return;
        oaths.add(oath);
        if (oath.rival() != null) oaths.remove(oath.rival()); // de noche y de día a la vez no se podría usar nunca
    }

    /** Los ajustes que usa la técnica tal como está. */
    public List<HatsuDial> dials() {
        List<HatsuDial> used = new ArrayList<>();
        for (HatsuDial dial : HatsuDial.values()) if (dial.usedBy(effects) && craft.knows(dial.teaching)) used.add(dial);
        return used;
    }

    private double value(HatsuDial dial) { return dial.usedBy(effects) ? dials.get(dial) : dial.neutral; }

    public CustomHatsuData build() {
        CustomHatsuData all = data(List.copyOf(oaths));
        // Las contrapartes que no le quitan nada no viajan con ella.
        return data(oaths.stream().filter(oath -> oath.appliesTo(all)).toList());
    }

    private CustomHatsuData data(List<Counterpart> counted) {
        String shown = name == null ? "" : name.strip();
        if (shown.length() > NAME_LENGTH) shown = shown.substring(0, NAME_LENGTH);
        return new CustomHatsuData(shown.isEmpty() ? NAMELESS : shown, type, castMode, List.copyOf(effects),
                (float) value(HatsuDial.DAMAGE), value(HatsuDial.RANGE), value(HatsuDial.RADIUS), (float) value(HatsuDial.SPEED),
                (int) value(HatsuDial.DURATION), (int) value(HatsuDial.PIERCE), (int) value(HatsuDial.JUMPS),
                value(HatsuDial.HOMING) > 0, (float) value(HatsuDial.LIFESTEAL), value(HatsuDial.PULL_FORCE),
                (int) value(HatsuDial.CRATER), zoneKind, (float) value(HatsuDial.AURA_COST), (int) value(HatsuDial.COOLDOWN),
                type.getColor(), counted, animStyle, value(HatsuDial.KNOCKBACK), (int) value(HatsuDial.MULTISHOT),
                (float) value(HatsuDial.SELF_HEAL), value(HatsuDial.SELF_BUFF) > 0, value(HatsuDial.BEAM_ANGLE),
                value(HatsuDial.CHAIN_RANGE), (float) value(HatsuDial.ECHO), (float) value(HatsuDial.MARK), (int) value(HatsuDial.SHIELD),
                (float) value(HatsuDial.EMBER), value(HatsuDial.MIRROR) > 0);
    }
}
