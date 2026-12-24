package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.network.PhoneActionPacket;
import com.myhunterxh.phone.Bestiary;
import com.myhunterxh.phone.MentorRoster;
import com.myhunterxh.phone.PhoneContacts;
import com.myhunterxh.story.StoryGuide;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Teléfono de Cazador: contactos, GPS, el encargo que llevas, tu tarjeta digital, otros jugadores y el bestiario. Siempre la
 * misma forma: lista a la izquierda y, a la derecha, a quién o qué has elegido en 3D.
 */
public class HunterPhoneScreen extends PickScreen {

    private static final int CYAN = 0xFF55CCFF;
    private static final int GRID = 0x1255CCFF;

    private enum Tab { CONTACTS, GPS, CONTRACT, CARD, PLAYERS, INTEL }

    /** Alguien a quien llamar. {@code action}: lo que se le manda al servidor. */
    private record Person(String id, String name, String action, boolean duel, boolean mentor, int loyalty, boolean open) {}

    /** Un destino del GPS. */
    private record Place(String key, net.minecraft.world.item.Item icon) {}
    private static final List<Place> PLACES = List.of(new Place("village", Items.BELL), new Place("home", Items.RED_BED),
            new Place("post", Items.LECTERN), new Place("mafia", Items.GOLD_INGOT), new Place("special", Items.ENDER_EYE));

    private final List<Person> people = new ArrayList<>();
    private final List<String> players = new ArrayList<>();
    private final Set<String> known = new HashSet<>();
    /** Por dónde vas en la historia; null si el servidor no lo ha dicho. */
    private final StoryGuide.Step story;
    private final GuiActor actor = new GuiActor();
    private Tab tab = Tab.CONTACTS;

    public HunterPhoneScreen(String unlockedCsv, String playerCsv, String mentorCsv, String bestiaryCsv, String story) {
        super(Component.translatable("item.myhunterxh.hunter_phone"));
        this.story = StoryGuide.decode(story);
        List<String> unlocked = split(unlockedCsv);
        for (PhoneContacts.Contact c : PhoneContacts.Contact.values()) {
            String face = switch (c) {
                case CORREDOR -> ""; // nadie le ha visto la cara
                case SOREDE -> "jefe_mafioso";
                default -> c.id;
            };
            people.add(new Person(face, c.displayName, (c.duel ? "duel:" : "call:") + c.id, c.duel, false, 0, unlocked.contains(c.id)));
        }
        people.sort(java.util.Comparator.comparing(p -> !p.open()));
        List<Person> mentors = new ArrayList<>();
        for (String entry : split(mentorCsv)) {
            String[] parts = entry.split(":");
            MentorRoster.Entry who = MentorRoster.byId(parts[0]);
            int loyalty = 0;
            try {
                if (parts.length > 1) loyalty = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ignored) { } // sin dato: cero
            mentors.add(new Person(parts[0], who == null ? parts[0] : who.display(), "mentor_call:" + parts[0], false, true, loyalty, true));
        }
        int open = (int) people.stream().filter(Person::open).count();
        people.addAll(open, mentors); // los que aún no tienes, al final
        players.addAll(split(playerCsv));
        known.addAll(split(bestiaryCsv));
    }

    private static List<String> split(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        List<String> out = new ArrayList<>();
        for (String s : csv.split(",")) if (!s.isBlank()) out.add(s.trim());
        return out;
    }

    /** Abre directamente una pestaña, por su número. */
    public HunterPhoneScreen tab(int index) {
        tab = Tab.values()[index];
        sel = scroll = 0;
        return this;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.myhunterxh.phone." + key, args);
    }

    private void send(String action) {
        PacketDistributor.sendToServer(new PhoneActionPacket(action));
        onClose();
    }

    // ── Marco ─────────────────────────────────────────────────────────────────

    @Override
    protected int count() {
        return switch (tab) {
            case CONTACTS -> people.size();
            case GPS -> PLACES.size();
            case PLAYERS -> players.size();
            case INTEL -> Bestiary.all().size();
            default -> 0;
        };
    }

    @Override
    protected int headH() { return HEAD + 20; }

    /** En contactos, abajo va lo que toca hacer en la historia. */
    @Override
    protected int footH() { return tab == Tab.CONTACTS && story != null ? 50 : 8; }

    @Override
    protected int listW() { return 150; }

