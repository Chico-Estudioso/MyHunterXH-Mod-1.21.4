package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.HatsuIcons;
import com.myhunterxh.client.ui.HatsuStage;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.expedition.Districts;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.NenZone;
import com.myhunterxh.hatsu.custom.AdvantageDim;
import com.myhunterxh.hatsu.custom.AnimStyle;
import com.myhunterxh.hatsu.custom.Counterpart;
import com.myhunterxh.hatsu.custom.Craft;
import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.hatsu.custom.HatsuBalance;
import com.myhunterxh.hatsu.custom.HatsuDial;
import com.myhunterxh.hatsu.custom.HatsuDraft;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.hatsu.custom.Teaching;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.network.SaveCustomHatsuPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * El Creador de Hatsus. A la izquierda, tú lanzando lo que llevas montado; a la derecha, tres pestañas: qué hace, con
 * cuánta fuerza y a cambio de qué. Abajo, la balanza: lo que ganas se paga con contrapartes. Las reglas están en
 * {@link HatsuDraft}, {@link HatsuDial} y {@link HatsuBalance}; aquí solo se enseñan.
 */
public class HatsuCreatorScreen extends NenScreen {

    /** Las tres pestañas, en el orden en que se piensa una técnica. */
    public enum Tab { EFFECTS, DIALS, OATHS }

    private static final int W = 456, H = 254;
    private static final int LEFT_W = 166, RIGHT_X = 182, RIGHT_W = W - RIGHT_X - 8;
    private static final int BODY_Y = 45, BODY_H = 143, HINT_Y = 191;
    private static final int COL_W = (RIGHT_W - 4) / 2;
    private static final int DIAL_ROW = 20, DIAL_ROWS = BODY_H / DIAL_ROW;
    private static final int OATH_ROW = 12, EFFECT_ROW = 18;
    private static final int STAGE_Y = 44, STAGE_H = 118;
    private static final int SIDE_W = 66, SAVE_W = 90, BAR_W = W - 16 - SAVE_W - SIDE_W - 12;
    private static final int SLOTS = 3;

    private static final int GOLD = 0xFFFFD23C, BORDER = 0xFFB8860B, TEXT = 0xFFE4E4EE, DIM = 0xFF9A9AAC, OFF = 0xFF5A5668;
    private static final int CELL = 0xFF1A1622, CELL_ON = 0xFF2A2440, TRACK = 0xFF2C2838;
    private static final int BAD = 0xFFFF6A5A, GOOD = 0xFF6BE07A, PRICE = 0xFFFFA05A;

    /** El icono de cada efecto es el de una técnica del juego que hace eso mismo. */
    private static final String[] EFFECT_ICONS = {"nen_ball", "nen_wave", "flame_field", "jajanken_rock", "gravity_well",
            "smoky_jail", "chain_lightning", "blink_step", "spore_cloud"};

    private final NenType type;
    private final int slots;
    private final Craft craft;
    private final HatsuDraft[] drafts = new HatsuDraft[SLOTS];
    private final HatsuStage stage;

    private int slot;
    private Tab tab = Tab.EFFECTS;
    private int scroll;
    private EditBox nameBox;
    private HatsuDial dragging, pointed;
    /** Lo que explica la franja de abajo: lo que hay bajo el ratón. */
    private Component hint;
    private Component notice;
    private int noticeColor;
    private long noticeUntil, savingSince;
    private boolean leaving;

    public HatsuCreatorScreen() { this(null, Tab.EFFECTS, -1); }

    /** Con una técnica ya montada y la animación parada en un instante, para enseñarla. */
    public HatsuCreatorScreen(HatsuDraft shown, Tab tab, float frozenAt) {
        super(tr("title"));
        INenCapability cap = ClientNenData.localPlayer();
        this.type = shown != null ? shown.type() : cap != null ? cap.getNenType() : NenType.ENHANCER;
        this.slots = cap != null ? Math.clamp(cap.getCustomHatsuSlots(), 1, SLOTS) : 1;
        this.craft = shown != null ? shown.craft() : Craft.of(cap);
        this.stage = new HatsuStage(frozenAt);
        this.tab = tab;
        for (int i = 0; i < SLOTS; i++) {
            CustomHatsuData saved = saved(i);
            drafts[i] = saved != null ? HatsuDraft.from(saved, type, craft) : new HatsuDraft(type, craft);
        }
        if (shown != null) drafts[0] = shown;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.myhunterxh.creator." + key, args);
    }

    private static String low(Enum<?> e) { return e.name().toLowerCase(Locale.ROOT); }

    private HatsuDraft draft() { return drafts[slot]; }

