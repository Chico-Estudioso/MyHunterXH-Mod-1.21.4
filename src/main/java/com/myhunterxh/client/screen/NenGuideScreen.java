package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.HatsuIcons;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.element.Element;
import com.myhunterxh.hatsu.element.Elements;
import com.myhunterxh.hatsu.element.Reaction;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas.Umbrella;
import com.myhunterxh.items.Origins;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.prestige.Mineral;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * El Libro de Nen: un índice a la izquierda y el capítulo a la derecha. Las teclas son las que tengas puestas de verdad, y al
 * final salen los Hatsus que ya sabes con su explicación. El buscador mira también los Hatsus que te faltan (y dice quién los
 * enseña) y los objetos del mod (y dice de dónde salen).
 */
public class NenGuideScreen extends PickScreen {

    /** Un capítulo del libro, un Hatsu ({@code tech}) o un objeto ({@code item}). {@code found}: solo sale al buscarlo. */
    private record Chapter(String id, Supplier<ItemStack> icon, HatsuTechnique tech, Item item, boolean found) {}

    private static final Map<SkillTree, KeyMapping> KEYS = Map.of(SkillTree.TEN, NenKeyMappings.TEN, SkillTree.REN, NenKeyMappings.REN,
            SkillTree.GYO, NenKeyMappings.GYO, SkillTree.ZETSU, NenKeyMappings.ZETSU, SkillTree.KEN, NenKeyMappings.KEN,
            SkillTree.KO, NenKeyMappings.KO, SkillTree.EN, NenKeyMappings.EN, SkillTree.RYU, NenKeyMappings.RYU, SkillTree.IN, NenKeyMappings.IN);

    private final NenType type;
    /** Todo lo que se puede buscar, lo que sale sin buscar nada y lo que se ve ahora. */
    private final List<Chapter> all = new ArrayList<>();
    private final List<Chapter> index = new ArrayList<>();
    private List<Chapter> chapters = index;
    /** El texto de cada cosa sin tildes ni mayúsculas. Se prepara la primera vez que se busca. */
    private final Map<Chapter, String> plain = new HashMap<>();
    private EditBox box;
    private String query = "";
    /** Lo que ocupa el buscador. Solo va encima de la lista: la página empieza a su altura. */
    private static final int SEARCH_H = 18;
    private int line;

