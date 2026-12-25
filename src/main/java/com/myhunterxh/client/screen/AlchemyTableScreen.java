package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.CraftAlchemyPacket;
import com.myhunterxh.quimera.AlchemyRecipe;
import com.myhunterxh.quimera.AlchemyRecipe.Group;
import com.myhunterxh.quimera.AlchemyRecipes;
import com.myhunterxh.quimera.Prep;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Mesa de Ciencia Quimera: la receta en grande, con sus ingredientes alrededor y cuántos te faltan de cada uno. */
public class AlchemyTableScreen extends PickScreen {

    private static final int BREW = 0xFFB07CFF;

    private Group tab = Group.ESENCIAS;

    public AlchemyTableScreen() {
        super(Component.translatable("screen.myhunterxh.alchemy_table"));
    }

    /** Para las fotos: abre por esa receta. */
    public AlchemyTableScreen at(String id) {
        tab = AlchemyRecipes.byId(id).group();
        select(recipes().indexOf(AlchemyRecipes.byId(id)));
        return this;
    }

    private List<AlchemyRecipe> recipes() { return AlchemyRecipes.all().stream().filter(r -> r.group() == tab).toList(); }

    private static boolean known(AlchemyRecipe r) {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null && AlchemyRecipes.isKnown(cap, r);
    }

    private static boolean ready(AlchemyRecipe r) {
        Player p = net.minecraft.client.Minecraft.getInstance().player;
        return p != null && known(r) && AlchemyRecipes.hasIngredients(p, r);
    }

    /** Para qué sirve. Lo que sale de las vendas y los preparados ya lo dice su propio objeto. */
    private static Component text(AlchemyRecipe r) {
        Prep prep = Arrays.stream(Prep.values()).filter(p -> p.id.equals(r.id())).findFirst().orElse(null);
        return prep == null ? Component.translatable("screen.myhunterxh.alchemy_table." + r.id()) : prep.text();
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
    protected int headH() { return HEAD + 24; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        List<Component> names = new ArrayList<>();
        for (Group each : Group.values()) names.add(Component.translatable("screen.myhunterxh.alchemy_table.tab." + each.name().toLowerCase(Locale.ROOT)));
        tabs(g, names, tab.ordinal(), x, y, w, mouseX, mouseY);
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int on = tabAt(Group.values().length, left() + 8, top() + HEAD, W - 16, mx, my);
        if (on < 0) return false;
        click();
        tab = Group.values()[on];
        sel = scroll = 0;
        return true;
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        AlchemyRecipe r = recipes().get(i);
        boolean ready = ready(r);
        cell(g, x, y, w, h, on, hover, !known(r) ? OFF : ready ? GOOD : BREW);
        if (known(r)) item(g, r.outputStack(), x + 7, y + (h - 16) / 2, 16);
        else g.drawString(this.font, "?", x + 13, y + h / 2 - 4, OFF, false);
        NenUI.fitText(g, this.font, name(r), x + 28, y + h / 2 - 4, w - 44, !known(r) ? OFF : ready ? GOOD : TEXT);
        if (ready) g.drawString(this.font, "✔", x + w - 12, y + h / 2 - 4, GOOD, false);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        AlchemyRecipe r = recipes().get(i);
        int tall = 88, cx = x + w / 2, cy = y + 43;
        stage(g, x, y, w, tall, BREW);
        if (!known(r)) {
            g.drawCenteredString(this.font, "???", cx, cy - 4, DIM);
            lines(g, Component.translatable("screen.myhunterxh.alchemy_table." + (AlchemyRecipes.trickOf(r) != null ? "trick" : "workshop")), x, y + tall + 8, w, 3, DIM);
            return;
        }
        Player p = this.minecraft.player;
        List<AlchemyRecipe.Ingredient> parts = r.ingredients();
        // Los ingredientes dan vueltas a lo que sale de ellos.
        double turn = Util.getMillis() % 12000 / 12000.0 * Math.PI * 2;
        for (int k = 0; k < parts.size(); k++) {
            double a = turn + Math.PI * 2 * k / parts.size();
            int px = cx + (int) Math.round(Math.cos(a) * 62), py = cy + (int) Math.round(Math.sin(a) * 25);
            boolean enough = p != null && AlchemyRecipes.count(p, parts.get(k).match()) >= parts.get(k).count();
            NenUI.line(g, cx, cy, px, py, NenUI.withAlpha(enough ? GOOD : BAD, 0x60));
            NenUI.disc(g, px, py, 13, 0xFF15121F);
            NenUI.ring(g, px, py, 13, 1, enough ? GOOD : BAD);
            item(g, new ItemStack(parts.get(k).display()), px - 8, py - 8, 16);
        }
        showcase(g, r.outputStack(), cx, cy, 40, BREW);
        g.drawString(this.font, name(r), x, y + tall + 8, BREW, false);
        int ty = lines(g, text(r), x, y + tall + 20, w, parts.size() > 2 ? 2 : 3, DIM) + 3;
        for (AlchemyRecipe.Ingredient part : parts) {
            int have = p == null ? 0 : AlchemyRecipes.count(p, part.match());
            boolean enough = have >= part.count();
            item(g, new ItemStack(part.display()), x, ty, 11);
            NenUI.fitText(g, this.font, part.label(), x + 15, ty + 2, w - 60, enough ? TEXT : DIM);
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
