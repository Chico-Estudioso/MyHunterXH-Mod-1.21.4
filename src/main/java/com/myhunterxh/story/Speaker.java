package com.myhunterxh.story;

import com.myhunterxh.expedition.ActFour;
import com.myhunterxh.mentor.Teacher;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quién dice una línea. En la historia las líneas empiezan por su nombre, «§6[Netero] §f…», y de ahí sale todo lo demás. Un personaje nuevo que
 * hable se apunta en {@link #KNOWN}; si no, sale sin cara.
 *
 * @param name  cómo se llama; vacío en una acotación
 * @param color el de su nombre
 * @param face  la entidad que se enseña, o vacío si no se le ve
 * @param phone tiene número: si no está delante, llama
 */
public record Speaker(String name, int color, String face, Kind kind, boolean phone) {

    /** Cómo se enseña: una persona, una voz sin cuerpo, algo escrito, lo que toca hacer, un consejo o lo que pasa sin que lo diga nadie. */
    public enum Kind { PERSON, VOICE, NOTE, NEXT, TIP, SCENE }

    /** Lo que va delante del texto: colores, el nombre entre corchetes y más colores. */
    private static final Pattern NAMED = Pattern.compile("^((?:§.)*)\\[([^\\]]{1,40})\\] ?(?:§.)*");
    private static final int[] COLORS = {0x8A8A96, 0x5B74FF, 0x55C060, 0x3FB8B8, 0xE05A5A, 0xC062E8, 0xF0B040, 0xB4B4BE,
            0x8A8A96, 0x7C8CFF, 0x6BE07A, 0x63D8E8, 0xFF7070, 0xFF80E0, 0xFFE070, 0xFFFFFF};

    private record Known(String face, Kind kind, boolean phone) {}

    private static final Map<String, Known> KNOWN = new HashMap<>();

    static {
        person("Netero", "netero", true);
        person("Isaac Netero", "netero", true);
        person("Gon", "gon", true);
        person("Kurapika", "kurapika", true);
        person("Corredor", "", true); // nadie le ha visto la cara
        person("Familia Sorède", "jefe_mafioso", true);
        person("Examinador", "examiner", false);
        person("Meruem", "meruem", false);
        person("El Primero", "el_primero", false);
        person(ActFour.IVEN, "el_primero", false);
        person("Forzado", "forzado", false);
        person("La Vena", "carmesi_vena", false);
        person("El Sangrador", "carmesi_sangrador", false);
        person("Arteria Carmesí", "carmesi_arteria", false);
        person("Corazón Escarlata", "carmesi_corazon", false);
        person("Carretero", "comerciante_ambulante", false);
        person("Subastador", "", false);
        for (String voice : new String[] {"Voz", "Voz de la isla", "La grieta", "Rhoe", "Beyra"}) KNOWN.put(voice, new Known("", Kind.VOICE, false));
        for (String note : new String[] {"Cuaderno de Dorn", "Dorn's notebook", "Hoja de Beyra", "Beyra's page"}) KNOWN.put(note, new Known("", Kind.NOTE, false));
        for (String next : new String[] {"Objetivo", "Goal", "Objective"}) KNOWN.put(next, new Known("", Kind.NEXT, false));
        for (String tip : new String[] {"Consejo", "Tip", "Historia", "Story"}) KNOWN.put(tip, new Known("", Kind.TIP, false));
    }

    private static void person(String name, String face, boolean phone) { KNOWN.put(name, new Known(face, Kind.PERSON, phone)); }

    public static final Speaker SCENE = new Speaker("", 0x9A96A8, "", Kind.SCENE, false);

    /** De quién es una línea. Lo que no lleva nombre es una acotación. */
    public static Speaker of(String line) {
        Matcher m = NAMED.matcher(line);
        if (!m.find()) return SCENE;
        int color = 0xF0B040;
        for (int i = 0; i + 1 < m.group(1).length(); i += 2) {
            int digit = Character.digit(m.group(1).charAt(i + 1), 16);
            if (digit >= 0) color = COLORS[digit];
        }
        Known known = KNOWN.get(m.group(2));
        if (known == null) return new Speaker(m.group(2), color, "", Kind.PERSON, false);
        return new Speaker(m.group(2), color, known.face, known.kind, known.phone);
    }

    public static Speaker of(Teacher t) {
        return new Speaker(t.display().getString(), t.type().getColor(), t.id, Kind.PERSON, true);
    }

    /** ¿Sabe el juego quién es? Lo miran las pruebas. */
    public static boolean isKnown(String name) { return KNOWN.containsKey(name); }

    /** El nombre que pone en la línea, que ya va en el idioma de quien la lee; si no pone ninguno, {@code or}. */
    public static String nameIn(String line, String or) {
        Matcher m = NAMED.matcher(line);
        return m.find() ? m.group(2) : or;
    }

    /** La línea sin el nombre de delante. */
    public static String words(String line) {
        Matcher m = NAMED.matcher(line);
        return (m.find() ? line.substring(m.end()) : line.replaceFirst("^(?:§.)+", "")).strip();
    }

    /** El tono de su voz al escribirse el texto: siempre el mismo para la misma persona. */
    public float pitch() {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "gon" -> 1.45F;
            case "netero", "isaac netero" -> 0.78F;
            case "meruem", "el primero" -> 0.62F;
            case "kurapika" -> 1.12F;
            default -> 0.8F + Math.floorMod(name.hashCode(), 60) / 100.0F;
        };
    }
}
