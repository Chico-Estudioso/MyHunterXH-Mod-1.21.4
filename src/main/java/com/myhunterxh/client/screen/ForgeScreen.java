package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.HuntForge;
import com.myhunterxh.hunt.HuntSet;
import com.myhunterxh.items.HuntArmorItem;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.HuntActionPacket;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.PrestigeGear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** La forja de caza: se elige qué hacer y con qué letra, y se ve cómo saldrá antes de gastar nada. */
public class ForgeScreen extends PickScreen {

    private int tab;
    private Grade grade = Grade.D;
    /** La letra que ha elegido a mano; si no, sale la mejor que puede hacer. */
    private boolean chosen;

    public ForgeScreen() {
        super(Component.translatable("hunt.myhunterxh.forge"));
    }

    /** Para las fotos: abre por esa pestaña, esa pieza y esa letra. */
    public ForgeScreen at(int tab, int sel, Grade grade) {
        this.tab = tab;
        this.sel = sel;
        this.grade = grade;
        this.chosen = true;
        return this;
    }

    private static Player me() { return Minecraft.getInstance().player; }

    private static List<Component> names() {
        List<Component> out = new ArrayList<>();
        out.add(Component.translatable("huntset.myhunterxh.weapons"));
        for (HuntSet set : HuntSet.values()) out.add(Component.translatable(set.key() + ".short"));
        out.add(Component.translatable("hunt.myhunterxh.temper"));
        return out;
    }

    /** La última pestaña no hace piezas: mejora las que ya llevas. */
    private boolean tempering() { return tab > HuntSet.values().length; }

    /** Huecos del inventario con equipo de caza, puesto o guardado. */
    private static List<Integer> gear() {
        Inventory inv = me().getInventory();
        return IntStream.range(0, inv.getContainerSize()).filter(i -> HuntForge.isGear(inv.getItem(i))).boxed().toList();
    }

    /** El que está elegido, o vacío si no lleva ninguno. */
    private ItemStack tempered() {
        List<Integer> gear = gear();
        return gear.isEmpty() ? ItemStack.EMPTY : me().getInventory().getItem(gear.get(Math.min(sel, gear.size() - 1)));
    }

    private List<HuntForge.Recipe> shown() {
        String group = tab == 0 ? "huntset.myhunterxh.weapons" : HuntSet.values()[tab - 1].key();
        return HuntForge.recipes().stream().filter(r -> r.group().equals(group)).toList();
    }

    private HuntForge.Recipe picked() { return shown().get(Math.min(sel, count() - 1)); }

    /** La mejor letra que se puede hacer con lo que lleva; D si ninguna. */
    private static Grade bestFor(HuntForge.Recipe r) {
        for (int i = Grade.values().length - 1; i >= 0; i--) if (HuntForge.canMake(me(), r, Grade.of(i))) return Grade.of(i);
        return Grade.D;
    }

    private Grade grade() { return chosen ? grade : bestFor(picked()); }

    @Override protected int count() { return tempering() ? Math.max(1, gear().size()) : shown().size(); }
    @Override protected int headH() { return HEAD + 20; }
    @Override protected int rowH() { return 34; }
    @Override protected int listW() { return 172; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) { tabs(g, names(), tab, x, y, w, mouseX, mouseY); }

    @Override
    protected boolean headClick(double mx, double my) {
        int i = tabAt(names().size(), left() + 8, top() + HEAD, W - 16, mx, my);
        if (i >= 0) {
            click();
            tab = i;
            sel = scroll = 0;
            chosen = false;
            return true;
        }
        for (int k = 0; !tempering() && k < Grade.values().length; k++) {
            if (!hit(mx, my, gradeX(k), gradeY(), gradeW(), 15)) continue;
            click();
            grade = Grade.of(k);
            chosen = true;
            return true;
        }
        return false;
    }

    @Override
    protected void picked(int i, int button, boolean again) { if (!again) chosen = false; }