    private static CustomHatsuData saved(int i) {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? null : cap.getCustomHatsu(HatsuLookup.slotId(i));
    }

    /** ¿Hay algo distinto de lo guardado (o de una técnica en blanco)? */
    private boolean changed(int i) {
        CustomHatsuData saved = saved(i);
        HatsuDraft from = saved == null ? new HatsuDraft(type, craft) : HatsuDraft.from(saved, type, craft);
        return !drafts[i].build().equals(from.build());
    }

    private boolean anyChanged() {
        for (int i = 0; i < slots; i++) if (changed(i)) return true;
        return false;
    }

    @Override
    protected void init() {
        nameBox = new EditBox(this.font, left() + 13, top() + 30, LEFT_W - 12, 10, tr("name"));
        nameBox.setBordered(false);
        nameBox.setMaxLength(HatsuDraft.NAME_LENGTH);
        nameBox.setTextColor(0xFFFFFF);
        nameBox.setHint(tr("name").copy().withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        nameBox.setValue(draft().name());
        nameBox.setResponder(text -> draft().setName(text));
        addRenderableWidget(nameBox);
    }

    // ── Sitios: de aquí sale tanto lo que se pinta como lo que se pulsa ───────

    private int left() { return (this.width - W) / 2; }
    private int top() { return Math.max(2, (this.height - H) / 2); }
    private int rx() { return left() + RIGHT_X; }
    private int bodyY() { return top() + BODY_Y; }
    private int colX(int i) { return rx() + i % 2 * (COL_W + 4); }
    private int tabX(int i) { return rx() + i * (RIGHT_W + 2) / 3; }
    private int tabW() { return (RIGHT_W + 2) / 3 - 2; }
    private int effectY(int i) { return bodyY() + i / 2 * EFFECT_ROW; }
    private int modeX(int i) { return rx() + i * (RIGHT_W + 2) / 4; }
    private int modeW() { return (RIGHT_W + 2) / 4 - 2; }
    private int modeY() { return bodyY() + 105; }
    private int oathY(int i) { return bodyY() + i / 2 * OATH_ROW; }
    private int slotX(int i) { return left() + W - 8 - (SLOTS - i) * 18; }
    private int saveX() { return left() + W - 8 - SAVE_W; }
    private int sideX() { return saveX() - 4 - SIDE_W; }
    private int footY() { return top() + 219; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        this.renderBackground(g, mx, my, partial);
        hint = null;
        pointed = null;
        CustomHatsuData now = draft().build();
        int l = left(), t = top();
        NenUI.cardPanel(g, l, t, W, H);
        g.drawCenteredString(this.font, this.title, l + W / 2, t + 7, GOLD);
        drawBackChip(g, l + 6, t + 4, mx, my, tr("back").getString());
        slots(g, mx, my);

        g.fill(l + 8, t + 26, l + 8 + LEFT_W, t + 41, CELL);
        g.fill(l + 8, t + 40, l + 8 + LEFT_W, t + 41, nameBox.isFocused() ? GOLD : BORDER);
        stage.render(g, now, l + 8, t + STAGE_Y, LEFT_W, STAGE_H);
        style(g, mx, my);
        facts(g, now, mx, my);

        for (Tab each : Tab.values()) tab(g, each, mx, my);
        switch (tab) {
            case EFFECTS -> effects(g, now, mx, my);
            case DIALS -> dials(g, now, mx, my);
            case OATHS -> oaths(g, now, mx, my);
        }
        balance(g, now, mx, my);
        hint(g);
        super.render(g, mx, my, partial);
    }

    private void slots(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < SLOTS; i++) {
            int x = slotX(i), y = top() + 3;
            boolean open = i < slots, on = i == slot, over = in(mx, my, x, y, 16, 14);
            g.fill(x, y, x + 16, y + 14, on ? CELL_ON : CELL);
            g.fill(x, y + 13, x + 16, y + 14, on ? GOLD : open ? BORDER : TRACK);
            if (open) {
                g.drawString(this.font, String.valueOf(i + 1), x + 5, y + 3, on ? GOLD : over ? TEXT : DIM, false);
                if (changed(i)) g.fill(x + 12, y + 2, x + 14, y + 4, PRICE);
                else if (saved(i) != null) g.fill(x + 12, y + 2, x + 14, y + 4, GOOD);
            } else padlock(g, x + 5, y + 3);
            if (over) {
                CustomHatsuData saved = saved(i);
                hint = !open ? tr("slot.locked", i == 1 ? 8 : 16)
                        : changed(i) ? tr("slot.changed") : saved == null ? tr("slot.empty") : tr("slot.saved", saved.name());
            }
        }
    }

