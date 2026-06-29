package com.myhunterxh.client.screen;

import com.myhunterxh.card.CardCategory;
import com.myhunterxh.card.CardDef;
import com.myhunterxh.card.Cards;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.UseCardPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Libro de cartas: muestra la colección del jugador (sincronizada) como una rejilla de iconos
 * ordenada por rareza, con pestañas por categoría (General, Jefes, Utilidades, Bestias, Cosméticas).
 * Clic en una carta = usarla (packet {@link UseCardPacket}); la pantalla se cierra y el efecto se
 * resuelve en el servidor.
 */
public class CardBookScreen extends Screen {

    private static final int PANEL_W = 256;
    private static final int PANEL_H = 200;
    private static final int GRID_COLS = 9;
    private static final int CELL = 24;
    private static final int PURPLE = 0xFF9B59B6;

    private static final String[] TAB_KEYS = {
            "book.myhunterxh.tab_general", "book.myhunterxh.tab_bosses",
            "book.myhunterxh.tab_utilities", "book.myhunterxh.tab_beasts",
            "book.myhunterxh.tab_cosmetics"
    };
    private static final CardCategory[] TAB_CATS = {
            null, CardCategory.BOSS, CardCategory.UTILITY, CardCategory.BEAST, CardCategory.COSMETIC
    };

    private final List<String> srcIds = new ArrayList<>();
    private final List<Integer> srcCounts = new ArrayList<>();
    private final List<String> cardIds = new ArrayList<>();
    private final List<Integer> counts = new ArrayList<>();
    private CardCategory filter = null; // null = General (todas)

    public CardBookScreen() {
        super(Component.translatable("book.myhunterxh.title"));
    }

    @Override
    protected void init() {
        srcIds.clear();
        srcCounts.clear();
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null) {
            List<Map.Entry<String, Integer>> entries = new ArrayList<>(cap.getOwnedCards().entrySet());
            entries.sort((a, b) -> {
                int ra = rarityOrdinal(a.getKey());
                int rb = rarityOrdinal(b.getKey());
                if (ra != rb) return Integer.compare(rb, ra); // SS (mayor ordinal) primero
                return a.getKey().compareTo(b.getKey());
            });
            for (Map.Entry<String, Integer> e : entries) {
                srcIds.add(e.getKey());
                srcCounts.add(e.getValue());
            }
        }
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        cardIds.clear();
        counts.clear();
        for (int i = 0; i < srcIds.size(); i++) {
            if (filter == null || categoryOf(srcIds.get(i)) == filter) {
                cardIds.add(srcIds.get(i));
                counts.add(srcCounts.get(i));
            }
        }
        int cx = width / 2;
        int left = cx - PANEL_W / 2;
        int top = height / 2 - PANEL_H / 2;

        int tabW = (PANEL_W - 16) / TAB_CATS.length;
        for (int t = 0; t < TAB_CATS.length; t++) {
            final CardCategory cat = TAB_CATS[t];
            Button tab = Button.builder(Component.translatable(TAB_KEYS[t]), b -> {
                filter = cat;
                rebuild();
            }).bounds(left + 8 + t * tabW, top + 22, tabW - 2, 14).build();
            tab.active = (filter != cat);
            addRenderableWidget(tab);
        }
        addRenderableWidget(Button.builder(Component.translatable("bank.myhunterxh.close"), b -> onClose())
                .bounds(cx - 30, top + PANEL_H - 24, 60, 20).build());
    }

    private static int rarityOrdinal(String cardId) {
        CardDef def = Cards.byId(cardId);
        return def != null ? def.rarity().ordinal() : -1;
    }

    private static CardCategory categoryOf(String cardId) {
        CardDef def = Cards.byId(cardId);
        return def != null ? def.category() : null;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        NenUI.screenBackdrop(g, this.width, this.height);
        int cx = width / 2;
        int left = cx - PANEL_W / 2;
        int top = height / 2 - PANEL_H / 2;

        NenUI.panel(g, left, top, PANEL_W, PANEL_H, NenUI.PANEL_BG, PURPLE);
        NenUI.headerBanner(g, left + 1, top + 1, PANEL_W - 2, 20);
        g.drawCenteredString(font, "✦ " + this.title.getString() + " ✦", cx, top + 7, NenUI.GOLD);

        List<Component> hoverTip = null;
        if (cardIds.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("book.myhunterxh.empty").getString(),
                    cx, top + PANEL_H / 2 - 4, 0xFFAAAAAA);
        } else {
            int gridLeft = left + 16;
            int gridTop = top + 44;
            for (int i = 0; i < cardIds.size(); i++) {
                String id = cardIds.get(i);
                int count = counts.get(i);
                int x = gridLeft + (i % GRID_COLS) * CELL;
                int y = gridTop + (i / GRID_COLS) * CELL;

                CardDef def = Cards.byId(id);
                int rgb = 0xFFFFFF;
                if (def != null) {
                    Integer c = def.rarity().color().getColor();
                    if (c != null) rgb = c;
                }
                g.fill(x - 2, y - 2, x + 18, y + 18, NenUI.withAlpha(rgb, 0x55));

                Item item = Cards.displayItem(id);
                ItemStack stack = ItemStack.EMPTY;
                if (item != null) {
                    stack = new ItemStack(item);
                    stack.setCount(Math.min(count, 99));
                }
                if (!stack.isEmpty()) {
                    g.renderItem(stack, x, y);
                    g.renderItemDecorations(font, stack, x, y);
                } else {
                    g.drawString(font, "?", x + 5, y + 4, rgb);
                }

                if (mouseX >= x - 2 && mouseX < x + 18 && mouseY >= y - 2 && mouseY < y + 18) {
                    Component name = !stack.isEmpty() ? stack.getHoverName() : Component.literal(id);
                    hoverTip = new ArrayList<>();
                    hoverTip.add(def != null ? name.copy().withStyle(def.rarity().color()) : name);
                    if (def != null) {
                        hoverTip.add(Component.translatable("card.myhunterxh.rarity",
                                Component.literal(def.rarity().name()).withStyle(def.rarity().color())));
                    }
                    hoverTip.add(Component.translatable("card.desc.myhunterxh." + id));
                    hoverTip.add(Component.translatable("book.myhunterxh.use_hint"));
                }
            }
        }

        super.render(g, mouseX, mouseY, partial);
        if (hoverTip != null) {
            g.renderComponentTooltip(font, hoverTip, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && !cardIds.isEmpty()) {
            int cx = width / 2;
            int left = cx - PANEL_W / 2;
            int top = height / 2 - PANEL_H / 2;
            int gridLeft = left + 16;
            int gridTop = top + 44;
            for (int i = 0; i < cardIds.size(); i++) {
                int x = gridLeft + (i % GRID_COLS) * CELL;
                int y = gridTop + (i / GRID_COLS) * CELL;
                if (mouseX >= x - 2 && mouseX < x + 18 && mouseY >= y - 2 && mouseY < y + 18) {
                    PacketDistributor.sendToServer(new UseCardPacket(cardIds.get(i)));
                    onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
