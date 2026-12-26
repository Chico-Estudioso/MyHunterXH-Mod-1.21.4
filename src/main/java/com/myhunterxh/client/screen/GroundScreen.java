package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.network.GroundActionPacket;
import com.myhunterxh.network.OpenGroundPacket;
import com.myhunterxh.squad.Stance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Quien guarda el puente, la fortaleza o el cuartel: quiénes son, qué piensan de ti y lo que cuesta pasar. */
public class GroundScreen extends NenScreen {

    private static final int W = 300, H = 178, STAGE_W = 104;

    private final OpenGroundPacket said;
    private final GuiActor actor = new GuiActor();

    public GroundScreen(OpenGroundPacket said) {
        super(said.place().label());
        this.said = said;
    }

    private static Component tr(String key, Object... args) { return Component.translatable("ground.myhunterxh." + key, args); }
    private int left() { return (this.width - W) / 2; }
    private int top() { return (this.height - H) / 2; }
    private String stance() { return said.stance().name().toLowerCase(Locale.ROOT); }

    @Override
    protected List<Act> acts() {
        List<Act> out = new ArrayList<>();
        int x = left() + STAGE_W + 18, w = W - STAGE_W - 26, y = top() + H - 26;
        if (said.stance() == Stance.STRANGER) out.add(new Act(tr("pay", said.toll()), x, y, w, 18, said.jenny() >= said.toll(), () -> send("pay")));
        else if (said.stance() == Stance.FRIEND) out.add(new Act(tr(said.gifted() ? "rested" : "rest"), x, y, w, 18, !said.gifted(), () -> send("rest")));
        return out;
    }

    private void send(String action) { PacketDistributor.sendToServer(new GroundActionPacket(said.npc(), action)); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int l = left(), t = top(), color = said.holder().color, x = l + 8, y = t + HEAD, h = H - HEAD - 8;
        frame(g, l, t, W, H, this.title, closeLabel(), mouseX, mouseY);
        stage(g, x, y, STAGE_W, h, color);
        actor.render(g, face(), x + 3, y + 6, x + STAGE_W - 3, y + h - 5, mouseX, mouseY);

        int tx = x + STAGE_W + 10, tw = W - STAGE_W - 26, ty = y + 2;
        NenUI.fitText(g, this.font, said.holder().label(), tx, ty, tw, color);
        ty = lines(g, tr("stance." + stance()), tx, ty + 14, tw, 3, said.stance() == Stance.STRANGER ? GOLD : GOOD) + 5;
        ty = standing(g, tx, ty, tw) + 6;
        lines(g, tr("hint." + stance()), tx, ty, tw, 5, DIM);
        if (said.stance() == Stance.STRANGER) {
            String have = tr("have", said.jenny()).getString();
            g.drawString(this.font, have, tx + tw - this.font.width(have), t + H - 38, said.jenny() >= said.toll() ? DIM : BAD, false);
        }
        drawActs(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** La reputación con ellos, entre estar a malas y ser de los suyos. */
    private int standing(GuiGraphics g, int x, int y, int w) {
        int low = NenConfig.COMMON.groundFoe.get(), high = Math.max(low + 1, NenConfig.COMMON.groundFriend.get());
        String count = said.known() + " / " + high;
        NenUI.fitText(g, this.font, tr("known"), x, y, w - this.font.width(count) - 6, DIM);
        g.drawString(this.font, count, x + w - this.font.width(count), y, TEXT, false);
        bar(g, x, y + 11, w, 5, (said.known() - low) / (float) (high - low), said.holder().color);
        return y + 16;
    }

    /** La cara de con quien se habla. Si ya no está, nadie. */
    private String face() {
        Entity e = this.minecraft == null || this.minecraft.level == null ? null : this.minecraft.level.getEntity(said.npc());
        return e == null ? switch (said.holder()) {
            case FAMILY -> "guardia_mafia";
            case SOLDIERS -> "soldado_peligroso";
            default -> "cazador_experimentado";
        } : BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (inBackChip(mx, my, left() + 6, top() + 3, closeLabel())) {
            click();
            this.onClose();
            return true;
        }
        return press(mx, my) || super.mouseClicked(mx, my, button);
    }
}
