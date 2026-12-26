package com.myhunterxh.worldgen.site;

import com.myhunterxh.dimension.ShapeNoise;
import com.myhunterxh.dimension.continent.Brush;
import com.myhunterxh.dimension.continent.Brush.Paint;

/**
 * Con lo que se dibujan los edificios del mundo. {@code y = 0} es el bloque de suelo que ya estaba ahí, así que se anda por
 * {@code y = 1}; la entrada mira al norte (z negativa) y quien lo levanta lo gira entero. Los bloques van escritos como en
 * {@code /setblock}. Sin clases de Minecraft, para poder dibujar los planos fuera del juego.
 */
public final class SitePen {

    /** Dónde acaba lo que se dibuja. */
    public interface Canvas {
        void set(int x, int y, int z, String block);

        /** {@code entity}: su nombre de registro, o varios separados por «|» para que salga uno al azar. */
        void npc(int x, int y, int z, String entity, String name, int yaw);

        void chest(int x, int y, int z, String facing, Loot loot);
    }

    /** Lo que hay en cada clase de cofre. */
    public enum Loot { SUPPLIES, LAIR, WORKSHOP, AUCTION, BARRACKS, DEPOSIT,
        /** Los de un campamento: se llenan al ganarlos, no al ponerlos. El segundo va escondido. */
        CAMP, VEILED }

    public static final String AIR = "air";

    private final Canvas canvas;
    /** Con las figuras redondas: discos, bolas y tubos. */
    public final Brush round = new Brush(this::set, (x, z) -> 0, -99, 99, -99, 99);
    private boolean both;

    public SitePen(Canvas canvas) { this.canvas = canvas; }

    // ── Lo básico ─────────────────────────────────────────────────────────────

    /** Todo lo que se dibuje dentro sale también al otro lado, como en un espejo. */
    public void both(Runnable half) {
        both = true;
        half.run();
        both = false;
    }

    public void set(int x, int y, int z, String block) {
        if (block == null) return;
        canvas.set(x, y, z, block);
        if (both && x != 0) canvas.set(-x, y, z, mirrored(block));
    }

    /** El mismo bloque visto en un espejo: el este pasa a ser el oeste. */
    static String mirrored(String block) {
        int at = block.indexOf('[');
        if (at < 0) return block;
        String state = block.substring(at);
        state = state.contains("east") ? state.replace("west", "\0").replace("east", "west").replace("\0", "east") : state.replace("west", "east");
        state = state.contains("hinge=left") ? state.replace("hinge=left", "hinge=right") : state.replace("hinge=right", "hinge=left");
        return block.substring(0, at) + state;
    }

    public void npc(int x, int y, int z, String entity, int yaw) { canvas.npc(x, y, z, entity, "", yaw); }

    public void npc(int x, int y, int z, String entity, String name, int yaw) { canvas.npc(x, y, z, entity, name, yaw); }

    public void chest(int x, int y, int z, String facing, Loot loot) { canvas.chest(x, y, z, facing, loot); }

    public static Paint of(String... blocks) { return Brush.of(blocks); }

    /** Al azar, pero siempre igual en el mismo sitio. */
    public static double chance(int x, int y, int z) { return ShapeNoise.chance(x + y * 57, z - y * 31, 911); }

    // ── Cajas ─────────────────────────────────────────────────────────────────

    public void box(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) { round.box(x1, y1, z1, x2, y2, z2, paint); }

    public void box(int x1, int y1, int z1, int x2, int y2, int z2, String block) { round.box(x1, y1, z1, x2, y2, z2, block); }

    public void clear(int x1, int y1, int z1, int x2, int y2, int z2) { box(x1, y1, z1, x2, y2, z2, AIR); }

    /** Suelo al nivel del terreno, con sitio libre encima. */
    public void yard(int x1, int z1, int x2, int z2, int high, Paint paint) {
        box(x1, 0, z1, x2, 0, z2, paint);
        clear(x1, 1, z1, x2, high, z2);
    }

