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
 * Árbol de Hatsu por tipo. Pestañas por tipo accesible (propio + adyacentes) y tres columnas de
 * tier (Principiante → Avanzado → Maestro) con líneas de progresión. Cada nodo es una "carta" con
 * estado: aprendida, disponible, necesita mentor (el tier aún no lo abrió un maestro) o rango
 * insuficiente. El coste se muestra con aura + iconos de material. Clic en un nodo disponible para
 * auto-entrenarlo (el servidor valida y consume).
 */
public class HatsuTreeScreen extends NenScreen {

    private static final int W = 340;
    private static final int H = 234;
    private static final int NODE_H = 28;
    private static final int ROW_STRIDE = 32;

    private static final int PANEL_BG = 0xF20C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;
    private static final int GREEN = 0xFF8FE6A0;
    private static final int RED = 0xFFE38A8A;
    private static final int MENTOR_BLUE = 0xFF8AB4F8;

    private static final MentorRank[] TIERS = {
            MentorRank.PRINCIPIANTE, MentorRank.AVANZADO, MentorRank.MAESTRO
    };

    private enum State { LEARNED, AVAILABLE, NEED_MENTOR, RANK_LOCKED }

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
    private int colW() { return (W - 20) / 3; }
    private int colX(int c) { return left() + 10 + c * colW(); }
    private int nodesTop() { return top() + 58; }

    private List<HatsuTechnique> techsOf(NenType type, MentorRank rank) {
        List<HatsuTechnique> list = new ArrayList<>();
        for (HatsuTechnique tech : HatsuRegistry.all()) {
            if (tech.type() == type && tech.rank() == rank) list.add(tech);
        }
        return list;
    }

    private record Node(HatsuTechnique tech, int x, int y, int w, int h) {}

    private List<Node> layout() {
        List<Node> nodes = new ArrayList<>();
        if (tabs.isEmpty()) return nodes;
        NenType type = tabs.get(tab);
        int colW = colW();
        for (int c = 0; c < TIERS.length; c++) {
            int x = colX(c) + 2;
            List<HatsuTechnique> list = techsOf(type, TIERS[c]);
            for (int r = 0; r < list.size(); r++) {
                int y = nodesTop() + r * ROW_STRIDE;
                if (y + NODE_H > top() + H - 24) break;
                nodes.add(new Node(list.get(r), x, y, colW - 8, NODE_H));
            }
        }
        return nodes;
    }

