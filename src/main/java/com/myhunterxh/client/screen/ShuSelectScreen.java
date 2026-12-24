package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.SelectShuAppPacket;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Las aplicaciones de Shu (周): una por clase de herramienta. Arriba se elige la herramienta; a la derecha, lo que le hace. */
public class ShuSelectScreen extends PickScreen {

    private static final int AURA = 0xFF66D8FF;
    private static final int TAB_H = 22;

    private final List<ShuCategory> tools = new ArrayList<>();
    private int tool;

    public ShuSelectScreen() {
        super(Component.translatable("screen.myhunterxh.shu_select"));
        for (ShuCategory c : ShuCategory.values()) if (c.hasApps()) tools.add(c);
        pickWorn();
    }

    /** Empieza por la que llevas puesta. */
    private void pickWorn() {
        scroll = sel = 0;
        for (int k = 0; k < count(); k++) if (apps().get(k).id().equals(equipped())) sel = k;
    }

    private static ItemStack icon(ShuCategory c) {
        return new ItemStack(switch (c) {
            case PICKAXE -> Items.DIAMOND_PICKAXE;
            case SWORD -> Items.DIAMOND_SWORD;
            case AXE -> Items.DIAMOND_AXE;
            case SHOVEL -> Items.DIAMOND_SHOVEL;
            case HOE -> Items.DIAMOND_HOE;
            case FISHING_ROD -> Items.FISHING_ROD;
            case BOW -> Items.BOW;
            case TRIDENT -> Items.TRIDENT;
            case MACE -> Items.MACE;
        });
    }

    private List<ShuApp> apps() { return ShuApp.forCategory(tools.get(tool)); }

    private String equipped() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? "" : cap.getShuApp(tools.get(tool).key());
    }

    private int waiting() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? 0 : (cap.getHatsuCooldown(SelectShuAppPacket.cooldownKey(tools.get(tool))) + 19) / 20;
    }

    @Override
    protected int count() { return apps().size(); }

    @Override
    protected int headH() { return HEAD + 28; }

    @Override
    protected int rowH() { return 24; }

    @Override
    protected String backLabel() { return Component.translatable("screen.myhunterxh.back").getString(); }

    @Override
    protected void back() { this.minecraft.setScreen(new HatsuLoadoutScreen()); }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        int each = w / tools.size();
        for (int i = 0; i < tools.size(); i++) {
            int tx = x + i * each;
            boolean on = i == tool, hover = hit(mouseX, mouseY, tx, y, each - 2, TAB_H);
            g.fill(tx, y, tx + each - 2, y + TAB_H, on ? TAB_ON : hover ? CELL_ON : CELL);
            g.fill(tx, y + TAB_H - 1, tx + each - 2, y + TAB_H, on ? GOLD : EDGE);
            item(g, icon(tools.get(i)), tx + (each - 18) / 2, y + 3, 16);
        }
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int each = (W - 16) / tools.size();
        for (int i = 0; i < tools.size(); i++) {
            if (!hit(mx, my, left() + 8 + i * each, top() + HEAD, each - 2, TAB_H)) continue;
            click();
            tool = i;
            pickWorn();
            return true;
        }
        return false;
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        ShuApp app = apps().get(i);
        boolean worn = app.isImplemented() && app.id().equals(equipped());
        cell(g, x, y, w, h, on, hover, worn ? GOOD : app.isImplemented() ? AURA : OFF);
        NenUI.fitText(g, this.font, Component.translatable(app.displayKey()), x + 8, y + h / 2 - 4, w - 24,
                worn ? GOOD : app.isImplemented() ? TEXT : OFF);
        if (worn) g.drawString(this.font, "✔", x + w - 12, y + h / 2 - 4, GOOD, false);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        ShuApp app = apps().get(i);
        stage(g, x, y, w, 78, AURA);
        showcase(g, icon(tools.get(tool)), x + w / 2, y + 39, 52, AURA);
        g.drawString(this.font, Component.translatable(app.displayKey()), x, y + 85, app.isImplemented() ? AURA : OFF, false);
        Component kind = Component.translatable(tools.get(tool).displayKey());
        g.drawString(this.font, kind, x + w - this.font.width(kind), y + 85, DIM, false);
        lines(g, Component.translatable(app.displayKey() + ".desc"), x, y + 98, w, 4, TEXT);
        int wait = waiting();
        NenUI.fitText(g, this.font, wait > 0 ? Component.translatable("screen.myhunterxh.shu_select.wait", wait)
                : Component.translatable("screen.myhunterxh.shu_select.rule"), x, y + h - 30, w, wait > 0 ? BAD : DIM);
    }

    @Override
    protected List<Act> acts() {
        ShuApp app = apps().get(sel);
        boolean worn = app.id().equals(equipped());
        String key = !app.isImplemented() ? "shu_select.soon" : worn ? "mau_select.worn" : "mau_select.wear";
        return List.of(new Act(Component.translatable("screen.myhunterxh." + key), detailX(), listY() + bodyH() - 18, detailW(), 18,
                app.isImplemented() && !worn && waiting() == 0,
                () -> PacketDistributor.sendToServer(new SelectShuAppPacket(tools.get(tool).key(), app.id()))));
    }

    @Override
    protected void late(GuiGraphics g, int over, int mouseX, int mouseY) {
        int each = (W - 16) / tools.size();
        for (int i = 0; i < tools.size(); i++) {
            if (hit(mouseX, mouseY, left() + 8 + i * each, top() + HEAD, each - 2, TAB_H)) {
                g.renderTooltip(this.font, Component.translatable(tools.get(i).displayKey()), mouseX, mouseY);
            }
        }
    }
}
