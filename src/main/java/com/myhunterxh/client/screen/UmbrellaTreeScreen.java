package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.HatsuTree;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.HatsuUpgrades;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.BuyUpgradePacket;
import com.myhunterxh.network.LearnUmbrellaNodePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Árbol de Hatsu estilo "skill-tree" (implementación propia). Pestañas por tipo accesible; cada tipo
 * lista sus <b>Hatsus-paraguas</b>. Al abrir uno desbloqueado se ve su <b>rejilla de nodos</b>: nodos de
 * técnica (◆) y nodos de mejora (✦) conectados por líneas, colocados por profundidad. Clic en un nodo
 * disponible para aprenderlo (técnica: requisitos del mentor) o comprarlo (mejora: puntos de habilidad).
 */
public class UmbrellaTreeScreen extends NenScreen {

    private static final int W = 340;
    private static final int H = 234;
    private static final int PANEL_BG = 0xF20C0A12;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;
    private static final int GREEN = 0xFF8FE6A0;
    private static final int RED = 0xFFE38A8A;
    private static final int LINE = 0xFF3A3A52;
    private static final int CYAN = 0xFF66CCFF;   // rama afín
    private static final int PURPLE = 0xFFB07CFF; // nodo de mejora
    private static final int WHITE = 0xFFFFFFFF;

    private static final int BOX_W = 58;
    private static final int BOX_H = 20;
    private static final int ROW_H = 32;

    private final List<NenType> tabs = new ArrayList<>();
    private int tab = 0;
    private String openUmbrellaId = null; // null = vista general; si no, rejilla del paraguas
    private int panY = 0; // desplazamiento vertical de la rejilla (scroll)

    public UmbrellaTreeScreen() {
        super(Component.translatable("screen.myhunterxh.hatsu_tree"));
    }

    @Override
    protected void init() {
        tabs.clear();
        INenCapability cap = ClientNenData.localPlayer();
        NenType playerType = cap != null ? cap.getNenType() : NenType.UNKNOWN;
        tabs.addAll(HatsuTree.accessibleTypes(playerType));
        if (tab >= tabs.size()) tab = 0;
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    /** Un nodo colocado en la rejilla (centro cx,cy). */
    private record Placed(String id, boolean isTech, String techId,
                          HatsuUpgrades.Upgrade up, String parentId, int cx, int cy) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();
        g.fill(l, t, l + W, t + H, PANEL_BG);
        g.fill(l, t, l + W, t + 18, HEADER_BG);

        INenCapability cap = ClientNenData.localPlayer();
        NenType type = tabs.isEmpty() ? NenType.UNKNOWN : tabs.get(tab);

        if (openUmbrellaId == null) {
            g.drawString(this.font, Component.literal("Árbol de Hatsu"), l + 8, t + 5, GOLD, false);
            if (cap != null && cap.getCustomHatsuSlots() > 0) {
                String cr = "Creador »";
                g.drawString(this.font, Component.literal(cr), l + W - this.font.width(cr) - 8, t + 5, GOLD, false);
            }
            renderTabs(g, l, t);
            renderOverview(g, cap, type, l, t);
        } else {
            HatsuUmbrellas.Umbrella u = HatsuUmbrellas.byId(openUmbrellaId);
            g.drawString(this.font, Component.literal("‹ Volver"), l + 8, t + 5, TEXT, false);
            if (u != null) {
                String dn = Component.translatable(u.nameKey()).getString();
                g.drawString(this.font, Component.literal(dn),
                        l + W / 2 - this.font.width(dn) / 2, t + 5,
                        0xFF000000 | u.type().getColor(), false);
                if (cap != null) {
                    String pts = "Pts " + HatsuUpgrades.pointsAvailable(cap) + "/" + HatsuUpgrades.pointsTotal(cap);
                    g.drawString(this.font, Component.literal(pts), l + W - this.font.width(pts) - 8, t + 5, GOLD, false);
                }
                renderGrid(g, cap, u, mouseX, mouseY);
            }
        }
    }

    private void renderTabs(GuiGraphics g, int l, int t) {
        if (tabs.isEmpty()) return;
        int tw = (W - 12) / tabs.size();
        for (int i = 0; i < tabs.size(); i++) {
            int x = l + 6 + i * tw;
            boolean sel = i == tab;
            g.fill(x, t + 20, x + tw - 2, t + 34, sel ? CELL_SEL : CELL_BG);
            String name = tabs.get(i).name();
            g.drawString(this.font, Component.literal(name), x + 4, t + 24, sel ? GOLD : DIM, false);
        }
    }