    public NenGuideScreen(NenType type) {
        super(Component.translatable("item.myhunterxh.nen_book"));
        INenCapability cap = ClientNenData.localPlayer();
        // Manda tu tipo de verdad: el libro puede ser de otra persona.
        this.type = cap != null && cap.isNenUnlocked() ? cap.getNenType() : type;
        chapter("you", () -> new ItemStack(ModItems.HUNTER_CARD.get()));
        chapter("nen", () -> new ItemStack(ModItems.AURA_GEM.get()));
        chapter("types", () -> new ItemStack(ModItems.SILVER_CUP_LEAF.get()));
        chapter("techniques", () -> new ItemStack(Items.BLAZE_POWDER));
        chapter("keys", () -> new ItemStack(Items.COMPARATOR));
        chapter("exam", () -> new ItemStack(Items.WRITABLE_BOOK));
        chapter("levels", () -> new ItemStack(Items.EXPERIENCE_BOTTLE));
        chapter("training", () -> new ItemStack(Items.TARGET));
        chapter("attributes", () -> new ItemStack(Items.IRON_CHESTPLATE));
        chapter("hatsu", () -> new ItemStack(ModItems.NEN_BOOK.get()));
        chapter("elements", () -> new ItemStack(Items.WIND_CHARGE));
        chapter("mau_shu", () -> new ItemStack(Items.DIAMOND_PICKAXE));
        chapter("creator", () -> new ItemStack(Items.BRUSH));
        chapter("jobs", () -> new ItemStack(Items.PAPER));
        chapter("money", () -> new ItemStack(Items.GOLD_INGOT));
        chapter("phone", () -> new ItemStack(ModItems.HUNTER_PHONE.get()));
        chapter("living", () -> new ItemStack(Items.SPYGLASS));
        chapter("friends", () -> new ItemStack(Items.PLAYER_HEAD));
        chapter("island", () -> new ItemStack(Items.FILLED_MAP));
        chapter("bosses", () -> new ItemStack(Items.NETHERITE_SWORD));
        chapter("hunt", () -> new ItemStack(ModItems.HUNTING_KNIFE.get()));
        if (cap == null) {
            all.addAll(index);
            return;
        }
        // Quien aún no ha llegado no se entera por el libro.
        if (com.myhunterxh.company.Clans.canFound(cap)) chapter("clan", () -> new ItemStack(ModBlocks.CLAN_BANNER.get()));
        if (cap.innate().isReborn()) {
            chapter("rebirth", () -> new ItemStack(Items.TOTEM_OF_UNDYING));
            chapter("minerals", () -> new ItemStack(Mineral.ECOLITA.item()));
        }
        if (com.myhunterxh.expedition.Districts.isActThree(cap)) chapter("continent", () -> new ItemStack(ModItems.CONTINENT_MAP.get()));
        for (HatsuTechnique t : HatsuRegistry.all()) if (cap.hasLearnedHatsu(t.id())) index.add(new Chapter(t.id(), null, t, null, false));
        all.addAll(index);
        for (HatsuTechnique t : HatsuRegistry.all()) {
            if (!cap.hasLearnedHatsu(t.id()) && HatsuUmbrellas.forTechnique(t.id()) != null) all.add(new Chapter(t.id(), null, t, null, true));
        }
        for (Item item : Origins.all()) {
            if (Origins.isKnown(cap, item)) all.add(new Chapter(BuiltInRegistries.ITEM.getKey(item).getPath(), () -> new ItemStack(item), null, item, true));
        }
    }

    // ── Buscador ──────────────────────────────────────────────────────────────

    /** Para las fotos: con eso ya escrito. */
    public NenGuideScreen find(String text) {
        search(text);
        return this;
    }

    private void search(String text) {
        query = text;
        String want = plain(text).strip();
        if (want.length() < 2) chapters = index;
        else {
            // Primero lo que se llama así; después, donde se habla de ello.
            List<Chapter> named = new ArrayList<>(), told = new ArrayList<>();
            for (Chapter c : all) {
                if (plain(title(c).getString()).contains(want)) named.add(c);
                else if (plain.computeIfAbsent(c, k -> plain(text(k).getString())).contains(want)) told.add(c);
            }
            named.addAll(told);
            chapters = named;
        }
        sel = 0;
        scroll = 0;
        line = 0;
    }

