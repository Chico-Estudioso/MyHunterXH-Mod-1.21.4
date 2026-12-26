package com.myhunterxh.squad;

import com.myhunterxh.worldgen.site.CampPlans;
import com.myhunterxh.worldgen.site.CampPlans.Cloth;
import com.myhunterxh.worldgen.site.CampPlans.Ground;
import com.myhunterxh.worldgen.site.SitePen;

/** Los tres tamaños de grupo. Sin clases de Minecraft, para poder dibujar sus campamentos fuera del juego. */
public enum SquadKind {

    /** Unos pocos alrededor de una hoguera. */
    DETAIL("destacamento", 0, 3, 4, 8, Spoil.SMALL, CampPlans::detail),
    /** Un puesto con barricadas y alguien mirando desde arriba. */
    SQUAD("escuadron", 1, 6, 8, 12, Spoil.GOOD, CampPlans::squad),
    /** Un campamento cerrado, con quien lo manda. */
    COMPANY("compania", 2, 10, 12, 16, Spoil.GREAT, CampPlans::company);

    private interface Plan { void draw(SitePen pen, Ground ground, Cloth cloth); }

    public final String id;
    /** Estrellas de Cazador que hacen falta para encontrárselo. */
    public final int stars;
    public final int least, most;
    /** Hasta dónde llega el campamento desde la hoguera. */
    public final int reach;
    public final Spoil spoil;
    private final Plan plan;

    SquadKind(String id, int stars, int least, int most, int reach, Spoil spoil, Plan plan) {
        this.id = id;
        this.stars = stars;
        this.least = least;
        this.most = most;
        this.reach = reach;
        this.spoil = spoil;
        this.plan = plan;
    }

    public static SquadKind byId(String id) {
        for (SquadKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }

    /** Lo manda alguien: mientras siga en pie, los suyos pegan más. */
    public boolean isLed() { return this == COMPANY; }

    public void draw(SitePen pen, Ground ground, Cloth cloth) { plan.draw(pen, ground, cloth); }
}
