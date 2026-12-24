package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.HatsuIcons;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.umbrella.HatsuUmbrellas;
import com.myhunterxh.hatsu.umbrella.MentorMissions;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.LearnHatsuPacket;
import com.myhunterxh.network.StartUmbrellaPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Hablar con un mentor. Primero hay que ganarse su confianza con la prueba que pide; entonces te abre su paraguas y enseña sus
 * técnicas. El mentor está delante de cuerpo entero.
 */
public class TrainingScreen extends PickScreen {

    private static final int SIDE = 110;

    private final NenMentor mentor;
    private final String id;
    private final boolean open;
    private final HatsuUmbrellas.Umbrella umbrella;
    private final List<HatsuTechnique> techniques = new ArrayList<>();

    public TrainingScreen(NenMentor mentor, boolean umbrellaUnlocked) {
        super(mentor.getDisplayName());
        this.mentor = mentor;
        this.id = BuiltInRegistries.ENTITY_TYPE.getKey(mentor.getType()).getPath();
        this.umbrella = HatsuUmbrellas.forMentor(id);
        this.open = umbrella == null || umbrellaUnlocked;
        for (String tech : mentor.getTaughtTechniqueIds()) {
            HatsuTechnique found = HatsuRegistry.get(tech);
            if (found != null) techniques.add(found);
        }
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.myhunterxh.mentor." + key, args);
    }

    private int color() { return 0xFF000000 | mentor.getMentorType().getColor(); }

    /** Sin confianza no hay lista: solo la prueba. */
    @Override
    protected int count() { return open ? techniques.size() : 0; }

    @Override
    protected int listX() { return left() + 8 + SIDE + 6; }

    @Override
    protected int listW() { return 128; }

    @Override
    protected int rowH() { return 24; }

    @Override
    protected int headH() { return HEAD + 18; }

    @Override
    protected int footH() { return 26; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        int t = top(), color = color();
        INenCapability cap = ClientNenData.localPlayer();
        stage(g, x, y, SIDE, H - HEAD - 8, color);
        NenUI.entityModel(g, x + 2, y + 8, x + SIDE - 2, t + H - 34, mouseX, mouseY, mentor);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        g.fillGradient(x, t + H - 40, x + SIDE, t + H - 9, 0x000E1120, 0xE00E1120);
        g.drawCenteredString(this.font, Component.translatable(mentor.getMentorRank().getTranslationKey()), x + SIDE / 2, t + H - 32, color);
        if (cap != null) {
            Component loyalty = tr("loyalty", cap.getMentorLoyalty(id));
            g.drawCenteredString(this.font, loyalty, x + SIDE / 2, t + H - 21, TEXT);
        }
        g.pose().popPose();

        int tx = listX(), tw = left() + W - 8 - tx;
        if (umbrella != null) NenUI.fitText(g, this.font, tr(open ? "umbrella" : "umbrella_closed", Component.translatable(umbrella.nameKey())), tx, y, tw, color);
        g.fill(tx, y + 12, tx + tw, y + 13, EDGE);
        if (!open) trial(g, cap, tx, y + 24, tw);
    }