    private int gradeW() { return detailW() / Grade.values().length - 3; }
    private int gradeX(int k) { return detailX() + k * (gradeW() + 3); }
    private int gradeY() { return listY() + 72; }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        if (tempering()) {
            temperRow(g, i, x, y, w, h, on, hover);
            return;
        }
        HuntForge.Recipe r = shown().get(i);
        Grade best = bestFor(r);
        boolean can = HuntForge.canMake(me(), r, best);
        cell(g, x, y, w, h, on, hover, can ? 0xFF000000 | best.color : 0xFF3A3648);
        item(g, r.preview(can ? best : Grade.D), x + 7, y + 6, 20);
        NenUI.fitText(g, this.font, Component.translatable(r.result().get().getDescriptionId()), x + 33, y + 5, w - 38, on ? GOLD : can ? TEXT : DIM);
        MutableComponent need = Component.literal(r.mainCount() + " ").append(Component.translatable(r.main().key())).append(" + " + r.extraCount() + " ")
                .append(Component.translatable(r.extra().key()));
        NenUI.fitText(g, this.font, need, x + 33, y + 17, w - 38, OFF);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        if (tempering()) {
            temperDetail(g, x, y, w);
            return;
        }
        HuntForge.Recipe r = picked();
        Grade grade = grade();
        ItemStack out = r.preview(grade);
        stage(g, x, y, w, 66, grade.color);
        showcase(g, out, x + 38, y + 33, 44, grade.color);
        int ty = y + 6;
        for (Component line : stats(out)) {
            NenUI.fitText(g, this.font, line, x + 84, ty, w - 90, TEXT);
            ty += 11;
        }
        for (int k = 0; k < Grade.values().length; k++) {
            Grade one = Grade.of(k);
            boolean can = HuntForge.canMake(me(), r, one), on = one == grade;
            int gx = gradeX(k), gy = gradeY(), c = can || on ? 0xFF000000 | one.color : OFF;
            g.fill(gx, gy, gx + gradeW(), gy + 15, on ? CELL_ON : CELL);
            g.fill(gx, gy + 14, gx + gradeW(), gy + 15, on ? GOLD : can ? c : 0xFF3A3648);
            g.drawCenteredString(this.font, one.name(), gx + gradeW() / 2, gy + 4, c);
        }
        ty = gradeY() + 22;
        g.drawString(this.font, Component.translatable("hunt.myhunterxh.forge.needs", Component.literal(grade.name()).withColor(grade.color)), x, ty, DIM, false);
        need(g, Harvest.icon(r.main()), Component.translatable(r.main().key()), HuntForge.count(me(), r.main(), grade), r.mainCount(), x, ty + 12, w);
        need(g, Harvest.icon(r.extra()), Component.translatable(r.extra().key()), HuntForge.count(me(), r.extra(), grade), r.extraCount(), x, ty + 31, w);
        if (HuntForge.needsTrophy(grade)) {
            need(g, new ItemStack(HuntForge.TROPHIES.getFirst().get()), Component.translatable("hunt.myhunterxh.forge.trophy"), HuntForge.trophies(me()), 1, x, ty + 50, w);
        } else {
            lines(g, Component.translatable("hunt.myhunterxh.forge.tip"), x, ty + 53, w, 2, OFF);
        }
    }

    // ── Temple ────────────────────────────────────────────────────────────────

    /** Un mineral que todavía no reconoce no se le nombra. */
    private static boolean knows(Mineral m) {
        INenCapability cap = ClientNenData.localPlayer();
        return m != null && cap != null && m.isKnownWith(cap.innate().rebirths());
    }

    private void temperRow(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        List<Integer> gear = gear();
        if (i >= gear.size()) {
            cell(g, x, y, w, h, false, false, 0xFF3A3648);
            lines(g, Component.translatable("hunt.myhunterxh.temper.none"), x + 8, y + 6, w - 12, 2, DIM);
            return;
        }
        ItemStack stack = me().getInventory().getItem(gear.get(i));
        int temper = HuntGrade.temper(stack);
        cell(g, x, y, w, h, on, hover, 0xFF000000 | HuntGrade.of(stack).color);
        item(g, stack, x + 7, y + 6, 20);
        NenUI.fitText(g, this.font, stack.getHoverName(), x + 33, y + 5, w - 38, on ? GOLD : TEXT);
        for (Mineral m : Mineral.values()) { // un cristal por grado, cada uno del color de su mineral
            int px = x + 33 + m.ordinal() * 10;
            g.fill(px, y + 18, px + 7, y + 24, temper >= m.prestige ? 0xFF000000 | m.color : 0xFF2C2838);
        }
    }

    private void temperDetail(GuiGraphics g, int x, int y, int w) {
        ItemStack stack = tempered();
        if (stack.isEmpty()) {
            lines(g, Component.translatable("hunt.myhunterxh.temper.tip"), x, y + 4, w, 6, DIM);
            return;
        }
        int color = HuntGrade.of(stack).color;
        stage(g, x, y, w, 66, color);
        showcase(g, stack, x + 38, y + 33, 44, color);
        int ty = y + 6;
        for (Component line : stats(stack)) {
            NenUI.fitText(g, this.font, line, x + 84, ty, w - 90, TEXT);
            ty += 11;
        }
        ty = y + 73;
        Mineral next = HuntForge.nextTemper(stack);
        if (next == null) {
            g.drawString(this.font, Component.translatable("hunt.myhunterxh.temper.max"), x, ty, GOLD, false);
            return;
        }
        if (!knows(next)) {
            lines(g, Component.translatable("hunt.myhunterxh.temper.unknown", next.prestige), x, ty, w, 3, DIM);
            return;
        }
        g.drawString(this.font, Component.translatable("hunt.myhunterxh.temper.with", next.prestige), x, ty, 0xFF000000 | next.color, false);
        ty += 12;
        for (Component line : stats(HuntForge.temperTo(stack.copy(), next.prestige))) {
            NenUI.fitText(g, this.font, line, x + 6, ty, w - 8, GOOD);
            ty += 11;
        }
        int cost = NenConfig.COMMON.temperCost.get();
        need(g, new ItemStack(next.item()), Component.translatable(next.item().getDescriptionId()), PrestigeGear.minerals(me(), next), cost, x, y + 144, w);
    }

    private void need(GuiGraphics g, ItemStack icon, Component name, int have, int want, int x, int y, int w) {
        boolean ok = have >= want || me().isCreative();
        cell(g, x, y, w, 17, false, false, ok ? GOOD : BAD);
        item(g, icon, x + 6, y + 2, 13);
        String n = have + "/" + want;
        NenUI.fitText(g, this.font, name, x + 24, y + 5, w - 34 - this.font.width(n), TEXT);
        g.drawString(this.font, n, x + w - 6 - this.font.width(n), y + 5, ok ? GOOD : BAD, false);
    }

    /** Lo que da el objeto, leído de él mismo. */
    private static List<Component> stats(ItemStack stack) {
        List<Component> out = new ArrayList<>();
        ItemAttributeModifiers mods = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        for (ItemAttributeModifiers.Entry e : mods.modifiers()) {
            AttributeModifier m = e.modifier();
            double v = m.amount();
            boolean whole = m.is(Item.BASE_ATTACK_DAMAGE_ID) || m.is(Item.BASE_ATTACK_SPEED_ID);
            if (m.is(Item.BASE_ATTACK_DAMAGE_ID)) v += 1;
            if (m.is(Item.BASE_ATTACK_SPEED_ID)) v += 4;
            boolean percent = m.operation() != AttributeModifier.Operation.ADD_VALUE || e.attribute().is(Attributes.KNOCKBACK_RESISTANCE);
            out.add(Component.literal((whole ? "" : "+") + number(percent ? v * 100 : v) + (percent ? "% " : " "))
                    .append(Component.translatable(e.attribute().value().getDescriptionId())));
        }
        if (stack.getItem() instanceof HuntArmorItem armor && armor.auraBonus(stack) > 0) {
            out.add(Component.translatable("hunt.myhunterxh.gear_aura", number(armor.auraBonus(stack) * 100)));
        }
        out.add(Component.translatable("hunt.myhunterxh.forge.uses", stack.getMaxDamage()));
        return out;
    }

    private static String number(double v) {
        String s = String.format(java.util.Locale.ROOT, "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    @Override
    protected List<Act> acts() {
        if (me() == null) return List.of();
        if (tempering()) {
            List<Integer> gear = gear();
            ItemStack stack = tempered();
            return List.of(new Act(Component.translatable("hunt.myhunterxh.temper.make"), detailX(), top() + H - 27, detailW(), 19,
                    knows(HuntForge.nextTemper(stack)) && HuntForge.canTemper(me(), stack), () -> PacketDistributor.sendToServer(
                    new HuntActionPacket(HuntActionPacket.Kind.TEMPER, String.valueOf(gear.get(Math.min(sel, gear.size() - 1)))))));
        }
        HuntForge.Recipe r = picked();
        Grade grade = grade();
        return List.of(new Act(Component.translatable("hunt.myhunterxh.forge.make"), detailX(), top() + H - 27, detailW(), 19, HuntForge.canMake(me(), r, grade),
                () -> PacketDistributor.sendToServer(new HuntActionPacket(HuntActionPacket.Kind.FORGE, r.id() + ":" + grade.name()))));
    }
}