    /** Un candado de 6×7. */
    private static void padlock(GuiGraphics g, int x, int y) {
        g.fill(x, y + 3, x + 6, y + 7, OFF);
        g.fill(x + 1, y, x + 5, y + 1, OFF);
        g.fill(x + 1, y, x + 2, y + 3, OFF);
        g.fill(x + 4, y, x + 5, y + 3, OFF);
    }

    /** Algo que todavía no sabe: qué hace y de quién se aprende. Quien aún no va hacia el Continente no se entera de quién. */
    private static Component locked(Teaching teaching, Component what) {
        INenCapability cap = ClientNenData.localPlayer();
        Component who = cap != null && Districts.isActThree(cap)
                ? tr("locked", Component.translatable("calamity.myhunterxh." + teaching.realm.calamity), Component.translatable(teaching.realm.key()))
                : tr("locked.far");
        return Component.empty().append(what).append(" ").append(who.copy().withColor(PRICE & 0xFFFFFF));
    }

    private void style(GuiGraphics g, int mx, int my) {
        int x = left() + 8, y = top() + STAGE_Y + STAGE_H + 1;
        boolean over = in(mx, my, x, y, LEFT_W, 13);
        g.fill(x, y, x + LEFT_W, y + 13, over ? CELL_ON : CELL);
        Component name = tr("style", Component.translatable(draft().animStyle().displayKey()));
        g.drawCenteredString(this.font, name, x + LEFT_W / 2, y + 3, TEXT);
        g.drawString(this.font, "‹", x + 5, y + 3, over && mx < x + LEFT_W / 2 ? GOLD : BORDER, false);
        g.drawString(this.font, "›", x + LEFT_W - 9, y + 3, over && mx >= x + LEFT_W / 2 ? GOLD : BORDER, false);
        if (over) hint = tr("style.desc");
    }

    /** Lo que de verdad te va a costar: aura con tu tipo y tu maestría, recarga y tiempo de carga. */
    private void facts(GuiGraphics g, CustomHatsuData now, int mx, int my) {
        INenCapability cap = ClientNenData.localPlayer();
        HatsuTechnique tech = new CustomHatsuTechnique(HatsuLookup.slotId(slot), now);
        double extra = now.counterparts().contains(Counterpart.HIGH_COST) ? 8 : 0;
        Component aura;
        if (now.castMode() == HatsuCastMode.CHANNELED) {
            double perSecond = cap == null ? 0 : 20 * tech.channelCostPerTick(cap.getNenType()) * HunterAttributes.hatsuCostMult(cap);
            aura = tr("fact.per_second", number(Math.round(perSecond)));
        } else {
            aura = Component.literal(number(Math.round((cap == null ? HatsuBalance.aura(now) : tech.realCost(cap)) + extra)));
        }
        if (now.counterparts().contains(Counterpart.BLOOD)) aura = Component.literal(number(CustomHatsuTechnique.bloodCost(now) / 2) + " ♥").withColor(BAD & 0xFFFFFF);
        double rest = tech.cooldownTicks() / 20.0 + (now.counterparts().contains(Counterpart.LONG_COOLDOWN) ? 5 : 0);
        Component ready = switch (now.castMode()) {
            case INSTANT -> tr("fact.now");
            case CHARGE -> tr("seconds", number(tech.maxChargeTicks() / 20.0));
            case CAST_TIME -> tr("seconds", number(tech.castTimeTicks() / 20.0));
            case CHANNELED -> tr("fact.up_to", number(tech.maxChannelTicks() / 20.0));
        };
        fact(g, 0, "aura", aura, mx, my);
        fact(g, 1, "rest", tr("seconds", number(rest)), mx, my);
        fact(g, 2, "ready", ready, mx, my);
    }

    private void fact(GuiGraphics g, int i, String key, Component value, int mx, int my) {
        int w = (LEFT_W - 4) / 3, x = left() + 8 + i * (w + 2), y = top() + 179;
        g.fill(x, y, x + w, y + 33, CELL);
        g.fill(x, y + 32, x + w, y + 33, TRACK);
        g.drawCenteredString(this.font, tr("fact." + key), x + w / 2, y + 6, DIM);
        int shown = this.font.width(value);
        NenUI.fitText(g, this.font, value, x + Math.max(3, (w - shown) / 2), y + 18, w - 6, 0xFFFFFFFF);
        if (in(mx, my, x, y, w, 33)) hint = tr("fact." + key + ".desc");
    }

