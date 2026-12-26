package com.myhunterxh.worldgen.site;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Recorre un plano a pie desde fuera: dice si queda alguien metido en una pared, flotando o donde no se puede llegar. */
public final class SiteWalk {

    private static final String OPEN = "(.*carpet|.*_door|.*fence_gate|ladder|.*torch|.*banner|.*sign|.*rail|.*pressure_plate|.*button|water|cobweb"
            + "|short_grass|fern|dead_bush|poppy|allium|.*tulip|cornflower|.*sapling|vine|air|lily_pad|snow|tripwire.*)";
    private static final String LOW = "(.*fence|.*wall|.*pane|iron_bars|.*fence_gate)";

    private SiteWalk() {}

    public static long key(int x, int y, int z) { return (long) (x + 512) << 40 | (long) (y + 512) << 20 | z + 512; }

    private static String name(String block) {
        int props = block.indexOf('['), space = block.indexOf(':');
        return block.substring(space + 1, props < 0 ? block.length() : props);
    }

    private static boolean open(Map<Long, String> plan, int x, int y, int z) {
        String block = plan.get(key(x, y, z));
        if (block == null) return y > 0;
        String n = name(block);
        return n.endsWith("trapdoor") ? block.contains("open=true") : n.matches(OPEN);
    }

    private static boolean ladder(Map<Long, String> plan, int x, int y, int z) {
        String block = plan.get(key(x, y, z));
        return block != null && (name(block).equals("ladder") || name(block).equals("water"));
    }

    /** ¿Se puede estar de pie con los pies aquí? */
    private static boolean stands(Map<Long, String> plan, int x, int y, int z) {
        if (!open(plan, x, y, z) || !open(plan, x, y + 1, z)) return false;
        if (ladder(plan, x, y, z) || ladder(plan, x, y - 1, z)) return true;
        String under = plan.get(key(x, y - 1, z));
        return !open(plan, x, y - 1, z) && (under == null || !name(under).matches(LOW));
    }

    /** Todo sitio al que se llega andando, saltando un bloque o por una escala. */
    public static Set<Long> reached(Site site, Map<Long, String> plan) { return reached(site.reach + 1, plan); }

    private static Set<Long> reached(int far, Map<Long, String> plan) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> next = new ArrayDeque<>();
        for (int i = -far; i <= far; i++) for (int[] c : new int[][] {{i, -far}, {i, far}, {-far, i}, {far, i}}) {
            if (seen.add(key(c[0], 1, c[1]))) next.add(new int[] {c[0], 1, c[1]});
        }
        while (!next.isEmpty()) {
            int[] at = next.poll();
            int x = at[0], y = at[1], z = at[2];
            List<int[]> steps = new ArrayList<>();
            if (ladder(plan, x, y, z) || ladder(plan, x, y - 1, z)) {
                steps.add(new int[] {x, y + 1, z});
                steps.add(new int[] {x, y - 1, z});
            }
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], nz = z + d[1];
                if (Math.abs(nx) > far || Math.abs(nz) > far) continue;
                if (open(plan, x, y + 2, z)) steps.add(new int[] {nx, y + 1, nz});
                // Se cae hasta el primer suelo, si no hay más de tres bloques.
                for (int down = 0; down <= 3 && open(plan, nx, y - down, nz) && open(plan, nx, y - down + 1, nz); down++) {
                    if (stands(plan, nx, y - down, nz)) {
                        steps.add(new int[] {nx, y - down, nz});
                        break;
                    }
                }
            }
            for (int[] s : steps) if (stands(plan, s[0], s[1], s[2]) && seen.add(key(s[0], s[1], s[2]))) next.add(s);
        }
        return seen;
    }

    /** Lo que está mal colocado, en palabras. {@code people}: dónde pone el plano a su gente. */
    public static List<String> check(Site site, Map<Long, String> plan, List<int[]> people) { return check(site.id, site.reach, site.buried, site.hall, plan, people); }

    /** Lo mismo con cualquier otro plano que llegue hasta {@code reach}. */
    public static List<String> check(String id, int reach, boolean buried, int[] hall, Map<Long, String> plan, List<int[]> people) {
        List<String> wrong = new ArrayList<>();
        Set<Long> reached = buried ? null : reached(reach + 1, plan);
        for (int[] who : people) {
            String at = id + " " + who[0] + "," + who[1] + "," + who[2];
            if (!stands(plan, who[0], who[1], who[2])) wrong.add("Alguien no cabe o flota: " + at);
            else if (reached != null && !reached.contains(key(who[0], who[1], who[2]))) wrong.add("No se llega hasta alguien: " + at);
        }
        if (reached == null) return wrong;
        for (Map.Entry<Long, String> e : plan.entrySet()) {
            String n = name(e.getValue());
            if (!n.equals("chest") && !n.endsWith("mission_board") && !n.equals("nen_forge") && !n.equals("jenny_vault")) continue;
            int x = (int) (e.getKey() >> 40) - 512, y = (int) (e.getKey() >> 20 & 0xFFFFF) - 512, z = (int) (e.getKey() & 0xFFFFF) - 512;
            boolean near = false;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int h = -2; h <= 1; h++) near |= reached.contains(key(x + d[0], y + h, z + d[1]));
            if (!near) wrong.add("No se llega a " + n + ": " + id + " " + x + "," + y + "," + z);
        }
        if (hall != null) {
            int cx = (hall[0] + hall[3]) / 2, cz = (hall[2] + hall[5]) / 2, foot = hall[1] + 1;
            if (!reached.contains(key(cx, foot, cz))) wrong.add("No se llega al centro de la sala de " + id);
            for (int a = 0; a < 360; a += 15) for (double r : new double[] {2, 4.5, 6}) {
                int x = cx + (int) Math.round(Math.cos(Math.toRadians(a)) * r), z = cz + (int) Math.round(Math.sin(Math.toRadians(a)) * r);
                if (!stands(plan, x, foot, z)) wrong.add("Estorba en la pelea de " + id + ": " + x + "," + foot + "," + z);
            }
        }
        return wrong;
    }
}
