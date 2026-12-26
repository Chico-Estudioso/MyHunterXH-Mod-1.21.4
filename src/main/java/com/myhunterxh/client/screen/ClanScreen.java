package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.render.FlagCloth;
import com.myhunterxh.client.render.PlanView;
import com.myhunterxh.client.render.PlotPlacer;
import com.myhunterxh.client.ui.GuiActor;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.company.Advice;
import com.myhunterxh.company.Building;
import com.myhunterxh.company.BuildingKind;
import com.myhunterxh.company.Candidate;
import com.myhunterxh.company.Clan;
import com.myhunterxh.company.ClanActions;
import com.myhunterxh.company.Dispatch;
import com.myhunterxh.company.Dojo;
import com.myhunterxh.company.Flag;
import com.myhunterxh.company.Goods;
import com.myhunterxh.company.Job;
import com.myhunterxh.company.Member;
import com.myhunterxh.company.Mission;
import com.myhunterxh.company.Recruiting;
import com.myhunterxh.company.Report;
import com.myhunterxh.company.Staff;
import com.myhunterxh.company.Stock;
import com.myhunterxh.company.Topic;
import com.myhunterxh.company.Works;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ClanActionPacket;
import com.myhunterxh.robe.RobeState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Tu clan, en una sola pantalla: la Sede con su libro, la gente y quien busca sitio, las obras, el dojo, los encargos y el Arca. El
 * servidor manda el clan entero cada poco; aquí solo se enseña y se pide.
 */
public class ClanScreen extends PickScreen {

    public enum Tab { SEDE, GENTE, OBRAS, DOJO, MISIONES, ARCA }

    private static final int PURPLE = 0xFFB07CFF;
    /** La fila del dinero en el Arca. */
    private static final Object PURSE = new Object();

    private Clan clan;
    private Flag flag;
    private Tab tab = Tab.SEDE;
    private List<Object> rows = List.of();
    private Component note = CommonComponents.EMPTY;
    /** Quién va al encargo que se está mirando. */
    private final Set<UUID> team = new LinkedHashSet<>();
    private final MemberFigure figure = new MemberFigure();
    private final GuiActor actor = new GuiActor();
    /** Despedir a alguien o mudarse pide pulsar dos veces. */
    private Object sure;

    public ClanScreen(Clan clan, String focus) {
        super(Component.literal(clan.name));
        this.clan = clan;
        if (focus.startsWith("member:")) {
            Member m = clan.member(UUID.fromString(focus.substring(7)));
            tab = m != null && (m.job == Job.INSTRUCTOR || m.job == Job.ALUMNO) ? Tab.DOJO : Tab.GENTE;
            rows = list();
            sel = Math.max(0, rows.indexOf(m));
        } else if (focus.startsWith("candidate:")) {
            go("GENTE", focus.substring(10));
        }
        rows = list();
    }

    /** Llega el clan otra vez, con lo que haya contestado el servidor. */
    public void update(Clan now, Component said) {
        Object was = sel < rows.size() ? key(rows.get(sel)) : null;
        clan = now;
        flag = null;
        if (!said.getString().isEmpty()) note = said;
        rows = list();
        team.removeIf(id -> clan.member(id) == null || !clan.member(id).ready());
        for (int i = 0; i < rows.size(); i++) if (Objects.equals(key(rows.get(i)), was)) select(i);
    }

    public ClanScreen show(Tab to) {
        tab = to;
        rows = list();
        sel = scroll = 0;
        note = CommonComponents.EMPTY;
        sure = null;
        return this;
    }

    /** Lleva a una pestaña y a lo que tenga ese nombre, si está. */
    private void go(String to, String id) {
        show(Tab.valueOf(to));
        for (int i = 0; i < rows.size(); i++) if (String.valueOf(key(rows.get(i))).equals(id)) select(i);
    }

    /** Para las fotos: elige esa fila. */
    public ClanScreen row(int i) {
        sel = i;
        return this;
    }

    public int rows() { return rows.size(); }

    /** Lo que distingue a una fila aunque llegue de nuevo. */
    private static Object key(Object row) {
        if (row instanceof Member m) return m.id;
        if (row instanceof Candidate c) return c.who.id;
        if (row instanceof Building b) return b.id;
        if (row instanceof Mission m) return "m" + m.id;
        return row;
    }

    private List<Object> list() {
        List<Object> out = new ArrayList<>();
        switch (tab) {
            case SEDE -> out.addAll(clan.log);
            case GENTE -> {
                if (clan.banner != null) out.add(clan.mauro);
                out.addAll(clan.members);
                out.addAll(clan.board);
            }
            case OBRAS -> {
                out.addAll(clan.buildings);
                for (BuildingKind k : BuildingKind.values()) if (clan.count(k) < k.most) out.add(k);
            }
            case DOJO -> {
                List<Member> all = new ArrayList<>(clan.members);
                all.sort(Comparator.comparingInt((Member m) -> m.job == Job.INSTRUCTOR ? 0 : m.job == Job.ALUMNO ? 1 : 2));
                out.addAll(all);
                INenCapability cap = ClientNenData.localPlayer();
                for (Teacher t : Teacher.values()) if (clan.guests.contains(t) || cap != null && Dojo.canInvite(cap, t)) out.add(t);
            }
            case MISIONES -> {
                out.addAll(clan.running);
                out.addAll(clan.offers);
            }
            case ARCA -> {
                out.add(PURSE);
                out.addAll(clan.ark.keySet());
            }
        }
        return out;
    }