    private State stateOf(INenCapability cap, HatsuTechnique tech) {
        if (cap == null) return State.RANK_LOCKED;
        if (cap.hasLearnedHatsu(tech.id())) return State.LEARNED;
        if (!HatsuTree.rankGateMet(cap, tech)) return State.RANK_LOCKED;
        if (!HatsuTree.tierOpenedByMentor(cap, tech)) return State.NEED_MENTOR;
        return State.AVAILABLE;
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

        if (!tabs.isEmpty()) {
            int tabW = W / tabs.size();
            int ty = t + 22;
            if (my >= ty && my < ty + 16) {
                int idx = (int) ((mx - l) / tabW);
                if (idx >= 0 && idx < tabs.size()) { tab = idx; return true; }
            }
        }

        if (mx >= l + W - 60 && mx < l + W - 6 && my >= t + 5 && my < t + 16) {
            Minecraft.getInstance().setScreen(new HatsuLoadoutScreen());
            return true;
        }

        INenCapability cap = ClientNenData.localPlayer();
        for (Node n : layout()) {
            if (mx >= n.x() && mx < n.x() + n.w() && my >= n.y() && my < n.y() + n.h()) {
                if (stateOf(cap, n.tech()) == State.AVAILABLE && canAfford(cap, n.tech())) {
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

        INenCapability cap = ClientNenData.localPlayer();
        NenType playerType = cap != null ? cap.getNenType() : NenType.UNKNOWN;
        NenType viewType = tabs.isEmpty() ? playerType : tabs.get(tab);
        int themeCol = 0xFF000000 | (viewType.getColor() & 0xFFFFFF);

        // Panel + cabecera.
        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, l + W, t + H, PANEL_BG);
        g.fill(l, t, l + W, t + 19, HEADER_BG);
        g.fill(l, t + 19, l + W, t + 20, themeCol);
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.hatsu_tree"),
                l + W / 2, t + 6, GOLD);
        g.drawString(this.font, "« Loadout", l + W - 58, t + 6, DIM, false);

        if (tabs.isEmpty()) {
            g.drawCenteredString(this.font,
                    Component.translatable("screen.myhunterxh.hatsu_tree.no_type"),
                    l + W / 2, t + H / 2, DIM);
            return;
        }

        // Pestañas de tipo.
        int tabW = W / tabs.size();
        int ty = t + 22;
        for (int i = 0; i < tabs.size(); i++) {
            NenType type = tabs.get(i);
            int tx = l + i * tabW;
            boolean cur = i == tab;
            int col = 0xFF000000 | (type.getColor() & 0xFFFFFF);
            g.fill(tx, ty, tx + tabW - 1, ty + 16, cur ? CELL_SEL : CELL_BG);
            if (cur) g.fill(tx, ty + 15, tx + tabW - 1, ty + 16, col);
            String label = type.getDisplayName() + (type == playerType ? " ★" : "");
            g.drawCenteredString(this.font, trim(label, tabW - 4), tx + tabW / 2, ty + 4, cur ? col : DIM);
        }

        // Cabeceras de tier + flechas de progresión.
        int colW = colW();
        for (int c = 0; c < TIERS.length; c++) {
            int cx = colX(c);
            g.fill(cx, t + 44, cx + colW - 4, t + 56, HEADER_BG);
            String tierName = Component.translatable(TIERS[c].getTranslationKey()).getString();
            g.drawCenteredString(this.font, trim(tierName, colW - 8), cx + (colW - 4) / 2, t + 46, GOLD);
            if (c < TIERS.length - 1) {
                g.drawString(this.font, "➜", cx + colW - 6, t + 46, themeCol, false);
            }
            // Espina vertical de la columna (sensación de árbol).
            g.fill(cx + 1, t + 57, cx + 2, t + H - 26, 0x22FFFFFF);
        }

        // Nodos.
        for (Node n : layout()) {
            renderNode(g, cap, n, mouseX, mouseY, themeCol);
        }

        // Pie: aura + leyenda.
        if (cap != null) {
            g.drawString(this.font, "Aura §b" + (int) cap.getCurrentAura(), l + 8, t + H - 11, TEXT, false);
        }
        g.drawString(this.font, Component.translatable("hatsu_tree.myhunterxh.hint").getString(),
                l + 70, t + H - 11, DIM, false);

        // Tooltip del nodo bajo el ratón.
        for (Node n : layout()) {
            if (mouseX >= n.x() && mouseX < n.x() + n.w() && mouseY >= n.y() && mouseY < n.y() + n.h()) {
                g.renderComponentTooltip(this.font, buildTooltip(cap, n.tech()), mouseX, mouseY);
                break;
            }
        }
    }

    /** Construye el tooltip de un nodo: nombre, tier/tipo, descripción, estado y coste detallado. */
    private List<Component> buildTooltip(INenCapability cap, HatsuTechnique tech) {
        List<Component> t = new ArrayList<>();
        State st = stateOf(cap, tech);

        t.add(Component.translatable(tech.nameKey()).withColor(tech.type().getColor() & 0xFFFFFF));
        String tier = Component.translatable(tech.rank().getTranslationKey()).getString();
        t.add(Component.literal("§7" + tier + " · " + tech.type().getDisplayName()));

        for (String line : wrap(Component.translatable(tech.descKey()).getString(), 170)) {
            t.add(Component.literal("§7" + line));
        }
        t.add(Component.literal(""));

        switch (st) {
            case LEARNED -> t.add(Component.literal("§a✔ ")
                    .append(Component.translatable("hatsu_tree.myhunterxh.learned_tag")));
            case RANK_LOCKED -> t.add(Component.literal("§8⭐ ")
                    .append(Component.translatable("hatsu_tree.myhunterxh.rank")));
            case NEED_MENTOR -> t.add(Component.literal("§9🔒 ")
                    .append(Component.translatable("hatsu_tree.myhunterxh.need_mentor")));
            case AVAILABLE -> {
                int aura = HatsuTree.auraCost(cap, tech);
                boolean auraOk = cap != null && cap.getCurrentAura() >= aura;
                t.add(Component.literal((auraOk ? "§e" : "§c") + "Aura: " + aura + "✦"));
                for (ItemStack req : HatsuTree.itemCost(tech.rank())) {
                    int have = countItem(req.getItem());
                    boolean ok = have >= req.getCount();
                    t.add(Component.literal((ok ? "§a" : "§c") + "• " + req.getCount() + "× "
                            + req.getHoverName().getString() + " §7(" + have + ")"));
                }
            }
        }
        return t;
    }

    /** Parte un texto en líneas que no superen {@code maxW} px (corte por palabras). */
    private List<String> wrap(String text, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (this.font.width(candidate) > maxW && !line.isEmpty()) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) out.add(line.toString());
        return out;
    }

