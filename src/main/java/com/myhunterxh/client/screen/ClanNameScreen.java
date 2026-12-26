package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.client.render.FlagCloth;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.Clans;
import com.myhunterxh.company.Flag;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ClanActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Fundar un clan o cambiarle el nombre: lo mismo, con lo que cuesta y lo que trae si es nuevo. */
public class ClanNameScreen extends NenScreen {

    private static final int W = 300, PURPLE = 0xB07CFF;

    /** La pantalla del clan, si es un cambio de nombre. */
    private final Screen parent;
    /** Dónde está el estandarte, si se funda. */
    private final BlockPos at;
    private final Component problem;
    private String name;
    private EditBox box;
    /** En qué hueco va el estandarte elegido, o {@link ClanFlagScreen#USUAL}. */
    private int flagSlot = ClanFlagScreen.USUAL;

    /** Fundar. {@code problem}: por qué no se puede todavía, o vacío. */
    public ClanNameScreen(BlockPos at, Component problem) {
        super(Clan.tr("ui.found_title"));
        this.parent = null;
        this.at = at;
        this.problem = problem;
        this.name = "";
    }

    public ClanNameScreen(Screen parent, String name) {
        super(Clan.tr("ui.rename"));
        this.parent = parent;
        this.at = null;
        this.problem = CommonComponents.EMPTY;
        this.name = name;
    }

    /** El que lleva elegido, tal como está ahora en ese hueco. */
    private Flag flag() {
        var player = this.minecraft.player;
        return Flag.open(flagSlot < 0 ? Flag.NONE : Flag.of(player.getInventory().getItem(flagSlot), player.registryAccess()), player.registryAccess());
    }

    private boolean founds() { return at != null; }
    private int h() { return founds() ? 210 : 84; }
    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - h()) / 2; }
    private int boxY() { return top() + h() - 48; }
    private boolean ready() { return !name.isBlank() && problem.getString().isEmpty(); }

    @Override
    protected void init() {
        box = new EditBox(this.font, left() + 20, boxY() + 5, W - 40, 10, Clan.tr("ui.name"));
        box.setBordered(false);
        box.setMaxLength(Clans.NAME_MAX);
        box.setTextColor(0xFFFFFF);
        box.setHint(Clan.tr("ui.name").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        box.setValue(name);
        box.setResponder(text -> name = text);
        addRenderableWidget(box);
        setInitialFocus(box);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int l = left(), t = top();
        frame(g, l, t, W, h(), this.title, closeLabel(), mouseX, mouseY);
        if (founds()) {
            stage(g, l + 10, t + HEAD, 80, 92, PURPLE);
            FlagCloth.inScreen(g, flag(), l + 50, t + HEAD + 5, 66);
            lines(g, Clan.tr("ui.found_what"), l + 98, t + HEAD + 2, W - 108, 9, TEXT);
            INenCapability cap = ClientNenData.localPlayer();
            int times = NenConfig.COMMON.clanRebirths.get(), cost = NenConfig.COMMON.clanCost.get(), y = t + HEAD + 98;
            int have = cap == null ? 0 : cap.innate().rebirths(), pocket = cap == null ? 0 : cap.getJenny();
            if (times > 0) y = need(g, Clan.tr("ui.need_rebirths"), Math.min(have, times) + "/" + times, have >= times, l + 12, y, W - 24);
            else y = need(g, Clan.tr("ui.need_star"), HunterRank.STAR_1.getDisplayName(), cap != null && Clans.canFound(cap), l + 12, y, W - 24);
            y = need(g, Component.literal("Jenny"), String.format("%,d / %,d", Math.min(pocket, cost), cost), pocket >= cost, l + 12, y, W - 24);
            NenUI.fitText(g, this.font, problem, l + 12, y + 1, W - 24, BAD);
        }
        g.fill(l + 12, boxY(), l + W - 12, boxY() + 18, CELL);
        g.fill(l + 12, boxY() + 17, l + W - 12, boxY() + 18, EDGE);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    protected List<Act> acts() {
        List<Act> out = new ArrayList<>();
        if (founds()) out.add(new Act(Clan.tr("ui.flag"), left() + 13, top() + HEAD + 75, 74, 14, true, () -> this.minecraft.setScreen(new ClanFlagScreen(this, flagSlot, slot -> flagSlot = slot))));
        out.add(new Act(Clan.tr(founds() ? "ui.found" : "ui.save"), left() + 12, top() + h() - 26, W - 24, 18, ready(), this::send));
        return out;
    }

    private void send() {
        PacketDistributor.sendToServer(founds() ? new ClanActionPacket("found|" + name.replace('|', ' '), at) : new ClanActionPacket("rename|" + name.replace('|', ' ')));
        if (founds() && flagSlot >= 0) PacketDistributor.sendToServer(new ClanActionPacket("flag|" + flagSlot));
        this.minecraft.setScreen(parent);
    }

    @Override
    public void onClose() { this.minecraft.setScreen(parent); }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && ready()) {
            send();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