    private void tab(GuiGraphics g, Tab each, int mx, int my) {
        int x = tabX(each.ordinal()), y = top() + 26, w = tabW();
        boolean on = tab == each, over = in(mx, my, x, y, w, 15);
        g.fill(x, y, x + w, y + 15, on ? 0xFF3A3014 : CELL);
        g.fill(x, y, x + w, y + 1, on || over ? GOLD : BORDER);
        int count = each == Tab.EFFECTS ? draft().effects().size() : each == Tab.OATHS ? draft().oaths().size() : 0;
        Component label = tr("tab." + low(each));
        if (count > 0) label = Component.empty().append(label).append(" " + count);
        g.drawCenteredString(this.font, label, x + w / 2, y + 4, on ? GOLD : over ? TEXT : DIM);
    }

    // Pestaña 1: qué hace y cómo se lanza.

    private void effects(GuiGraphics g, CustomHatsuData now, int mx, int my) {
        for (CustomEffect effect : CustomEffect.values()) {
            int i = effect.ordinal(), x = colX(i), y = effectY(i);
            boolean on = draft().effects().contains(effect), over = in(mx, my, x, y, COL_W, EFFECT_ROW - 1), known = craft.knows(effect.teaching);
            g.fill(x, y, x + COL_W, y + EFFECT_ROW - 1, on || over ? CELL_ON : CELL);
            g.fill(x, y, x + 2, y + EFFECT_ROW - 1, on ? color() : over ? GOLD : TRACK);
            HatsuTechnique like = HatsuRegistry.get(EFFECT_ICONS[i]);
            if (!known) padlock(g, x + 10, y + 5);
            else if (like != null) HatsuIcons.draw(g, like, x + 5, y);
            g.drawString(this.font, Component.translatable(effect.displayKey()), x + 26, y + 5, !known ? OFF : on ? 0xFFFFFFFF : over ? TEXT : DIM, false);
            if (over) hint = known ? tr("effect." + low(effect)) : locked(effect.teaching, tr("effect." + low(effect)));
            if (known && !on) {
                String price = "+" + number(AdvantageDim.EXTRA_EFFECTS.costPerUnit());
                g.drawString(this.font, price, x + COL_W - 5 - this.font.width(price), y + 5, over ? PRICE : OFF, false);
            }
        }
        g.drawString(this.font, tr("mode"), rx(), bodyY() + 93, GOLD, false);
        for (HatsuCastMode mode : HatsuCastMode.values()) {
            int x = modeX(mode.ordinal()), y = modeY(), w = modeW();
            boolean on = now.castMode() == mode, over = in(mx, my, x, y, w, 15);
            g.fill(x, y, x + w, y + 15, on ? CELL_ON : CELL);
            g.fill(x, y + 14, x + w, y + 15, on ? color() : over ? GOLD : TRACK);
            Component name = tr("mode." + low(mode));
            NenUI.fitText(g, this.font, name, x + Math.max(3, (w - this.font.width(name)) / 2), y + 3, w - 6, on ? 0xFFFFFFFF : over ? TEXT : DIM);
        }
        wrap(g, tr("mode." + low(now.castMode()) + ".desc", number(AdvantageDim.INSTANT.costPerUnit())), rx(), modeY() + 19, RIGHT_W, 2, DIM);
    }

    // Pestaña 2: con cuánta fuerza. Solo los ajustes que usa la técnica.

    /** El tipo de zona va el primero cuando hay zona: no es una cifra. */
    private boolean hasZone() { return draft().effects().contains(CustomEffect.ZONE); }

    private int cells() { return draft().dials().size() + (hasZone() ? 1 : 0) + unknown().size(); }

    /** Los que usaría esta técnica si alguien se los hubiera enseñado: van los últimos, con candado. */
    private List<HatsuDial> unknown() {
        return Arrays.stream(HatsuDial.values()).filter(d -> !craft.knows(d.teaching) && d.usedBy(draft().effects())).toList();
    }

    private int maxScroll() { return Math.max(0, (cells() + 1) / 2 - DIAL_ROWS); }
    private int dialW() { return maxScroll() > 0 ? COL_W - 3 : COL_W; }
    private int dialX(int cell) { return rx() + cell % 2 * (dialW() + 4); }
    private int dialY(int cell) { return bodyY() + (cell / 2 - scroll) * DIAL_ROW; }
    private boolean shown(int cell) { return cell / 2 >= scroll && cell / 2 < scroll + DIAL_ROWS; }

    private void dials(GuiGraphics g, CustomHatsuData now, int mx, int my) {
        scroll = Math.min(scroll, maxScroll());
        int cell = 0;
        if (hasZone()) zoneKinds(g, cell++, mx, my);
        for (HatsuDial dial : draft().dials()) dial(g, dial, cell++, now, mx, my);
        for (HatsuDial dial : unknown()) unknown(g, dial, cell++, mx, my);
        if (maxScroll() > 0) {
            int x = rx() + RIGHT_W - 2, h = BODY_H * DIAL_ROWS / ((cells() + 1) / 2), y = bodyY() + (BODY_H - h) * scroll / maxScroll();
            g.fill(x, bodyY(), x + 2, bodyY() + BODY_H, TRACK);
            g.fill(x, y, x + 2, y + h, BORDER);
        }
    }

