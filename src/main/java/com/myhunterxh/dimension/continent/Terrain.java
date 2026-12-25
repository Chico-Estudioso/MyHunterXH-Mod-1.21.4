package com.myhunterxh.dimension.continent;

import com.myhunterxh.dimension.continent.ContinentShape.Slab;

/**
 * Un mundo hecho con los suelos del Continente: qué región manda en cada punto, a qué altura está y qué hay encima. Lo cumplen
 * el Continente, que es siempre el mismo, y el Sin Nombre, que cambia con la semilla. Los pinceles sirven para los dos.
 */
public interface Terrain {

    Realm realmAt(double x, double z);

    double height(double x, double z);

    /** El suelo colgante que haya encima, si lo hay. */
    Slab sky(double x, double z);

    /** Nivel de la lava, o {@link ContinentShape#NONE}. */
    double lava(Realm realm, double x, double z, double ground);

    /** Si hay algo construido a menos de {@code margin} bloques. */
    boolean occupied(int x, int z, int margin);

    /** Si puede crecer hierba (o caer nieve) en ese punto. */
    default boolean isBare(Realm realm, int x, int z) { return !occupied(x, z, 0); }

    /** Si se puede dejar un resto aquí. */
    boolean holdsLandmark(int x, int z);

    /** Número propio de este mundo, para que sus restos no sean los de otro. */
    int salt();

    /**
     * La altura que de verdad queda en el mundo: el generador mide cada cuatro bloques y une los puntos. Con esta se asienta
     * todo lo construido, para que nada flote ni quede enterrado.
     */
    default double surface(int x, int z) {
        int x0 = Math.floorDiv(x, 4) * 4, z0 = Math.floorDiv(z, 4) * 4;
        double tx = (x - x0) / 4.0, tz = (z - z0) / 4.0;
        double a = height(x0, z0), b = tx == 0 ? a : height(x0 + 4, z0);
        if (tz == 0) return a + (b - a) * tx;
        double c = height(x0, z0 + 4), d = tx == 0 ? c : height(x0 + 4, z0 + 4);
        double near = a + (b - a) * tx, far = c + (d - c) * tx;
        return near + (far - near) * tz;
    }

    /** Pórpora, el mar y el Continente. */
    Terrain CONTINENT = new Terrain() {
        @Override public Realm realmAt(double x, double z) { return ContinentShape.realmAt(x, z); }
        @Override public double height(double x, double z) { return ContinentShape.height(x, z); }
        @Override public Slab sky(double x, double z) { return ContinentShape.sky(x, z); }
        @Override public double lava(Realm realm, double x, double z, double ground) { return ContinentShape.lava(realm, x, z, ground); }
        @Override public boolean occupied(int x, int z, int margin) { return ContinentSite.occupied(x, z, margin); }
        // Sobre lo construido no crece nada, y el Ojo no se tapa de nieve.
        @Override public boolean isBare(Realm realm, int x, int z) { return realm == Realm.BLANCO ? ContinentSite.near(x, z, 0) == null : !occupied(x, z, 0); }
        @Override public boolean holdsLandmark(int x, int z) {
            double far = Math.hypot(x - com.myhunterxh.dimension.island.IslandShape.CENTER_X, z - com.myhunterxh.dimension.island.IslandShape.CENTER_Z);
            return far >= 2_000 && far <= ContinentShape.LIMIT && ContinentSite.near(x, z, Landmark.REACH + 6) == null;
        }
        @Override public int salt() { return 0; }
    };
}
