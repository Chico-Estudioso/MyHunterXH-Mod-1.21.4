package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.ExaminerEntity;
import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.NenZone;
import com.myhunterxh.hatsu.custom.Counterpart;
import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.HatsuBalance;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.SaveCustomHatsuPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * <b>Creador de Hatsus</b> (Hatsu Creation). GUI grande para diseñar un Hatsu propio: eliges los
 * efectos, ajustas parámetros, marcas contrapartes y ves el <b>balance en vivo</b>; luego guardas,
 * exportas o importas. Recrea la maqueta (tema azul/oro) y cablea todo a la lógica ya existente
 * ({@link CustomHatsuData} / {@link HatsuBalance} / {@link SaveCustomHatsuPacket}).
 */
public class HatsuCreatorScreen extends NenScreen {

    // Paleta
    private static final int BG = 0xF00A1024;
    private static final int PANEL = 0xF0121A38;
    private static final int BORDER = 0xFFC9A24B;
    private static final int CELL = 0xFF1B2547;
    private static final int CELL_SEL = 0xFF3A4E12;
    private static final int GOLD = 0xFFE8C860;
    private static final int TEXT = 0xFFD7DCEA;
    private static final int DIM = 0xFF7A83A0;
    private static final int GREEN = 0xFF57C46A;
    private static final int RED = 0xFFCB4B4B;

    private final NenType type;
    private final int slots;

    // Estado editable
    private int slot = 0;
    private final EnumSet<CustomEffect> effects = EnumSet.noneOf(CustomEffect.class);
    private final EnumSet<Counterpart> counterparts = EnumSet.noneOf(Counterpart.class);
    private HatsuCastMode castMode = HatsuCastMode.INSTANT;
    private NenZone.Kind zoneKind = NenZone.Kind.FIRE;
    private com.myhunterxh.hatsu.custom.AnimStyle animStyle = com.myhunterxh.hatsu.custom.AnimStyle.SPIRAL;
    private float damage = 6.0F;
    private double range = 24.0;
    private double radius = 3.0;
    private float speed = 1.4F;
    private int duration = 80;
    private int pierce = 0;
    private int jumps = 0;
    private boolean homing = false;
    private float lifesteal = 0.0F;
    private double pull = 0.6;
    private int crater = 0;
    private float auraCost = 20.0F;
    private int cooldown = 60;
    private double knockback = 0.0;
    private int multishot = 0;
    private float selfHeal = 0.0F;
    private boolean selfBuff = false;
    private double beamAngle = 22.0;
    private double chainRange = 6.0;
    private int paramScroll = 0;

    private static final int PARAM_COUNT = 17;
    private static final int PARAM_VISIBLE = 7;

    private EditBox nameBox;
    private int cpScroll = 0;
    private float anim = 0.0F;
    private ExaminerEntity casterNpc;      // maniquí 3D GeckoLib (entidad aparte; NO usar mc.player)
    private boolean casterFailed = false;  // si el render 3D falla una vez, se cae al muñeco 2D
    private int lastCastLoop = -1;         // control para disparar la animación una vez por bucle

    public HatsuCreatorScreen() {
        super(Component.translatable("screen.myhunterxh.hatsu_creator"));
        INenCapability cap = ClientNenData.localPlayer();
        this.type = cap != null ? cap.getNenType() : NenType.ENHANCER;
        this.slots = cap != null ? Math.max(1, cap.getCustomHatsuSlots()) : 1;
    }

    @Override
    protected void init() {
        nameBox = new EditBox(this.font, left() + 20, top() + H() - 34, 220, 16,
                Component.translatable("screen.myhunterxh.hatsu_creator.name"));
        nameBox.setMaxLength(28);
        nameBox.setValue("Hatsu propio");
        addRenderableWidget(nameBox);
        loadSlot(slot);
    }

    // ── Geometría (layout a pantalla completa con márgenes) ──
    private int left() { return 20; }
    private int top() { return 20; }
    private int W() { return this.width - 40; }
    private int H() { return this.height - 40; }

    private void loadSlot(int s) {
        slot = s;
        INenCapability cap = ClientNenData.localPlayer();
        CustomHatsuData d = cap != null ? cap.getCustomHatsu(HatsuLookup.slotId(s)) : null;
        effects.clear(); counterparts.clear();
        if (d != null) {
            effects.addAll(d.effects());
            counterparts.addAll(d.counterparts());
            castMode = d.castMode();
            animStyle = d.animStyle();
            zoneKind = d.zoneKind();
            damage = d.damage(); range = d.range(); radius = d.radius();
            speed = d.speed(); duration = d.durationTicks();
            pierce = d.pierce(); jumps = d.jumps(); homing = d.homing();
            lifesteal = d.lifesteal(); pull = d.pullStrength(); crater = d.craterRadius();
            auraCost = d.baseCost(); cooldown = d.cooldownTicks();
            knockback = d.knockback(); multishot = d.multishot(); selfHeal = d.selfHeal(); selfBuff = d.selfBuff();
            beamAngle = d.beamAngle(); chainRange = d.chainRange();
            if (nameBox != null) nameBox.setValue(d.name());
        } else {
            effects.add(CustomEffect.PROJECTILE);
            castMode = HatsuCastMode.INSTANT;
            animStyle = com.myhunterxh.hatsu.custom.AnimStyle.SPIRAL;
            zoneKind = NenZone.Kind.FIRE;
            damage = 6.0F; range = 24.0; radius = 3.0; speed = 1.4F; duration = 80;
            pierce = 0; jumps = 0; homing = false; lifesteal = 0.0F; pull = 0.6; crater = 0;
            auraCost = 20.0F; cooldown = 60;
            knockback = 0.0; multishot = 0; selfHeal = 0.0F; selfBuff = false;
            beamAngle = 22.0; chainRange = 6.0;
            if (nameBox != null) nameBox.setValue("Hatsu propio");
        }
    }

