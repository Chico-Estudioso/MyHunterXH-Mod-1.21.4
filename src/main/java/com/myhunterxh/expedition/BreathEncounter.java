package com.myhunterxh.expedition;

import com.myhunterxh.boss.fight.CueArea;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.dimension.continent.ContinentSite;
import com.myhunterxh.dimension.continent.LairPlan;
import com.myhunterxh.dimension.continent.Realm;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.BossCuePacket;
import com.myhunterxh.network.WindPacket;
import com.myhunterxh.story.BlockKeeper;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * El Aliento de una Calamidad. No hay enemigo: se aguanta de pie, dentro del círculo de su guarida, hasta que vuelve a dormirse.
 * Cada una pide su técnica y castiga a su manera; las zonas del suelo son exactamente las que hacen daño ({@link CueArea}).
 */
public final class BreathEncounter extends StoryEncounter {

    private static final int DANGER = 0xFFFF5A3C, SAFE = 0xFF5CE08A, TRUE = 0xFF5FE0E8;
    /** Lo que se aplana en el centro mientras dura: la tarima del altar. */
    private static final int STAGE = 6;
    /** Recarga que como mucho le queda a la técnica que se pide aquí: el aire de una guarida está lleno de aura. */
    private static final int EASE = 50;
    /** Las veces que Zobae te levanta, y cuánto alarga la prueba cada una. */
    private static final int REVIVES = 4, REVIVE_TICKS = 160;
    /** Quieto: lo que se puede mover uno mientras suena la campana. */
    private static final double STILL = 0.4;
    /** La nana: ticks que se ve cada técnica, los que hay para devolverla y lo que dura una estrofa sin contar la serie. */
    private static final int SHOW = 22, REPLY = 56, VERSE = 290;

    private record Strike(CueArea area, int made, int at, float share, ParticleOptions dust) {}

    private final Realm realm;
    /** Le han devuelto su Aliento: más tiempo, más daño y todo el rato como al final. */
    private final boolean awake;
    private final Districts.Answer answer;
    private final int index;
    private final Vec3 middle;
    private final BlockKeeper ground;
    private final RandomSource random;
    private final List<Strike> strikes = new ArrayList<>();
    private int began = -1;
    private int goal;
    private boolean fallen;
    private int revived;
    // La técnica que está pidiendo ahora.
    private Districts.Answer asked;
    private int askedAt;
    private boolean still;
    private Vec3 stood = Vec3.ZERO;
    // El gas de Ai.
    private final List<CueArea> pockets = new ArrayList<>();
    private int gasAt = -1;
    private boolean seenPockets;
    // La postura que ha tiznado Tizne.
    private NenTechnique tarred = NenTechnique.NONE;
    // Los golpes de Numa que de momento solo se ven reflejados.
    private final List<Strike> mirrored = new ArrayList<>();
    // La estrofa de Nana: por dónde va, y la serie que está enseñando o esperando.
    private int verse;
    private Chant chant;
    private int chantAt;
    private int shown;

    BreathEncounter(ServerPlayer p, ContinentSite site, boolean awake) {
        super(p, new BlockPos(site.x, site.floor, site.z), "", BossEvent.BossBarColor.YELLOW);
        this.realm = site.realm;
        this.awake = awake;
        this.answer = Districts.answer(realm);
        this.index = Math.max(0, realm.order() - 2);
        this.middle = new Vec3(site.x + 0.5, site.floor, site.z + 0.5);
        this.ground = new BlockKeeper(level);
        this.random = level.getRandom();
        this.goal = (int) (NenConfig.COMMON.trialSeconds[index].get() * (awake ? NenConfig.COMMON.awakeTime.get() : 1.0)) * 20;
    }

    private Component name() { return awake ? Component.translatable("expedition.myhunterxh.awake", Component.translatable(key())) : Component.translatable(key()); }

