package com.myhunterxh.hatsu;

/**
 * Punto unico de registro de las tecnicas Hatsu del mod. Se invoca en el arranque del
 * mod. Las fases siguientes (mentores Principiante/Avanzado/Maestro) anaden aqui sus
 * tecnicas; la arquitectura ya las expone automaticamente en menus y en la rueda.
 */
public final class Hatsus {

    private Hatsus() {}

    /** Registra todas las tecnicas Hatsu. Llamado una vez durante el setup del mod. */
    public static void init() {
        com.myhunterxh.hatsu.techniques.PrincipianteHatsu.register();
        com.myhunterxh.hatsu.techniques.AvanzadoHatsu.register();
        com.myhunterxh.hatsu.techniques.MaestroHatsu.register();
        com.myhunterxh.hatsu.techniques.ExtraHatsu.register();
    }
}