    @Override
    protected int rowH() { return tab == Tab.INTEL ? 17 : 23; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        int l = left(), t = top();
        for (int gx = l + 16; gx < l + W - 4; gx += 16) g.fill(gx, t + HEAD + 18, gx + 1, t + H - 4, GRID);
        for (int gy = t + HEAD + 28; gy < t + H - 4; gy += 16) g.fill(l + 4, gy, l + W - 4, gy + 1, GRID);
        for (int i = 0; i < 4; i++) g.fill(l + W - 28 + i * 5, t + 14 - i * 2, l + W - 25 + i * 5, t + 16, CYAN);

        List<Component> names = new ArrayList<>();
        for (Tab each : Tab.values()) names.add(tr("tab." + each.name().toLowerCase(java.util.Locale.ROOT)));
        tabs(g, names, tab.ordinal(), x, y, w, mouseX, mouseY);
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null && tab == Tab.CONTRACT) contract(g, cap, mouseX, mouseY);
        if (cap != null && tab == Tab.CARD) card(g, cap, mouseX, mouseY);
        if (tab == Tab.PLAYERS) {
            if (players.isEmpty()) g.drawCenteredString(this.font, tr("players.none"), l + W / 2, t + 104, TEXT);
            g.drawCenteredString(this.font, tr("players.how"), l + W / 2, t + H - (players.isEmpty() ? 122 : 18), DIM);
        }
        if (tab == Tab.CONTACTS && story != null) {
            int sy = t + H - 46;
            g.fill(x, sy, x + w, sy + 38, CELL);
            g.fill(x, sy, x + 2, sy + 38, story.color());
            g.drawString(this.font, story.title(), x + 8, sy + 5, GOLD, false);
            lines(g, Component.literal(story.text()), x + 8, sy + 16, w - 14, 2, TEXT);
        }
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int next = tabAt(Tab.values().length, left() + 8, top() + HEAD, W - 16, mx, my);
        if (next < 0) return false;
        click();
        tab(next);
        return true;
    }

    // ── Listas ────────────────────────────────────────────────────────────────

    private static int color(Bestiary.Category c) {
        return switch (c) {
            case MENTOR -> CYAN;
            case RIVAL -> GOLD;
            case AMENAZA -> BAD;
            case ALIADO -> GOOD;
        };
    }

    private static int color(Person p) { return !p.open() ? OFF : p.mentor() ? 0xFFE08CFF : p.duel() ? BAD : GOOD; }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        int ty = y + h / 2 - 4;
        switch (tab) {
            case CONTACTS -> {
                Person p = people.get(i);
                cell(g, x, y, w, h, on, hover, color(p));
                String note = p.mentor() ? "♥ " + p.loyalty() : "";
                NenUI.fitText(g, this.font, p.open() ? Component.literal(p.name()) : tr("contact.unknown"), x + 8, ty, w - 16 - this.font.width(note), p.open() ? on ? GOLD : TEXT : OFF);
                g.drawString(this.font, note, x + w - 5 - this.font.width(note), ty, 0xFFE08CFF, false);
            }
            case GPS -> {
                Place p = PLACES.get(i);
                cell(g, x, y, w, h, on, hover, CYAN);
                item(g, new ItemStack(p.icon()), x + 6, y + 2, 16);
                NenUI.fitText(g, this.font, tr("gps." + p.key()), x + 27, ty, w - 31, on ? GOLD : TEXT);
            }
            case PLAYERS -> {
                String name = players.get(i);
                PlayerInfo info = info(name);
                cell(g, x, y, w, h, on, hover, info == null ? OFF : GOOD);
                if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + 6, y + 4, 12);
                NenUI.fitText(g, this.font, Component.literal(name), x + 23, ty, w - 27, info == null ? DIM : on ? GOLD : TEXT);
            }
            case INTEL -> {
                Bestiary.Entry e = Bestiary.all().get(i);
                boolean seen = known.contains(e.id());
                cell(g, x, y, w, h, on, hover, seen ? color(e.cat()) : OFF);
                NenUI.fitText(g, this.font, Component.literal(seen ? e.display() : "???"), x + 8, ty, w - 14, seen ? on ? GOLD : TEXT : OFF);
            }
            default -> { }
        }
    }

    private PlayerInfo info(String name) {
        var net = this.minecraft.getConnection();
        return net == null ? null : net.getPlayerInfo(name);
    }

    // ── Fichas ────────────────────────────────────────────────────────────────

    /** A la izquierda el modelo y a la derecha el texto. Devuelve dónde empieza el texto. */
    private int portrait(GuiGraphics g, String id, boolean seen, int rgb, int x, int y, int h, int mouseX, int mouseY) {
        int w = 110;
        stage(g, x, y, w, h, rgb);
        if (seen && id.isEmpty()) showcase(g, new ItemStack(ModItems.HUNTER_PHONE.get()), x + w / 2, y + h / 2, 52, rgb);
        else if (seen) actor.render(g, id, x + 2, y + 6, x + w - 2, y + h - 4, mouseX, mouseY);
        else {
            g.pose().pushPose();
            g.pose().translate(x + w / 2.0F, y + h / 2.0F - 16, 0);
            g.pose().scale(4, 4, 1);
            g.drawCenteredString(this.font, "?", 0, 0, 0xFF343248);
            g.pose().popPose();
        }
        return x + w + 8;
    }

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        switch (tab) {
            case CONTACTS -> {
                Person p = people.get(i);
                int tx = portrait(g, p.id(), p.open(), color(p), x, y, h, mouseX, mouseY), tw = x + w - tx;
                int ty = lines(g, p.open() ? Component.literal(p.name()) : tr("contact.unknown"), tx, y + 4, tw, 2, color(p)) + 4;
                ty = lines(g, tr(!p.open() ? "contact.locked" : p.mentor() ? "contact.mentor" : p.duel() ? "contact.duel" : "contact.call"), tx, ty, tw, 6, TEXT) + 6;
                if (p.mentor()) {
                    int need = NenConfig.COMMON.mentorLoyaltyForIntro.get();
                    g.drawString(this.font, tr("contact.loyalty", p.loyalty(), need), tx, ty, 0xFFE08CFF, false);
                    bar(g, tx, ty + 11, tw, 4, p.loyalty() / (float) Math.max(1, need), 0xFFE08CFF);
                }
            }
            case GPS -> gps(g, PLACES.get(i), x, y, w);
            case PLAYERS -> {
                String name = players.get(i);
                PlayerInfo info = info(name);
                stage(g, x, y, w, 110, info == null ? OFF : GOOD);
                if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + w / 2 - 32, y + 23, 64);
                g.drawCenteredString(this.font, name, x + w / 2, y + 118, TEXT);
                g.drawCenteredString(this.font, tr(info == null ? "players.offline" : "players.online"), x + w / 2, y + 130, info == null ? DIM : GOOD);
            }
            case INTEL -> {
                Bestiary.Entry e = Bestiary.all().get(i);
                boolean seen = known.contains(e.id());
                int color = seen ? color(e.cat()) : OFF, tx = portrait(g, e.id(), seen, color, x, y, h, mouseX, mouseY), tw = x + w - tx;
                int ty = lines(g, Component.literal(seen ? e.display() : "???"), tx, y + 4, tw, 2, color) + 2;
                if (seen) {
                    g.drawString(this.font, tr("intel." + e.cat().name().toLowerCase(java.util.Locale.ROOT)), tx, ty, DIM, false);
                    ty += 11;
                    if (e.type() != null) {
                        g.drawString(this.font, Component.translatable("nen.myhunterxh.type." + e.type().getSerialName()), tx, ty, 0xFF000000 | e.type().getColor(), false);
                        ty += 11;
                    }
                }
                lines(g, seen ? Component.literal(e.intel()) : tr("intel.unknown"), tx, ty + 4, tw, 10, seen ? TEXT : DIM);
                Component total = tr("intel.count", known.stream().filter(id -> Bestiary.all().stream().anyMatch(b -> b.id().equals(id))).count(), Bestiary.all().size());
                g.drawString(this.font, total, x + w - this.font.width(total), y + h - 9, DIM, false);
            }
            default -> { }
        }
    }

    /** La brújula apunta de verdad: hacia el rumbo activo, girada con tu mirada. */
    private void gps(GuiGraphics g, Place p, int x, int y, int w) {
        BlockPos goal = ClientNenData.gpsTarget();
        var me = this.minecraft.player;
        int cx = x + 58, cy = y + 56;
        stage(g, x, y, 116, 112, CYAN);
        NenUI.disc(g, cx, cy, 44, 0xFF0B1422);
        NenUI.ring(g, cx, cy, 44, 2, goal == null ? 0xFF2F4A60 : CYAN);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 6 * i;
            NenUI.line(g, cx + (int) (Math.cos(a) * 38), cy + (int) (Math.sin(a) * 38), cx + (int) (Math.cos(a) * 41), cy + (int) (Math.sin(a) * 41), 0xFF55708A);
        }
        int tx = x + 126, tw = x + w - tx;
        if (goal != null && me != null) {
            double dx = goal.getX() + 0.5 - me.getX(), dz = goal.getZ() + 0.5 - me.getZ();
            double a = Math.atan2(dz, dx) - Math.toRadians(me.getYRot()) - Math.PI;
            int ex = cx + (int) Math.round(Math.cos(a) * 34), ey = cy + (int) Math.round(Math.sin(a) * 34);
            NenUI.line(g, cx, cy, ex, ey, GOLD);
            NenUI.line(g, cx + 1, cy, ex + 1, ey, GOLD);
            NenUI.disc(g, ex, ey, 4, GOLD);
            g.drawString(this.font, tr("gps.heading"), tx, y + 66, DIM, false);
            NenUI.fitText(g, this.font, Component.literal(ClientNenData.gpsLabel()), tx, y + 78, tw, GOLD);
            g.drawString(this.font, tr("gps.distance", Math.round(Math.hypot(dx, dz))), tx, y + 90, TEXT, false);
        }
        NenUI.disc(g, cx, cy, 14, 0xFF16263A);
        item(g, new ItemStack(p.icon()), cx - 10, cy - 10, 20);
        lines(g, tr("gps." + p.key()), tx, y + 4, tw, 2, CYAN);
        lines(g, tr("gps." + p.key() + ".desc"), tx, y + 26, tw, 4, TEXT);
        lines(g, tr("gps.wait", wait(p.key())), x, y + 120, w, 2, DIM);
    }

    private static int wait(String key) {
        NenConfig cfg = NenConfig.COMMON;
        return (switch (key) {
            case "village" -> cfg.gpsVillageCooldownSeconds;
            case "home" -> cfg.gpsHomeCooldownSeconds;
            case "post" -> cfg.gpsPostCooldownSeconds;
            case "mafia" -> cfg.gpsMafiaCooldownSeconds;
            default -> cfg.gpsSpecialCooldownSeconds;
        }).get();
    }

    /** El encargo que llevas, esté de donde esté. */
    private void contract(GuiGraphics g, INenCapability cap, int mouseX, int mouseY) {
        int x = left() + 8, y = top() + HEAD + 20, h = H - HEAD - 28, sw = 150, tx = x + sw + 14, tw = W - 16 - sw - 18;
        boolean busy = cap.hasMission();
        int color = busy ? ContractScreen.color(cap.getMissionType()) : OFF;
        stage(g, x, y, sw, h, color);
        List<String> foes = busy ? ContractScreen.targets(cap) : List.of();
        if (foes.isEmpty() || !actor.render(g, foes.getFirst(), x, y + 6, x + sw, y + h - 4, mouseX, mouseY)) {
            showcase(g, busy ? ContractScreen.icon(cap) : new ItemStack(Items.PAPER), x + sw / 2, y + h / 2, 64, color);
        }
        g.drawString(this.font, busy ? ContractScreen.tr("active") : tr("contract.none"), tx, y + 4, busy ? color : TEXT, false);
        if (!busy) {
            lines(g, tr("contract.where"), tx, y + 20, tw, 5, DIM);
            return;
        }
        int ty = lines(g, Missions.describeActive(cap), tx, y + 20, tw, 4, TEXT) + 8;
        int have = ContractScreen.progress(cap), need = ContractScreen.need(cap);
        g.drawString(this.font, ContractScreen.tr("exploracion".equals(cap.getMissionType()) ? "distance" : "progress", have, need), tx, ty, TEXT, false);
        bar(g, tx, ty + 12, tw, 6, have / (float) Math.max(1, need), color);
        lines(g, tr("mafia_caza".equals(cap.getMissionType()) ? "contract.mafia" : "contract.back"), tx, ty + 28, tw, 4, DIM);
    }

    /** Tu tarjeta, para cuando no lleves la de verdad encima. */
    private void card(GuiGraphics g, INenCapability cap, int mouseX, int mouseY) {
        int x = left() + 8, y = top() + HEAD + 20, h = H - HEAD - 28, sw = 150, tx = x + sw + 14, tw = W - 16 - sw - 18;
        boolean typed = cap.getNenType() != NenType.UNKNOWN;
        int color = typed ? 0xFF000000 | cap.getNenType().getColor() : 0xFFD8D8E4;
        stage(g, x, y, sw, h, color);
        NenUI.glow(g, x + sw / 2, y + h / 2, 44, color, 60, 6);
        NenUI.playerIn(g, x, y + 8, x + sw, y + h - 6, 78, mouseX, mouseY);
        g.pose().pushPose();
        g.pose().translate(tx, y + 4, 0);
        g.pose().scale(1.5F, 1.5F, 1);
        g.drawString(this.font, this.minecraft.getUser().getName(), 0, 0, GOLD, false);
        g.pose().popPose();
        HunterRole role = cap.getHunterRole();
        Object[][] rows = {
                {"card.rank", Component.literal(cap.getHunterRank().getDisplayName()), GOLD},
                {"card.type", typed ? Component.translatable("nen.myhunterxh.type." + cap.getNenType().getSerialName()) : Component.literal("???"), color},
                {"card.clan", Component.translatable(cap.getHunterClan().getTranslationKey()), TEXT},
                {"card.role", role == HunterRole.NONE ? tr("card.no_role") : Component.literal(role.getDisplayName()), TEXT},
                {"card.jenny", Component.literal(String.format("%,d", cap.getJenny())), TEXT}};
        int ty = y + 26;
        for (Object[] row : rows) {
            g.drawString(this.font, tr((String) row[0]), tx, ty, DIM, false);
            NenUI.fitText(g, this.font, (Component) row[1], tx + 84, ty, tw - 84, (Integer) row[2]);
            ty += 14;
        }
        int level = cap.getHunterLevel(), from = NenProgression.xpForLevel(level), to = NenProgression.xpForLevel(level + 1);
        g.drawString(this.font, tr("card.level", level), tx, ty + 4, CYAN, false);
        String xp = (cap.getHunterXP() - from) + " / " + (to - from) + " XP";
        g.drawString(this.font, xp, tx + tw - this.font.width(xp), ty + 4, DIM, false);
        bar(g, tx, ty + 16, tw, 6, (cap.getHunterXP() - from) / (float) Math.max(1, to - from), CYAN);
    }

    // ── Botones ───────────────────────────────────────────────────────────────

    @Override
    protected List<Act> acts() {
        int x = detailX(), w = detailW(), y = listY() + bodyH() - 18;
        List<Act> out = new ArrayList<>();
        switch (tab) {
            case CONTACTS -> {
                if (people.isEmpty()) return out;
                Person p = people.get(Math.min(sel, people.size() - 1));
                int bx = x + 118, bw = w - 118;
                if (p.mentor()) out.add(new Act(tr("contact.intro"), bx, y - 21, bw, 18, p.loyalty() >= NenConfig.COMMON.mentorLoyaltyForIntro.get(),
                        () -> send("mentor_intro:" + p.id())));
                out.add(new Act(tr(p.duel() ? "contact.fight" : "contact.ring"), bx, y, bw, 18, p.open(), () -> send(p.action())));
            }
            case GPS -> {
                Place p = PLACES.get(Math.min(sel, PLACES.size() - 1));
                boolean going = ClientNenData.gpsTarget() != null;
                int half = going ? (w - 4) / 2 : w;
                out.add(new Act(tr("gps.go"), x, y, half, 18, true, () -> send("gps:" + p.key())));
                if (going) out.add(new Act(tr("gps.stop"), x + half + 4, y, half, 18, true, ClientNenData::clearGpsTarget));
            }
            case CARD -> out.add(new Act(tr("card.open"), left() + 172, top() + H - 26, W - 184, 18, true, () -> this.minecraft.setScreen(new HunterCardScreen())));
            case PLAYERS -> {
                if (players.isEmpty()) return out;
                String name = players.get(Math.min(sel, players.size() - 1));
                out.add(new Act(tr("players.write"), x, y - 14, w, 18, info(name) != null, () ->
                        this.minecraft.setScreen(new net.minecraft.client.gui.screens.ChatScreen("/msg " + name + " "))));
            }
            default -> { }
        }
        return out;
    }
}