    private void renderOverview(GuiGraphics g, INenCapability cap, NenType type, int l, int t) {
        List<HatsuUmbrellas.Umbrella> ums = HatsuUmbrellas.forType(type);
        int y = t + 42;
        for (HatsuUmbrellas.Umbrella u : ums) {
            boolean unlocked = cap != null && cap.hasUnlockedUmbrella(u.id());
            g.fill(l + 8, y, l + W - 8, y + 30, CELL_BG);
            g.drawString(this.font, Component.translatable(u.nameKey()), l + 14, y + 4,
                    unlocked ? (0xFF000000 | u.type().getColor()) : DIM, false);
            int learned = 0;
            for (HatsuUmbrellas.Node n : u.nodes()) if (cap != null && cap.hasLearnedHatsu(n.techniqueId())) learned++;
            String sub = unlocked
                    ? ("Mentor: " + u.mentorId() + "  ·  " + learned + "/" + u.nodes().size() + " técnicas")
                    : ("Bloqueado — habla con " + u.mentorId() + " para desbloquearlo");
            g.drawString(this.font, Component.literal(sub), l + 14, y + 17,
                    unlocked ? TEXT : RED, false);
            y += 34;
        }
        if (ums.isEmpty()) {
            g.drawString(this.font, Component.literal("Sin paraguas para este tipo."), l + 14, y, DIM, false);
        }
    }

    // ── Rejilla de nodos ─────────────────────────────────────────────────────────

    /**
     * Coloca los nodos en un árbol "tidy": cada nodo cuelga bajo su padre (las hojas ocupan columnas
     * consecutivas y los padres se centran sobre sus hijos). Así la cadena de mejoras queda en su propia
     * columna vertical y las ramas de técnica no se cruzan ni se solapan.
     */
    private List<Placed> computePlaced(HatsuUmbrellas.Umbrella u) {
        int l = left(), t = top();
        Map<String, String> parent = new HashMap<>();
        Map<String, Boolean> isTech = new HashMap<>();
        List<String> order = new ArrayList<>();
        for (HatsuUmbrellas.Node n : u.nodes()) {
            parent.put(n.techniqueId(), n.isRoot() ? "" : n.parentTechniqueId());
            isTech.put(n.techniqueId(), Boolean.TRUE);
            order.add(n.techniqueId());
        }
        for (HatsuUpgrades.Upgrade up : HatsuUpgrades.forUmbrella(u.id())) {
            parent.put(up.id(), up.parentId());
            isTech.put(up.id(), Boolean.FALSE);
            order.add(up.id());
        }
        // Hijos en orden de inserción (técnicas primero, luego la cadena de mejoras).
        Map<String, List<String>> children = new HashMap<>();
        for (String id : order) children.put(id, new ArrayList<>());
        List<String> roots = new ArrayList<>();
        for (String id : order) {
            String p = parent.get(id);
            if (p != null && !p.isEmpty() && children.containsKey(p)) children.get(p).add(id);
            else roots.add(id);
        }
        // Asigna columnas: hojas consecutivas, padres centrados sobre sus hijos.
        Map<String, Double> slot = new HashMap<>();
        int[] next = {0};
        for (String r : roots) assignSlot(r, children, slot, next);
        int totalLeaves = Math.max(1, next[0]);
        double colW = (W - 16.0) / totalLeaves;
        int contentTop = t + 30;

        List<Placed> out = new ArrayList<>();
        for (String id : order) {
            int d = depthOf(id, parent);
            double s = slot.getOrDefault(id, 0.0);
            int cx = l + 8 + (int) Math.round(s * colW + colW / 2.0);
            int cy = contentTop + d * ROW_H + BOX_H / 2 + panY;
            boolean tech = isTech.getOrDefault(id, Boolean.FALSE);
            out.add(new Placed(id, tech, tech ? id : null, tech ? null : HatsuUpgrades.byId(id),
                    parent.getOrDefault(id, ""), cx, cy));
        }
        return out;
    }