    private void unknown(GuiGraphics g, HatsuDial dial, int cell, int mx, int my) {
        if (!shown(cell)) return;
        int x = dialX(cell), y = dialY(cell), w = dialW();
        boolean over = in(mx, my, x, y, w, DIAL_ROW - 2);
        g.fill(x, y, x + w, y + DIAL_ROW - 2, over ? CELL_ON : CELL);
        padlock(g, x + 5, y + 5);
        NenUI.fitText(g, this.font, Component.translatable(dial.key()), x + 16, y + 5, w - 20, OFF);
        if (over) hint = locked(dial.teaching, Component.translatable(dial.key() + ".desc"));
    }

    /** Lo que vale de verdad: el aura y la recarga no bajan de lo que pide lo que pega la técnica. */
    private static double real(HatsuDial dial, double chosen, CustomHatsuData now) {
        return switch (dial) {
            case AURA_COST -> HatsuBalance.aura(now);
            case COOLDOWN -> HatsuBalance.rest(now);
            default -> chosen;
        };
    }

    private void zoneKinds(GuiGraphics g, int cell, int mx, int my) {
        if (!shown(cell)) return;
        int x = dialX(cell), y = dialY(cell), w = dialW();
        g.fill(x, y, x + w, y + DIAL_ROW - 2, CELL);
        NenUI.fitText(g, this.font, Component.translatable("hatsu.myhunterxh.custom.zonekind." + low(draft().zoneKind())), x + 4, y + 5,
                w - 72, TEXT);
        for (NenZone.Kind kind : NenZone.Kind.values()) {
            int kx = zoneX(cell, kind);
            boolean on = draft().zoneKind() == kind, over = in(mx, my, kx, y + 3, 13, 12);
            g.fill(kx - 1, y + 2, kx + 14, y + 16, on ? 0xFFFFFFFF : over ? GOLD : TRACK);
            g.fill(kx, y + 3, kx + 13, y + 15, HatsuStage.zoneColor(kind));
        }
        if (in(mx, my, x, y, w, DIAL_ROW - 2)) hint = tr("zone.desc");
    }

    private int zoneX(int cell, NenZone.Kind kind) { return dialX(cell) + dialW() - 66 + kind.ordinal() * 16; }

    private void dial(GuiGraphics g, HatsuDial dial, int cell, CustomHatsuData now, int mx, int my) {
        if (!shown(cell)) return;
        int x = dialX(cell), y = dialY(cell), w = dialW();
        boolean over = dragging == null ? in(mx, my, x, y, w, DIAL_ROW - 2) : dragging == dial;
        double value = draft().get(dial), real = real(dial, value, now), cost = HatsuBalance.dimCost(dial.dim, now, type), most = craft.most(dial);
        g.fill(x, y, x + w, y + DIAL_ROW - 2, over ? CELL_ON : CELL);
        Component text = valueText(dial, real);
        int tw = this.font.width(text);
        Component name = Component.translatable(dial.key());
        if (cost > 0.004) name = Component.empty().append(name).append(Component.literal(" +" + number(cost)).withColor(PRICE & 0xFFFFFF));
        NenUI.fitText(g, this.font, name, x + 4, y + 2, w - tw - 12, over ? GOLD : TEXT);
        g.drawString(this.font, text, x + w - 4 - tw, y + 2, real > value ? PRICE : 0xFFFFFFFF, false);

        int bx = x + 4, bw = trackW(), by = y + 13;
        g.fill(bx, by, bx + bw, by + 2, TRACK);
        if (dial.isSwitch()) {
            boolean on = value > 0;
            g.fill(bx, by - 1, bx + 18, by + 3, on ? color() : TRACK);
            g.fill(on ? bx + 12 : bx, by - 2, on ? bx + 18 : bx + 6, by + 4, on ? 0xFFFFFFFF : DIM);
        } else {
            int at = bx + (int) Math.round(bw * (value - dial.min) / (most - dial.min));
            int free = bx + (int) Math.round(bw * (dial.start() - dial.min) / (most - dial.min));
            g.fill(Math.min(at, free), by, Math.max(at, free), by + 2, cost > 0 ? PRICE : NenUI.withAlpha(color(), 150));
            g.fill(free, by - 2, free + 1, by + 4, DIM); // hasta aquí es gratis
            g.fill(at - 1, by - 2, at + 2, by + 4, over ? GOLD : 0xFFFFFFFF);
        }
        if (over) {
            pointed = dial;
            hint = real > value ? tr("floor", valueText(dial, real))
                    : Component.empty().append(Component.translatable(dial.key() + ".desc")).append(" ").append(affinity(dial.dim));
        }
    }

