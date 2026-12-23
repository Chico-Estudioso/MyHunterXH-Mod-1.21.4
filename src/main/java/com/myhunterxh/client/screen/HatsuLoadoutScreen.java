package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.hatsu.HatsuCategory;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.SetLoadoutPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Loadout de Hatsu (estilo Mine Piece): equipa tus técnicas en 8 ranuras de combate,
 * organizadas en páginas por categoría (una por tipo de Nen + Extra). Clic en una técnica
 * la equipa en la ranura seleccionada (o la quita si ya estaba); clic en una ranura la
 * selecciona; clic derecho en una ranura la vacía. Los cambios se guardan al instante.
 */
public class HatsuLoadoutScreen extends NenScreen {

    private static final int SLOTS = 8;
    private static final int W = 300;
    private static final int H = 214;
    private static final int ROW_H = 16;

    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int CELL_BG = 0xFF1A1622;
    private static final int CELL_SEL = 0xFF3A2E12;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCCCCDD;
    private static final int DIM = 0xFF7A7A8A;

    private final String[] equipped = new String[SLOTS];
    private final List<HatsuCategory> pages = new ArrayList<>();
    private int page = 0;
    private int selectedSlot = -1;
    private int scroll = 0;
    private List<HatsuTechnique> currentList = new ArrayList<>();