    private static void ask(String action) { PacketDistributor.sendToServer(new ClanActionPacket(action)); }
    private static net.minecraft.network.chat.MutableComponent ui(String key, Object... args) { return Clan.tr("ui." + key, args); }
    private static String money(long n) { return String.format("%,d", n); }

    @Override
    public void onClose() {
        ask("close");
        super.onClose();
    }

    // ── Marco ─────────────────────────────────────────────────────────────────

    @Override
    protected int count() { return rows.size(); }
    @Override
    protected int headH() { return HEAD + 19; }
    @Override
    protected int footH() { return 28; }
    @Override
    protected int listW() { return tab == Tab.SEDE ? 176 : 150; }
    @Override
    protected int rowH() { return tab == Tab.SEDE ? 15 : 21; }

    @Override
    protected void head(GuiGraphics g, int x, int y, int w, int mouseX, int mouseY) {
        tabs(g, Arrays.stream(Tab.values()).<Component>map(t -> ui("tab." + t.name().toLowerCase(Locale.ROOT))).toList(), tab.ordinal(), x, y, w, mouseX, mouseY);
        int fy = top() + H - 24;
        Component low = !note.getString().isEmpty() ? note : clan.banner == null ? Clan.tr("moving") : clan.unpaid ? ui("unpaid", money(clan.wages()))
                : clan.hungry ? ui("hungry") : CommonComponents.EMPTY;
        Report read = tab == Tab.SEDE && low.getString().isEmpty() && current() instanceof Report r ? r : null;
        if (read != null) low = ui("day_short", read.day()).append(" · ").append(read.text());
        g.fill(x, fy - 1, x + w, fy, 0xFF2C2838);
        int color = !note.getString().isEmpty() ? GOLD : read == null || read.tone() < 0 ? BAD : read.tone() > 0 ? GOOD : TEXT;
        if (this.font.width(low) <= w) g.drawCenteredString(this.font, low, x + w / 2, fy + 6, color);
        else lines(g, low, x, fy + 2, w, 2, color);
        if (rows.isEmpty()) g.drawCenteredString(this.font, ui("empty." + tab.name().toLowerCase(Locale.ROOT)), left() + W / 2, top() + H / 2, DIM);
    }

    @Override
    protected boolean headClick(double mx, double my) {
        int next = tabAt(Tab.values().length, left() + 8, top() + HEAD, W - 16, mx, my);
        if (next >= 0) {
            click();
            show(Tab.values()[next]);
            return true;
        }
        if (tab != Tab.MISIONES || !(current() instanceof Mission m) || clan.running.contains(m)) return false;
        for (int i = 0; i < clan.members.size(); i++) {
            Member who = clan.members.get(i);
            if (!hit(mx, my, chipX(i), chipY(i), chipW(), 13) || !who.ready()) continue;
            click();
            if (!team.remove(who.id) && team.size() < Dispatch.TEAM) team.add(who.id);
            return true;
        }
        return false;
    }

    private Object current() { return rows.isEmpty() ? null : rows.get(Math.min(sel, rows.size() - 1)); }

    @Override
    protected void picked(int i, int button, boolean again) {
        if (again) return;
        note = CommonComponents.EMPTY;
        sure = null;
    }

    // ── Filas ─────────────────────────────────────────────────────────────────

