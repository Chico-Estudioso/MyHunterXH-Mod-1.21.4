package com.myhunterxh.nen;

/**
 * Requisitos y consejos de progresion para alcanzar cada rango de estrellas. Es texto
 * orientativo para la Tarjeta de Cazador (no impone reglas nuevas: el rango real lo
 * sigue calculando {@link HunterRank#fromXp}). Centraliza las "acciones recomendadas"
 * que el jugador puede hacer para subir de nivel/rango.
 */
public final class RankRequirements {

    private RankRequirements() {}

    /** Una clave de traduccion con el requisito principal del siguiente rango. */
    public static String nextRankHintKey(HunterRank current) {
        return "hunter.myhunterxh.next_rank." + current.getSerialName();
    }

    /**
     * Acciones recomendadas (claves de traduccion) para seguir progresando, segun el
     * rango actual. El orden es de mas accesible a mas avanzado.
     */
    public static String[] recommendedActionKeys(HunterRank current) {
        return switch (current) {
            case NONE -> new String[] {
                    "hunter.myhunterxh.action.pass_exam"
            };
            case HUNTER -> new String[] {
                    "hunter.myhunterxh.action.kill_mobs_nen",
                    "hunter.myhunterxh.action.complete_contract",
                    "hunter.myhunterxh.action.learn_hatsu"
            };
            case STAR_1 -> new String[] {
                    "hunter.myhunterxh.action.complete_contract",
                    "hunter.myhunterxh.action.collect_fragments",
                    "hunter.myhunterxh.action.kill_mobs_ren"
            };
            case STAR_2 -> new String[] {
                    "hunter.myhunterxh.action.defeat_mentor",
                    "hunter.myhunterxh.action.complete_contract",
                    "hunter.myhunterxh.action.collect_fragments"
            };
            case STAR_3 -> new String[] {
                    "hunter.myhunterxh.action.defeat_mentor",
                    "hunter.myhunterxh.action.hunt_nen_npcs",
                    "hunter.myhunterxh.action.complete_contract"
            };
            case STAR_4 -> new String[] {
                    "hunter.myhunterxh.action.defeat_master",
                    "hunter.myhunterxh.action.hunt_nen_npcs"
            };
            case STAR_5 -> new String[] {
                    "hunter.myhunterxh.action.maxed"
            };
        };
    }
}
