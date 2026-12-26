package com.myhunterxh.nen.in;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.BossArena;
import com.myhunterxh.boss.fight.BossBrain;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModEffects;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.skills.SkillTree;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenCombat;
import com.myhunterxh.network.PrickPacket;
import com.myhunterxh.story.Tutorial;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * La punzada: lo que se nota cuando alguien te esconde algo. Suena, se abre un ojo en el borde de la pantalla por el lado del que
 * viene y desde ahí hay dos segundos para mirar o apartarse. Quien enciende el Gyo a tiempo deja abierto a quien lo engañaba.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Prick {

    /** Color de lo que se ha escondido. Solo se pinta a quien lo ve. */
    public static final int VEIL = 0xA45CFF;
    /** El mismo, para lo que ya ha visto: se le pinta aunque se le apague el Gyo. */
    public static final int SEEN = 0xA45DFF;

    private record Felt(LivingEntity from, long at) {}

    private static final Map<UUID, Felt> LAST = new HashMap<>();

    private Prick() {}

    /** ¿Podría destaparlo ahora mismo? Si no puede contestar, no se le esconde nada. */
    public static boolean canAnswer(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        if (Unseen.looks(p)) return true;
        return !NenCombat.isLockedOut(cap) && (SkillTree.EN.isUnlocked(cap) && cap.getCurrentAura() > 0 || SkillTree.GYO.isUnlocked(cap) && cap.getGyoCooldownTicks() <= 0);
    }

    /** Ticks desde la punzada hasta el golpe. La Percepción la adelanta. */
    public static int delay(ServerPlayer p) {
        NenConfig cfg = NenConfig.COMMON;
        return cfg.inPrickTicks.get() + Math.round(cfg.inPrickEarly.get() * HunterAttributes.frac(NenCapabilityProvider.get(p), HunterAttribute.PERCEPCION));
    }

    /** {@code from} le está escondiendo algo. Si ya lo ve, no hay nada que notar. */
    public static void warn(ServerPlayer p, LivingEntity from) {
        if (Unseen.looks(p)) return;
        LAST.put(p.getUUID(), new Felt(from, p.level().getGameTime()));
        nudge(p, from);
        Tutorial.once(p, "prick", "tutorial.myhunterxh.prick");
    }

    /** Solo la sensación: el sonido y el ojo por ese lado. */
    public static void nudge(ServerPlayer p, LivingEntity from) {
        PacketDistributor.sendToPlayer(p, new PrickPacket(from.getX(), from.getZ()));
        p.playNotifySound(ModSounds.PRICK.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    /** Tick de la última punzada que aún no ha contestado, o -1. */
    public static long felt(ServerPlayer p) {
        Felt felt = LAST.get(p.getUUID());
        return felt == null ? -1 : felt.at;
    }

    /** Ha encendido el Gyo o el En. */
    public static void looked(LivingEntity who) {
        if (!(who instanceof ServerPlayer p)) return;
        Felt felt = LAST.remove(p.getUUID());
        NenConfig cfg = NenConfig.COMMON;
        if (felt == null || !felt.from.isAlive() || p.level().getGameTime() - felt.at > cfg.inTimelyTicks.get()) return;
        BossBrain brain = BossArena.brainOf(felt.from);
        if (brain != null) brain.hush(cfg.inOpenTicks.get());
        else felt.from.addEffect(new MobEffectInstance(ModEffects.EXPOSED, cfg.inOpenTicks.get(), 1));
        p.displayClientMessage(Component.translatable("combat.myhunterxh.gyo_timely", felt.from.getDisplayName()), true);
        ModSounds.play(felt.from, ModSounds.VEIL_BREAK, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onLogout(final PlayerEvent.PlayerLoggedOutEvent event) { LAST.remove(event.getEntity().getUUID()); }
}
