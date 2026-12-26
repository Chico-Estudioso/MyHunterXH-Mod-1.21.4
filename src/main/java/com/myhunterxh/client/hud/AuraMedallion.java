package com.myhunterxh.client.hud;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenCombatBar;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.in.InHandler;
import com.myhunterxh.nen.in.Prick;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.NenXp;
import com.myhunterxh.nen.technique.KoHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * El medallón de abajo a la izquierda. En el centro, tu aura dentro del hexágono del Nen, con tu vértice encendido; alrededor, las nueve
 * técnicas con su dibujo y su tecla; y al lado, con letras, qué tienes puesto y cuánta aura ganas o pierdes por segundo.
 */
public final class AuraMedallion {

    private static final ResourceLocation BASE = MyHunterXH.id("textures/gui/nen/medallion.png"), GLYPHS = MyHunterXH.id("textures/gui/nen/techniques.png");
    private static final int SIZE = 96, GLYPH = 9, CHIPS = 9, RING = 31, HEX = 23, ORB = 17;
    /** Centro, desde la esquina. */
    private static final int LEFT = 47, BOTTOM = 48;
    /** Dónde empiezan las letras, lo que hay que tener libre hasta la barra de objetos y lo más anchas que son. */
    private static final int PLATE = LEFT + 45, ROOM = 42, WIDE = 74, LINE = 10;
    private static final int GAIN = 0xFF8CFF9C, LOSS = 0xFFFF7A6A, DIM = 0xFFB4B0C2;

    private record Line(Component text, int color) {}

    private AuraMedallion() {}

    // ── Lo que hay que recordar entre fotogramas ──────────────────────────────

    /** Ticks con los que se mide lo que sube o baja el aura. */
    private static final int WINDOW = 60;
    private static final float[] PAST = new float[WINDOW];
    /** Tick en el que se encendió cada técnica; -1 si está apagada. */
    private static final int[] LIT = new int[CHIPS];
    private static int seen = -1, renPeak;
    private static float last, steady, trail;

    /** Apunta el aura de este tick. Un lanzamiento de golpe no cuenta como un gasto que se mantiene. */
    private static void watch(int tick, float aura, float max) {
        int steps = tick - seen;
        if (steps == 0) return;
        if (seen < 0 || steps < 0 || steps > WINDOW) {
            steady = aura;
            Arrays.fill(PAST, aura);
        } else {
            float change = aura - last;
            if (Math.abs(change) < Math.max(10, max * 0.05F)) steady += change;
            for (int i = 1; i <= steps; i++) PAST[(seen + i) % WINDOW] = steady;
            trail -= 0.012F * steps;
        }
        seen = tick;
        last = aura;
        trail = Math.max(trail, max <= 0 ? 0 : aura / max);
    }

    private static float perSecond() { return seen < 0 ? 0 : (steady - PAST[(seen + 1) % WINDOW]) * 20 / (WINDOW - 1); }

    // ── Sitio ─────────────────────────────────────────────────────────────────

    /** ¿Se ve ahora? Con el chat abierto se aparta. */
    private static boolean shown(Minecraft mc) {
        INenCapability cap = ClientNenData.localPlayer();
        return mc.player != null && !mc.options.hideGui && !mc.player.isSpectator() && cap != null && cap.isNenUnlocked() && !(mc.screen instanceof ChatScreen);
    }

    /** Hueco a la derecha del medallón, hasta la barra de objetos o la mano izquierda. */
    private static int room(Minecraft mc, int width) {
        boolean offhand = !mc.player.getOffhandItem().isEmpty() && !NenCombatBar.isActive();
        return width / 2 - 91 - (offhand ? 29 : 0) - PLATE - 3;
    }

    /** Por dónde tiene que pasar el chat para no taparlo; sin medallón, donde siempre. */
    public static int chatBottom(int width, int height, int usual) {
        Minecraft mc = Minecraft.getInstance();
        if (!shown(mc)) return usual;
        return Math.min(usual, height - BOTTOM - RING - 17 - (room(mc, width) < ROOM ? 4 * LINE : 0));
    }

    // ── Dibujo ────────────────────────────────────────────────────────────────

