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
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Libro guía del Nen con estética HxH: portada por tipo, páginas con panel + cabecera
 * dorada y mini-orbe. El contenido se modela como "secciones" (título + párrafos) y se
 * pagina por LÍNEAS MEDIDAS en {@link #paginate()}: el texto se parte al ancho del panel
 * (word-wrap) y nunca desborda en vertical (salta a una página nueva con "(cont.)").
 * Cada Hatsu aprendida tiene su propia página detallada (tipo, coste, recarga y descripción).
 */
public class NenGuideScreen extends Screen {

    /** Contenido en bruto: título de sección + párrafos sin paginar. */
    private record Section(String title, List<Component> paragraphs) {}
    /** Página lista para pintar: título + líneas ya partidas que caben en el panel. */
    private record Page(String title, List<FormattedCharSequence> lines) {}

    private static final int PAGE_W = 280;
    private static final int PAGE_H = 230;
    private static final int TEXT_WIDTH = PAGE_W - 24;
    private static final int BODY_TOP = 28;
    private static final int BODY_BOTTOM = PAGE_H - 18;

    private final NenType type;
    private final List<Section> sections = new ArrayList<>();
    private final List<Page> pages = new ArrayList<>();
    private int index;
    private int ticks;

    private Button prev;
    private Button next;

    public NenGuideScreen(NenType type) {
        super(Component.literal("Guía del Nen"));
        this.type = type;
        buildSections();
    }

    private void buildSections() {
        sections.add(new Section("Guía del Nen — " + type.getDisplayName(), List.of(
                Component.literal("Bienvenido, aspirante a Cazador. Esta guía recoge lo esencial sobre el Nen."),
                Component.literal("Tu afinidad: " + type.getDisplayName().toUpperCase()),
                Component.literal(type.getFlavor()))));

        sections.add(new Section("¿Qué es el Nen?", List.of(
                Component.literal("El Nen es la capacidad de controlar el aura, la energía vital que emana de todo ser vivo. Quien lo domina puede reforzar su cuerpo, proyectar su voluntad y desatar habilidades únicas."),
                Component.literal("Tu aura se regenera con el tiempo mientras el Nen está activo y se consume al usar técnicas. Si llega a cero en combate, sufrirás un Colapso de Aura."))));

        sections.add(new Section("Los seis tipos", List.of(
                Component.literal("Reforzador: fuerza y resistencia. Transmutador: altera el aura. Emisor: aura a distancia."),
                Component.literal("Conjurador: crea objetos y contratos. Manipulador: controla entidades. Especialista: habilidades únicas e impredecibles."),
                Component.literal("Los tipos adyacentes en el hexágono son compatibles; los opuestos, costosos."))));

        sections.add(new Section("Técnicas fundamentales", List.of(
                Component.literal("Ten: mantén tu aura cubriendo el cuerpo; otorga resistencia base."),
                Component.literal("Ren: sostén el aura desbordada para pegar y aguantar más, pero drena tu aura mientras lo mantienes; suéltalo o se caerá al agotarse."),
                Component.literal("Zetsu: suprime toda tu aura; te vuelves invisible al Nen, pero pierdes resistencia."))));

        sections.add(new Section("El Examen de Cazador", List.of(
                Component.literal("Habla con el Examinador en las Ruinas de la Asociación para iniciar el examen: test de conocimiento, arena de resistencia e ingenio."),
                Component.literal("Al superarlo, Isaac Netero te entrega la Tarjeta de Cazador y despierta tu Nen. Usa la Copa con Hoja para revelar tu tipo."))));

        buildLearnedSections();
    }

    /** Una sección detallada por cada Hatsu aprendida. */
    private void buildLearnedSections() {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.hasData(ModCapabilities.NEN)) return;
        INenCapability cap = player.getData(ModCapabilities.NEN);
        java.util.Set<String> learned = cap.getLearnedHatsu();
        if (learned.isEmpty()) return;

        Language lang = Language.getInstance();
        for (String id : learned) {
            HatsuTechnique tech = HatsuRegistry.get(id);
            if (tech == null) continue;
            String name = lang.getOrDefault("hatsu.myhunterxh." + id, id);
            String desc = lang.getOrDefault("hatsu.myhunterxh." + id + ".desc", "");
            String use = lang.getOrDefault("hatsu.myhunterxh." + id + ".use", "");
            String howto = lang.getOrDefault("hatsu.myhunterxh." + id + ".howto", "");

            List<Component> paras = new ArrayList<>();
            paras.add(Component.literal("§7Tipo: §f" + tech.type().getDisplayName()
                    + "  §7Coste: §f" + (int) tech.baseNenCost() + " aura"
                    + "  §7Recarga: §f" + (tech.cooldownTicks() / 20) + "s"));
            paras.add(Component.literal("§7Mentor: §f" + rankLabel(tech)));
            if (!desc.isEmpty()) paras.add(Component.literal("§6Descripción: §r" + desc));
            if (!use.isEmpty()) paras.add(Component.literal("§6Uso: §r" + use));
            if (!howto.isEmpty()) paras.add(Component.literal("§6Cómo usarlo: §r" + howto));
            sections.add(new Section("§e" + name, paras));
        }
    }

    private static String rankLabel(HatsuTechnique tech) {
        return switch (tech.rank()) {
            case PRINCIPIANTE -> "Principiante";
            case AVANZADO -> "Avanzado";
            case MAESTRO -> "Maestro";
        };
    }

    /** Parte cada sección en páginas que caben en el panel (sin desbordar en vertical). */
    private void paginate() {
        pages.clear();
        int lineStep = this.font.lineHeight + 2;
        int maxLines = Math.max(1, (BODY_BOTTOM - BODY_TOP) / lineStep);

        for (Section s : sections) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (Component p : s.paragraphs()) {
                lines.addAll(this.font.split(p, TEXT_WIDTH));
                lines.add(FormattedCharSequence.EMPTY); // separador entre párrafos
            }
            while (!lines.isEmpty() && lines.get(lines.size() - 1) == FormattedCharSequence.EMPTY) {
                lines.remove(lines.size() - 1);
            }
            if (lines.isEmpty()) {
                pages.add(new Page(s.title(), List.of()));
                continue;
            }
            int i = 0;
            boolean first = true;
            while (i < lines.size()) {
                List<FormattedCharSequence> slice = new ArrayList<>();
                for (int c = 0; c < maxLines && i < lines.size(); c++, i++) {
                    slice.add(lines.get(i));
                }
                pages.add(new Page(first ? s.title() : s.title() + " (cont.)", slice));
                first = false;
            }
        }
        if (pages.isEmpty()) pages.add(new Page("Guía del Nen", List.of()));
        index = Math.max(0, Math.min(index, pages.size() - 1));
    }

    @Override
    public void tick() { ticks++; }

    @Override
    protected void init() {
        paginate();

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
        this.renderBackground(g, mouseX, mouseY, partialTick);

        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - PAGE_W / 2;
        int top  = cy - PAGE_H / 2;
        int right = left + PAGE_W;

        // Panel dibujado EXACTAMENTE como el Árbol de Hatsu (g.fill sólido).
        g.fill(left - 1, top - 1, right + 1, top + PAGE_H + 1, 0xFFB8860B);
        g.fill(left, top, right, top + PAGE_H, 0xF20C0A12);
        g.fill(left, top, right, top + 19, 0xFF181020);
        g.fill(left, top + 19, right, top + 20, 0xFFFFD23C);

        float pulse = 0.5f + 0.5f * (float) Math.sin(ticks * 0.15);
        NenUI.disc(g, right - 14, top + 10, 7, NenUI.withAlpha(type.getColor(), (int) (0x88 + 0x44 * pulse)));
        NenUI.ring(g, right - 14, top + 10, 8, 1, NenUI.GOLD_DARK);

        Page page = pages.get(index);
        // Título recortado al ancho disponible para no salirse de la cabecera.
        String title = this.font.plainSubstrByWidth(page.title(), PAGE_W - 40);
        g.drawCenteredString(this.font, title, cx - 8, top + 6, 0xFFFFD23C);

        int x = left + 12;
        int y = top + BODY_TOP;
        for (FormattedCharSequence line : page.lines()) {
            g.drawString(this.font, line, x, y, 0xFFDDDDEE, false);
            y += this.font.lineHeight + 2;
        }

        String pageNum = (index + 1) + " / " + pages.size();
        g.drawCenteredString(this.font, Component.literal(pageNum), cx, top + PAGE_H - 14, 0xFF666688);
        int barW = PAGE_W - 40;
        float progress = pages.size() > 1 ? (float) index / (pages.size() - 1) : 1f;
        g.fill(left + 20, top + PAGE_H - 6, right - 20, top + PAGE_H - 4, 0xFF1A1A2E);
        g.fill(left + 20, top + PAGE_H - 6, left + 20 + (int) (barW * progress), top + PAGE_H - 4,
                NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0xAA));

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
