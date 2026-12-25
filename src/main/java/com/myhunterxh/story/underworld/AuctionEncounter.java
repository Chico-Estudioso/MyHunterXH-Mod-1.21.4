package com.myhunterxh.story.underworld;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryChoices;
import com.myhunterxh.story.StoryEncounter;
import com.myhunterxh.story.StoryPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Capítulo 8: la subasta del Ojo de Aura. Lo que haces cuando sale la pieza decide cómo empieza la pelea contra la
 * Arteria Carmesí: con guardias de tu parte, sin que te sorprendan o pegando tú primero.
 */
final class AuctionEncounter extends StoryEncounter {

    private static final double ROOM = 6.0;
    private static final int DARK_TICKS = 80;
    private static final int STUN_TICKS = 160;

    private final List<WorldNpcEntity> guards = new ArrayList<>();
    private boolean fighting;

    AuctionEncounter(ServerPlayer p, BlockPos center) {
        super(p, center, "La subasta", BossEvent.BossBarColor.YELLOW);
    }

    @Override
    protected void begin(ServerPlayer p) {
        scene(p, Retold.of(p, "subasta", List.of(
                Voices.subastador("Pieza final de la noche. No tiene nombre, no tiene autor y no aceptamos devoluciones."),
                Voices.corredor("Ahí está. Y la sala entera mira al mismo sitio menos tres. Tú decides."))), () -> ask(p));
    }

    private void ask(ServerPlayer p) {
        INenCapability cap = NenCapabilityProvider.get(p);
        int deposit = NenConfig.COMMON.auctionDeposit.get();
        List<StoryChoices.Option> options = new ArrayList<>();
        if (cap.getJenny() >= deposit) {
            options.add(new StoryChoices.Option("pujar", "Pujar (" + deposit + " Jenny)",
                    "La casa protege a sus clientes: dos guardias pelearán contigo."));
        }
        options.add(new StoryChoices.Option("vigilar", "Vigilar las salidas",
                "No te pillarán a oscuras cuando apaguen las luces."));
        options.add(new StoryChoices.Option("adelantarse", "Apagar tú las luces",
                "Empiezan aturdidos, pero vienen con uno más."));
        StoryChoices.ask(p, "mercado_negro", "Subastador", Retold.text(p, "subasta_pregunta", "Se abre la puja por el Ojo de Aura. ¿Alguien da la primera cifra?"),
                options, this::lightsOut, () -> lightsOut(p, ""));
    }

    private void lightsOut(ServerPlayer p, String choice) {
        if (fighting || isOver()) return;
        INenCapability cap = NenCapabilityProvider.get(p);
        boolean ambush = "adelantarse".equals(choice);
        if ("pujar".equals(choice) && cap.getJenny() >= NenConfig.COMMON.auctionDeposit.get()) {
            cap.addJenny(-NenConfig.COMMON.auctionDeposit.get());
            NenCapabilityProvider.sync(p);
            for (int i = 0; i < 2; i++) {
                WorldNpcEntity guard = ally(p, ModWorldNpcs.MAFIA_GUARD.get(),
                        StoryPlaces.around(p.blockPosition(), i * 180, 2), "§6Guardia de la casa");
                if (guard != null) guards.add(guard);
            }
        }
        if (!"vigilar".equals(choice)) {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ambush ? DARK_TICKS / 2 : DARK_TICKS, 0, false, false));
        }

        title("§5Arteria Carmesí");
        color(BossEvent.BossBarColor.PURPLE);
        foe(p, ModWorldNpcs.CARMESI_ARTERIA.get(), center, "§5Arteria Carmesí");
        ring(p, ModWorldNpcs.CARMESI_PURPURA.get(), center, ROOM, level.random.nextInt(360), ambush ? 3 : 2);
        if (ambush) {
            for (WorldNpcEntity foe : foes()) {
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STUN_TICKS, 3, false, false));
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STUN_TICKS, 1, false, false));
            }
        }
        fighting = true;
        p.sendSystemMessage(Component.literal(
                Voices.scene("Se apagan las luces. Cuando vuelven, todos los guardias visten de púrpura.")));
        p.sendSystemMessage(Component.literal(
                Retold.text(p, "subasta_apagon", Voices.arteria("Que nadie se mueva. El corazón tiene sed."))));
    }

    @Override
    protected void tick(ServerPlayer p) {
        if (!fighting) return;
        if (foesLeft() == 0) {
            win(p);
            return;
        }
        if (ticks() % 10 != 0) return;
        for (WorldNpcEntity guard : guards) {
            if (guard.isAlive() && (guard.getTarget() == null || !foes().contains(guard.getTarget()))) {
                guard.setTarget(nearestFoe(guard));
            }
        }
    }

    private WorldNpcEntity nearestFoe(LivingEntity from) {
        WorldNpcEntity best = null;
        for (WorldNpcEntity foe : foes()) {
            if (foe.isAlive() && (best == null || foe.distanceToSqr(from) < best.distanceToSqr(from))) best = foe;
        }
        return best;
    }

    /** Se giran hacia el guardia que les esté pegando. */
    @Override
    protected LivingEntity targetFor(ServerPlayer p, WorldNpcEntity foe) {
        for (WorldNpcEntity guard : guards) if (guard.isAlive() && provokedBy(foe, guard)) return guard;
        return p;
    }

    @Override
    protected void onWin(ServerPlayer p) {
        UnderworldStory.giveWanted(p);
        UnderworldStory.complete(p, UnderworldChapter.SUBASTA, Retold.of(p, "subasta_fin", List.of(
                Voices.arteria("Quédatelo... Solo se lo estás... guardando..."),
                Voices.subastador("Adjudicado, supongo. La casa no olvida un favor: el mercado negro te venderá lo que pidas."),
                Voices.corredor("Tienes el Ojo de Aura. No lo enseñes, no lo uses y no duermas con las dos manos cerradas."))));
    }
}
