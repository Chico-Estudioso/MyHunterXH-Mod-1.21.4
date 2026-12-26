package com.myhunterxh.hatsu.element;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.fusion.Ailment;
import com.myhunterxh.hatsu.Aim;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.NenControl;
import com.myhunterxh.hatsu.custom.CustomEffect;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.mau.MauEffects;
import com.myhunterxh.network.ReactionPacket;
import com.myhunterxh.particle.WaveParticleOptions;
import com.myhunterxh.story.Tutorial;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Los elementos de los Hatsus. Un golpe con elemento deja a quien lo recibe mojado, ardiendo, helado o envenenado, y si ya llevaba otro que
 * case con el suyo, salta una {@link Reaction}. Lo hacen solo los Hatsus de quien juega, y un golpe cuerpo a cuerpo bien dado.
 */
public final class Elements {

    /** Con este id se hace el daño de una combinación: no tiene elemento, así que no encadena otra. */
    public static final String SOURCE = "reaction";
    private static final String REST = "ElementRest";

    private static final Map<String, Element> TECHNIQUES = Map.ofEntries(
            Map.entry("flame_field", Element.FUEGO), Map.entry("rose_bomb", Element.FUEGO), Map.entry("nen_ball", Element.FUEGO),
            Map.entry("nen_volley", Element.FUEGO), Map.entry("star_rain", Element.FUEGO), Map.entry("blood_lance", Element.FUEGO),
            Map.entry("lightning_palm", Element.RAYO), Map.entry("chain_lightning", Element.RAYO), Map.entry("electric_dash", Element.RAYO),
            Map.entry("frost_nova", Element.HIELO), Map.entry("nen_whisper", Element.HIELO),
            Map.entry("nen_wave", Element.VIENTO), Map.entry("nen_roar", Element.VIENTO), Map.entry("aura_burst", Element.VIENTO),
            Map.entry("spore_cloud", Element.VENENO), Map.entry("aura_radiation", Element.VENENO),
            Map.entry("jajanken_rock", Element.GOLPE), Map.entry("big_bang_impact", Element.GOLPE), Map.entry("nen_punch_ranged", Element.GOLPE),
            Map.entry("skin_fortification", Element.GOLPE), Map.entry("aura_ward", Element.GOLPE), Map.entry("dowsing_chain", Element.GOLPE));

    /** Las que llevan el elemento de quien las lanza. */
    private static final Set<String> OWN = Set.of("ripper_cyclotron", "double_orb", "rhythm_echo");

    private Elements() {}

    /** Las que tienen elemento, lo lleve quien lo lleve. */
    public static Set<String> techniques() {
        Set<String> all = new TreeSet<>(TECHNIQUES.keySet());
        all.addAll(OWN);
        return all;
    }

    /** De qué está hecha una técnica del mod en manos de alguien, o null. */
    public static @Nullable Element of(String technique, @Nullable INenCapability cap) {
        if (OWN.contains(technique)) return cap == null ? null : Element.of(cap.getElementAffinity());
        return TECHNIQUES.get(technique);
    }

    /** Lo que deja el impacto de cada tipo de Nen. */
    public static @Nullable Element of(NenType type, @Nullable INenCapability cap) {
        return switch (type) {
            case ENHANCER -> Element.GOLPE;
            case EMITTER -> Element.FUEGO;
            case TRANSMUTER -> cap == null ? null : Element.of(cap.getElementAffinity());
            default -> null;
        };
    }

    /** Para enseñarlo: los de una técnica cualquiera. Un Hatsu propio puede llevar varios. */
    public static List<Element> of(HatsuTechnique tech, @Nullable INenCapability cap) {
        EnumSet<Element> all = EnumSet.noneOf(Element.class);
        if (tech instanceof CustomHatsuTechnique own) {
            for (CustomEffect effect : own.data().effects()) {
                Element e = switch (effect) {
                    case PROJECTILE, IMPACT -> of(own.type(), cap);
                    case CHAIN -> Element.RAYO;
                    case ZONE -> own.data().zoneKind().element();
                    default -> null;
                };
                if (e != null) all.add(e);
            }
        } else {
            Element e = of(tech.id(), cap);
            if (e != null) all.add(e);
        }
        return List.copyOf(all);
    }

    // ── Tocar ─────────────────────────────────────────────────────────────────

    /** A {@code e} le llega un elemento de {@code by}. Si casa con el que llevaba, combinan; si no, se queda con él. */
    public static @Nullable Reaction touch(@Nullable ServerPlayer by, LivingEntity e, @Nullable Element element) {
        if (element == null || by == null || !e.isAlive() || Aim.friend(by, e) || e instanceof Player other && !by.canHarmPlayer(other)) return null;
        Reaction r = isRested(e) ? on(e, element) : null;
        if (r != null) {
            react(by, e, r, element);
            return r;
        }
        if (element.stays) element.put(e, Ailment.lasting(e, NenConfig.COMMON.reactTicks.get()));
        return null;
    }

    /** Con lo que lleva encima, qué combinación saldría. */
    private static @Nullable Reaction on(LivingEntity e, Element element) {
        for (Element worn : Element.values()) {
            if (!worn.stays || !worn.isOn(e)) continue;
            Reaction r = Reaction.of(worn, element);
            if (r != null) return r;
        }
        return null;
    }

    private static boolean isRested(LivingEntity e) { return e.level().getGameTime() >= e.getPersistentData().getLong(REST); }
    private static void rest(LivingEntity e) { e.getPersistentData().putLong(REST, e.level().getGameTime() + NenConfig.COMMON.reactRest.get()); }
    /** Para probar: puede combinar ya. */
    public static void rested(LivingEntity e) { e.getPersistentData().remove(REST); }