    /** DFS que asigna a cada hoja una columna consecutiva y a cada padre la media de sus hijos. */
    private void assignSlot(String id, Map<String, List<String>> children, Map<String, Double> slot, int[] next) {
        if (slot.containsKey(id)) return; // protección ante ciclos
        List<String> ch = children.get(id);
        if (ch == null || ch.isEmpty()) {
            slot.put(id, (double) next[0]);
            next[0]++;
            return;
        }
        slot.put(id, 0.0); // marca para evitar ciclos
        double sum = 0;
        for (String c : ch) {
            assignSlot(c, children, slot, next);
            sum += slot.getOrDefault(c, 0.0);
        }
        slot.put(id, sum / ch.size());
    }

    private static int depthOf(String id, Map<String, String> parent) {
        int d = 0;
        String cur = id;
        for (int i = 0; i < 16; i++) {
            String p = parent.get(cur);
            if (p == null || p.isEmpty()) break;
            d++;
            cur = p;
        }
        return d;
    }

    /** Profundidad máxima (nº de filas − 1) del árbol del paraguas, para acotar el scroll. */
    private int maxDepthOf(HatsuUmbrellas.Umbrella u) {
        Map<String, String> parent = new HashMap<>();
        for (HatsuUmbrellas.Node n : u.nodes()) parent.put(n.techniqueId(), n.isRoot() ? "" : n.parentTechniqueId());
        for (HatsuUpgrades.Upgrade up : HatsuUpgrades.forUmbrella(u.id())) parent.put(up.id(), up.parentId());
        int max = 0;
        for (String id : parent.keySet()) max = Math.max(max, depthOf(id, parent));
        return max;
    }