    private String key() { return "calamity.myhunterxh." + realm.calamity; }

    public static Item breath(Realm realm) {
        return switch (realm) {
            case TIERRA_ROJA -> ModItems.CALAMITY_BREATH_BRION.get();
            case DUNAS -> ModItems.CALAMITY_BREATH_HELLBELL.get();
            case SELVA -> ModItems.CALAMITY_BREATH_AI.get();
            case GRIETA -> ModItems.CALAMITY_BREATH_PAP.get();
            case FRAGUAS -> ModItems.CALAMITY_BREATH_TIZNE.get();
            case MAR_COLGANTE -> ModItems.CALAMITY_BREATH_NUMA.get();
            case TIERRA_VIVA -> ModItems.CALAMITY_BREATH_NANA.get();
            default -> ModItems.CALAMITY_BREATH_ZOBAE.get();
        };
    }

    // ── Empezar y acabar ──────────────────────────────────────────────────────

    @Override
    protected boolean takesCompany() { return false; } // es cosa de una sola persona

    @Override
    protected void begin(ServerPlayer p) {
        barName(name());
        // La tarima se hunde y el altar, que no se rompe, se queda flotando encima.
        for (int x = -STAGE; x <= STAGE; x++) {
            for (int z = -STAGE; z <= STAGE; z++) {
                for (int y = 0; y < LairPlan.ALTAR_Y; y++) if (x * x + z * z <= STAGE * STAGE) ground.set(center.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }
        Expedition.title(p, name().copy().withColor(0xFFB35C), Component.translatable(awake ? "expedition.myhunterxh.awake.tag" : key() + ".tag"));
        sound(p, "block.end_portal_frame.fill", 2.0F, 0.5F);
        scene(p, opening(), () -> {
            began = ticks();
            StoryDialogue.play(p, List.of());
        });
    }

    private List<String> opening() {
        return switch (realm) {
            case TIERRA_ROJA -> List.of("§8§o(El suelo se aparta. Debajo no hay tierra: hay raíces, y todas apuntan hacia ti.)",
                    "§8[Objetivo] §fSal de lo que marca el suelo y pon §cRen§f cuando te lo pida. Lo débil se lo bebe.");
            case DUNAS -> List.of("§8§o(No hay campana a la vista. Aun así, el aire tiembla como si acabara de sonar.)",
                    "§8[Objetivo] §fCruza los anillos. Cuando toque, §fZetsu§f y §lquieto§r§f: oye el aura y oye los pasos.");
            case SELVA -> List.of("§8§o(Dejas de oír tu propia respiración.)",
                    "§8[Objetivo] §fEl gas lo llena todo menos unos huecos, y los huecos solo se ven con §bGyo§f.");
            case GRIETA -> List.of("§8§o(Algo muy grande se acurruca a tu alrededor. No aprieta. Todavía no.)",
                    "§8[Objetivo] §fTira de ti hacia el centro. No te dejes. Cuando te abrace, §6Ken§f.");
            case FRAGUAS -> List.of("§8§o(El martillo no para. Nunca ha parado. Sube otra vez, y esta vez te mira a ti.)",
                    "§8[Objetivo] §fPega de tres en tres. Y cada poco §6tizna la postura§f que llevas: §lcámbiala§r§f antes de que baje.");
            case MAR_COLGANTE -> List.of("§8§o(El agua no se mueve. Tú sí te mueves, y tu reflejo llega tarde.)",
                    "§8[Objetivo] §fLo que ves en el suelo es el §breflejo§f: el golpe cae §ljusto al otro lado§r§f del círculo. Con el §bEn§f ves también el de verdad.");
            case TIERRA_VIVA -> List.of("§8§o(Es una nana. La conoces. No sabes de qué, porque de ti tampoco se acuerda ya nadie que te la cantara.)",
                    "§8[Objetivo] §fEn el tiempo fuerte, §lquieto§r§f. Al final de cada estrofa te enseña una serie de técnicas: devuélvesela en el mismo orden.");
            default -> List.of("§8§o(Aquí no se muere nadie. Lo entiendes demasiado tarde.)",
                    "§8[Objetivo] §fPide una técnica distinta cada vez. Si caes te levanta, y vuelve a empezar a contar un poco más atrás.");
        };
    }

    @Override
    protected void cleanup() { ground.restore(); }

    @Override
    protected void onWin(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (awake) {
            PacketDistributor.sendToPlayer(p, BossCuePacket.CLEAR);
            burst(ParticleTypes.END_ROD, 160, 5);
            Offering.reward(p, cap, realm);
            return;
        }
        if (cap.expedition().hasBreath(realm)) return;
        cap.expedition().addBreath(realm);
        ItemStack breath = new ItemStack(breath(realm));
        if (!p.getInventory().add(breath)) p.drop(breath, false);
        PacketDistributor.sendToPlayer(p, BossCuePacket.CLEAR);
        burst(ParticleTypes.END_ROD, 160, 5);
        Expedition.freed(p, cap, realm);
        ActThree.onBreath(p, cap, realm);
    }

    @Override
    protected void onLose(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, BossCuePacket.CLEAR);
        if (!p.isAlive()) return;
        p.setHealth(Math.max(p.getHealth(), p.getMaxHealth() * 0.4F));
        Expedition.calm(p);
    }

    /** Nadie muere en una guarida: el Aliento te echa. */
    @Override
    protected boolean savesPlayer(ServerPlayer p) {
        fallen = true;
        return true;
    }

    @Override
    protected double radius() { return LairPlan.CLEAR + 3; }

    @Override
    protected int fleeSeconds() { return 4; }

    @Override
    protected int maxSeconds() { return goal / 20 + 60; }

    @Override
    protected float progress() { return began < 0 ? 1 : 1 - (ticks() - began) / (float) goal; }

    // ── Cada tick ─────────────────────────────────────────────────────────────

    @Override
    protected void tick(ServerPlayer p) {
        if (fallen && !stand(p)) return;
        if (began < 0) return;
        int t = ticks() - began;
        if (t >= goal) {
            win(p);
            return;
        }
        ease(p);
        if (t % 20 == 0) {
            int left = (goal - t) / 20;
            barName(Component.translatable("expedition.myhunterxh.endure", name(), String.format(java.util.Locale.ROOT, "%d:%02d", left / 60, left % 60)));
        }
        for (Strike s : List.copyOf(strikes)) if (ticks() >= s.at) land(p, s);
        judge(p);
        gas(p);
        reveal(p);
        boolean late = awake || t > goal / 2;
        switch (realm) {
            case TIERRA_ROJA -> brion(p, t, late);
            case DUNAS -> hellbell(p, t, late);
            case SELVA -> ai(p, t, late);
            case GRIETA -> pap(p, t, late);
            case FRAGUAS -> tizne(p, t, late);
            case MAR_COLGANTE -> numa(p, t, late);
            case TIERRA_VIVA -> nana(p, late);
            default -> zobae(p, t, late);
        }
    }

    /** Ha caído. Zobae lo levanta unas cuantas veces; los demás lo echan. */
    private boolean stand(ServerPlayer p) {
        fallen = false;
        if (realm != Realm.BLANCO || began < 0 || ++revived > REVIVES) {
            lose(p, "El Aliento te echa. Puedes volver a intentarlo.");
            return false;
        }
        p.setHealth(p.getMaxHealth() * 0.6F);
        goal += REVIVE_TICKS;
        sound(p, "item.totem.use", 0.7F, 0.6F);
        p.displayClientMessage(Component.translatable("expedition.myhunterxh.not_dead", REVIVES - revived), true);
        return true;
    }

    private void ease(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (cap.getGyoCooldownTicks() > EASE) cap.setGyoCooldownTicks(EASE);
        if (cap.getRenCooldownTicks() > EASE) cap.setRenCooldownTicks(EASE);
    }

    // ── Las cinco de dentro ───────────────────────────────────────────────────

    /** Raíces bajo los pies, radios de púas y la sed: sin Ren, bebe. */
    private void brion(ServerPlayer p, int t, boolean late) {
        if (t % 44 == 10) {
            mark(p, under(p, 2.4), 26, 0.5F, ParticleTypes.CRIMSON_SPORE);
            for (int i = 0; i < (late ? 5 : 3); i++) mark(p, somewhere(2.4), 30, 0.5F, ParticleTypes.CRIMSON_SPORE);
        }
        if (t % 200 == 100) spokes(p, late ? 6 : 4, ParticleTypes.CRIMSON_SPORE);
        if (t % 200 == 30) ask(p, answer, 46, false);
    }

    /** Anillos que salen del centro uno tras otro y, cada poco, el tañido: ni aura ni pasos. */
    private void hellbell(ServerPlayer p, int t, boolean late) {
        int c = t % 240;
        if (c == 10 || late && c == 75) rings(p, c == 75);
        if (c == 60) mark(p, under(p, 2.6), 24, 0.5F, ParticleTypes.SCULK_SOUL);
        if (c == 150) ask(p, answer, 54, true);
        if (c == 150 || c == 168 || c == 186) sound(p, "block.bell.use", 3.0F, 0.5F);
    }

    /** Todo es gas menos unos huecos. */
    private void ai(ServerPlayer p, int t, boolean late) {
        int c = t % 300;
        if (c == 20 || c == 120) {
            pockets.clear();
            for (int i = 0; i < (late ? 2 : 3); i++) pockets.add(somewhere(2.7));
            gasAt = ticks() + 74;
            seenPockets = false;
            sound(p, "block.fire.extinguish", 1.2F, 0.5F);
            p.displayClientMessage(Component.translatable("expedition.myhunterxh.gas", answer.label(NenCapabilityProvider.get(p))), true);
        }
        if (c >= 205 && t % 30 == 0) {
            mark(p, under(p, 2.4), 26, 0.5F, ParticleTypes.SPORE_BLOSSOM_AIR);
            if (late) mark(p, somewhere(2.8), 26, 0.5F, ParticleTypes.SPORE_BLOSSOM_AIR);
        }
    }

    /** Tira hacia el centro, que quema, y de vez en cuando abraza. */
    private void pap(ServerPlayer p, int t, boolean late) {
        Vec3 in = middle.subtract(p.position());
        double d = Math.hypot(in.x, in.z), push = late ? 0.042 : 0.032;
        if (d > 0.8) PacketDistributor.sendToPlayer(p, new WindPacket((float) (in.x / d * push), (float) (in.z / d * push)));
        CueArea maw = CueArea.circle(middle, 3.4);
        if (t % 100 == 0) PacketDistributor.sendToPlayer(p, new BossCuePacket(maw, 100, 0xFFB85CFF, true));
        if (t % 12 == 0 && maw.contains(p.position())) hurt(p, 0.3F);
        if (t % 3 == 0) level.sendParticles(ParticleTypes.PORTAL, middle.x, middle.y + 1, middle.z, 10, 2.4, 0.8, 2.4, 0.3);
        if (t % 36 == 8) {
            mark(p, under(p, 2.3), 26, 0.5F, ParticleTypes.WITCH);
            if (late) mark(p, somewhere(2.6), 26, 0.5F, ParticleTypes.WITCH);
        }
        if (t % 220 == 120) ask(p, answer, 48, false);
    }

    /** Un poco de todas, y cada vez otra técnica. */
    private void zobae(ServerPlayer p, int t, boolean late) {
        if (t % 100 == 15) {
            Districts.Answer[] all = {Districts.Answer.RYU, Districts.Answer.TEN, Districts.Answer.REN, Districts.Answer.ZETSU, Districts.Answer.KEN};
            Districts.Answer next = all[random.nextInt(all.length)];
            if (next == asked || next.isHeld(NenCapabilityProvider.get(p))) next = all[(next.ordinal() + 1 + random.nextInt(3)) % all.length];
            ask(p, next, 48, false);
        }
        if (t % 100 != 66) return;
        switch (random.nextInt(3)) {
            case 0 -> spokes(p, late ? 6 : 4, ParticleTypes.WHITE_ASH);
            case 1 -> rings(p, random.nextBoolean());
            default -> {
                mark(p, under(p, 2.6), 24, 0.5F, ParticleTypes.WHITE_ASH);
                for (int i = 0; i < (late ? 6 : 4); i++) mark(p, somewhere(2.6), 28, 0.5F, ParticleTypes.WHITE_ASH);
            }
        }
    }

    // ── Las tres de detrás de la muralla ──────────────────────────────────────

    /** Tres martillazos seguidos, chorros de metal y, cada poco, la postura tiznada: hay que cambiarla antes de que baje. */
    private void tizne(ServerPlayer p, int t, boolean late) {
        int c = t % 110;
        if (c == 8 || c == 22 || c == 36) {
            mark(p, under(p, c == 36 ? 3.4 : 2.4), 28, 0.5F, ParticleTypes.LAVA);
            if (late) mark(p, somewhere(2.6), 30, 0.5F, ParticleTypes.LAVA);
            sound(p, "block.chain.place", 1.6F, 0.5F);
        }
        if (t % 220 == 92) spokes(p, late ? 6 : 4, ParticleTypes.FLAME);
        if (t % 220 == 150) {
            tarred = NenCapabilityProvider.get(p).getActiveTechnique();
            level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY(0.5), p.getZ(), 50, 0.4, 0.8, 0.4, 0.02);
            ask(p, Districts.Answer.CHANGE, 52, false);
        }
    }