    @Override
    protected void row(GuiGraphics g, int i, int x, int y, int w, int h, boolean on, boolean hover) {
        Object row = rows.get(i);
        int ty = y + h / 2 - 4, color = on ? GOLD : TEXT;
        if (row instanceof Report r) {
            cell(g, x, y, w, h, on, hover, tone(r));
            NenUI.fitText(g, this.font, r.text(), x + 6, ty, w - 8, on ? GOLD : r.tone() < 0 ? BAD : r.tone() > 0 ? GOOD : TEXT);
        } else if (row == clan.mauro) {
            cell(g, x, y, w, h, on, hover, HuntmasterScreen.FUR);
            NenUI.fitText(g, this.font, Component.literal(clan.mauro.name), x + 7, ty, 56, color);
            NenUI.fitText(g, this.font, Clan.tr(clan.hasMauro ? "mauro.job" : "mauro.waits"), x + 66, ty, w - 70, clan.hasMauro ? DIM : GOLD);
        } else if (row instanceof Member m) {
            cell(g, x, y, w, h, on, hover, m.job.color);
            String rank = m.stars < 0 ? "" : "★" + m.stars;
            Component doing = m.away != 0 ? ui(m.away == Member.ESCORT ? "with_you" : "away") : m.hurt > 0 ? ui("hurt") : m.job.label();
            int right = this.font.width(rank) + 6;
            g.drawString(this.font, rank, x + w - right + 2, ty, GOLD, false);
            NenUI.fitText(g, this.font, Component.literal(m.name), x + 7, ty, 56, color);
            NenUI.fitText(g, this.font, doing, x + 66, ty, w - 70 - right, m.hurt > 0 ? BAD : m.away != 0 ? 0xFF5FC8FF : DIM);
        } else if (row instanceof Candidate c) {
            cell(g, x, y, w, h, on, hover, OFF);
            NenUI.fitText(g, this.font, Component.literal(c.who.name), x + 7, ty, 56, color);
            boolean ready = Recruiting.ready(clan, c);
            NenUI.fitText(g, this.font, ui(ready ? "convinced" : "candidate"), x + 66, ty, w - 70, ready ? GOOD : DIM);
        } else if (row instanceof Building b) {
            cell(g, x, y, w, h, on, hover, b.broken ? BAD : b.works ? GOLD : GOOD);
            item(g, new ItemStack(b.kind.icon()), x + 5, y + 1, 16);
            String state = b.works ? Math.round(Works.progress(b) * 100) + " %" : b.broken ? "✘" : "I".repeat(b.level);
            g.drawString(this.font, state, x + w - 5 - this.font.width(state), ty, b.broken ? BAD : b.works ? GOLD : GOOD, false);
            NenUI.fitText(g, this.font, b.kind.label(), x + 25, ty, w - 34 - this.font.width(state), color);
        } else if (row instanceof BuildingKind k) {
            boolean can = ClanActions.refusal(clan, k) == null;
            cell(g, x, y, w, h, on, hover, OFF);
            item(g, new ItemStack(k.icon()), x + 5, y + 1, 16);
            NenUI.fitText(g, this.font, k.label(), x + 25, ty, w - 40, on ? GOLD : can ? DIM : OFF);
            g.drawString(this.font, "+", x + w - 11, ty, can ? GOLD : OFF, false);
        } else if (row instanceof Teacher t) {
            boolean here = clan.guests.contains(t);
            cell(g, x, y, w, h, on, hover, 0xFF000000 | t.type().getColor());
            NenUI.fitText(g, this.font, t.display(), x + 7, ty, 70, color);
            NenUI.fitText(g, this.font, ui(here ? "guest" : "can_invite"), x + 80, ty, w - 84, here ? GOOD : DIM);
        } else if (row instanceof Mission m) {
            boolean out = clan.running.contains(m);
            cell(g, x, y, w, h, on, hover, out ? 0xFF5FC8FF : m.errand != null && m.errand.realm != null ? PURPLE : EDGE);
            String right = out ? clock(m.ends - clan.clock) : m.errand.stars < 0 ? "" : "★" + m.errand.stars;
            g.drawString(this.font, right, x + w - 5 - this.font.width(right), ty, out ? 0xFF5FC8FF : GOLD, false);
            NenUI.fitText(g, this.font, m.label(), x + 7, ty, w - 16 - this.font.width(right), color);
        } else {
            boolean purse = row == PURSE;
            cell(g, x, y, w, h, on, hover, purse ? GOLD : EDGE);
            ItemStack stack = new ItemStack(purse ? Items.GOLD_NUGGET : (Item) row);
            item(g, stack, x + 5, y + 1, 16);
            String n = money(purse ? clan.jenny : clan.stock((Item) row));
            g.drawString(this.font, n, x + w - 5 - this.font.width(n), ty, purse ? GOLD : TEXT, false);
            NenUI.fitText(g, this.font, purse ? Component.literal("Jenny") : stack.getHoverName(), x + 25, ty, w - 34 - this.font.width(n), color);
        }
    }

    private static int tone(Report r) { return r.tone() > 0 ? GOOD : r.tone() < 0 ? BAD : EDGE; }

    private static String clock(long seconds) {
        long s = Math.max(0, seconds);
        return s >= 3600 ? s / 3600 + ":" + String.format("%02d:%02d", s / 60 % 60, s % 60) : s / 60 + ":" + String.format("%02d", s % 60);
    }

    // ── Fichas ────────────────────────────────────────────────────────────────

    @Override
    protected void detail(GuiGraphics g, int i, int x, int y, int w, int h, int mouseX, int mouseY) {
        Object row = rows.get(i);
        if (tab == Tab.SEDE) seat(g, x, y, w);
        else if (row == clan.mauro) huntmaster(g, x, y, w, h, mouseX, mouseY);
        else if (tab == Tab.DOJO && row instanceof Member m) pupil(g, m, x, y, w);
        else if (row instanceof Member m) member(g, m, x, y, w, mouseX, mouseY);
        else if (row instanceof Candidate c) candidate(g, c, x, y, w, mouseX, mouseY);
        else if (row instanceof Building b) works(g, b.kind, b, x, y, w);
        else if (row instanceof BuildingKind k) works(g, k, null, x, y, w);
        else if (row instanceof Teacher t) guest(g, t, x, y, w, h, mouseX, mouseY);
        else if (row instanceof Mission m) mission(g, m, x, y, w, mouseX, mouseY);
        else ark(g, row, x, y, w);
    }

    private Advice advice() { return Advice.next(clan, ClientNenData.localPlayer(), this.minecraft.player == null ? null : this.minecraft.player.getInventory()); }

    /** La pantalla de su estandarte. */
    public ClanFlagScreen flags() { return new ClanFlagScreen(this, clan); }

    /** Su estandarte. */
    private Flag flag() {
        if (flag == null) flag = Flag.open(clan.flag(), this.minecraft.player.registryAccess());
        return flag;
    }

