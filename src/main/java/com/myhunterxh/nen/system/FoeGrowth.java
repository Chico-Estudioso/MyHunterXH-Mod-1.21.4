package com.myhunterxh.nen.system;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.boss.fight.ArenaGuard;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.common.registry.ModWorldNpcs.NpcDef;
import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.entity.WorldNpcEntity;
import com.myhunterxh.island.IslandAccess;
import com.myhunterxh.island.IslandFoes;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenTier;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryEncounters;
import com.myhunterxh.story.Tutorial;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.Set;

/**
 * Los enemigos corrientes crecen con quien se enfrenta a ellos, mucho más despacio que él: un nivel por cada cinco, desde
 * que empiezan a salir. El Matón que era nivel 1 es nivel 21 cuando el jugador es 100: cae de un golpe, como debe ser, pero
 * si le dejan pegar todavía se nota. Los que ya empezaron siendo fuertes nunca llegan a caer así. Los que no tenían Nen lo
 * despiertan al llegar a {@code foe_growth.awaken_level}.
 *
 * <p>Se miden al empezar la pelea y no al aparecer: los de una guarida que se generó hace veinte niveles también cuentan,
 * y quien renace vuelve a encontrarlos como al principio. No crecen los de la historia ni los de un combate de jefe, que
 * tienen su propio balance.</p>
 */
public final class FoeGrowth {

    private static final ResourceLocation ID = MyHunterXH.id("foe_growth");
    /** Con qué nivel de jugador se midió. */
    private static final String MET = "FoeMet";
    private static final String LEVEL = "FoeLevel";
    /** Tipos que puede despertar quien no tenía Nen: los que se ven venir. Los de protegerse o frenar solo alargarían la pelea. */
    private static final NenType[] STREET = {NenType.ENHANCER, NenType.TRANSMUTER, NenType.EMITTER};
    /** Solo salen en la historia: siempre pelean con sus números. */
    private static final Set<String> STORY_ONLY = Set.of("forzado", "carmesi_vena", "carmesi_sangrador", "carmesi_corazon", "el_primero");

    private FoeGrowth() {}

    /** Con qué pelea a un nivel: si tiene Nen, y por cuánto se multiplican su vida y su daño de partida. */
    public record Grown(int level, boolean nen, double health, double attack) {}

    // ── Las cuentas ───────────────────────────────────────────────────────────

    /** Nivel que tiene el jugador cuando este enemigo empieza a salir. */
    private static int startLevel(NpcDef def) {
        return def.requiredRank() == null ? 1 : NenProgression.levelFromXp(def.requiredRank().getXpThreshold());
    }

    /** Cuánto ha crecido un enemigo de nivel {@code base} que empieza a crecer cuando el jugador es {@code from}. */
    private static Grown grow(NpcDef def, int base, int from, int playerLevel) {
        NenConfig c = NenConfig.COMMON;
        int level = Math.min(100, base + (int) Math.round(c.foePerPlayerLevel.get() * Math.max(0, playerLevel - from)));
        boolean nen = def.hasNen() || level >= c.foeAwakenLevel.get();
        double health = Math.pow(level / (double) base, c.foeHealthGrowth.get())
                * auraRelief(level, nen) / auraRelief(base, def.hasNen());
        double bite = c.foeDamagePerLevel.get();
        return new Grown(level, nen, health, (1.0 + bite * (level - 1)) / (1.0 + bite * (base - 1)));
    }

    /**
     * Parte de un golpe con aura que le entra, comparada con la de alguien sin Nen. Su vida se ajusta con esto: al subir de
     * tramo el Ten para mucho más de golpe, y sin contarlo pasaría de caer enseguida a no caer nunca.
     */
    private static double auraRelief(int level, boolean nen) {
        NenConfig c = NenConfig.COMMON;
        return nen ? c.combatDamageTen.get() * (1.0 - NenTier.fromLevel(level).tenResistance()) / c.combatDamageNoNen.get() : 1.0;
    }

    /** Fuera de Pórpora. */
    static Grown inTheWorld(NpcDef def, int playerLevel) {
        return grow(def, def.nenLevel(), startLevel(def), playerLevel);
    }

    /** En Pórpora manda la zona: solo crecen para quien le saca muchos niveles. */
    private static Grown onIsland(NpcDef def, int zone, int playerLevel) {
        int level = NenConfig.COMMON.islandFoeLevel[zone].get();
        return grow(def, level, level + NenConfig.COMMON.foeIslandMargin.get(), playerLevel);
    }