    static void render(GuiGraphics g, Minecraft mc, INenCapability cap, float partial) {
        if (!shown(mc)) return;
        int tick = mc.player.tickCount, cx = LEFT, cy = g.guiHeight() - BOTTOM;
        float time = tick + partial, max = cap.getMaxAura(), ratio = max <= 0 ? 0 : Mth.clamp(cap.getCurrentAura() / max, 0, 1);
        watch(tick, cap.getCurrentAura(), max);
        NenType type = cap.getNenType();
        boolean on = cap.isNenActivated(), broken = cap.getCollapseLockout() > 0;
        int color = broken ? 0xFFFF3A28 : 0xFF000000 | cap.auraColor();

        NenUI.image(g, BASE, cx - SIZE / 2, cy - SIZE / 2, SIZE, SIZE, 0, 0, SIZE, SIZE, SIZE, SIZE, on ? 0xFFFFFFFF : 0xFFA2A2AE);
        if (on) NenUI.glow(g, cx, cy, HEX - 3, color & 0xFFFFFF, 26 + (int) (22 * (1 + Mth.sin(time * 0.15F))), 4);
        orb(g, cx, cy, ratio, broken && tick / 4 % 2 == 0 ? new int[] {0xFF5A0000, 0xFFFF3020} : NenUI.auraGradient(type), time, on);
        if (on && ratio < 0.2F) NenUI.ring(g, cx, cy, ORB + 2, 2, NenUI.withAlpha(0xFF3030, 110 + (int) (90 * Mth.sin(time * 0.35F))));
        if (type != NenType.UNKNOWN) corner(g, cx, cy, NenType.hexagon().indexOf(type), color);
        numbers(g, mc, cap, cx, cy, type == NenType.UNKNOWN);
        techniques(g, mc, cap, cx, cy, tick, time, color);
        plate(g, mc, cap, type, color);
    }

    /** El aura, como un líquido que se mueve. Lo que acaba de gastarse se queda un momento en claro. */
    private static void orb(GuiGraphics g, int cx, int cy, float ratio, int[] shades, float time, boolean on) {
        float full = cy + ORB - ratio * 2 * ORB, was = cy + ORB - Math.min(1, trail) * 2 * ORB;
        for (int dx = -ORB; dx <= ORB; dx++) {
            int half = Math.round(Mth.sqrt(ORB * ORB - dx * dx)), top = cy - half, foot = cy + half + 1;
            float wave = ratio > 0.98F ? -2 : (on ? 1.3F : 0.6F) * Mth.sin(dx * 0.32F + time * (on ? 0.14F : 0.05F));
            int surface = Mth.clamp(Math.round(full + wave), top, foot), ghost = Mth.clamp(Math.round(was + wave), top, surface);
            g.fill(cx + dx, top, cx + dx + 1, ghost, 0xFF0C0B14);
            if (ghost < surface) g.fill(cx + dx, ghost, cx + dx + 1, surface, 0xFF000000 | NenUI.lerp(0xFF0C0B14, 0xFFFFFFFF, 0.55F));
            if (surface >= foot) continue;
            g.fillGradient(cx + dx, surface, cx + dx + 1, foot, shade(shades, cy, surface), shade(shades, cy, foot));
            if (surface > top) g.fill(cx + dx, surface, cx + dx + 1, surface + 1, NenUI.lerp(shade(shades, cy, surface), 0xFFFFFFFF, 0.45F));
        }
        for (int i = 0; on && i < 3; i++) { // burbujas
            float up = (time * (0.018F + i * 0.005F) + i * 0.37F) % 1;
            int x = cx - 8 + i * 8 + Math.round(Mth.sin(time * 0.08F + i * 2) * 2), y = Math.round(cy + ORB - 3 - up * 2 * ORB);
            if (y > full + 3) g.fill(x, y, x + 1, y + 1, 0x90FFFFFF);
        }
        for (int[] p : new int[][] {{-10, -8}, {-9, -10}, {-8, -11}, {-7, -12}, {-6, -12}}) g.fill(cx + p[0], cy + p[1], cx + p[0] + 1, cy + p[1] + 1, 0x80FFFFFF);
    }

