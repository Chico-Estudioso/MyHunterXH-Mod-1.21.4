package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.HatsuTree;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.LearnHatsuTreePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Árbol de Hatsu por tipo: pestañas por tipo accesible (propio + adyacentes) y tres columnas de
 * tier (Principiante → Avanzado → Maestro). Cada nodo muestra su estado (aprendido / disponible /
 * bloqueado) y su coste; al hacer clic en un nodo disponible se envía la petición de aprender.
 */
public class HatsuTreeScreen extends Screen {

    private static final int W = 320;
    private static final int H = 220;
    private static final int NODE_H = 30;

    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int CELL_BG = 0xFF1A1622;
    private static final int CELL_SEL = 0xFF3A2E12;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCCCCDD;
    private static final int DIM = 0xFF7A7A8A;
    private static final int GREEN = 0xFF9CE6A0;
    private static final int RED = 0xFFE08A8A;

    private static final MentorRank[] TIERS = {
            MentorRank.PRINCIPIANTE, MentorRank.AVANZADO, MentorRank.MAESTRO
    };

    private final List<NenType> tabs = new ArrayList<>();
    private int tab = 0;

    public HatsuTreeScreen() {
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

    /** Técnicas registradas de un tipo y rango, en el orden estable del registro. */
    private List<HatsuTechnique> techsOf(NenType type, MentorRank rank) {
        List<HatsuTechnique> list = new ArrayList<>();
        for (HatsuTechnique tech : HatsuRegistry.all()) {
            if (tech.type() == type && tech.rank() == rank) list.add(tech);
        }
        return list;
    }

    private record Node(HatsuTechnique tech, int x, int y, int w, int h) {}

    /** Construye las cajas de nodos de la pestaña actual (compartido por render y clic). */
    private List<Node> layout() {
        List<Node> nodes = new ArrayList<>();
        if (tabs.isEmpty()) return nodes;
        int l = left(), t = top();
        NenType type = tabs.get(tab);
        int colW = (W - 16) / 3;
        int nodesTop = t + 60;
        for (int c = 0; c < TIERS.length; c++) {
            int colX = l + 8 + c * colW;
            List<HatsuTechnique> list = techsOf(type, TIERS[c]);
            for (int r = 0; r < list.size(); r++) {
                int y = nodesTop + r * (NODE_H + 2);
                if (y + NODE_H > t + H - 30) break;
                nodes.add(new Node(list.get(r), colX, y, colW - 6, NODE_H));
            }
        }
        return nodes;
    }

    private int countItem(net.minecraft.world.item.Item item) {
        Player p = Minecraft.getInstance().player;
        return p == null ? 0 : p.getInventory().countItem(item);
    }

    private boolean canAfford(INenCapability cap, HatsuTechnique tech) {
        if (cap == null) return false;
        if (cap.getCurrentAura() < HatsuTree.auraCost(cap, tech)) return false;
        for (ItemStack req : HatsuTree.itemCost(tech.rank())) {
            if (countItem(req.getItem()) < req.getCount()) return false;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();

        // Pestañas de tipo.
        if (!tabs.isEmpty()) {
            int tabW = W / tabs.size();
            int ty = t + 20;
            if (my >= ty && my < ty + 16) {
                int idx = (int) ((mx - l) / tabW);
                if (idx >= 0 && idx < tabs.size()) { tab = idx; return true; }
            }
        }

        // Volver al loadout.
        if (mx >= l + W - 60 && mx < l + W - 6 && my >= t + 4 && my < t + 16) {
            Minecraft.getInstance().setScreen(new HatsuLoadoutScreen());
            return true;
        }

        // Nodos.
        INenCapability cap = ClientNenData.localPlayer();
        for (Node n : layout()) {
            if (mx >= n.x() && mx < n.x() + n.w() && my >= n.y() && my < n.y() + n.h()) {
                boolean learned = cap != null && cap.hasLearnedHatsu(n.tech().id());
                boolean unlocked = cap != null && HatsuTree.unlocked(cap, n.tech());
                if (!learned && unlocked && canAfford(cap, n.tech())) {
                    PacketDistributor.sendToServer(new LearnHatsuTreePacket(n.tech().id()));
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();

        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, l + W, t + H, PANEL_BG);

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.hatsu_tree"),
                l + W / 2, t + 7, GOLD);
        g.drawString(this.font, "« Loadout", l + W - 58, t + 5, DIM, false);

        INenCapability cap = ClientNenData.localPlayer();
        NenType playerType = cap != null ? cap.getNenType() : NenType.UNKNOWN;

        if (tabs.isEmpty()) {
            g.drawCenteredString(this.font,
                    Component.translatable("screen.myhunterxh.hatsu_tree.no_type"),
                    l + W / 2, t + H / 2, DIM);
            return;
        }

        // Pestañas de tipo.
        int tabW = W / tabs.size();
        int ty = t + 20;
        for (int i = 0; i < tabs.size(); i++) {
            NenType type = tabs.get(i);
            int tx = l + i * tabW;
            boolean cur = i == tab;
            g.fill(tx, ty, tx + tabW - 1, ty + 16, cur ? CELL_SEL : CELL_BG);
            int col = 0xFF000000 | (type.getColor() & 0xFFFFFF);
            if (cur) g.fill(tx, ty + 15, tx + tabW - 1, ty + 16, col);
            String label = type.getDisplayName() + (type == playerType ? " ★" : "");
            g.drawCenteredString(this.font, trim(label, tabW - 4), tx + tabW / 2, ty + 4, cur ? col : DIM);
        }

        // Cabeceras de tier + flechas de progresión.
        int colW = (W - 16) / 3;
        for (int c = 0; c < TIERS.length; c++) {
            int colX = l + 8 + c * colW;
            String tierName = Component.translatable(TIERS[c].getTranslationKey()).getString();
            g.drawCenteredString(this.font, trim(tierName, colW - 4), colX + colW / 2 - 3, t + 46, GOLD);
            if (c < TIERS.length - 1) {
                g.drawString(this.font, "→", colX + colW - 6, t + 46, DIM, false);
            }
        }

        // Nodos.
        for (Node n : layout()) {
            HatsuTechnique tech = n.tech();
            boolean learned = cap != null && cap.hasLearnedHatsu(tech.id());
            boolean unlocked = cap != null && HatsuTree.unlocked(cap, tech);
            boolean afford = canAfford(cap, tech);
            boolean hover = mouseX >= n.x() && mouseX < n.x() + n.w() && mouseY >= n.y() && mouseY < n.y() + n.h();

            int bg = learned ? 0xFF16331C : (hover && unlocked ? CELL_SEL : CELL_BG);
            g.fill(n.x(), n.y(), n.x() + n.w(), n.y() + n.h(), bg);
            int borderCol = learned ? GREEN : (unlocked ? (afford ? GOLD : RED) : DIM);
            g.fill(n.x(), n.y(), n.x() + n.w(), n.y() + 1, borderCol);

            String name = Component.translatable(tech.nameKey()).getString();
            int nameCol = learned ? GREEN : (unlocked ? TEXT : DIM);
            g.drawString(this.font, trim((learned ? "✔ " : "") + name, n.w() - 6),
                    n.x() + 4, n.y() + 5, nameCol, false);

            String sub;
            int subCol;
            if (learned) {
                sub = Component.translatable("hatsu_tree.myhunterxh.learned_tag").getString();
                subCol = GREEN;
            } else if (!unlocked) {
                sub = "🔒";
                subCol = DIM;
            } else {
                int aura = HatsuTree.auraCost(cap, tech);
                boolean mats = !HatsuTree.itemCost(tech.rank()).isEmpty();
                sub = aura + "✦" + (mats ? " +mat" : "");
                subCol = afford ? GOLD : RED;
            }
            g.drawString(this.font, trim(sub, n.w() - 6), n.x() + 4, n.y() + 17, subCol, false);
        }

        // Aura actual.
        if (cap != null) {
            g.drawString(this.font, "Aura: §b" + (int) cap.getCurrentAura(), l + 8, t + H - 12, TEXT, false);
        }
        g.drawString(this.font, Component.translatable("hatsu_tree.myhunterxh.hint").getString(),
                l + W / 2 - 40, t + H - 12, DIM, false);
    }

    private String trim(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        return this.font.plainSubstrByWidth(s, maxW - this.font.width("…")) + "…";
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
