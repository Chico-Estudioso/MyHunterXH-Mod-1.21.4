package com.myhunterxh.story.underworld;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Capítulo 7: el taller donde se saca el aura. Mientras quede una máquina en pie, El Sangrador se cura y casi no
 * recibe daño; si se acaba el tiempo con alguna funcionando, se pierde. Cada máquina rota te devuelve aura.
 */
final class WorkshopEncounter extends UnderworldEncounter {

    private static final double MACHINE_DISTANCE = 4.3;
    /** Parte del aura máxima que recuperas al romper una máquina. */
    private static final float AURA_BACK = 0.2F;

    private final List<BlockPos> machines = new ArrayList<>();
    private WorldNpcEntity sangrador;
    private int fightTicks = -1;

    WorkshopEncounter(ServerPlayer p, BlockPos center) {
        super(p, center, UnderworldChapter.TALLER, "El taller", BossEvent.BossBarColor.RED);
    }

    @Override
    protected void begin(ServerPlayer p) {
        int count = NenConfig.COMMON.workshopMachines.get();
        for (int i = 0; i < count; i++) {
            BlockPos spot = StoryPlaces.freeSpot(level, ModWorldNpcs.CARMESI_PURPURA.get(),
                    StoryPlaces.around(center, 45 + i * 360.0 / count, MACHINE_DISTANCE), null);
            if (spot == null || machines.contains(spot) || !level.getBlockState(spot).canBeReplaced()) continue;
            level.setBlockAndUpdate(spot, ModBlocks.AURA_EXTRACTOR.get().defaultBlockState());
            machines.add(spot);
        }
        sangrador = foe(p, ModWorldNpcs.CARMESI_SANGRADOR.get(), center, "§5El Sangrador");
        if (sangrador == null) {
            lose(p, "");
            return;
        }
        freeze(sangrador, true);
        scene(p, Retold.of(p, "taller", List.of(
                Voices.scene("Máquinas que respiran. En cada una, un frasco lleno de algo que brilla."),
                Voices.sangrador("No toques nada. Cada frasco es una persona, y están etiquetadas."),
                Voices.corredor("Mientras esas máquinas funcionen, lo que le quites se lo devuelven. ¡Rómpelas!"))), () -> {
            freeze(sangrador, false);
            ring(p, ModWorldNpcs.CARMESI_PURPURA.get(), center, MACHINE_DISTANCE, 0, 2);
            fightTicks = 0;
        });
    }

    @Override
    protected void tick(ServerPlayer p) {
        checkMachines(p);
        if (fightTicks < 0) return;
        fightTicks++;
        if (machines.isEmpty()) {
            title("§5El Sangrador");
            if (!sangrador.isAlive()) win(p);
            return;
        }
        int left = NenConfig.COMMON.workshopSeconds.get() - fightTicks / 20;
        if (left <= 0) {
            lose(p, "Se acabó el tiempo: han vaciado el taller y se han llevado los frascos. Puedes volver a intentarlo.");
            return;
        }
        title("El taller · Máquinas: " + machines.size() + " · " + left / 60 + ":" + (left % 60 < 10 ? "0" : "") + left % 60);
        if (fightTicks % 20 == 0 && sangrador.isAlive()) {
            sangrador.heal(sangrador.getMaxHealth() * NenConfig.COMMON.workshopHeal.get().floatValue());
            for (BlockPos m : machines) beam(Vec3.atCenterOf(m), sangrador.position().add(0, 1.2, 0));
        }
    }

    /** Las máquinas se dan por rotas cuando su bloque ya no está, se rompa como se rompa. */
    private void checkMachines(ServerPlayer p) {
        for (BlockPos m : List.copyOf(machines)) {
            if (level.getBlockState(m).is(ModBlocks.AURA_EXTRACTOR.get())) continue;
            machines.remove(m);
            Vec3 at = Vec3.atCenterOf(m);
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 25, 0.3, 0.4, 0.3, 0.08);
            for (ServerPlayer each : everyone(p)) {
                INenCapability cap = NenCapabilityProvider.get(each);
                cap.addAura(cap.getMaxAura() * AURA_BACK);
                NenCapabilityProvider.sync(each);
                each.displayClientMessage(Component.literal(machines.isEmpty()
                        ? "§a¡Todas rotas! El Sangrador se ha quedado sin ayuda"
                        : "§bEl aura robada vuelve a ti §7· quedan " + machines.size()), true);
            }
        }
    }

    private void beam(Vec3 from, Vec3 to) {
        for (int i = 1; i < 8; i++) {
            Vec3 at = from.lerp(to, i / 8.0);
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
    }

    @Override
    protected float damageToFoe(WorldNpcEntity foe, DamageSource source, float amount) {
        return foe == sangrador && !machines.isEmpty()
                ? amount * NenConfig.COMMON.workshopTaken.get().floatValue() : amount;
    }

    @Override
    protected float progress() {
        return sangrador == null ? 1.0F : sangrador.getHealth() / sangrador.getMaxHealth();
    }

    @Override
    protected void cleanup() {
        for (BlockPos m : machines) {
            if (level.getBlockState(m).is(ModBlocks.AURA_EXTRACTOR.get())) {
                level.setBlockAndUpdate(m, Blocks.AIR.defaultBlockState());
            }
        }
    }

    @Override
    protected void onWin(ServerPlayer p) {
        UnderworldStory.complete(p, UnderworldChapter.TALLER, Retold.of(p, "taller_fin", List.of(
                Voices.sangrador("Ella vendrá a por el Ojo... En la subasta... No llegaréis a pujar..."),
                Voices.corredor("Entre los papeles hay una fórmula para la Mesa de Alquimia. Ellos la usaban con personas; "
                        + "tú, con viales."),
                Voices.corredor("Y ya sabemos dónde venden el Ojo de Aura. Ponte algo elegante y llámame."))));
    }
}
