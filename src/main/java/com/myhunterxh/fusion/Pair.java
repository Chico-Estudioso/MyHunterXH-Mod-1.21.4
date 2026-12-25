package com.myhunterxh.fusion;

import com.myhunterxh.fusion.kit.Bloop;
import com.myhunterxh.fusion.kit.Cerberus;
import com.myhunterxh.fusion.kit.Dragon;
import com.myhunterxh.fusion.kit.Griffin;
import com.myhunterxh.fusion.kit.Hydra;
import com.myhunterxh.fusion.kit.Kraken;
import com.myhunterxh.fusion.kit.Kukulkan;
import com.myhunterxh.fusion.kit.Pegasus;
import com.myhunterxh.fusion.kit.Phoenix;

import java.util.List;
import java.util.function.Function;

/** Con qué bestia de Nen se funde alguien: su color, sus tres ataques, su poder y su remate, en ese orden. Lo que hacen está en {@code kit/}. */
public enum Pair {
    FENIX("fenix", 0xFF7A2A, Phoenix::new,
            new Skill("corona", 9), new Skill("lazo", 10), new Skill("chispas", 8), new Skill("rescoldo", 20), new Skill("brasas", 0)),
    KUKULKAN("kukulkan", 0x2BC6A4, Kukulkan::new,
            new Skill("torbellino", 10), new Skill("caida", 6), new Skill("cortina", 12), new Skill("trueque", 8), new Skill("retorno", 0)),
    KRAKEN("kraken", 0x8A4FE0, Kraken::new,
            new Skill("arpon", 7), new Skill("bajo_la_arena", 9), new Skill("emboscada", 10), new Skill("ocho_manos", 18), new Skill("las_ocho", 0)),
    BLOOP("bloop", 0x3F86D8, Bloop::new,
            new Skill("tragar", 9, 40), new Skill("desde_abajo", 10), new Skill("eco", 12), new Skill("silencio", 20), new Skill("sonido_guardado", 0)),
    DRAGON("dragon", 0xE0402A, Dragon::new,
            new Skill("llamarada", 9, 40), new Skill("lluvia", 14), new Skill("fuego_enterrado", 10), new Skill("tesoro", 8), new Skill("aliento", 0)),
    GRIFO("grifo", 0xE8C04A, Griffin::new,
            new Skill("embestida", 9), new Skill("zarpazo", 8), new Skill("abanico", 9, 40), new Skill("juicio", 14), new Skill("sentencia", 0)),
    CERBERO("cerbero", 0xB0305A, Cerberus::new,
            new Skill("rastro", 12), new Skill("aullido", 12), new Skill("dentellada", 8, 20), new Skill("tres_caminos", 16), new Skill("tres_bocas", 0)),
    HIDRA("hidra", 0x5FB83A, Hydra::new,
            new Skill("colmillos", 8), new Skill("reguero", 12), new Skill("cabeza_suelta", 9), new Skill("otra_cabeza", 1), new Skill("todas_las_cabezas", 0)),
    PEGASO("pegaso", 0xBFE4FF, Pegasus::new,
            new Skill("adelanto", 14), new Skill("pluma_de_luz", 7), new Skill("sin_cuerpo", 10), new Skill("un_paso_atras", 15), new Skill("tres_segundos", 0));

    /** Casillas de la barra. */
    public static final int POWER = 3, FINISH = 4, GRAB = 5, SLOTS = 6;
    /** La sexta es de todas: agarrar y lanzar. */
    public static final Skill HANDS = new Skill("agarrar", 6);

    public final String id;
    public final int color;
    public final List<Skill> skills;
    private final Function<Fusion, PairKit> kit;

    Pair(String id, int color, Function<Fusion, PairKit> kit, Skill... skills) {
        this.id = id;
        this.color = color;
        this.kit = kit;
        this.skills = List.of(skills);
    }

    PairKit kit(Fusion f) { return kit.apply(f); }

    public Skill skill(int slot) { return slot == GRAB ? HANDS : skills.get(slot); }

    public String key() { return "fusion.myhunterxh.pair." + id; }
    public String moveKey() { return key() + ".move"; }

    public static Pair byId(String id) {
        for (Pair p : values()) if (p.id.equals(id)) return p;
        return null;
    }
}