    private static int shade(int[] shades, int cy, int y) { return NenUI.lerp(shades[0], shades[1], Mth.clamp((cy + ORB - y) / (2F * ORB), 0, 1)); }

    /** El vértice de tu tipo en el hexágono. */
    private static void corner(GuiGraphics g, int cx, int cy, int index, int color) {
        double a = -Math.PI / 2 + index * Math.PI / 3;
        int x = cx + (int) Math.round(Math.cos(a) * HEX), y = cy + (int) Math.round(Math.sin(a) * HEX);
        NenUI.disc(g, x, y, 3, 0xFF14101C);
        NenUI.disc(g, x, y, 2, color);
        g.fill(x, y - 1, x + 1, y, 0xFFFFFFFF);
    }

    private static void numbers(GuiGraphics g, Minecraft mc, INenCapability cap, int cx, int cy, boolean hidden) {
        Font font = mc.font;
        String now = hidden ? "???" : String.valueOf((int) cap.getCurrentAura());
        int x = cx - font.width(now) / 2, y = hidden ? cy - 4 : cy - 7;
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.drawString(font, now, x + d[0], y + d[1], 0xFF0C0A14, false);
        g.drawString(font, now, x, y, 0xFFFFFFFF, false);
        if (!hidden) small(g, mc, Component.literal("/" + (int) cap.getMaxAura()), cx + 0.5F, cy + 3, 0xFFE4E0EE);
    }

    /** Letra pequeña centrada en x. Con la interfaz a tamaño 1 no se leería, así que va entera. */
    private static void small(GuiGraphics g, Minecraft mc, Component text, float x, float y, int color) {
        float scale = mc.getWindow().getGuiScale() < 2 ? 1 : 0.5F;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(mc.font, text, -mc.font.width(text) / 2, 0, color, true);
        g.pose().popPose();
    }

    private static void techniques(GuiGraphics g, Minecraft mc, INenCapability cap, int cx, int cy, int tick, float time, int color) {
        NenTechnique stance = cap.getActiveTechnique();
        NenConfig c = NenConfig.COMMON;
        renPeak = cap.getRenCooldownTicks() > 0 ? Math.max(renPeak, cap.getRenCooldownTicks()) : 0; // depende de lo que se aguantó
        // En sentido horario desde arriba: las posturas, el golpe de Ko y las de percibir.
        chip(g, mc, cap, cx, cy, 0, NenKeyMappings.TEN, SkillTree.TEN, stance == NenTechnique.TEN, 0, 0, color, tick, time);
        chip(g, mc, cap, cx, cy, 1, NenKeyMappings.REN, SkillTree.REN, cap.getRenActiveTicks() > 0, cap.getRenCooldownTicks(), renPeak, stanceColor(NenTechnique.REN), tick, time);
        chip(g, mc, cap, cx, cy, 2, NenKeyMappings.KEN, SkillTree.KEN, stance == NenTechnique.KEN, 0, 0, stanceColor(NenTechnique.KEN), tick, time);
        chip(g, mc, cap, cx, cy, 3, NenKeyMappings.RYU, SkillTree.RYU, stance == NenTechnique.RYU, 0, 0, stanceColor(NenTechnique.RYU), tick, time);
        chip(g, mc, cap, cx, cy, 4, NenKeyMappings.ZETSU, SkillTree.ZETSU, stance == NenTechnique.ZETSU, 0, 0, stanceColor(NenTechnique.ZETSU), tick, time);
        chip(g, mc, cap, cx, cy, 5, NenKeyMappings.KO, SkillTree.KO, cap.isKoArmed(), cap.getKoCooldownTicks(), c.koCooldownTicks.get(), 0xFFFFD23C, tick, time);
        chip(g, mc, cap, cx, cy, 6, NenKeyMappings.GYO, SkillTree.GYO, cap.getGyoActiveTicks() > 0, cap.getGyoCooldownTicks(), c.gyoCooldownTicks.get(), color, tick, time);
        chip(g, mc, cap, cx, cy, 7, NenKeyMappings.EN, SkillTree.EN, cap.isEnActive(), 0, 0, color, tick, time);
        chip(g, mc, cap, cx, cy, 8, NenKeyMappings.IN, SkillTree.IN, InHandler.isReady(cap), cap.getHatsuCooldown(InHandler.REST), c.inRestTicks.get(), 0xFF000000 | Prick.VEIL, tick, time);
    }

