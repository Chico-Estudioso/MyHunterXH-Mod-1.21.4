package com.myhunterxh.island.training;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.nen.HunterAttribute;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/** El entrenamiento de cada zona: qué atributo sube, quién lo lleva, qué carta da y cómo se explica. */
public enum IslandTraining {
    PRADERA(IslandZone.PRADERA, HunterAttribute.AGILIDAD, "killua", "Killua", "return", RaceTraining::new,
            () -> NenConfig.COMMON.raceSeconds, "%d s",
            "Ocho columnas de luz y vuelta al arco. Corre, salta, usa lo que quieras. Yo ya la he hecho dos veces "
                    + "mientras te lo explicaba."),
    BOSQUE(IslandZone.BOSQUE, HunterAttribute.PERCEPCION, "kurapika", "Kurapika", "beast_bear", HuntTraining::new,
            () -> NenConfig.COMMON.huntEchoes, "%d ecos",
            "Hay ecos escondidos entre los árboles. A simple vista no hay nada: con En los notas cerca y con Gyo los ves "
                    + "de lejos, donde mires. Tócalos antes de que se acabe el tiempo."),
    SIERRA(IslandZone.SIERRA, HunterAttribute.FUERZA, "biscuit", "Biscuit", "beast_chimera", QuarryTraining::new,
            () -> NenConfig.COMMON.quarryRocks, "%d rocas",
            "Rocas de aura. A golpes, sin herramientas. Con Ren o Ryu entran; sin aura te vas a hacer daño tú. Y si "
                    + "cargas un Ko, una menos."),
    COSTA(IslandZone.COSTA, HunterAttribute.RESISTENCIA, "razor", "Razor", "second_wind", BeachTraining::new,
            () -> NenConfig.COMMON.beachPosture, "%d %% de aguante",
            "Tú no sales del círculo. Yo tiro a donde vas a estar, así que cambia de dirección cuando lance. Y si te doy, "
                    + "que te pille con Ten o con Ken."),
    PANTANO(IslandZone.PANTANO, HunterAttribute.CONTROL, "morel", "Morel", "cosmetic_hero", SwampTraining::new,
            () -> NenConfig.COMMON.swampAura, "%d %% de aura",
            "Seis faroles y una ciénaga que se bebe tu aura. En Zetsu bebe menos, pero en Zetsu no enciendes nada. "
                    + "Piensa cuándo la sueltas."),
    ALTIPLANO(IslandZone.ALTIPLANO, HunterAttribute.AURA, "gon", "Gon", "cosmetic_radiance", WindTraining::new,
            () -> NenConfig.COMMON.windSeconds, "%d s",
            "¡Aquí arriba el viento empuja muchísimo! Mantén el Ren dentro del círculo. Solo cuentan los segundos con "
                    + "el Ren encendido.");

    public final IslandZone zone;
    public final HunterAttribute attribute;
    /** Entidad y nombre de quien lo lleva. */
    public final String teacher;
    public final String teacherName;
    /** Carta del primer oro; también la que sueltan los enemigos de la zona. */
    public final String card;
    public final String rules;
    private final BiFunction<ServerPlayer, IslandSite, Training> factory;
    private final Supplier<ModConfigSpec.IntValue[]> marks;
    private final String unit;

    IslandTraining(IslandZone zone, HunterAttribute attribute, String teacher, String teacherName, String card,
                   BiFunction<ServerPlayer, IslandSite, Training> factory, Supplier<ModConfigSpec.IntValue[]> marks,
                   String unit, String rules) {
        this.zone = zone;
        this.attribute = attribute;
        this.teacher = teacher;
        this.teacherName = teacherName;
        this.card = card;
        this.factory = factory;
        this.marks = marks;
        this.unit = unit;
        this.rules = rules;
    }

    public IslandSite site() {
        return IslandSite.trainingOf(zone);
    }

    Training create(ServerPlayer player) {
        return factory.apply(player, site());
    }

    /** "Bronce 90 s · Plata 72 s · Oro 58 s". */
    public String marksText() {
        ModConfigSpec.IntValue[] m = marks.get();
        return "Bronce " + mark(m[0].get()) + " · Plata " + mark(m[1].get()) + " · Oro " + mark(m[2].get());
    }

    String mark(int value) {
        return String.format(unit, value);
    }

    public static IslandTraining of(IslandZone zone) {
        for (IslandTraining t : values()) if (t.zone == zone) return t;
        return null;
    }
}
