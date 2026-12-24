package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.CraftAlchemyPacket;
import com.myhunterxh.quimera.AlchemyRecipe;
import com.myhunterxh.quimera.AlchemyRecipes;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Mesa de Ciencia Quimera: la receta en grande, con sus ingredientes alrededor y cuántos te faltan de cada uno. */
public class AlchemyTableScreen extends PickScreen {

    private static final int BREW = 0xFFB07CFF;

    public AlchemyTableScreen() {
        super(Component.translatable("screen.myhunterxh.alchemy_table"));
    }

    private static List<AlchemyRecipe> recipes() { return AlchemyRecipes.all(); }

    private static boolean known(AlchemyRecipe r) {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null && AlchemyRecipes.isKnown(cap, r);
    }

    private static boolean ready(AlchemyRecipe r) {
        Player p = net.minecraft.client.Minecraft.getInstance().player;
        return p != null && known(r) && AlchemyRecipes.hasIngredients(p, r);
    }

    /** Lo que se enseña de cada receta: el Mau no es un objeto, así que lleva su propio dibujo. */
    private static ItemStack icon(AlchemyRecipe r) {
        return "quimera_mau".equals(r.id()) ? new ItemStack(ModItems.AURA_CORE.get()) : r.outputStack();
    }

    private static Component name(AlchemyRecipe r) {
        if (!known(r)) return Component.literal("???");
        return "quimera_mau".equals(r.id()) ? Component.translatable("screen.myhunterxh.alchemy_table.mau") : r.outputStack().getHoverName();
    }

    @Override
    protected int count() { return recipes().size(); }

    @Override
    protected int rowH() { return 30; }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        AlchemyRecipe r = recipes().get(i);
        boolean ready = ready(r);
        cell(g, x, y, w, h, on, hover, !known(r) ? OFF : ready ? GOOD : BREW);
        if (known(r)) item(g, icon(r), x + 7, y + (h - 16) / 2, 16);
        else g.drawString(this.font, "?", x + 13, y + h / 2 - 4, OFF, false);
        NenUI.fitText(g, this.font, name(r), x + 28, y + h / 2 - 4, w - 44, !known(r) ? OFF : ready ? GOOD : TEXT);
        if (ready) g.drawString(this.font, "✔", x + w - 12, y + h / 2 - 4, GOOD, false);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        AlchemyRecipe r = recipes().get(i);
        int tall = 106, cx = x + w / 2, cy = y + 52;
        stage(g, x, y, w, tall, BREW);
        if (!known(r)) {
            g.drawCenteredString(this.font, "???", cx, cy - 4, DIM);
            lines(g, Component.translatable("screen.myhunterxh.alchemy_table.workshop"), x, y + tall + 8, w, 3, DIM);
            return;
        }
        Player p = this.minecraft.player;
        List<AlchemyRecipe.Ingredient> parts = r.ingredients();
        // Los ingredientes dan vueltas a lo que sale de ellos.
        double turn = Util.getMillis() % 12000 / 12000.0 * Math.PI * 2;
        for (int k = 0; k < parts.size(); k++) {
            double a = turn + Math.PI * 2 * k / parts.size();
            int px = cx + (int) Math.round(Math.cos(a) * 62), py = cy + (int) Math.round(Math.sin(a) * 30);
            boolean enough = p != null && AlchemyRecipes.count(p, parts.get(k).match()) >= parts.get(k).count();
            NenUI.line(g, cx, cy, px, py, NenUI.withAlpha(enough ? GOOD : BAD, 0x60));
            NenUI.disc(g, px, py, 13, 0xFF15121F);
            NenUI.ring(g, px, py, 13, 1, enough ? GOOD : BAD);
            item(g, new ItemStack(parts.get(k).display()), px - 8, py - 8, 16);
        }
        showcase(g, icon(r), cx, cy, 40, BREW);
        g.drawString(this.font, name(r), x, y + tall + 8, BREW, false);
        int ty = lines(g, Component.translatable("screen.myhunterxh.alchemy_table." + r.id()), x, y + tall + 20, w, 2, DIM) + 3;
        for (AlchemyRecipe.Ingredient part : parts) {
            int have = p == null ? 0 : AlchemyRecipes.count(p, part.match());
            boolean enough = have >= part.count();
            item(g, new ItemStack(part.display()), x, ty, 11);
            NenUI.fitText(g, this.font, new ItemStack(part.display()).getHoverName(), x + 15, ty + 2, w - 60, enough ? TEXT : DIM);
            String amount = have + " / " + part.count();
            g.drawString(this.font, amount, x + w - this.font.width(amount), ty + 2, enough ? GOOD : BAD, false);
            ty += 12;
        }
    }

    @Override
    protected List<Act> acts() {
        AlchemyRecipe r = recipes().get(sel);
        return List.of(new Act(Component.translatable("screen.myhunterxh.alchemy_table.brew"), detailX(), listY() + bodyH() - 18, detailW(), 18,
                ready(r), () -> PacketDistributor.sendToServer(new CraftAlchemyPacket(r.id()))));
    }
}
