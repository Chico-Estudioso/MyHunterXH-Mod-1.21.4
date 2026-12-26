package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.company.BuildingKind;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.Huntmaster;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.HuntState;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ClanActionPacket;
import com.myhunterxh.prestige.Offering;
import com.myhunterxh.robe.RobeState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Mauro: los trucos que enseña y las piezas que compra. Si todavía no se ha quedado, lo que pide para quedarse. */
public class HuntmasterScreen extends PickScreen {

    static final int FUR = 0xFFD9A05C;
    private static final int FIGURE_W = 80;

    private Clan clan;
    private boolean selling;
    private Component note = CommonComponents.EMPTY;
    private final MemberFigure figure = new MemberFigure();
    private final HuntState nothing = new HuntState();

    public HuntmasterScreen(Clan clan) {
        super(Clan.tr("mauro.sign", Huntmaster.NAME));
        this.clan = clan;
    }

    public void update(Clan now, Component said) {
        clan = now;
        if (!said.getString().isEmpty()) note = said;
    }

    /** Para las fotos: la pestaña y la fila. */
    public HuntmasterScreen at(boolean selling, int row) {
        this.selling = selling;
        this.sel = row;
        return this;
    }

    private static void ask(String action) { PacketDistributor.sendToServer(new ClanActionPacket(action)); }