    private void renderNode(GuiGraphics g, INenCapability cap, Node n, int mouseX, int mouseY, int themeCol) {
        HatsuTechnique tech = n.tech();
        State st = stateOf(cap, tech);
        boolean afford = st == State.AVAILABLE && canAfford(cap, tech);
        boolean hover = mouseX >= n.x() && mouseX < n.x() + n.w() && mouseY >= n.y() && mouseY < n.y() + n.h();

        int bg, border, nameCol;
        switch (st) {
            case LEARNED -> { bg = 0xFF14331C; border = GREEN; nameCol = GREEN; }
            case AVAILABLE -> {
                bg = hover ? CELL_SEL : CELL_BG;
                border = afford ? GOLD : 0xFFB06A2E;
                nameCol = TEXT;
            }
            case NEED_MENTOR -> { bg = 0xFF141320; border = 0xFF2E3550; nameCol = DIM; }
            default -> { bg = 0xFF131017; border = 0xFF3A2A30; nameCol = DIM; }
        }

        g.fill(n.x(), n.y(), n.x() + n.w(), n.y() + n.h(), bg);
        g.fill(n.x(), n.y(), n.x() + 2, n.y() + n.h(), border);       // acento izquierdo
        g.fill(n.x(), n.y(), n.x() + n.w(), n.y() + 1, border);        // borde superior

        String name = Component.translatable(tech.nameKey()).getString();
        // Icono a la izquierda; a la derecha van los materiales.
        com.myhunterxh.client.ui.HatsuIcons.draw(g, tech, n.x() + 4, n.y() + 6);
        if (st != State.LEARNED && st != State.AVAILABLE) {
            g.fill(n.x() + 4, n.y() + 6, n.x() + 20, n.y() + 22, 0xA0101018);
        }
        int textX = n.x() + 23;
        g.drawString(this.font, trim((st == State.LEARNED ? "✔ " : "") + name, n.w() - 25),
                textX, n.y() + 4, nameCol, false);

        // Línea inferior: estado / coste.
        switch (st) {
            case LEARNED -> g.drawString(this.font,
                    Component.translatable("hatsu_tree.myhunterxh.learned_tag").getString(),
                    textX, n.y() + 16, GREEN, false);
            case NEED_MENTOR -> g.drawString(this.font, "🔒 " +
                    Component.translatable("hatsu_tree.myhunterxh.tag_mentor").getString(),
                    textX, n.y() + 16, MENTOR_BLUE, false);
            case RANK_LOCKED -> g.drawString(this.font, "⭐ " +
                    Component.translatable("hatsu_tree.myhunterxh.tag_rank").getString(),
                    textX, n.y() + 16, DIM, false);
            case AVAILABLE -> {
                int aura = HatsuTree.auraCost(cap, tech);
                g.drawString(this.font, aura + "✦", textX, n.y() + 16, afford ? GOLD : RED, false);
                // Iconos de material a la derecha.
                List<ItemStack> mats = HatsuTree.itemCost(tech.rank());
                int ix = n.x() + n.w() - 2;
                for (int k = mats.size() - 1; k >= 0; k--) {
                    ItemStack req = mats.get(k);
                    ix -= 18;
                    int iy = n.y() + (n.h() - 16) / 2;
                    g.renderItem(req, ix, iy);
                    g.renderItemDecorations(this.font, req, ix, iy);
                }
            }
        }
    }

    private String trim(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        return this.font.plainSubstrByWidth(s, maxW - this.font.width("…")) + "…";
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