    /** Cómo es hoy para ese jugador un enemigo que no tiene delante. Los de Pórpora, en la última zona que ha abierto. */
    static Grown preview(String id, NpcDef def, INenCapability player) {
        if (STORY_ONLY.contains(id)) return new Grown(def.nenLevel(), def.hasNen(), 1.0, 1.0);
        if (!IslandFoes.isFoe(id)) return inTheWorld(def, player.getHunterLevel());
        int zone = 0;
        for (IslandZone z : IslandZone.sectors()) if (IslandAccess.isOpen(player, z)) zone = z.ordinal();
        Grown g = onIsland(def, zone, player.getHunterLevel());
        return new Grown(g.level(), true, g.health() * NenConfig.COMMON.islandFoeHealth[zone].get(),
                g.attack() * NenConfig.COMMON.islandFoeDamage[zone].get());
    }

    // ── En el mundo ───────────────────────────────────────────────────────────

    private static String id(LivingEntity foe) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(foe.getType()).getPath();
    }

    private static boolean onIsland(WorldNpcEntity foe) {
        return IslandFoes.onIsland(foe.level()) && IslandFoes.isFoe(id(foe));
    }

    private static boolean grows(WorldNpcEntity foe, NpcDef def) {
        return def != null && (def.hostile() || def.retaliates()) && !STORY_ONLY.contains(id(foe))
                && foe.echo() == 0 && !StoryEncounters.belongsToStory(foe) && !ArenaGuard.inRoom(foe.level(), foe.getX(), foe.getY(), foe.getZ());
    }

    /** Nivel con el que pelea ahora mismo; 0 si no es de los que crecen. */
    public static int level(LivingEntity entity) {
        if (!(entity instanceof WorldNpcEntity foe)) return 0;
        NpcDef def = ModWorldNpcs.npcDef(id(foe));
        if (def == null || !def.hostile() && !def.retaliates()) return 0;
        if (foe.echo() > 0) return 100;
        int grown = foe.getPersistentData().getInt(LEVEL);
        return grown > 0 ? grown : onIsland(foe) ? NenConfig.COMMON.islandFoeLevel[IslandFoes.homeOf(foe).ordinal()].get() : def.nenLevel();
    }

    /** Empieza (o está a punto de empezar) una pelea con {@code player}: el enemigo se pone a su altura. */
    public static void meet(WorldNpcEntity foe, Player player) {
        if (foe.level().isClientSide() || !foe.isAlive()) return;
        NpcDef def = ModWorldNpcs.npcDef(id(foe));
        if (!grows(foe, def)) return;
        int with = NenCapabilityProvider.get(player).getHunterLevel();
        var data = foe.getPersistentData();
        if (data.getInt(MET) != with && !(data.contains(MET) && foe.getHealth() < foe.getMaxHealth())) { // a media pelea no cambia
            data.putInt(MET, with);
            apply(foe, def, onIsland(foe) ? onIsland(def, IslandFoes.homeOf(foe).ordinal(), with) : inTheWorld(def, with));
        }
        if (!def.hasNen() && NenCapabilityProvider.get(foe).isNenUnlocked() && player instanceof ServerPlayer p) {
            Tutorial.once(p, "street_nen", "§a[Gon] §fOjo: ese ha despertado el Nen. Los de la calle también aprenden: no te confíes.");
        }
    }

    private static void apply(WorldNpcEntity foe, NpcDef def, Grown to) {
        foe.getPersistentData().putInt(LEVEL, to.level());
        double left = foe.getHealth() / Math.max(1.0F, foe.getMaxHealth());
        scale(foe, Attributes.MAX_HEALTH, to.health());
        scale(foe, Attributes.ATTACK_DAMAGE, to.attack());
        foe.setHealth((float) (left * foe.getMaxHealth()));

        INenCapability cap = NenCapabilityProvider.get(foe);
        if (to.nen()) {
            if (!cap.isNenUnlocked()) {
                cap.setNenUnlocked(true);
                cap.setNenType(def.hasNen() ? def.nenType() : STREET[Math.floorMod(foe.getUUID().hashCode(), STREET.length)]);
            }
            cap.setHunterXP(NenProgression.xpForLevel(to.level()));
            NenProgression.recalculate(cap);
            cap.setNenActivated(true);
            cap.setActiveTechnique(NenTechnique.TEN);
            cap.setCurrentAura(cap.getMaxAura());
        } else if (cap.isNenUnlocked()) { // lo había despertado alguien de más nivel
            cap.setNenActivated(false);
            cap.setActiveTechnique(NenTechnique.NONE);
            cap.setNenUnlocked(false);
        }
    }

    private static void scale(LivingEntity foe, Holder<Attribute> attribute, double by) {
        AttributeInstance at = foe.getAttribute(attribute);
        if (at != null) at.addOrReplacePermanentModifier(new AttributeModifier(ID, by - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
}