    /** Las cuatro paredes, sin suelo ni techo. */
    public void walls(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
        box(x1, y1, z1, x2, y2, z1, paint);
        box(x1, y1, z2, x2, y2, z2, paint);
        box(x1, y1, z1, x1, y2, z2, paint);
        box(x2, y1, z1, x2, y2, z2, paint);
    }

    /** Una sala vacía: suelo en {@code y1}, paredes y aire dentro. El techo lo pone quien la dibuja. */
    public void room(int x1, int y1, int z1, int x2, int y2, int z2, Paint wall, Paint floor) {
        box(x1, y1, z1, x2, y1, z2, floor);
        clear(x1, y1 + 1, z1, x2, y2, z2);
        walls(x1, y1 + 1, z1, x2, y2, z2, wall);
    }

    /** Un poste de abajo arriba. */
    public void post(int x, int z, int y1, int y2, String block) { box(x, y1, z, x, y2, z, block); }

    // ── Tejados ───────────────────────────────────────────────────────────────

    public static String stair(String stairs, String up) { return stairs + "[facing=" + up + "]"; }

    /** Escalón boca abajo, para cornisas. */
    public static String eave(String stairs, String up) { return stairs + "[facing=" + up + ",half=top]"; }

    public static String top(String slab) { return slab + "[type=top]"; }

    /**
     * Tejado a dos aguas. Las medidas son las del alero; las paredes quedan {@code out} bloques por dentro y se cierran con
     * {@code gable} hasta el caballete, que corre de este a oeste si {@code alongX}. {@code trim}: los escalones de los bordes.
     */
    public int gable(int x1, int z1, int x2, int z2, int y, int out, boolean alongX, String stairs, String trim, String ridge, Paint gable) {
        int a1 = alongX ? z1 : x1, a2 = alongX ? z2 : x2, b1 = alongX ? x1 : z1, b2 = alongX ? x2 : z2;
        String rise = alongX ? "south" : "east", fall = alongX ? "north" : "west";
        int y0 = y;
        for (; a1 <= a2; a1++, a2--, y++) {
            for (int b = b1; b <= b2; b++) {
                boolean closed = b == b1 + out || b == b2 - out;
                if (a1 == a2) {
                    across(alongX, a1, y, b, ridge);
                    continue;
                }
                String tile = b == b1 || b == b2 ? trim : stairs;
                across(alongX, a1, y, b, stair(tile, rise));
                across(alongX, a2, y, b, stair(tile, fall));
                boolean under = b > b1 + out && b < b2 - out;
                // En la primera vuelta, por dentro están los muros.
                for (int a = a1 + 1; a < a2 && y > y0; a++) {
                    if (closed) across(alongX, a, y, b, alongX ? gable.at(b, y, a) : gable.at(a, y, b));
                    else if (under) across(alongX, a, y, b, AIR);
                }
            }
        }
        return y;
    }

    private void across(boolean alongX, int a, int y, int b, String block) {
        if (alongX) set(b, y, a, block);
        else set(a, y, b, block);
    }

    /** Tejado a cuatro aguas, con las medidas del alero. {@code layers}: cuántas vueltas da antes de acabar en plano (99 = hasta la punta). Devuelve dónde acaba. */
    public int hip(int x1, int z1, int x2, int z2, int y, String stairs, String top, int layers) {
        int y0 = y;
        for (; x1 <= x2 && z1 <= z2; x1++, z1++, x2--, z2--, y++, layers--) {
            if (layers == 0 || x1 == x2 || z1 == z2) {
                box(x1, y, z1, x2, y, z2, top);
                return y;
            }
            if (y > y0) clear(x1 + 1, y, z1 + 1, x2 - 1, y, z2 - 1);
            box(x1, y, z1, x2, y, z1, stair(stairs, "south"));
            box(x1, y, z2, x2, y, z2, stair(stairs, "north"));
            box(x1, y, z1 + 1, x1, y, z2 - 1, stair(stairs, "east"));
            box(x2, y, z1 + 1, x2, y, z2 - 1, stair(stairs, "west"));
        }
        return y;
    }

