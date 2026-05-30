package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Libro guía del Nen con estética HxH: portada personalizada por tipo de Nen,
 * páginas con panel + cabecera dorada, mini-orbe del tipo en la esquina.
 */
public class NenGuideScreen extends Screen {

    private record Page(Component title, List<Component> paragraphs) {}

    private static final int PAGE_W = 280;
    private static final int PAGE_H = 230;
    private static final int TEXT_WIDTH = PAGE_W - 24;

    private final NenType type;
    private final List<Page> pages = new ArrayList<>();
    private int index;
    private int ticks;

    private Button prev;
    private Button next;

    public NenGuideScreen(NenType type) {
        super(Component.literal("Guía del Nen"));
        this.type = type;
        buildPages();
    }

    private void buildPages() {
        pages.add(new Page(Component.literal("Guía del Nen — " + type.getDisplayName()), List.of(
                Component.literal("Bienvenido, aspirante a Cazador. Esta guía recoge lo esencial sobre el Nen."),
                Component.literal("Tu afinidad: " + type.getDisplayName().toUpperCase()),
                Component.literal(type.getFlavor()))));

        pages.add(new Page(Component.literal("¿Qué es el Nen?"), List.of(
                Component.literal("El Nen es la capacidad de controlar el aura, la energía vital que emana de todo ser vivo. Quien lo domina puede reforzar su cuerpo, proyectar su voluntad y desatar habilidades únicas."),
                Component.literal("Tu aura se regenera con el tiempo mientras el Nen está activo y se consume al usar técnicas. Si llega a cero en combate, sufrirás un Colapso de Aura."))));

        pages.add(new Page(Component.literal("Los seis tipos"), List.of(
                Component.literal("Reforzador: fuerza y resistencia. Transmutador: altera el aura. Emisor: aura a distancia."),
                Component.literal("Conjurador: crea objetos y contratos. Manipulador: controla entidades. Especialista: habilidades únicas e impredecibles."),
                Component.literal("Los tipos adyacentes en el hexágono son compatibles; los opuestos, costosos."))));

        pages.add(new Page(Component.literal("Técnicas fundamentales"), List.of(
                Component.literal("Ten: mantén tu aura cubriendo el cuerpo; otorga resistencia base."),
                Component.literal("Ren: concentra y carga aura intensamente; requiere quedarse completamente quieto."),
                Component.literal("Zetsu: suprime toda tu aura; te vuelves invisible al Nen, pero pierdes resistencia."))));

        pages.add(new Page(Component.literal("El Examen de Cazador"), List.of(
                Component.literal("Habla con el Examinador en las Ruinas de la Asociación para iniciar el examen: test de conocimiento, arena de resistencia e ingenio."),
                Component.literal("Al superarlo, Isaac Netero te entrega la Tarjeta de Cazador y despierta tu Nen. Usa la Copa con Hoja para revelar tu tipo."))));

        buildLearnedPages();
    }

    private void buildLearnedPages() {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.hasData(ModCapabilities.NEN)) return;
        INenCapability cap = player.getData(ModCapabilities.NEN);
        java.util.Set<String> learned = cap.getLearnedHatsu();
        if (learned.isEmpty()) return;

        List<Component> entries = new ArrayList<>();
        for (String id : learned) {
            HatsuTechnique tech = HatsuRegistry.get(id);
            if (tech == null) continue;
            String name = net.minecraft.locale.Language.getInstance()
                    .getOrDefault("hatsu.myhunterxh." + id, id);
            String desc = net.minecraft.locale.Language.getInstance()
                    .getOrDefault("hatsu.myhunterxh." + id + ".desc", "");
            entries.add(Component.literal("§e" + name + "§r"));
            if (!desc.isEmpty()) entries.add(Component.literal(desc));
        }

        int perPage = 3;
        for (int i = 0; i < entries.size(); i += perPage * 2) {
            List<Component> slice = new ArrayList<>();
            for (int j = i; j < Math.min(i + perPage * 2, entries.size()); j++) {
                slice.add(entries.get(j));
            }
            pages.add(new Page(Component.literal("Técnicas Aprendidas"), slice));
        }
    }

    @Override
    public void tick() { ticks++; }

    @Override
    protected void init() {
        int cy = this.height / 2;
        int top = cy - PAGE_H / 2;
        int bottom = top + PAGE_H;
        int cx = this.width / 2;

        this.prev = addRenderableWidget(Button.builder(Component.literal("◀"), b -> turn(-1))
                .bounds(cx - PAGE_W / 2 - 26, bottom - 22, 22, 18).build());
        this.next = addRenderableWidget(Button.builder(Component.literal("▶"), b -> turn(1))
                .bounds(cx + PAGE_W / 2 + 4, bottom - 22, 22, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(cx - 30, bottom + 4, 60, 16).build());
        updateButtons();
    }

    private void turn(int delta) {
        index = Math.max(0, Math.min(pages.size() - 1, index + delta));
        updateButtons();
    }

    private void updateButtons() {
        prev.active = index > 0;
        next.active = index < pages.size() - 1;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);

        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PAGE_W / 2;
        int top  = cy - PAGE_H / 2;
        int right = left + PAGE_W;

        // Panel
        NenUI.panel(g, left, top, PAGE_W, PAGE_H, NenUI.PANEL_BG, NenUI.GOLD_DARK);

        // Cabecera con gradiente
        NenUI.headerBanner(g, left + 1, top + 1, PAGE_W - 2, 20);

        // Mini-orbe del tipo pulsante en la cabecera
        float pulse = 0.5f + 0.5f * (float) Math.sin(ticks * 0.15);
        int orbColor = 0xFF000000 | type.getColor();
        NenUI.disc(g, right - 14, top + 10, 7, NenUI.withAlpha(type.getColor(), (int)(0x88 + 0x44 * pulse)));
        NenUI.ring(g, right - 14, top + 10, 8, 1, NenUI.GOLD_DARK);

        Page page = pages.get(index);
        g.drawCenteredString(this.font, page.title(), cx - 8, top + 7, NenUI.GOLD);

        // Cuerpo de texto
        int x = left + 12;
        int y = top + 28;
        for (Component paragraph : page.paragraphs()) {
            for (FormattedCharSequence line : this.font.split(paragraph, TEXT_WIDTH)) {
                g.drawString(this.font, line, x, y, 0xFFDDDDEE);
                y += this.font.lineHeight + 2;
            }
            y += 6;
        }

        // Número de página + barra de progreso de lectura
        String pageNum = (index + 1) + " / " + pages.size();
        g.drawCenteredString(this.font, Component.literal(pageNum),
                cx, top + PAGE_H - 14, 0xFF666688);
        int barW = PAGE_W - 40;
        float progress = pages.size() > 1 ? (float) index / (pages.size() - 1) : 1f;
        g.fill(left + 20, top + PAGE_H - 6, right - 20, top + PAGE_H - 4, 0xFF1A1A2E);
        g.fill(left + 20, top + PAGE_H - 6, left + 20 + (int)(barW * progress), top + PAGE_H - 4,
                NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0xAA));

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
