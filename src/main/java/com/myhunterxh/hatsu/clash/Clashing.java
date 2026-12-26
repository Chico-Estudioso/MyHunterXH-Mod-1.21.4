package com.myhunterxh.hatsu.clash;

import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.custom.Counterpart;
import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Qué Hatsus chocan y a cuántos bloques. Todos los que se cargan o se conjuran están aquí, en una lista o en la otra: si falta alguno, la CI
 * falla. La distancia es algo menos de lo que alcanzan a media carga: al ganar tienen que dar.
 */
public final class Clashing {

    private static final Map<String, Double> REACH = Map.ofEntries(
            Map.entry("jajanken_rock", 6.0), Map.entry("aura_ward", 6.0), Map.entry("aura_burst", 5.0), Map.entry("aura_radiation", 6.5),
            Map.entry("big_bang_impact", 10.0), Map.entry("skin_fortification", 10.0), Map.entry("rose_bomb", 14.0), Map.entry("nen_volley", 16.0),
            Map.entry("nen_whisper", 20.0), Map.entry("nen_punch_ranged", 24.0), Map.entry("nen_ball", 24.0), Map.entry("blood_lance", 24.0),
            Map.entry("double_orb", 24.0), Map.entry("ripper_cyclotron", 24.0));

    /** Curan, mejoran, invocan o dejan una zona: no hay con qué chocar. */
    private static final Set<String> NEVER = Set.of("speed_burst", "cookie_heal", "muscle_reinforce", "flame_field", "doctor_blythe", "gallery_fake", "copy_object");

    /** Los efectos del Creador que van de frente contra alguien. */
    private static final Set<CustomEffect> AHEAD = Collections.unmodifiableSet(EnumSet.of(CustomEffect.PROJECTILE, CustomEffect.BEAM, CustomEffect.IMPACT, CustomEffect.CHAIN));

    private Clashing() {}

    /** A cuántos bloques choca, o 0 si no choca. */
    public static double reach(HatsuTechnique tech) {
        return tech instanceof CustomHatsuTechnique own ? reach(own.data()) : REACH.getOrDefault(tech.id(), 0.0);
    }

    private static double reach(CustomHatsuData data) {
        if (data.castMode() != HatsuCastMode.CHARGE && data.castMode() != HatsuCastMode.CAST_TIME) return 0;
        if (data.counterparts().contains(Counterpart.COMPASS)) return 0; // ya lleva su propio compás, y es otro
        double near = data.range() * (data.counterparts().contains(Counterpart.SHORT_RANGE) ? 0.5 : 1);
        // Con varios efectos manda el que menos llega: así dan todos.
        return data.effects().stream().filter(AHEAD::contains).mapToDouble(e -> e == CustomEffect.PROJECTILE ? 24 : near).min().orElse(0);
    }

    /** ¿Se ha pensado ya si choca? */
    public static boolean isDecided(HatsuTechnique tech) { return REACH.containsKey(tech.id()) != NEVER.contains(tech.id()); }

    public static Set<String> clashing() { return REACH.keySet(); }
}
