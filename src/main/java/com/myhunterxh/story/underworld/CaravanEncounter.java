package com.myhunterxh.story.underworld;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.story.StoryEncounter;
import com.myhunterxh.story.StoryPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Llama;

import java.util.List;

/** Capítulo 5: aguantar tres oleadas sin que maten al carretero. La barra es su vida. */
final class CaravanEncounter extends StoryEncounter {

    private static final int WAVES = 3;
    private static final double SPAWN_DISTANCE = 14.0;

    private Mob driver;
    private int wave;
    /** Tick en el que llega la siguiente oleada; -1 = no hay ninguna en camino. */
    private int nextWaveAt = -1;
    private boolean talking = true;

    CaravanEncounter(ServerPlayer p, BlockPos center) {
        super(p, center, "La caravana", BossEvent.BossBarColor.GREEN);
    }

    @Override
    protected void begin(ServerPlayer p) {
        driver = ally(p, ModWorldNpcs.COMERCIANTE.get(), center.relative(p.getDirection(), 3), "§6Carretero");
        if (driver == null) {
            lose(p, "La caravana no ha podido llegar hasta aquí. Llama desde un sitio más despejado.");
            return;
        }
        driver.setNoAi(true);
        var health = driver.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(NenConfig.COMMON.caravanHealth.get());
        driver.setHealth(driver.getMaxHealth());
        for (int i = 0; i < 2; i++) {
            Llama llama = ally(p, EntityType.LLAMA, StoryPlaces.around(driver.blockPosition(), 90 + i * 180, 2.5), "");
            if (llama == null) continue;
            llama.setChest(true);
            freeze(llama, true);
        }

        scene(p, Retold.of(p, "caravana", List.of(
                Voices.sorede("Tres cajas y un carretero que no sabe callarse. Que lleguen los cuatro."),
                "§6[Carretero] §fMe dijeron que sería un paseo. Oye... ¿esas capas moradas son amigos tuyos?")), () -> {
            talking = false;
            startWave(p);
        });
    }

    private void startWave(ServerPlayer p) {
        wave++;
        nextWaveAt = -1;
        newWave();
        title("La caravana · Oleada " + wave + "/" + WAVES);
        double from = level.random.nextInt(360);
        switch (wave) {
            case 1 -> arrive(p, from, ModWorldNpcs.CARMESI_PURPURA.get(), 2);
            case 2 -> {
                arrive(p, from, ModWorldNpcs.CARMESI_PURPURA.get(), 1);
                arrive(p, from + 40, ModWorldNpcs.CARMESI_VERDUGO.get(), 1);
                arrive(p, from + 180, ModWorldNpcs.FORZADO.get(), 1);
            }
            default -> {
                arrive(p, from, ModWorldNpcs.CARMESI_PURPURA.get(), 2);
                arrive(p, from + 90, ModWorldNpcs.CARMESI_VERDUGO.get(), 1);
                arrive(p, from + 220, ModWorldNpcs.FORZADO.get(), 1);
            }
        }
        p.displayClientMessage(Component.literal("§c¡Oleada " + wave + "! Protege al carretero"), true);
    }

    private void arrive(ServerPlayer p, double degrees, EntityType<WorldNpcEntity> type, int count) {
        for (int i = 0; i < count; i++) {
            foe(p, type, StoryPlaces.around(driver.blockPosition(), degrees + i * 20, SPAWN_DISTANCE), "");
        }
    }

    @Override
    protected void tick(ServerPlayer p) {
        if (driver == null || !driver.isAlive()) {
            lose(p, "Han matado al carretero. Los Sorède te darán otra oportunidad si vuelves a llamar.");
            return;
        }
        if (talking || foesLeft() > 0) return;
        if (nextWaveAt < 0) {
            if (wave >= WAVES) {
                win(p);
                return;
            }
            nextWaveAt = ticks() + NenConfig.COMMON.caravanRestSeconds.get() * 20;
            driver.heal(driver.getMaxHealth() * NenConfig.COMMON.caravanRestHeal.get().floatValue());
            title("La caravana · Respira");
        } else if (ticks() >= nextWaveAt) {
            startWave(p);
        }
    }

    /** Van a por el carretero, salvo quien se lleve un golpe tuyo: ese se gira. */
    @Override
    protected LivingEntity targetFor(ServerPlayer p, WorldNpcEntity foe) {
        return driver != null && driver.isAlive() && !provokedBy(foe, p) ? driver : p;
    }

    @Override
    protected float damageToAlly(Mob ally, DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer) return 0.0F; // tus áreas no le hacen nada
        return amount * NenConfig.COMMON.caravanTaken.get().floatValue();
    }

    @Override
    protected float progress() {
        return driver == null ? 0.0F : driver.getHealth() / driver.getMaxHealth();
    }

    @Override
    protected void onWin(ServerPlayer p) {
        UnderworldStory.complete(p, UnderworldChapter.CARAVANA, Retold.of(p, "caravana_fin", List.of(
                "§6[Carretero] §fNo pienso volver a quejarme de los bandidos normales.",
                Voices.sorede("La mercancía ha llegado entera. Los Sorède no olvidan."),
                Voices.corredor("Has hecho ruido. Alguien del núcleo ha preguntado por ti... y corre mucho. Llámame."))));
    }
}
