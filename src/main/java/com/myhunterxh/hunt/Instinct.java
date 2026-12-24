package com.myhunterxh.hunt;

/** Lo que se aprende al completar el estudio de una alfa. Las reglas viven en {@link Instincts}. */
public enum Instinct {
    ASCUA("ascua", 0xFF7A3C), RASTRO("rastro", 0xC8D2F0), ZARPA("zarpa", 0x78C8F0),
    CAPARAZON("caparazon", 0x64C8A0), TREPAR("trepar", 0x9BC85A), TEMBLOR("temblor", 0xD2A064);

    public final String id;
    public final int color;

    Instinct(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String key() { return "instinct.myhunterxh." + id; }

    public static Instinct byId(String id) {
        for (Instinct i : values()) if (i.id.equals(id)) return i;
        return null;
    }
}
