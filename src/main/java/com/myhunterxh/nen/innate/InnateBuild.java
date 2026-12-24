package com.myhunterxh.nen.innate;

import com.myhunterxh.nen.ElementAffinity;

import java.util.List;
import java.util.Set;

/**
 * Una habilidad nata ya montada: núcleo, nivel de cada dial, contrapartes y, si es la del elemento, cuál. Aquí está toda
 * la cuenta de puntos; la usan igual la pantalla y el servidor, que no se fía de ella.
 */
public record InnateBuild(InnateAbility ability, int[] levels, Set<InnateOath> oaths, ElementAffinity element) {

    /** Puntos sin ninguna contraparte: dan para un dial a 2 y otro a 1. */
    public static final int FREE_POINTS = 4;
    public static final int MAX_OATHS = 2;
    /** Elementos que se pueden elegir. */
    public static final List<ElementAffinity> ELEMENTS = List.of(ElementAffinity.FUEGO, ElementAffinity.AGUA,
            ElementAffinity.HIELO, ElementAffinity.RAYO, ElementAffinity.TIERRA, ElementAffinity.VIENTO, ElementAffinity.VENENO);

    /** Lo que cuesta un dial en ese nivel: 0, 1, 3 y 6. Llevar uno al máximo se paga caro. */
    public static int cost(int level) {
        return level * (level + 1) / 2;
    }

    public int spent() {
        int sum = 0;
        for (int level : levels) sum += cost(level);
        return sum;
    }

    public int budget() {
        int sum = FREE_POINTS;
        for (InnateOath oath : oaths) sum += oath.points();
        return sum;
    }

    public int left() { return budget() - spent(); }

    public boolean isValid() {
        if (ability == null || levels.length != InnateAbility.DIALS || oaths.size() > MAX_OATHS || left() < 0) return false;
        for (int level : levels) if (level < 0 || level > InnateAbility.MAX_LEVEL) return false;
        return ability != InnateAbility.ELEMENTO || ELEMENTS.contains(element);
    }
}
