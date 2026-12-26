package com.myhunterxh.hunt;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.items.HuntKnifeItem;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.network.PreyMarkPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * La marca de caza: un animal o un monstruo corriente solo deja su cuerpo si alguien lo ha marcado antes. Se marca aguantándole la
 * mirada con Gyo hasta que se cierra el círculo y, mientras no se tiene, con el cuchillo. No es un efecto: va apuntada en la propia criatura y
 * solo la ve quien la puso.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Marks {

    private static final String KEY = "HuntMark";
    /** Cada cuánto se mira a quién tiene delante. */
    private static final int EVERY = 4;
    /** Hasta dónde se marca, y lo que se puede fallar con la mira: para empezar hay que apuntarle; para seguir, basta con no perderla. */
    private static final double RANGE = 24, STRICT = 0.15, LOOSE = 0.7;

    private record Look(LivingEntity at, long since) {}

    private static final Map<UUID, Look> LOOKING = new HashMap<>();
    /** Las de cada cual, de la más vieja a la más nueva. */
    private static final Map<UUID, List<LivingEntity>> MARKED = new HashMap<>();

    private Marks() {}

    // ── De quién es ───────────────────────────────────────────────────────────

    /** Las alfas, los colosos, las personas con Nen y las presas enormes dejan su cuerpo siempre: ahí nadie caza sin querer. */
    public static boolean needsMark(LivingEntity e, Prey prey) {
        return prey.kind() == Prey.Kind.MINOR && Happenings.giantLevel(e) == 0 && NenConfig.COMMON.huntNeedsMark.get();
    }

    /** Quien la tiene marcada, o null. */
    public static @Nullable UUID owner(LivingEntity prey) {
        CompoundTag tag = prey.getPersistentData().getCompound(KEY);
        return tag.hasUUID("hunter") && prey.level().getGameTime() < tag.getLong("until") ? tag.getUUID("hunter") : null;
    }

    public static boolean isMine(Player p, LivingEntity prey) { return p.getUUID().equals(owner(prey)); }

    /** Por qué no puede marcarla, o null si puede. Vacío: no es algo que se cace, y no hay nada que decir. */
    private static @Nullable String refusal(ServerPlayer p, LivingEntity e) {
        Prey prey = PreyBook.of(e);
        if (prey == null || !e.isAlive()) return "";
        if (isMine(p, e)) return "already";
        if (e.isBaby()) return "baby";
        if (e instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return "pet";
        if (HuntEvents.leavesNothing(e)) return "";
        if (!needsMark(e, prey)) return "no_need";
        // Ni la marca ni la pelea de otra persona se quitan.
        return owner(e) != null || Wounds.isOpen(e) && e.getHealth() < e.getMaxHealth() && !p.getUUID().equals(Wounds.hunter(e)) ? "taken" : null;
    }

    // ── Con el Gyo ────────────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onPlayerTick(final PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && p.tickCount % EVERY == 0) look(p);
    }

    /** Con el Gyo encendido, mira a quién tiene en la mira. Si se le aguanta la mirada, se cierra el círculo y queda marcada; si se aparta, vuelta a empezar. */
    public static void look(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        Look was = LOOKING.get(p.getUUID());
        LivingEntity at = null;
        if (cap != null && cap.getGyoActiveTicks() > 0) {
            // Mientras siga delante, no se cambia de presa: en un rebaño, si no, no se acabaría de marcar ninguna.
            if (was != null) at = aimed(p, cap, e -> e == was.at && refusal(p, e) == null, LOOSE);
            if (at == null) at = aimed(p, cap, e -> refusal(p, e) == null, STRICT);
        }
        long now = p.level().getGameTime();
        int ticks = NenConfig.COMMON.huntMarkLook.get();
        if (at == null || was == null || was.at != at) {
            if (was != null) {
                LOOKING.remove(p.getUUID());
                PacketDistributor.sendToPlayer(p, new PreyMarkPacket(was.at.getId(), 0, false));
            }
            if (at == null) return;
            LOOKING.put(p.getUUID(), new Look(at, now));
            PacketDistributor.sendToPlayer(p, new PreyMarkPacket(at.getId(), ticks, false));
        } else if (now - was.since >= ticks) {
            LOOKING.remove(p.getUUID());
            int herd = herd(p, cap, at);
            mark(p, at);
            say(p, at, 1 + herd);
        }
    }

    /** La que está justo en la mira, o a esa distancia de ella. Null si no hay ninguna. */
    private static @Nullable LivingEntity aimed(ServerPlayer p, INenCapability cap, Predicate<LivingEntity> which, double miss) {
        double range = RANGE * HunterAttributes.perceptionMult(cap);
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(2),
                        e -> e != p && which.test(e) && (e.getBoundingBox().inflate(miss).contains(eye) || e.getBoundingBox().inflate(miss).clip(eye, end).isPresent()))
                .stream().filter(p::hasLineOfSight).min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }

    /** Marca de manada: también las de su especie que tenga cerca, si caben. Agachándose, solo la que se mira. Devuelve cuántas. */
    private static int herd(ServerPlayer p, INenCapability cap, LivingEntity first) {
        if (!cap.hunt().knows(Trick.MANADA) || p.isCrouching()) return 0;
        int room = NenConfig.COMMON.huntMarkMax.get() - 1 - of(p).size();
        List<LivingEntity> more = p.serverLevel().getEntitiesOfClass(LivingEntity.class, first.getBoundingBox().inflate(NenConfig.COMMON.huntMarkHerd.get()),
                        e -> e != first && e.getType() == first.getType() && refusal(p, e) == null)
                .stream().sorted(Comparator.comparingDouble(first::distanceToSqr)).limit(Math.max(0, room)).toList();
        more.forEach(e -> mark(p, e));
        return more.size();
    }

    // ── Con el cuchillo ───────────────────────────────────────────────────────

    /** Clic derecho con el cuchillo en un animal vivo. Con el Gyo ya no hace falta: se ve mejor con los ojos. */
    public static void withKnife(ServerPlayer p, LivingEntity e) {
        Harvest.Tool tool = Harvest.tool(p);
        if (tool == null || !(tool.stack().getItem() instanceof HuntKnifeItem)) return;
        String no = refusal(p, e);
        if (no == null && hasGyo(p)) no = "use_gyo";
        if (no == null) {
            mark(p, e);
            say(p, e, 1);
        } else if (!no.isEmpty()) {
            p.displayClientMessage(no.equals("use_gyo") ? tr(no, Component.keybind("key.myhunterxh.gyo")) : tr(no), true);
        }
    }

    public static boolean hasGyo(Player p) {
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        return cap != null && SkillTree.GYO.isUnlocked(cap);
    }

    /** Lo que se gasta un cuchillo al sacar la parte número {@code n} de {@code parts}: sin el Gyo se corta a ciegas y solo da para unas pocas presas. */
    static int wear(Player p, int n, int parts) {
        int each = HuntKnifeItem.PLAIN_USES / NenConfig.COMMON.huntKnifePreys.get();
        return hasGyo(p) ? 1 : Math.max(1, each * n / parts - each * (n - 1) / parts);
    }

    // ── Poner y quitar ────────────────────────────────────────────────────────

    /** Las marcas vivas de alguien. */
    public static List<LivingEntity> of(Player p) {
        List<LivingEntity> mine = MARKED.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        mine.removeIf(e -> e.isRemoved() || !e.isAlive() || !isMine(p, e));
        return mine;
    }

    /** La marca. Si ya tiene tantas como puede, se le va la más vieja. */
    public static void mark(ServerPlayer p, LivingEntity prey) {
        int ticks = NenConfig.COMMON.huntMarkSeconds.get() * 20;
        List<LivingEntity> mine = of(p);
        while (mine.size() >= NenConfig.COMMON.huntMarkMax.get()) {
            LivingEntity old = mine.removeFirst();
            old.getPersistentData().remove(KEY);
            PacketDistributor.sendToPlayer(p, new PreyMarkPacket(old.getId(), 0, true));
        }
        CompoundTag tag = new CompoundTag();
        tag.putUUID("hunter", p.getUUID());
        tag.putLong("until", prey.level().getGameTime() + ticks);
        prey.getPersistentData().put(KEY, tag);
        mine.add(prey);
        PacketDistributor.sendToPlayer(p, new PreyMarkPacket(prey.getId(), ticks, true));
    }

    private static void say(ServerPlayer p, LivingEntity prey, int many) {
        Component name = prey.getType().getDescription();
        p.displayClientMessage(many > 1 ? tr("done_herd", name, many) : tr("done", name), true);
        p.playNotifySound(SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0F, 1.5F);
    }

    private static Component tr(String key, Object... args) { return Component.translatable("hunt.myhunterxh.mark." + key, args); }

    /** Al volver a tenerla a la vista: quien se aleja o sale de la partida no pierde sus marcas. */
    @SubscribeEvent
    public static void onSeen(final PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof LivingEntity prey) || !(event.getEntity() instanceof ServerPlayer p) || !isMine(p, prey)) return;
        long left = prey.getPersistentData().getCompound(KEY).getLong("until") - prey.level().getGameTime();
        PacketDistributor.sendToPlayer(p, new PreyMarkPacket(prey.getId(), (int) left, true));
        if (!of(p).contains(prey)) of(p).add(prey);
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) {
        LOOKING.remove(event.getEntity().getUUID());
        MARKED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopping(final ServerStoppingEvent event) {
        LOOKING.clear();
        MARKED.clear();
    }
}