    /** Cómo va el clan, y qué conviene hacer ahora. */
    private void seat(GuiGraphics g, int x, int y, int w) {
        int level = clan.level();
        stage(g, x, y, w, 46, PURPLE);
        FlagCloth.inScreen(g, flag(), x + 25, y + 4, 38);
        g.drawString(this.font, ui("level", level), x + 50, y + 8, GOLD, false);
        boolean top = level >= Clan.TOP_LEVEL;
        int from = Clan.fameFor(level), to = top ? clan.fame : Clan.fameFor(level + 1);
        Component fame = top ? ui("fame_top", clan.fame) : ui("fame", clan.fame, to);
        g.drawString(this.font, fame, x + w - 6 - this.font.width(fame), y + 8, DIM, false);
        bar(g, x + 50, y + 22, w - 56, 5, top ? 1 : (clan.fame - from) / (float) (to - from), PURPLE);
        g.drawString(this.font, ui("day", clan.day() + 1, clock(Clan.DAY - clan.clock % Clan.DAY)), x + 50, y + 32, DIM, false);
        String[][] facts = {{"people", clan.members.size() + " / " + clan.most()}, {"beds", clan.members.size() + " / " + clan.beds()},
                {"purse", money(clan.jenny)}, {"wages", money(clan.wages())}, {"away_now", clan.running.size() + ""}, {"won", clan.missionsWon + ""}};
        int each = (w - 4) / 2;
        for (int i = 0; i < facts.length; i++) {
            int fx = x + i % 2 * (each + 4), fy = y + 52 + i / 2 * 19;
            boolean bad = i == 1 && clan.members.size() >= clan.beds() || i == 3 && clan.jenny < clan.wages();
            cell(g, fx, fy, each, 16, false, false, bad ? BAD : EDGE);
            g.drawString(this.font, facts[i][1], fx + each - 5 - this.font.width(facts[i][1]), fy + 4, bad ? BAD : TEXT, false);
            NenUI.fitText(g, this.font, ui(facts[i][0]), fx + 7, fy + 4, each - 16 - this.font.width(facts[i][1]), DIM);
        }
        cell(g, x, y + 110, w, 42, true, false, GOLD);
        lines(g, advice().text(), x + 8, y + 115, w - 14, 3, TEXT);
    }

    private void face(GuiGraphics g, Member m, int x, int y, int w, int h, int mouseX, int mouseY) {
        stage(g, x, y, w, h, m.job.color & 0xFFFFFF);
        INenCapability cap = ClientNenData.localPlayer();
        figure.render(g, m, cap == null || clan.member(m.id) == null ? RobeState.NO_UNIFORM : cap.robe().uniform(), x + 2, y + 4, x + w - 2, y + h - 3, mouseX, mouseY);
    }

    /** Nombre, forma de ser, rango y tipo. Devuelve por dónde se sigue. */
    private int about(GuiGraphics g, Member m, int x, int y, int w) {
        NenUI.fitText(g, this.font, Component.literal(m.name), x, y, w - 26, GOLD);
        Component rank = m.stars < 0 ? CommonComponents.EMPTY : m.rank();
        g.drawString(this.font, rank, x + w - this.font.width(rank), y, GOLD, false);
        NenUI.fitText(g, this.font, m.nature.label(), x, y + 11, w, DIM);
        if (m.knowsType()) NenUI.fitText(g, this.font, Component.translatable(m.type.getTranslationKey()), x, y + 22, w, 0xFF000000 | m.type.getColor());
        else NenUI.fitText(g, this.font, m.rank(), x, y + 22, w, OFF);
        return y + 34;
    }

    private void member(GuiGraphics g, Member m, int x, int y, int w, int mouseX, int mouseY) {
        face(g, m, x, y, 74, 100, mouseX, mouseY);
        int tx = x + 80, tw = w - 80, ty = about(g, m, tx, y + 1, tw - 78);
        Clan.Doing doing = clan.doing(m);
        Component state = m.away == Member.ESCORT ? ui(m.waits ? "with_you_waits" : "with_you_now", m.beaten, NenConfig.COMMON.escortLearnFoes.get()) : m.away != 0 ? ui("back_in", clock(clan.mission(m.away) == null ? 0 : clan.mission(m.away).ends - clan.clock))
                : m.hurt > 0 ? ui("hurt_for", clock(m.hurt)) : doing.text();
        lines(g, state, tx, ty + 2, tw - 78, 4, m.hurt > 0 ? BAD : m.away != 0 ? 0xFF5FC8FF : doing.fine() ? GOOD : GOLD);
        lines(g, ui("record", m.days, m.missions), tx, ty + 46, tw - 78, 2, DIM);
        hexagon(g, m, x + w - 38, y + 48, 30);
        lines(g, m.job.what(), x, y + 104, w, 2, TEXT);
    }

    private void huntmaster(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        stage(g, x, y, 100, h, HuntmasterScreen.FUR);
        figure.render(g, clan.mauro, RobeState.NO_UNIFORM, x + 2, y + 6, x + 98, y + h - 4, mouseX, mouseY);
        g.drawString(this.font, Clan.tr("mauro.sign", clan.mauro.name), x + 108, y + 4, HuntmasterScreen.FUR, false);
        lines(g, Clan.tr(clan.hasMauro ? "mauro.what" : "mauro.waits_what"), x + 108, y + 20, w - 108, 9, TEXT);
    }