    /** Sin tildes ni mayúsculas. */
    private static String plain(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    @Override
    protected void init() {
        super.init();
        box = new EditBox(this.font, listX() + 5, top() + HEAD + 3, listW() - 36, 10, tr("search"));
        box.setBordered(false);
        box.setMaxLength(32);
        box.setTextColor(0xFFFFFF);
        box.setHint(tr("search").copy().withStyle(ChatFormatting.DARK_GRAY));
        box.setValue(query);
        box.setResponder(this::search);
        addRenderableWidget(box);
    }

    @Override
    protected int headH() { return HEAD + SEARCH_H; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        g.fill(x, y, x + listW(), y + 14, CELL);
        g.fill(x, y + 13, x + listW(), y + 14, box.isFocused() ? GOLD : EDGE);
        if (!query.isEmpty()) g.drawString(this.font, "×", x + listW() - 9, y + 3, inside(mouseX, mouseY) ? TEXT : DIM, false);
        if (chapters.isEmpty()) lines(g, tr("search.none"), x + 2, listY() + 4, listW() - 4, 10, DIM);
        else if (chapters != index) {
            String n = String.valueOf(chapters.size());
            g.drawString(this.font, n, x + listW() - 13 - this.font.width(n), y + 3, DIM, false);
        }
    }

    /** ¿Está encima de la cruz que borra lo escrito? */
    private boolean inside(double mx, double my) { return !query.isEmpty() && hit(mx, my, listX() + listW() - 12, top() + HEAD, 12, 14); }

    @Override
    protected boolean headClick(double mx, double my) {
        if (inside(mx, my)) {
            box.setValue("");
            return true;
        }
        if (!hit(mx, my, listX(), top() + HEAD, listW(), 14)) {
            setFocused(null);
            return false;
        }
        setFocused(box);
        return true;
    }

    /** La abre por ese capítulo o por ese Hatsu. */
    public NenGuideScreen page(String id) {
        for (int i = 0; i < chapters.size(); i++) if (chapters.get(i).id().equals(id)) sel = i;
        return this;
    }

    private void chapter(String id, Supplier<ItemStack> icon) { index.add(new Chapter(id, icon, null, null, false)); }

    private static Component tr(String key, Object... args) {
        return Component.translatable("guide.myhunterxh." + key, args);
    }

    private static Component name(NenType t) { return Component.translatable("nen.myhunterxh.type." + t.getSerialName()); }

    private static Component title(Chapter c) {
        if (c.item() != null) return c.icon().get().getHoverName();
        return c.tech() == null ? tr(c.id()) : Component.translatable(c.tech().nameKey());
    }

    private int color(Chapter c) {
        if (c.tech() != null) return 0xFF000000 | c.tech().type().getColor();
        return type == NenType.UNKNOWN ? GOLD : 0xFF000000 | type.getColor();
    }

    // ── Índice ────────────────────────────────────────────────────────────────

    @Override
    protected int count() { return chapters.size(); }

    @Override
    protected int listW() { return 138; }

    @Override
    protected int rowH() { return 21; }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        Chapter c = chapters.get(i);
        cell(g, x, y, w, h, on, hover, c.tech() == null ? EDGE : color(c));
        if (c.tech() == null) item(g, c.icon().get(), x + 5, y + 2, 14);
        else HatsuIcons.draw(g, c.tech(), x + 5, y + 2, 14);
        boolean missing = c.tech() != null && c.found(); // aún no lo sabes
        if (missing) g.fill(x + 5, y + 2, x + 19, y + 16, 0x99000000);
        NenUI.fitText(g, this.font, title(c), x + 23, y + h / 2 - 4, w - 27, on ? GOLD : hover ? TEXT : missing ? DIM : 0xFFC4C4D2);
    }

    @Override
    protected void picked(int i, int button, boolean again) { line = 0; }

    // ── Texto ─────────────────────────────────────────────────────────────────