    /** Lo que pide antes de enseñarte nada, y cómo se hace. */
    private void trial(GuiGraphics g, INenCapability cap, int x, int y, int w) {
        MentorMissions.Spec s = MentorMissions.spec(id);
        if (s == null || cap == null) return;
        boolean done = cap.hasCompletedTrust(id);
        int progress = done ? s.required() : id.equals(cap.getTrustMentor()) ? Math.min(cap.getTrustProgress(), s.required()) : 0;
        g.drawString(this.font, tr("trial"), x, y, DIM, false);
        y = lines(g, Component.literal(s.desc()), x, y + 14, w, 3, done ? GOOD : TEXT) + 8;
        bar(g, x, y, w, 6, progress / (float) Math.max(1, s.required()), done ? GOOD : GOLD);
        String count = done ? "✔" : progress + " / " + s.required();
        g.drawString(this.font, count, x + w - this.font.width(count), y + 10, done ? GOOD : GOLD, false);
        y = lines(g, done ? tr("earned") : tr("how." + s.kind().name().toLowerCase(java.util.Locale.ROOT)), x, y + 28, w, 4, DIM) + 6;
        if (umbrella == null) return;
        // Un vistazo a lo que hay detrás.
        for (int i = 0; i < umbrella.nodes().size(); i++) {
            HatsuTechnique tech = HatsuRegistry.get(umbrella.nodes().get(i).techniqueId());
            if (tech == null) continue;
            int tx = x + i * (w / 3);
            g.fill(tx, y, tx + w / 3 - 4, y + 44, CELL);
            HatsuIcons.draw(g, tech, tx + (w / 3 - 4) / 2 - 11, y + 5, 22);
            Component name = Component.translatable(tech.nameKey());
            int tw = Math.min(w / 3 - 10, this.font.width(name));
            NenUI.fitText(g, this.font, name, tx + (w / 3 - 4 - tw) / 2, y + 32, w / 3 - 10, DIM);
        }
    }

    private static boolean learned(HatsuTechnique t) {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null && cap.hasLearnedHatsu(t.id());
    }

    private static boolean ranked(HatsuTechnique t) {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null && t.rank().canTrain(cap.getHunterRank());
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        HatsuTechnique t = techniques.get(i);
        boolean learned = learned(t), can = ranked(t);
        cell(g, x, y, w, h, on, hover, learned ? GOOD : can ? GOLD : OFF);
        HatsuIcons.draw(g, t, x + 5, y + (h - 16) / 2, 16);
        NenUI.fitText(g, this.font, Component.translatable(t.nameKey()), x + 26, y + h / 2 - 4, w - (learned ? 42 : 30), learned ? GOOD : can ? TEXT : OFF);
        if (learned) g.drawString(this.font, "✔", x + w - 12, y + h / 2 - 4, GOOD, false);
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        HatsuTechnique t = techniques.get(i);
        INenCapability cap = ClientNenData.localPlayer();
        int color = 0xFF000000 | t.type().getColor();
        stage(g, x, y, w, 58, color);
        NenUI.glow(g, x + w / 2, y + 28, 18, color, 70, 6);
        HatsuIcons.draw(g, t, x + w / 2 - 20, y + 9, 40);
        y = lines(g, Component.translatable(t.nameKey()), x, y + 65, w, 2, color) + 2;
        y = lines(g, Component.translatable(t.descKey()), x, y, w, 6, TEXT) + 5;
        if (learned(t) || cap == null) return;
        int cost = Math.round(t.trainingCost());
        boolean enough = cap.getCurrentAura() >= cost;
        g.drawString(this.font, tr("cost", cost), x, y, enough ? GOOD : BAD, false);
        if (!ranked(t)) lines(g, tr("rank", t.rank().getMinHunterRank().getDisplayName()), x, y + 12, w, 2, BAD);
    }

    @Override
    protected List<Act> acts() {
        int x = open ? detailX() : listX(), w = left() + W - 8 - x, y = top() + H - 26;
        INenCapability cap = ClientNenData.localPlayer();
        if (cap == null) return List.of();
        if (!open) {
            return List.of(new Act(tr("begin", Component.translatable(umbrella.nameKey())), x, y, w, 18, cap.hasCompletedTrust(id), () -> {
                PacketDistributor.sendToServer(new StartUmbrellaPacket(mentor.getId()));
                onClose();
            }));
        }
        if (techniques.isEmpty()) return List.of();
        HatsuTechnique t = techniques.get(sel);
        boolean known = learned(t);
        return List.of(new Act(tr(known ? "known" : "learn"), x, y, w, 18, !known && ranked(t) && cap.getCurrentAura() >= t.trainingCost(),
                () -> PacketDistributor.sendToServer(new LearnHatsuPacket(mentor.getId(), t.id()))));
    }

    @Override
    protected void late(GuiGraphics g, int over, int mouseX, int mouseY) {
        if (open) NenUI.fitText(g, this.font, tr("sparring"), listX(), top() + H - 20, listW(), DIM);
    }
}
