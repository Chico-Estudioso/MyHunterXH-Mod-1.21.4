package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ClientScreenOpener;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.network.PrestigeActionPacket;
import com.myhunterxh.network.PrestigeActionPacket.Kind;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.PrestigeGear;
import com.myhunterxh.prestige.PrestigeState;
import com.myhunterxh.prestige.PrestigeTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Equipo del Cazador: los cinco minerales, los dos objetos de cada uno y lo que se puede hacer con el elegido. */
public class GearScreen extends NenScreen {

    private static final int W = 440, H = 250;
    private static final int COLS = 5, COL_W = 81, COL_GAP = 4;
    private static final int STAGE_H = 58, TOOL_H = 23;
    private static final int LEFT_W = 262;
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V"};

    /** Se recuerda entre aperturas. */
    private static PrestigeTool sel = PrestigeTool.ZURRON;
    /** Recuperar los puntos pide confirmarlo. */
    private boolean sure;

    public GearScreen() {
        super(Component.translatable("prestige.myhunterxh.gear"));
    }

    /** Para las fotos: abre por ese objeto. */
    public GearScreen at(PrestigeTool tool) {
        sel = tool;
        return this;
    }

    /** Se abre con su tecla o desde la Tarjeta, y solo si ya se ha renacido. */
    public static void open(Minecraft mc) {
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || mc.player == null) return;
        if (cap.innate().isReborn()) mc.setScreen(new GearScreen());
        else mc.player.displayClientMessage(tr("sealed"), true);
    }

    private static Component tr(String key, Object... args) { return Component.translatable("prestige.myhunterxh." + key, args); }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int colX(int i) { return left() + 9 + i * (COL_W + COL_GAP); }
    private int toolY(int k) { return top() + HEAD + 2 + STAGE_H + 4 + k * (TOOL_H + 3); }
    private int detailY() { return toolY(2) + 3; }
    private int actY() { return top() + H - 42; }

    private static PrestigeTool tool(int col, int k) { return PrestigeTool.values()[col * 2 + k]; }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        INenCapability cap = ClientNenData.localPlayer();
        Player me = Minecraft.getInstance().player;
        if (cap == null || me == null) return;
        int l = left(), t = top(), rebirths = cap.innate().rebirths();
        frame(g, l, t, W, H, this.title, closeLabel(), mouseX, mouseY);
        Component level = tr("level", rebirths, Mineral.values().length);
        g.drawString(this.font, level, l + W - 9 - this.font.width(level), t + 6, 0xFFD8B0FF, false);
        for (Mineral m : Mineral.values()) {
            int x = colX(m.ordinal());
            boolean known = m.isKnownWith(rebirths);
            crystal(g, m, known, x, t + HEAD + 2);
            for (int k = 0; k < 2; k++) toolCell(g, cap, tool(m.ordinal(), k), known, x, toolY(k), mouseX, mouseY);
        }
        detail(g, cap, me);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
    }

    private void crystal(GuiGraphics g, Mineral m, boolean known, int x, int y) {
        stage(g, x, y, COL_W, STAGE_H, known ? m.color : 0x3A3648);
        g.drawString(this.font, ROMAN[m.ordinal()], x + 5, y + 5, known ? 0xFF000000 | m.color : OFF, false);
        Component name = known ? Component.translatable(m.item().getDescriptionId()) : Component.literal("???");
        if (known) {
            showcase(g, new ItemStack(m.item()), x + COL_W / 2, y + 26, 38, m.color);
        } else {
            g.pose().pushPose();
            g.pose().translate(x + COL_W / 2.0F, y + 14, 0);
            g.pose().scale(3, 3, 1);
            g.drawString(this.font, "?", -this.font.width("?") / 2, 0, 0xFF3A3648, false);
            g.pose().popPose();
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 200); // el nombre, por delante del cristal
        g.drawCenteredString(this.font, name, x + COL_W / 2, y + STAGE_H - 11, known ? 0xFF000000 | m.color : OFF);
        g.pose().popPose();
    }

    private void toolCell(GuiGraphics g, INenCapability cap, PrestigeTool tool, boolean known, int x, int y, int mouseX, int mouseY) {
        PrestigeState state = cap.prestige();
        boolean owned = state.owns(tool), on = tool == sel;
        cell(g, x, y, COL_W, TOOL_H, on, known && hit(mouseX, mouseY, x, y, COL_W, TOOL_H), known ? 0xFF000000 | tool.mineral.color : 0xFF3A3648);
        if (!known) {
            g.drawString(this.font, tr("locked"), x + 7, y + 8, OFF, false);
            return;
        }
        var parts = this.font.getSplitter().splitLines(Component.translatable(tool.key()), COL_W - 18, net.minecraft.network.chat.Style.EMPTY);
        int ty = y + (parts.size() > 1 ? 2 : 7);
        for (int i = 0; i < Math.min(2, parts.size()); i++) {
            g.drawString(this.font, parts.get(i).getString(), x + 7, ty + i * 10, on ? GOLD : owned ? TEXT : DIM, false);
        }
        if (owned) NenUI.disc(g, x + COL_W - 7, y + 6, 2, state.uses(tool) ? GOOD : 0xFFE0A040);
    }

    private void detail(GuiGraphics g, INenCapability cap, Player me) {
        PrestigeState state = cap.prestige();
        boolean known = PrestigeGear.isKnown(cap, sel), owned = state.owns(sel);
        int x = left() + 9, y = detailY(), h = actY() - 5 - y, accent = known ? 0xFF000000 | sel.mineral.color : 0xFF3A3648;
        cell(g, x, y, LEFT_W, h, false, false, accent);
        int rx = x + LEFT_W + 4, rw = W - 18 - LEFT_W - 4;
        cell(g, rx, y, rw, h, false, false, accent);
        if (!known) {
            g.drawString(this.font, tr("locked"), x + 8, y + 5, DIM, false);
            lines(g, tr("locked.desc", sel.mineral.prestige), x + 8, y + 17, LEFT_W - 16, 4, DIM);
            return;
        }
        g.drawString(this.font, Component.translatable(sel.key()), x + 8, y + 5, GOLD, false);
        Component status = !owned ? tr("not_made") : state.uses(sel) ? tr("on") : tr("off");
        g.drawString(this.font, status, x + LEFT_W - 6 - this.font.width(status), y + 5, !owned ? DIM : state.uses(sel) ? GOOD : 0xFFE0A040, false);
        lines(g, describe(cap), x + 8, y + 17, LEFT_W - 14, (h - 18) / 10, TEXT);

        g.drawString(this.font, tr(owned ? "made_with" : "to_make"), rx + 8, y + 5, DIM, false);
        cost(g, new ItemStack(sel.mineral.item()), Component.translatable(sel.mineral.item().getDescriptionId()),
                PrestigeGear.minerals(me, sel.mineral), sel.amount, owned, rx + 7, y + 17, rw - 13);
        cost(g, Harvest.icon(sel.part), Component.translatable(sel.part.key()).append(" ").append(Component.literal(sel.grade.name()).withColor(sel.grade.color)),
                HuntForge.count(me, sel.part, sel.grade), sel.parts, owned, rx + 7, y + 31, rw - 13);
        // Al pie, dónde se busca el mineral del objeto elegido.
        Component where = tr("where", Component.translatable(sel.mineral.item().getDescriptionId()).withColor(sel.mineral.color),
                Component.translatable(sel.mineral.key() + ".where"));
        lines(g, where, x, top() + H - 22, W - 18, 2, DIM);
    }

    private static Component describe(INenCapability cap) {
        NenConfig c = NenConfig.COMMON;
        String key = sel.key() + ".desc";
        return switch (sel) {
            case FAJA -> Component.translatable(key, percent(c.beltBelow.get()), percent(c.beltAura.get()), c.beltSeconds.get());
            case BALIZA -> Component.translatable(key, minutes(c.beaconSeconds.get()));
            case MEMORIA -> Component.translatable(key, NenKeyMappings.LOADOUT.getTranslatedKeyMessage());
            case OJO -> Component.translatable(key, c.trackerRadius.get());
            default -> Component.translatable(key);
        };
    }

    private static int percent(double v) { return (int) Math.round(v * 100); }

    private static String minutes(int seconds) { return seconds % 60 == 0 ? seconds / 60 + " min" : seconds + " s"; }

    private void cost(GuiGraphics g, ItemStack icon, Component name, int have, int want, boolean paid, int x, int y, int w) {
        item(g, icon, x, y - 2, 12);
        String n = paid ? String.valueOf(want) : have + "/" + want;
        NenUI.fitText(g, this.font, name, x + 16, y, w - 20 - this.font.width(n), TEXT);
        g.drawString(this.font, n, x + w - this.font.width(n), y, paid ? DIM : have >= want ? GOOD : BAD, false);
    }

    // ── Lo que se puede hacer ─────────────────────────────────────────────────

    private static void send(Kind kind, String arg) { PacketDistributor.sendToServer(new PrestigeActionPacket(kind, arg)); }

    @Override
    protected List<Act> acts() {
        List<Act> out = new ArrayList<>(toolActs());
        out.add(new Act(Component.translatable("screen.myhunterxh.mirror.title"), left() + 74, top() + 3, 62, 14, true,
                () -> this.minecraft.setScreen(new MirrorScreen())));
        return out;
    }

    private List<Act> toolActs() {
        INenCapability cap = ClientNenData.localPlayer();
        Player me = Minecraft.getInstance().player;
        if (cap == null || me == null || !PrestigeGear.isKnown(cap, sel)) return List.of();
        PrestigeState state = cap.prestige();
        List<Act> out = new ArrayList<>();
        if (!state.owns(sel)) {
            row(out, List.of(tr("make")), List.of(PrestigeGear.canCraft(me, cap, sel)), List.of(() -> send(Kind.CRAFT, sel.id)));
            return out;
        }
        switch (sel) {
            case ZURRON -> row(out, List.of(tr("open_pouch"), flip(state)), List.of(true, true),
                    List.of(() -> send(Kind.POUCH, ""), () -> send(Kind.SWITCH, sel.id)));
            case BALIZA -> beacons(out, cap);
            case FAJA, FRAGUA, OJO, BOTAS -> row(out, List.of(flip(state)), List.of(true), List.of(() -> send(Kind.SWITCH, sel.id)));
            case MEMORIA -> {
                List<Component> names = new ArrayList<>();
                List<Boolean> can = new ArrayList<>();
                List<Runnable> runs = new ArrayList<>();
                for (int i = 0; i < PrestigeState.LOADOUTS; i++) {
                    String to = String.valueOf(i);
                    boolean now = i == state.loadout();
                    long full = (now ? cap.getEquippedHatsus() : state.loadout(i)).stream().filter(id -> !id.isEmpty()).count();
                    names.add(tr(now ? "bar_now" : "bar", i + 1, full));
                    can.add(!now);
                    runs.add(() -> send(Kind.LOADOUT, to));
                }
                row(out, names, can, runs);
            }
            case BOLSILLO -> row(out, List.of(Component.translatable("container.crafting"), Component.translatable("hunt.myhunterxh.forge"),
                            Component.translatable("block.myhunterxh.alchemy_table"), Component.translatable("container.enderchest")), List.of(true, true, true, true),
                    List.of(() -> send(Kind.POCKET, "mesa"), ClientScreenOpener::openForge, ClientScreenOpener::openAlchemyTable, () -> send(Kind.POCKET, "cofre")));
            case MANO -> row(out, List.of(tr(sure ? "refund_sure" : "refund", spent(cap)), tr("role")), List.of(spent(cap) > 0, true), List.of(() -> {
                if (sure) send(Kind.POINTS, "");
                sure = !sure;
            }, ClientScreenOpener::openRoleSelect));
            case SELLO -> { }
        }
        return out;
    }

    private static int spent(INenCapability cap) { return cap.getAttributePointsEarned() - HunterAttributes.pointsFree(cap); }

    private static Component flip(PrestigeState state) { return tr(state.uses(sel) ? "turn_off" : "turn_on"); }

    /** Botones iguales repartidos a lo ancho. */
    private void row(List<Act> out, List<Component> names, List<Boolean> can, List<Runnable> runs) {
        int n = names.size(), w = (W - 18 - (n - 1) * 4) / n;
        for (int i = 0; i < n; i++) out.add(new Act(names.get(i), left() + 9 + i * (w + 4), actY(), w, 16, can.get(i), runs.get(i)));
    }

    /** Tres sitios: ir, y guardar el de ahora. */
    private void beacons(List<Act> out, INenCapability cap) {
        int each = (W - 18 - 8) / PrestigeState.BEACONS, save = 46;
        int rest = cap.getHatsuCooldown(PrestigeGear.BEACON_REST);
        for (int i = 0; i < PrestigeState.BEACONS; i++) {
            PrestigeState.Beacon b = cap.prestige().beacon(i);
            String slot = String.valueOf(i);
            int x = left() + 9 + i * (each + 4);
            Component name = b == null ? tr("beacon.empty", i + 1)
                    : rest > 0 ? tr("beacon.rest", i + 1, (rest + 19) / 20)
                    : Component.literal(i + 1 + " · " + place(b));
            out.add(new Act(name, x, actY(), each - save - 2, 16, b != null && rest == 0, () -> {
                send(Kind.BEACON_GO, slot);
                onClose();
            }));
            out.add(new Act(tr("beacon.save"), x + each - save, actY(), save, 16, true, () -> send(Kind.BEACON_SAVE, slot)));
        }
    }

    private static String place(PrestigeState.Beacon b) {
        String path = b.dimension().getPath();
        String dim = net.minecraft.client.resources.language.I18n.exists("dim.myhunterxh." + path)
                ? Component.translatable("dim.myhunterxh." + path).getString() : path;
        return dim + " " + b.pos().getX() + ", " + b.pos().getZ();
    }

    // ── Entrada ───────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        for (PrestigeTool tool : PrestigeTool.values()) {
            int col = tool.ordinal() / 2, k = tool.ordinal() % 2;
            if (!hit(mx, my, colX(col), toolY(k), COL_W, TOOL_H)) continue;
            click();
            pick(tool);
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }

    private void pick(PrestigeTool tool) {
        sel = tool;
        sure = false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int i = sel.ordinal(), n = PrestigeTool.values().length;
        int to = switch (key) {
            case GLFW.GLFW_KEY_RIGHT -> i + 2;
            case GLFW.GLFW_KEY_LEFT -> i - 2;
            case GLFW.GLFW_KEY_DOWN -> i % 2 == 0 ? i + 1 : i;
            case GLFW.GLFW_KEY_UP -> i % 2 == 1 ? i - 1 : i;
            default -> -99;
        };
        if (to != -99) {
            if (to >= 0 && to < n) pick(PrestigeTool.values()[to]);
            return true;
        }
        if (NenKeyMappings.GEAR.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
