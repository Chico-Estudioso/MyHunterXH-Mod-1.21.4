package com.myhunterxh.client.screen;

import com.myhunterxh.common.registry.ModCapabilities;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Libro guía del Nen. Construido a partir de {@link HatsuTreeScreen} (misma técnica de dibujo:
 * {@code renderBackground} + panel con {@code g.fill} + texto sin sombra + clics por zona con
 * {@code mouseClicked}, SIN widgets {@code Button}). Contenido paginado: secciones de guía + una
 * página por cada Hatsu aprendida.
 */
public class NenGuideScreen extends NenScreen {

    private record Section(String title, List<Component> paragraphs) {}
    private record Page(String title, List<FormattedCharSequence> lines) {}

    private static final int PAGE_W = 300;
    private static final int PAGE_H = 230;
    private static final int TEXT_WIDTH = PAGE_W - 24;
    private static final int BODY_TOP = 28;
    private static final int BODY_BOTTOM = PAGE_H - 30;

    private static final int PANEL_BG = 0xF20C0A12;
    private static final int PANEL_BORDER = 0xFFB8860B;
    private static final int HEADER_BG = 0xFF181020;
    private static final int CELL_BG = 0xFF181423;
    private static final int CELL_SEL = 0xFF332811;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCED0DE;
    private static final int DIM = 0xFF6E6E80;

    private final NenType type;
    private final List<Section> sections = new ArrayList<>();
    private final List<Page> pages = new ArrayList<>();
    private int index;

    public NenGuideScreen(NenType type) {
        super(Component.literal("Guía del Nen"));
        // Usa el tipo REAL del jugador (el del item puede no coincidir con tu afinidad).
        NenType actual = type;
        Player p = Minecraft.getInstance().player;
        if (p != null && p.hasData(ModCapabilities.NEN)) {
            INenCapability c = p.getData(ModCapabilities.NEN);
            if (c != null && c.isNenUnlocked()) actual = c.getNenType();
        }
        this.type = actual;
        buildSections();
    }

    private int left() { return (this.width - PAGE_W) / 2; }
    private int top() { return (this.height - PAGE_H) / 2; }

    /** Afinidad elemental real del jugador (solo relevante para Transmutadores). */
    private ElementAffinity playerAffinity() {
        Player p = Minecraft.getInstance().player;
        if (p != null && p.hasData(ModCapabilities.NEN)) {
            INenCapability c = p.getData(ModCapabilities.NEN);
            if (c != null) return c.getElementAffinity();
        }
        return ElementAffinity.NONE;
    }

