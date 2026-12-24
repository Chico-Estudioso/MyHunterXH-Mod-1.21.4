package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.HatsuIcons;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.HatsuTree;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.HatsuUpgrades;
import com.myhunterxh.hatsu.umbrella.MentorMissions;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.BuyUpgradePacket;
import com.myhunterxh.network.LearnUmbrellaNodePacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Árbol de Hatsu. Primero los maestros de tu tipo, cada uno con su paraguas; al abrir uno se ven sus tres técnicas unidas entre
 * sí y, debajo, la cadena de mejoras. Lo que pinches se explica a la derecha, con lo que te falta marcado.
 */
public class UmbrellaTreeScreen extends NenScreen {

    private static final int W = 440;
    private static final int H = 245;
    private static final int SHEET_W = 152;
    private static final int UPGRADE = 0xFFB07CFF;

    private final List<NenType> types = new ArrayList<>();
    private final Map<String, GuiActor> actors = new HashMap<>();
    private int tab;
    private HatsuUmbrellas.Umbrella open;
    private String chosen = "";

    public UmbrellaTreeScreen() {
        super(Component.translatable("screen.myhunterxh.hatsu_tree"));
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.myhunterxh.tree." + key, args);
    }

    /** Abre directamente el paraguas de un mentor. */
    public UmbrellaTreeScreen open(String mentorId) {
        open = HatsuUmbrellas.forMentor(mentorId);
        chosen = open == null ? "" : open.rootTechniqueId();
        return this;
    }

    @Override
    protected void init() {
        types.clear();
        INenCapability cap = ClientNenData.localPlayer();
        types.addAll(HatsuTree.accessibleTypes(cap == null ? NenType.UNKNOWN : cap.getNenType()));
        tab = Math.min(tab, Math.max(0, types.size() - 1));
    }

    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private static int color(NenType type) { return 0xFF000000 | type.getColor(); }
    private static String back() { return Component.translatable("screen.myhunterxh.back").getString(); }

