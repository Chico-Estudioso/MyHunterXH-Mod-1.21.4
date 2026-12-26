package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.happening.ClientHappening;
import com.myhunterxh.client.party.ClientParty;
import com.myhunterxh.client.party.PartyOverlay;
import com.myhunterxh.client.speech.ClientSpeech;
import com.myhunterxh.client.speech.SpeechOverlay;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.company.Clans;
import com.myhunterxh.happening.HappeningKind;
import com.myhunterxh.mentor.BondState;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.mission.Missions;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.StarTrials;
import com.myhunterxh.network.ClanActionPacket;
import com.myhunterxh.network.PartyPacket;
import com.myhunterxh.network.PhoneActionPacket;
import com.myhunterxh.party.Parties;
import com.myhunterxh.phone.Bestiary;
import com.myhunterxh.phone.PhoneContacts;
import com.myhunterxh.phone.Visits;
import com.myhunterxh.story.Speaker;
import com.myhunterxh.story.SpeechLog;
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
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Teléfono de Cazador: contactos, lo que te han dicho, GPS, el encargo que llevas, tu tarjeta digital, otros jugadores y el bestiario. Siempre la
 * misma forma: lista a la izquierda y, a la derecha, a quién o qué has elegido en 3D.
 */
public class HunterPhoneScreen extends PickScreen {

    private static final int CYAN = 0xFF55CCFF;
    private static final int GRID = 0x1255CCFF;

    private enum Tab { CONTACTS, MESSAGES, GPS, CONTRACT, CARD, PLAYERS, INTEL, COLISEUM }

    private static final int LOVE = 0xFFE08CFF;

    /** Alguien de la agenda: de la historia, un instructor, o las dos cosas (Gon). */
    private record Person(PhoneContacts.Contact contact, Teacher teacher, boolean calls, boolean known) {
        boolean open() { return calls || known; }
    }

    /** Un destino del GPS. El de un suceso ya se sabe dónde está: ni se busca ni se espera. */
    private record Place(String key, ItemStack icon, Component name, Component desc, int color, boolean known) {
        static Place of(String key, net.minecraft.world.item.Item icon) {
            return new Place(key, new ItemStack(icon), tr("gps." + key), tr("gps." + key + ".desc"), CYAN, key.equals("home"));
        }
    }
    private static final List<Place> PLACES = List.of(Place.of("village", Items.BELL), Place.of("home", Items.RED_BED),
            Place.of("post", Items.LECTERN), Place.of("mafia", Items.GOLD_INGOT), Place.of("special", Items.ENDER_EYE), Place.of("grounds", Items.SHIELD));

    /** Lo que pasa cerca va lo primero, mientras dure. */
    private static List<Place> places() {
        HappeningKind now = ClientHappening.kind();
        if (now == null) return PLACES;
        List<Place> all = new ArrayList<>(PLACES);
        all.addFirst(new Place("happening", now.icon(), now.title(), now.desc(), now.color, true));
        return all;
    }

    private static Place place(int i) {
        List<Place> all = places();
        return all.get(Math.min(i, all.size() - 1)); // puede acabarse con la pantalla abierta
    }

    private final List<Person> people = new ArrayList<>();
    /** Los jugadores de tu agenda. */
    private final List<String> agenda = new ArrayList<>();
    private final Set<String> known = new HashSet<>();
    /** Por dónde vas en la historia; null si el servidor no lo ha dicho. */
    private final StoryGuide.Step story;
    private final GuiActor actor = new GuiActor();
    private final ColiseumPanel coliseum = new ColiseumPanel(this);
    private Tab tab = Tab.CONTACTS;