    private void buildSections() {
        List<Component> intro = new ArrayList<>();
        intro.add(Component.literal("Bienvenido, aspirante a Cazador. Esta guía recoge lo esencial sobre el Nen."));
        intro.add(Component.literal("Tu tipo de Nen: §e" + type.getDisplayName().toUpperCase()));
        intro.add(Component.literal(type.getFlavor()));
        if (type == NenType.TRANSMUTER) {
            ElementAffinity ea = playerAffinity();
            if (ea != null && ea != ElementAffinity.NONE) {
                intro.add(Component.literal("§bTu elemento: " + ea.getDisplayName().toUpperCase()
                        + ". §rTu técnica Mau (Sneak + clic derecho con la mano vacía) lo desata."));
            }
        }
        sections.add(new Section("Guía del Nen — " + type.getDisplayName(), intro));
        sections.add(new Section("¿Qué es el Nen?", List.of(
                Component.literal("El Nen es la capacidad de controlar el aura, la energía vital que emana de todo ser vivo. Quien lo domina puede reforzar su cuerpo, proyectar su voluntad y desatar habilidades únicas."),
                Component.literal("El aura vuelve sola. Fuera de combate se llena en poco más de un minuto; peleando tarda unos cuatro. En Zetsu vuelve el doble de rápido. Si llega a cero con el aura encendida, sufres un Colapso."))));
        sections.add(new Section("Los seis tipos", List.of(
                Component.literal("Reforzador: fuerza y resistencia. Transmutador: altera el aura. Emisor: aura a distancia."),
                Component.literal("Conjurador: crea objetos y contratos. Manipulador: controla entidades. Especialista: habilidades únicas e impredecibles."),
                Component.literal("Los tipos adyacentes en el hexágono son compatibles; los opuestos, costosos."))));
        sections.add(new Section("Técnicas fundamentales", List.of(
                Component.literal("Solo puedes estar en una postura a la vez. Al soltar Ren, Ken o Ryu vuelves a Ten."),
                Component.literal("Ten (nivel 5): te cubre sin gastar aura y te deja recuperarla."),
                Component.literal("Ren (nivel 10): la que más pega, ×1,6. Defiende como Ten y gasta mucha aura. Cuanto más lo aguantes, más tarda en recargarse."),
                Component.literal("Zetsu (nivel 20): apagas el aura. No te detectan, corres más y la recuperas el doble de rápido, pero no tienes defensa."),
                Component.literal("Ken (nivel 25): la que más aguanta. Tus golpes no llevan aura."),
                Component.literal("Ryu (nivel 50): a medio camino, ×1,4 y más defensa que Ten."),
                Component.literal("Ko (nivel 30): toda el aura en un golpe. Tienes 10 segundos para darlo; si no, recuperas la mitad de lo que costó."),
                Component.literal("Gyo (nivel 15) ve auras ocultas y lee a tu rival. En (nivel 35) percibe a todos los que hay cerca, pero mientras no recuperas aura."))));
        sections.add(new Section("El Examen de Cazador", List.of(
                Component.literal("Habla con el Examinador en las Ruinas de la Asociación para iniciar el examen: test de conocimiento, arena de resistencia e ingenio."),
                Component.literal("Al superarlo, Isaac Netero te entrega la Tarjeta de Cazador y despierta tu Nen. Usa la Copa con Hoja para revelar tu tipo."))));

        sections.add(new Section("Técnicas y teclas", List.of(
                Component.literal("Aura (on/off): V   ·   Ten: X   ·   Ren: R   ·   Zetsu: Z"),
                Component.literal("Ko: G   ·   Ken: K   ·   En: N   ·   Gyo: C   ·   Ryu: Y"),
                Component.literal("Bestia de Nen: O (con Sneak le ordenas atacar a lo que miras)."),
                Component.literal("Loadout de Hatsu: H. Barra de combate: ALT izquierdo (en modo Nen las teclas 1-8 lanzan tus Hatsu equipados)."),
                Component.literal("Mau (instinto innato): Sneak + clic derecho con la mano vacía. Coste de aura bajo; su efecto depende de tu tipo (y para el Transmutador, de su elemento)."))));

        sections.add(new Section("Cómo subir de nivel y rango", List.of(
                Component.literal("Tu rango de Cazador sube acumulando XP. Maneras de ganarla:"),
                Component.literal("• Derrotar enemigos con el aura activa (Ten/Ren)."),
                Component.literal("• Dañar con técnicas de Nen y lanzar Hatsu."),
                Component.literal("• Mantener Ren/Ken/En: sostener el aura otorga XP poco a poco."),
                Component.literal("• Aguantar el Ren y batir tu récord (Prueba de Ren)."),
                Component.literal("• Meditar junto a una Piedra de Meditación."),
                Component.literal("• Sparring con mentores."),
                Component.literal("• Misiones del tablón y contratos del Ordenador de Cazador."),
                Component.literal("• Trabajos de la Mafia y combates de Heaven's Arena."),
                Component.literal("• Completar Logros de Nen (los ves en la Tarjeta de Cazador)."))));

        sections.add(new Section("Meditación", List.of(
                Component.literal("Agáchate (Sneak) junto a una Piedra de Meditación para meditar."),
                Component.literal("Regeneras aura y ganas XP de Cazador en intervalos."),
                Component.literal("La XP por meditar tiene un tope diario para evitar el farmeo excesivo."))));

        sections.add(new Section("Prueba de Ren", List.of(
                Component.literal("Mantén el Ren (R) tanto como puedas. Al soltarlo se evalúa cuánto aguantaste."),
                Component.literal("Si superas tu marca anterior registras un nuevo récord."),
                Component.literal("Ganas XP por cada hito de tiempo alcanzado; tu récord cuenta para los Logros."))));

        sections.add(new Section("Economía y crafteo", List.of(
                Component.literal("Jenny es la moneda. Guarda las monedas físicas en el Banco de Jenny."),
                Component.literal("Compra y vende en la Tienda. Fabrica materiales de Nen en la Forja de Nen."),
                Component.literal("En el Árbol de Hatsu aprendes técnicas gastando aura y materiales."))));

        sections.add(new Section("Mentores y el Árbol", List.of(
                Component.literal("Cada tipo de Nen tiene su Árbol de Hatsu con tres tiers."),
                Component.literal("Un mentor debe ABRIR cada tier; además necesitas el rango de Cazador suficiente."),
                Component.literal("Una vez abierto, haz clic en un nodo disponible para aprenderlo."))));

        buildLearnedSections();
    }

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