    /** Todo se ve al revés. A ratos hay que mirarla con el En, y a ratos que ella no te vea a ti. */
    private void numa(ServerPlayer p, int t, boolean late) {
        int c = t % 260;
        if (c % 52 == 8 && c != 112) { // la que caería a la vez que la mirada no sale
            reflect(p, under(p, 2.6), 38, 0.5F);
            for (int i = 0; i < (late ? 3 : 1); i++) reflect(p, somewhere(2.6), 42, 0.5F);
        }
        if (c == 30) ask(p, Districts.Answer.EN, 54, false);
        if (c == 120) {
            float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - middle.x), p.getZ() - middle.z));
            reflect(p, CueArea.cone(middle, yaw, LairPlan.CLEAR + 1, late ? 110 : 90), 50, 0.7F); // más ancha o más rápida, desde el borde no da tiempo a salir
            sound(p, "block.conduit.ambient", 2.0F, 0.6F);
        }
        if (c == 190) ask(p, Districts.Answer.ZETSU, 54, false);
    }

    /** Juguetes que caen, el tiempo fuerte en el que no hay que moverse y, al final de cada estrofa, una serie que devolver. */
    private void nana(ServerPlayer p, boolean late) {
        if (chant != null) {
            sing(p);
            return;
        }
        int c = verse++ % VERSE;
        if (c == 24 || c == 104 || c == 184) ask(p, Districts.Answer.PULSE, 48, true);
        if (c == 0 || c == 78 || c == 158) {
            mark(p, under(p, 2.4), 22, 0.5F, ParticleTypes.NOTE);
            for (int i = 0; i < (late ? 4 : 2); i++) mark(p, somewhere(2.6), 24, 0.5F, ParticleTypes.NOTE);
        }
        if (c != VERSE - 40) return;
        chant = Chant.of(late ? 4 : 3, random);
        chantAt = ticks();
        shown = 0;
    }

    /** La serie de Nana: primero la enseña y luego escucha. */
    private void sing(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Chant.ease(cap);
        int t = ticks() - chantAt;
        if (shown <= chant.size()) {
            if (t % SHOW != 0) return;
            if (shown < chant.size()) chant.show(p, shown);
            else {
                chant.begin(cap);
                chantAt = ticks();
                Expedition.flash(p, Component.translatable("expedition.myhunterxh.call.you").withColor(0xFFFFFF), Component.translatable("expedition.myhunterxh.call.same"));
            }
            shown++;
            return;
        }
        switch (t > REPLY ? Chant.Reply.WRONG : chant.hear(cap)) {
            case RIGHT -> {
                chant.echo(p);
                chantAt = ticks();
                p.displayClientMessage(Component.translatable("expedition.myhunterxh.call.right", chant.given(), chant.size()), true);
            }
            case DONE -> {
                chant.echo(p);
                chant = null;
                right(p);
            }
            case WRONG -> {
                chant = null;
                wrong(p, Component.translatable("expedition.myhunterxh.call.lost"));
            }
            default -> { }
        }
    }

    /** Un golpe de Numa: lo que se avisa es su reflejo, al otro lado del centro. */
    private void reflect(ServerPlayer p, CueArea area, int delay, float share) {
        Strike s = new Strike(area, ticks(), ticks() + delay, share, ParticleTypes.SPLASH);
        strikes.add(s);
        mirrored.add(s);
        PacketDistributor.sendToPlayer(p, new BossCuePacket(new CueArea(area.shape(), middle.x * 2 - area.x(), area.y(), middle.z * 2 - area.z(),
                Mth.wrapDegrees(area.yaw() + 180), area.a(), area.b()), delay, DANGER, false));
    }

    /** Con el En puesto se ve dónde van a caer de verdad los que queden. */
    private void reveal(ServerPlayer p) {
        if (mirrored.isEmpty() || !Districts.Answer.EN.isHeld(NenCapabilityProvider.get(p))) return;
        for (Strike s : mirrored) if (s.at > ticks()) PacketDistributor.sendToPlayer(p, new BossCuePacket(s.area, s.at - ticks(), TRUE, false));
        mirrored.clear();
    }

    // ── Para quien la mire desde fuera (la CI la juega entera) ────────────────

    /** Ha acabado la escena y ya se está aguantando. */
    public boolean hasBegun() { return began >= 0; }

    /** La técnica que está pidiendo, o null. */
    public Districts.Answer asking() {
        if (chant != null) return shown > chant.size() ? chant.next() : null;
        return askedAt > 0 ? asked : null;
    }

    /** Ahora mismo no hay que moverse. */
    public boolean wantsStillness() { return askedAt > 0 && still && askedAt - ticks() <= 14; }

    /** Cae gas y aún no se le ven los huecos. */
    public boolean isGasUnseen() { return gasAt >= 0 && !seenPockets; }

    /** ¿Dolería estar ahí? Solo cuenta lo que lleva a la vista al menos {@code react} ticks. */
    public boolean isDanger(Vec3 at, int react) {
        for (Strike s : strikes) if (s.made <= ticks() - react && s.area.contains(at)) return true;
        if (realm == Realm.GRIETA && at.distanceTo(middle) < 4) return true;
        return gasAt >= 0 && seenPockets && pockets.stream().noneMatch(h -> h.contains(at));
    }

    /** ¿Se puede andar {@code far} bloques en esa dirección sin que caiga nada encima por el camino? */
    public boolean isSafeWalk(Vec3 from, Vec3 step, double far, double run, int react) {
        for (Strike s : strikes) {
            if (s.made <= ticks() - react && s.area.contains(from.add(step.scale(Math.min(far, run * Math.max(0, s.at - ticks())))))) return false;
        }
        return true;
    }

    // ── Herramientas ──────────────────────────────────────────────────────────

    /** Avisa de una zona que recibirá un golpe dentro de {@code delay} ticks. */
    private void mark(ServerPlayer p, CueArea area, int delay, float share, ParticleOptions dust) {
        strikes.add(new Strike(area, ticks(), ticks() + delay, share, dust));
        PacketDistributor.sendToPlayer(p, new BossCuePacket(area, delay, DANGER, false));
    }

    private void land(ServerPlayer p, Strike s) {
        strikes.remove(s);
        mirrored.remove(s);
        CueArea a = s.area;
        if (realm == Realm.FRAGUAS && a.shape() == CueArea.Shape.CIRCLE) sound(p, "block.anvil.land", 1.0F, a.a() > 3 ? 0.4F : 0.6F);
        for (int i = 0; i < 26; i++) {
            Vec3 at = new Vec3(a.x() + (random.nextDouble() * 2 - 1) * LairPlan.CLEAR, a.y() + 0.2, a.z() + (random.nextDouble() * 2 - 1) * LairPlan.CLEAR);
            if (a.contains(at)) level.sendParticles(s.dust, at.x, at.y + 0.4, at.z, 6, 0.3, 0.5, 0.3, 0.06);
        }
        if (a.shape() == CueArea.Shape.CIRCLE) level.sendParticles(s.dust, a.x(), a.y() + 0.5, a.z(), 40, a.a() / 2, 0.6, a.a() / 2, 0.08);
        if (a.contains(p.position())) hurt(p, s.share);
    }

    private void hurt(ServerPlayer p, float share) {
        p.hurt(level.damageSources().magic(), p.getMaxHealth() * share * NenConfig.COMMON.trialDamage[index].get().floatValue()
                * (awake ? NenConfig.COMMON.awakeDamage.get().floatValue() : 1.0F));
    }

    private CueArea under(ServerPlayer p, double radius) { return CueArea.circle(new Vec3(p.getX(), middle.y, p.getZ()), radius); }

    private CueArea somewhere(double radius) {
        double a = random.nextDouble() * Math.PI * 2, d = 2.5 + random.nextDouble() * (LairPlan.CLEAR - 4.5);
        return CueArea.circle(middle.add(Math.cos(a) * d, 0, Math.sin(a) * d), radius);
    }

    private void spokes(ServerPlayer p, int count, ParticleOptions dust) {
        float turn = random.nextFloat() * 360;
        for (int i = 0; i < count; i++) mark(p, CueArea.line(middle, turn + i * 360.0F / count, LairPlan.CLEAR + 1, 2.4), 34, 0.7F, dust);
    }

    /** Cuatro anillos seguidos: hay que cruzar al hueco que deja el anterior. */
    private void rings(ServerPlayer p, boolean inwards) {
        for (int i = 0; i < 4; i++) {
            int k = inwards ? 3 - i : i;
            mark(p, CueArea.ring(middle, k * 3.6, k * 3.6 + 2.8), 26 + i * 10, 0.55F, ParticleTypes.SCULK_SOUL);
        }
        sound(p, "block.bell.resonate", 1.6F, 0.6F);
    }

    /** Pide una técnica: hay que tenerla puesta cuando se acabe el tiempo. {@code quiet}, además, sin moverse. */
    private void ask(ServerPlayer p, Districts.Answer what, int window, boolean quiet) {
        asked = what;
        askedAt = ticks() + window;
        still = quiet;
        if (!what.isTechnique()) {
            String key = "expedition.myhunterxh.ask." + what.name().toLowerCase(java.util.Locale.ROOT);
            Component held = tarred == NenTechnique.NONE ? Component.translatable("expedition.myhunterxh.ask.bare") : Component.translatable(tarred.getTranslationKey());
            Expedition.title(p, Component.translatable(key).withColor(0xFFE27A), Component.translatable(key + ".how", held));
            sound(p, "block.note_block.bell", 1.5F, 0.7F);
            return;
        }
        Component name = what.label(NenCapabilityProvider.get(p));
        Expedition.title(p, name.copy().withColor(0xFFE27A), Component.translatable(quiet ? "expedition.myhunterxh.ask.still" : "expedition.myhunterxh.ask"));
        sound(p, "block.note_block.bell", 1.5F, 0.7F);
    }

    private void judge(ServerPlayer p) {
        if (askedAt <= 0) return;
        if (ticks() == askedAt - 12) {
            stood = p.position();
            sound(p, "block.note_block.hat", 1.5F, 0.7F);
        }
        if (ticks() < askedAt) return;
        askedAt = 0;
        boolean held = isHeld(NenCapabilityProvider.get(p)), moved = still && stood.distanceTo(p.position()) > STILL;
        if (held && !moved) right(p);
        else wrong(p, Component.translatable(moved && held ? "expedition.myhunterxh.ask.moved" : asked == Districts.Answer.CHANGE ? "expedition.myhunterxh.ask.tarred"
                : "expedition.myhunterxh.ask.missed", asked.label(NenCapabilityProvider.get(p))));
    }

    private boolean isHeld(INenCapability cap) {
        NenTechnique now = cap.isNenActivated() ? cap.getActiveTechnique() : NenTechnique.NONE;
        return switch (asked) {
            case CHANGE -> now != NenTechnique.NONE && now != tarred;
            case PULSE -> true;
            default -> asked.isHeld(cap);
        };
    }

    private void right(ServerPlayer p) {
        sound(p, "block.amethyst_block.resonate", 1.2F, 1.3F);
        level.sendParticles(ParticleTypes.GLOW, p.getX(), p.getY(0.6), p.getZ(), 24, 0.4, 0.7, 0.4, 0.05);
    }

    private void wrong(ServerPlayer p, Component why) {
        p.displayClientMessage(why, true);
        sound(p, "entity.warden.sonic_boom", 0.9F, 0.7F);
        burst(ParticleTypes.SCULK_SOUL, 80, 4);
        hurt(p, 1);
    }

    /** Los huecos del gas solo se mandan a quien los mira con Gyo. Al acabar la cuenta, fuera de ellos no se respira. */
    private void gas(ServerPlayer p) {
        if (gasAt < 0) return;
        int left = gasAt - ticks();
        if (!seenPockets && left > 4 && Districts.Answer.GYO.isHeld(NenCapabilityProvider.get(p))) {
            seenPockets = true;
            for (CueArea hole : pockets) PacketDistributor.sendToPlayer(p, new BossCuePacket(hole, left, SAFE, true));
        }
        if (left % 4 == 0) level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, middle.x, middle.y + 1.5, middle.z, 40, LairPlan.CLEAR / 2.0, 1.2, LairPlan.CLEAR / 2.0, 0.02);
        if (left > 0) return;
        gasAt = -1;
        for (int i = 0; i < 60; i++) {
            CueArea at = somewhere(1);
            if (pockets.stream().noneMatch(h -> h.contains(new Vec3(at.x(), at.y(), at.z())))) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x(), at.y() + 0.6, at.z(), 2, 0.6, 0.5, 0.6, 0.01);
            }
        }
        if (pockets.stream().noneMatch(h -> h.contains(p.position()))) {
            hurt(p, 1);
            p.setAirSupply(0);
        } else sound(p, "block.amethyst_block.resonate", 1.2F, 1.3F);
    }

    private void burst(ParticleOptions dust, int count, double spread) { level.sendParticles(dust, middle.x, middle.y + 1.5, middle.z, count, spread, 1.2, spread, 0.08); }

    private void sound(ServerPlayer p, String id, float volume, float pitch) {
        level.playSound(null, p.blockPosition(), ModSounds.vanilla(id), SoundSource.HOSTILE, volume, pitch);
    }
}