    private int trackW() { return dialW() - 8; }

    /** A quién le sale barato, si es que le sale a alguien. */
    private Component affinity(AdvantageDim dim) {
        if (dim.homeA() == null) return Component.empty();
        Component homes = Component.translatable(dim.homeA().getTranslationKey());
        if (dim.homeB() != null) {
            homes = Component.empty().append(homes).append(", ").append(Component.translatable(dim.homeB().getTranslationKey()));
        }
        return tr("affinity", homes, String.valueOf(HatsuBalance.affinityMult(type, dim.homeA(), dim.homeB()))); // ×1.15 no es ×1.2
    }

    private static Component valueText(HatsuDial dial, double v) {
        return switch (dial) {
            case HOMING, SELF_BUFF -> tr(v > 0 ? "yes" : "no");
            case RANGE, RADIUS, CHAIN_RANGE -> tr("blocks", number(v));
            case DURATION, COOLDOWN -> tr("seconds", number(v / 20.0));
            case SPEED, PULL_FORCE, KNOCKBACK -> Component.literal("×" + number(v));
            case LIFESTEAL, ECHO, MARK -> Component.literal(number(v * 100) + " %");
            case BEAM_ANGLE -> Component.literal(number(v * 2) + "°"); // se guarda el medio ángulo
            case MULTISHOT, PIERCE -> Component.literal("+" + number(v));
            case SELF_HEAL -> Component.literal(number(v / 2) + " ♥");
            case SHIELD -> Component.literal(number(v * 2) + " ♥");
            default -> Component.literal(number(v));
        };
    }

    // Pestaña 3: a cambio de qué.

    private void oaths(GuiGraphics g, CustomHatsuData now, int mx, int my) {
        for (Counterpart oath : Counterpart.values()) {
            int i = oath.ordinal(), x = colX(i), y = oathY(i);
            boolean on = draft().oaths().contains(oath), over = in(mx, my, x, y, COL_W, OATH_ROW - 1), fits = oath.appliesTo(now), known = craft.knows(oath.teaching);
            if (!known) fits = false;
            g.fill(x, y, x + COL_W, y + OATH_ROW - 1, on && fits ? 0xFF3A1A22 : over ? CELL_ON : CELL);
            g.fill(x, y, x + 2, y + OATH_ROW - 1, on && fits ? BAD : over ? GOLD : TRACK);
            String points = "+" + oath.credit();
            int pw = this.font.width(points);
            NenUI.fitText(g, this.font, Component.translatable(oath.displayKey()), x + 6, y + 2, COL_W - pw - 14,
                    !fits ? OFF : on ? 0xFFFFFFFF : over ? TEXT : DIM);
            if (!known) padlock(g, x + COL_W - 11, y + 2);
            else g.drawString(this.font, points, x + COL_W - 4 - pw, y + 2, !fits ? OFF : on ? GOOD : GOLD, false);
            if (over) {
                Component what = tr("oath." + low(oath));
                hint = !known ? locked(oath.teaching, what) : fits ? what : Component.empty().append(what).append(" ").append(tr("oath.useless"));
            }
        }
    }

    // ── La balanza y los botones ──────────────────────────────────────────────