    private void paginate() {
        pages.clear();
        int lineStep = this.font.lineHeight + 2;
        int maxLines = Math.max(1, (BODY_BOTTOM - BODY_TOP) / lineStep);
        for (Section sec : sections) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (Component p : sec.paragraphs()) {
                lines.addAll(this.font.split(p, TEXT_WIDTH));
                lines.add(FormattedCharSequence.EMPTY);
            }
            while (!lines.isEmpty() && lines.get(lines.size() - 1) == FormattedCharSequence.EMPTY) {
                lines.remove(lines.size() - 1);
            }
            if (lines.isEmpty()) { pages.add(new Page(sec.title(), List.of())); continue; }
            int i = 0;
            boolean first = true;
            while (i < lines.size()) {
                List<FormattedCharSequence> slice = new ArrayList<>();
                for (int c = 0; c < maxLines && i < lines.size(); c++, i++) slice.add(lines.get(i));
                pages.add(new Page(first ? sec.title() : sec.title() + " (cont.)", slice));
                first = false;
            }
        }
        if (pages.isEmpty()) pages.add(new Page("Guía del Nen", List.of()));
        index = Math.max(0, Math.min(index, pages.size() - 1));
    }

    @Override
    protected void init() { paginate(); }

    private void turn(int delta) {
        index = Math.max(0, Math.min(pages.size() - 1, index + delta));
    }

    // Zonas clicables del pie: ◀ , Cerrar , ▶
    private int footerY() { return top() + PAGE_H - 18; }
    private boolean inPrev(double mx, double my) {
        int l = left(); return mx >= l + 8 && mx < l + 30 && my >= footerY() && my < footerY() + 14;
    }
    private boolean inNext(double mx, double my) {
        int r = left() + PAGE_W; return mx >= r - 30 && mx < r - 8 && my >= footerY() && my < footerY() + 14;
    }
    private boolean inClose(double mx, double my) {
        int cx = left() + PAGE_W / 2;
        return mx >= cx - 30 && mx < cx + 30 && my >= footerY() && my < footerY() + 14;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inPrev(mx, my)) { turn(-1); return true; }
        if (inNext(mx, my)) { turn(1); return true; }
        if (inClose(mx, my)) { onClose(); return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top(), r = l + PAGE_W;
        int themeCol = 0xFF000000 | (type.getColor() & 0xFFFFFF);

        // Panel + cabecera (idéntico al Árbol).
        g.fill(l - 1, t - 1, r + 1, t + PAGE_H + 1, PANEL_BORDER);
        g.fill(l, t, r, t + PAGE_H, PANEL_BG);
        g.fill(l, t, r, t + 19, HEADER_BG);
        g.fill(l, t + 19, r, t + 20, themeCol);

        Page page = pages.get(index);
        String title = this.font.plainSubstrByWidth(page.title(), PAGE_W - 24);
        g.drawCenteredString(this.font, title, l + PAGE_W / 2, t + 6, GOLD);

        int x = l + 12;
        int y = t + BODY_TOP;
        for (FormattedCharSequence line : page.lines()) {
            g.drawString(this.font, line, x, y, TEXT, false);
            y += this.font.lineHeight + 2;
        }

        // Pie: ◀  Cerrar  ▶  + número de página.
        boolean hPrev = inPrev(mouseX, mouseY) && index > 0;
        boolean hNext = inNext(mouseX, mouseY) && index < pages.size() - 1;
        boolean hClose = inClose(mouseX, mouseY);
        int fy = footerY();
        g.drawString(this.font, "◀", l + 14, fy + 3, index > 0 ? (hPrev ? GOLD : TEXT) : DIM, false);
        g.drawString(this.font, "▶", r - 22, fy + 3, index < pages.size() - 1 ? (hNext ? GOLD : TEXT) : DIM, false);
        g.drawCenteredString(this.font, (index + 1) + " / " + pages.size(), l + PAGE_W / 2, fy - 9, DIM);
        g.drawCenteredString(this.font, "Cerrar", l + PAGE_W / 2, fy + 3, hClose ? GOLD : DIM);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