    private void mentor(GuiGraphics g, String id, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
        actors.computeIfAbsent(id, k -> new GuiActor()).render(g, id, x1, y1, x2, y2, mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        INenCapability cap = ClientNenData.localPlayer();
        int l = left(), t = top();
        frame(g, l, t, W, H, open == null ? this.title : Component.translatable(open.nameKey()), back(), mouseX, mouseY);
        if (cap != null) {
            if (open == null) teachers(g, cap, mouseX, mouseY);
            else umbrella(g, cap, mouseX, mouseY);
        }
        super.render(g, mouseX, mouseY, partial);
    }

    // ── Los maestros ──────────────────────────────────────────────────────────

    private static boolean creatorOpen(INenCapability cap) { return cap != null && cap.getCustomHatsuSlots() > 0; }

    private static String creator(INenCapability cap) { return tr(creatorOpen(cap) ? "creator" : "creator_closed").getString(); }

    private int creatorX(INenCapability cap) { return left() + W - 6 - backChipWidth(creator(cap)); }

    private List<HatsuUmbrellas.Umbrella> shown() {
        return types.isEmpty() ? List.of() : HatsuUmbrellas.forType(types.get(tab));
    }

    private int cardW(int count) { return Math.min(170, (W - 16 - (count - 1) * 5) / count); }

    private int cardX(int i, int count) {
        int w = cardW(count), all = w * count + 5 * (count - 1);
        return left() + (W - all) / 2 + i * (w + 5);
    }

    private void teachers(GuiGraphics g, INenCapability cap, int mouseX, int mouseY) {
        int l = left(), t = top();
        drawBackChip(g, creatorX(cap), t + 3, mouseX, mouseY, creator(cap));
        if (types.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("screen.myhunterxh.hatsu_tree.no_type"), l + W / 2, t + H / 2, DIM);
            return;
        }
        tabs(g, types.stream().map(n -> (Component) Component.translatable("nen.myhunterxh.type." + n.getSerialName())).toList(),
                tab, l + 8, t + HEAD, W - 16, mouseX, mouseY);
        int each = (W - 16) / types.size();
        for (int i = 0; i < types.size(); i++) g.fill(l + 8 + i * each, t + HEAD + 13, l + 6 + (i + 1) * each, t + HEAD + 14, color(types.get(i)));

        List<HatsuUmbrellas.Umbrella> all = shown();
        for (int i = 0; i < all.size(); i++) {
            int w = cardW(all.size()), x = cardX(i, all.size()), y = t + HEAD + 20, h = H - HEAD - 28;
            teacher(g, cap, all.get(i), x, y, w, h, hit(mouseX, mouseY, x, y, w, h), mouseX, mouseY);
        }
        if (!creatorOpen(cap) && inBackChip(mouseX, mouseY, creatorX(cap), t + 3, creator(cap))) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.renderTooltip(this.font, this.font.split(Component.translatable("hatsu.myhunterxh.custom.creator_closed"), 190), mouseX, mouseY);
            g.pose().popPose();
        }
    }

    private void teacher(GuiGraphics g, INenCapability cap, HatsuUmbrellas.Umbrella u, int x, int y, int w, int h,
                         boolean hover, int mouseX, int mouseY) {
        boolean mine = cap.hasUnlockedUmbrella(u.id());
        int color = mine ? color(u.type()) : OFF, tall = 112;
        g.fill(x, y, x + w, y + h, hover ? CELL_ON : CELL);
        stage(g, x, y, w, tall, color);
        mentor(g, u.mentorId(), x + 4, y + 15, x + w - 4, y + tall - 4, mouseX, mouseY);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (!mine) g.fill(x, y, x + w, y + tall - 1, 0xA00B0B12);
        Component rank = Component.translatable(u.rank().getTranslationKey());
        g.drawString(this.font, rank, x + 5, y + 5, mine ? color : DIM, true);
        g.pose().popPose();
        if (hover && mine) g.renderOutline(x, y, w, h, GOLD);

        NenUI.fitText(g, this.font, Component.translatable(u.nameKey()), x + 6, y + tall + 6, w - 12, mine ? color : TEXT);
        NenUI.fitText(g, this.font, ContractScreen.foe(u.mentorId()), x + 6, y + tall + 18, w - 12, DIM);
        if (mine) {
            int known = (int) u.nodes().stream().filter(n -> cap.hasLearnedHatsu(n.techniqueId())).count();
            int bought = (int) HatsuUpgrades.forUmbrella(u.id()).stream().filter(up -> cap.hasLearnedUpgrade(up.id())).count();
            int upgrades = HatsuUpgrades.forUmbrella(u.id()).size();
            NenUI.fitText(g, this.font, tr("techniques", known, u.nodes().size()), x + 6, y + tall + 34, w - 12, TEXT);
            bar(g, x + 6, y + tall + 45, w - 12, 4, known / (float) u.nodes().size(), color);
            NenUI.fitText(g, this.font, tr("upgrades", bought, upgrades), x + 6, y + tall + 54, w - 12, TEXT);
            bar(g, x + 6, y + tall + 65, w - 12, 4, bought / (float) upgrades, UPGRADE);
        } else {
            MentorMissions.Spec trust = MentorMissions.spec(u.mentorId());
            lines(g, trust == null ? tr("locked") : Component.literal(trust.desc()), x + 6, y + tall + 32, w - 12, 4, BAD);
        }
    }

    // ── Un paraguas ───────────────────────────────────────────────────────────

    /** Un nodo ya colocado: una técnica o una mejora. */
    private record Spot(String id, HatsuUmbrellas.Node node, HatsuUpgrades.Upgrade upgrade, int x, int y, int r) {}

    private int areaW() { return W - 24 - SHEET_W; }

    /**
     * La raíz en el centro con sus dos ramas a los lados y su mejora propia encima; debajo, la cadena de mejoras en dos filas,
     * la segunda de vuelta. Acaba en la más grande.
     */
    private List<Spot> spots() {
        List<Spot> out = new ArrayList<>();
        int l = left() + 8, t = top() + HEAD, w = areaW(), step = w / 5;
        int[] at = {w / 2, w / 6, w * 5 / 6};
        for (int i = 0; i < Math.min(3, open.nodes().size()); i++) {
            HatsuUmbrellas.Node n = open.nodes().get(i);
            out.add(new Spot(n.techniqueId(), n, null, l + at[i], t + 40, i == 0 ? 20 : 17));
        }
        int link = 0;
        for (HatsuUpgrades.Upgrade up : HatsuUpgrades.forUmbrella(open.id())) {
            if (!up.targetTech().isEmpty()) {
                out.add(new Spot(up.id(), null, up, l + at[0] + 34, t + 16, 9));
                continue;
            }
            int row = link / 5, col = row % 2 == 0 ? link % 5 : 4 - link % 5;
            out.add(new Spot(up.id(), null, up, l + step / 2 + col * step, t + 112 + row * 52, link == 8 ? 15 : 12));
            link++;
        }
        return out;
    }

    private static String parent(Spot s) { return s.node() != null ? s.node().parentTechniqueId() : s.upgrade().parentId(); }

    private static boolean owned(INenCapability cap, Spot s) {
        return s.node() != null ? cap.hasLearnedHatsu(s.id()) : cap.hasLearnedUpgrade(s.id());
    }

    private boolean ready(INenCapability cap, Spot s) {
        if (owned(cap, s)) return false;
        if (s.node() == null) return HatsuUpgrades.canBuy(cap, s.upgrade());
        HatsuUmbrellas.Requirement need = HatsuUmbrellas.requirementFor(s.node());
        return HatsuUmbrellas.meetsGates(cap, open, s.node()) && carried(ModItems.NEN_GEM.get()) >= need.nenGems()
                && carried(ModItems.STAR_FRAGMENT.get()) >= need.starFragments();
    }

    private int carried(Item item) { return this.minecraft.player == null ? 0 : this.minecraft.player.getInventory().countItem(item); }

    private static ItemStack icon(HatsuUpgrades.Upgrade up) {
        if (up.id().endsWith(":capstone")) return new ItemStack(Items.NETHER_STAR);
        return new ItemStack(switch (up.kind()) {
            case DAMAGE -> Items.IRON_SWORD;
            case AURA -> ModItems.AURA_GEM.get();
            case COOLDOWN -> Items.CLOCK;
            case MAX_AURA -> ModItems.AURA_CORE.get();
            case REGEN -> ModItems.NEN_ESSENCE.get();
        });
    }

    private static Component name(Spot s) {
        if (s.upgrade() != null) return Component.literal(s.upgrade().label());
        HatsuTechnique tech = HatsuRegistry.get(s.id());
        return tech == null ? Component.literal(s.id()) : Component.translatable(tech.nameKey());
    }

    private void umbrella(GuiGraphics g, INenCapability cap, int mouseX, int mouseY) {
        int l = left(), t = top(), color = color(open.type());
        Component points = tr("points", HatsuUpgrades.pointsAvailable(cap));
        g.drawString(this.font, points, l + W - 8 - this.font.width(points), t + 6, UPGRADE, false);
        stage(g, l + 8, t + HEAD, areaW(), H - HEAD - 8, color);
        mentor(g, open.mentorId(), l + 6, t + HEAD + 142, l + 58, t + H - 22, mouseX, mouseY);

        List<Spot> spots = spots();
        Map<String, Spot> byId = new HashMap<>();
        for (Spot s : spots) byId.put(s.id(), s);
        for (Spot s : spots) {
            Spot from = byId.get(parent(s));
            if (from != null) link(g, from, s, owned(cap, s) ? s.node() != null ? color : UPGRADE : 0xFF3C3A50);
        }
        boolean blink = Util.getMillis() / 500 % 2 == 0;
        for (Spot s : spots) {
            boolean owned = owned(cap, s), ready = ready(cap, s), on = s.id().equals(chosen);
            boolean hover = over(s, mouseX, mouseY);
            int edge = owned ? s.node() != null ? color : UPGRADE : ready ? blink ? GOLD : EDGE : 0xFF4A4858;
            if (owned) NenUI.glow(g, s.x(), s.y(), s.r(), edge, 60, 5);
            NenUI.disc(g, s.x(), s.y(), s.r(), on || hover ? 0xFF302A44 : 0xFF14121C);
            NenUI.ring(g, s.x(), s.y(), s.r(), on ? 3 : 2, on ? 0xFFFFFFFF : edge);
            int size = s.r() * 6 / 5;
            if (s.node() != null) HatsuIcons.draw(g, HatsuRegistry.get(s.id()), s.x() - size / 2, s.y() - size / 2, size);
            else item(g, icon(s.upgrade()), s.x() - size / 2, s.y() - size / 2, size);
            if (!owned && !ready) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                NenUI.disc(g, s.x(), s.y(), s.r() - 2, 0x90101018);
                g.pose().popPose();
            }
            if (s.r() == 9) continue; // la mejora propia de la raíz es pequeña: su nombre va en la ficha
            Component name = s.node() != null ? name(s) : Component.literal(gain(s.upgrade()));
            int room = s.node() != null ? areaW() / 3 - 6 : areaW() / 5 - 4, w = Math.min(room, this.font.width(name));
            NenUI.fitText(g, this.font, name, s.x() - w / 2, s.y() + s.r() + 4, room, owned ? TEXT : ready ? GOLD : DIM);
        }
        g.drawCenteredString(this.font, bonus(cap), l + 8 + areaW() / 2, t + H - 20, DIM);

        for (Spot s : spots) if (s.id().equals(chosen)) sheet(g, cap, s);
        drawActs(g, mouseX, mouseY);
        for (Spot s : spots) {
            if (s.upgrade() == null || !over(s, mouseX, mouseY)) continue;
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.renderTooltip(this.font, name(s), mouseX, mouseY);
            g.pose().popPose();
        }
    }

    private static boolean over(Spot s, double mx, double my) {
        double dx = mx - s.x(), dy = my - s.y();
        return dx * dx + dy * dy <= (s.r() + 2) * (s.r() + 2);
    }

    /** Línea de dos píxeles entre los bordes de dos nodos. */
    private static void link(GuiGraphics g, Spot a, Spot b, int color) {
        if (a.x() == b.x()) { // de una fila a la siguiente: por debajo del texto del primero
            g.fill(a.x() - 1, a.y() + a.r() + 14, a.x() + 1, b.y() - b.r(), color);
            return;
        }
        double dx = b.x() - a.x(), dy = b.y() - a.y(), d = Math.max(1, Math.sqrt(dx * dx + dy * dy));
        int x0 = a.x() + (int) (dx / d * a.r()), y0 = a.y() + (int) (dy / d * a.r());
        int x1 = b.x() - (int) (dx / d * b.r()), y1 = b.y() - (int) (dy / d * b.r());
        NenUI.line(g, x0, y0, x1, y1, color);
        NenUI.line(g, x0, y0 + 1, x1, y1 + 1, color);
    }

    private static String percent(float f) { return Math.round(f * 100) + " %"; }

    private static String amount(HatsuUpgrades.Upgrade up) {
        return up.kind() == HatsuUpgrades.Kind.MAX_AURA ? "" + Math.round(up.magnitude()) : percent(up.magnitude());
    }

    /** Lo que da una mejora, en corto: es lo que se lee debajo de su icono. */
    private static String gain(HatsuUpgrades.Upgrade up) {
        boolean less = up.kind() == HatsuUpgrades.Kind.AURA || up.kind() == HatsuUpgrades.Kind.COOLDOWN;
        return (less ? "-" : "+") + amount(up);
    }

    /** Lo que suman ya las mejoras compradas de este paraguas. */
    private Component bonus(INenCapability cap) {
        float damage = 0, aura = 0, wait = 0;
        for (HatsuUpgrades.Upgrade up : HatsuUpgrades.forUmbrella(open.id())) {
            if (!cap.hasLearnedUpgrade(up.id()) || !up.targetTech().isEmpty()) continue;
            switch (up.kind()) {
                case DAMAGE -> damage += up.magnitude();
                case AURA -> aura += up.magnitude();
                case COOLDOWN -> wait += up.magnitude();
                default -> { }
            }
        }
        return tr("bonus", percent(damage), percent(aura), percent(wait));
    }

    // ── La ficha ──────────────────────────────────────────────────────────────

    private int sheetX() { return left() + W - 8 - SHEET_W; }

    private void sheet(GuiGraphics g, INenCapability cap, Spot s) {
        int x = sheetX(), y = top() + HEAD, w = SHEET_W, color = s.node() != null ? color(open.type()) : UPGRADE;
        stage(g, x, y, w, 46, color);
        if (s.node() != null) HatsuIcons.draw(g, HatsuRegistry.get(s.id()), x + 7, y + 7, 32);
        else item(g, icon(s.upgrade()), x + 7, y + 7, 32);
        lines(g, name(s), x + 46, y + 9, w - 50, 3, color);
        y += 53;
        if (s.upgrade() != null) {
            HatsuUpgrades.Upgrade up = s.upgrade();
            String amount = amount(up);
            y = lines(g, tr("effect." + up.kind().name().toLowerCase(java.util.Locale.ROOT), amount), x, y, w, 3, TEXT);
            y = lines(g, tr(!up.targetTech().isEmpty() ? "only_root" : switch (up.kind()) {
                case MAX_AURA, REGEN -> "always";
                default -> "whole";
            }), x, y + 2, w, 3, DIM) + 6;
            if (!owned(cap, s)) {
                if (!HatsuUpgrades.parentMet(cap, up)) y = need(g, tr("need.previous"), "", false, x, y, w);
                need(g, tr("need.points"), HatsuUpgrades.pointsAvailable(cap) + "/" + up.cost(), HatsuUpgrades.pointsAvailable(cap) >= up.cost(), x, y, w);
            }
        } else {
            HatsuTechnique tech = HatsuRegistry.get(s.id());
            if (tech == null) return;
            y = lines(g, Component.translatable(tech.descKey()), x, y, w, 6, TEXT) + 6;
            if (!owned(cap, s)) {
                HatsuUmbrellas.Requirement r = HatsuUmbrellas.requirementFor(s.node());
                if (cap.getHunterRank().ordinal() < r.minRank().ordinal()) {
                    y = need(g, tr("need.rank", r.minRank().getDisplayName()), "", false, x, y, w);
                }
                if (r.parentUses() > 0) {
                    HatsuTechnique before = HatsuRegistry.get(s.node().parentTechniqueId());
                    int uses = cap.getAbilityUsage(s.node().parentTechniqueId());
                    y = need(g, tr("need.uses", before == null ? "" : Component.translatable(before.nameKey())),
                            Math.min(uses, r.parentUses()) + "/" + r.parentUses(), uses >= r.parentUses(), x, y, w);
                }
                int trust = cap.getMentorLoyalty(open.mentorId());
                if (r.loyalty() > 0) y = need(g, tr("need.loyalty"), Math.min(trust, r.loyalty()) + "/" + r.loyalty(), trust >= r.loyalty(), x, y, w);
                if (r.nenGems() > 0) y = need(g, ModItems.NEN_GEM.get(), r.nenGems(), x, y, w);
                if (r.starFragments() > 0) need(g, ModItems.STAR_FRAGMENT.get(), r.starFragments(), x, y, w);
            }
        }
    }

    private int need(GuiGraphics g, Item item, int count, int x, int y, int w) {
        int have = carried(item);
        return need(g, new ItemStack(item).getHoverName(), Math.min(have, count) + "/" + count, have >= count, x, y, w);
    }

    private int need(GuiGraphics g, Component what, String amount, boolean met, int x, int y, int w) {
        int right = this.font.width(amount);
        g.drawString(this.font, met ? "✔" : "✘", x, y, met ? GOOD : BAD, false);
        NenUI.fitText(g, this.font, what, x + 11, y, w - 15 - right, met ? DIM : TEXT);
        g.drawString(this.font, amount, x + w - right, y, met ? GOOD : BAD, false);
        return y + 11;
    }

    @Override
    protected List<Act> acts() {
        INenCapability cap = ClientNenData.localPlayer();
        if (open == null || cap == null) return List.of();
        for (Spot s : spots()) {
            if (!s.id().equals(chosen)) continue;
            boolean owned = owned(cap, s), tech = s.node() != null;
            Component label = tr(owned ? tech ? "learned" : "bought" : tech ? "learn" : "buy");
            return List.of(new Act(label, sheetX(), top() + H - 26, SHEET_W, 18, ready(cap, s), () ->
                    PacketDistributor.sendToServer(tech ? new LearnUmbrellaNodePacket(open.id(), s.id()) : new BuyUpgradePacket(s.id()))));
        }
        return List.of();
    }

    // ── Ratón y teclado ───────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = left(), t = top();
        INenCapability cap = ClientNenData.localPlayer();
        if (inBackChip(mx, my, l + 6, t + 3, back())) {
            click();
            onClose();
            return true;
        }
        if (open != null) {
            if (press(mx, my)) return true;
            for (Spot s : spots()) {
                if (!over(s, mx, my)) continue;
                click();
                chosen = s.id();
                return true;
            }
            return super.mouseClicked(mx, my, button);
        }
        if (creatorOpen(cap) && inBackChip(mx, my, creatorX(cap), t + 3, creator(cap))) {
            click();
            this.minecraft.setScreen(new HatsuCreatorScreen());
            return true;
        }
        int next = types.isEmpty() ? -1 : tabAt(types.size(), l + 8, t + HEAD, W - 16, mx, my);
        if (next >= 0) {
            click();
            tab = next;
            return true;
        }
        List<HatsuUmbrellas.Umbrella> all = shown();
        for (int i = 0; i < all.size(); i++) {
            if (!hit(mx, my, cardX(i, all.size()), t + HEAD + 20, cardW(all.size()), H - HEAD - 28)) continue;
            if (cap != null && cap.hasUnlockedUmbrella(all.get(i).id())) {
                click();
                open(all.get(i).mentorId());
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    /** Del paraguas se vuelve a los maestros, y de ahí al reparto de Hatsus. */
    @Override
    public void onClose() {
        if (open != null) open = null;
        else this.minecraft.setScreen(new HatsuLoadoutScreen());
    }
}