    /** Construye la definición desde el estado actual del editor. */
    private CustomHatsuData build() {
        List<CustomEffect> fx = new ArrayList<>(effects);
        if (fx.isEmpty()) fx.add(CustomEffect.PROJECTILE);
        return new CustomHatsuData(
                nameBox != null ? nameBox.getValue() : "Hatsu propio",
                type, castMode, fx,
                damage, range, radius, speed, duration,
                pierce, jumps, homing, lifesteal, pull, crater, zoneKind,
                auraCost, cooldown, type.getColor(),
                new ArrayList<>(counterparts), animStyle,
                knockback, multishot, selfHeal, selfBuff,
                beamAngle, chainRange);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        anim += partial;
        int l = left(), t = top(), w = W(), h = H();
        g.fill(l - 2, t - 2, l + w + 2, t + h + 2, BORDER);
        g.fill(l, t, l + w, t + h, BG);
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.hatsu_creator"),
                l + w / 2, t + 6, GOLD);
        drawBackChip(g, l + 4, t + 3, mouseX, mouseY, "‹ Volver");

        int colW = (w - 40) / 4;
        int c0 = l + 16;                 // efectos
        int c1 = c0 + colW;              // parámetros
        int c2 = c1 + colW;              // preview + balance
        int c3 = c2 + colW + 8;          // checklist
        int gy = t + 40;

        renderEffects(g, c0, gy, colW - 16, mouseX, mouseY);
        renderParams(g, c1, gy, colW - 16, mouseX, mouseY);
        renderPreviewAndBalance(g, c2, gy, colW - 8, h - 120, mouseX, mouseY);
        renderChecklist(g, c3, gy, l + w - c3 - 12, mouseX, mouseY);
        renderCastingMode(g, c1, t + h - 60, colW - 16, mouseX, mouseY);
        renderSlotsAndButtons(g, l + w - 200, t + h - 34, mouseX, mouseY);