    private HuntState hunt() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? nothing : cap.hunt();
    }

    private int lodge() { return clan.levelOf(BuildingKind.PABELLON); }
    private List<ItemStack> wares() { return this.minecraft == null || this.minecraft.player == null ? List.of() : Huntmaster.wares(this.minecraft.player); }

    static ItemStack icon(Trick t) {
        return new ItemStack(switch (t) {
            case PULSO -> ModItems.HUNTING_KNIFE.get();
            case RASTRO -> Items.SPYGLASS;
            case SOMBRA -> Items.ENDER_EYE;
            case LIMPIO -> Items.SHEARS;
            case CEBO -> ModItems.BEAST_BAIT.get();
            case TODO -> Items.BUNDLE;
            case MANADA -> Items.WHEAT;
            case DESTILAR -> ModItems.AURA_VIAL.get();
            case DOBLE -> Items.LEATHER;
        });
    }

    @Override
    public void onClose() {
        ask("close");
        super.onClose();
    }

    // ── Marco ─────────────────────────────────────────────────────────────────

    @Override protected int count() { return !clan.hasMauro ? 0 : selling ? wares().size() : Trick.values().length; }
    @Override protected int headH() { return HEAD + 19; }
    @Override protected int footH() { return 26; }
    @Override protected int listW() { return 164; }
    @Override protected int rowH() { return 21; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        int fy = top() + H - 22;
        g.fill(x, fy, x + w, fy + 1, 0xFF2C2838);
        Component low = !note.getString().isEmpty() ? note : !clan.hasMauro ? CommonComponents.EMPTY
                : selling ? Clan.tr("mauro.left", Huntmaster.left(hunt(), clan)) : Clan.tr("mauro.lodge", lodge(), BuildingKind.LEVELS);
        NenUI.fitText(g, this.font, low, x + Math.max(0, (w - this.font.width(low)) / 2), fy + 7, w, note.getString().isEmpty() ? DIM : GOLD);
        if (!clan.hasMauro) {
            meet(g, x, y, w, mouseX, mouseY);
            return;
        }
        tabs(g, List.of(Clan.tr("mauro.tricks"), Clan.tr("mauro.pieces")), selling ? 1 : 0, x, y, w, mouseX, mouseY);
        if (selling && count() == 0) lines(g, Clan.tr("mauro.no_pieces"), x + 40, top() + 100, w - 80, 4, DIM);
    }

    /** Junto a la hoguera, antes de quedarse. */
    private void meet(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        int h = H - HEAD - 34;
        stage(g, x, y, 150, h, FUR);
        figure.render(g, clan.mauro, RobeState.NO_UNIFORM, x + 4, y + 8, x + 146, y + h - 5, mouseX, mouseY);
        int tx = x + 164, tw = w - 170, ty = y + 14;
        g.drawString(this.font, Clan.tr("mauro.sign", Huntmaster.NAME), tx, ty, FUR, false);
        ty = lines(g, Component.literal("«").append(Clan.tr("mauro.hello")).append("»"), tx, ty + 16, tw, 5, TEXT) + 10;
        boolean met = Huntmaster.refusal(hunt()) == null;
        ty = need(g, Clan.tr("mauro.show"), met ? "1/1" : "0/1", met, tx, ty, tw) + 6;
        lines(g, Clan.tr(met ? "mauro.stays" : "mauro.how"), tx, ty, tw, 6, DIM);
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int i = clan.hasMauro ? tabAt(2, left() + 8, top() + HEAD, W - 16, mx, my) : -1;
        if (i < 0) return false;
        click();
        selling = i == 1;
        sel = scroll = 0;
        note = CommonComponents.EMPTY;
        return true;
    }

    @Override
    protected void picked(int i, int button, boolean again) { note = CommonComponents.EMPTY; }

    // ── Filas y fichas ────────────────────────────────────────────────────────

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        int ty = y + h / 2 - 4;
        if (selling) {
            ItemStack s = wares().get(i);
            Grade grade = HuntGrade.of(s);
            cell(g, x, y, w, h, on, hover, 0xFF000000 | grade.color);
            item(g, s, x + 5, y + 1, 16);
            String n = "×" + s.getCount();
            g.drawString(this.font, n, x + w - 5 - this.font.width(n), ty, TEXT, false);
            NenUI.fitText(g, this.font, s.getHoverName(), x + 25, ty, w - 34 - this.font.width(n), on ? GOLD : TEXT);
            return;
        }
        Trick t = Trick.values()[i];
        HuntState hunt = hunt();
        boolean known = hunt.knows(t), ready = t.isReady(hunt, lodge());
        cell(g, x, y, w, h, on, hover, known ? GOOD : ready ? GOLD : OFF);
        item(g, icon(t), x + 5, y + 1, 16);
        String state = known ? "✔" : ready ? "!" : t.done(hunt) + "/" + t.times;
        g.drawString(this.font, state, x + w - 5 - this.font.width(state), ty, known ? GOOD : ready ? GOLD : DIM, false);
        NenUI.fitText(g, this.font, t.label(), x + 25, ty, w - 34 - this.font.width(state), on ? GOLD : known || ready ? TEXT : DIM);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        stage(g, x, y, FIGURE_W, h, FUR);
        figure.render(g, clan.mauro, RobeState.NO_UNIFORM, x + 2, y + 6, x + FIGURE_W - 2, y + h - 4, mouseX, mouseY);
        int tx = x + FIGURE_W + 8, tw = w - FIGURE_W - 8, ty;
        if (selling) {
            ItemStack s = wares().get(i);
            Grade grade = HuntGrade.of(s);
            stage(g, tx, y, tw, 62, grade.color);
            showcase(g, s, tx + tw / 2, y + 31, 40, 0xFF000000 | grade.color);
            ty = lines(g, s.getHoverName(), tx, y + 68, tw, 2, 0xFF000000 | grade.color) + 4;
            g.drawString(this.font, Clan.tr("mauro.pays", Huntmaster.price(grade, lodge())), tx, ty, GOLD, false);
            if (lodge() < BuildingKind.LEVELS) lines(g, Clan.tr("mauro.pays_more", (int) Math.round(NenConfig.COMMON.huntmasterLodge.get() * 100)), tx, ty + 13, tw, 3, DIM);
            return;
        }
        Trick t = Trick.values()[i];
        HuntState hunt = hunt();
        ty = lines(g, t.label(), tx, y + 4, tw, 1, GOLD) + 4;
        ty = lines(g, t.gives(), tx, ty, tw, 6, TEXT) + 8;
        if (hunt.knows(t)) return;
        ty = lines(g, t.asks(), tx, ty, tw, 3, FUR) + 2;
        bar(g, tx, ty, tw, 5, t.done(hunt) / (float) t.times, t.done(hunt) >= t.times ? GOOD : GOLD);
        ty += 12;
        if (t.lodge > 0) need(g, BuildingKind.PABELLON.label(), lodge() + "/" + t.lodge, lodge() >= t.lodge, tx, ty, tw);
    }

    @Override
    protected List<Act> acts() {
        List<Act> out = new ArrayList<>();
        out.add(new Act(Clan.tr("mauro.clan"), left() + W - 70, top() + 4, 62, 14, true, () -> ask("open")));
        if (!clan.hasMauro) {
            out.add(new Act(Clan.tr("mauro.join"), left() + 172, top() + H - 52, W - 186, 18, Huntmaster.refusal(hunt()) == null, () -> ask("mauro|join")));
            return out;
        }
        if (count() == 0) return out;
        int i = Math.min(sel, count() - 1), x = detailX() + FIGURE_W + 8, w = detailW() - FIGURE_W - 8, y = listY() + bodyH() - 18;
        if (selling) {
            ItemStack s = wares().get(i);
            int left = Math.min(s.getCount(), Huntmaster.left(hunt(), clan)), half = (w - 4) / 2;
            out.add(new Act(Clan.tr("mauro.sell"), x, y, half, 18, left > 0, () -> ask("mauro|sell|" + Offering.idOf(s) + "|1")));
            out.add(new Act(Clan.tr("mauro.sell_all", Math.max(1, left)), x + half + 4, y, half, 18, left > 1, () -> ask("mauro|sell|" + Offering.idOf(s) + "|" + s.getCount())));
        } else {
            Trick t = Trick.values()[i];
            boolean known = hunt().knows(t);
            out.add(new Act(Clan.tr(known ? "mauro.known" : "mauro.learn"), x, y, w, 18, t.isReady(hunt(), lodge()), () -> ask("mauro|learn|" + t.id())));
        }
        return out;
    }
}
