package com.myhunterxh.client.screen;

import com.myhunterxh.client.hunt.GameView;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.entity.CarcassEntity;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.hunt.Wound;
import com.myhunterxh.hunt.game.MiniGame;
import com.myhunterxh.hunt.game.Recording;
import com.myhunterxh.network.HarvestPartPacket;
import com.myhunterxh.network.HarvestResultPacket;
import com.myhunterxh.network.OpenHarvestPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * El despiece: la presa en 3D, sus partes y cómo cayó. Cada parte abre su minijuego en un recuadro encima. La partida se graba
 * y se manda entera: la nota la pone el servidor.
 */
public class HarvestScreen extends NenScreen {

    private static final int W = 440, H = 250, STAGE_W = 238, STAGE_H = 150, ROW = 23;
    private static final int GAME_W = MiniGame.W + 16, GAME_H = MiniGame.H + 56;

    private enum Step { CHOOSING, READY, PLAYING, WAITING, RESULT }

    private final OpenHarvestPacket data;
    private final Prey prey;
    private final int[] results;
    private final GuiActor actor = new GuiActor();
    private final long opened = Util.getMillis();
    private int sel;
    private Step step = Step.CHOOSING;
    private Recording play;
    private GameView view;
    /** El clic con el que se empieza no cuenta como jugada: hay que soltarlo antes. */
    private boolean armed;
    private boolean down;
    private long last;
    private double owed;
    private double wasX, wasY;
    private HarvestResultPacket result;
    private long resultAt;
    /** Para las fotos de la CI: la partida se queda parada donde esté. */
    private boolean frozen;

    public HarvestScreen(OpenHarvestPacket data) {
        super(Component.empty());
        this.data = data;
        this.prey = PreyBook.byId(data.prey());
        this.results = data.results().clone();
        sel = next(0);
    }

    // ── Cuentas ─────────────────────────────────────────────────

    /** La siguiente parte sin tocar, empezando por esa; si no queda ninguna, la misma. */
    private int next(int from) {
        for (int i = 0; i < results.length; i++) {
            int at = (from + i) % results.length;
            if (results[at] == CarcassEntity.UNTOUCHED) return at;
        }
        return from;
    }

    private PartKind part() { return prey.parts().get(sel); }
    private boolean untouched() { return results[sel] == CarcassEntity.UNTOUCHED; }
    private double spoiled(PartKind kind) { return data.spoil() * kind.spoiled(data.wounds(), data.unseen()); }

    /** Lo mejor que puede salir de esa parte, con lo estropeada que está. */
    private Grade best(PartKind kind) { return Grade.ceiling(data.level()).with(1 - spoiled(kind)); }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int gameX() { return (this.width - GAME_W) / 2; }
    private int gameY() { return (this.height - GAME_H) / 2; }
    private int secondsLeft() { return (int) Math.max(0, data.seconds() - (Util.getMillis() - opened) / 1000); }

    // ── Jugar ─────────────────────────────────────────────────

    private void begin() {
        if (!untouched()) return;
        if (!data.games()) {
            send(new int[0]);
            return;
        }
        MiniGame game = part().game.start(Harvest.seedOf(data.seed(), sel), data.level(), data.steady());
        play = new Recording(game);
        view = GameView.of(game, part());
        step = Step.READY;
        down = false;
    }

    private void start() {
        step = Step.PLAYING;
        armed = false;
        last = Util.getMillis();
        owed = 0;
        wasX = mouseX();
        wasY = mouseY();
    }

    private void send(int[] samples) {
        step = Step.WAITING;
        PacketDistributor.sendToServer(new HarvestPartPacket(data.entityId(), sel, samples));
    }

    private double mouseX() { return this.minecraft.mouseHandler.xpos() * this.width / Math.max(1, this.minecraft.getWindow().getScreenWidth()) - gameX() - 8; }
    private double mouseY() { return this.minecraft.mouseHandler.ypos() * this.height / Math.max(1, this.minecraft.getWindow().getScreenHeight()) - gameY() - 24; }