        g.drawString(this.font, Component.translatable("screen.myhunterxh.hatsu_creator.name"),
                l + 20, t + h - 46, DIM, false);
        super.render(g, mouseX, mouseY, partial); // EditBox
    }

    private void renderEffects(GuiGraphics g, int x, int y, int w, int mx, int my) {
        g.drawString(this.font, "❖ Efectos", x, y, GOLD, false);
        CustomEffect[] all = CustomEffect.values();
        int cell = 22, gap = 4, cols = 2;
        int cw = (w - gap) / cols;
        for (int i = 0; i < all.length; i++) {
            int cx = x + (i % cols) * (cw + gap);
            int cyy = y + 14 + (i / cols) * (cell + gap);
            boolean sel = effects.contains(all[i]);
            boolean hov = mx >= cx && mx < cx + cw && my >= cyy && my < cyy + cell;
            g.fill(cx, cyy, cx + cw, cyy + cell, sel ? CELL_SEL : (hov ? 0xFF243056 : CELL));
            if (sel) g.fill(cx, cyy, cx + cw, cyy + 1, GOLD);
            g.drawString(this.font, Component.translatable(all[i].displayKey()),
                    cx + 4, cyy + 7, sel ? GOLD : TEXT, false);
        }
        // Ajustes por efecto: solo aparecen si su efecto está seleccionado.
        int cfgY = y + 14 + ((all.length + 1) / cols) * (cell + gap) + 2;
        if (effects.contains(CustomEffect.ZONE)) {
            String zn = Component.translatable(zoneKindKey()).getString();
            g.drawString(this.font, "Zona: §e" + zn + " §7‹ ›", x, cfgY, TEXT, false);
            cfgY += 11;
        }
        if (effects.contains(CustomEffect.BEAM)) {
            g.drawString(this.font, "Cono: §e" + (int) beamAngle + "° §7‹ ›", x, cfgY, TEXT, false);
            cfgY += 11;
        }
        if (effects.contains(CustomEffect.CHAIN)) {
            g.drawString(this.font, "Salto: §e" + (int) chainRange + " §7‹ ›", x, cfgY, TEXT, false);
            cfgY += 11;
        }
    }

    private String zoneKindKey() {
        return "hatsu.myhunterxh.custom.zonekind." + zoneKind.name().toLowerCase(java.util.Locale.ROOT);
    }

    // Valores cíclicos para los ajustes por efecto (rayo y cadena).
    private static final double[] BEAM_ANGLES = {12.0, 22.0, 35.0, 50.0};
    private static final double[] CHAIN_RANGES = {4.0, 6.0, 9.0, 12.0};

    private static double cycle(double cur, double[] opts) {
        for (int i = 0; i < opts.length; i++) {
            if (Math.abs(opts[i] - cur) < 0.01) return opts[(i + 1) % opts.length];
        }
        return opts[0];
    }

    private void renderParams(GuiGraphics g, int x, int y, int w, int mx, int my) {
        g.drawString(this.font, "⚙ Parámetros", x, y, GOLD, false);
        paramScroll = Math.max(0, Math.min(paramScroll, PARAM_COUNT - PARAM_VISIBLE));
        CustomHatsuData data = build();
        for (int r = 0; r < PARAM_VISIBLE; r++) {
            int i = paramScroll + r;
            if (i >= PARAM_COUNT) break;
            int ry = y + 15 + r * 15;
            double cost = HatsuBalance.dimCost(paramDim(i), data, type);
            String costStr = cost > 0.01 ? " §c-" + fmt((float) cost) : "";
            g.drawString(this.font, trim(paramLabel(i) + ": §e" + paramValue(i) + costStr, w - 26), x, ry, TEXT, false);
            g.fill(x + w - 22, ry - 1, x + w - 12, ry + 9, CELL);
            g.drawString(this.font, "-", x + w - 19, ry, GOLD, false);
            g.fill(x + w - 10, ry - 1, x + w, ry + 9, CELL);
            g.drawString(this.font, "+", x + w - 7, ry, GOLD, false);
        }
        if (PARAM_COUNT > PARAM_VISIBLE) {
            g.drawString(this.font, "§8▲▼ rueda", x, y + 15 + PARAM_VISIBLE * 15, DIM, false);
        }
    }

    private String paramLabel(int i) {
        return switch (i) {
            case 0 -> "Daño"; case 1 -> "Alcance"; case 2 -> "Radio"; case 3 -> "Velocidad";
            case 4 -> "Duración"; case 5 -> "Perforación"; case 6 -> "Saltos cadena";
            case 7 -> "Autoguiado"; case 8 -> "Robo de vida"; case 9 -> "Atracción";
            case 10 -> "Cráter"; case 11 -> "Coste aura"; case 12 -> "Enfriamiento";
            case 13 -> "Empuje"; case 14 -> "Multidisparo"; case 15 -> "Autocuración";
            default -> "Auto-buff";
        };
    }

    private String paramValue(int i) {
        return switch (i) {
            case 0 -> fmt(damage); case 1 -> fmt((float) range); case 2 -> fmt((float) radius);
            case 3 -> fmt(speed); case 4 -> duration + "t"; case 5 -> String.valueOf(pierce);
            case 6 -> String.valueOf(jumps); case 7 -> homing ? "Sí" : "No";
            case 8 -> (int) (lifesteal * 100) + "%"; case 9 -> fmt((float) pull);
            case 10 -> String.valueOf(crater); case 11 -> fmt(auraCost); case 12 -> cooldown + "t";
            case 13 -> fmt((float) knockback); case 14 -> String.valueOf(multishot);
            case 15 -> fmt(selfHeal); default -> selfBuff ? "Sí" : "No";
        };
    }

    private com.myhunterxh.hatsu.custom.AdvantageDim paramDim(int i) {
        return switch (i) {
            case 0 -> com.myhunterxh.hatsu.custom.AdvantageDim.DAMAGE;
            case 1 -> com.myhunterxh.hatsu.custom.AdvantageDim.RANGE;
            case 2 -> com.myhunterxh.hatsu.custom.AdvantageDim.RADIUS;
            case 3 -> com.myhunterxh.hatsu.custom.AdvantageDim.SPEED;
            case 4 -> com.myhunterxh.hatsu.custom.AdvantageDim.DURATION;
            case 5 -> com.myhunterxh.hatsu.custom.AdvantageDim.PIERCE;
            case 6 -> com.myhunterxh.hatsu.custom.AdvantageDim.JUMPS;
            case 7 -> com.myhunterxh.hatsu.custom.AdvantageDim.HOMING;
            case 8 -> com.myhunterxh.hatsu.custom.AdvantageDim.LIFESTEAL;
            case 9 -> com.myhunterxh.hatsu.custom.AdvantageDim.PULL;
            case 10 -> com.myhunterxh.hatsu.custom.AdvantageDim.CRATER;
            case 11 -> com.myhunterxh.hatsu.custom.AdvantageDim.CHEAP;
            case 12 -> com.myhunterxh.hatsu.custom.AdvantageDim.FAST_COOLDOWN;
            case 13 -> com.myhunterxh.hatsu.custom.AdvantageDim.KNOCKBACK;
            case 14 -> com.myhunterxh.hatsu.custom.AdvantageDim.MULTISHOT;
            case 15 -> com.myhunterxh.hatsu.custom.AdvantageDim.SELF_HEAL;
            default -> com.myhunterxh.hatsu.custom.AdvantageDim.SELF_BUFF;
        };
    }

    private void renderCastingMode(GuiGraphics g, int x, int y, int w, int mx, int my) {
        g.drawString(this.font, "Modo de casteo", x, y, GOLD, false);
        HatsuCastMode[] modes = {HatsuCastMode.INSTANT, HatsuCastMode.CHARGE, HatsuCastMode.CHANNELED};
        String[] nm = {"Instantáneo", "Cargado", "Canalizado"};
        for (int i = 0; i < 3; i++) {
            int cx = x + i * (w / 3);
            boolean sel = castMode == modes[i];
            g.fill(cx, y + 12, cx + w / 3 - 4, y + 26, sel ? CELL_SEL : CELL);
            g.drawString(this.font, nm[i], cx + 3, y + 16, sel ? GOLD : DIM, false);
        }
    }

    private void renderPreviewAndBalance(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        g.drawCenteredString(this.font, "Vista previa", x + w / 2, y, GOLD);
        int py = y + 12;
        g.fill(x, py, x + w, py + h, 0xFF05070F);
        g.fill(x, py, x + w, py + 1, BORDER);
        // Vista previa animada: dibuja el EFECTO real del Hatsu proyectado desde el lanzador,
        // con el estilo elegido como destello de conjuro alrededor de él.
        int col = 0xFF000000 | (type.getColor() & 0xFFFFFF);
        // Efecto que se muestra ahora mismo (cicla entre los seleccionados). Se pasa al lanzador 3D
        // para orientarlo hacia el efecto y sincronizar su animación.
        CustomEffect[] act = effects.toArray(new CustomEffect[0]);
        CustomEffect shown = act.length == 0 ? null : act[((int) (anim / 70)) % act.length];
        // Lanzador 3D (modelo GeckoLib del Examinador, una ENTIDAD APARTE). No se usa mc.player: renderizar
        // la entidad-jugador local a escala grande en la GUI rompía el render (todo negro). Si el 3D falla,
        // se cae al muñeco 2D de reserva.
        int casterX = x + 16, casterFeet = py + h - 12;
        boolean caster3D = renderCaster3D(g, casterX, casterFeet, Math.max(14, h / 3), shown);
        renderEffectScene(g, x, py, w, h, col, caster3D, shown);
        // Selector de estilo (clic en el preview: izquierda anterior / derecha siguiente).
        String an = Component.translatable(animStyle.displayKey()).getString();
        g.drawCenteredString(this.font, "‹ " + an + " ›", x + w / 2, py + h - 11, GOLD);
        // Balance meter
        int by = py + h + 10;
        g.drawCenteredString(this.font, "Balance", x + w / 2, by, GOLD);
        CustomHatsuData data = build();
        double adv = HatsuBalance.advantageCost(data, type);
        double credit = HatsuBalance.counterpartCredit(data);
        double bal = adv - credit;
        int barY = by + 12;
        g.fill(x, barY, x + w / 2, barY + 8, 0xFF2A5A32);
        g.fill(x + w / 2, barY, x + w, barY + 8, 0xFF5A2A2A);
        // marcador: centro = 0; se desplaza a la derecha si sobra poder
        double span = Math.max(6.0, adv + credit + 6.0);
        int hx = x + w / 2 + (int) (Math.max(-1, Math.min(1, bal / span)) * (w / 2 - 4));
        g.fill(hx - 2, barY - 2, hx + 2, barY + 10, bal <= 0.01 ? GREEN : RED);
        g.drawCenteredString(this.font, (bal <= 0.01 ? "§aBalanceada" : "§cSobran +" + fmt((float) bal))
                + " §7(ventaja " + fmt((float) adv) + "/" + fmt((float) HatsuBalance.maxBudget(hunterLevel())) + ")",
                x + w / 2, barY + 12, TEXT);
    }

    /** Vista previa 2D animada del estilo elegido (coloreada por tu tipo). */
    private void renderStylePreview(GuiGraphics g, int cx, int cy, int rad, int color) {
        double t = anim * 0.06;
        switch (animStyle) {
            case SPIRAL -> { for (int i = 0; i < 26; i++) { double a = t + i * 0.5, r = 2 + i * (rad / 28.0); dot(g, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), color); } }
            case BURST -> { double r = (t * 20) % rad; for (int i = 0; i < 24; i++) { double a = i * 0.26; dot(g, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), color); } }
            case RAY -> { for (int i = 0; i < rad * 2; i += 2) dot(g, cx - rad + (int) ((t * 30 + i) % (rad * 2)), cy, color); }
            case ORBIT -> { for (int ring = 1; ring <= 3; ring++) for (int i = 0; i < 10; i++) { double a = t / ring + i * 0.63, r = ring * (rad / 3.5); dot(g, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), color); } }
            case DOME -> { for (int i = 0; i < 26; i++) { double a = Math.PI - i * (Math.PI / 25), r = rad * 0.9; dot(g, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r * 0.6), color); } }
            case RAIN -> { for (int i = 0; i < 14; i++) { int rx = cx - rad + i * rad * 2 / 14; int ry = cy - rad + (int) ((t * 40 + i * 7) % (rad * 2)); dot(g, rx, ry, color); } }
            case WAVE -> { double r = (t * 25) % rad; for (int i = 0; i < 24; i++) { double a = i * 0.26; dot(g, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), color); } }
            case PULSE -> { for (int k = 0; k < 3; k++) { double r = (t * 20 + k * rad / 3.0) % rad; for (int i = 0; i < 16; i++) { double a = i * 0.39; dot(g, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), color); } } }
        }
    }

    private void dot(GuiGraphics g, int x, int y, int color) { g.fill(x, y, x + 2, y + 2, color); }

    private void line(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) { dot(g, x1, y1, color); return; }
        for (int i = 0; i <= steps; i++) {
            dot(g, x1 + (x2 - x1) * i / steps, y1 + (y2 - y1) * i / steps, color);
        }
    }

    private void ring(GuiGraphics g, int cx, int cy, int r, int color) {
        int seg = Math.max(10, r);
        for (int i = 0; i < seg; i++) {
            double a = i * 2 * Math.PI / seg;
            dot(g, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), color);
        }
    }

    private static int lighten(int argb, float f) {
        int a = (argb >>> 24) & 0xFF, r = (argb >> 16) & 0xFF, gc = (argb >> 8) & 0xFF, b = argb & 0xFF;
        r = (int) (r + (255 - r) * f); gc = (int) (gc + (255 - gc) * f); b = (int) (b + (255 - b) * f);
        return (a << 24) | (r << 16) | (gc << 8) | b;
    }

    private static int zoneKindColor(NenZone.Kind k) {
        return switch (k) {
            case FIRE -> 0xFFFF7A2A;
            case FROST -> 0xFF7ECBFF;
            case POISON -> 0xFF8FD44B;
            case VOID -> 0xFFB080FF;
        };
    }

    /**
     * Escena animada del efecto real del Hatsu: un lanzador a la izquierda proyecta el efecto
     * hacia la derecha. Si hay varios efectos, se turnan para que cada uno se vea. El estilo de
     * animación elegido se dibuja como destello de conjuro alrededor del lanzador.
     */
    private void renderEffectScene(GuiGraphics g, int x, int py, int w, int h, int col, boolean caster3D, CustomEffect shown) {
        int light = lighten(col, 0.5F);
        int casterX = x + 14, casterY = py + h - 18;
        int impactX = x + w - 20, impactY = py + h / 2;
        int rad = Math.min(w, h) / 3;
        // Suelo y figura del lanzador (el muñeco 2D solo si no hay modelo 3D).
        g.fill(x + 6, casterY + 6, x + w - 6, casterY + 7, 0xFF1A2340);
        if (!caster3D) {
            g.fill(casterX - 1, casterY - 6, casterX + 1, casterY + 5, 0xFF33406A);
            g.fill(casterX - 2, casterY - 10, casterX + 2, casterY - 6, 0xFF4A5890);
        }
        // Destello del estilo (el "conjuro") alrededor del lanzador, tenue.
        renderStylePreview(g, casterX + 2, casterY - 2, Math.min(14, h / 4), (col & 0x00FFFFFF) | 0x77000000);

        if (shown == null) return;
        float ph = (anim % 40) / 40.0F; // bucle de ~2 s
        switch (shown) {
            case PROJECTILE -> drawProjectile(g, casterX, casterY - 3, impactX, impactY, ph, col, light);
            case BEAM -> drawBeam(g, casterX, impactY, impactX - casterX, col, light);
            case ZONE -> drawZone(g, impactX, impactY, ph, rad);
            case IMPACT -> drawBurst(g, impactX, impactY, ph, rad, col, light);
            case PULL -> drawPull(g, impactX, impactY, ph, rad, col, light);
            case ENSNARE -> drawEnsnare(g, impactX, impactY, rad, col, light);
            case CHAIN -> drawChain(g, casterX, casterY - 3, impactX, impactY, col, light);
            case DASH -> drawDash(g, casterX, casterY - 3, impactX, ph, col, light);
        }
        if (effects.size() > 1) {
            g.drawString(this.font, Component.translatable(shown.displayKey()), x + 4, py + 3, DIM, false);
        }
    }

    /** Animación GeckoLib que mejor pega con cada efecto (cuerpo a cuerpo → golpe; a distancia → casteo). */
    private static String animForEffect(CustomEffect e) {
        if (e == null) return "cast";
        return switch (e) {
            case IMPACT, PULL, ENSNARE, DASH -> "attack";
            default -> "cast"; // PROJECTILE, BEAM, ZONE, CHAIN
        };
    }

    /**
     * Dibuja el lanzador como un modelo 3D de GeckoLib (el maniquí Examinador, una <b>entidad aparte</b>)
     * usando el helper de inventario de vanilla. <b>No se usa {@code mc.player}</b>: renderizar la
     * entidad-jugador local a escala grande en la GUI rompía todo el render (pantalla negra). Lo orienta
     * hacia el efecto (a la derecha) y sincroniza la animación con el efecto mostrado. Si algo falla, marca
     * el fallo y devuelve {@code false} para caer al muñeco 2D (nunca crashea el GUI).
     */
    private boolean renderCaster3D(GuiGraphics g, int cx, int feetY, int scale, CustomEffect shown) {
        if (casterFailed) return false;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return false;
            if (casterNpc == null) {
                casterNpc = new ExaminerEntity(ModEntities.EXAMINER.get(), mc.level);
            }
            // Dispara la animación adecuada una vez por bucle (~2 s), sincronizada con el efecto.
            int loop = (int) (anim / 40);
            if (loop != lastCastLoop) {
                lastCastLoop = loop;
                casterNpc.triggerAnim(animForEffect(shown));
            }
            int half = Math.max(10, scale / 2);
            // Orientación fija en 3/4 mirando a la derecha (hacia el efecto): pseudo-ratón desplazado.
            float rectCx = cx, rectCy = feetY - scale * 0.75F;
            float faceX = rectCx - scale * 1.5F; // a la izquierda del centro → el modelo gira a la derecha
            float faceY = rectCy - scale * 0.4F; // ligeramente arriba → se le ve la cara
            // Vacía el lote 2D pendiente ANTES de la entidad para que las columnas no se recorten a su caja.
            g.flush();
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx - half, feetY - scale, cx + half, feetY,
                    scale, 0.0625F, faceX, faceY, casterNpc);
            return true;
        } catch (Throwable t) {
            casterFailed = true;
            return false;
        }
    }

    private void drawProjectile(GuiGraphics g, int sx, int sy, int tx, int ty, float ph, int col, int light) {
        int n = 1 + Math.max(0, Math.min(4, multishot));
        for (int k = 0; k < n; k++) {
            int off = (k == 0) ? 0 : ((k % 2 == 0 ? 1 : -1) * (6 + 4 * (k / 2)));
            int endY = ty + off;
            int px = (int) (sx + (tx - sx) * ph);
            int pyv = (int) (sy + (endY - sy) * ph);
            for (int tI = 1; tI <= 4; tI++) {
                float tp = ph - tI * 0.05F;
                if (tp < 0) continue;
                dot(g, (int) (sx + (tx - sx) * tp), (int) (sy + (endY - sy) * tp), light);
            }
            g.fill(px - 1, pyv - 1, px + 2, pyv + 2, col);
            g.fill(px, pyv, px + 1, pyv + 1, 0xFFFFFFFF);
        }
        if (homing) {
            for (int i = 0; i <= 10; i++) {
                if (i % 2 != 0) continue;
                double a = i / 10.0;
                dot(g, (int) (sx + (tx - sx) * a), (int) (sy + (ty - sy) * a - Math.sin(a * Math.PI) * 10), 0xFF6FA8FF);
            }
        }
        if (ph > 0.88F) drawBurst(g, tx, ty, (ph - 0.88F) / 0.12F, 9, col, light);
    }

    private void drawBeam(GuiGraphics g, int sx, int sy, int len, int col, int light) {
        double half = Math.toRadians(beamAngle);
        for (int i = 0; i <= len; i += 2) {
            int spread = (int) (Math.tan(half) * i);
            int step = Math.max(2, spread / 3);
            for (int s = -spread; s <= spread; s += step) {
                if (((i + Math.abs(s)) / 2 + (int) (anim * 0.3)) % 3 == 0) continue; // parpadeo
                int c = (Math.abs(s) < 2) ? 0xFFFFFFFF : (Math.abs(s) < spread / 2 ? col : light);
                dot(g, sx + i, sy + s, c);
            }
        }
    }

    private void drawZone(GuiGraphics g, int cx, int cy, float ph, int maxR) {
        int kc = zoneKindColor(zoneKind);
        int r = (int) (maxR * (0.3F + 0.7F * ph));
        ring(g, cx, cy, r, kc);
        ring(g, cx, cy, (int) (r * 0.6), lighten(kc, 0.4F));
        for (int i = 0; i < 8; i++) {
            double a = i * 0.785 + anim * 0.1;
            int drift = (int) ((anim * 0.6 + i * 5) % Math.max(1, maxR));
            switch (zoneKind) {
                case FIRE -> dot(g, cx + (int) (Math.cos(a) * r * 0.5), cy - drift / 2, kc);
                case FROST -> dot(g, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), kc);
                case POISON -> dot(g, cx + (int) (Math.cos(a) * r * 0.7), cy + drift / 3, kc);
                case VOID -> dot(g, cx + (int) (Math.cos(a) * (r - drift % Math.max(1, r))),
                        cy + (int) (Math.sin(a) * (r - drift % Math.max(1, r))), kc);
            }
        }
    }

    private void drawBurst(GuiGraphics g, int cx, int cy, float ph, int maxR, int col, int light) {
        int r = (int) (maxR * ph);
        for (int i = 0; i < 12; i++) {
            double a = i * (Math.PI / 6);
            line(g, cx, cy, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), (i % 2 == 0) ? col : light);
        }
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
    }

    private void drawPull(GuiGraphics g, int cx, int cy, float ph, int maxR, int col, int light) {
        for (int i = 0; i < 8; i++) {
            double a = i * (Math.PI / 4);
            int r = (int) (maxR * (1 - ph));
            int hx = cx + (int) (Math.cos(a) * r), hy = cy + (int) (Math.sin(a) * r);
            line(g, cx + (int) (Math.cos(a) * (r + 6)), cy + (int) (Math.sin(a) * (r + 6)), hx, hy, col);
            dot(g, hx, hy, light);
        }
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, col);
    }

    private void drawEnsnare(GuiGraphics g, int cx, int cy, int maxR, int col, int light) {
        int r = (int) (maxR * 0.9);
        for (int rg = 1; rg <= 3; rg++) ring(g, cx, cy, r * rg / 3, (rg % 2 == 0) ? light : col);
        for (int i = 0; i < 8; i++) {
            double a = i * (Math.PI / 4);
            line(g, cx, cy, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r), light);
        }
        double a = anim * 0.15;
        dot(g, cx + (int) (Math.cos(a) * r * 0.66), cy + (int) (Math.sin(a) * r * 0.66), 0xFFFFFFFF);
    }

    private void drawChain(GuiGraphics g, int sx, int sy, int tx, int ty, int col, int light) {
        int n = Math.min(4, 1 + Math.max(1, jumps));
        boolean flash = ((int) (anim * 0.5)) % 2 == 0;
        int px = sx, pyv = sy;
        for (int k = 1; k <= n; k++) {
            int nx = sx + (tx - sx) * k / n;
            int ny = ty + ((k % 2 == 0) ? -1 : 1) * (10 + k * 3);
            int lx = px, ly = pyv, seg = 4;
            for (int s = 1; s <= seg; s++) {
                int mx2 = px + (nx - px) * s / seg;
                int my2 = pyv + (ny - pyv) * s / seg + ((s % 2 == 0) ? 3 : -3);
                line(g, lx, ly, mx2, my2, flash ? 0xFFFFFFFF : col);
                lx = mx2; ly = my2;
            }
            g.fill(nx - 1, ny - 1, nx + 2, ny + 2, light);
            px = nx; pyv = ny;
        }
    }

    private void drawDash(GuiGraphics g, int sx, int sy, int tx, float ph, int col, int light) {
        int endX = sx + (int) ((tx - sx) * 0.7);
        int cxp = (int) (sx + (endX - sx) * ph);
        for (int i = 0; i < 5; i++) {
            int gx = (int) (sx + (endX - sx) * Math.max(0, ph - i * 0.12F));
            dot(g, gx, sy, (i == 0) ? col : light);
            dot(g, gx, sy - 4, (i == 0) ? col : light);
        }
        g.fill(cxp - 1, sy - 6, cxp + 1, sy + 2, col);
    }

    private void renderChecklist(GuiGraphics g, int x, int y, int w, int mx, int my) {
        g.drawString(this.font, "✔ Contrapartes", x, y, GOLD, false);
        Counterpart[] all = Counterpart.values();
        int rows = 11;
        cpScroll = Math.max(0, Math.min(cpScroll, Math.max(0, all.length - rows)));
        for (int r = 0; r < rows; r++) {
            int i = cpScroll + r;
            if (i >= all.length) break;
            int ry = y + 14 + r * 15;
            boolean on = counterparts.contains(all[i]);
            boolean hov = mx >= x && mx < x + w && my >= ry && my < ry + 14;
            g.fill(x, ry, x + 10, ry + 10, on ? RED : CELL);
            if (on) g.drawString(this.font, "✔", x + 1, ry + 1, 0xFFFFFFFF, false);
            String nm = Component.translatable(all[i].displayKey()).getString() + " §8+" + all[i].credit();
            g.drawString(this.font, trim(nm, w - 16), x + 14, ry + 1, hov ? GOLD : TEXT, false);
        }
    }

    private void renderSlotsAndButtons(GuiGraphics g, int x, int y, int mx, int my) {
        for (int i = 0; i < 3; i++) {
            int sx = x + i * 20;
            boolean sel = i == slot;
            boolean avail = i < slots;
            g.fill(sx, y - 22, sx + 16, y - 6, sel ? CELL_SEL : CELL);
            g.drawString(this.font, String.valueOf(i + 1), sx + 5, y - 18, avail ? (sel ? GOLD : TEXT) : DIM, false);
        }
        String[] btn = {"GUARDAR", "EXPORTAR", "IMPORTAR"};
        for (int i = 0; i < 3; i++) {
            int bx = x + i * 66;
            g.fill(bx, y, bx + 62, y + 16, CELL);
            g.fill(bx, y, bx + 62, y + 1, BORDER);
            g.drawCenteredString(this.font, btn[i], bx + 31, y + 4, GOLD);
        }
    }

    @Override
    public boolean mouseClicked(double mxD, double myD, int button) {
        int mx = (int) mxD, my = (int) myD;
        int l = left(), t = top(), w = W(), h = H();
        // Volver al Árbol de Hatsu (padre desde el que se abre el Creador).
        if (inBackChip(mx, my, l + 4, t + 3, "‹ Volver")) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new UmbrellaTreeScreen());
            return true;
        }
        int colW = (w - 40) / 4;
        int c0 = l + 16, c1 = c0 + colW, c2 = c1 + colW, c3 = c1 + colW + colW + 8;
        int gy = t + 40;

        // Preview: clic izquierda = estilo anterior, derecha = siguiente
        int pvW = colW - 8, pvPy = gy + 12, pvH = h - 120;
        if (mx >= c2 && mx < c2 + pvW && my >= pvPy && my < pvPy + pvH) {
            cycleStyle(mx < c2 + pvW / 2 ? -1 : 1);
            return true;
        }

        // Efectos
        CustomEffect[] fx = CustomEffect.values();
        int cw = (colW - 16 - 4) / 2;
        for (int i = 0; i < fx.length; i++) {
            int cx = c0 + (i % 2) * (cw + 4);
            int cyy = gy + 14 + (i / 2) * 26;
            if (mx >= cx && mx < cx + cw && my >= cyy && my < cyy + 22) {
                if (!effects.add(fx[i])) effects.remove(fx[i]);
                return true;
            }
        }
        // Ajustes por efecto (cíclicos): zona, cono del rayo, salto de la cadena.
        int cfgY = gy + 14 + ((fx.length + 1) / 2) * 26 + 2;
        int cfgW = colW - 16;
        if (effects.contains(CustomEffect.ZONE)) {
            if (my >= cfgY && my < cfgY + 10 && mx >= c0 && mx < c0 + cfgW) {
                NenZone.Kind[] ks = NenZone.Kind.values();
                zoneKind = ks[(zoneKind.ordinal() + 1) % ks.length];
                return true;
            }
            cfgY += 11;
        }
        if (effects.contains(CustomEffect.BEAM)) {
            if (my >= cfgY && my < cfgY + 10 && mx >= c0 && mx < c0 + cfgW) {
                beamAngle = cycle(beamAngle, BEAM_ANGLES);
                return true;
            }
            cfgY += 11;
        }
        if (effects.contains(CustomEffect.CHAIN)) {
            if (my >= cfgY && my < cfgY + 10 && mx >= c0 && mx < c0 + cfgW) {
                chainRange = cycle(chainRange, CHAIN_RANGES);
                return true;
            }
            cfgY += 11;
        }
        // Params -/+ (lista con scroll)
        int px = c1, pw = colW - 16;
        for (int r = 0; r < PARAM_VISIBLE; r++) {
            int i = paramScroll + r;
            if (i >= PARAM_COUNT) break;
            int ry = gy + 15 + r * 15;
            if (my >= ry - 1 && my < ry + 9) {
                if (mx >= px + pw - 22 && mx < px + pw - 12) { adjust(i, -1); return true; }
                if (mx >= px + pw - 10 && mx < px + pw) { adjust(i, +1); return true; }
            }
        }
        // Modo de casteo
        int cmY = t + h - 60;
        HatsuCastMode[] modes = {HatsuCastMode.INSTANT, HatsuCastMode.CHARGE, HatsuCastMode.CHANNELED};
        for (int i = 0; i < 3; i++) {
            int cx = c1 + i * ((colW - 16) / 3);
            if (mx >= cx && mx < cx + (colW - 16) / 3 - 4 && my >= cmY + 12 && my < cmY + 26) {
                castMode = modes[i]; return true;
            }
        }
        // Contrapartes
        Counterpart[] cps = Counterpart.values();
        int chW = l + w - c3 - 12;
        for (int r = 0; r < 11; r++) {
            int i = cpScroll + r;
            if (i >= cps.length) break;
            int ry = gy + 14 + r * 15;
            if (mx >= c3 && mx < c3 + chW && my >= ry && my < ry + 14) {
                if (!counterparts.add(cps[i])) counterparts.remove(cps[i]);
                return true;
            }
        }
        // Slots + botones
        int bx0 = l + w - 200, by = t + h - 34;
        for (int i = 0; i < 3; i++) {
            int sx = bx0 + i * 20;
            if (i < slots && mx >= sx && mx < sx + 16 && my >= by - 22 && my < by - 6) {
                loadSlot(i); return true;
            }
        }
        for (int i = 0; i < 3; i++) {
            int bx = bx0 + i * 66;
            if (mx >= bx && mx < bx + 62 && my >= by && my < by + 16) {
                if (i == 0) doSave();
                else if (i == 1) doExport();
                else doImport();
                return true;
            }
        }
        return super.mouseClicked(mxD, myD, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int step = (int) Math.signum(dy);
        int colW = (W() - 40) / 4;
        int c1 = left() + 16 + colW; // columna de parámetros
        if (mx >= c1 && mx < c1 + colW) {
            paramScroll = Math.max(0, Math.min(PARAM_COUNT - PARAM_VISIBLE, paramScroll - step));
        } else {
            cpScroll = Math.max(0, cpScroll - step);
        }
        return true;
    }

    private void cycleStyle(int dir) {
        var styles = com.myhunterxh.hatsu.custom.AnimStyle.values();
        int i = (animStyle.ordinal() + dir + styles.length) % styles.length;
        animStyle = styles[i];
    }

    private void adjust(int param, int dir) {
        switch (param) {
            case 0 -> damage = Math.max(0, Math.min(40, damage + dir));
            case 1 -> range = Math.max(4, Math.min(60, range + dir * 2));
            case 2 -> radius = Math.max(0, Math.min(12, radius + dir));
            case 3 -> speed = Math.max(0.4F, Math.min(3.5F, speed + dir * 0.1F));
            case 4 -> duration = Math.max(0, Math.min(240, duration + dir * 10));
            case 5 -> pierce = Math.max(0, Math.min(8, pierce + dir));
            case 6 -> jumps = Math.max(0, Math.min(8, jumps + dir));
            case 7 -> homing = !homing;
            case 8 -> lifesteal = Math.max(0.0F, Math.min(1.0F, lifesteal + dir * 0.1F));
            case 9 -> pull = Math.max(0.0, Math.min(3.0, pull + dir * 0.2));
            case 10 -> crater = Math.max(0, Math.min(4, crater + dir));
            case 11 -> auraCost = Math.max(2.0F, Math.min(60.0F, auraCost + dir * 2));
            case 12 -> cooldown = Math.max(0, Math.min(200, cooldown + dir * 10));
            case 13 -> knockback = Math.max(0.0, Math.min(3.0, knockback + dir * 0.5));
            case 14 -> multishot = Math.max(0, Math.min(4, multishot + dir));
            case 15 -> selfHeal = Math.max(0.0F, Math.min(8.0F, selfHeal + dir));
            case 16 -> selfBuff = !selfBuff;
        }
    }

    private void doSave() {
        PacketDistributor.sendToServer(new SaveCustomHatsuPacket(slot, build().export()));
    }

    private void doExport() {
        Minecraft.getInstance().keyboardHandler.setClipboard(build().export());
    }

    private void doImport() {
        String code = Minecraft.getInstance().keyboardHandler.getClipboard();
        CustomHatsuData d = CustomHatsuData.importFrom(code);
        if (d == null) return;
        effects.clear(); effects.addAll(d.effects());
        counterparts.clear(); counterparts.addAll(d.counterparts());
        castMode = d.castMode();
        animStyle = d.animStyle();
        zoneKind = d.zoneKind();
        damage = d.damage(); range = d.range(); radius = d.radius();
        speed = d.speed(); duration = d.durationTicks();
        pierce = d.pierce(); jumps = d.jumps(); homing = d.homing();
        lifesteal = d.lifesteal(); pull = d.pullStrength(); crater = d.craterRadius();
        auraCost = d.baseCost(); cooldown = d.cooldownTicks();
        knockback = d.knockback(); multishot = d.multishot(); selfHeal = d.selfHeal(); selfBuff = d.selfBuff();
        beamAngle = d.beamAngle(); chainRange = d.chainRange();
        if (nameBox != null) nameBox.setValue(d.name());
    }

    private int hunterLevel() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null ? cap.getHunterLevel() : 0;
    }

    private static String fmt(float v) {
        return (v == Math.floor(v)) ? String.valueOf((int) v) : String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    private String trim(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        return this.font.plainSubstrByWidth(s, maxW - this.font.width("…")) + "…";
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