    /** Scroll máximo (px) para que la última fila quede visible dentro del panel. */
    private int maxScroll(HatsuUmbrellas.Umbrella u) {
        int contentBottom = 30 + maxDepthOf(u) * ROW_H + BOX_H + 6;
        int visibleH = H - 28 - 6; // entre la cabecera y el borde inferior
        return Math.max(0, contentBottom - visibleH);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (openUmbrellaId != null) {
            HatsuUmbrellas.Umbrella u = HatsuUmbrellas.byId(openUmbrellaId);
            if (u != null) {
                int max = maxScroll(u);
                panY = (int) Math.max(-max, Math.min(0, panY + dy * 14));
                return true;
            }
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    private void renderGrid(GuiGraphics g, INenCapability cap, HatsuUmbrellas.Umbrella u, int mouseX, int mouseY) {
        int l = left(), t = top();
        List<Placed> placed = computePlaced(u);
        Map<String, Placed> byId = new HashMap<>();
        for (Placed p : placed) byId.put(p.id(), p);

        // Recorta el dibujo a la zona de contenido (el scroll no debe pintar sobre la cabecera).
        g.enableScissor(l, t + 28, l + W, t + H - 2);
        for (Placed p : placed) {
            Placed par = byId.get(p.parentId());
            if (par == null) continue;
            int y0 = par.cy() + BOX_H / 2;
            int y1 = p.cy() - BOX_H / 2;
            int xa = Math.min(par.cx(), p.cx()), xb = Math.max(par.cx(), p.cx());
            g.fill(xa, y0, xb + 1, y0 + 1, LINE);
            g.fill(p.cx(), y0, p.cx() + 1, y1, LINE);
        }
        Placed hover = null;
        for (Placed p : placed) {
            int x0 = p.cx() - BOX_W / 2, y0 = p.cy() - BOX_H / 2;
            boolean owned, available, affine = false;
            String label, icon;
            int iconColor;
            if (p.isTech()) {
                owned = cap.hasLearnedHatsu(p.techId());
                available = !owned && HatsuUmbrellas.clientAvailable(cap, u, nodeFor(u, p.techId()));
                affine = HatsuUmbrellas.forTechnique(p.techId()) != u;
                HatsuTechnique tech = HatsuRegistry.get(p.techId());
                label = tech != null ? Component.translatable(tech.nameKey()).getString() : p.techId();
                icon = affine ? "✧" : "◆";
                iconColor = affine ? CYAN : GOLD;
            } else {
                owned = cap.hasLearnedUpgrade(p.id());
                available = !owned && HatsuUpgrades.canBuy(cap, p.up());
                label = p.up() != null ? p.up().label() : p.id();
                icon = "✦";
                iconColor = PURPLE;
            }
            boolean hovered = mouseX >= x0 && mouseX < x0 + BOX_W && mouseY >= y0 && mouseY < y0 + BOX_H;
            if (hovered) hover = p;
            int border = hovered ? WHITE : (owned ? GREEN : (available ? GOLD : DIM));
            int bg = owned ? CELL_SEL : CELL_BG;
            g.fill(x0, y0, x0 + BOX_W, y0 + BOX_H, bg);
            g.fill(x0, y0, x0 + BOX_W, y0 + 1, border);
            g.fill(x0, y0 + BOX_H - 1, x0 + BOX_W, y0 + BOX_H, border);
            g.fill(x0, y0, x0 + 1, y0 + BOX_H, border);
            g.fill(x0 + BOX_W - 1, y0, x0 + BOX_W, y0 + BOX_H, border);
            g.drawString(this.font, Component.literal(icon), x0 + 3, y0 + 6, iconColor, false);
            g.drawString(this.font, Component.literal(clip(label, BOX_W - 14)), x0 + 11, y0 + 6,
                    owned ? GREEN : (available ? TEXT : DIM), false);
        }
        g.disableScissor();

        // Resumen de bonus acumulados del paraguas (bajo el título).
        g.drawString(this.font, Component.literal(bonusSummary(cap, u)), l + 8, t + 19, TEXT, false);

        // Tooltip del nodo bajo el cursor.
        if (hover != null) {
            g.renderComponentTooltip(this.font, tooltipLines(cap, u, hover), mouseX, mouseY);
        }
    }

    private HatsuUmbrellas.Node nodeFor(HatsuUmbrellas.Umbrella u, String techId) {
        for (HatsuUmbrellas.Node n : u.nodes()) if (n.techniqueId().equals(techId)) return n;
        return u.nodes().get(0);
    }

    /** Líneas del tooltip del nodo bajo el cursor (nombre, efecto/requisitos y bonus acumulado). */
    private List<Component> tooltipLines(INenCapability cap, HatsuUmbrellas.Umbrella u, Placed p) {
        List<Component> out = new ArrayList<>();
        if (p.isTech()) {
            HatsuTechnique tech = HatsuRegistry.get(p.techId());
            String name = tech != null ? Component.translatable(tech.nameKey()).getString() : p.techId();
            boolean affine = HatsuUmbrellas.forTechnique(p.techId()) != u;
            out.add(Component.literal((affine ? "§b✧ " : "§6◆ ") + name));
            if (tech != null) out.add(Component.literal("§7").append(Component.translatable(tech.descKey())));
            HatsuUmbrellas.Node n = nodeFor(u, p.techId());
            if (cap.hasLearnedHatsu(p.techId())) {
                out.add(Component.literal("§aAprendida"));
            } else if (n.isRoot()) {
                out.add(Component.literal("§eRaíz — clic para aprender"));
            } else {
                HatsuUmbrellas.Requirement r = HatsuUmbrellas.requirementFor(n);
                if (affine) out.add(Component.literal("§dRama afín (de otro mentor del tipo)"));
                out.add(Component.literal("§7Usos de la previa ≥ §f" + r.parentUses()));
                out.add(Component.literal("§7Materiales: §f" + r.nenGems() + " Gema(s)"
                        + (r.starFragments() > 0 ? " + " + r.starFragments() + " Fragmento(s)" : "")));
                out.add(Component.literal("§7Lealtad con el mentor ≥ §f" + r.loyalty()));
                out.add(Component.literal("§7Rango de Cazador ≥ §f" + r.minRank().name()));
                boolean av = HatsuUmbrellas.clientAvailable(cap, u, n);
                out.add(Component.literal(av ? "§a▸ clic para aprender" : "§cRequisitos no cumplidos"));
            }
        } else {
            HatsuUpgrades.Upgrade up = p.up();
            out.add(Component.literal("§5✦ " + up.label()));
            out.add(Component.literal("§f" + effectText(up)));
            if (cap.hasLearnedUpgrade(up.id())) {
                out.add(Component.literal("§aActiva"));
            } else {
                out.add(Component.literal("§7Cuesta §b" + up.cost() + " pts §7(tienes "
                        + HatsuUpgrades.pointsAvailable(cap) + ")"));
                out.add(Component.literal(HatsuUpgrades.canBuy(cap, up)
                        ? "§a▸ clic para comprar" : "§cAún no disponible"));
            }
        }
        out.add(Component.literal("§8" + bonusSummary(cap, u)));
        return out;
    }

    private static String effectText(HatsuUpgrades.Upgrade up) {
        String scope = up.targetTech().isEmpty() ? "" : " (solo esa técnica)";
        return switch (up.kind()) {
            case DAMAGE -> "+" + pct(up.magnitude()) + " daño" + scope;
            case AURA -> "-" + pct(up.magnitude()) + " coste de aura";
            case COOLDOWN -> "-" + pct(up.magnitude()) + " cooldown";
            case MAX_AURA -> "+" + Math.round(up.magnitude()) + " aura máx (global)";
            case REGEN -> "+" + pct(up.magnitude()) + " regen de aura (global)";
        };
    }

    /** Resumen de los bonus acumulados (mejoras compradas) del paraguas. */
    private String bonusSummary(INenCapability cap, HatsuUmbrellas.Umbrella u) {
        float dmg = 0, aura = 0, cd = 0;
        for (HatsuUpgrades.Upgrade up : HatsuUpgrades.forUmbrella(u.id())) {
            if (!cap.hasLearnedUpgrade(up.id())) continue;
            if (!up.targetTech().isEmpty()) continue; // las de técnica específica no van al agregado
            switch (up.kind()) {
                case DAMAGE -> dmg += up.magnitude();
                case AURA -> aura += up.magnitude();
                case COOLDOWN -> cd += up.magnitude();
                default -> { }
            }
        }
        return "Bonus: +" + pct(dmg) + " daño · -" + pct(aura) + " aura · -" + pct(cd) + " cd";
    }

    private static String pct(float f) { return Math.round(f * 100) + "%"; }

    private String clip(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (this.font.width(b.toString() + s.charAt(i) + "…") > maxW) break;
            b.append(s.charAt(i));
        }
        return b + "…";
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();

        if (openUmbrellaId != null && my >= t && my < t + 18 && mx >= l && mx < l + 70) {
            openUmbrellaId = null;
            panY = 0;
            return true;
        }

        if (openUmbrellaId == null) {
            // Acceso al Creador de Hatsus (発) desde la cabecera del árbol, si está desbloqueado.
            INenCapability lc = ClientNenData.localPlayer();
            if (lc != null && lc.getCustomHatsuSlots() > 0 && my >= t && my < t + 18) {
                int crX = l + W - this.font.width("Creador »") - 8;
                if (mx >= crX && mx < crX + this.font.width("Creador »")) {
                    net.minecraft.client.Minecraft.getInstance().setScreen(new HatsuCreatorScreen());
                    return true;
                }
            }
            if (!tabs.isEmpty() && my >= t + 20 && my < t + 34) {
                int tw = (W - 12) / tabs.size();
                for (int i = 0; i < tabs.size(); i++) {
                    int x = l + 6 + i * tw;
                    if (mx >= x && mx < x + tw - 2) { tab = i; return true; }
                }
            }
            INenCapability cap = ClientNenData.localPlayer();
            NenType type = tabs.isEmpty() ? NenType.UNKNOWN : tabs.get(tab);
            List<HatsuUmbrellas.Umbrella> ums = HatsuUmbrellas.forType(type);
            int y = t + 42;
            for (HatsuUmbrellas.Umbrella u : ums) {
                if (mx >= l + 8 && mx < l + W - 8 && my >= y && my < y + 30) {
                    if (cap != null && cap.hasUnlockedUmbrella(u.id())) { openUmbrellaId = u.id(); panY = 0; }
                    return true;
                }
                y += 34;
            }
        } else {
            HatsuUmbrellas.Umbrella u = HatsuUmbrellas.byId(openUmbrellaId);
            INenCapability cap = ClientNenData.localPlayer();
            if (u != null && cap != null) {
                for (Placed p : computePlaced(u)) {
                    int x0 = p.cx() - BOX_W / 2, y0 = p.cy() - BOX_H / 2;
                    if (mx >= x0 && mx < x0 + BOX_W && my >= y0 && my < y0 + BOX_H) {
                        if (p.isTech()) {
                            if (!cap.hasLearnedHatsu(p.techId())
                                    && HatsuUmbrellas.clientAvailable(cap, u, nodeFor(u, p.techId()))) {
                                PacketDistributor.sendToServer(new LearnUmbrellaNodePacket(u.id(), p.techId()));
                            }
                        } else if (!cap.hasLearnedUpgrade(p.id()) && HatsuUpgrades.canBuy(cap, p.up())) {
                            PacketDistributor.sendToServer(new BuyUpgradePacket(p.id()));
                        }
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
