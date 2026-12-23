package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.CraftAlchemyPacket;
import com.myhunterxh.quimera.AlchemyRecipe;
import com.myhunterxh.quimera.AlchemyRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Interfaz de la Mesa de Alquimia (Ciencia Quimera): lista de recetas de <b>ranuras temáticas</b>.
 * Cada receta muestra su salida, sus ingredientes y si puedes crearla (según tu inventario); al
 * hacer clic en una crafteable, envía {@link CraftAlchemyPacket}. Los viales se crean con Ren
 * (fuera de la mesa).
 */
public class AlchemyTableScreen extends NenScreen {

    private static final int W = 300;
    private static final int H = 210;
    private static final int ROW_H = 30;
    private static final int PANEL_BG = 0xF20E0B14;
    private static final int PANEL_BORDER = 0xFF7E3FB0;
    private static final int CELL_BG = 0xFF1A1622;
    private static final int CELL_SEL = 0xFF2A2440;
    private static final int GOLD = 0xFFFFD23C;
    private static final int TEXT = 0xFFCCCCDD;
    private static final int DIM = 0xFF7A7A8A;
    private static final int GREEN = 0xFF9CE6A0;
    private static final int RED = 0xFFCC5555;

    public AlchemyTableScreen() {
        super(Component.translatable("screen.myhunterxh.alchemy_table"));
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private int listTop() { return top() + 40; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left();
        if (inBackChip(mx, my, l + 6, top() + 5, "Cerrar")) { onClose(); return true; }
        List<AlchemyRecipe> recipes = AlchemyRecipes.all();
        Player p = Minecraft.getInstance().player;
        int gy = listTop();
        for (int i = 0; i < recipes.size(); i++) {
            int ry = gy + i * ROW_H;
            if (mx >= l + 10 && mx < l + W - 10 && my >= ry && my < ry + ROW_H - 2) {
                INenCapability cap = ClientNenData.localPlayer();
                if (p != null && cap != null && AlchemyRecipes.isKnown(cap, recipes.get(i))
                        && AlchemyRecipes.hasIngredients(p, recipes.get(i))) {
                    PacketDistributor.sendToServer(new CraftAlchemyPacket(recipes.get(i).id()));
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top();

        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, PANEL_BORDER);
        g.fill(l, t, l + W, t + H, PANEL_BG);
        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.alchemy_table"),
                l + W / 2, t + 8, GOLD);
        drawBackChip(g, l + 6, t + 5, mouseX, mouseY, "Cerrar");

        INenCapability cap = ClientNenData.localPlayer();
        NenType type = cap != null ? cap.getNenType() : NenType.UNKNOWN;
        int aura = cap != null ? (int) cap.getCurrentAura() : 0;
        int maxAura = cap != null ? (int) cap.getMaxAura() : 0;
        g.drawString(this.font, "§7"
                + Component.translatable("nen.myhunterxh.type." + type.getSerialName()).getString()
                + " · " + aura + "/" + maxAura + "✦", l + 12, t + 24, DIM, false);

        Player p = Minecraft.getInstance().player;
        List<AlchemyRecipe> recipes = AlchemyRecipes.all();
        int gy = listTop();
        for (int i = 0; i < recipes.size(); i++) {
            AlchemyRecipe recipe = recipes.get(i);
            int ry = gy + i * ROW_H;
            if (cap != null && !AlchemyRecipes.isKnown(cap, recipe)) {
                g.fill(l + 10, ry, l + W - 10, ry + ROW_H - 2, CELL_BG);
                g.drawString(this.font, "???", l + 14, ry + 4, DIM, false);
                g.drawString(this.font, "§7Está en un taller del Corazón Carmesí.", l + 14, ry + 16, DIM, false);
                continue;
            }
            boolean craftable = p != null && AlchemyRecipes.hasIngredients(p, recipe);
            boolean hover = mouseX >= l + 10 && mouseX < l + W - 10 && mouseY >= ry && mouseY < ry + ROW_H - 2;
            g.fill(l + 10, ry, l + W - 10, ry + ROW_H - 2, (hover && craftable) ? CELL_SEL : CELL_BG);

            String out = recipe.outputStack().getHoverName().getString();
            g.drawString(this.font, out, l + 14, ry + 4, craftable ? GREEN : TEXT, false);
            g.drawString(this.font, craftable ? "§a✔" : "§c✘", l + W - 22, ry + 4, craftable ? GREEN : RED, false);

            // Ingredientes.
            StringBuilder sb = new StringBuilder("§7");
            List<AlchemyRecipe.Ingredient> ings = recipe.ingredients();
            for (int j = 0; j < ings.size(); j++) {
                AlchemyRecipe.Ingredient ing = ings.get(j);
                if (j > 0) sb.append(", ");
                sb.append(ing.count()).append("× ")
                        .append(Component.translatable(ing.display().getDescriptionId()).getString());
            }
            g.drawString(this.font, trim(sb.toString(), W - 28), l + 14, ry + 16, DIM, false);
        }

        g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.alchemy_table.vials_hint"),
                l + W / 2, t + H - 12, DIM);
    }

    private String trim(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        return this.font.plainSubstrByWidth(s, maxW - this.font.width("…")) + "…";
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
