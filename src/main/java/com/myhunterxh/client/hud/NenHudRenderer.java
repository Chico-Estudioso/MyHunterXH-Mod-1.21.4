package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenCombatBar;
import com.myhunterxh.client.ui.HatsuIcons;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.technique.GyoHandler;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;

/**
 * Lo que se ve siempre en pantalla: el medallón de aura y técnicas ({@link AuraMedallion}), la insignia de rango, lo que queda de
 * entrenamiento hoy, las viñetas de Ko y Gyo y la barra de Hatsus del modo Nen.
 */
public final class NenHudRenderer implements LayeredDraw.Layer {

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || !cap.isNenUnlocked()) return;

        Font font = mc.font;
        int tick = mc.player.tickCount;
        NenType type = cap.getNenType();
        // --- medallón: aura, técnicas y qué hay puesto ---
        AuraMedallion.render(g, mc, cap, delta.getGameTimeDeltaPartialTick(false));

        // --- insignia de rango + tier ---
        drawRankBadge(g, font, cap, type);

        // --- panel de entrenamiento (récord de Ren, meditación del día, cooldowns) ---
        drawTrainingInfo(g, font, cap);

        // --- Ko armado: viñeta dorada pulsante en los bordes ---
        if (cap.isKoArmed()) {
            float p = 0.5f + 0.5f * (float) Math.sin(tick * 0.3);
            int a = (int) (30 + 40 * p);
            edgeVignette(g, NenUI.withAlpha(0xFFD23C, a), 26);
        }

        // --- Gyo: viñeta del color del tipo ---
        if (GyoHandler.isActive(cap)) {
            edgeVignette(g, NenUI.withAlpha(type.getColor(), 0x55), 38);
        }

        // --- Barra de combate de Hatsu (modo Nen): sobre la hotbar, sin bloquear cámara ---
        if (NenCombatBar.isActive()) {
            if (com.myhunterxh.client.fusion.ClientFusion.isFused()) com.myhunterxh.client.fusion.FusionBar.draw(g, font);
            else drawCombatBar(g, font, cap, type);
        }
        if (NenCombatBar.isArmed()) {
            drawArmedHint(g, font, cap);
        }
    }

    /** Marco de 1 píxel. */
    private static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /**
     * Aviso junto a la mira mientras una técnica de dos toques espera el segundo: icono y tiempo restante.
     * Va aquí y no en la barra de acción porque en combate se mira al centro de la pantalla.
     */
    private void drawArmedHint(GuiGraphics g, Font font, INenCapability cap) {
        HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, NenCombatBar.armedId());
        if (tech == null) return;
        int x = g.guiWidth() / 2 + 12, y = g.guiHeight() / 2 + 6;
        float left = NenCombatBar.armedPct();
        int col = left > 0.3F ? 0xFFFF4FB0 : 0xFFFF5050;
        g.fill(x - 1, y - 1, x + 17, y + 21, 0x99000000);
        HatsuIcons.draw(g, tech, x, y);
        g.fill(x, y + 17, x + 16, y + 20, 0xFF241420);
        g.fill(x, y + 17, x + Math.round(16 * left), y + 20, col);
        int slot = cap.getEquippedHatsus().indexOf(tech.id());
        if (slot >= 0) g.drawString(font, String.valueOf(slot + 1), x + 20, y + 5, NenUI.GOLD, true);
    }

    /** Barra de 8 ranuras de Hatsu equipados, dibujada encima de la hotbar en modo Nen. */
    private void drawCombatBar(GuiGraphics g, Font font, INenCapability cap, NenType type) {
        final int cells = 8;
        final int cw = 20, chh = 22, gap = 2;
        int totalW = cells * cw + (cells - 1) * gap;
        int x0 = (g.guiWidth() - totalW) / 2;
        int y0 = g.guiHeight() - chh - 1; // en el lugar de la hotbar vanilla (oculta en modo Nen)

        // Etiqueta "MODO NEN"
        String label = net.minecraft.network.chat.Component
                .translatable("hud.myhunterxh.nen_mode").getString();
        g.drawString(font, label, (g.guiWidth() - font.width(label)) / 2, y0 - 10,
                0xFF000000 | type.getColor(), true);

        float aura = cap.getCurrentAura();
        for (int i = 0; i < cells; i++) {
            int x = x0 + i * (cw + gap);
            String id = i < cap.getEquippedHatsus().size() ? cap.getEquippedHatsus().get(i) : "";
            HatsuTechnique tech = com.myhunterxh.hatsu.custom.HatsuLookup.resolve(cap, id);

            g.fill(x, y0, x + cw, y0 + chh, 0xCC0B0B12);
            if (tech == null) {
                g.fill(x, y0, x + cw, y0 + chh, 0x77000000);
                g.drawString(font, String.valueOf(i + 1), x + 2, y0 + 2, 0xFF555566, false);
                NenUI.ring(g, x + cw / 2, y0 + chh / 2, cw / 2, 1, 0xFF333344);
                continue;
            }
            int catColor = 0xFF000000 | (tech.category().getColor() & 0xFFFFFF);
            int cd = cap.getHatsuCooldown(id);
            // Se decide siempre con el coste real; el número que se lee lo es a partir de Control 30.
            float cost = tech.realCost(cap) * com.myhunterxh.nen.innate.Innate.costMult(Minecraft.getInstance().player, cap, tech);
            boolean readsCost = com.myhunterxh.nen.system.HunterAttributes.has(
                    cap, com.myhunterxh.nen.HunterAttribute.CONTROL, 1);
            boolean cheap = readsCost && com.myhunterxh.nen.system.HunterAttributes.isNextTechniqueCheap(cap);
            boolean ready = cd <= 0 && aura >= cost && !id.equals(cap.innate().dormantHatsu())
                    && !com.myhunterxh.expedition.Vow.sleeps(cap, tech);

            // icono + marco del color de la categoría (apagado si no se puede lanzar)
            boolean armed = NenCombatBar.isArmed(id);
            HatsuIcons.draw(g, tech, x + 2, y0 + 3);
            if (!ready && cd <= 0 && !armed) g.fill(x, y0, x + cw, y0 + chh, 0x99200008); // sin aura
            frame(g, x, y0, cw, chh, ready ? catColor : 0xFF44444E);

            // número de ranura y coste, con sombra para leerse encima del dibujo
            g.drawString(font, String.valueOf(i + 1), x + 2, y0 + 1, NenUI.GOLD, true);
            boolean free = com.myhunterxh.hatsu.HatsuMastery.isFree(cap, id);
            String costText = armed || free ? "0" : String.valueOf((int) (readsCost ? cost : tech.costFor(type)));
            g.drawString(font, costText, x + cw - font.width(costText) - 1,
                    y0 + chh - 9, armed || aura >= cost ? (cheap || free ? 0xFF8CFF9C : 0xFF9CD2FF) : 0xFFFF6060, true);

            // dos toques: preparada, marco que late y tiempo restante bajando
            if (armed) {
                float left = NenCombatBar.armedPct();
                boolean beat = (NenCombatBar.armedTicks() / 4) % 2 == 0;
                frame(g, x, y0, cw, chh, beat ? 0xFFFFFFFF : 0xFFFF4FB0);
                frame(g, x - 1, y0 - 1, cw + 2, chh + 2, 0xFFFF4FB0);
                // El tiempo se vacía dentro de la ranura: encima está el rótulo "MODO NEN".
                int h = Math.round((chh - 2) * left);
                g.fill(x + 1, y0 + chh - 1 - h, x + cw - 1, y0 + chh - 1, left > 0.3F ? 0x66FF4FB0 : 0x66FF5050);
            }

            // cooldown: oscurece y muestra segundos
            if (cd > 0) {
                g.fill(x, y0, x + cw, y0 + chh, 0xAA000000);
                String secs = ((cd + 19) / 20) + "s";
                g.drawString(font, secs, x + cw / 2 - font.width(secs) / 2, y0 + chh / 2 - 4, 0xFFFFFFFF, true);
            }

            // carga en curso: relleno dorado de abajo arriba sobre la ranura que se carga
            if (NenCombatBar.isCharging() && NenCombatBar.chargingSlot() == i) {
                float cp = NenCombatBar.chargePct();
                int fillH = (int) (cp * chh);
                g.fill(x, y0 + chh - fillH, x + cw, y0 + chh, 0x88FFD23C);
                NenUI.ring(g, x + cw / 2, y0 + chh / 2, cw / 2, 1, NenUI.GOLD);
                if (cp >= 1.0F) {
                    g.drawString(font, "MAX", x + cw / 2 - font.width("MAX") / 2, y0 - 9, NenUI.GOLD, true);
                }
            }

            // casteo en curso: barra de conjuro/canalizacion (azul = canalizada, cian = conjuro)
            if (NenCombatBar.isCasting() && NenCombatBar.castingSlot() == i) {
                float cp = NenCombatBar.castPct();
                boolean ch = NenCombatBar.isCastChanneled();
                int fillH = (int) (cp * chh);
                g.fill(x, y0 + chh - fillH, x + cw, y0 + chh, ch ? 0x885AC8FF : 0x8855FFE0);
                NenUI.ring(g, x + cw / 2, y0 + chh / 2, cw / 2, 1, ch ? 0xFF5AC8FF : 0xFF55FFE0);
                String tag = ch ? "CH" : (cp >= 1.0F ? "GO" : "...");
                g.drawString(font, tag, x + cw / 2 - font.width(tag) / 2, y0 - 9,
                        ch ? 0xFF5AC8FF : 0xFF55FFE0, true);
            }
        }
    }

    // ── insignia de rango ─────────────────────────────────────────────────────

    private void drawRankBadge(GuiGraphics g, Font font, INenCapability cap, NenType type) {
        HunterRank rank = cap.getHunterRank();
        NenTier tier = NenTier.fromLevel(cap.getHunterLevel());
        String stars = "★".repeat(starCount(rank));
        String tierName = tierLabel(tier);
        String text = (stars.isEmpty() ? "" : stars + " ") + tierName;

        int w = font.width(text) + 14;
        int x = 10, y = 8;
        NenUI.panel(g, x, y, w, 14, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        g.drawString(font, "✦", x + 4, y + 3, type.getColor(), true);
        g.drawString(font, text, x + 12, y + 3, 0xFFF0E0B0, true);
    }

    /**
     * Bajo la insignia de rango: lo meditado hoy y lo que falta para otro duelo. Si no hay nada que contar, no sale.
     */
    private void drawTrainingInfo(GuiGraphics g, Font font, INenCapability cap) {
        if (NamelessOverlay.isShown(Minecraft.getInstance())) return;
        java.util.ArrayList<String> lines = new java.util.ArrayList<>();
        java.util.ArrayList<Integer> cols = new java.util.ArrayList<>();

        // Meditación: progreso del día o tope diario alcanzado (su "cooldown").
        int medCap = NenConfig.COMMON.meditationDailyXpCap.get();
        int medToday = cap.getMeditationXpToday();
        if (medCap > 0 && medToday >= medCap) {
            lines.add(tr("meditation_top").getString());
            cols.add(0xFF66CC66);
        } else if (medToday > 0) {
            lines.add(tr("meditation", medToday, medCap).getString());
            cols.add(0xFF8FD0FF);
        }

        // Sparring: cooldown entre duelos.
        if (cap.getSparCooldownTicks() > 0) {
            lines.add(tr("spar", (cap.getSparCooldownTicks() + 19) / 20).getString());
            cols.add(0xFF9090A0);
        }

        if (lines.isEmpty()) return;

        int w = 0;
        for (String s : lines) w = Math.max(w, font.width(s));
        int lineH = font.lineHeight + 2;
        int pad = 4;
        int x = 10, y = 26;
        NenUI.panel(g, x, y, w + pad * 2, lines.size() * lineH + 3, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x + pad, y + 3 + i * lineH, cols.get(i), true);
        }
    }

    private static int starCount(HunterRank rank) {
        return switch (rank) {
            case STAR_1 -> 1;
            case STAR_2 -> 2;
            case STAR_3 -> 3;
            case STAR_4 -> 4;
            case STAR_5 -> 5;
            default -> 0;
        };
    }

    private static String tierLabel(NenTier tier) { return tr("tier." + tier.name().toLowerCase(java.util.Locale.ROOT)).getString(); }

    static net.minecraft.network.chat.MutableComponent tr(String key, Object... args) {
        return net.minecraft.network.chat.Component.translatable("hud.myhunterxh." + key, args);
    }

    // ── utilidades ─────────────────────────────────────────────────────────────

    /** Viñeta de color en los cuatro bordes de la pantalla. */
    public static void edgeVignette(GuiGraphics g, int color, int band) {
        int w = g.guiWidth(), h = g.guiHeight();
        int fade = color & 0x00FFFFFF;
        g.fillGradient(0, 0, w, band, color, fade);
        g.fillGradient(0, h - band, w, h, fade, color);
        g.fillGradient(0, 0, band, h, color, fade); // izq (gradiente vertical, sutil)
        g.fill(0, 0, 6, h, NenUI.withAlpha(color & 0xFFFFFF, NenUI.alphaOf(color) / 2));
        g.fill(w - 6, 0, w, h, NenUI.withAlpha(color & 0xFFFFFF, NenUI.alphaOf(color) / 2));
    }
}
