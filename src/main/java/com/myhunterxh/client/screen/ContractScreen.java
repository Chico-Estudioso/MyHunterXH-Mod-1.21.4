package com.myhunterxh.client.screen;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.card.CardUse;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.mission.MafiaMissions;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lo que comparten el Tablón, el Ordenador y los trabajos de la mafia: los encargos en fila, cada uno con su objetivo en 3D,
 * lo que pide y lo que paga; y, si ya tienes uno, su ficha en grande con el progreso. Se lee en vivo, así que la pantalla se
 * queda abierta al aceptar, entregar o cancelar.
 */
abstract class ContractScreen extends NenScreen {

    protected static final int W = 440;
    protected static final int H = 250;
    private static final int GAP = 6;

    /** Un encargo que se puede aceptar. {@code locked}: por qué no, o null si se puede. */
    protected record Offer(String action, String type, Component title, Component what, int color, List<String> foes, ItemStack icon,
                           Missions.Pay pay, boolean fragment, Component locked) {
        /** Por qué no se puede ahora mismo: no está abierto, o se acaba de hacer y todavía no vuelve a salir. */
        Component why() {
            INenCapability cap = ClientNenData.localPlayer();
            int rest = cap == null ? 0 : Missions.resting(cap, type);
            return locked != null ? locked : rest > 0 ? tr("resting", CardUse.clock(rest * 20)) : null;
        }
    }

    private final Map<String, GuiActor> actors = new HashMap<>();
    private List<Offer> offers = List.of();

    protected ContractScreen(Component title) {
        super(title);
    }

    protected abstract List<Offer> offers(INenCapability cap);

    protected abstract void send(String action);

    /** La línea de debajo del título: tu fama o tu ventaja con quien da los encargos. */
    protected abstract Component standing(INenCapability cap);

    /** Quien da los encargos, si está delante. */
    protected String host() { return ""; }

    static Component tr(String key, Object... args) {
        return Component.translatable("screen.myhunterxh.contract." + key, args);
    }

    /** El nombre de un enemigo, sea del mod o de Minecraft. */
    static Component foe(String id) {
        return Component.translatable("entity." + (id.indexOf(':') < 0 ? MyHunterXH.MOD_ID + "." + id : id.replace(':', '.')));
    }