    private Component text(Chapter c) {
        if (c.tech() != null) {
            String key = "hatsu.myhunterxh." + c.id();
            MutableComponent out = tr("tech", name(c.tech().type()), Component.translatable(c.tech().rank().getTranslationKey()),
                    Math.round(c.tech().baseNenCost()), c.tech().cooldownTicks() / 20).copy().withStyle(ChatFormatting.GRAY);
            Element element = Elements.of(c.id(), ClientNenData.localPlayer());
            if (element != null) out.append("\n").append(tr("tech.element", element.title().copy().withColor(element.color)).copy().withStyle(ChatFormatting.GRAY));
            for (String part : new String[] {".desc", ".use", ".howto"}) {
                if (net.minecraft.client.resources.language.I18n.exists(key + part)) out.append("\n\n").append(white(Component.translatable(key + part)));
            }
            Umbrella from = c.found() ? HatsuUmbrellas.forTechnique(c.id()) : null;
            if (from != null) out.append("\n\n").append(tr("tech.from", Component.translatable("entity.myhunterxh." + from.mentorId())).copy().withStyle(ChatFormatting.GOLD));
            return out;
        }
        if (c.item() != null) {
            ItemStack stack = c.icon().get();
            MutableComponent out = Component.empty();
            List<Component> what = ShopScreen.tips(stack);
            Component about = ShopScreen.about(stack);
            for (Component say : what.subList(Math.min(1, what.size()), what.size())) if (!say.getString().isBlank()) out.append(say).append("\n");
            if (!about.getString().isBlank()) out.append(about).append("\n");
            if (!out.getString().isEmpty()) out.append("\n");
            out.append(tr("origin").copy().withStyle(ChatFormatting.GOLD));
            for (Component way : Origins.of(c.item())) out.append("\n· ").append(way);
            return out;
        }
        MutableComponent out = Component.empty();
        switch (c.id()) {
            case "you" -> {
                INenCapability cap = ClientNenData.localPlayer();
                ElementAffinity element = cap == null ? ElementAffinity.NONE : cap.getElementAffinity();
                out.append(type.getFlavor());
                if (type == NenType.TRANSMUTER && element != ElementAffinity.NONE) out.append("\n\n").append(tr("you.element", element.getDisplayName()));
                out.append("\n\n").append(tr(type == NenType.UNKNOWN ? "you.unknown" : "you.text"));
            }
            case "techniques" -> {
                out.append(tr("techniques.text"));
                for (SkillTree s : SkillTree.values()) {
                    KeyMapping key = KEYS.get(s);
                    if (key == null) continue;
                    String id = "skill.myhunterxh." + s.name().toLowerCase(Locale.ROOT);
                    out.append("\n\n").append(Component.translatable(id).withStyle(ChatFormatting.GOLD))
                            .append(tr("techniques.level", s.getRequiredLevel(), key.getTranslatedKeyMessage()).copy().withStyle(ChatFormatting.GRAY))
                            .append("\n").append(sentence(id + ".what"));
                }
            }
            case "elements" -> {
                out.append(tr("elements.text"));
                for (Reaction r : Reaction.values()) {
                    out.append("\n\n").append(r.title().copy().withColor(r.color)).append(" ")
                            .append(tr("elements.pair", r.on.title(), r.by.title()).copy().withStyle(ChatFormatting.GRAY)).append("\n").append(r.desc());
                }
            }
            case "attributes" -> {
                out.append(tr("attributes.text"));
                for (HunterAttribute a : HunterAttribute.values()) {
                    String id = "attribute.myhunterxh." + a.name().toLowerCase(Locale.ROOT);
                    out.append("\n\n").append(Component.translatable(id).withStyle(ChatFormatting.GOLD)).append("\n").append(Component.translatable(id + ".train"));
                }
            }
            default -> out.append(tr(c.id() + ".text"));
        }
        return out;
    }

