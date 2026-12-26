package com.myhunterxh.worldgen.site;

import java.util.function.Consumer;

/**
 * Los edificios del mundo: qué ocupan, cuánta cuesta aguantan y su plano. El identificador es el del archivo de
 * {@code worldgen/structure}. Sin clases de Minecraft.
 */
public enum Site {

    EXAM_POST("exam_post", 12, 0, 24, 6, AssociationPlans::examPost),
    HUNTER_POST("hunter_post", 12, 0, 20, 6, AssociationPlans::hunterPost),
    ASSOCIATION_HQ("association_hq", 19, 0, 42, 7, AssociationPlans::headquarters),
    TRAINING_GROUND("training_ground", 14, 1, 12, 6, AssociationPlans::trainingGround),
    MAFIA_LAIR("mafia_lair", 13, 8, 14, 6, UnderworldPlans::lair, -10, -8, -10, 10, -1, 10),
    REINFORCED_MAFIA("reinforced_mafia", 16, 0, 20, 6, UnderworldPlans::workshop, -10, 1, -6, 10, 9, 12),
    AUCTION_HOUSE("auction_house", 18, 0, 25, 6, UnderworldPlans::auction, -12, 1, -10, 12, 10, 10),
    DOJO("dojo", 16, 1, 18, 6, MentorPlans::dojo),
    ARENA("arena", 15, 0, 26, 6, MentorPlans::circus),
    FARO("faro", 14, 4, 42, 9, MentorPlans::lighthouse),
    KUKUROO("kukuroo", 18, 0, 32, 14, MentorPlans::manor),
    THRONE("throne", 16, 1, 22, 10, MentorPlans::temple),
    WIND_TOWER("wind_tower", 14, 0, 56, 14, MentorPlans::windTower),
    MILITARY_CAMP("military_camp", 16, 1, 16, 9, WildPlans::camp),
    NEN_DEPOSIT("nen_deposit", 8, 7, 7, 99, WildPlans::deposit),
    PORPORA_CAMP("porpora_camp", 16, 1, 15, 9, WildPlans::porporaCamp),
    PORPORA_MINE("porpora_mine", 13, 10, 12, 9, WildPlans::porporaMine),
    FORTRESS("fortress", 37, 9, 34, 10, BastionPlans::fortress),
    BARRACKS("barracks", 31, 1, 17, 9, BastionPlans::barracks),
    BEAST_FOREST("beast_forest", 18, 8, 46, 9, ForestPlans::den),
    GREAT_TREE("great_tree", 16, 5, 38, 99, ForestPlans::tall),
    HOLLOW_TREE("hollow_tree", 17, 5, 34, 99, ForestPlans::hollow),
    FALLEN_TREE("fallen_tree", 16, 3, 8, 99, ForestPlans::fallen),
    OLD_BONES("old_bones", 13, 3, 9, 99, ForestPlans::bones),
    /** Se estira: aquí, el más ancho y con las orillas más altas. Lo coloca {@code SiteStructure} midiendo el río. */
    BRIDGE("bridge", BridgePlan.WIDEST / 2 + BridgePlan.BANK, BridgePlan.depth(BridgePlan.HIGHEST), 36, 0, p -> BridgePlan.draw(p, BridgePlan.WIDEST / 2, 4)),
    /** Una orilla del puente: no pone nada, solo allana el terreno. */
    BRIDGE_BANK("bridge_bank", 9, 1, 10, 0, p -> { });

    public final String id;
    /** Hasta dónde llega desde su centro, cuánto baja y cuánto sube. */
    public final int reach, depth, height;
    /** Desnivel que admite entre sus esquinas: con más, se busca otro sitio. */
    public final int slope;
    /** Va enterrado: no tiene entrada. */
    public final boolean buried;
    /** Cuántas de sus cuatro esquinas pueden caer en el agua. */
    public final int shore;
    /** La sala donde pasan los capítulos de la historia (dos esquinas, con el suelo en la primera altura), o null. */
    public final int[] hall;
    private final Consumer<SitePen> plan;

    Site(String id, int reach, int depth, int height, int slope, Consumer<SitePen> plan, int... hall) {
        this.id = id;
        this.reach = reach;
        this.depth = depth;
        this.height = height;
        this.slope = slope;
        this.buried = id.equals("nen_deposit");
        this.shore = id.equals("faro") ? 3 : 1;
        this.plan = plan;
        this.hall = hall.length == 6 ? hall : null;
    }

    public static Site byId(String id) {
        for (Site s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    public void draw(SitePen pen) { plan.accept(pen); }

    /** El puente, con el río que le ha tocado. */
    public void draw(SitePen pen, int half, int water) {
        if (half > 0) BridgePlan.draw(pen, half, water);
        else plan.accept(pen);
    }

    /** Un trozo de otro sitio: no sale solo ni tiene archivo. */
    public boolean isPart() {
        return switch (this) {
            case GREAT_TREE, HOLLOW_TREE, FALLEN_TREE, OLD_BONES, BRIDGE_BANK -> true;
            default -> false;
        };
    }

    /** Los guarda alguien que cambia: su gente no es del edificio. */
    public boolean isManned() { return ordinal() >= FORTRESS.ordinal(); }

    /** El terreno se allana a su alrededor. Los árboles se apoyan en el que haya. */
    public boolean isLevelled() { return !buried && this != BRIDGE && (!isPart() || this == BRIDGE_BANK); }
}
