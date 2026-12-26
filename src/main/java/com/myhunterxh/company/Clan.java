package com.myhunterxh.company;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.robe.RobeState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Un clan: su gente, sus edificios, su caja y su libro. Vive en el mundo, no en quien lo fundó, así que sobrevive a los renaceres. Todo
 * lo que pasa sale de {@link #second}: un segundo de reloj, que solo corre con quien lo fundó conectado. No toca el mundo; de poner los
 * bloques se encarga {@link Works}, y de que se vea a la gente, {@link Townsfolk}. El cliente recibe una copia entera para sus pantallas.
 */
public final class Clan {

    /** Un día del clan, en segundos: lo que dura uno de Minecraft. */
    public static final int DAY = 1_200;
    /** Lo que hay a esta distancia del estandarte es del clan. */
    public static final int RADIUS = 48;
    public static final int TOP_LEVEL = 10;
    /** Lo que ya hay en la caja al fundarlo, y las camas de campaña del primer día. */
    static final int PURSE = 6_000;
    private static final int TENTS = 2;
    private static final int LOG = 40;
    /** Hasta este día comen de lo que traían. */
    private static final int EATS_FROM = 3;

    public final UUID owner;
    public String name;
    /** Null mientras se está mudando. */
    public BlockPos banner;
    /** La hoguera donde espera quien busca sitio y se sienta quien aún no tiene casa. Null hasta que se enciende. */
    public BlockPos fire;
    /** Farolas de los caminos: se pueden quitar para construir. */
    public final Set<Long> lamps = new LinkedHashSet<>();
    /** Último día en que se buscó gente sin pagar, y en que se invitó a alguien por el mundo. */
    long adDay = -1, inviteDay = -1;
    public int fame, missionsWon;
    public long clock;
    public int jenny = PURSE;
    /** Veces que ha renacido quien lo fundó, la última vez que se le vio. */
    public int rebirths;
    public boolean unpaid, hungry;
    /** Mauro, el maestro de bestias. No es uno más de la gente: ni cobra, ni ocupa cama, ni se le puede despedir. */
    public final Member mauro;
    /** Ya se ha quedado a vivir aquí. */
    public boolean hasMauro;
    public final List<Member> members = new ArrayList<>();
    public final List<Building> buildings = new ArrayList<>();
    public final List<Candidate> board = new ArrayList<>();
    public final List<Mission> offers = new ArrayList<>(), running = new ArrayList<>();
    /** El Arca. */
    public final Map<Item, Integer> ark = new TreeMap<>(Comparator.comparing(i -> BuiltInRegistries.ITEM.getKey(i).toString()));
    /** Lo que se lleva hecho de cada cosa y aún no llega a una entera. */
    private final Map<Item, Double> partial = new HashMap<>();
    private double sold;
    /** Instructores tuyos que vienen a dar clase. */
    public final Set<Teacher> guests = new LinkedHashSet<>();
    /** Distritos cuyo faro se ha encendido alguna vez. */
    public final Set<String> routes = new LinkedHashSet<>();
    /** El libro, de lo más nuevo a lo más viejo. */
    public final Deque<Report> log = new ArrayDeque<>();
    /** La túnica de quien lo fundó, si quiere que la lleven todos. No se guarda: se mira cada segundo. */
    CompoundTag uniform = RobeState.NO_UNIFORM;
    /** El dibujo de su estandarte (se abre con {@link Flag}), y cuántas veces se ha cambiado: así cada edificio sabe si el suyo es viejo. */
    private CompoundTag flag = Flag.NONE;
    private int flagId;
    /** Lo que hay que contarle ya a quien lo fundó. */
    final List<Report> news = new ArrayList<>();
    private int lastId;

    public Clan(UUID owner, String name) {
        this.owner = owner;
        this.name = name;
        this.mauro = Huntmaster.figure(owner);
    }

    public static MutableComponent tr(String key, Object... args) { return Component.translatable("clan.myhunterxh." + key, args); }

    public int nextId() { return ++lastId; }

    // ── Cuentas ───────────────────────────────────────────────────────────────

    public long day() { return clock / DAY; }

    /** Fama con la que se llega a un nivel. */
    public static int fameFor(int level) { return level * (level - 1) * 25; }

    public int level() {
        int level = 1;
        while (level < TOP_LEVEL && fame >= fameFor(level + 1)) level++;
        return level;
    }

    public void addFame(int by) {
        int before = level();
        fame += by;
        if (level() > before) report(1, "level", "" + level());
    }

    /** Gente que cabe con este nombre, aunque sobren camas. */
    public int most() { return 4 + level(); }

    public int beds() {
        int beds = TENTS;
        for (Building b : buildings) if (b.kind == BuildingKind.CASA && b.open()) beds += b.kind.places(b.level);
        return beds;
    }

    public Building building(int id) {
        for (Building b : buildings) if (b.id == id) return b;
        return null;
    }

    /** El primero de esa clase, o null. */
    public Building first(BuildingKind kind) {
        for (Building b : buildings) if (b.kind == kind) return b;
        return null;
    }

    public long count(BuildingKind kind) { return buildings.stream().filter(b -> b.kind == kind).count(); }

    /** Nivel de lo que esté en pie de esa clase; 0 si no hay o está roto. */
    public int levelOf(BuildingKind kind) {
        int best = 0;
        for (Building b : buildings) if (b.kind == kind && b.open()) best = Math.max(best, b.level);
        return best;
    }

    public boolean has(BuildingKind kind) { return levelOf(kind) > 0; }

    public Member member(UUID id) {
        for (Member m : members) if (m.id.equals(id)) return m;
        return null;
    }

    /** Quien va contigo, o null. */
    public Member escort() {
        for (Member m : members) if (m.away == Member.ESCORT) return m;
        return null;
    }

    public Mission mission(int id) {
        for (Mission m : offers) if (m.id == id) return m;
        for (Mission m : running) if (m.id == id) return m;
        return null;
    }

    public long wages() { return members.stream().mapToLong(m -> m.job.wage + 10L * Math.max(0, m.stars)).sum(); }

    // ── Oficios ───────────────────────────────────────────────────────────────

    /** Cuánta gente cabe en un oficio. */
    public int places(Job job) {
        return switch (job) {
            case NINGUNO -> Integer.MAX_VALUE;
            case CONSTRUCTOR -> BuildingKind.SEDE.places(Math.max(1, levelOf(BuildingKind.SEDE))); // alguien tiene que levantar la primera
            case INSTRUCTOR -> levelOf(BuildingKind.DOJO);
            case ALUMNO -> job.place.places(levelOf(job.place)) - levelOf(job.place);
            default -> job.place.places(levelOf(job.place));
        };
    }

    /** Quien va contigo no ocupa el puesto: podría tardar en volver. */
    public int taken(Job job) { return (int) members.stream().filter(m -> m.job == job && m.away != Member.ESCORT).count(); }

    public int openPlaces() {
        int open = 0;
        for (Job j : Job.values()) if (j != Job.NINGUNO) open += Math.max(0, places(j) - taken(j));
        return open;
    }

    /** Le da un oficio. Null si todo bien; si no, por qué no. */
    public Component assign(Member m, Job job) {
        if (m.job == job) return null;
        if (m.away != 0) return tr("mission.not_ready");
        if (taken(job) >= places(job)) return tr("job.full", job.label());
        m.job = job;
        m.chosen = true;
        settle();
        return null;
    }

    /** Vuelve quien iba contigo: a su puesto o, si ya lo ha cubierto alguien, a lo que haga falta. */
    void comeBack(Member m) {
        m.away = 0;
        m.waits = false;
        if (m.job != Job.NINGUNO && taken(m.job) > places(m.job)) {
            m.job = Job.NINGUNO;
            m.chosen = false;
        }
        Staff.place(this);
    }

    /** Que vuelva a ponerse a lo que haga falta. */
    public void free(Member m) {
        m.chosen = false;
        if (m.away == 0) m.job = Job.NINGUNO;
        Staff.place(this);
    }

    /** Reparte camas y puestos. Se llama cuando cambia la gente o los edificios. */
    public void settle() {
        List<Integer> beds = new ArrayList<>();
        for (int i = 0; i < TENTS; i++) beds.add(-1);
        for (Building b : buildings) if (b.kind == BuildingKind.CASA && b.open()) for (int i = 0; i < b.kind.places(b.level); i++) beds.add(b.id);
        for (int i = 0; i < members.size(); i++) {
            Member m = members.get(i);
            m.home = i < beds.size() ? beds.get(i) : -1;
            Building work = m.job.place == null ? null : first(m.job.place);
            m.workplace = work == null ? -1 : work.id;
        }
    }

    /** ¿Está haciendo su trabajo ahora mismo? */
    public boolean works(Member m) {
        if (m.job == Job.NINGUNO || !m.ready()) return false;
        if (m.job == Job.CONSTRUCTOR) return true;
        Building b = building(m.workplace);
        return b != null && b.open();
    }

    /** Lo que rinde: 1 es alguien normal en un edificio de nivel 1. */
    public double output(Member m) {
        if (!works(m)) return 0;
        double skill = m.job.attribute == null ? 1 : 0.6 + 0.8 * m.get(m.job.attribute) / 100.0;
        return skill * spirits() * (0.9 + 0.1 * Math.max(1, levelOf(m.job.place)));
    }

    /** Con qué ánimo se trabaja: con hambre o sin cobrar, la mitad. Nunca se para del todo, así que siempre hay salida. */
    public double spirits() { return (hungry ? 0.5 : 1) * (unpaid ? 0.5 : 1); }

    /** Qué hace ahora mismo o por qué no hace nada, y si eso está bien. Lo de estar fuera o en cama lo cuenta la pantalla. */
    public record Doing(Component text, boolean fine) {}

    public Doing doing(Member m) {
        if (m.job == Job.NINGUNO) {
            if (m.chosen) return new Doing(tr("doing.rest"), false);
            return new Doing(tr(openPlaces() > 0 ? "doing.soon" : "doing.full"), false);
        }
        if (!works(m)) return new Doing(tr("doing.broken", m.job.place.label()), false);
        long pct = Math.round(output(m) * 100);
        switch (m.job) {
            case CONSTRUCTOR -> { if (buildings.stream().noneMatch(b -> b.works)) return new Doing(tr("doing.no_works"), true); }
            case ALUMNO -> {
                boolean taught = Arrays.stream(HunterAttribute.values()).anyMatch(a -> Member.cap(Dojo.best(this, a)) > m.get(a));
                return new Doing(tr(taught ? "doing.learns" : members.stream().anyMatch(o -> o.job == Job.INSTRUCTOR) ? "doing.no_teacher_ready" : "doing.no_teacher"), taught);
            }
            case INSTRUCTOR -> {
                boolean knows = Arrays.stream(m.mastery).anyMatch(n -> n > 0);
                return new Doing(tr(knows ? "doing.teaches" : "doing.untaught"), knows);
            }
            case HERRERO -> {
                if (stock(Items.RAW_IRON) + stock(Items.RAW_GOLD) == 0) return new Doing(tr("doing.no_ore"), false);
                if (stock(Items.COAL) == 0) return new Doing(tr("doing.no_coal"), false);
            }
            case MERCADER -> { if (Goods.wares().stream().allMatch(w -> stock(w.item()) <= w.keep())) return new Doing(tr("doing.no_wares"), false); }
            default -> { }
        }
        return new Doing(tr(hungry ? "doing.hungry" : unpaid ? "doing.unpaid" : "doing.output", pct), !hungry && !unpaid);
    }

    // ── El Arca ───────────────────────────────────────────────────────────────

    /** Lo que cabe de cada cosa. */
    public int room() { return 128 << levelOf(BuildingKind.SEDE); }
    public int jennyRoom() { return 25_000 << levelOf(BuildingKind.SEDE); }
    public int stock(Item item) { return ark.getOrDefault(item, 0); }

    public void store(Item item, int count) { ark.merge(item, count, (a, b) -> Math.min(Math.max(room(), a), a + b)); }

    /** Saca hasta esa cantidad y dice cuánto ha sacado. */
    public int take(Item item, int count) {
        int have = stock(item), out = Mth.clamp(count, 0, have);
        if (out == have) ark.remove(item);
        else ark.put(item, have - out);
        return out;
    }

    /** Entra dinero en la caja. Dice cuánto ha cabido. */
    public int earn(int amount) {
        int in = Mth.clamp(amount, 0, Math.max(0, jennyRoom() - jenny));
        jenny += in;
        return in;
    }

    void report(int tone, String key, String... args) {
        Report r = new Report(day() + 1, tone, key, List.of(args));
        log.addFirst(r);
        news.add(r);
        while (log.size() > LOG) log.removeLast();
    }

    // ── El tiempo ─────────────────────────────────────────────────────────────

    /** Pasa un segundo. */
    public void second(RandomSource random) {
        clock++;
        boolean healer = members.stream().anyMatch(m -> m.job == Job.SANADOR && works(m));
        if (clock % 5 == 0) Staff.place(this);
        if (hungry && eat()) report(0, "fed");
        if (unpaid && jenny >= wages()) { // se cobra en cuanto entra dinero, sin esperar a mañana
            unpaid = false;
            jenny -= (int) wages();
            report(0, "paid");
        }
        for (Member m : members) {
            if (m.away != 0 && m.away != Member.ESCORT && mission(m.away) == null) m.away = 0; // que nadie se pierda por el camino
            if (m.hurt > 0 && (m.hurt -= healer ? 2 : 1) <= 0) report(0, "healed", m.name);
            work(m);
        }
        for (Mission m : List.copyOf(running)) if (clock >= m.ends) Dispatch.finish(this, m, random);
        if (clock % DAY == 0) newDay(random);
    }

    private void work(Member m) {
        double part = output(m) / DAY * NenConfig.COMMON.clanGoods.get();
        if (part <= 0) return;
        for (Goods.Yield y : Goods.of(m.job)) make(y.item(), part * y.perDay());
        if (m.job == Job.HERRERO) smelt(part * Goods.SMELTED);
        if (m.job == Job.MERCADER) sell(part * Goods.SOLD);
    }

    /** Suma una parte de algo; cuando llega a uno entero, al Arca. Con el Arca llena no se acumula. */
    private void make(Item item, double amount) {
        double now = partial.getOrDefault(item, 0.0) + amount;
        int whole = (int) now;
        if (whole > 0) store(item, whole);
        partial.put(item, now - whole);
    }

    private void smelt(double amount) {
        Item raw = stock(Items.RAW_GOLD) > 0 ? Items.RAW_GOLD : Items.RAW_IRON, bar = Goods.smelted(raw);
        if (stock(raw) == 0 || stock(Items.COAL) == 0 || stock(bar) >= room()) return;
        int before = stock(bar);
        make(bar, amount);
        int done = stock(bar) - before;
        if (done == 0) return;
        take(raw, done);
        double burnt = partial.getOrDefault(Items.COAL, 0.0) - (double) done / Goods.PER_COAL;
        while (burnt < 0 && take(Items.COAL, 1) == 1) burnt++;
        partial.put(Items.COAL, Math.max(0, burnt));
    }

    private void sell(double amount) {
        if (jenny >= jennyRoom()) return;
        sold += amount;
        for (Goods.Ware w : Goods.wares()) {
            while (sold >= w.price() && stock(w.item()) > w.keep()) {
                take(w.item(), 1);
                sold -= w.price();
                earn(w.price());
            }
        }
        sold = Math.min(sold, 45); // sin género no se guarda lo que habría vendido
    }

    /** Comen, si hay para todos. */
    private boolean eat() {
        int need = members.size() * Goods.RATION;
        if (Goods.food().stream().mapToInt(this::stock).sum() < need) return false;
        for (Item food : Goods.food()) need -= take(food, need);
        hungry = false;
        return true;
    }

    private void newDay(RandomSource random) {
        // Comer y cobrar.
        boolean wasHungry = hungry, wasUnpaid = unpaid;
        hungry = !eat() && day() > EATS_FROM; // los primeros días traen comida
        long wages = wages();
        unpaid = jenny < wages;
        if (!unpaid) jenny -= (int) wages;
        if (hungry && !wasHungry) report(-1, "hungry");
        if (unpaid && !wasUnpaid) report(-1, "unpaid", "" + wages);

        for (Member m : members) m.days++;
        Dojo.train(this);
        Recruiting.refresh(this, random);
        Dispatch.refresh(this, random);
    }

    // ── Estandarte ────────────────────────────────────────────────────────────

    public CompoundTag flag() { return flag; }
    int flagId() { return flagId; }

    void setFlag(CompoundTag design) {
        if (flag.equals(design)) return;
        flag = design;
        flagId++;
    }

    // ── Guardar ───────────────────────────────────────────────────────────────

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("owner", owner);
        tag.putString("name", name);
        if (banner != null) tag.putLong("banner", banner.asLong());
        if (fire != null) tag.putLong("fire", fire.asLong());
        tag.putLongArray("lamps", lamps.stream().mapToLong(Long::longValue).toArray());
        tag.putLong("adDay", adDay);
        tag.putLong("inviteDay", inviteDay);
        tag.putInt("fame", fame);
        tag.putInt("missionsWon", missionsWon);
        tag.putLong("clock", clock);
        tag.putInt("jenny", jenny);
        tag.putInt("rebirths", rebirths);
        tag.putBoolean("unpaid", unpaid);
        tag.putBoolean("hungry", hungry);
        tag.putBoolean("mauro", hasMauro);
        tag.putInt("lastId", lastId);
        tag.putDouble("sold", sold);
        tag.put("members", list(members.stream().map(Member::save).toList()));
        tag.put("buildings", list(buildings.stream().map(Building::save).toList()));
        tag.put("board", list(board.stream().map(Candidate::save).toList()));
        tag.put("offers", list(offers.stream().map(Mission::save).toList()));
        tag.put("running", list(running.stream().map(Mission::save).toList()));
        tag.put("log", list(log.stream().map(Report::save).toList()));
        CompoundTag goods = new CompoundTag(), parts = new CompoundTag();
        ark.forEach((item, n) -> goods.putInt(key(item), n));
        partial.forEach((item, n) -> parts.putDouble(key(item), n));
        tag.put("ark", goods);
        tag.put("partial", parts);
        tag.putString("guests", String.join(",", guests.stream().map(t -> t.id).toList()));
        tag.putString("routes", String.join(",", routes));
        tag.put("flag", flag.copy());
        tag.putInt("flagId", flagId);
        return tag;
    }

    private static ListTag list(List<CompoundTag> all) {
        ListTag list = new ListTag();
        list.addAll(all);
        return list;
    }

    private static String key(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }

    private static Item item(String key) {
        ResourceLocation id = ResourceLocation.tryParse(key);
        return id == null ? Items.AIR : BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR);
    }

    public static Clan load(CompoundTag tag) {
        Clan c = new Clan(tag.getUUID("owner"), tag.getString("name"));
        if (tag.contains("banner")) c.banner = BlockPos.of(tag.getLong("banner"));
        if (tag.contains("fire")) c.fire = BlockPos.of(tag.getLong("fire"));
        for (long lamp : tag.getLongArray("lamps")) c.lamps.add(lamp);
        if (tag.contains("adDay")) c.adDay = tag.getLong("adDay");
        if (tag.contains("inviteDay")) c.inviteDay = tag.getLong("inviteDay");
        c.fame = tag.getInt("fame");
        c.missionsWon = tag.getInt("missionsWon");
        c.clock = tag.getLong("clock");
        c.jenny = tag.getInt("jenny");
        c.rebirths = tag.getInt("rebirths");
        c.unpaid = tag.getBoolean("unpaid");
        c.hungry = tag.getBoolean("hungry");
        c.hasMauro = tag.getBoolean("mauro");
        c.lastId = tag.getInt("lastId");
        c.sold = tag.getDouble("sold");
        for (Tag t : tag.getList("members", Tag.TAG_COMPOUND)) c.members.add(Member.load((CompoundTag) t));
        for (Tag t : tag.getList("buildings", Tag.TAG_COMPOUND)) {
            Building b = Building.load((CompoundTag) t);
            if (b != null) c.buildings.add(b);
        }
        for (Tag t : tag.getList("board", Tag.TAG_COMPOUND)) c.board.add(Candidate.load((CompoundTag) t));
        for (Tag t : tag.getList("offers", Tag.TAG_COMPOUND)) c.offers.add(Mission.load((CompoundTag) t));
        for (Tag t : tag.getList("running", Tag.TAG_COMPOUND)) c.running.add(Mission.load((CompoundTag) t));
        for (Tag t : tag.getList("log", Tag.TAG_COMPOUND)) c.log.addLast(Report.load((CompoundTag) t));
        CompoundTag goods = tag.getCompound("ark"), parts = tag.getCompound("partial");
        for (String k : goods.getAllKeys()) if (item(k) != Items.AIR) c.ark.put(item(k), goods.getInt(k));
        for (String k : parts.getAllKeys()) if (item(k) != Items.AIR) c.partial.put(item(k), parts.getDouble(k));
        for (String id : tag.getString("guests").split(",")) if (Teacher.byId(id) != null) c.guests.add(Teacher.byId(id));
        for (String id : tag.getString("routes").split(",")) if (!id.isEmpty()) c.routes.add(id);
        c.flag = tag.getCompound("flag");
        c.flagId = tag.getInt("flagId");
        return c;
    }
}