    /** Aguja: como el anterior, pero cada vuelta sube dos bloques. */
    public int spire(int x1, int z1, int x2, int z2, int y, String stairs, String full, String tip) {
        int y0 = y;
        for (; x1 < x2 && z1 < z2; x1++, z1++, x2--, z2--, y += 2) {
            box(x1, y, z1, x2, y, z1, stair(stairs, "south"));
            box(x1, y, z2, x2, y, z2, stair(stairs, "north"));
            box(x1, y, z1 + 1, x1, y, z2 - 1, stair(stairs, "east"));
            box(x2, y, z1 + 1, x2, y, z2 - 1, stair(stairs, "west"));
            clear(x1 + 1, y > y0 ? y : y + 1, z1 + 1, x2 - 1, y + 1, z2 - 1);
            walls(x1 + 1, y + 1, z1 + 1, x2 - 1, y + 1, z2 - 1, of(full));
        }
        box(x1, y - 1, z1, x2, y, z2, full);
        set(x1, y + 1, z1, tip);
        return y + 1;
    }

    /** Tejado redondo: un disco cada vez más pequeño por capa. */
    public void cone(double cx, double cz, double r, int y, int high, Paint paint) {
        for (int i = 0; i < high; i++) round.disc(cx, cz, 0, r * (1 - i / (double) high) + 0.3, y + i, y + i, paint);
    }

    // ── Detalles ──────────────────────────────────────────────────────────────

    /** Puerta de dos hojas de alto. {@code facing}: hacia dónde se entra. */
    public void door(int x, int y, int z, String door, String facing, String hinge) {
        String state = "[facing=" + facing + ",hinge=" + hinge + ",half=";
        set(x, y, z, door + state + "lower]");
        set(x, y + 1, z, door + state + "upper]");
    }

    /** Farol colgado del techo {@code y}, con {@code chain} eslabones. */
    public void hang(int x, int y, int z, int chain, String lantern) {
        for (int i = 1; i <= chain; i++) set(x, y - i, z, "chain");
        set(x, y - chain - 1, z, lantern + "[hanging=true]");
    }

    /** Escalera de caracol pegada a las paredes de un hueco cuadrado; abre los suelos que cruza. Empieza en la esquina noroeste, hacia el este. */
    public void spiral(int x1, int z1, int side, int y1, int y2, String stairs, String flat) {
        int[][] way = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        String[] face = {"east", "south", "west", "north"};
        int x = x1, z = z1, y = y1;
        for (int turn = 0; ; turn++) {
            set(x, y - 1, z, flat);
            for (int i = 1; i < side - 1; i++) {
                x += way[turn % 4][0];
                z += way[turn % 4][1];
                if (y > y2) return;
                set(x, y, z, stair(stairs, face[turn % 4]));
                clear(x, y + 1, z, x, y + 3, z);
                y++;
            }
            x += way[turn % 4][0];
            z += way[turn % 4][1];
            if (y > y2) return;
        }
    }

    /** Árbol: tronco que se tuerce y una copa redonda. Sin hojas si {@code leaves} es null. */
    public void tree(int x, int z, int high, int lean, String log, String leaves) {
        round.tube(x, 1, z, 0.6, x + lean, high, z, 0.5, of(log));
        if (leaves != null) {
            String kept = leaves + "[persistent=true]";
            round.ball(x + lean, high + 1, z, 3.3, 2.2, 3.3, 0, (a, b, c) -> chance(a, b, c) < 0.86 ? kept : null);
            round.tube(x + lean, high - 1, z, 0.5, x + lean, high + 1, z, 0.5, of(log));
            return;
        }
        for (int i = 0; i < 5; i++) {
            double a = i * 1.257 + x, up = high - 1 - i % 3;
            round.tube(x + lean * 0.7, up, z, 0.5, x + lean + Math.cos(a) * 2.6, up + 2 + i % 2, z + Math.sin(a) * 2.6, 0.5, of(log));
        }
    }
}
