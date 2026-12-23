package com.myhunterxh.story.underworld;

/** Quién habla en los diálogos del arco 2: cada voz con su color. */
final class Voices {

    private Voices() {}

    static String corredor(String s) { return "§8[Corredor] §f" + s; }

    static String kurapika(String s) { return "§e[Kurapika] §f" + s; }

    static String sorede(String s) { return "§6[Familia Sorède] §f" + s; }

    static String forzado(String s) { return "§7[Forzado] §f" + s; }

    static String vena(String s) { return "§5[La Vena] §f" + s; }

    static String sangrador(String s) { return "§5[El Sangrador] §f" + s; }

    static String subastador(String s) { return "§6[Subastador] §f" + s; }

    static String arteria(String s) { return "§5[Arteria Carmesí] §f" + s; }

    static String corazon(String s) { return "§4[Corazón Escarlata] §f" + s; }

    /** Acotación: lo que pasa, sin que lo diga nadie. */
    static String scene(String s) { return "§8§o(" + s + ")"; }
}
