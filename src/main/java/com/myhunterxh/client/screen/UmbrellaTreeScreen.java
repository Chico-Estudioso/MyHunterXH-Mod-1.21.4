package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.HatsuTree;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.LearnUmbrellaNodePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Árbol de Hatsu anidado (rework): pestañas por tipo accesible; cada tipo lista sus <b>Hatsus-paraguas</b>
 * (uno por mentor). Al abrir un paraguas desbloqueado se entra en su <b>sub-árbol</b> (técnica raíz +
 * ramas que escalan), con el estado de cada nodo y sus requisitos. Clic en una rama disponible para
 * aprenderla (el servidor valida lealtad, materiales y aura).
 */
public class UmbrellaTreeScreen extends Screen {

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

    private final List<NenType> tabs = new ArrayList<>();
    private int tab = 0;
    private String openUmbrellaId = null; // null = vista general; si no, sub-árbol abierto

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
                renderDetail(g, cap, u, l, t);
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

    private void renderDetail(GuiGraphics g, INenCapability cap, HatsuUmbrellas.Umbrella u, int l, int t) {
        int y = t + 24;
        for (HatsuUmbrellas.Node n : u.nodes()) {
            HatsuTechnique tech = HatsuRegistry.get(n.techniqueId());
            if (tech == null) continue;
            HatsuUmbrellas.Requirement req = HatsuUmbrellas.requirementFor(n);
            boolean learned = cap != null && cap.hasLearnedHatsu(n.techniqueId());
            boolean available = cap != null && HatsuUmbrellas.clientAvailable(cap, u, n);
            boolean affine = HatsuUmbrellas.forTechnique(n.techniqueId()) != u;
            g.fill(l + 8, y, l + W - 8, y + 32, learned ? CELL_SEL : CELL_BG);

            int nameColor = learned ? GREEN : (available ? TEXT : DIM);
            String prefix = n.isRoot() ? "◆ " : (affine ? "✧ " : "└ ");
            g.drawString(this.font, Component.literal(prefix).append(Component.translatable(tech.nameKey())),
                    l + 14, y + 4, nameColor, false);

            String reqStr;
            if (learned) {
                reqStr = "§aAprendida";
            } else if (n.isRoot()) {
                reqStr = "Raíz — clic para aprender";
            } else {
                reqStr = (affine ? "Afín · " : "") + "Usos≥" + req.parentUses() + " · " + req.nenGems() + "G"
                        + (req.starFragments() > 0 ? "+" + req.starFragments() + "F" : "")
                        + " · Lealtad≥" + req.loyalty() + " · " + req.minRank().name();
            }
            g.drawString(this.font, Component.literal(reqStr), l + 14, y + 18,
                    learned ? GREEN : (available ? GOLD : DIM), false);
            y += 36;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();

        // Cabecera: volver (en detalle) — zona izquierda del header.
        if (openUmbrellaId != null && my >= t && my < t + 18 && mx >= l && mx < l + 70) {
            openUmbrellaId = null;
            return true;
        }

        if (openUmbrellaId == null) {
            // Tabs.
            if (!tabs.isEmpty() && my >= t + 20 && my < t + 34) {
                int tw = (W - 12) / tabs.size();
                for (int i = 0; i < tabs.size(); i++) {
                    int x = l + 6 + i * tw;
                    if (mx >= x && mx < x + tw - 2) { tab = i; return true; }
                }
            }
            // Filas de paraguas → abrir sub-árbol si está desbloqueado.
            INenCapability cap = ClientNenData.localPlayer();
            NenType type = tabs.isEmpty() ? NenType.UNKNOWN : tabs.get(tab);
            List<HatsuUmbrellas.Umbrella> ums = HatsuUmbrellas.forType(type);
            int y = t + 42;
            for (HatsuUmbrellas.Umbrella u : ums) {
                if (mx >= l + 8 && mx < l + W - 8 && my >= y && my < y + 30) {
                    if (cap != null && cap.hasUnlockedUmbrella(u.id())) {
                        openUmbrellaId = u.id();
                    }
                    return true;
                }
                y += 34;
            }
        } else {
            // Sub-árbol: clic en una rama disponible para aprenderla.
            HatsuUmbrellas.Umbrella u = HatsuUmbrellas.byId(openUmbrellaId);
            INenCapability cap = ClientNenData.localPlayer();
            if (u != null && cap != null) {
                int y = t + 24;
                for (HatsuUmbrellas.Node n : u.nodes()) {
                    if (mx >= l + 8 && mx < l + W - 8 && my >= y && my < y + 32) {
                        if (!cap.hasLearnedHatsu(n.techniqueId()) && HatsuUmbrellas.clientAvailable(cap, u, n)) {
                            PacketDistributor.sendToServer(new LearnUmbrellaNodePacket(u.id(), n.techniqueId()));
                        }
                        return true;
                    }
                    y += 36;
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
