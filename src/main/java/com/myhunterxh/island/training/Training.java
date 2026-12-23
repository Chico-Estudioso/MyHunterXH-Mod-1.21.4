package com.myhunterxh.island.training;

import com.myhunterxh.dimension.Porpora;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Un entrenamiento de zona en marcha, con un jugador. Empieza con una cuenta atrás, avanza por ticks y acaba con una
 * marca. No hace daño: si sale mal, se repite. {@link Trainings} lo crea, lo vigila y reparte los premios.
 */
public abstract class Training {

    /** Se cancela al alejarse más de esto del campo. */
    protected static final int LEASH = 160;

    final ServerPlayer player;
    final IslandSite site;
    final ServerBossEvent bar;
    private final float auraBefore;
    private int countdown = 60;
    /** Ticks desde la salida. */
    protected int ticks;
    private boolean begun;

    protected Training(ServerPlayer player, IslandSite site) {
        this.player = player;
        this.site = site;
        INenCapability cap = cap();
        this.auraBefore = cap.getCurrentAura();
        this.bar = new ServerBossEvent(title(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
        bar.addPlayer(player);
    }

    // ── Lo que define cada entrenamiento ──────────────────────────────────────

    /** Al acabar la cuenta atrás. */
    protected void begin() {}

    /** Un tick. Devuelve true al terminar. */
    protected abstract boolean step();

    /** Marca conseguida, en la unidad de {@link #marks()}. */
    protected abstract int score();

    /** Lo que hay que conseguir para bronce, plata y oro. */
    protected abstract ModConfigSpec.IntValue[] marks();

    /** True si una marca más baja es mejor. */
    protected boolean lowerIsBetter() { return false; }

    /** Texto y relleno (de 0 a 1) de la barra. */
    protected abstract Component status();
    protected abstract float progress();

    /** Quita lo que haya puesto en el mundo. Se llama siempre, también al cancelar. */
    protected void cleanup() {}

    // ── Motor ─────────────────────────────────────────────────────────────────

    /** True cuando ha terminado. */
    final boolean tick() {
        if (countdown > 0) {
            if (countdown % 20 == 0) {
                player.displayClientMessage(Component.literal("§6§l" + countdown / 20), true);
                sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F);
            }
            if (--countdown > 0) return false;
        }
        if (!begun) {
            begun = true;
            player.displayClientMessage(Component.translatable("training.myhunterxh.go"), true);
            sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), 1.4F);
            begin();
        }
        ticks++;
        boolean done = step();
        if (ticks % 5 == 0) {
            bar.setName(status());
            bar.setProgress(Math.max(0.0F, Math.min(1.0F, progress())));
        }
        return done;
    }

    /** 0 nada, 1 bronce, 2 plata, 3 oro. */
    final int grade() {
        ModConfigSpec.IntValue[] marks = marks();
        for (int g = 3; g >= 1; g--) {
            int need = marks[g - 1].get();
            if (lowerIsBetter() ? score() <= need : score() >= need) return g;
        }
        return 0;
    }

    final void close() {
        cleanup();
        bar.removeAllPlayers();
        // Se entrena con el aura que haga falta, pero no sirve para recargarla gratis.
        INenCapability cap = cap();
        cap.setCurrentAura(Math.min(auraBefore, cap.getMaxAura()));
        NenCapabilityProvider.sync(player);
    }

    boolean lost() {
        return !player.isAlive() || player.hasDisconnected() || !Porpora.isInside(player)
                || site.distance(player.getX(), player.getZ()) > LEASH;
    }

    private Component title() {
        return Component.translatable("training.myhunterxh." + site.zone.id);
    }

    // ── Ayudas ────────────────────────────────────────────────────────────────

    protected final INenCapability cap() {
        return NenCapabilityProvider.get(player);
    }

    /** El nivel de la isla, aunque el jugador ya se haya ido. */
    protected final ServerLevel level() {
        return player.server.getLevel(Porpora.DIM);
    }

    protected final BlockPos at(int x, int y, int z) {
        return new BlockPos(site.x + x, site.floor + y, site.z + z);
    }

    protected final Vec3 center() {
        return new Vec3(site.x + 0.5, site.floor, site.z + 0.5);
    }

    protected final double fromCenter() {
        return Math.hypot(player.getX() - site.x - 0.5, player.getZ() - site.z - 0.5);
    }

    protected final int secondsLeft(int total) {
        return Math.max(0, total - ticks / 20);
    }

    protected final void sound(SoundEvent sound, float pitch) {
        player.playNotifySound(sound, SoundSource.PLAYERS, 0.8F, pitch);
    }

    /** Partículas que se ven desde lejos, solo para quien entrena. */
    protected final void show(ParticleOptions particle, double x, double y, double z, int count, double spread, double speed) {
        level().sendParticles(player, particle, true, true, x, y, z, count, spread, spread, spread, speed);
    }

    /** Deja el aura llena para empezar en igualdad. */
    protected final void fillAura() {
        INenCapability cap = cap();
        cap.setCurrentAura(cap.getMaxAura());
        NenCapabilityProvider.sync(player);
    }
}
