package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.company.Huntmaster;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.mentor.Learning.Need;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HeavensArena;
import com.myhunterxh.nen.system.StarTrials;
import com.myhunterxh.robe.RobeState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** La prueba de la próxima estrella: qué pide, cómo va cada cosa y dónde se hace. */
public class StarTrialScreen extends PickScreen {

    private static final int STAGE_W = 112;

    private final Screen parent;
    private final GuiActor actor = new GuiActor();
    private final MemberFigure figure = new MemberFigure();

    public StarTrialScreen(Screen parent) {
        super(Component.translatable("trial.myhunterxh.title", name()));
        this.parent = parent;
    }

    private static Component name() {
        INenCapability cap = ClientNenData.localPlayer();
        HunterRank star = cap == null ? null : StarTrials.next(cap);
        return Component.literal(star == null ? "★" : star.getDisplayName());
    }

    public StarTrialScreen row(int i) {
        sel = i;
        return this;
    }

    private static Component tr(String key, Object... args) { return Component.translatable("trial.myhunterxh." + key, args); }
    private static String key(StarTrials.Kind kind) { return kind.name().toLowerCase(Locale.ROOT); }

    private static List<StarTrials.Task> tasks() {
        INenCapability cap = ClientNenData.localPlayer();
        HunterRank star = cap == null ? null : StarTrials.next(cap);
        return star == null ? List.of() : StarTrials.tasks(cap, star);
    }

    private static int color(StarTrials.Kind kind) {
        return switch (kind) {
            case CLAN -> 0xFFB07CFF;
            case HUNT -> HuntmasterScreen.FUR;
            case TEACHER -> 0xFF55CCFF;
            case TOWER -> ColiseumPanel.RED;
        };
    }

    @Override protected String backLabel() { return parent == null ? closeLabel() : Component.translatable("screen.myhunterxh.back").getString(); }
    @Override protected void back() { this.minecraft.setScreen(parent); }
    @Override protected int count() { return tasks().size(); }
    @Override protected int headH() { return HEAD + 34; }
    @Override protected int rowH() { return 34; }

    /** La experiencia, que cuenta como una cosa más. */
    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        INenCapability cap = ClientNenData.localPlayer();
        HunterRank star = cap == null ? null : StarTrials.next(cap);
        if (star == null) {
            g.drawCenteredString(this.font, tr("none"), x + w / 2, y + 80, DIM);
            return;
        }
        int have = cap.getHunterXP(), want = star.getXpThreshold();
        boolean met = have >= want;
        // Con la experiencia ya ganada, la barra cuenta lo que falta para que se perdone algo.
        int spare = StarTrials.spare(cap, star), next = StarTrials.nextSpare(cap, star), left = (int) tasks().stream().filter(t -> !t.goal().met()).count();
        boolean yields = met && next > 0 && spare < left;
        Component say = !met ? tr("xp", star.getDisplayName()) : spare > 0 ? tr(spare == 1 ? "xp.spare" : "xp.spares", spare) : tr("xp.met");
        String count = yields ? tr("xp.next", String.format("%,d", next)).getString() : String.format("%,d / %,d XP", Math.min(have, want), want);
        int cw = this.font.width(count);
        NenUI.fitText(g, this.font, say, x, y + 2, w - cw - 8, met ? GOOD : TEXT);
        g.drawString(this.font, count, x + w - cw, y + 2, met ? GOOD : DIM, false);
        int from = yields ? next - (int) Math.round(want * NenConfig.COMMON.trialYield.get()) : 0;
        bar(g, x, y + 14, w, 6, yields ? (have - from) / (float) (next - from) : have / (float) want, met ? GOOD : GOLD);
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        StarTrials.Task t = tasks().get(i);
        Need goal = t.goal();
        cell(g, x, y, w, h, on, hover, goal.met() ? GOOD : color(t.kind()));
        NenUI.fitText(g, this.font, tr("short." + key(t.kind())), x + 8, y + 5, w - 60, on ? GOLD : TEXT);
        String count = goal.met() ? "✔" : goal.amount();
        g.drawString(this.font, count, x + w - 6 - this.font.width(count), y + 5, goal.met() ? GOOD : GOLD, false);
        bar(g, x + 8, y + 19, w - 14, 4, part(goal), goal.met() ? GOOD : color(t.kind()));
    }

    private static float part(Need goal) {
        String[] n = goal.amount().split("/");
        return goal.met() ? 1 : n.length < 2 ? 0 : Integer.parseInt(n[0]) / (float) Math.max(1, Integer.parseInt(n[1]));
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        StarTrials.Task t = tasks().get(i);
        INenCapability cap = ClientNenData.localPlayer();
        int x2 = x + STAGE_W, tx = x2 + 9, tw = w - STAGE_W - 9;
        stage(g, x, y, STAGE_W, h, color(t.kind()));
        switch (t.kind()) {
            case CLAN -> figure.render(g, Huntmaster.figure(this.minecraft.getUser().getProfileId()), RobeState.NO_UNIFORM, x + 3, y + 8, x2 - 3, y + h - 5, mouseX, mouseY);
            case TOWER -> actor.render(g, HeavensArena.rival(this.minecraft.getUser().getProfileId(), HeavensArena.nextFloor(cap)).face(), x + 3, y + 8, x2 - 3, y + h - 5, mouseX, mouseY);
            case TEACHER -> {
                if (t.who().isEmpty()) showcase(g, new ItemStack(ModItems.NEN_BOOK.get()), x + STAGE_W / 2, y + h / 2, 56, color(t.kind()));
                else actor.render(g, t.who(), x + 3, y + 8, x2 - 3, y + h - 5, mouseX, mouseY);
            }
            case HUNT -> showcase(g, new ItemStack(ModItems.HUNTING_KNIFE.get()), x + STAGE_W / 2, y + h / 2, 60, color(t.kind()));
        }
        int ty = lines(g, t.goal().what(), tx, y + 2, tw, 3, t.goal().met() ? GOOD : GOLD) + 4;
        for (Need n : t.detail()) ty = need(g, n.what(), n.amount(), n.met(), tx, ty, tw);
        if (t.kind() == StarTrials.Kind.HUNT) ty = lines(g, hunted(cap), tx, ty, tw, 5, TEXT);
        lines(g, tr("how." + key(t.kind()) + (cap.innate().rebirths() > 0 ? ".again" : "")), tx, Math.max(ty + 6, y + 82), tw, 8, DIM);
        // Fundar el clan no se perdona: se dice cuando ya sobra experiencia, que es cuando alguien lo esperaría.
        HunterRank star = StarTrials.next(cap);
        if (star != null && !t.goal().met() && StarTrials.isFirm(t, star) && StarTrials.spare(cap, star) > 0) NenUI.fitText(g, this.font, tr("firm"), tx, y + h - 12, tw, GOLD);
    }

    /** Lo cazado en esta vida, cada especie con la letra de su mejor pieza. */
    private static Component hunted(INenCapability cap) {
        MutableComponent out = Component.empty();
        for (Map.Entry<String, Grade> e : cap.stars().prey().entrySet()) {
            Prey prey = PreyBook.byId(e.getKey());
            if (prey == null) continue;
            if (!out.getSiblings().isEmpty()) out.append(Component.literal(" · "));
            out.append(prey.name()).append(Component.literal(" " + e.getValue().name()).withColor(e.getValue().color));
        }
        return out.getSiblings().isEmpty() ? tr("hunted.none") : out;
    }
}