    static ItemStack stackOf(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(id)));
    }

    protected int left() { return (this.width - W) / 2; }
    protected int top() { return (this.height - H) / 2; }
    private int cardW() { return (W - 16 - (offers.size() - 1) * GAP) / Math.max(1, offers.size()); }
    private int cardX(int i) { return left() + 8 + i * (cardW() + GAP); }

    @Override
    protected void init() {
        INenCapability cap = ClientNenData.localPlayer();
        offers = cap == null ? List.of() : offers(cap);
    }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        int l = left(), t = top();
        frame(g, l, t, W, H, this.title, closeLabel(), mouseX, mouseY);
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) return;
        g.drawString(this.font, standing(cap), l + 8, t + 26, DIM, false);
        if (cap.hasMission()) active(g, cap, mouseX, mouseY);
        else if (offers.size() == 1) single(g, offers.getFirst(), mouseX, mouseY);
        else for (int i = 0; i < offers.size(); i++) card(g, offers.get(i), cardX(i), t + 40, cardW(), H - 48, mouseX, mouseY);
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partial);
    }

    private void card(GuiGraphics g, Offer o, int x, int y, int w, int h, int mouseX, int mouseY) {
        Component why = o.why();
        boolean open = why == null;
        g.fill(x, y, x + w, y + h, hit(mouseX, mouseY, x, y, w, h) && open ? CELL_ON : CELL);
        g.fill(x, y, x + w, y + 1, open ? o.color() : OFF);
        picture(g, o.foes(), o.icon(), x + 3, y + 4, w - 6, 74, open ? o.color() : 0xFF3A3A46, mouseX, mouseY);
        int ty = y + 83;
        NenUI.fitText(g, this.font, o.title(), x + 6, ty, w - 12, open ? o.color() : OFF);
        if (!open) {
            lines(g, why, x + 6, ty + 13, w - 12, 4, DIM);
            return;
        }
        ty = lines(g, o.what(), x + 6, ty + 12, w - 12, 3, TEXT);
        pay(g, o.pay(), o.fragment(), x + 6, Math.max(ty + 3, y + 119), w - 12, 1);
    }

    /** El encargo que tienes entre manos, en grande. */
    private void active(GuiGraphics g, INenCapability cap, int mouseX, int mouseY) {
        String type = cap.getMissionType(), target = cap.getMissionTarget();
        int color = color(type);
        List<String> foes = targets(cap);
        ItemStack icon = icon(cap);
        Missions.Pay pay = "mafia_caza".equals(type) ? MafiaMissions.pay(cap) : Missions.pay(cap, type, target);
        int y = sheet(g, tr("active"), Missions.describeActive(cap), color, foes, icon, pay, cap.isMissionGivesFragment(), mouseX, mouseY);

        int x = sheetX(), w = sheetW(), have = progress(cap), need = need(cap);
        Component text = "exploracion".equals(type) ? tr("distance", have, need) : tr("progress", have, need);
        g.drawString(this.font, text, x, y, TEXT, false);
        bar(g, x, y + 12, w, 6, have / (float) Math.max(1, need), color);
        Component hint = switch (type) {
            case "entrega" -> tr("hint_deliver");
            case "exploracion" -> tr("hint_explore");
            default -> tr("hint_kill");
        };
        lines(g, hint, x, y + 24, w, 2, DIM);
    }

    private void single(GuiGraphics g, Offer o, int mouseX, int mouseY) {
        sheet(g, o.title(), o.what(), o.color(), o.foes(), o.icon(), o.pay(), o.fragment(), mouseX, mouseY);
    }

    private int stageW() { return 128; }
    private int hostW() { return host().isEmpty() ? 0 : 112; }
    private int sheetX() { return left() + 8 + stageW() + 12; }
    private int sheetW() { return W - 16 - stageW() - 12 - (hostW() == 0 ? 4 : hostW() + 12); }

    /** Objetivo a la izquierda, texto en medio y, si lo hay, quien paga a la derecha. Devuelve dónde seguir escribiendo. */
    private int sheet(GuiGraphics g, Component head, Component what, int color, List<String> foes, ItemStack icon,
                      Missions.Pay pay, boolean fragment, int mouseX, int mouseY) {
        int l = left(), y = top() + 40, h = H - 48;
        picture(g, foes, icon, l + 8, y, stageW(), h, color, mouseX, mouseY);
        if (!host().isEmpty()) {
            int hx = l + W - 8 - hostW();
            stage(g, hx, y, hostW(), h, EDGE);
            actor(host()).render(g, host(), hx, y + 4, hx + hostW(), y + h - 16, mouseX, mouseY);
            g.drawCenteredString(this.font, foe(host()), hx + hostW() / 2, y + h - 13, GOLD);
        }
        int x = sheetX(), w = sheetW();
        g.drawString(this.font, head, x, y + 2, color, false);
        int ty = lines(g, what, x, y + 15, w, 3, TEXT) + 6;
        g.drawString(this.font, tr("pays"), x, ty, GOLD, false);
        return pay(g, pay, fragment, x, ty + 12, w, 2) + 6;
    }

    /** Lo que paga, en una o dos columnas. Devuelve la altura siguiente. */
    private int pay(GuiGraphics g, Missions.Pay pay, boolean fragment, int x, int y, int w, int cols) {
        int each = w / cols, n = 0;
        List<Component> texts = new ArrayList<>();
        if (pay.xp() > 0) texts.add(tr("xp", pay.xp()));
        texts.add(tr("jenny", pay.jenny()));
        texts.add(tr("reputation", pay.reputation()));
        if (fragment) texts.add(tr("fragment"));
        for (Component text : texts) {
            NenUI.fitText(g, this.font, text, x + n % cols * each, y + n / cols * 10, each - 4, DIM);
            n++;
        }
        y += (n + cols - 1) / cols * 10 + 1;
        int ix = x;
        for (ItemStack stack : pay.items()) {
            item(g, stack, ix, y, 12);
            String count = "x" + stack.getCount();
            g.drawString(this.font, count, ix + 13, y + 3, TEXT, false);
            ix += 17 + this.font.width(count);
        }
        return y + 14;
    }

    /** El objetivo: si pueden tocarte varios, van saliendo por turnos. */
    private void picture(GuiGraphics g, List<String> foes, ItemStack icon, int x, int y, int w, int h, int color, int mouseX, int mouseY) {
        stage(g, x, y, w, h, color);
        if (!foes.isEmpty()) {
            String id = foes.get((int) (Util.getMillis() / 2500 % foes.size()));
            if (actor(id).render(g, id, x, y + 3, x + w, y + h - 3, mouseX, mouseY)) return;
        }
        showcase(g, icon.isEmpty() ? new ItemStack(Items.IRON_SWORD) : icon, x + w / 2, y + h / 2, Math.min(w, h) * 3 / 5, color);
    }

    private GuiActor actor(String id) {
        return actors.computeIfAbsent(id, k -> new GuiActor());
    }

    static int color(String type) {
        return switch (type) {
            case "caza" -> 0xFFFFAA44;
            case "caza_elite" -> 0xFFCC88FF;
            case "mafia_caza" -> 0xFFFF6060;
            case "entrega" -> 0xFF66D8FF;
            case "exterminio" -> 0xFFFF7A50;
            default -> 0xFF7FE08A;
        };
    }

    // ── Progreso ──────────────────────────────────────────────────────────────

    private static final int FAR = 200;

    /** A quién hay que vencer en el encargo que tienes; vacío si no va de pelear. */
    static List<String> targets(INenCapability cap) {
        return switch (cap.getMissionType()) {
            case "caza", "caza_elite", "mafia_caza" -> List.of(cap.getMissionTarget());
            case "exterminio" -> List.of("minecraft:" + cap.getMissionTarget());
            default -> List.of();
        };
    }

    static ItemStack icon(INenCapability cap) {
        return "entrega".equals(cap.getMissionType()) ? stackOf(cap.getMissionTarget()) : new ItemStack(Items.COMPASS);
    }

    static int progress(INenCapability cap) {
        Player p = net.minecraft.client.Minecraft.getInstance().player;
        if (p == null) return 0;
        if ("entrega".equals(cap.getMissionType())) {
            return Math.min(cap.getMissionRequired(), p.getInventory().countItem(stackOf(cap.getMissionTarget()).getItem()));
        }
        if (!"exploracion".equals(cap.getMissionType())) return cap.getMissionProgress();
        String[] from = cap.getMissionTarget().split(":");
        try {
            return (int) Math.min(FAR, Math.hypot(p.getX() - Double.parseDouble(from[0]), p.getZ() - Double.parseDouble(from[1])));
        } catch (RuntimeException e) {
            return FAR; // el servidor tampoco lo tiene en cuenta si no se lee
        }
    }

    static int need(INenCapability cap) {
        return "exploracion".equals(cap.getMissionType()) ? FAR : cap.getMissionRequired();
    }

    // ── Botones ───────────────────────────────────────────────────────────────

    /** ¿Puede cancelarse desde aquí el encargo que tienes? */
    protected boolean canCancel(String type) { return true; }

    @Override
    protected List<Act> acts() {
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) return List.of();
        List<Act> out = new ArrayList<>();
        int bottom = top() + H - 8;
        if (cap.hasMission()) {
            String type = cap.getMissionType();
            int half = (sheetW() - 6) / 2;
            boolean handed = "entrega".equals(type) || "exploracion".equals(type);
            if (handed) out.add(new Act(tr("submit"), sheetX(), bottom - 18, half, 18, progress(cap) >= need(cap), () -> send("submit")));
            if (canCancel(type)) {
                out.add(new Act(tr("cancel"), sheetX() + (handed ? half + 6 : 0), bottom - 18, handed ? half : sheetW(), 18, true, () -> send("cancel")));
            }
        } else if (offers.size() == 1) {
            Offer o = offers.getFirst();
            out.add(new Act(tr("accept"), sheetX(), bottom - 18, sheetW(), 18, o.why() == null, () -> send(o.action())));
        } else {
            for (int i = 0; i < offers.size(); i++) {
                Offer o = offers.get(i);
                if (o.why() == null) out.add(new Act(tr("accept"), cardX(i) + 4, bottom - 19, cardW() - 8, 15, true, () -> send(o.action())));
            }
        }
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            onClose();
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }

    /** Un encargo del tablón o del ordenador, con lo que paga ya calculado. */
    protected static Offer offer(INenCapability cap, String action, Component title, String type, Missions.Terms terms,
                                 List<String> foes, ItemStack icon, Component locked) {
        Component what = switch (type) {
            case "entrega" -> tr("deliver", terms.required(), icon.getHoverName());
            case "exploracion" -> tr("explore", FAR);
            default -> foes.size() > 1 ? tr("kill_any", terms.required()) : tr("kill", terms.required(), foe(foes.getFirst()));
        };
        return new Offer(action, type, title, what, color(type), foes, icon, Missions.pay(cap, type, terms.target()), terms.fragment(), locked);
    }

    protected static int bountyBonus(INenCapability cap) {
        return Math.round((com.myhunterxh.nen.system.RoleAttributes.contractBonus(cap) - 1) * 100);
    }

    protected static Component eliteLock(INenCapability cap) {
        return Missions.eliteUnlocked(cap) ? null : tr("elite_locked", NenConfig.COMMON.missionEliteRepRequirement.get());
    }
}
