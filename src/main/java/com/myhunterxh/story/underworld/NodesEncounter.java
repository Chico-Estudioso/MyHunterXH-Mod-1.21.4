package com.myhunterxh.story.underworld;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.system.AuraEye;
import com.myhunterxh.story.StoryDialogue;
import com.myhunterxh.story.StoryEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.List;

/**
 * Capítulo 9: una oleada que no se puede ganar sin el talismán. Hasta que abres los nodos casi no les haces daño, y
 * el golpe que te mataría te deja con un hilo de vida. Enseña a usar el Ojo de Aura usándolo.
 */
final class NodesEncounter extends StoryEncounter {

    private static final double SPAWN_DISTANCE = 9.0;
    /** Si no se le ocurre usarlo, se lo dicen al cabo de este tiempo o al bajar de media vida. */
    private static final int HINT_AFTER = 300;

    private boolean opened;
    private boolean hinted;
    private int fightTicks = -1;

    NodesEncounter(ServerPlayer p, BlockPos center) {
        super(p, center, "Nodos abiertos", BossEvent.BossBarColor.WHITE);
    }

    @Override
    protected void begin(ServerPlayer p) {
        UnderworldStory.giveWanted(p);
        AuraEye.reset(p, NenCapabilityProvider.get(p)); // que ningún reposo anterior lo deje sin salida
        scene(p, Retold.of(p, "nodos", List.of(
                Voices.corredor("Cuelga. Cuelga y corre, vienen a por el... ya están ahí."),
                Voices.scene("Seis capas púrpura. Ninguna tiene prisa."))), () -> {
            ring(p, ModWorldNpcs.CARMESI_PURPURA.get(), p.blockPosition(), SPAWN_DISTANCE, 0, 3);
            ring(p, ModWorldNpcs.CARMESI_VERDUGO.get(), p.blockPosition(), SPAWN_DISTANCE, 60, 2);
            ring(p, ModWorldNpcs.FORZADO.get(), p.blockPosition(), SPAWN_DISTANCE, 180, 1);
            fightTicks = 0;
        });
    }

    @Override
    protected void tick(ServerPlayer p) {
        if (fightTicks < 0) return;
        fightTicks++;
        if (!opened && AuraEye.isOpen(NenCapabilityProvider.get(p))) breakThrough(p);
        if (!opened && !hinted && (fightTicks > HINT_AFTER || p.getHealth() < p.getMaxHealth() / 2)) hint(p);
        if (!opened && fightTicks % 10 == 0) {
            for (WorldNpcEntity foe : foes()) {
                if (foe.isAlive()) level.sendParticles(ParticleTypes.WITCH, foe.getX(), foe.getY(0.6), foe.getZ(), 4, 0.3, 0.6, 0.3, 0);
            }
        }
        if (foesLeft() == 0) win(p);
    }

    private void hint(ServerPlayer p) {
        hinted = true;
        StoryDialogue.play(p, Retold.of(p, "nodos_pista", List.of(
                Voices.kurapika("¡Ni se te ocurra! ¡No sabes lo que te va a costar!"),
                Voices.corredor("Sabe lo que le va a costar no hacerlo. Úsalo."),
                "§8[Objetivo] §fSostén el §cOjo de Aura§f y haz clic derecho.")));
    }

    private void breakThrough(ServerPlayer p) {
        opened = true;
        p.setHealth(p.getMaxHealth());
        title("§cNodos abiertos");
        color(BossEvent.BossBarColor.RED);
        for (WorldNpcEntity foe : foes()) {
            if (!foe.isAlive()) continue;
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, foe.getX(), foe.getY(0.6), foe.getZ(), 30, 0.4, 0.8, 0.4, 0.3);
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false));
        }
        p.sendSystemMessage(Component.literal(
                Voices.scene("El aura revienta por todas partes. Su defensa se rompe como un cristal.")));
    }

    @Override
    protected float damageToFoe(WorldNpcEntity foe, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof ServerPlayer p)) return amount;
        if (!opened) return amount * NenConfig.COMMON.nodesTaken.get().floatValue();
        return AuraEye.isOpen(NenCapabilityProvider.get(p))
                ? amount * NenConfig.COMMON.nodesOpenDealt.get().floatValue() : amount;
    }

    @Override
    protected boolean savesPlayer(ServerPlayer p) {
        if (opened) return false;
        // Un respiro para que le dé tiempo a buscar el Ojo en el inventario.
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3, false, false));
        p.displayClientMessage(Component.literal(Lap.isSeed(p) ? "§a§lUSA LA SEMILLA" : "§c§lUSA EL OJO DE AURA"), true);
        return true;
    }

    @Override
    protected void onWin(ServerPlayer p) {
        UnderworldStory.takeWanted(p);
        UnderworldStory.complete(p, UnderworldChapter.NODOS, Retold.of(p, "nodos_fin", List.of(
                Voices.kurapika("Respira. Tus nodos se están cerrando: durante un rato no vas a recuperar aura."),
                Voices.scene("Alguien aplaude, despacio. No le has oído llegar."),
                Voices.corazon("Precioso. Llevo años buscando a alguien que lo abriera sin romperse."),
                Voices.corazon("Me lo llevo. Si lo quieres, ven a por él donde lo compraste."),
                Voices.corredor("Se ha llevado el Ojo. A la casa de subastas, claro: le gusta el teatro. Llámame cuando te recuperes."))));
    }
}
