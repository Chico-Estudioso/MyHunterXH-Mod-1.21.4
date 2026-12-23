package com.myhunterxh.island.training;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.dimension.island.IslandSite;
import com.myhunterxh.dimension.island.SitePlan;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.HunterAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Sierra · Fuerza: romper rocas de aura a puñetazos. Con Ren o Ryu entran bien; un Ko las parte de un golpe. */
final class QuarryTraining extends Training {

    private static final int HEIGHT = 2;
    private static final int REGROW = 80;
    /** Identificador de las grietas: negativo para no chocar con el de ninguna entidad. */
    private static final int CRACK_ID = -48_210;

    private final double[] health = new double[SitePlan.QUARRY_ROCKS];
    private final int[] regrowAt = new int[SitePlan.QUARRY_ROCKS];
    private int broken;
    private int lastHit = -100;

    QuarryTraining(ServerPlayer player, IslandSite site) {
        super(player, site);
    }

    @Override
    protected void begin() {
        fillAura();
        cap().setRenCooldownTicks(0);
        for (int i = 0; i < health.length; i++) grow(i);
    }

    private BlockPos base(int i) {
        int[] p = SitePlan.quarryRock(i);
        return at(p[0], 0, p[1]);
    }

    private void grow(int i) {
        health[i] = NenConfig.COMMON.quarryRockHealth.get();
        for (int y = 0; y < HEIGHT; y++) {
            level().setBlockAndUpdate(base(i).above(y), ModBlocks.AURA_ROCK.get().defaultBlockState());
        }
    }

    /** Un puñetazo a un bloque. True si era una roca de este entrenamiento. */
    boolean punch(BlockPos pos) {
        for (int i = 0; i < health.length; i++) {
            BlockPos base = base(i);
            if (health[i] <= 0 || pos.getX() != base.getX() || pos.getZ() != base.getZ()
                    || pos.getY() < base.getY() || pos.getY() >= base.getY() + HEIGHT) continue;
            hit(i, pos);
            return true;
        }
        return false;
    }

    private void hit(int i, BlockPos pos) {
        INenCapability cap = cap();
        // Cuenta propia: mantener pulsado el botón reinicia la carga del brazo de vanilla en cada tick.
        float arm = Math.min(1.0F, (ticks - lastHit) / player.getCurrentItemAttackStrengthDelay());
        lastHit = ticks;
        double damage = arm * arm * HunterAttributes.meleeMult(cap);
        if (cap.isKoArmed()) {
            com.myhunterxh.nen.technique.KoHandler.strike(player, cap);
            NenCapabilityProvider.sync(player);
            damage = health[i];
            sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4F);
        } else if (cap.getActiveTechnique() != NenTechnique.REN && cap.getActiveTechnique() != NenTechnique.RYU) {
            damage *= NenConfig.COMMON.quarryNoAura.get();
        }
        health[i] -= damage;
        var debris = new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.AURA_ROCK.get().defaultBlockState());
        show(debris, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, (int) (4 + 14 * arm), 0.35, 0.1);
        if (health[i] > 0) {
            sound(SoundEvents.AMETHYST_BLOCK_HIT, 0.7F + 0.5F * arm);
            crack(i, (int) (9 * (1 - health[i] / NenConfig.COMMON.quarryRockHealth.get())));
            return;
        }
        broken++;
        regrowAt[i] = ticks + REGROW;
        remove(i);
        sound(SoundEvents.AMETHYST_BLOCK_BREAK, 0.8F);
    }

    private void crack(int i, int stage) {
        for (int y = 0; y < HEIGHT; y++) level().destroyBlockProgress(CRACK_ID - i * HEIGHT - y, base(i).above(y), stage);
    }

    private void remove(int i) {
        crack(i, -1);
        for (int y = 0; y < HEIGHT; y++) {
            BlockPos pos = base(i).above(y);
            if (level().getBlockState(pos).is(ModBlocks.AURA_ROCK.get())) {
                level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    @Override
    protected boolean step() {
        for (int i = 0; i < health.length; i++) {
            if (health[i] <= 0 && ticks >= regrowAt[i]) grow(i);
        }
        return secondsLeft(NenConfig.COMMON.quarrySeconds.get()) == 0;
    }

    @Override
    protected void cleanup() {
        for (int i = 0; i < health.length; i++) remove(i);
    }

    @Override protected int score() { return broken; }
    @Override protected ModConfigSpec.IntValue[] marks() { return NenConfig.COMMON.quarryRocks; }

    @Override
    protected Component status() {
        return Component.translatable("training.myhunterxh.sierra.status", broken,
                secondsLeft(NenConfig.COMMON.quarrySeconds.get()));
    }

    @Override
    protected float progress() {
        return 1.0F - ticks / (NenConfig.COMMON.quarrySeconds.get() * 20.0F);
    }
}
