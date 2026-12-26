package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.QuickUse;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.mau.MauRarity;
import com.myhunterxh.nen.mau.MauRegistry;
import com.myhunterxh.network.ActivateMauPacket;
import com.myhunterxh.network.SelectMauPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Elegir el Mau (触): los de tu tipo y los universales, los tengas o no, para que se vea qué te falta y dónde se consigue. A la
 * derecha, tú con su aura alrededor, qué hace y lo que cuesta.
 */
public class MauSelectScreen extends PickScreen {

    private final List<String> maus = new ArrayList<>();

    public MauSelectScreen() {
        super(Component.translatable("screen.myhunterxh.mau_select"));
    }

    private static NenType type() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? NenType.ENHANCER : cap.getNenType();
    }

    private static boolean unlocked(String id) {
        INenCapability cap = ClientNenData.localPlayer();
        return id.equals(type().getSerialName()) || cap != null && cap.getUnlockedMaus().contains(id);
    }

    private static String equipped() {
        INenCapability cap = ClientNenData.localPlayer();
        String id = cap == null ? null : cap.getEquippedMau();
        return id == null || id.isEmpty() ? type().getSerialName() : id;
    }

    @Override
    protected void init() {
        if (!maus.isEmpty()) return;
        NenType type = type();
        maus.add(type.getSerialName());
        for (String id : MauRegistry.allIds()) {
            NenType needs = MauRegistry.requiredType(id);
            if (!maus.contains(id) && (needs == null || needs == type)) maus.add(id);
        }
        select(maus.indexOf(equipped()));
    }

    @Override
    protected int count() { return maus.size(); }

    @Override
    protected int rowH() { return 24; }

    @Override
    protected QuickUse quick() { return QuickUse.MAU; }

    @Override
    protected String backLabel() { return Component.translatable("screen.myhunterxh.back").getString(); }

    @Override
    protected void back() { this.minecraft.setScreen(new HatsuLoadoutScreen()); }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        String id = maus.get(i);
        MauRarity rarity = MauRegistry.rarityOf(id);
        boolean mine = unlocked(id), worn = id.equals(equipped());
        cell(g, x, y, w, h, on, hover, rarity.color());
        NenUI.disc(g, x + 13, y + h / 2, 6, mine ? NenUI.withAlpha(rarity.color(), 0x60) : 0xFF24242E);
        NenUI.disc(g, x + 13, y + h / 2, 3, mine ? rarity.color() : 0xFF44444E);
        int room = w - 30 - (worn ? 12 : 0);
        NenUI.fitText(g, this.font, Component.translatable("mau.myhunterxh." + id), x + 25, y + h / 2 - 4, room, mine ? TEXT : OFF);
        if (worn) g.drawString(this.font, "✔", x + w - 12, y + h / 2 - 4, GOOD, false);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        String id = maus.get(i);
        MauRarity rarity = MauRegistry.rarityOf(id);
        NenType type = type();
        int tall = 100, cx = x + w / 2;
        stage(g, x, y, w, tall, rarity.color());
        NenUI.glow(g, cx, y + tall / 2, 40, rarity.color(), 60, 6);
        orbs(g, cx, y + tall / 2, type.getColor(), rarity.color(), false);
        NenUI.playerIn(g, x + 60, y + 6, x + w - 60, y + tall - 4, 42, mouseX, mouseY);
        orbs(g, cx, y + tall / 2, type.getColor(), rarity.color(), true);

        int ty = y + tall + 7;
        g.drawString(this.font, Component.translatable("mau.myhunterxh." + id), x, ty, rarity.color(), false);
        g.drawString(this.font, rarity.display(), x + w - this.font.width(rarity.display()), ty, DIM, false);
        ty = lines(g, Component.translatable("mau.myhunterxh." + id + ".desc"), x, ty + 13, w, 4, TEXT);
        int seconds = ActivateMauPacket.cooldown(id) / 20;
        g.drawString(this.font, Component.translatable("screen.myhunterxh.mau_select.cost", Math.round(ActivateMauPacket.cost(id)), seconds),
                x, Math.max(ty + 4, y + h - 42), GOLD, false);
        boolean off = ClientNenData.localPlayer() != null && QuickUse.MAU.isOff(ClientNenData.localPlayer());
        g.drawString(this.font, !unlocked(id) ? source(id) : Component.translatable(off ? "quick.myhunterxh.is_off" : "screen.myhunterxh.mau_select.use"),
                x, Math.max(ty + 4, y + h - 42) + 11, off && unlocked(id) ? BAD : DIM, false);
    }

    /** Dos esferas dando vueltas: por detrás del personaje o por delante, según les toque. */
    private static void orbs(GuiGraphics g, int cx, int cy, int inner, int outer, boolean front) {
        double a = Util.getMillis() % 4000 / 4000.0 * Math.PI * 2;
        for (int k = 0; k < 2; k++) {
            double at = a + k * Math.PI;
            if (Math.sin(at) > 0 != front) continue;
            int x = cx + (int) Math.round(Math.cos(at) * 46), y = cy + (int) Math.round(Math.sin(at) * 13);
            g.pose().pushPose();
            g.pose().translate(0, 0, front ? 250 : 0);
            NenUI.glow(g, x, y, 11, outer, 80, 4);
            NenUI.disc(g, x, y, 6, 0xFF000000 | inner);
            NenUI.disc(g, x - 1, y - 2, 2, 0xFFFFFFFF);
            g.pose().popPose();
        }
    }

    /** Dónde se consigue. */
    private static Component source(String id) {
        String from = id.endsWith("_quimera") ? "alchemy" : MauRegistry.requiredType(id) == null ? "tree" : "gacha";
        return Component.translatable("screen.myhunterxh.mau_select.from_" + from);
    }

    @Override
    protected List<Act> acts() {
        String id = maus.isEmpty() ? "" : maus.get(sel);
        boolean worn = id.equals(equipped()), mine = unlocked(id);
        String key = worn ? "worn" : mine ? "wear" : "locked";
        return List.of(new Act(Component.translatable("screen.myhunterxh.mau_select." + key), detailX(), listY() + bodyH() - 18,
                detailW(), 18, mine && !worn, () -> PacketDistributor.sendToServer(new SelectMauPacket(id))));
    }
}
