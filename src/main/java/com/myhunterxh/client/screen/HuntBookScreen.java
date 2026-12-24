package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.Harvest;
import com.myhunterxh.hunt.HuntState;
import com.myhunterxh.hunt.Instinct;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Prey;
import com.myhunterxh.hunt.PreyBook;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.HuntActionPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** El cuaderno de caza: qué se ha sacado de cada especie, qué falta para completar su estudio y los instintos aprendidos. */
public class HuntBookScreen extends PickScreen {

    private static final List<Component> TABS = List.of(Component.translatable("hunt.myhunterxh.book.beasts"),
            Component.translatable("hunt.myhunterxh.book.people"), Component.translatable("hunt.myhunterxh.book.alphas"));

    private final GuiActor actor = new GuiActor();
    private final HuntState fallback = new HuntState();
    private int tab = 2;

    public HuntBookScreen() {
        super(Component.translatable("hunt.myhunterxh.book"));
    }

    /** Para las fotos: abre por esa pestaña y esa especie. */
    public HuntBookScreen at(int tab, int sel) {
        this.tab = tab;
        this.sel = sel;
        return this;
    }

    private HuntState hunt() {
        INenCapability cap = ClientNenData.localPlayer();
        return cap == null ? fallback : cap.hunt();
    }

    private int slots() {
        INenCapability cap = ClientNenData.localPlayer();
        return HuntState.slots(cap == null ? 0 : cap.innate().rebirths());
    }

    private List<Prey> shown() {
        return PreyBook.all().stream().filter(p -> switch (p.kind()) {
            case MINOR -> tab == 0;
            case PERSON -> tab == 1;
            case ALPHA, COLOSSUS -> tab == 2;
        }).toList();
    }

    @Override protected int count() { return shown().size(); }
    @Override protected int headH() { return HEAD + 34; }
    @Override protected int listW() { return 176; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        tabs(g, TABS, tab, x, y, w, mouseX, mouseY);
        HuntState h = hunt();
        int each = NenConfig.COMMON.huntStudiesPerReward.get(), small = h.studied(false);
        Component done = Component.translatable("hunt.myhunterxh.book.studies", h.studied(true) + small, PreyBook.all().size(), h.rewards(each));
        g.drawString(this.font, done, x, y + 19, TEXT, false);
        Component next = Component.translatable("hunt.myhunterxh.book.next", each - small % each);
        g.drawString(this.font, next, x + w - this.font.width(next), y + 19, DIM, false);
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int i = tabAt(TABS.size(), left() + 8, top() + HEAD, W - 16, mx, my);
        if (i < 0) return false;
        click();
        tab = i;
        sel = scroll = 0;
        return true;
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        Prey prey = shown().get(i);
        HuntState state = hunt();
        boolean studied = state.isStudied(prey);
        cell(g, x, y, w, h, on, hover, studied ? GOLD : state.knows(prey.id()) ? 0xFF96C8FF : 0xFF3A3648);
        int dots = prey.parts().size() * 8;
        NenUI.fitText(g, this.font, prey.name(), x + 7, y + 5, w - 16 - dots, on ? GOLD : state.knows(prey.id()) ? TEXT : DIM);
        for (int k = 0; k < prey.parts().size(); k++) {
            Grade best = state.best(prey.id(), prey.parts().get(k));
            int px = x + w - dots + k * 8, py = y + h / 2 - 3;
            g.fill(px, py, px + 6, py + 6, best == null ? 0xFF2C2838 : 0xFF000000 | best.color);
            if (state.isDone(prey, prey.parts().get(k))) g.renderOutline(px - 1, py - 1, 8, 8, GOLD);
        }
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        Prey prey = shown().get(i);
        HuntState state = hunt();
        int color = prey.alpha() != null ? prey.alpha().color : 0x78A0F0;
        int tall = prey.instinct() == null ? 72 : 60; // debajo tiene que caber el instinto
        stage(g, x, y, w, tall, color);
        actor.render(g, BuiltInRegistries.ENTITY_TYPE.getKey(prey.type()).toString(), x + 60, y + 2, x + w - 60, y + tall - 2, mouseX, mouseY);
        g.drawString(this.font, Component.translatable("hunt.myhunterxh.kind." + prey.kind().name().toLowerCase(java.util.Locale.ROOT)), x + 5, y + 5,
                0xFF000000 | NenUI.lerp(0xFFFFFFFF, 0xFF000000 | color, 0.5F), false);
        Component goal = Component.translatable("hunt.myhunterxh.book.goal", Component.literal(prey.goal().name()).withColor(prey.goal().color));
        g.drawString(this.font, goal, x + w - 5 - this.font.width(goal), y + 5, DIM, false);
        if (state.isStudied(prey)) {
            Component ok = Component.translatable("hunt.myhunterxh.book.complete").withStyle(ChatFormatting.BOLD);
            g.drawString(this.font, ok, x + w - 5 - this.font.width(ok), y + tall - 12, GOLD, false);
        }

        int ty = y + tall + 5, half = (w - 4) / 2;
        for (int k = 0; k < prey.parts().size(); k++) {
            PartKind part = prey.parts().get(k);
            Grade best = state.best(prey.id(), part);
            int px = x + k % 2 * (half + 4), py = ty + k / 2 * 19;
            cell(g, px, py, half, 17, false, false, state.isDone(prey, part) ? GOLD : best == null ? 0xFF3A3648 : 0xFF000000 | best.color);
            item(g, Harvest.icon(part), px + 5, py + 2, 13);
            NenUI.fitText(g, this.font, Component.translatable(part.key()), px + 21, py + 5, half - 40, best == null ? DIM : TEXT);
            Component letter = Component.literal(best == null ? "–" : best.name());
            g.drawString(this.font, letter, px + half - 5 - this.font.width(letter), py + 5, best == null ? OFF : 0xFF000000 | best.color, false);
        }
        ty += (prey.parts().size() + 1) / 2 * 19 + 4;
        Instinct instinct = prey.instinct();
        if (instinct == null) {
            lines(g, Component.translatable(prey.kind() == Prey.Kind.PERSON ? "hunt.myhunterxh.book.tip_person"
                    : prey.big() ? "hunt.myhunterxh.book.tip_big" : "hunt.myhunterxh.book.tip_minor", NenConfig.COMMON.huntStudiesPerReward.get()), x, ty, w, 4, DIM);
            return;
        }
        boolean learned = state.hasLearned(instinct);
        g.drawString(this.font, Component.translatable("hunt.myhunterxh.book.instinct", Component.translatable(instinct.key())), x, ty,
                learned ? 0xFF000000 | instinct.color : OFF, false);
        lines(g, Component.translatable(instinct.key() + ".desc"), x, ty + 11, w, 2, learned ? TEXT : OFF);
    }

    @Override
    protected List<Act> acts() {
        if (count() == 0) return List.of();
        Prey prey = shown().get(Math.min(sel, count() - 1));
        Instinct i = prey.instinct();
        if (i == null) return List.of();
        HuntState state = hunt();
        boolean learned = state.hasLearned(i);
        Component label = !learned ? Component.translatable("hunt.myhunterxh.book.not_learned")
                : state.wears(i) ? Component.translatable("hunt.myhunterxh.book.take_off")
                : Component.translatable("hunt.myhunterxh.book.put_on", state.worn().size(), slots());
        return List.of(new Act(label, detailX(), top() + H - 27, detailW(), 19, learned,
                () -> PacketDistributor.sendToServer(new HuntActionPacket(HuntActionPacket.Kind.INSTINCT, i.id))));
    }
}