    private static int stanceColor(NenTechnique stance) {
        return switch (stance) {
            case REN -> 0xFFFF7A2A;
            case KEN -> 0xFF44AAFF;
            case RYU -> 0xFF40D8C0;
            case ZETSU -> 0xFF9098B0;
            default -> 0xFFFFF0BE;
        };
    }

    /** Una técnica del anillo: sin aprender es un punto; recargando, sus segundos; encendida, brilla. */
    private static void chip(GuiGraphics g, Minecraft mc, INenCapability cap, int cx, int cy, int slot, KeyMapping key, SkillTree skill, boolean on, int wait, int most, int color, int tick, float time) {
        double a = -Math.PI / 2 + slot * 2 * Math.PI / CHIPS;
        int x = cx + (int) Math.round(Math.cos(a) * RING), y = cy + (int) Math.round(Math.sin(a) * RING);
        if (!on) LIT[slot] = -1;
        else if (LIT[slot] < 0 || LIT[slot] > tick) LIT[slot] = tick;
        if (!on && !skill.isUnlocked(cap)) {
            NenUI.disc(g, x, y, 2, 0xFF3C384A);
            return;
        }
        if (on) {
            float age = time - LIT[slot];
            if (age < 8) NenUI.ring(g, x, y, 8 + Math.round(age), 1, NenUI.withAlpha(color & 0xFFFFFF, (int) (220 * (1 - age / 8))));
            NenUI.glow(g, x, y, 8, color & 0xFFFFFF, 50 + (int) (30 * Mth.sin(time * 0.25F)), 3);
            NenUI.disc(g, x, y, 8, NenUI.lerp(0xFF14101C, color, 0.62F));
            NenUI.ring(g, x, y, 8, 1, 0xFFFFD65A);
        } else {
            NenUI.disc(g, x, y, 7, 0xFF181624);
            NenUI.ring(g, x, y, 7, 1, 0xFF524C64);
        }
        if (!on && wait > 0) {
            NenUI.arc(g, x, y, 7, 1, 0, Mth.clamp(wait / (float) Math.max(1, most), 0, 1), 0xFFCFCBE0);
            String secs = String.valueOf((wait + 19) / 20);
            if (secs.length() > 2) small(g, mc, Component.literal(secs), x + 0.5F, y - 2, 0xFFB8B4C6);
            else g.drawString(mc.font, secs, x - mc.font.width(secs) / 2 + (secs.length() == 1 ? 0 : 1), y - 3, 0xFFB8B4C6, false);
        } else {
            NenUI.image(g, GLYPHS, x - GLYPH / 2, y - GLYPH / 2, GLYPH, GLYPH, slot * GLYPH, 0, GLYPH, GLYPH, GLYPH * CHIPS, GLYPH, on ? 0xFFFFFFFF : 0xFFC4C0D2);
        }
        String letter = key.getKey().getDisplayName().getString().toUpperCase(Locale.ROOT);
        small(g, mc, Component.literal(letter), x + 0.5F + (float) Math.cos(a) * 11, y - 1.5F + (float) Math.sin(a) * 11, on ? 0xFFFFD65A : 0xFFC4C0D2);
    }

    // ── Las letras ────────────────────────────────────────────────────────────

