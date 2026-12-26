package com.myhunterxh.hunt;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.fight.ArenaGuard;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.entity.CarcassEntity;
import com.myhunterxh.happening.Happenings;
import com.myhunterxh.hunt.alpha.AlphaEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.FoeGrowth;
import com.myhunterxh.nen.technique.ZetsuHandler;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.story.Tutorial;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Sigue cada caza: quién dio el primer golpe, si le vieron venir, con qué se hirió a la presa y el cuerpo que deja. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class HuntEvents {

    /** Lo que dura la ventaja de haber salido de Zetsu: lanzar un Hatsu lo apaga antes de que llegue el golpe. */
    private static final int HIDDEN_TICKS = 40;
    /** Lo mismo, con Paso de sombra. */
    private static final int SHADOW_TICKS = 100;
    /** A esta distancia se cuentan los cuerpos que hay juntos. */
    private static final double CROWD = 24;

    private static final Map<Player, Long> HIDDEN = new WeakHashMap<>();

    private HuntEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(final PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        INenCapability cap = NenCapabilityProvider.getOrNull(p);
        if (cap != null && ZetsuHandler.isSuppressed(cap) || p.hasEffect(ModEffects.TRUE_INVISIBILITY)) {
            HIDDEN.put(p, p.level().getGameTime());
        }
    }

    /** Esa presa no sabe que va a por ella: sale de Zetsu y no la estaba persiguiendo. */
    static boolean unseen(ServerPlayer p, LivingEntity prey) {
        Long when = HIDDEN.get(p);
        return when != null && p.level().getGameTime() - when <= (Trick.has(p, Trick.SOMBRA) ? SHADOW_TICKS : HIDDEN_TICKS) && !(prey instanceof Mob m && m.getTarget() == p);
    }

    /** Antes que nadie toque el golpe: aquí todavía se sabe si es el primero. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFirstBlow(final LivingIncomingDamageEvent event) {
        LivingEntity prey = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || prey == p || prey instanceof Player) return;
        // Si se ha recuperado del todo, la caza empieza de nuevo: es de quien la hiera ahora.
        if (Wounds.isOpen(prey) && prey.getHealth() < prey.getMaxHealth() || PreyBook.of(prey) == null) return;
        boolean unseen = unseen(p, prey);
        Wounds.open(prey, p, unseen);
        if (unseen) event.setAmount(event.getAmount() * Instincts.firstBlow(p));
    }

    @SubscribeEvent
    public static void onHurt(final LivingDamageEvent.Post event) {
        LivingEntity prey = event.getEntity();
        if (prey.level().isClientSide() || prey instanceof Player || !Wounds.isOpen(prey)) return;
        Wounds.add(prey, event.getSource(), event.getNewDamage());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(final LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel world) || !Wounds.isOpen(dead)) return;
        Prey prey = PreyBook.of(dead);
        if (prey == null || leavesNothing(dead)) return;
        // Es de quien la marcó, la remate quien la remate. Si no está por aquí, como si no estuviera marcada.
        UUID by = Marks.owner(dead), first = Wounds.hunter(dead);
        if (by != null && world.getPlayerByUUID(by) instanceof ServerPlayer hunter) leaveBody(world, dead, prey, hunter);
        else if (first != null && world.getPlayerByUUID(first) instanceof ServerPlayer hunter) {
            if (!Marks.needsMark(dead, prey)) leaveBody(world, dead, prey, hunter);
            else if (Marks.hasGyo(hunter)) Tutorial.once(hunter, "hunt_mark_gyo", "tutorial.myhunterxh.hunt_mark_gyo");
            else Tutorial.once(hunter, "hunt_mark", "tutorial.myhunterxh.hunt_mark");
        }
    }

    /** Lo que nunca deja cuerpo: las crías, la gente sin Nen, lo que es de la historia y lo que cae en una arena. */
    public static boolean leavesNothing(LivingEntity e) {
        Prey prey = PreyBook.of(e);
        return prey == null || e.isBaby() || StoryEncounters.belongsToStory(e)
                || e.level() instanceof ServerLevel world && ArenaGuard.inRoom(world, e.getX(), e.getY(), e.getZ())
                || prey.kind() == Prey.Kind.PERSON && !NenCapabilityProvider.get(e).isNenUnlocked();
    }

    private static void leaveBody(ServerLevel world, LivingEntity dead, Prey prey, ServerPlayer hunter) {
        if (!makeRoom(world, dead, prey)) return;
        Vec3 at = dead.position();
        int wait = 20;
        if (dead instanceof EnderDragon) { // cae deshaciéndose en el aire: su cuerpo aparece junto al portal
            BlockPos ground = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(9, 64, 0));
            at = Vec3.atBottomCenterOf(ground);
            wait = 220;
        }
        CarcassEntity.leave(world, dead, prey, levelOf(dead, prey), hunter, at, wait);
        Tutorial.once(hunter, "hunt_body", "§a[Gon] §f¡Buena caza! Acércate con un §eCuchillo de Caza§f y haz clic derecho en el cuerpo. Cada parte se intenta "
                + "§euna sola vez§f, y cómo hayas vencido a la presa cuenta.");
    }

    /**
     * Una granja de monstruos no puede llenar el mundo: con el sitio lleno se va el cuerpo que menos vale y, entre iguales, el más viejo.
     * Los que ya se están despiezando no se tocan. False si el que menos vale es el nuevo: ese no se queda.
     */
    private static boolean makeRoom(ServerLevel world, LivingEntity dead, Prey prey) {
        List<CarcassEntity> bodies = world.getEntitiesOfClass(CarcassEntity.class, dead.getBoundingBox().inflate(CROWD));
        if (bodies.size() < NenConfig.COMMON.huntMaxBodies.get()) return true;
        CarcassEntity least = bodies.stream().filter(b -> !b.isStarted() && b.prey() != null)
                .min(Comparator.comparing((CarcassEntity b) -> b.prey().kind()).thenComparingInt(CarcassEntity::secondsLeft)).orElse(null);
        if (least == null || least.prey().kind().compareTo(prey.kind()) > 0) return false;
        least.discard();
        return true;
    }

    /** El nivel con el que ha peleado: decide el techo de sus piezas. */
    public static int levelOf(LivingEntity dead, Prey prey) {
        if (dead instanceof AlphaEntity alpha) return alpha.alphaLevel();
        if (prey.kind() == Prey.Kind.PERSON) return Math.max(prey.level(), FoeGrowth.level(dead));
        return Math.max(prey.level(), Happenings.giantLevel(dead));
    }
}