    private void balance(GuiGraphics g, CustomHatsuData now, int mx, int my) {
        int x = left() + 8, y = footY();
        double spent = HatsuBalance.advantageCost(now, type), paid = HatsuBalance.counterpartCredit(now) + craft.gift(), limit = craft.budget();
        double span = Math.max(limit, Math.max(spent, paid));
        int covered = (int) (BAR_W * Math.min(spent, paid) / span), all = (int) (BAR_W * spent / span), top = (int) (BAR_W * limit / span);
        g.fill(x, y, x + BAR_W, y + 7, TRACK);
        g.fill(x, y, x + covered, y + 7, 0xFF3E9A55);
        g.fill(x + covered, y, x + all, y + 7, BAD);
        int credit = (int) (BAR_W * paid / span); // hasta dónde llegan las contrapartes
        g.fill(x + credit - (credit > 0 ? 1 : 0), y - 2, x + credit + 1, y + 9, GOOD);
        if (top < BAR_W) g.fill(x + top - 1, y - 2, x + top, y + 9, 0xFFFFFFFF);

        String problem = HatsuBalance.validate(now, type, craft);
        Component verdict;
        int tint;
        if (spent > limit + 0.01) {
            verdict = tr("over", number(limit));
            tint = BAD;
        } else if (problem != null) {
            verdict = tr("missing", number(Math.ceil((spent - paid) * 10) / 10));
            tint = PRICE;
        } else {
            verdict = tr(paid - spent > 0.95 ? "spare" : "even", number(Math.floor((paid - spent) * 10) / 10));
            tint = GOOD;
        }
        g.drawString(this.font, tr("spent", number(Math.round(spent * 10) / 10.0), number(limit)), x, y + 11, TEXT, false);
        Component credits = craft.gift() > 0 ? tr("paid.gift", number(HatsuBalance.counterpartCredit(now)), craft.gift()) : tr("paid", number(paid));
        g.drawString(this.font, credits, x + BAR_W - this.font.width(credits), y + 11, DIM, false);
        NenUI.fitText(g, this.font, verdict, x, y + 22, BAR_W, tint);
        if (in(mx, my, x, y - 3, BAR_W, 34)) hint = craft.gift() > 0 ? tr("balance.gift", craft.gift()) : tr("balance.desc", craft.level());

        // El servidor contesta sincronizando: cuando lo guardado es lo que hay en pantalla, está hecho.
        if (savingSince > 0) {
            if (!changed(slot) && saved(slot) != null) {
                say(tr("saved", slot + 1, Component.keybind("key.myhunterxh.hatsu_loadout")), GOOD);
                savingSince = 0;
            } else if (Util.getMillis() - savingSince > 4000) {
                say(tr("not_saved"), BAD);
                savingSince = 0;
            }
        }
        button(g, tr("copy"), sideX(), y - 2, SIDE_W, 15, true, mx, my, "copy.desc");
        button(g, tr("paste"), sideX(), y + 15, SIDE_W, 15, true, mx, my, "paste.desc");
        button(g, tr(canSave() || problem != null ? "save" : "up_to_date"), saveX(), y - 2, SAVE_W, 32, canSave(), mx, my,
                problem != null ? "save.blocked" : "save.desc");
    }

    private boolean canSave() {
        return savingSince == 0 && (changed(slot) || saved(slot) == null) && HatsuBalance.validate(draft().build(), type, craft) == null;
    }

    private void button(GuiGraphics g, Component label, int x, int y, int w, int h, boolean active, int mx, int my, String desc) {
        boolean over = in(mx, my, x, y, w, h);
        NenUI.button(g, this.font, label, x, y, w, h, active, active && over);
        if (over) hint = tr(desc);
    }

    /** La franja que explica: un aviso recién dado, lo que hay bajo el ratón o, si no hay nada, para qué es la pestaña. */
    private void hint(GuiGraphics g) {
        int x = rx(), y = top() + HINT_Y;
        g.fill(x, y, x + RIGHT_W, y + 23, 0xFF100D18);
        // Recién dado, el aviso manda: el ratón sigue encima del botón que lo ha provocado.
        long left = notice == null ? 0 : noticeUntil - Util.getMillis();
        boolean telling = left > 0 && (hint == null || leaving || left > 2500);
        g.fill(x, y, x + 2, y + 23, telling ? noticeColor : hint != null ? GOLD : BORDER);
        Component text = telling ? notice : hint != null ? hint : tr("tab." + low(tab) + ".desc", number(AdvantageDim.EXTRA_EFFECTS.costPerUnit()));
        wrap(g, text, x + 6, y + 2, RIGHT_W - 9, 2, telling ? noticeColor : hint != null ? TEXT : DIM);
    }

    private void say(Component text, int color) {
        notice = text;
        noticeColor = color;
        noticeUntil = Util.getMillis() + 5000;
    }

    private void wrap(GuiGraphics g, Component text, int x, int y, int w, int max, int color) {
        List<FormattedCharSequence> lines = this.font.split(text, w);
        for (int i = 0; i < Math.min(max, lines.size()); i++) g.drawString(this.font, lines.get(i), x, y + i * 10, color, false);
    }

    private int color() { return 0xFF000000 | type.getColor(); }

    private static String number(double v) {
        double shown = Math.round(v * 10) / 10.0;
        return shown == Math.rint(shown) ? String.valueOf((long) shown) : String.format(Locale.ROOT, "%.1f", shown);
    }

