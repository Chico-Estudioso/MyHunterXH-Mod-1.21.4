package com.myhunterxh.squad;

import com.myhunterxh.worldgen.site.Site;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/** Los sitios grandes del mundo donde alguien manda, y lo que se saca de ellos. */
public enum Place {

    BRIDGE("puente", Site.BRIDGE, Spoil.GOOD, 0),
    FORTRESS("fortaleza", Site.FORTRESS, Spoil.GREAT, 28),
    BARRACKS("cuartel", Site.BARRACKS, Spoil.GREAT, 25),
    FOREST("bosque", Site.BEAST_FOREST, Spoil.GOOD, 0);

    public final String id;
    public final Site site;
    public final Spoil spoil;
    /** Lo que se considera estar dentro, desde el centro. En el puente depende de lo largo que sea. */
    final int yard;

    Place(String id, Site site, Spoil spoil, int yard) {
        this.id = id;
        this.site = site;
        this.spoil = spoil;
        this.yard = yard;
    }

    public static @Nullable Place byId(String id) {
        for (Place p : values()) if (p.id.equals(id)) return p;
        return null;
    }

    public static @Nullable Place of(Site site) {
        for (Place p : values()) if (p.site == site) return p;
        return null;
    }

    /** Quién lo tiene ahora. El puente cambia de manos; la fortaleza y el cuartel, no. */
    Faction holder(RandomSource random) {
        return switch (this) {
            case BRIDGE -> {
                double luck = random.nextDouble();
                yield luck < 0.45 ? Faction.BANDITS : luck < 0.75 ? Faction.FAMILY : Faction.ASSOCIATION;
            }
            case FORTRESS -> Faction.FAMILY;
            case BARRACKS -> Faction.SOLDIERS;
            case FOREST -> Faction.BEASTS;
        };
    }

    public Component label() { return Garrison.tr(id); }
}
