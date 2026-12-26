package com.myhunterxh.client.screen;

import com.myhunterxh.client.render.FlagCloth;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.Flag;
import com.myhunterxh.network.ClanActionPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** El estandarte del clan: el de siempre o uno de los que lleves encima. Elegirlo no lo gasta. */
public class ClanFlagScreen extends PickScreen {

    private static final int PURPLE = 0xB07CFF, CLOTH = 74;

    /** @param slot el hueco del inventario, {@link #USUAL} o {@link #NOW} */
    private record Choice(int slot, CompoundTag saved, Flag flag, Component name) {}

    /** El de siempre, y el que ya ondea si no está entre los que llevas. */
    public static final int USUAL = -1, NOW = -2;

    private final ClanScreen parent;
    private Clan clan;
    /** Quien pregunta, si el clan todavía no existe: se le dice el hueco y se vuelve. */
    private final IntConsumer founding;
    private final NenScreen back;
    private int chosen;
    private List<Choice> all = List.of();

    public ClanFlagScreen(ClanScreen parent, Clan clan) {
        super(Clan.tr("flag.title"));
        this.parent = parent;
        this.back = parent;
        this.clan = clan;
        this.founding = null;
    }

    /** Mientras se funda. */
    ClanFlagScreen(NenScreen back, int chosen, IntConsumer then) {
        super(Clan.tr("flag.title"));
        this.parent = null;
        this.back = back;
        this.founding = then;
        this.chosen = chosen;
    }

    /** Es la de un clan que ya existe. */
    public boolean follows() { return parent != null; }

    public void update(Clan now, Component said) {
        clan = now;
        parent.update(now, said);
        all = choices();
    }

    @Override
    protected void init() {
        super.init();
        all = choices();
        for (int i = 0; i < all.size(); i++) if (flies(all.get(i))) select(i);
    }

    @Override
    public void tick() { all = choices(); }

    private List<Choice> choices() {
        List<Choice> out = new ArrayList<>();
        if (this.minecraft == null || this.minecraft.player == null) return out;
        HolderLookup.Provider registries = this.minecraft.player.registryAccess();
        out.add(new Choice(USUAL, Flag.NONE, Flag.open(Flag.NONE, registries), Clan.tr("flag.usual")));
        Inventory bag = this.minecraft.player.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (!(stack.getItem() instanceof BannerItem)) continue;
            CompoundTag saved = Flag.of(stack, registries);
            if (out.stream().noneMatch(c -> c.saved.equals(saved))) out.add(new Choice(i, saved, Flag.open(saved, registries), stack.getHoverName()));
        }
        if (clan != null && out.stream().noneMatch(this::flies)) out.add(0, new Choice(NOW, clan.flag(), Flag.open(clan.flag(), registries), Clan.tr("flag.now")));
        return out;
    }

    private boolean flies(Choice c) { return founding != null ? c.slot == chosen : c.saved.equals(clan.flag()); }

    @Override
    protected int count() { return all.size(); }
    @Override
    protected int rowH() { return 27; }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        Choice c = all.get(i);
        cell(g, x, y, w, h, on, hover, flies(c) ? GOOD : PURPLE);
        g.renderItem(c.flag.stack(), x + 6, y + 4);
        NenUI.fitText(g, this.font, c.name, x + 28, y + (flies(c) ? 3 : 8), w - 34, on ? GOLD : TEXT);
        if (flies(c)) g.drawString(this.font, Clan.tr("flag.flies"), x + 28, y + 13, GOOD, false);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        Choice c = all.get(i);
        stage(g, x, y, CLOTH + 24, h - 24, PURPLE);
        FlagCloth.inScreen(g, c.flag, x + (CLOTH + 24) / 2.0F, y + (h - 24 - CLOTH * 2) / 2.0F, CLOTH * 2);
        int tx = x + CLOTH + 32, tw = w - CLOTH - 32, ty = y + 2;
        NenUI.fitText(g, this.font, c.name, tx, ty, tw, GOLD);
        ty += 14;
        var layers = c.flag.patterns().layers();
        for (int k = 0; k < Math.min(6, layers.size()); k++, ty += 11) {
            var layer = layers.get(k);
            g.fill(tx, ty + 1, tx + 6, ty + 7, 0xFF000000 | layer.color().getTextureDiffuseColor());
            NenUI.fitText(g, this.font, Component.translatable(layer.pattern().value().translationKey() + "." + layer.color().getName()), tx + 10, ty, tw - 10, DIM);
        }
        if (layers.isEmpty()) g.drawString(this.font, Clan.tr("flag.plain"), tx, ty, DIM, false);
        lines(g, Clan.tr(all.size() > 1 ? "flag.what" : "flag.how").withStyle(ChatFormatting.GRAY), tx, y + 94, tw, 8, TEXT);
    }

    @Override
    protected List<Act> acts() {
        if (all.isEmpty()) return List.of();
        Choice c = all.get(Math.min(sel, all.size() - 1));
        boolean flies = flies(c);
        return List.of(new Act(Clan.tr(flies ? "flag.already" : "flag.pick"), detailX(), listY() + bodyH() - 18, detailW(), 18, !flies, () -> {
            if (founding != null) {
                chosen = c.slot;
                founding.accept(c.slot);
                back();
            } else {
                PacketDistributor.sendToServer(new ClanActionPacket("flag|" + c.slot));
            }
        }));
    }

    @Override
    protected String backLabel() { return Component.translatable("screen.myhunterxh.back").getString(); }

    @Override
    protected void back() { this.minecraft.setScreen(back); }

    @Override
    public void onClose() { back(); }
}