    // ── Entrada ───────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();
        if (inBackChip(mx, my, l + 6, t + 4, tr("back").getString())) {
            onClose();
            return true;
        }
        leaving = false;
        this.setFocused(null);
        for (int i = 0; i < slots; i++) {
            if (in(mx, my, slotX(i), t + 3, 16, 14)) {
                slot = i;
                nameBox.setValue(draft().name());
                return true;
            }
        }
        int styleY = t + STAGE_Y + STAGE_H + 1;
        if (in(mx, my, l + 8, styleY, LEFT_W, 13)) {
            AnimStyle[] all = AnimStyle.values();
            int step = mx < l + 8 + LEFT_W / 2.0 ? all.length - 1 : 1;
            draft().setAnimStyle(all[(draft().animStyle().ordinal() + step) % all.length]);
            return true;
        }
        for (Tab each : Tab.values()) {
            if (in(mx, my, tabX(each.ordinal()), t + 26, tabW(), 15)) {
                tab = each;
                scroll = 0;
                return true;
            }
        }
        if (in(mx, my, saveX(), footY() - 2, SAVE_W, 32)) {
            if (canSave()) save();
            return true;
        }
        if (in(mx, my, sideX(), footY() - 2, SIDE_W, 15)) {
            this.minecraft.keyboardHandler.setClipboard(draft().build().export());
            say(tr("copied"), GOOD);
            return true;
        }
        if (in(mx, my, sideX(), footY() + 15, SIDE_W, 15)) {
            paste();
            return true;
        }
        if (clickedInTab(mx, my)) return true;
        return super.mouseClicked(mx, my, button);
    }

    private boolean clickedInTab(double mx, double my) {
        switch (tab) {
            case EFFECTS -> {
                for (CustomEffect effect : CustomEffect.values()) {
                    if (!in(mx, my, colX(effect.ordinal()), effectY(effect.ordinal()), COL_W, 20)) continue;
                    if (craft.knows(effect.teaching) && !draft().toggle(effect)) say(tr("last_effect"), PRICE);
                    return true;
                }
                for (HatsuCastMode mode : HatsuCastMode.values()) {
                    if (in(mx, my, modeX(mode.ordinal()), modeY(), modeW(), 15)) {
                        draft().setCastMode(mode);
                        return true;
                    }
                }
            }
            case DIALS -> {
                int cell = 0;
                if (hasZone()) {
                    for (NenZone.Kind kind : NenZone.Kind.values()) {
                        if (shown(cell) && in(mx, my, zoneX(cell, kind), dialY(cell) + 3, 13, 12)) {
                            draft().setZoneKind(kind);
                            return true;
                        }
                    }
                    cell++;
                }
                for (HatsuDial dial : draft().dials()) {
                    int x = dialX(cell), y = dialY(cell);
                    if (shown(cell++) && in(mx, my, x, y, dialW(), DIAL_ROW - 2)) {
                        if (dial.isSwitch()) draft().set(dial, 1 - draft().get(dial));
                        else {
                            dragging = dial;
                            slide(mx);
                        }
                        return true;
                    }
                }
            }
            case OATHS -> {
                for (Counterpart oath : Counterpart.values()) {
                    if (in(mx, my, colX(oath.ordinal()), oathY(oath.ordinal()), COL_W, OATH_ROW - 1)) {
                        draft().toggle(oath);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Lleva el ajuste que se arrastra adonde está el ratón. */
    private void slide(double mx) {
        int cell = draft().dials().indexOf(dragging) + (hasZone() ? 1 : 0);
        double part = Mth.clamp((mx - dialX(cell) - 4) / trackW(), 0, 1);
        draft().set(dragging, dragging.min + part * (craft.most(dragging) - dragging.min));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(mx, my, button, dx, dy);
        slide(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (tab == Tab.DIALS) scroll = Math.clamp(scroll - (int) Math.signum(dy), 0, maxScroll());
        return true;
    }

    /** Con las flechas, el ajuste que señala el ratón va de uno en uno. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        int step = key == GLFW.GLFW_KEY_RIGHT ? 1 : key == GLFW.GLFW_KEY_LEFT ? -1 : 0;
        if (step != 0 && pointed != null && !nameBox.isFocused()) {
            draft().set(pointed, draft().get(pointed) + step * pointed.step);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private void save() {
        savingSince = Util.getMillis();
        PacketDistributor.sendToServer(new SaveCustomHatsuPacket(slot, draft().build().export()));
    }

    private void paste() {
        CustomHatsuData data = CustomHatsuData.importFrom(this.minecraft.keyboardHandler.getClipboard());
        if (data == null) {
            say(tr("bad_code"), BAD);
            return;
        }
        drafts[slot] = HatsuDraft.from(data, type, craft);
        nameBox.setValue(draft().name());
        say(tr("pasted"), GOOD);
    }

    /** Vuelve al árbol. Con algo sin guardar, avisa la primera vez. */
    @Override
    public void onClose() {
        if (!leaving && anyChanged()) {
            leaving = true;
            say(tr("leaving"), BAD);
            return;
        }
        this.minecraft.setScreen(new UmbrellaTreeScreen());
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
