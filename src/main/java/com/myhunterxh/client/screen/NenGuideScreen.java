package com.myhunterxh.client.screen;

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
 * Libro guia del Nen: GUI propia y sencilla (alternativa a Patchouli, que no tiene
 * release para 1.21.4). Muestra paginas paginadas con el contenido de la guia y una
 * primera pagina personalizada segun el tipo de Nen del jugador.
 */
public class NenGuideScreen extends Screen {

    private record Page(Component title, List<Component> paragraphs) {}

    private static final int TEXT_WIDTH = 240;
    private static final int TITLE_COLOR = 0xFFFFD700;
    private static final int BODY_COLOR = 0xFFE0E0E0;

    private final NenType type;
    private final List<Page> pages = new ArrayList<>();
    private int index;

    private Button prev;
    private Button next;

    public NenGuideScreen(NenType type) {
        super(Component.literal("Guía del Nen"));
        this.type = type;
        buildPages();
    }

    private void buildPages() {
        pages.add(new Page(Component.literal("Guía del Nen"), List.of(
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
    protected void init() {
        int y = this.height - 36;
        this.prev = addRenderableWidget(Button.builder(Component.literal("< Anterior"), b -> turn(-1))
                .bounds(this.width / 2 - 130, y, 80, 20).build());
        this.next = addRenderableWidget(Button.builder(Component.literal("Siguiente >"), b -> turn(1))
                .bounds(this.width / 2 + 50, y, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(this.width / 2 - 40, y, 80, 20).build());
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        Page page = pages.get(index);
        int cx = this.width / 2;

        graphics.drawCenteredString(this.font, page.title(), cx, 30, TITLE_COLOR);

        int x = cx - TEXT_WIDTH / 2;
        int y = 56;
        for (Component paragraph : page.paragraphs()) {
            for (FormattedCharSequence line : this.font.split(paragraph, TEXT_WIDTH)) {
                graphics.drawString(this.font, line, x, y, BODY_COLOR);
                y += this.font.lineHeight + 2;
            }
            y += 6;
        }

        graphics.drawCenteredString(this.font,
                Component.literal((index + 1) + " / " + pages.size()), cx, this.height - 52, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