    private void hexagon(GuiGraphics g, Member m, int cx, int cy, int r) {
        NenUI.radarGrid(g, cx, cy, r, 4, 0xFF2C2838, 0xFF24202E);
        NenUI.radarShape(g, cx, cy, r, m.attributes, NenUI.withAlpha(PURPLE, 90), PURPLE);
        for (HunterAttribute a : HunterAttribute.values()) {
            String n = "" + m.get(a);
            int px = NenUI.radarVertexX(cx, a.ordinal(), r + 8), py = NenUI.radarVertexY(cy, a.ordinal(), r + 8);
            g.pose().pushPose();
            g.pose().translate(px, py, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawString(this.font, n, -this.font.width(n) / 2, -4, 0xFF000000 | a.getColor(), false);
            g.pose().popPose();
        }
    }

    private void candidate(GuiGraphics g, Candidate c, int x, int y, int w, int mouseX, int mouseY) {
        face(g, c.who, x, y, 74, 76, mouseX, mouseY);
        int tx = x + 80, tw = w - 80;
        about(g, c.who, tx, y + 1, tw - 78);
        hexagon(g, c.who, x + w - 38, y + 38, 24);
        NenUI.fitText(g, this.font, ui("talent"), tx, y + 40, tw - 78, DIM);
        Job talent = Staff.talent(c.who);
        NenUI.fitText(g, this.font, talent.label(), tx, y + 51, tw - 78, talent.color);
        // Lo que hace falta para que se quede: lo que hay, en verde; lo que no, con cómo conseguirlo.
        Component no = Recruiting.noRoom(clan);
        int ty = ask(g, Topic.CASA, no == null, no, x, y + 82, w);
        for (Topic t : c.asks) if (t != Topic.CASA) ty = ask(g, t, t.backedBy(clan), t.how(clan), x, ty, w);
    }

    private int ask(GuiGraphics g, Topic t, boolean has, Component how, int x, int y, int w) {
        cell(g, x, y, w, 22, false, false, has ? GOOD : BAD);
        g.drawString(this.font, has ? "✔" : "✘", x + 6, y + 7, has ? GOOD : BAD, false);
        g.drawString(this.font, t.label(), x + 18, y + 2, has ? GOOD : TEXT, false);
        NenUI.fitText(g, this.font, has ? Component.literal("«").append(t.hint()).append("»") : how, x + 18, y + 12, w - 22, has ? DIM : GOLD);
        return y + 24;
    }

    private void works(GuiGraphics g, BuildingKind kind, Building b, int x, int y, int w) {
        BuildingKind.Cost cost = b == null ? kind.cost(1) : b.works ? null : ClanActions.next(b);
        int shown = b == null ? 1 : b.works ? b.target : b.broken ? b.level : Math.min(BuildingKind.LEVELS, b.level + 1);
        stage(g, x, y, w, 84, PURPLE & 0xFFFFFF);
        PlanView.inScreen(g, kind, shown, flag(), x + 2, y + 2, w - 4, 80);
        g.pose().pushPose();
        g.pose().translate(0, 0, 600);
        g.drawString(this.font, kind.label(), x + 5, y + 5, GOLD, true);
        Component step = b == null ? ui("level_short", 1) : b.works || b.broken || b.level == shown ? ui("level_short", shown) : ui("level_to", b.level, shown);
        g.drawString(this.font, step, x + w - 5 - this.font.width(step), y + 5, TEXT, true);
        g.pose().popPose();
        int ty = lines(g, kind.what(), x, y + 88, w, 2, TEXT) + 1;
        String places = kind == BuildingKind.CASA ? "gives_beds" : "gives_places";
        if (kind.places(shown) > 0) {
            NenUI.fitText(g, this.font, ui(places, kind.places(shown)), x, ty, w, DIM);
            ty += 11;
        }
        if (b != null && b.works) {
            bar(g, x, ty + 5, w, 6, Works.progress(b), GOLD);
            long hands = clan.members.stream().filter(m -> m.job == Job.CONSTRUCTOR && clan.works(m)).count();
            boolean waits = clan.buildings.stream().filter(o -> o.works).findFirst().orElse(b) != b;
            lines(g, waits ? ui("queued") : hands == 0 ? ui("no_builders") : ui("building", Math.round(Works.progress(b) * 100), hands), x, ty + 16, w, 2, GOLD);
        } else if (cost == null) {
            g.drawString(this.font, Clan.tr("build.top"), x, ty + 3, GOOD, false);
        } else {
            Component no = b == null ? ClanActions.refusal(clan, kind) : ClanActions.refusal(clan, b);
            if (no != null) ty = lines(g, no, x, ty, w, 1, BAD) + 1;
            price(g, cost, x, ty + 1, w);
        }
    }

    /** Lo que cuesta, en dos columnas: rojo lo que falta. */
    private void price(GuiGraphics g, BuildingKind.Cost cost, int x, int y, int w) {
        int each = w / 2, i = 0;
        if (cost.jenny() > 0) i = pay(g, Component.literal("Jenny"), new ItemStack(Items.GOLD_NUGGET), clan.jenny, cost.jenny(), x, y, each, i);
        for (Stock s : Stock.values()) {
            int need = Stock.of(cost, s);
            if (need > 0) i = pay(g, s.label(), new ItemStack(s.icon()), s.count(clan, this.minecraft.player.getInventory()), need, x, y, each, i);
        }
    }

    private int pay(GuiGraphics g, Component what, ItemStack icon, long have, int need, int x, int y, int each, int i) {
        int px = x + i % 2 * each, py = y + i / 2 * 13;
        String n = money(Math.min(have, need)) + "/" + money(need);
        item(g, icon, px, py - 1, 11);
        g.drawString(this.font, n, px + each - 6 - this.font.width(n), py + 1, have >= need ? GOOD : BAD, false);
        NenUI.fitText(g, this.font, what, px + 14, py + 1, each - 24 - this.font.width(n), DIM);
        return i + 1;
    }

    private static final int ATTRIBUTE_H = 15;

    /** En el dojo: qué sabe, qué enseña y cómo le iría en el examen. */
    private void pupil(GuiGraphics g, Member m, int x, int y, int w) {
        boolean teaches = m.job == Job.INSTRUCTOR;
        NenUI.fitText(g, this.font, Component.literal(m.name + " · ").append(m.job.label()), x, y, w - 60, GOLD);
        Component side = ui(teaches ? "mastery" : "ceiling");
        g.drawString(this.font, side, x + w - this.font.width(side), y, DIM, false);
        for (HunterAttribute a : HunterAttribute.values()) {
            int i = a.ordinal(), ry = y + 12 + i * ATTRIBUTE_H, color = 0xFF000000 | a.getColor();
            cell(g, x, ry, w, ATTRIBUTE_H - 2, false, false, color);
            NenUI.fitText(g, this.font, Component.translatable(a.key()), x + 6, ry + 3, 58, color);
            bar(g, x + 68, ry + 5, 50, 4, m.get(a) / 100.0F, color);
            g.drawString(this.font, "" + m.get(a), x + 122, ry + 3, TEXT, false);
            if (teaches) {
                g.drawString(this.font, "◆".repeat(m.mastery[i]) + "◇".repeat(Member.MASTERY - m.mastery[i]), x + 142, ry + 3, PURPLE, false);
            } else {
                int cap = Member.cap(Dojo.best(clan, a));
                String most = cap == 0 ? "—" : "≤ " + cap;
                g.drawString(this.font, most, x + w - 5 - this.font.width(most), ry + 3, cap > m.get(a) ? GOOD : DIM, false);
            }
        }
        int ey = y + 14 + HunterAttribute.COUNT * ATTRIBUTE_H, star = m.stars + 1;
        if (star > 5) {
            g.drawString(this.font, Clan.tr("exam.top"), x, ey + 4, GOOD, false);
            return;
        }
        g.drawString(this.font, Clan.tr("exam", "★" + star), x, ey, GOLD, false);
        int each = w / Dojo.Trial.values().length;
        for (Dojo.Trial t : Dojo.Trial.values()) {
            int tx = x + t.ordinal() * each, chance = Dojo.chance(m, t, star);
            NenUI.fitText(g, this.font, t.label(), tx, ey + 12, each - 28, DIM);
            g.drawString(this.font, chance + "%", tx + each - 26, ey + 12, chance >= 70 ? GOOD : chance >= 40 ? GOLD : BAD, false);
        }
        Component no = Dojo.refusal(clan, m);
        lines(g, no != null ? no : lesson(m), x, ey + 24, w, 1, no != null ? BAD : DIM);
    }

    /** Por qué no se le puede dar clase hoy, o cómo se le da. */
    private Component lesson(Member m) {
        INenCapability cap = ClientNenData.localPlayer();
        if (m.job != Job.INSTRUCTOR || cap == null) return ui("train_daily");
        for (HunterAttribute a : HunterAttribute.values()) if (Dojo.refusal(clan, m, a, cap) == null) return ui("teach_how");
        return Objects.requireNonNullElse(Dojo.refusal(clan, m, HunterAttribute.FUERZA, cap), CommonComponents.EMPTY);
    }

    private void guest(GuiGraphics g, Teacher t, int x, int y, int w, int h, int mouseX, int mouseY) {
        int color = 0xFF000000 | t.type().getColor();
        stage(g, x, y, 100, h - 26, color);
        actor.render(g, t.id, x + 2, y + 6, x + 98, y + h - 30, mouseX, mouseY);
        g.drawString(this.font, t.display(), x + 108, y + 4, color, false);
        lines(g, ui("guest_what", Component.translatable(t.lesson.attribute.key()), Member.cap(Member.MASTERY)), x + 108, y + 20, w - 108, 7, TEXT);
        lines(g, ui("guest_room", clan.guests.size(), clan.levelOf(BuildingKind.DOJO)), x + 108, y + 96, w - 108, 3, DIM);
    }

    // ── Encargos ──────────────────────────────────────────────────────────────

    private int chipW() { return (detailW() - 4) / 3; }
    private int chipX(int i) { return detailX() + i % 3 * (chipW() + 2); }
    private int chipY(int i) { return listY() + 72 + i / 3 * 15; }

    private List<Member> team() { return team.stream().map(clan::member).filter(Objects::nonNull).toList(); }

    private void mission(GuiGraphics g, Mission m, int x, int y, int w, int mouseX, int mouseY) {
        boolean out = clan.running.contains(m);
        g.fill(x, y, x + w, y + 13, CELL_ON);
        NenUI.fitText(g, this.font, m.label(), x + 5, y + 3, w - 10, GOLD);
        if (out) {
            long left = Math.max(0, m.ends - clan.clock);
            lines(g, m.isExam() ? ui("exam_running") : m.errand.what(), x, y + 18, w, 3, TEXT);
            bar(g, x, y + 54, w, 6, 1 - left / (float) m.seconds(), 0xFF5FC8FF);
            g.drawCenteredString(this.font, ui("back_in", clock(left)), x + w / 2, y + 64, 0xFF5FC8FF);
            int n = m.team.size(), i = 0;
            for (UUID id : m.team) {
                Member who = clan.member(id);
                if (who == null) continue;
                int each = Math.min(76, w / n);
                face(g, who, x + (w - each * n) / 2 + i * each + 2, y + 80, each - 4, 72, mouseX, mouseY);
                g.drawCenteredString(this.font, who.name, x + (w - each * n) / 2 + i * each + each / 2, y + 156, TEXT);
                i++;
            }
            return;
        }
        lines(g, m.errand.what(), x, y + 18, w, 2, TEXT);
        List<Member> team = team();
        int half = w / 2, sy = y + 41;
        asks(g, m.errand.first, team, x, sy, half - 6);
        asks(g, m.errand.second, team, x, sy + 11, half - 6);
        g.drawString(this.font, ui("need", m.errand.need), x + half, sy, DIM, false);
        Component gain = ui("gain", money(Dispatch.pay(m.errand)), clock(m.seconds()));
        NenUI.fitText(g, this.font, gain, x + half, sy + 11, half, GOLD);
        for (int i = 0; i < clan.members.size(); i++) {
            Member who = clan.members.get(i);
            int cx = chipX(i), cy = chipY(i);
            boolean in = this.team.contains(who.id);
            cell(g, cx, cy, chipW(), 13, in, who.ready() && hit(mouseX, mouseY, cx, cy, chipW(), 13), in ? GOLD : who.ready() ? EDGE : OFF);
            String n = "" + (who.get(m.errand.first) + who.get(m.errand.second)) / 2;
            NenUI.fitText(g, this.font, Component.literal((who.stars < 0 ? "" : "★" + who.stars + " ") + who.name), cx + 5, cy + 3, chipW() - 10 - this.font.width(n), !who.ready() ? OFF : in ? GOLD : TEXT);
            g.drawString(this.font, n, cx + chipW() - 3 - this.font.width(n), cy + 3, who.ready() ? DIM : OFF, false);
        }
    }

    private void asks(GuiGraphics g, HunterAttribute a, List<Member> team, int x, int y, int w) {
        String n = team.isEmpty() ? "—" : "" + Dispatch.score(team, a);
        NenUI.fitText(g, this.font, Component.translatable(a.key()), x, y, w - 4 - this.font.width(n), 0xFF000000 | a.getColor());
        g.drawString(this.font, n, x + w - this.font.width(n), y, TEXT, false);
    }

    private void ark(GuiGraphics g, Object row, int x, int y, int w) {
        INenCapability cap = ClientNenData.localPlayer();
        boolean purse = row == PURSE;
        ItemStack stack = purse ? flag().stack() : new ItemStack((Item) row);
        stage(g, x, y, w, 78, purse ? GOLD : EDGE);
        showcase(g, stack, x + w / 2, y + 38, 44, purse ? GOLD : EDGE);
        int ty = y + 86;
        if (purse) {
            ty = fact(g, ui("purse"), money(clan.jenny) + " / " + money(clan.jennyRoom()), x, ty, w);
            fact(g, ui("pocket"), cap == null ? "0" : money(cap.getJenny()), x, ty, w);
            return;
        }
        Item item = (Item) row;
        NenUI.fitText(g, this.font, stack.getHoverName(), x, ty, w, GOLD);
        ty = fact(g, ui("stored"), money(clan.stock(item)) + " / " + money(clan.room()), x, ty + 13, w);
        for (Goods.Ware ware : Goods.wares()) {
            if (ware.item() != item) continue;
            ty = fact(g, ui("price"), ware.price() + " Jenny", x, ty, w);
            if (ware.keep() > 0) lines(g, ui("keep", ware.keep()), x, ty + 2, w, 2, DIM);
        }
    }

    private int fact(GuiGraphics g, Component what, String value, int x, int y, int w) {
        g.drawString(this.font, what, x, y, DIM, false);
        g.drawString(this.font, value, x + w - this.font.width(value), y, TEXT, false);
        return y + 13;
    }

    // ── Botones ───────────────────────────────────────────────────────────────

    @Override
    protected List<Act> acts() {
        List<Act> out = new ArrayList<>();
        int x = detailX(), w = detailW(), y = listY() + bodyH() - 17, half = w / 2 - 2;
        Object row = current();
        if (tab == Tab.SEDE) {
            String todo = advice().action();
            int each = w / 4;
            out.add(new Act(ui("do." + (todo.isEmpty() ? "wait" : todo.substring(0, todo.indexOf('|') < 0 ? todo.length() : todo.indexOf('|')))), x, y, 2 * each - 2, 16, !todo.isEmpty(), () -> {
                String[] a = todo.split("\\|", -1);
                if (a[0].equals("tab")) go(a[1], a[2]);
                else ask(todo);
            }));
            // En la cabecera: al lado del día, lo tapaba.
            out.add(new Act(ui("flag"), left() + W - 72, top() + 4, 64, 14, true, () -> this.minecraft.setScreen(flags())));
            out.add(new Act(ui("rename"), x + 2 * each, y, each - 2, 16, true, () -> this.minecraft.setScreen(new ClanNameScreen(this, clan.name))));
            out.add(new Act(ui(sure == PURSE ? "sure" : "move"), x + 3 * each, y, each, 16, clan.banner != null, () -> {
                if (sure != PURSE) note = ui("move_sure");
                twice(PURSE, "move");
            }));
        } else if (row == clan.mauro) {
            out.add(new Act(Clan.tr("mauro.talk"), x + 108, y - 1, w - 108, 17, true, () -> this.minecraft.setScreen(new HuntmasterScreen(clan))));
        } else if (tab == Tab.DOJO && row instanceof Member m) {
            INenCapability cap = ClientNenData.localPlayer();
            if (m.job == Job.INSTRUCTOR && cap != null) for (HunterAttribute a : HunterAttribute.values()) {
                out.add(new Act(ui("teach"), x + w - 42, listY() + 12 + a.ordinal() * ATTRIBUTE_H, 40, ATTRIBUTE_H - 2, Dojo.refusal(clan, m, a, cap) == null,
                        () -> ask("teach|" + m.id + "|" + a.name())));
            }
            if (m.stars < 5) out.add(new Act(ui("exam", money(Dojo.fee(m.stars + 1))), x, y, w, 16, Dojo.refusal(clan, m) == null, () -> ask("exam|" + m.id)));
        } else if (row instanceof Member m) {
            int each = w / 5;
            for (Job j : Job.values()) {
                int i = j.ordinal();
                boolean free = j == m.job || clan.taken(j) < clan.places(j);
                out.add(new Act(j == m.job ? Component.literal("• ").append(j.label()) : j.label(), x + i % 5 * each, listY() + 126 + i / 5 * 16, each - 2, 14,
                        free && m.away == 0, () -> ask("job|" + m.id + "|" + j.name())));
            }
            int third = w / 3;
            if (m.away == Member.ESCORT) {
                out.add(new Act(ui("pack"), x, y + 1, third - 2, 14, true, () -> ask("pack")));
                out.add(new Act(ui(m.waits ? "follow" : "wait"), x + third, y + 1, third - 2, 14, true, () -> ask("stay")));
                out.add(new Act(ui("go_home"), x + 2 * third, y + 1, w - 2 * third, 14, true, () -> ask("home")));
                return out;
            }
            out.add(new Act(ui(m.chosen ? "free" : "free_on"), x, y + 1, third - 2, 14, m.chosen && m.away == 0, () -> ask("free|" + m.id)));
            out.add(new Act(ui("come"), x + third, y + 1, third - 2, 14, m.ready() && m.knowsType(), () -> ask("escort|" + m.id)));
            out.add(new Act(ui(m.id.equals(sure) ? "dismiss_sure" : "dismiss"), x + 2 * third, y + 1, w - 2 * third, 14, m.away == 0, () -> twice(m.id, "dismiss|" + m.id)));
        } else if (row instanceof Candidate c) {
            int ad = Recruiting.adPrice(clan), price = Recruiting.price(clan, c);
            out.add(new Act(ad == 0 ? ui("ad_free") : ui("ad", money(ad)), x, y, half, 16, clan.jenny >= ad, () -> ask("ad")));
            out.add(new Act(price == 0 ? ui("join") : ui("join_paid", money(price)), x + half + 4, y, half, 16, Recruiting.noRoom(clan) == null && clan.jenny >= price, () -> ask("join|" + c.who.id)));
        } else if (row instanceof BuildingKind k) {
            boolean can = ClanActions.refusal(clan, k) == null && Stock.covers(clan, this.minecraft.player.getInventory(), k.cost(1));
            out.add(new Act(ui("raise"), x, y, half, 16, can, () -> ask("raise|" + k)));
            out.add(new Act(ui("build"), x + half + 4, y, half, 16, can, () -> {
                PlotPlacer.begin(clan, k);
                onClose();
            }));
        } else if (row instanceof Building b && !b.works && ClanActions.next(b) != null) {
            boolean can = ClanActions.refusal(clan, b) == null && Stock.covers(clan, this.minecraft.player.getInventory(), ClanActions.next(b));
            out.add(new Act(ui(b.broken ? "repair" : "upgrade"), x, y, w, 16, can, () -> ask("upgrade|" + b.id)));
        } else if (row instanceof Teacher t) {
            boolean here = clan.guests.contains(t);
            out.add(new Act(ui(here ? "uninvite" : "invite"), x, y, w, 16, here || clan.guests.size() < clan.levelOf(BuildingKind.DOJO), () -> ask("invite|" + t.id)));
        } else if (row instanceof Mission m && !clan.running.contains(m)) {
            List<Member> team = team();
            Component no = Dispatch.refusal(clan, m, team);
            Component label = no != null ? team.isEmpty() ? ui("pick", Dispatch.TEAM) : no : ui("send", Dispatch.chance(m.errand, team));
            out.add(new Act(ui("auto_team"), x, y, w / 3 - 2, 16, true, () -> {
                List<Member> go = Dispatch.pick(clan, m);
                this.team.clear();
                (go.isEmpty() ? Dispatch.strongest(clan, m.errand, Dispatch.TEAM) : go).forEach(who -> this.team.add(who.id));
            }));
            out.add(new Act(label, x + w / 3 + 2, y, w - w / 3 - 2, 16, no == null, () -> {
                ask("send|" + m.id + "|" + String.join(",", this.team.stream().map(UUID::toString).toList()));
                this.team.clear();
            }));
        } else if (row == PURSE) {
            out.add(new Act(ui("store"), x, y - 36, half, 16, true, () -> ask("store")));
            out.add(new Act(ui("pack"), x + half + 4, y - 36, half, 16, true, () -> ask("pack")));
            INenCapability cap = ClientNenData.localPlayer();
            int pocket = cap == null ? 0 : cap.getJenny(), room = Math.max(0, clan.jennyRoom() - clan.jenny), each = w / 3;
            int[] steps = {1_000, 10_000, 0};
            for (int i = 0; i < 3; i++) {
                int in = steps[i] == 0 ? Math.min(pocket, room) : steps[i], away = steps[i] == 0 ? clan.jenny : steps[i];
                out.add(new Act(steps[i] == 0 ? ui("all_in") : Component.literal("+ " + money(in)), x + i * each, y - 18, each - 2, 16, in > 0 && pocket >= in && room > 0, () -> ask("deposit|" + in)));
                out.add(new Act(steps[i] == 0 ? ui("all_out") : Component.literal("− " + money(away)), x + i * each, y, each - 2, 16, away > 0 && clan.jenny >= away, () -> ask("withdraw|" + away)));
            }
        } else if (row instanceof Item item) {
            out.add(new Act(ui("store"), x + half + 4, y, half, 16, true, () -> ask("store")));
            out.add(new Act(ui("take", Math.min(clan.stock(item), 64)), x, y, half, 16, clan.stock(item) > 0,
                    () -> ask("take|" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item))));
        }
        return out;
    }

    /** Lo que no tiene vuelta atrás se pide dos veces. */
    private void twice(Object what, String action) {
        if (what.equals(sure)) {
            sure = null;
            ask(action);
        } else {
            sure = what;
        }
    }
}
