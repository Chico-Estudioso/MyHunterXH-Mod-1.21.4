package com.myhunterxh.client.hud;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenCombatBar;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.HatsuIcons;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.skills.SkillTree;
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
 * HUD del aura con estética Hunter x Hunter (code-drawn):
 *  - Orbe de aura con gradiente del tipo, glow al respirar y agrietado rojo al colapsar.
 *  - Anillo de técnicas alrededor del orbe (Ten/Ren/Ko/Ken/En/Gyo): la activa brilla,
 *    las que están en cooldown muestran un barrido radial.
 *  - Insignia de rango + tier (Principiante→Élite).
 *  - Barra de impregnación e indicador de Gyo (viñeta de bordes).
 */
public final class NenHudRenderer implements LayeredDraw.Layer {

    private static final int ORB_R   = 18;
    private static final int RING_R  = ORB_R + 12; // radio donde se colocan los chips
    private static final int CHIP_R  = 7;

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null || !cap.isNenUnlocked()) return;

        Font font = mc.font;
        int tick = mc.player.tickCount;
        NenType type = cap.getNenType();
        // El tipo permanece oculto hasta la prueba de la Copa con Hoja: orbe blanco + "???".
        boolean hidden = type == NenType.UNKNOWN;
        int[] grad = NenUI.auraGradient(type);
        int typeColor = 0xFF000000 | type.getColor();

        int cx = 48;
        int cy = g.guiHeight() - 60;

        float ratio = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0f;
        ratio = Math.max(0f, Math.min(1f, ratio));
        boolean collapsing = cap.getCollapseLockout() > 0;
        boolean active = cap.isNenActivated();

        // --- glow del orbe (respira si el aura está activa) ---
        if (active) {
            float breathe = 0.5f + 0.5f * (float) Math.sin(tick * 0.15);
            int glowA = (int) (40 + 50 * breathe);
            int glowRgb = collapsing ? 0xFF3020 : type.getColor();
            NenUI.glow(g, cx, cy, ORB_R, glowRgb, glowA, 4);
        }

        // --- orbe de aura ---
        int[] orbGrad = collapsing && (tick / 4) % 2 == 0
                ? new int[]{0xFF5A0000, 0xFFFF3020} : grad;
        NenUI.orbGauge(g, cx, cy, ORB_R, ratio, orbGrad, 0xCC0C0C10);
        // borde del orbe
        NenUI.ring(g, cx, cy, ORB_R + 1, 1, active ? NenUI.GOLD : 0xFF555555);

        // --- Transmutador: anillo + etiqueta del elemento (afinidad), para que SE NOTE ---
        if (!hidden && type == NenType.TRANSMUTER) {
            com.myhunterxh.nen.ElementAffinity ea = cap.getElementAffinity();
            if (ea != null && ea != com.myhunterxh.nen.ElementAffinity.NONE) {
                int eaColor = 0xFF000000 | ea.getColor();
                NenUI.ring(g, cx, cy, ORB_R + 3, 1, eaColor);
                String el = "✦ " + ea.getDisplayName();
                g.drawString(font, el, cx - font.width(el) / 2, cy + ORB_R + 6, eaColor, true);
            }
        }

        // --- número de aura centrado en el orbe (o "???" si el tipo está oculto) ---
        if (hidden) {
            String q = "???";
            g.drawString(font, q, cx - font.width(q) / 2, cy - 3, 0xFFFFFFFF, true);
        } else {
            String auraNum = String.valueOf((int) cap.getCurrentAura());
            g.drawString(font, auraNum, cx - font.width(auraNum) / 2, cy - 8, 0xFFFFFFFF, true);
            String maxNum = "/" + (int) cap.getMaxAura();
            g.drawString(font, maxNum, cx - font.width(maxNum) / 2, cy + 2, 0xFFB0B0B0, true);
        }

        // --- anillo de técnicas ---
        drawTechniqueRing(g, font, cap, cx, cy, tick, typeColor);

        // --- presupuesto de XP por daño de Nen (barra fina bajo el anillo) + pulso al mantener ---
        drawXpBudget(g, font, cap, cx, cy, tick);

        // --- insignia de rango + tier ---
        drawRankBadge(g, font, cap, type);

        // --- panel de entrenamiento (récord de Ren, meditación del día, cooldowns) ---
        drawTrainingInfo(g, font, cap);

        // --- barra de impregnación (item en mano) ---
        drawImbueBar(g, font, mc, cx, cy);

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
            drawCombatBar(g, font, cap, type);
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
            float cost = tech.realCost(cap) * com.myhunterxh.nen.innate.Innate.costMult(Minecraft.getInstance().player, cap);
            boolean readsCost = com.myhunterxh.nen.system.HunterAttributes.has(
                    cap, com.myhunterxh.nen.HunterAttribute.CONTROL, 1);
            boolean cheap = readsCost && com.myhunterxh.nen.system.HunterAttributes.isNextTechniqueCheap(cap);
            boolean ready = cd <= 0 && aura >= cost && !id.equals(cap.innate().dormantHatsu());

            // icono + marco del color de la categoría (apagado si no se puede lanzar)
            boolean armed = NenCombatBar.isArmed(id);
            HatsuIcons.draw(g, tech, x + 2, y0 + 3);
            if (!ready && cd <= 0 && !armed) g.fill(x, y0, x + cw, y0 + chh, 0x99200008); // sin aura
            frame(g, x, y0, cw, chh, ready ? catColor : 0xFF44444E);

            // número de ranura y coste, con sombra para leerse encima del dibujo
            g.drawString(font, String.valueOf(i + 1), x + 2, y0 + 1, NenUI.GOLD, true);
            String costText = armed ? "0" : String.valueOf((int) (readsCost ? cost : tech.costFor(type)));
            g.drawString(font, costText, x + cw - font.width(costText) - 1,
                    y0 + chh - 9, armed || aura >= cost ? (cheap ? 0xFF8CFF9C : 0xFF9CD2FF) : 0xFFFF6060, true);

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

    /**
     * Barra fina bajo el anillo con el presupuesto de XP por daño de Nen disponible
     * (se gasta al golpear con Nen, se rellena solo). Un "+" pulsante aparece mientras
     * mantienes Ren/Ken/En (ganas XP por sostenerlas).
     */
    private void drawXpBudget(GuiGraphics g, Font font, INenCapability cap, int cx, int cy, int tick) {
        int xpCap = NenConfig.COMMON.xpNenDamageCap.get();
        if (xpCap <= 0) return;
        int avail = com.myhunterxh.nen.system.NenXp.availableDamageBudget(cap);
        float frac = Math.max(0f, Math.min(1f, avail / (float) xpCap));
        int bw = RING_R + ORB_R; // ancho moderado, centrado en el orbe
        int bx = cx - bw / 2;
        int by = cy + RING_R + 11;
        g.fill(bx, by, bx + bw, by + 2, 0xAA12121E);
        int col = frac > 0.25f ? 0xFFFFE15A : 0xFFFF6644;
        g.fill(bx, by, bx + (int) (bw * frac), by + 2, col);
        if (com.myhunterxh.nen.system.NenXp.isSustaining(cap)) {
            float p = 0.5f + 0.5f * (float) Math.sin(tick * 0.3);
            g.drawString(font, "+XP", bx + bw + 3, by - 3,
                    NenUI.withAlpha(0x66FF66, (int) (90 + 130 * p)), true);
        }
    }

    // ── anillo de técnicas ──────────────────────────────────────────────────

    private void drawTechniqueRing(GuiGraphics g, Font font, INenCapability cap,
                                   int cx, int cy, int tick, int typeColor) {
        NenTechnique tech = cap.getActiveTechnique();
        // Ocho chips en sentido horario desde arriba: primero las posturas, luego Ko y las de percibir. La etiqueta es
        // la tecla asignada de verdad. Lo que aún no se puede usar por nivel sale apagado.
        chip(g, font, cx, cy, 0, NenKeyMappings.TEN, SkillTree.TEN.isUnlocked(cap), tech == NenTechnique.TEN, 0f, typeColor, tick);
        renPeak = cap.getRenCooldownTicks() > 0 ? Math.max(renPeak, cap.getRenCooldownTicks()) : 0;
        chip(g, font, cx, cy, 1, NenKeyMappings.REN, SkillTree.REN.isUnlocked(cap), cap.getRenActiveTicks() > 0,
                renPeak > 0 ? cap.getRenCooldownTicks() / (float) renPeak : 0f, 0xFFFF7A2A, tick);
        chip(g, font, cx, cy, 2, NenKeyMappings.KEN, SkillTree.KEN.isUnlocked(cap), tech == NenTechnique.KEN, 0f, 0xFF44AAFF, tick);
        chip(g, font, cx, cy, 3, NenKeyMappings.RYU, SkillTree.RYU.isUnlocked(cap), tech == NenTechnique.RYU, 0f, 0xFF40D8C0, tick);
        chip(g, font, cx, cy, 4, NenKeyMappings.ZETSU, SkillTree.ZETSU.isUnlocked(cap), tech == NenTechnique.ZETSU, 0f, 0xFF9098B0, tick);
        chip(g, font, cx, cy, 5, NenKeyMappings.KO, SkillTree.KO.isUnlocked(cap), cap.isKoArmed(),
                cap.getKoCooldownTicks() / (float) Math.max(1, NenConfig.COMMON.koCooldownTicks.get()), 0xFFFFD23C, tick);
        chip(g, font, cx, cy, 6, NenKeyMappings.GYO, SkillTree.GYO.isUnlocked(cap), cap.getGyoActiveTicks() > 0,
                cap.getGyoCooldownTicks() / (float) Math.max(1, NenConfig.COMMON.gyoCooldownTicks.get()), typeColor, tick);
        chip(g, font, cx, cy, 7, NenKeyMappings.EN, SkillTree.EN.isUnlocked(cap), cap.isEnActive(), 0f, typeColor, tick);
    }

    /** Recarga más larga vista desde que empezó la del Ren: ya no es fija, depende de lo aguantado. */
    private static int renPeak;

    /** Etiqueta corta de la tecla asignada a una técnica (mayúscula, p. ej. "X", "N"). */
    private static String keyLabel(net.minecraft.client.KeyMapping mapping) {
        return mapping.getKey().getDisplayName().getString().toUpperCase(java.util.Locale.ROOT);
    }

    /**
     * Dibuja un chip de técnica en la posición {@code slot} (0–7) del anillo.
     * Estado: activo (glow + relleno color), recarga (barrido gris), listo (tenue) o aún cerrado (casi invisible).
     */
    private void chip(GuiGraphics g, Font font, int cx, int cy, int slot, net.minecraft.client.KeyMapping key,
                      boolean unlocked, boolean activeState, float cdFrac, int color, int tick) {
        String label = keyLabel(key);
        boolean onCooldown = cdFrac > 0f;
        double ang = -Math.PI / 2 + slot * (Math.PI / 4); // empieza arriba, paso 45°
        int px = cx + (int) Math.round(Math.cos(ang) * RING_R);
        int py = cy + (int) Math.round(Math.sin(ang) * RING_R);

        if (activeState) {
            float p = 0.5f + 0.5f * (float) Math.sin(tick * 0.25);
            NenUI.glow(g, px, py, CHIP_R, color & 0xFFFFFF, (int) (40 + 40 * p), 2);
            NenUI.disc(g, px, py, CHIP_R, NenUI.withAlpha(color & 0xFFFFFF, 0xCC));
            NenUI.ring(g, px, py, CHIP_R, 1, NenUI.GOLD);
        } else {
            NenUI.disc(g, px, py, CHIP_R, unlocked ? 0xCC141418 : 0x66141418);
            NenUI.ring(g, px, py, CHIP_R, 1, unlocked ? 0xFF3A3A40 : 0x553A3A40);
        }
        if (onCooldown) {
            // barrido gris que se vacía: rellena la fracción restante del cooldown
            NenUI.arc(g, px, py, CHIP_R, 2, 0f, Math.min(1f, cdFrac), 0xCCAAAAAA);
        }
        int textColor = activeState ? 0xFFFFFFFF : !unlocked ? 0x66888890 : (onCooldown ? 0xFF888888 : 0xFFCFCFD6);
        g.drawString(font, label, px - font.width(label) / 2, py - 4, textColor, true);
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
     * Panel compacto de progreso de entrenamiento bajo la insignia de rango. Solo muestra
     * las líneas relevantes: estado/récord de Ren (Prueba de Ren), progreso de meditación
     * del día y los cooldowns activos (Ren, sparring). Se oculta si no hay nada que mostrar.
     */
    private void drawTrainingInfo(GuiGraphics g, Font font, INenCapability cap) {
        java.util.ArrayList<String> lines = new java.util.ArrayList<>();
        java.util.ArrayList<Integer> cols = new java.util.ArrayList<>();

        // Ren: tiempo aguantado en directo, o cooldown, o mejor marca en reposo.
        int rec = cap.getRenRecordTicks() / 20;
        if (cap.getRenActiveTicks() > 0) {
            lines.add("Ren " + (cap.getRenActiveTicks() / 20) + "s  récord " + rec + "s");
            cols.add(0xFFFFD23C);
        } else if (cap.getRenCooldownTicks() > 0) {
            lines.add("Ren CD " + ((cap.getRenCooldownTicks() + 19) / 20) + "s");
            cols.add(0xFF9090A0);
        } else if (rec > 0) {
            lines.add("Ren récord " + rec + "s");
            cols.add(0xFFB0B0C0);
        }

        // Meditación: progreso del día o tope diario alcanzado (su "cooldown").
        int medCap = NenConfig.COMMON.meditationDailyXpCap.get();
        int medToday = cap.getMeditationXpToday();
        if (medCap > 0 && medToday >= medCap) {
            lines.add("Meditación: tope diario");
            cols.add(0xFF66CC66);
        } else if (medToday > 0) {
            lines.add("Meditación " + medToday + "/" + medCap);
            cols.add(0xFF8FD0FF);
        }

        // Sparring: cooldown entre duelos.
        if (cap.getSparCooldownTicks() > 0) {
            lines.add("Sparring CD " + ((cap.getSparCooldownTicks() + 19) / 20) + "s");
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

    private static String tierLabel(NenTier tier) {
        return switch (tier) {
            case PRINCIPIANTE -> "Principiante";
            case AVANZADO     -> "Avanzado";
            case EXPERTO      -> "Experto";
            case ELITE        -> "Élite";
        };
    }

    // ── impregnación ────────────────────────────────────────────────────────

    private void drawImbueBar(GuiGraphics g, Font font, Minecraft mc, int cx, int cy) {
        if (mc.level == null) return;
        net.minecraft.world.item.ItemStack held = mc.player.getMainHandItem();
        long gt = mc.level.getGameTime();
        if (!com.myhunterxh.items.NenImbuedItem.isImbued(held, gt)) return;

        long remaining = com.myhunterxh.items.NenImbuedItem.remainingTicks(held, gt);
        long total = NenConfig.COMMON.imbueDurationTicks.get();
        float r = total > 0 ? remaining / (float) total : 0f;
        int color = 0xFF000000 | com.myhunterxh.items.NenImbuedItem.imbuedType(held).getColor();

        int bx = cx + RING_R + 12, by = cy - 3, bw = 60, bh = 7;
        NenUI.panel(g, bx - 1, by - 1, bw + 2, bh + 2, NenUI.PANEL_BG, NenUI.GOLD_DARK);
        g.fill(bx, by, bx + (int) (bw * r), by + bh, color);
        g.drawString(font, "NEN ✦ " + ((remaining + 19) / 20) + "s", bx, by - 11, color, true);
    }

    // ── utilidades ─────────────────────────────────────────────────────────────

    /** Viñeta de color en los cuatro bordes de la pantalla. */
    static void edgeVignette(GuiGraphics g, int color, int band) {
        int w = g.guiWidth(), h = g.guiHeight();
        int fade = color & 0x00FFFFFF;
        g.fillGradient(0, 0, w, band, color, fade);
        g.fillGradient(0, h - band, w, h, fade, color);
        g.fillGradient(0, 0, band, h, color, fade); // izq (gradiente vertical, sutil)
        g.fill(0, 0, 6, h, NenUI.withAlpha(color & 0xFFFFFF, NenUI.alphaOf(color) / 2));
        g.fill(w - 6, 0, w, h, NenUI.withAlpha(color & 0xFFFFFF, NenUI.alphaOf(color) / 2));
    }
}