    public HunterPhoneScreen(String unlockedCsv, String playerCsv, String bestiaryCsv, String story) {
        super(Component.translatable("item.myhunterxh.hunter_phone"));
        this.story = StoryGuide.decode(story);
        List<String> unlocked = split(unlockedCsv);
        INenCapability cap = ClientNenData.localPlayer();
        for (PhoneContacts.Contact c : PhoneContacts.Contact.values()) {
            Teacher same = c == PhoneContacts.Contact.GON ? Teacher.GON : null;
            people.add(new Person(c, same, unlocked.contains(c.id), same != null && cap != null && Bonds.knows(cap, same)));
        }
        for (Teacher t : Teacher.values()) {
            if (t != Teacher.GON) people.add(new Person(null, t, false, cap != null && Bonds.knows(cap, t)));
        }
        // Arriba a quien se puede llamar; de los demás, primero los instructores: son los que se pueden ir a buscar.
        people.sort(Comparator.comparing((Person p) -> !p.open()).thenComparing(p -> !p.open() && p.teacher() == null));
        agenda.addAll(split(playerCsv));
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

    /** Deja elegido a un instructor. */
    public HunterPhoneScreen show(Teacher t) {
        for (int i = 0; i < people.size(); i++) if (people.get(i).teacher() == t) select(i);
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
            case MESSAGES -> ClientSpeech.log().entries().size();
            case GPS -> places().size();
            case PLAYERS -> players().size();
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
    protected int rowH() { return tab == Tab.INTEL ? 17 : tab == Tab.MESSAGES ? 26 : 23; }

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
        if (cap != null && tab == Tab.COLISEUM) {
            int ty = coliseum.draw(g, cap, x, y + 20, w, H - HEAD - 28, mouseX, mouseY), wait = ColiseumPanel.wait(cap);
            boolean been = cap.coliseum().hasVisited();
            lines(g, !been ? ColiseumPanel.tr("first_walk") : wait > 0 ? ColiseumPanel.tr("wait", (wait + 59) / 60) : ColiseumPanel.tr("ready"),
                    x + ColiseumPanel.STAGE_W + 12, ty, w - ColiseumPanel.STAGE_W - 12, 4, been && wait == 0 ? GOOD : DIM);
        }
        if (tab == Tab.MESSAGES && count() == 0) g.drawCenteredString(this.font, tr("messages.none"), l + W / 2, t + 104, DIM);
        if (tab == Tab.PLAYERS) {
            boolean nobody = players().isEmpty();
            if (nobody) g.drawCenteredString(this.font, tr("players.none"), l + W / 2, t + 104, TEXT);
            g.drawCenteredString(this.font, tr("players.how"), l + W / 2, t + H - (nobody ? 122 : 18), DIM);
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

    private static int color(Person p) { return !p.open() ? OFF : p.teacher() == null ? GOOD : 0xFF000000 | p.teacher().type().getColor(); }

    /** De quien no se conoce solo se sabe qué enseña. */
    private static Component name(Person p) {
        Teacher t = p.teacher();
        if (p.contact() != null) return p.open() ? p.contact().label() : tr("contact.unknown");
        return p.open() ? t.display() : kind(t);
    }

    private static Component kind(Teacher t) {
        return tr("contact.kind", Component.translatable(t.rank().getTranslationKey()), Component.translatable(t.type().getTranslationKey()));
    }

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        int ty = y + h / 2 - 4;
        switch (tab) {
            case CONTACTS -> {
                Person p = people.get(i);
                cell(g, x, y, w, h, on, hover, color(p));
                INenCapability cap = ClientNenData.localPlayer();
                String note = p.known() && cap != null ? "♥ " + Bonds.points(cap, p.teacher()) : "";
                NenUI.fitText(g, this.font, name(p), x + 8, ty, w - 16 - this.font.width(note), p.open() ? on ? GOLD : TEXT : OFF);
                g.drawString(this.font, note, x + w - 5 - this.font.width(note), ty, LOVE, false);
            }
            case MESSAGES -> {
                Message m = message(i);
                cell(g, x, y, w, h, on, hover, m.color());
                String from = m.from().call() ? "✆" : "";
                NenUI.fitText(g, this.font, m.name(), x + 8, y + 3, w - 16 - this.font.width(from), on ? GOLD : m.color());
                g.drawString(this.font, from, x + w - 5 - this.font.width(from), y + 3, CYAN, false);
                String words = m.words().replaceAll("§.", "");
                boolean fits = this.font.width(words) <= w - 12;
                g.drawString(this.font, fits ? words : this.font.plainSubstrByWidth(words, w - 18) + "…", x + 8, y + 13, DIM, false);
            }
            case GPS -> {
                Place p = place(i);
                cell(g, x, y, w, h, on, hover, p.color());
                item(g, p.icon(), x + 6, y + 2, 16);
                NenUI.fitText(g, this.font, p.name(), x + 27, ty, w - 31, on ? GOLD : TEXT);
            }
            case PLAYERS -> {
                String name = players().get(i);
                PlayerInfo info = info(name);
                PartyPacket.Member mate = ClientParty.member(name);
                boolean asks = name.equals(ClientParty.invitedBy());
                cell(g, x, y, w, h, on, hover, mate != null ? mate.color() : info == null ? OFF : GOOD);
                if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + 6, y + 4, 12);
                NenUI.fitText(g, this.font, Component.literal(name), x + 23, ty, w - (mate != null || asks ? 73 : 27), info == null ? DIM : on ? GOLD : TEXT);
                if (mate != null || asks) NenUI.fitText(g, this.font, Parties.tr(asks ? "tag.asks" : mate.leads() ? "tag.leads" : "tag.in"), x + w - 46, ty, 42, asks ? GOLD : CYAN);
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

    private record Message(SpeechLog.Entry from, Component name, String words) {
        int color() { return 0xFF000000 | from.color(); }
    }

    /** Lo último, arriba. */
    private Message message(int i) {
        List<SpeechLog.Entry> all = ClientSpeech.log().entries();
        SpeechLog.Entry e = all.get(Math.max(0, all.size() - 1 - i));
        Component line = null;
        try {
            line = Component.Serializer.fromJson(e.text(), this.minecraft.level.registryAccess());
        } catch (RuntimeException bad) {
            // Guardada por una versión que la escribía de otra manera: se queda en blanco.
        }
        String text = line == null ? "" : line.getString(), who = Speaker.nameIn(text, e.name());
        return new Message(e, e.kind() == Speaker.Kind.NEXT ? Component.translatable("speech.myhunterxh.next")
                : e.kind() == Speaker.Kind.SCENE ? tr("messages.scene") : Component.literal(who), Speaker.words(text));
    }

    /** Primero tu grupo, luego la agenda y al final quien más esté conectado. */
    private List<String> players() {
        Set<String> out = new LinkedHashSet<>();
        if (!ClientParty.invitedBy().isEmpty()) out.add(ClientParty.invitedBy());
        for (PartyPacket.Member m : ClientParty.others()) out.add(m.name());
        out.addAll(agenda);
        var net = this.minecraft == null ? null : this.minecraft.getConnection();
        if (net != null) for (PlayerInfo each : net.getOnlinePlayers()) if (!each.getProfile().getId().equals(net.getLocalGameProfile().getId())) out.add(each.getProfile().getName());
        return List.copyOf(out);
    }

    /** Lo del grupo deja la pantalla abierta: enseguida se ve cómo queda. */
    private void party(String action) { PacketDistributor.sendToServer(new PhoneActionPacket("party:" + action)); }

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
                contact(g, people.get(i), x, y, w, h, mouseX, mouseY);
            }
            case MESSAGES -> {
                Message m = message(i);
                boolean face = m.from().kind() == Speaker.Kind.PERSON && !m.from().face().isEmpty();
                int tx = x + 118;
                if (face || m.from().kind() == Speaker.Kind.PERSON) portrait(g, m.from().face(), face, m.color(), x, y, h, mouseX, mouseY);
                else {
                    stage(g, x, y, 110, h, m.color());
                    showcase(g, SpeechOverlay.icon(m.from().kind()), x + 55, y + h / 2, 48, m.color());
                }
                int ty = lines(g, m.name(), tx, y + 4, x + w - tx, 2, m.color());
                if (m.from().kind() == Speaker.Kind.PERSON) {
                    g.drawString(this.font, tr(m.from().call() ? "messages.call" : "messages.here"), tx, ty, DIM, false);
                    ty += 11;
                }
                lines(g, Component.literal(m.words()), tx, ty + 5, x + w - tx, (y + h - ty - 5) / 10, TEXT);
            }
            case GPS -> gps(g, place(i), x, y, w);
            case PLAYERS -> {
                String name = players().get(i);
                PlayerInfo info = info(name);
                PartyPacket.Member mate = ClientParty.member(name);
                stage(g, x, y, w, 84, mate != null ? mate.color() : info == null ? OFF : GOOD);
                if (info != null) PlayerFaceRenderer.draw(g, info.getSkin(), x + w / 2 - 28, y + 14, 56);
                g.drawCenteredString(this.font, name, x + w / 2, y + 90, TEXT);
                if (mate == null || !mate.online()) {
                    boolean asks = name.equals(ClientParty.invitedBy());
                    g.drawCenteredString(this.font, asks ? Parties.tr("asks", name) : tr(info == null ? "players.offline" : "players.online"), x + w / 2, y + 102, asks ? GOLD : info == null ? DIM : GOOD);
                    return;
                }
                g.drawCenteredString(this.font, PartyOverlay.where(mate), x + w / 2, y + 102, DIM);
                int half = (w - 8) / 2;
                bar(g, x, y + 126, half, 6, mate.health() / Math.max(1, mate.maxHealth()), BAD);
                bar(g, x + half + 8, y + 126, half, 6, mate.aura() / Math.max(1, mate.maxAura()), mate.color());
                NenUI.fitText(g, this.font, Parties.tr("health", Math.round(mate.health()), Math.round(mate.maxHealth())), x, y + 116, half, TEXT);
                NenUI.fitText(g, this.font, Parties.tr("aura", Math.round(mate.aura()), Math.round(mate.maxAura())), x + half + 8, y + 116, half, TEXT);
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

    private void contact(GuiGraphics g, Person p, int x, int y, int w, int h, int mouseX, int mouseY) {
        Teacher t = p.teacher();
        INenCapability cap = ClientNenData.localPlayer();
        boolean shade = t != null && !p.open();
        int tx = portrait(g, t != null ? t.id : p.contact().face, p.open() || shade, color(p), x, y, h, mouseX, mouseY), tw = x + w - tx;
        if (shade) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            g.fill(x, y, tx - 8, y + h, 0xDC0B0B12);
            g.pose().popPose();
        }
        int ty = lines(g, name(p), tx, y + 2, tw, 2, shade ? TEXT : color(p)) + 2;
        if (t == null || cap == null || this.minecraft.player == null) {
            lines(g, tr(p.open() ? "contact.call" : "contact.locked"), tx, ty + 2, tw, 6, TEXT);
            return;
        }
        if (!p.known()) {
            lines(g, p.open() ? tr("contact.call") : Bonds.hint(this.minecraft.player, cap, t), tx, ty + 2, tw, 9, p.open() ? TEXT : DIM);
            return;
        }
        ty = lines(g, kind(t), tx, ty, tw, 2, DIM) + 4;
        Bonds.Level level = Bonds.level(cap, t), next = level.next();
        int points = Bonds.points(cap, t);
        g.drawString(this.font, level.label(), tx, ty, LOVE, false);
        String count = "" + points;
        g.drawString(this.font, count, tx + tw - this.font.width(count), ty, LOVE, false);
        bar(g, tx, ty + 11, tw, 4, points / (float) Bonds.MAX, LOVE);
        ty += 20;
        Component no = Bonds.refusal(this.minecraft.player, cap, t);
        if (no != null) {
            lines(g, no, tx, ty, tw, 5, BAD);
            return;
        }
        if (next != null) ty = lines(g, tr("contact.next", next.need(), next.perk()), tx, ty, tw, 4, DIM) + 3;
        for (BondState.Daily what : BondState.Daily.values()) {
            boolean left = Bonds.left(this.minecraft.player, cap, t, what);
            Component text = tr("contact.today." + what.name().toLowerCase(java.util.Locale.ROOT));
            g.drawString(this.font, left ? "•" : "✔", tx, ty, left ? GOLD : GOOD, false);
            g.drawString(this.font, text, tx + 9, ty, left ? TEXT : DIM, false);
            tx += this.font.width(text) + 15;
        }
    }

    private boolean hasSignal() { return this.minecraft.level != null && Visits.hasSignal(this.minecraft.level); }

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
        item(g, p.icon(), cx - 10, cy - 10, 20);
        lines(g, p.name(), tx, y + 4, tw, 2, p.color());
        lines(g, p.desc(), tx, y + 26, tw, 4, TEXT);
        if (p.key().equals("happening")) {
            int s = ClientHappening.seconds();
            lines(g, tr(ClientHappening.isSettled() ? "gps.happening.done" : "gps.happening.left", String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60)), x, y + 120, w, 3, p.color());
            return;
        }
        lines(g, !hasSignal() ? tr("gps.no_signal") : p.known() ? tr("gps.nowait") : tr("gps.wait", NenConfig.COMMON.gpsWaitSeconds.get()), x, y + 120, w, 3, hasSignal() ? DIM : BAD);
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
                boolean both = p.contact() != null && p.known();
                int half = both ? (bw - 4) / 2 : bw;
                if (p.contact() != null) out.add(new Act(tr("contact.ring"), bx, y, half, 18, p.calls(), () -> send("call:" + p.contact().id)));
                INenCapability cap = ClientNenData.localPlayer();
                if (p.known() && cap != null) {
                    boolean comes = hasSignal() && Bonds.refusal(this.minecraft.player, cap, p.teacher()) == null;
                    out.add(new Act(tr(hasSignal() ? "contact.visit" : "contact.no_signal"), both ? bx + half + 4 : bx, y, half, 18, comes, () -> send("visit:" + p.teacher().id)));
                }
            }
            case GPS -> {
                Place p = place(sel);
                boolean going = ClientNenData.gpsTarget() != null;
                int half = going ? (w - 4) / 2 : w;
                out.add(new Act(tr("gps.go"), x, y, half, 18, hasSignal() || p.known(), () -> send("gps:" + p.key())));
                if (going) out.add(new Act(tr("gps.stop"), x + half + 4, y, half, 18, true, ClientNenData::clearGpsTarget));
            }
            case CARD -> {
                INenCapability cap = ClientNenData.localPlayer();
                boolean clan = cap != null && Clans.canFound(cap) && cap.innate().rebirths() >= NenConfig.COMMON.clanRebirths.get();
                boolean trial = cap != null && StarTrials.next(cap) != null;
                int cx = left() + 172, cw = W - 184, half = clan ? (cw - 4) / 2 : cw;
                if (trial) out.add(new Act(Component.translatable("trial.myhunterxh.open"), cx, top() + H - 47, cw, 18, true, () -> this.minecraft.setScreen(new StarTrialScreen(this))));
                out.add(new Act(tr("card.open"), cx, top() + H - 26, half, 18, true, () -> this.minecraft.setScreen(new HunterCardScreen())));
                if (clan) out.add(new Act(tr("card.own_clan"), cx + half + 4, top() + H - 26, half, 18, true, () -> PacketDistributor.sendToServer(new ClanActionPacket("open"))));
            }
            case PLAYERS -> {
                List<String> players = players();
                if (players.isEmpty()) return out;
                String name = players.get(Math.min(sel, players.size() - 1));
                PartyPacket.Member mate = ClientParty.member(name);
                boolean here = info(name) != null, in = ClientParty.isIn();
                int half = (w - 4) / 2, third = (w - 8) / 3;
                // Arriba, lo que se hace con esa persona; abajo, lo del grupo.
                if (name.equals(ClientParty.invitedBy())) out.add(new Act(Parties.tr("button.accept"), x, y - 36, w, 18, true, () -> party("accept")));
                else if (mate == null) out.add(new Act(Parties.tr("button.invite"), x, y - 36, w, 18, here, () -> party("invite:" + name)));
                else {
                    boolean lead = ClientParty.iLead();
                    out.add(new Act(Parties.tr("button.find"), x, y - 36, lead ? half : w, 18, mate.distance() >= 0, () -> party("gps:" + name)));
                    if (lead) out.add(new Act(Parties.tr("button.kick"), x + half + 4, y - 36, half, 18, true, () -> party("kick:" + name)));
                }
                out.add(new Act(tr("players.write"), x, y - 14, in ? third : w, 18, here, () ->
                        this.minecraft.setScreen(new net.minecraft.client.gui.screens.ChatScreen("/msg " + name + " "))));
                if (in) {
                    out.add(new Act(Parties.tr("button.job"), x + third + 4, y - 14, third, 18, ClientParty.canShare(), () -> party("job")));
                    out.add(new Act(Parties.tr("button.leave"), x + 2 * third + 8, y - 14, third, 18, true, () -> party("leave")));
                }
            }
            case COLISEUM -> {
                INenCapability cap = ClientNenData.localPlayer();
                if (cap == null) return out;
                int cx = left() + 20 + ColiseumPanel.STAGE_W, cw = W - 28 - ColiseumPanel.STAGE_W, half = (cw - 4) / 2, by = top() + H - 27;
                boolean back = cap.coliseum().back() != null;
                out.add(new Act(ColiseumPanel.tr("gps"), cx, by, half, 18, hasSignal(), () -> send("coliseum:gps")));
                out.add(new Act(ColiseumPanel.tr(back ? "back" : "go"), cx + half + 4, by, half, 18, hasSignal() && (back || cap.coliseum().hasVisited() && ColiseumPanel.wait(cap) == 0),
                        () -> send(back ? "coliseum:back" : "coliseum:go")));
            }
            default -> { }
        }
        return out;
    }
}