    private static void plate(GuiGraphics g, Minecraft mc, INenCapability cap, NenType type, int color) {
        List<Line> lines = lines(mc, cap, type, color);
        int room = room(mc, g.guiWidth());
        boolean beside = room >= ROOM;
        int x = beside ? PLATE : 7, w = Math.min(WIDE, beside ? room : WIDE);
        int y = (beside ? g.guiHeight() - 4 : g.guiHeight() - BOTTOM - RING - 15) - lines.size() * LINE;
        for (int i = 0; i < 9; i++) g.fill(x - 3 + i * (w + 6) / 9, y - 2, x - 3 + (i + 1) * (w + 6) / 9, y + lines.size() * LINE, (150 - i * 16) << 24 | 0x0E0C16);
        for (Line line : lines) {
            float scale = Math.min(1, w / (float) Math.max(1, mc.font.width(line.text)));
            g.pose().pushPose();
            g.pose().translate(x, y + 4 * (1 - scale), 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(mc.font, line.text, 0, 0, line.color, true);
            g.pose().popPose();
            y += LINE;
        }
    }

    private static List<Line> lines(Minecraft mc, INenCapability cap, NenType type, int color) {
        List<Line> out = new ArrayList<>();
        ElementAffinity element = cap.getElementAffinity();
        MutableComponent name = type == NenType.UNKNOWN ? NenHudRenderer.tr("hidden") : Component.translatable("nen.myhunterxh.type." + type.getSerialName());
        if (type == NenType.TRANSMUTER && element != null && element != ElementAffinity.NONE) {
            name.append(" · ").append(Component.translatable("nen.myhunterxh.element." + element.getSerialName()).withColor(element.getColor()));
        }
        out.add(new Line(name, NenUI.lerp(0xFF000000 | type.getColor(), 0xFFFFFFFF, 0.2F)));

        NenTechnique stance = cap.getActiveTechnique();
        if (cap.getCollapseLockout() > 0) out.add(new Line(NenHudRenderer.tr("collapse", secs(cap.getCollapseLockout())), LOSS));
        else if (!cap.isNenActivated() && stance != NenTechnique.ZETSU) out.add(new Line(NenHudRenderer.tr("off", NenKeyMappings.TOGGLE_AURA.getTranslatedKeyMessage()), DIM));
        else if (cap.getRenActiveTicks() > 0) out.add(new Line(NenHudRenderer.tr("for", "Ren", cap.getRenActiveTicks() / 20), NenUI.lerp(stanceColor(NenTechnique.REN), 0xFFFFFFFF, 0.3F)));
        else if (stance == null || stance == NenTechnique.NONE) out.add(new Line(NenHudRenderer.tr("rest"), DIM));
        else out.add(new Line(Component.literal(title(stance)), NenUI.lerp(stanceColor(stance), 0xFFFFFFFF, 0.3F)));

        float rate = perSecond();
        if (Math.abs(rate) >= 0.5F) {
            MutableComponent flow = NenHudRenderer.tr(rate > 0 ? "gain" : "loss", Math.round(Math.abs(rate)));
            if (NenXp.isSustaining(cap)) flow.append(Component.literal(" +XP").withColor(0xFFE15A));
            out.add(new Line(flow, rate > 0 ? GAIN : LOSS));
        }
        if (cap.isKoArmed()) out.add(new Line(NenHudRenderer.tr("for", "Ko", secs(cap.getHatsuCooldown(KoHandler.WINDOW))), 0xFFFFD65A));
        if (InHandler.isReady(cap)) out.add(new Line(NenHudRenderer.tr("for", "In", secs(cap.getHatsuCooldown(InHandler.WINDOW))), 0xFFCFA8FF));
        if (cap.getGyoActiveTicks() > 0) out.add(new Line(NenHudRenderer.tr("for", "Gyo", secs(cap.getGyoActiveTicks())), NenUI.lerp(color, 0xFFFFFFFF, 0.35F)));
        else if (cap.isEnActive()) out.add(new Line(Component.literal("En"), NenUI.lerp(color, 0xFFFFFFFF, 0.35F)));
        ItemStack held = mc.player.getMainHandItem();
        long now = mc.level.getGameTime();
        if (NenImbuedItem.isImbued(held, now)) {
            out.add(new Line(NenHudRenderer.tr("for", "Shu", secs((int) NenImbuedItem.remainingTicks(held, now))), 0xFF000000 | NenImbuedItem.imbuedType(held).getColor()));
        }
        return out;
    }

    private static int secs(int ticks) { return (ticks + 19) / 20; }

    private static String title(NenTechnique t) { return t.name().charAt(0) + t.name().substring(1).toLowerCase(Locale.ROOT); }
}
