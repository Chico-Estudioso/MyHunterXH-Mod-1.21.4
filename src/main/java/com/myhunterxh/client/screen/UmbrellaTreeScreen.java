package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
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

    private static final int W = 380;
    private static final int H = 246;
    private static final int PANEL_BG = 0xF20C0A12;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;
    private static final int GREEN = 0xFF8FE6A0;
    private static final int RED = 0xFFE38A8A;
    private static final int LINE = 0xFF4A4A68;
    private static final int CYAN = 0xFF66CCFF;   // rama afín
    private static final int PURPLE = 0xFFB07CFF; // nodo de mejora
    private static final int WHITE = 0xFFFFFFFF;
    // Fondo del nodo por tipo (para distinguir de un vistazo técnica / afín / mejora).
    private static final int TECH_BG   = 0xFF16203A; // técnica nativa (azulado)
    private static final int AFFINE_BG = 0xFF123049; // técnica afín (cian oscuro)
    private static final int UP_BG     = 0xFF261A38; // mejora (morado oscuro)

    private static final int BOX_W = 76;
    private static final int BOX_H = 22;
    private static final int ROW_H = 36;
    /** Y (relativo a top()) donde empieza la lista de paraguas en la vista general (bajo el héroe 3D). */
    private static final int OVERVIEW_TOP = 104;
    private static final int OVERVIEW_STRIDE = 34;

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
        this.renderBackground(g, mouseX, mouseY, partialTick); // fondo opaco de NenScreen (sin desenfoque)
        super.render(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();
        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, 0xFFB8860B); // marco dorado (coherencia con la Tarjeta)
        g.fill(l, t, l + W, t + H, PANEL_BG);
        g.fill(l, t, l + W, t + 18, HEADER_BG);

        INenCapability cap = ClientNenData.localPlayer();
        NenType type = tabs.isEmpty() ? NenType.UNKNOWN : tabs.get(tab);

        if (openUmbrellaId == null) {
            drawBackChip(g, l + 6, t + 4, mouseX, mouseY, "‹ Volver");
            g.drawCenteredString(this.font, Component.literal("Árbol de Hatsu"), l + W / 2, t + 5, GOLD);
            boolean open = cap != null && cap.getCustomHatsuSlots() > 0;
            Component creator = creatorLabel(open);
            g.drawString(this.font, creator, l + W - this.font.width(creator) - 8, t + 5, open ? GOLD : 0xFF7A7A88, false);
            renderTabs(g, l, t);
            renderOverview(g, cap, type, l, t, mouseX, mouseY);
            if (!open && overCreator(mouseX, mouseY, false)) {
                g.renderTooltip(this.font, this.font.split(
                        Component.translatable("hatsu.myhunterxh.custom.creator_closed"), 190), mouseX, mouseY);
            }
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

    private static Component creatorLabel(boolean open) {
        return Component.translatable(open ? "screen.myhunterxh.tree.creator" : "screen.myhunterxh.tree.creator_closed");
    }

    private boolean overCreator(double mx, double my, boolean open) {
        int right = left() + W - 8;
        return my >= top() && my < top() + 18 && mx >= right - this.font.width(creatorLabel(open)) && mx < right;
    }

    private void renderTabs(GuiGraphics g, int l, int t) {
        if (tabs.isEmpty()) return;
        int tw = (W - 12) / tabs.size();
        for (int i = 0; i < tabs.size(); i++) {
            int x = l + 6 + i * tw;
            boolean sel = i == tab;
            int typeCol = 0xFF000000 | (tabs.get(i).getColor() & 0xFFFFFF);
            g.fill(x, t + 20, x + tw - 2, t + 34, sel ? CELL_SEL : CELL_BG);
            // Subrayado del color del tipo (marcado en la pestaña activa).
            g.fill(x, t + 33, x + tw - 2, t + 34, sel ? typeCol : (typeCol & 0x66FFFFFF));
            String name = tabs.get(i).getDisplayName();
            g.drawString(this.font, Component.literal(name), x + 4, t + 24, sel ? typeCol : DIM, false);
        }
    }

    /**
     * Banda de "héroe" de la vista general: retrato 3D del propio jugador + su tipo de Nen (color),
     * rango y puntos de habilidad. Da profundidad 3D a la pantalla apoyándose en el fondo opaco de
     * {@link NenScreen}. Si el 3D falla, se cae a un orbe 2D del color del tipo (nunca crashea).
     */
    private void renderHero(GuiGraphics g, INenCapability cap, NenType type, int l, int t, int mouseX, int mouseY) {
        int bandTop = t + 38, bandBot = t + OVERVIEW_TOP - 6;
        g.fill(l + 8, bandTop, l + W - 8, bandBot, 0xFF0E1120);
        g.fill(l + 8, bandTop, l + W - 8, bandTop + 1, 0x33FFD23C);
        int typeCol = 0xFF000000 | (type.getColor() & 0xFFFFFF);
        int portraitX = l + 44, feetY = bandBot - 4;
        // Retrato 3D que sigue al ratón (mouseX/mouseY crudos, como el helper de inventario de vanilla);
        // escala contenida para caber en la banda (~alto 1.9×escala). Reserva 2D (orbe) si el 3D falla.
        boolean ok = NenUI.playerModel(g, portraitX, feetY, 28, (float) mouseX, (float) mouseY);
        if (!ok) {
            NenUI.glow(g, portraitX, (bandTop + bandBot) / 2, 20, type.getColor(), 90, 4);
            NenUI.orbGauge(g, portraitX, (bandTop + bandBot) / 2, 14, 1.0F, NenUI.auraGradient(type), 0xFF1A1A2A);
        }
        // Orbe del tipo de Nen junto al retrato (identidad visual del árbol).
        int orbX = l + 84, orbY = (bandTop + bandBot) / 2;
        NenUI.glow(g, orbX, orbY, 12, type.getColor(), 70, 3);
        NenUI.orbGauge(g, orbX, orbY, 9, cap != null && cap.getMaxAura() > 0
                ? Math.min(1f, cap.getCurrentAura() / cap.getMaxAura()) : 1f,
                NenUI.auraGradient(type), 0xFF14141F);
        // Texto identidad a la derecha.
        int tx = l + 104, ty = bandTop + 6;
        String name = net.minecraft.client.Minecraft.getInstance().player.getGameProfile().getName();
        g.drawString(this.font, Component.literal("§f" + name), tx, ty, TEXT, false); ty += 12;
        g.drawString(this.font, Component.literal("Tipo: "), tx, ty, DIM, false);
        g.drawString(this.font, Component.literal(type.getDisplayName()), tx + this.font.width("Tipo: "), ty, typeCol, false);
        ty += 12;
        if (cap != null) {
            g.drawString(this.font, Component.literal("Rango: §6" + cap.getHunterRank().getDisplayName()), tx, ty, TEXT, false);
            ty += 12;
            g.drawString(this.font, Component.literal("Puntos: §b" + HatsuUpgrades.pointsAvailable(cap)
                    + "§7/" + HatsuUpgrades.pointsTotal(cap)), tx, ty, TEXT, false);
        }
    }

    private void renderOverview(GuiGraphics g, INenCapability cap, NenType type, int l, int t, int mouseX, int mouseY) {
        renderHero(g, cap, type, l, t, mouseX, mouseY);
        List<HatsuUmbrellas.Umbrella> ums = HatsuUmbrellas.forType(type);
        int y = t + OVERVIEW_TOP;
        for (HatsuUmbrellas.Umbrella u : ums) {
            if (y + 30 > t + H - 6) break;
            boolean unlocked = cap != null && cap.hasUnlockedUmbrella(u.id());
            boolean hover = mouseX >= l + 8 && mouseX < l + W - 8 && mouseY >= y && mouseY < y + 30;
            g.fill(l + 8, y, l + W - 8, y + 30, hover && unlocked ? CELL_SEL : CELL_BG);
            g.fill(l + 8, y, l + 9, y + 30, unlocked ? (0xFF000000 | u.type().getColor()) : DIM); // acento lateral
            g.drawString(this.font, Component.translatable(u.nameKey()), l + 16, y + 4,
                    unlocked ? (0xFF000000 | u.type().getColor()) : DIM, false);
            int learned = 0;
            for (HatsuUmbrellas.Node n : u.nodes()) if (cap != null && cap.hasLearnedHatsu(n.techniqueId())) learned++;
            String sub = unlocked
                    ? ("Mentor: " + MissionBoardScreen.foe(u.mentorId()) + "  ·  " + learned + "/" + u.nodes().size() + " técnicas  ·  abrir »")
                    : ("Bloqueado — habla con " + MissionBoardScreen.foe(u.mentorId()) + " para desbloquearlo");
            g.drawString(this.font, Component.literal(sub), l + 16, y + 17,
                    unlocked ? TEXT : RED, false);
            y += OVERVIEW_STRIDE;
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
        int visibleH = H - 28 - 16; // entre la cabecera y la franja de leyenda inferior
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

        // Recorta el dibujo a la zona de contenido (entre la cabecera y la franja de leyenda inferior).
        g.enableScissor(l, t + 28, l + W, t + H - 16);
        for (Placed p : placed) {
            Placed par = byId.get(p.parentId());
            if (par == null) continue;
            // Conector en L coloreado según el tipo del hijo (mejora=morado, afín=cian, técnica=gris):
            // deja claro de un vistazo qué cuelga de qué.
            int lineCol = !p.isTech() ? 0xFF5A3F80
                    : (HatsuUmbrellas.forTechnique(p.techId()) != u ? 0xFF2F5E7A : LINE);
            int y0 = par.cy() + BOX_H / 2;
            int y1 = p.cy() - BOX_H / 2;
            int xa = Math.min(par.cx(), p.cx()), xb = Math.max(par.cx(), p.cx());
            // Segmento vertical desde el padre hasta la fila del hijo, luego horizontal hasta el hijo (codo).
            int mid = y1; // baja recto por la columna del padre y gira a la altura del hijo
            g.fill(par.cx(), y0, par.cx() + 1, mid + 1, lineCol);
            g.fill(xa, mid, xb + 1, mid + 1, lineCol);
        }
        Placed hover = null;
        for (Placed p : placed) {
            int x0 = p.cx() - BOX_W / 2, y0 = p.cy() - BOX_H / 2;
            boolean owned, available, affine = false;
            HatsuTechnique nodeTech = null;
            String label, icon;
            int iconColor;
            if (p.isTech()) {
                owned = cap.hasLearnedHatsu(p.techId());
                available = !owned && HatsuUmbrellas.clientAvailable(cap, u, nodeFor(u, p.techId()));
                affine = HatsuUmbrellas.forTechnique(p.techId()) != u;
                HatsuTechnique tech = HatsuRegistry.get(p.techId());
                nodeTech = tech;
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
            // Fondo del nodo por tipo (técnica / afín / mejora) para distinguirlos de un vistazo.
            int bg = owned ? CELL_SEL : (!p.isTech() ? UP_BG : (affine ? AFFINE_BG : TECH_BG));
            g.fill(x0, y0, x0 + BOX_W, y0 + BOX_H, bg);
            g.fill(x0, y0, x0 + BOX_W, y0 + 1, border);
            g.fill(x0, y0 + BOX_H - 1, x0 + BOX_W, y0 + BOX_H, border);
            g.fill(x0, y0, x0 + 1, y0 + BOX_H, border);
            g.fill(x0 + BOX_W - 1, y0, x0 + BOX_W, y0 + BOX_H, border);
            int textX = 11;
            if (nodeTech != null) {
                // Técnica: su icono. El borde derecho conserva el color de "propia" o "afín".
                com.myhunterxh.client.ui.HatsuIcons.draw(g, nodeTech, x0 + 2, y0 + 3);
                if (!owned && !available) g.fill(x0 + 2, y0 + 3, x0 + 18, y0 + 19, 0xA0101018);
                g.fill(x0 + BOX_W - 3, y0 + 1, x0 + BOX_W - 1, y0 + BOX_H - 1, iconColor);
                textX = 20;
            } else {
                g.drawString(this.font, Component.literal(icon), x0 + 3, y0 + 6, iconColor, false);
            }
            g.drawString(this.font, Component.literal(clip(label, BOX_W - textX - 4)), x0 + textX, y0 + 6,
                    owned ? GREEN : (available ? TEXT : DIM), false);
        }
        g.disableScissor();

        // Barra de desplazamiento (solo si el árbol no cabe entero): indica que hay más abajo.
        int max = maxScroll(u);
        if (max > 0) {
            int trackTop = t + 30, trackBot = t + H - 18, trackH = trackBot - trackTop;
            g.fill(l + W - 4, trackTop, l + W - 2, trackBot, 0xFF20202C);
            float frac = (float) (-panY) / max; // 0 = arriba del todo, 1 = abajo del todo
            int thumbH = Math.max(14, trackH / 3);
            int thumbY = trackTop + (int) ((trackH - thumbH) * Math.max(0f, Math.min(1f, frac)));
            g.fill(l + W - 4, thumbY, l + W - 2, thumbY + thumbH, GOLD);
        }

        // Resumen de bonus acumulados del paraguas (bajo el título).
        g.drawString(this.font, Component.literal(bonusSummary(cap, u)), l + 8, t + 19, TEXT, false);

        // Franja de leyenda inferior (qué es cada nodo): opaca para no mezclarse con los nodos.
        g.fill(l + 1, t + H - 15, l + W - 1, t + H - 1, PANEL_BG);
        g.fill(l + 6, t + H - 15, l + W - 6, t + H - 14, 0x22FFFFFF);
        int ly = t + H - 11;
        g.drawString(this.font, Component.literal("§6◆ §7técnica"), l + 10, ly, DIM, false);
        g.drawString(this.font, Component.literal("§b✧ §7afín"), l + 92, ly, DIM, false);
        g.drawString(this.font, Component.literal("§5✦ §7mejora"), l + 152, ly, DIM, false);
        g.drawString(this.font, Component.literal("§8rueda: desplazar"), l + 230, ly, DIM, false);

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
            // Volver al Loadout (tecla H) desde la vista general del árbol.
            if (inBackChip(mx, my, l + 6, t + 4, "‹ Volver")) {
                net.minecraft.client.Minecraft.getInstance().setScreen(new HatsuLoadoutScreen());
                return true;
            }
            // Acceso al Creador de Hatsus (発) desde la cabecera del árbol, si está desbloqueado.
            INenCapability lc = ClientNenData.localPlayer();
            if (lc != null && lc.getCustomHatsuSlots() > 0 && overCreator(mx, my, true)) {
                net.minecraft.client.Minecraft.getInstance().setScreen(new HatsuCreatorScreen());
                return true;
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
            int y = t + OVERVIEW_TOP;
            for (HatsuUmbrellas.Umbrella u : ums) {
                if (y + 30 > t + H - 6) break;
                if (mx >= l + 8 && mx < l + W - 8 && my >= y && my < y + 30) {
                    if (cap != null && cap.hasUnlockedUmbrella(u.id())) { openUmbrellaId = u.id(); panY = 0; }
                    return true;
                }
                y += OVERVIEW_STRIDE;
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