    /** Esas explicaciones van a mitad de frase en otros sitios: aquí empiezan en mayúscula y acaban en punto. */
    private static String sentence(String key) {
        String text = Component.translatable(key).getString();
        return text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1) + ".";
    }

    private static MutableComponent white(MutableComponent c) { return c.withStyle(ChatFormatting.WHITE); }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        Chapter c = chapters.get(i);
        int color = color(c);
        y -= SEARCH_H;
        h += SEARCH_H;
        stage(g, x, y, w, 34, color);
        if (c.tech() == null) item(g, c.icon().get(), x + 7, y + 5, 24);
        else HatsuIcons.draw(g, c.tech(), x + 7, y + 5, 24);
        NenUI.fitText(g, this.font, title(c), x + 39, y + 13, w - 45, color);
        y += 42;
        h -= 42;
        if (c.id().equals("keys")) {
            keys(g, x, y, w);
            return;
        }
        if (c.id().equals("types")) {
            hexagon(g, x + w / 2, y + 48);
            y += 104;
            h -= 104;
        }
        List<FormattedCharSequence> all = this.font.split(text(c), w - 8);
        int fit = h / 10, last = Math.max(0, all.size() - fit);
        line = Math.max(0, Math.min(last, line));
        for (int k = line; k < Math.min(all.size(), line + fit); k++) g.drawString(this.font, all.get(k), x, y + (k - line) * 10, TEXT, false);
        if (last == 0) return;
        int track = fit * 10, thumb = Math.max(14, track * fit / all.size()), ty = y + (track - thumb) * line / last;
        g.fill(x + w - 2, y, x + w, y + track, 0xFF24242E);
        g.fill(x + w - 2, ty, x + w, ty + thumb, GOLD);
    }

    /** Los seis tipos con el tuyo encendido: los que se tocan son compatibles. */
    private void hexagon(GuiGraphics g, int cx, int cy) {
        List<NenType> ring = NenType.hexagon();
        int[] px = new int[6], py = new int[6];
        for (int i = 0; i < 6; i++) {
            double a = -Math.PI / 2 + Math.PI / 3 * i;
            px[i] = cx + (int) Math.round(Math.cos(a) * 44);
            py[i] = cy + (int) Math.round(Math.sin(a) * 38);
        }
        for (int i = 0; i < 6; i++) NenUI.line(g, px[i], py[i], px[(i + 1) % 6], py[(i + 1) % 6], 0xFF5A5470);
        for (int i = 0; i < 6; i++) {
            NenType t = ring.get(i);
            int color = 0xFF000000 | t.getColor();
            if (t == type) NenUI.glow(g, px[i], py[i], 12, color, 120, 6);
            NenUI.disc(g, px[i], py[i], t == type ? 7 : 5, color);
            Component name = name(t);
            int tw = this.font.width(name), side = Integer.signum(px[i] - cx);
            int tx = side == 0 ? px[i] + 11 : side > 0 ? px[i] + 11 : px[i] - 11 - tw;
            g.drawString(this.font, name, tx, py[i] - 4, t == type ? color : TEXT, false);
        }
    }

    private void keys(GuiGraphics g, int x, int y, int w) {
        KeyMapping[] all = {NenKeyMappings.TOGGLE_AURA, NenKeyMappings.TEN, NenKeyMappings.REN, NenKeyMappings.ZETSU, NenKeyMappings.KO,
                NenKeyMappings.KEN, NenKeyMappings.EN, NenKeyMappings.GYO, NenKeyMappings.IN, NenKeyMappings.RYU, NenKeyMappings.HATSU_BAR,
                NenKeyMappings.HATSU_LOADOUT, NenKeyMappings.NEN_BEAST, NenKeyMappings.INNATE};
        INenCapability cap = ClientNenData.localPlayer();
        List<KeyMapping> shown = new ArrayList<>(List.of(all));
        if (cap != null && cap.innate().isReborn()) shown.addAll(List.of(NenKeyMappings.GEAR, NenKeyMappings.LOADOUT));
        for (KeyMapping key : shown) {
            Component bound = key.getTranslatedKeyMessage();
            int tw = this.font.width(bound) + 8;
            g.fill(x, y + 10, x + w - tw - 4, y + 11, 0xFF221E2E);
            NenUI.fitText(g, this.font, Component.translatable(key.getName()), x + 2, y, w - tw - 8, TEXT);
            g.fill(x + w - tw, y - 1, x + w, y + 9, 0xFF2A2440);
            g.drawString(this.font, bound, x + w - tw + 4, y, GOLD, false);
            y += 12;
        }
        NenUI.fitText(g, this.font, tr("keys.text"), x, y + 4, w, DIM);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx < detailX() - 6) return super.mouseScrolled(mx, my, dx, dy);
        line -= (int) Math.signum(dy) * 3;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int before = sel;
        boolean done = super.keyPressed(key, scan, mods);
        if (sel != before) line = 0;
        return done;
    }

    /** Basta con ponerse a escribir: el buscador coge el foco solo. */
    @Override
    public boolean charTyped(char c, int mods) {
        if (!box.isFocused()) setFocused(box);
        return super.charTyped(c, mods);
    }
}