    /** Avanza la partida al ritmo del reloj, a pasos iguales: así el servidor puede repetirla. */
    private void advance() {
        if (step != Step.PLAYING || frozen) return;
        long now = Util.getMillis();
        owed = Math.min(0.25, owed + (now - last) / 1000.0);
        last = now;
        int steps = (int) (owed / Recording.STEP);
        double x = mouseX(), y = mouseY();
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            play.step(wasX + (x - wasX) * t, wasY + (y - wasY) * t, down && armed);
        }
        if (steps > 0) {
            owed -= steps * Recording.STEP;
            wasX = x;
            wasY = y;
        }
        if (play.game().isOver()) send(play.samples());
    }

    /** Lo que dice el servidor de la parte que se acaba de jugar. */
    public void result(HarvestResultPacket r) {
        if (r.part() < 0 || r.part() >= results.length) return;
        results[r.part()] = r.result();
        result = r;
        resultAt = Util.getMillis();
        step = Step.RESULT;
    }

    private void closeResult() {
        step = Step.CHOOSING;
        play = null;
        view = null;
        sel = next(sel);
    }

    /** Para las fotos: la partida de una parte, jugada {@code seconds} segundos por alguien que lo hace bien. */
    public HarvestScreen demo(int part, double seconds) {
        sel = part;
        begin();
        step = Step.PLAYING;
        frozen = true;
        for (int i = 0; i < seconds / Recording.STEP; i++) {
            double[] at = play.game().ideal();
            play.step(at[0], at[1], at[2] > 0);
        }
        return this;
    }

    // ── Entrada ────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (step == Step.READY) {
            start();
            return true;
        }
        if (step == Step.PLAYING) {
            down = true;
            return true;
        }
        if (step == Step.RESULT) {
            if (Util.getMillis() - resultAt > 350) closeResult();
            return true;
        }
        if (step == Step.WAITING) return true;
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        for (int i = 0; i < results.length; i++) {
            if (!hit(mx, my, rowX(), rowY(i), rowW(), ROW - 2)) continue;
            click();
            if (sel == i && untouched()) begin();
            sel = i;
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        down = false;
        armed = true;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            switch (step) {
                case CHOOSING -> begin();
                case READY -> start();
                case PLAYING -> { if (armed) down = true; }
                case RESULT -> { if (Util.getMillis() - resultAt > 350) closeResult(); }
                case WAITING -> { }
            }
            return true;
        }
        if (step == Step.CHOOSING && (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP)) {
            sel = Math.floorMod(sel + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1), results.length);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            down = false;
            armed = true;
        }
        return super.keyReleased(key, scan, mods);
    }

    /** Irse a medias cuenta como intento: si no, se podría repetir hasta que saliera bien. */
    @Override
    public void removed() {
        if (step == Step.PLAYING && !frozen) send(play.samples());
        super.removed();
    }

    // ── Dibujo ─────────────────────────────────────────────────

    private int rowX() { return left() + 252; }
    private int rowW() { return W - 260; }
    private int rowY(int i) { return top() + HEAD + i * ROW; }

    @Override
    protected List<Act> acts() {
        if (step != Step.CHOOSING) return List.of();
        Component label = untouched() ? Component.translatable(part().game.key() + ".do") : Component.translatable("hunt.myhunterxh.done");
        return List.of(new Act(label, rowX(), top() + H - 29, rowW(), 21, untouched(), this::begin));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        advance();
        int l = left(), t = top();
        frame(g, l, t, W, H, prey.name(), closeLabel(), mouseX, mouseY);
        int s = secondsLeft();
        String cools = Component.translatable("hunt.myhunterxh.cools", s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60).getString();
        g.drawString(this.font, cools, l + W - 10 - this.font.width(cools), t + 6, s < 30 ? BAD : DIM, false);
        renderPrey(g, l + 8, t + HEAD);
        renderParts(g, mouseX, mouseY);
        renderFoot(g, l + 8, t + HEAD + STAGE_H + 5);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
        if (step != Step.CHOOSING && (play != null || step == Step.RESULT)) renderGame(g);
    }

    private void renderPrey(GuiGraphics g, int x, int y) {
        int color = prey.alpha() != null ? prey.alpha().color : 0x78A0F0;
        stage(g, x, y, STAGE_W, STAGE_H, color);
        actor.render(g, BuiltInRegistries.ENTITY_TYPE.getKey(prey.type()).toString(), x + 6, y + 30, x + STAGE_W - 6, y + STAGE_H - 6,
                x + STAGE_W * 4, y + STAGE_H / 2 - 20, 6); // mirando lejos a la derecha: de medio lado se le ve el cuerpo entero
        g.pose().pushPose();
        g.pose().translate(0, 0, 400); // los números, por delante de la figura
        // El mismo tamaño que le da NenUI.entityModel a la figura.
        float bw = prey.type().getWidth(), bh = prey.type().getHeight();
        int boxW = STAGE_W - 12, boxH = STAGE_H - 36;
        float scale = Math.max(8, (int) Math.min(boxH * 0.88F / Math.max(0.5F, bh), boxW * 0.55F / Math.max(0.4F, bw)));
        for (int i = 0; i < results.length; i++) {
            float[] at = spot(prey.parts().get(i));
            int px = x + STAGE_W / 2 + Math.round(at[0] * bw * scale), py = y + 30 + boxH / 2 + Math.round((0.5F - at[1]) * bh * scale);
            boolean on = i == sel;
            int c = results[i] == CarcassEntity.UNTOUCHED ? on ? GOLD : TEXT : results[i] == CarcassEntity.LOST ? BAD : 0xFF000000 | Grade.of(results[i]).color;
            if (on) NenUI.glow(g, px, py, 13, 0xFFD23C, 90, 5);
            NenUI.disc(g, px, py, 7, c);
            NenUI.disc(g, px, py, 6, 0xFF0C0A12);
            g.drawCenteredString(this.font, String.valueOf(i + 1), px + 1, py - 4, c);
        }
        g.pose().popPose();
        Component kind = Component.translatable("hunt.myhunterxh.kind." + prey.kind().name().toLowerCase(java.util.Locale.ROOT));
        g.drawString(this.font, Component.empty().append(kind).append(" · ").append(Component.translatable("hunt.myhunterxh.level", data.level())),
                x + 6, y + 6, 0xFF000000 | NenUI.lerp(0xFFFFFFFF, 0xFF000000 | color, 0.5F), false);
        Component top = Component.translatable("hunt.myhunterxh.ceiling");
        g.drawString(this.font, top, x + 6, y + 17, DIM, false);
        letter(g, Grade.ceiling(data.level()), x + 12 + this.font.width(top), y + 17);
    }

    /** Dónde queda cada parte, en anchos y altos de la criatura desde su centro y desde el suelo. */
    private static float[] spot(PartKind kind) {
        return switch (kind) {
            case HIDE, SCALE -> new float[] {-0.36F, 0.50F};
            case FEATHER -> new float[] {-0.40F, 0.58F};
            case SILK -> new float[] {-0.45F, 0.34F};
            case CLAW -> new float[] {0.26F, 0.05F};
            case HORN -> new float[] {0.28F, 1.02F};
            case SHELL -> new float[] {-0.15F, 0.96F};
            case FANG -> new float[] {0.42F, 0.60F};
            case BONE -> new float[] {-0.36F, 0.12F};
            case EYE -> new float[] {0.30F, 0.82F};
            case GLAND -> new float[] {0.12F, 0.56F};
            case INK -> new float[] {0.32F, 0.30F};
            case CORE -> new float[] {0.0F, 0.34F};
            case RESIDUE -> new float[] {0.0F, 0.62F};
            case POUCH -> new float[] {0.42F, 0.44F};
            case BADGE -> new float[] {-0.24F, 0.74F};
        };
    }

    private void renderParts(GuiGraphics g, int mouseX, int mouseY) {
        int x = rowX(), w = rowW();
        for (int i = 0; i < results.length; i++) {
            int y = rowY(i);
            PartKind kind = prey.parts().get(i);
            boolean done = results[i] != CarcassEntity.UNTOUCHED, lost = results[i] == CarcassEntity.LOST;
            Grade best = best(kind);
            int accent = lost ? BAD : done ? 0xFF000000 | Grade.of(results[i]).color : i == sel ? GOLD : EDGE;
            cell(g, x, y, w, ROW - 2, i == sel, step == Step.CHOOSING && hit(mouseX, mouseY, x, y, w, ROW - 2), accent);
            item(g, Harvest.icon(kind), x + 6, y + 3, 14);
            NenUI.fitText(g, this.font, Component.literal(i + 1 + "  ").append(Component.translatable(kind.key())), x + 26, y + 2, w - 60,
                    i == sel ? GOLD : done ? DIM : TEXT);
            Component under = lost ? Component.translatable("hunt.myhunterxh.lost") : done ? Component.translatable("hunt.myhunterxh.taken")
                    : Component.translatable(kind.game.key());
            g.drawString(this.font, under, x + 26, y + 12, lost ? BAD : DIM, false);
            if (done && !lost) letter(g, Grade.of(results[i]), x + w - 16, y + 7);
            else if (!done && best != null) {
                Component upTo = Component.translatable("hunt.myhunterxh.up_to");
                g.drawString(this.font, upTo, x + w - 20 - this.font.width(upTo), y + 7, OFF, false);
                letter(g, best, x + w - 16, y + 7);
            } else if (!done) g.drawString(this.font, "✗", x + w - 14, y + 7, BAD, false);
        }
    }

    private void letter(GuiGraphics g, Grade grade, int x, int y) {
        g.drawString(this.font, Component.literal(grade.name()).withStyle(net.minecraft.ChatFormatting.BOLD), x, y, 0xFF000000 | grade.color, true);
    }

    private void renderFoot(GuiGraphics g, int x, int y) {
        PartKind kind = part();
        int h = top() + H - 8 - y;
        cell(g, x, y, STAGE_W, h, false, false, GOLD);
        MutableComponent text = Component.translatable(kind.game.key() + ".how");
        double lost = spoiled(kind);
        g.drawString(this.font, Component.translatable(kind.key()), x + 8, y + 5, GOLD, false);
        lines(g, text, x + 8, y + 16, STAGE_W - 14, 2, TEXT);
        Component state = lost < 0.02 ? Component.translatable("hunt.myhunterxh.whole")
                : kind.spoiledBy.contains(Wound.AURA) && !data.unseen() ? Component.translatable("hunt.myhunterxh.seen", Math.round(lost * 100))
                : Component.translatable("hunt.myhunterxh.spoiled", Math.round(lost * 100));
        lines(g, state, x + 8, y + 38, STAGE_W - 14, 2, lost < 0.02 ? GOOD : BAD);

        // Cómo cayó: lo que más vida le quitó.
        int px = rowX(), pw = rowW(), py = rowY(Math.max(5, results.length)) + 3;
        g.drawString(this.font, Component.translatable("hunt.myhunterxh.how_fell"), px, py, DIM, false);
        py += 11;
        float all = 0;
        for (float v : data.wounds()) all += v;
        List<Wound> order = java.util.Arrays.stream(Wound.values()).filter(v -> data.wounds()[v.ordinal()] > 0)
                .sorted((a, b) -> Float.compare(data.wounds()[b.ordinal()], data.wounds()[a.ordinal()])).limit(3).toList();
        for (Wound v : order) {
            float p = data.wounds()[v.ordinal()] / all;
            NenUI.fitText(g, this.font, Component.translatable(v.key()), px, py, 46, TEXT);
            bar(g, px + 50, py + 1, pw - 82, 6, p, 0xFF000000 | v.color);
            String pct = Math.round(p * 100) + "%";
            g.drawString(this.font, pct, px + pw - this.font.width(pct), py, DIM, false);
            py += 11;
        }
        // Con qué se corta.
        int ky = top() + H - 50;
        cell(g, px, ky, pw, 18, false, false, 0xFF96C8FF);
        item(g, data.tool(), px + 5, ky + 2, 14);
        String help = data.steady() > 0 ? "+" + Math.round(data.steady() * 100) + "%" : "";
        NenUI.fitText(g, this.font, data.tool().getHoverName(), px + 24, ky + 5, pw - 32 - this.font.width(help), TEXT);
        g.drawString(this.font, help, px + pw - 6 - this.font.width(help), ky + 5, GOOD, false);
    }

    // ── El recuadro del minijuego ─────────────────────────────────────

    private void renderGame(GuiGraphics g) {
        int x = gameX(), y = gameY();
        g.pose().pushPose();
        g.pose().translate(0, 0, 600); // por encima de la figura en 3D
        g.fill(0, 0, this.width, this.height, 0xB0000000);
        NenUI.cardPanel(g, x, y, GAME_W, GAME_H);
        g.drawCenteredString(this.font, Component.empty().append(Component.translatable(part().key())).append(" · ")
                .append(Component.translatable(part().game.key())), x + GAME_W / 2, y + 7, GOLD);
        int gx = x + 8, gy = y + 24;
        if (step == Step.RESULT && result != null) {
            renderResult(g, gx, gy);
        } else if (view != null) {
            g.fill(gx, gy, gx + MiniGame.W, gy + MiniGame.H, STAGE);
            g.enableScissor(gx, gy, gx + MiniGame.W, gy + MiniGame.H);
            view.render(g, this.font, gx, gy, step == Step.PLAYING);
            g.disableScissor();
            if (step == Step.READY) {
                g.fill(gx, gy, gx + MiniGame.W, gy + MiniGame.H, 0xB00A0A14);
                int ty = lines(g, Component.translatable(part().game.key() + ".how"), gx + 18, gy + 42, MiniGame.W - 36, 4, TEXT);
                if (Util.getMillis() / 500 % 2 == 0) g.drawCenteredString(this.font, Component.translatable("hunt.myhunterxh.click_start"), x + GAME_W / 2, ty + 14, GOLD);
            }
            int fy = gy + MiniGame.H + 6;
            double part = play.game().timePart();
            bar(g, gx, fy, MiniGame.W, 4, (float) part, part < 0.25 ? BAD : 0xFF5FC8FF);
            Grade grade = Grade.ceiling(data.level()).with(Harvest.note(part(), play.game().heading(), data.wounds(), data.unseen(), data.spoil()));
            Component going = Component.translatable("hunt.myhunterxh.going");
            g.drawString(this.font, going, gx, fy + 9, DIM, false);
            if (grade != null) letter(g, grade, gx + this.font.width(going) + 6, fy + 9);
            else g.drawString(this.font, Component.translatable("hunt.myhunterxh.lost"), gx + this.font.width(going) + 6, fy + 9, BAD, false);
            String pulse = Component.translatable("hunt.myhunterxh.pulse", play.game().heading()).getString();
            g.drawString(this.font, pulse, gx + MiniGame.W - this.font.width(pulse), fy + 9, DIM, false);
        }
        g.pose().popPose();
    }

    private void renderResult(GuiGraphics g, int x, int y) {
        Grade grade = Grade.of(result.result());
        PartKind kind = prey.parts().get(result.part());
        int color = grade == null ? 0xFF7A70 : grade.color, cx = x + MiniGame.W / 2;
        stage(g, x, y, MiniGame.W, MiniGame.H, color);
        float in = Math.min(1, (Util.getMillis() - resultAt) / 220.0F);
        NenUI.glow(g, cx, y + 52, (int) (44 * in), color, 80, 8);
        g.pose().pushPose();
        g.pose().translate(cx, y + 52, 0);
        float size = 5.5F - 2.0F * in; // cae sobre el recuadro
        g.pose().scale(size, size, 1);
        g.drawCenteredString(this.font, Component.literal(grade == null ? "✗" : grade.name()).withStyle(net.minecraft.ChatFormatting.BOLD), 0, -4, 0xFF000000 | color);
        g.pose().popPose();
        Component what = grade == null ? Component.translatable("hunt.myhunterxh.result.lost")
                : kind == PartKind.POUCH ? Component.translatable("hunt.myhunterxh.result.jenny", result.jenny())
                : Component.translatable("hunt.myhunterxh.result.got", Component.translatable(kind.key()));
        g.drawCenteredString(this.font, what, cx, y + 92, TEXT);
        g.drawCenteredString(this.font, Component.translatable("hunt.myhunterxh.pulse", result.score()), cx, y + 105, DIM);
        if (result.studied()) g.drawCenteredString(this.font, Component.translatable("hunt.myhunterxh.result.studied"), cx, y + 122, GOLD);
        else if (result.better()) g.drawCenteredString(this.font, Component.translatable("hunt.myhunterxh.result.better"), cx, y + 122, GOOD);
        g.drawCenteredString(this.font, Component.translatable("hunt.myhunterxh.click_next"), cx, y + MiniGame.H + 12, OFF);
    }
}
