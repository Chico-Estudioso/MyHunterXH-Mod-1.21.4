package com.myhunterxh.client.screen;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.items.Lore;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.BuyItemPacket;
import com.myhunterxh.network.SellItemPacket;
import com.myhunterxh.shop.ShopCatalog;
import com.myhunterxh.shop.ShopEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Comprar y vender a un comerciante: el género en estantes y, a la derecha, el objeto en grande con lo que hace y su precio. */
public class ShopScreen extends PickScreen {

    private static final Set<String> NAMED = Set.of("tematico", "mercado_negro", "naipe", "caravana");

    private final String vendor;
    private boolean selling;

    public ShopScreen(String vendorId) {
        super(Component.translatable("screen.myhunterxh.shop." + (NAMED.contains(vendorId) ? vendorId : "comerciante")));
        this.vendor = vendorId;
    }

    private List<ShopEntry> entries() {
        return selling ? ShopCatalog.sellListFor(vendor) : ShopCatalog.forVendor(vendor);
    }

    private static int have(ShopEntry e) {
        Player p = Minecraft.getInstance().player;
        return p == null ? 0 : p.getInventory().countItem(e.stack().getItem());
    }

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }

    private int price(ShopEntry e) {
        INenCapability cap = ClientNenData.localPlayer();
        return selling || cap == null ? e.basePriceJenny() : ShopCatalog.price(vendor, e, cap, now());
    }

    private boolean open(ShopEntry e) {
        INenCapability cap = ClientNenData.localPlayer();
        return selling || cap != null && ShopCatalog.isUnlocked(vendor, e, cap);
    }

    private static int jenny() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? 0 : cap.getJenny();
    }

    private boolean can(ShopEntry e) {
        return selling ? have(e) >= e.stack().getCount() : open(e) && jenny() >= price(e);
    }

    @Override
    protected int count() { return entries().size(); }

    @Override
    protected int headH() { return HEAD + 20; }

    @Override
    protected int listW() { return 218; }

    @Override
    protected int cols() { return 6; }

    @Override
    protected int rowH() { return 37; }

    private List<Component> names() {
        return List.of(Component.translatable("shop.myhunterxh.buy"), Component.translatable("shop.myhunterxh.sell"));
    }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        tabs(g, names(), selling ? 1 : 0, x, y, 140, mouseX, mouseY);
        INenCapability cap = ClientNenData.localPlayer();
        Component money = Component.translatable("screen.myhunterxh.shop.money", String.format("%,d", jenny()));
        g.drawString(this.font, money, x + w - this.font.width(money), y + 3, GOLD, false);
        Component rep = Component.translatable("screen.myhunterxh.shop.reputation", cap == null ? 0 : cap.getReputationAssociation());
        g.drawString(this.font, rep, x + w - this.font.width(money) - 14 - this.font.width(rep), y + 3, DIM, false);
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int i = tabAt(2, left() + 8, top() + HEAD, 140, mx, my);
        if (i < 0) return false;
        click();
        selling = i == 1;
        sel = scroll = 0;
        return true;
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        ShopEntry e = entries().get(i);
        boolean open = open(e), can = can(e);
        g.fill(x, y, x + w, y + h, on ? TAB_ON : hover ? CELL_ON : CELL);
        if (on) g.renderOutline(x, y, w, h, GOLD);
        item(g, e.stack(), x + (w - 16) / 2, y + 4, 16);
        int count = selling ? have(e) : e.stack().getCount();
        if (count > 1) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.drawString(this.font, "" + count, x + w - 2 - this.font.width("" + count), y + 13, TEXT, true);
            g.pose().popPose();
        }
        if (!can) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x + 1, y + 1, x + w - 1, y + 22, 0x90101018);
            g.pose().popPose();
        }
        Component price = open ? Component.literal(String.format("%,d", price(e))) : Component.literal("★" + e.minRepAssoc());
        int tw = Math.min(w - 4, this.font.width(price));
        NenUI.fitText(g, this.font, price, x + (w - tw) / 2, y + 24, w - 4, !open ? OFF : can ? GOLD : selling ? OFF : BAD);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        ShopEntry e = entries().get(i);
        stage(g, x, y, w, 74, GOLD);
        showcase(g, e.stack(), x + w / 2, y + 37, 48, GOLD);
        int ty = lines(g, e.stack().getHoverName(), x, y + 81, w, 2, GOLD) + 2;
        // Lo que dice el propio objeto al pasarle el ratón, sin el nombre.
        List<Component> tips = tips(e.stack());
        if (isMute(tips)) ty = lines(g, about(e.stack()), x, ty, w, 5, DIM);
        for (int k = 1; k < tips.size() && ty < y + h - 62; k++) {
            if (tips.get(k).getString().isBlank()) continue;
            ty = lines(g, tips.get(k), x, ty, w, Math.max(1, (y + h - 54 - ty) / 10), DIM);
        }
        int by = y + h - 42;
        g.drawString(this.font, Component.translatable("screen.myhunterxh.shop.have", have(e)), x, by, DIM, false);
        Component note = null;
        int color = BAD;
        if (!open(e)) note = Component.translatable("screen.myhunterxh.shop.needs", e.minRepAssoc());
        else if (!selling && jenny() < price(e)) note = Component.translatable("screen.myhunterxh.shop.short", String.format("%,d", price(e) - jenny()));
        else if (!selling && price(e) < e.basePriceJenny()) {
            note = Component.translatable("screen.myhunterxh.shop.discount", e.basePriceJenny() - price(e));
            color = GOOD;
        } else if (!selling && price(e) > e.basePriceJenny()) note = Component.translatable("screen.myhunterxh.shop.dearer", price(e) - e.basePriceJenny());
        if (note != null) NenUI.fitText(g, this.font, note, x, by + 11, w, color);
    }

    /** Su nombre y su descripción, sin partir en líneas. */
    static List<Component> tips(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        return Lore.whole(() -> stack.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL));
    }

    private static boolean isMute(List<Component> tips) { return tips.stream().skip(1).allMatch(c -> c.getString().isBlank()); }

    /** Para los objetos que no cuentan nada por sí mismos: qué son. */
    static Component about(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String known = "jei.myhunterxh." + id.getPath() + ".info";
        return id.getNamespace().equals(MyHunterXH.MOD_ID) && I18n.exists(known) ? Component.translatable(known) : Component.empty();
    }

    /** Lo del mod que se compra o se vende sin que nada diga para qué sirve. La CI no lo deja pasar. */
    public static List<String> unexplained() {
        List<String> out = new ArrayList<>();
        for (String vendor : List.of("comerciante", "ambulante", "tematico", "mercado_negro", "naipe")) {
            for (ShopEntry e : Stream.concat(ShopCatalog.forVendor(vendor).stream(), ShopCatalog.sellListFor(vendor).stream()).toList()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(e.stack().getItem());
                if (id.getNamespace().equals(MyHunterXH.MOD_ID) && isMute(tips(e.stack())) && about(e.stack()).getString().isBlank()) out.add(vendor + ": " + id.getPath());
            }
        }
        return out;
    }

    /** Para las fotos: abre por ese objeto. */
    public ShopScreen at(Item item) {
        List<ShopEntry> all = entries();
        for (int i = 0; i < all.size(); i++) if (all.get(i).stack().is(item)) select(i);
        return this;
    }

    @Override
    protected List<Act> acts() {
        if (count() == 0) return List.of();
        ShopEntry e = entries().get(sel);
        int slot = sel;
        return List.of(new Act(Component.translatable("screen.myhunterxh.shop." + (selling ? "sell" : "buy"), String.format("%,d", price(e))),
                detailX(), listY() + bodyH() - 18, detailW(), 18, can(e),
                () -> PacketDistributor.sendToServer(selling ? new SellItemPacket(vendor, slot) : new BuyItemPacket(vendor, slot))));
    }
}