    // ── Las siete ─────────────────────────────────────────────────────────────

    private static void react(ServerPlayer p, LivingEntity e, Reaction r, Element last) {
        ServerLevel level = p.serverLevel();
        double radius = NenConfig.COMMON.reactRadius.get();
        Vec3 at = e.getBoundingBox().getCenter();
        rest(e);
        for (Element worn : Element.values()) if (worn.stays && (worn == r.on || worn == r.by || r == Reaction.VAPOR && worn == Element.HIELO)) worn.clear(e);
        // Al acabar el tick, no en mitad del golpe que la ha traído: Minecraft no cuenta bien un golpe dentro de otro.
        MauEffects.add(() -> {
            strike(p, e, r, at, radius);
            show(level, e, at, r, last, radius);
            return false;
        });
        Tutorial.once(p, "elements", "tutorial.myhunterxh.elements");
    }

    private static void strike(ServerPlayer p, LivingEntity e, Reaction r, Vec3 at, double radius) {
        NenConfig cfg = NenConfig.COMMON;
        ServerLevel level = p.serverLevel();
        INenCapability cap = NenCapabilityProvider.get(p);
        List<LivingEntity> others = Aim.near(level, at, radius, p);
        others.remove(e);
        for (LivingEntity o : others) rest(o); // a quien le llega la de al lado no hace la suya en el mismo golpe

        switch (r) {
            case DESCARGA -> {
                hurt(p, cap, e, cfg.reactShock.get() * cfg.reactShockSelf.get());
                NenControl.bind(e, cfg.reactShockTicks.get());
                for (LivingEntity o : others) {
                    hurt(p, cap, o, cfg.reactShock.get());
                    arc(level, at, o.getBoundingBox().getCenter());
                }
            }
            case TEMPANO -> {
                hurt(p, cap, e, cfg.reactFreeze.get());
                NenControl.bind(e, cfg.reactFreezeTicks.get());
                Element.HIELO.put(e, Ailment.lasting(e, cfg.reactTicks.get())); // un golpe a tiempo aún lo puede romper
            }
            case VAPOR -> {
                int ticks = cfg.reactSteamTicks.get();
                hurt(p, cap, e, cfg.reactSteam.get());
                others.add(e);
                for (LivingEntity o : others) o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Ailment.lasting(o, ticks), 0));
            }
            case LLAMARADA -> {
                hurt(p, cap, e, cfg.reactFlare.get());
                for (LivingEntity o : others) {
                    hurt(p, cap, o, cfg.reactFlare.get());
                    Element.FUEGO.put(o, cfg.reactTicks.get());
                }
            }
            case QUIEBRA -> hurt(p, cap, e, cfg.reactShatter.get());
            case ESTALLIDO -> {
                others.add(e);
                for (LivingEntity o : others) hurt(p, cap, o, cfg.reactBlast.get());
            }
            case CONTAGIO -> {
                others.add(e);
                for (LivingEntity o : others) o.addEffect(new MobEffectInstance(MobEffects.POISON, Ailment.lasting(o, cfg.reactPlagueTicks.get()), 1));
            }
        }
    }

    /** Como un Hatsu que pegara {@code base}: cuentan el aura, la postura, la armadura y la guardia de un jefe. */
    private static void hurt(ServerPlayer p, INenCapability cap, LivingEntity e, double base) {
        if (base <= 0) return;
        float amount = (float) (base * NenConfig.COMMON.hatsuDamageMultiplier.get() * HatsuTechnique.auraScale(cap.getMaxAura()));
        HatsuTechnique.asHatsu(SOURCE, () -> {
            e.invulnerableTime = 0;
            e.hurt(p.damageSources().playerAttack(p), amount);
        });
    }

    // ── Que se vea ────────────────────────────────────────────────────────────

    private static void show(ServerLevel level, LivingEntity e, Vec3 at, Reaction r, Element last, double radius) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(e, new ReactionPacket(e.getId(), r));
        boolean wide = r != Reaction.QUIEBRA && r != Reaction.TEMPANO;
        level.sendParticles(new WaveParticleOptions(r.color, (float) (wide ? radius : 1.8), true), at.x, e.getY() + 0.1, at.z, 1, 0, 0, 0, 0);
        double spread = wide ? radius * 0.35 : 0.5;
        level.sendParticles(r.on.particle, at.x, at.y, at.z, 30, spread, 0.5, spread, 0.05);
        level.sendParticles(last.particle, at.x, at.y, at.z, 30, spread, 0.5, spread, 0.08);
        switch (r) {
            case VAPOR -> level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 24, spread, 0.4, spread, 0.01);
            case ESTALLIDO -> level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 4, spread, 0.3, spread, 0);
            case QUIEBRA, TEMPANO -> level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                    Blocks.ICE.defaultBlockState()), at.x, at.y, at.z, 40, 0.4, 0.6, 0.4, 0.15);
            default -> { }
        }
        SoundEvent sound = switch (r) {
            case DESCARGA -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case TEMPANO -> SoundEvents.POWDER_SNOW_PLACE;
            case VAPOR -> SoundEvents.FIRE_EXTINGUISH;
            case LLAMARADA -> SoundEvents.FIRECHARGE_USE;
            case QUIEBRA -> SoundEvents.GLASS_BREAK;
            case ESTALLIDO -> SoundEvents.GENERIC_EXPLODE.value();
            case CONTAGIO -> SoundEvents.SPLASH_POTION_BREAK;
        };
        level.playSound(null, e.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void arc(ServerLevel level, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        int steps = Math.max(2, (int) (d.length() * 4));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = a.add(d.scale((double) i / steps));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.06, 0.06, 0.06, 0);
        }
    }
}