    public HatsuLoadoutScreen() {
        super(Component.translatable("screen.myhunterxh.hatsu_loadout"));
    }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        for (int i = 0; i < SLOTS; i++) {
            String id = (cap != null && i < cap.getEquippedHatsus().size())
                    ? cap.getEquippedHatsus().get(i) : "";
            equipped[i] = id == null ? "" : id;
        }
        // Páginas: categorías que tengan al menos una técnica aprendida (orden del enum).
        pages.clear();
        for (HatsuCategory cat : HatsuCategory.values()) {
            if (!learnedOf(cat).isEmpty()) pages.add(cat);
        }
        if (page >= pages.size()) page = 0;
    }

    /** Técnicas aprendidas de una categoría, en el orden estable del registro. */
    private List<HatsuTechnique> learnedOf(HatsuCategory cat) {
        List<HatsuTechnique> list = new ArrayList<>();
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) return list;
        for (HatsuTechnique tech : HatsuRegistry.all()) {
            if (tech.category() == cat && cap.hasLearnedHatsu(tech.id())) {
                list.add(tech);
            }
        }
        // Hatsus propios del jugador (ids custom:*) — caen en la página de su tipo.
        for (String id : cap.getCustomHatsus().keySet()) {
            if (!cap.hasLearnedHatsu(id)) continue;
            HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, id);
            if (tech != null && tech.category() == cat) list.add(tech);
        }
        return list;
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }

    private int gridTop() { return top() + 44; }
    private int gridBottom() { return top() + H - 40; }
    private int visibleRows() { return Math.max(1, (gridBottom() - gridTop()) / ROW_H); }

    private int findEquipped(String id) {
        for (int i = 0; i < SLOTS; i++) {
            if (id.equals(equipped[i])) return i;
        }
        return -1;
    }

    private void save() {
        List<String> list = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) list.add(equipped[i] == null ? "" : equipped[i]);
        PacketDistributor.sendToServer(new SetLoadoutPacket(list));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, currentList.size() - visibleRows());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();

        // Acceso al Árbol de Hatsu (auto-entrenamiento por tipo).
        if (mx >= l + W - 52 && mx < l + W - 6 && my >= t + 4 && my < t + 16) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new UmbrellaTreeScreen());
            return true;
        }

        // Acceso a la selección de Mau (触).
        if (mx >= l + 6 && mx < l + 6 + this.font.width("Mau »") && my >= t + 4 && my < t + 16) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new MauSelectScreen());
            return true;
        }

        // Acceso a la selección de aplicaciones de Shu (周).
        int shuX = l + 6 + this.font.width("Mau »") + 10;
        if (mx >= shuX && mx < shuX + this.font.width("Shu »") && my >= t + 4 && my < t + 16) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new ShuSelectScreen());
            return true;
        }

        // Tabs de categoría
        if (!pages.isEmpty()) {
            int tabW = W / pages.size();
            int ty = t + 20;
            if (my >= ty && my < ty + 16) {
                int idx = (int) ((mx - l) / tabW);
                if (idx >= 0 && idx < pages.size()) {
                    page = idx; scroll = 0;
                    return true;
                }
            }
        }

        // Ranuras (fila inferior)
        int slotY = t + H - 34;
        int slotW = (W - 16) / SLOTS;
        for (int i = 0; i < SLOTS; i++) {
            int sx = l + 8 + i * slotW;
            if (mx >= sx && mx < sx + slotW - 2 && my >= slotY && my < slotY + 26) {
                if (button == 1) {
                    if (equipped[i] != null && !equipped[i].isEmpty()) { equipped[i] = ""; save(); }
                } else {
                    selectedSlot = i;
                }
                return true;
            }
        }

        // Filas de técnicas
        int gy = gridTop();
        for (int r = 0; r < visibleRows(); r++) {
            int idx = scroll + r;
            if (idx >= currentList.size()) break;
            int ry = gy + r * ROW_H;
            if (mx >= l + 8 && mx < l + W - 8 && my >= ry && my < ry + ROW_H - 1) {
                toggleEquip(currentList.get(idx).id());
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void toggleEquip(String id) {
        int existing = findEquipped(id);
        if (existing >= 0) {
            equipped[existing] = "";
            save();
            return;
        }
        int target = selectedSlot;
        if (target < 0) {
            target = firstEmpty();
        }
        if (target < 0) target = 0; // todas llenas: reemplaza la primera
        equipped[target] = id;
        // avanza la selección a la siguiente ranura para equipar rápido
        selectedSlot = (target + 1) % SLOTS;
        save();
    }

    private int firstEmpty() {
        for (int i = 0; i < SLOTS; i++) {
            if (equipped[i] == null || equipped[i].isEmpty()) return i;
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();

        // Panel
        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, l + W, t + H, PANEL_BG);

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.hatsu_loadout"),
                l + W / 2, t + 7, GOLD);
        // Enlaces de navegación como "chips" claramente pulsables (con resaltado al pasar el ratón).
        navChip(g, "Mau »", l + 6, t + 3, mouseX, mouseY);
        navChip(g, "Shu »", l + 6 + this.font.width("Mau »") + 10, t + 3, mouseX, mouseY);
        navChip(g, "Árbol »", l + W - this.font.width("Árbol »") - 8, t + 3, mouseX, mouseY);

        INenCapability cap = ClientNenData.localPlayer();
        NenType playerType = cap != null ? cap.getNenType() : NenType.ENHANCER;

        // Tabs
        if (pages.isEmpty()) {
            g.drawCenteredString(this.font,
                    Component.translatable("screen.myhunterxh.hatsu_loadout.empty"),
                    l + W / 2, t + H / 2, DIM);
            renderSlots(g, l, t, mouseX, mouseY, playerType);
            return;
        }
        int tabW = W / pages.size();
        int ty = t + 20;
        for (int i = 0; i < pages.size(); i++) {
            HatsuCategory cat = pages.get(i);
            int tx = l + i * tabW;
            boolean cur = i == page;
            g.fill(tx, ty, tx + tabW - 1, ty + 16, cur ? CELL_SEL : CELL_BG);
            if (cur) g.fill(tx, ty + 15, tx + tabW - 1, ty + 16, 0xFF000000 | (cat.getColor() & 0xFFFFFF));
            String label = Component.translatable(cat.getTranslationKey()).getString();
            int col = cur ? (0xFF000000 | (cat.getColor() & 0xFFFFFF)) : DIM;
            g.drawCenteredString(this.font, trim(label, tabW - 4), tx + tabW / 2, ty + 4, col);
        }

        // Lista de la categoría actual
        currentList = learnedOf(pages.get(page));
        int max = Math.max(0, currentList.size() - visibleRows());
        if (scroll > max) scroll = max;
        int gy = gridTop();
        for (int r = 0; r < visibleRows(); r++) {
            int idx = scroll + r;
            if (idx >= currentList.size()) break;
            HatsuTechnique tech = currentList.get(idx);
            int ry = gy + r * ROW_H;
            boolean hover = mouseX >= l + 8 && mouseX < l + W - 8 && mouseY >= ry && mouseY < ry + ROW_H - 1;
            boolean isEq = findEquipped(tech.id()) >= 0;
            g.fill(l + 8, ry, l + W - 8, ry + ROW_H - 1, hover ? CELL_SEL : CELL_BG);
            String name = Component.translatable(tech.nameKey()).getString();
            com.myhunterxh.client.ui.HatsuIcons.draw(g, tech, l + 10, ry);
            g.drawString(this.font, trim((isEq ? "§a✔ " : "") + name, W - 102),
                    l + 30, ry + 4, isEq ? 0xFF9CE6A0 : TEXT, false);
            int mastery = cap != null
                    ? com.myhunterxh.hatsu.HatsuMastery.level(cap.getAbilityUsage(tech.id())) : 0;
            if (mastery > 0) {
                g.drawString(this.font, "★" + mastery, l + W - 50, ry + 4, GOLD, false);
            }
            int cost = (int) (tech.costFor(playerType)
                    * com.myhunterxh.hatsu.HatsuMastery.costMult(mastery));
            g.drawString(this.font, cost + "✦", l + W - 34, ry + 4, GOLD, false);
        }
        if (max > 0) {
            g.drawString(this.font, "▲▼", l + W - 18, gridTop() - 10, DIM, false);
        }

        renderSlots(g, l, t, mouseX, mouseY, playerType);

        g.drawCenteredString(this.font,
                Component.translatable("screen.myhunterxh.hatsu_loadout.hint"),
                l + W / 2, t + H - 6, DIM);
    }

    /** Enlace de cabecera dibujado como "chip" pulsable (fondo + subrayado + resaltado al pasar el ratón). */
    private void navChip(GuiGraphics g, String label, int x, int y, int mouseX, int mouseY) {
        int w = this.font.width(label);
        boolean hover = mouseX >= x - 2 && mouseX < x + w + 2 && mouseY >= y && mouseY < y + 13;
        g.fill(x - 2, y, x + w + 2, y + 13, hover ? 0xFF2A2416 : 0xFF1A1626);
        g.fill(x - 2, y + 12, x + w + 2, y + 13, hover ? GOLD : PANEL_BORDER);
        g.drawString(this.font, label, x, y + 3, hover ? GOLD : TEXT, false);
    }

    private void renderSlots(GuiGraphics g, int l, int t, int mouseX, int mouseY, NenType playerType) {
        int slotY = t + H - 34;
        int slotW = (W - 16) / SLOTS;
        for (int i = 0; i < SLOTS; i++) {
            int sx = l + 8 + i * slotW;
            boolean sel = i == selectedSlot;
            g.fill(sx, slotY, sx + slotW - 2, slotY + 26, sel ? CELL_SEL : CELL_BG);
            g.fill(sx, slotY, sx + slotW - 2, slotY + 1, sel ? GOLD : 0xFF000000);
            g.drawString(this.font, String.valueOf(i + 1), sx + 2, slotY + 2, sel ? GOLD : DIM, false);
            String id = equipped[i];
            if (id != null && !id.isEmpty()) {
                HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(ClientNenData.localPlayer(), id);
                if (tech != null) {
                    com.myhunterxh.client.ui.HatsuIcons.draw(g, tech, sx + (slotW - 2 - 16) / 2, slotY + 6);
                    g.fill(sx, slotY + 25, sx + slotW - 2, slotY + 26,
                            0xFF000000 | (tech.category().getColor() & 0xFFFFFF));
                    // Con iconos hace falta poder leer el nombre: sale al pasar el ratón.
                    if (mouseX >= sx && mouseX < sx + slotW - 2 && mouseY >= slotY && mouseY < slotY + 26) {
                        g.renderTooltip(this.font, Component.translatable(tech.nameKey()), mouseX, mouseY);
                    }
                } else {
                    g.drawString(this.font, trim(id, slotW - 6), sx + 2, slotY + 14, TEXT, false);
                }
            } else {
                g.drawString(this.font, "—", sx + slotW / 2 - 3, slotY + 12, DIM, false);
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
