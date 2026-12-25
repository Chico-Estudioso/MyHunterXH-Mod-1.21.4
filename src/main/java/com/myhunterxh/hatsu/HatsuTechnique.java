package com.myhunterxh.hatsu;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tecnica Hatsu aprendible de un mentor. Diseño extensible: cada tecnica nueva solo
 * crea una subclase (o instancia) y se registra en {@link HatsuRegistry}; entonces
 * queda disponible automaticamente para aprender y aparece en la rueda de Hatsu.
 *
 * El coste de aura final depende del tipo del jugador respecto al tipo de la tecnica
 * (hexagono de adyacencia). Las tecnicas de tipo opuesto exigen nivel alto.
 */
public abstract class HatsuTechnique {

    /** Nivel minimo para aprender/usar una tecnica de tipo opuesto al del jugador. */
    public static final int OPPOSITE_TYPE_MIN_LEVEL = 80;

    private final String id;
    private final NenType type;
    private final MentorRank rank;
    private final float baseNenCost;
    private final int cooldownTicks;
    private final float trainingCost;

    protected HatsuTechnique(String id, NenType type, MentorRank rank,
                            float baseNenCost, int cooldownTicks, float trainingCost) {
        this.id = id;
        this.type = type;
        this.rank = rank;
        this.baseNenCost = baseNenCost;
        this.cooldownTicks = cooldownTicks;
        this.trainingCost = trainingCost;
    }

    public String id() { return id; }
    public NenType type() { return type; }
    public MentorRank rank() { return rank; }
    public float baseNenCost() { return baseNenCost; }
    public int cooldownTicks() { return cooldownTicks; }
    /** Aura que se invierte (de una vez) para aprender la tecnica. */
    public float trainingCost() { return trainingCost; }

    public String nameKey() { return "hatsu.myhunterxh." + id; }
    public String descKey() { return "hatsu.myhunterxh." + id + ".desc"; }

    /** Categoria del loadout (pagina) en la que aparece la tecnica. Por defecto, su tipo. */
    public HatsuCategory category() { return HatsuCategory.forType(type); }

    /** Coste de aura final para un jugador de tipo {@code playerType} (hexagono). */
    public float costFor(NenType playerType) {
        return baseNenCost * playerType.costMultiplier(type);
    }

    /** Lo que gasta ahora mismo: {@link #usualCost}, o nada si está dominada del todo y le toca salir gratis. */
    public final float realCost(INenCapability cap) { return HatsuMastery.isFree(cap, id()) ? 0.0F : usualCost(cap); }

    /** Coste de verdad: con la maestria, las mejoras del arbol y el atributo Control. */
    public final float usualCost(INenCapability cap) {
        return costFor(cap.getNenType())
                * HatsuMastery.costMult(HatsuMastery.level(cap, id()))
                * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.auraMult(cap, id())
                * com.myhunterxh.nen.system.HunterAttributes.hatsuCostMult(cap)
                * com.myhunterxh.quimera.Preps.costMult(cap, type);
    }

    /**
     * Ejecuta el efecto de la tecnica en el servidor. El coste de aura y el cooldown
     * los gestiona el invocador; aqui solo va el efecto. Devuelve true si se ejecuto.
     */
    public abstract boolean execute(ServerPlayer player, INenCapability cap);

    /**
     * Tecnicas <b>en dos tiempos</b> ("en espera"): si el {@link #execute} que se acaba de resolver
     * dejo la tecnica <i>armada</i> a la espera de un segundo lanzamiento, devuelve true y el
     * invocador <b>no aplica cooldown todavia</b> (solo el lanzamiento final lo hace). Asi el
     * segundo toque no choca contra "En recarga". Por defecto false (tecnicas de un solo tiempo).
     */
    public boolean isPrimedAfterCast(ServerPlayer player, INenCapability cap) {
        return false;
    }

    // ── "En espera" genérico (dos tiempos) ────────────────────────────────────
    // Mecanismo general para técnicas de dos toques cuyo estado de "armado" puede vivir donde sea
    // (en el jugador, en el objetivo, en el mundo...). Desde dentro de execute(), el toque que solo
    // ARMA llama a {@link #markPrimed()}; el invocador envuelve execute con
    // beginPrimeCheck()/consumePrimed() y, si quedó armada, NO aplica cooldown. Es más robusto que
    // {@link #isPrimedAfterCast} (que solo mira jugador+cap). Ambos se combinan (OR) en el invocador.

    private static final ThreadLocal<Boolean> PRIMED = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final ThreadLocal<net.minecraft.world.entity.LivingEntity> PRIMED_TARGET = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> SECOND_TAP = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** Reinicia la marca de "armado" justo antes de llamar a {@link #execute}. */
    public static void beginPrimeCheck(boolean secondTap) {
        SECOND_TAP.set(secondTap);
        PRIMED.set(Boolean.FALSE);
        PRIMED_TARGET.remove();
    }

    /**
     * Desde {@link #execute}: marca que este lanzamiento solo <b>arma</b> la técnica (dos tiempos),
     * así el invocador no aplica cooldown y el segundo toque no choca contra "En recarga".
     */
    protected static void markPrimed() {
        PRIMED.set(Boolean.TRUE);
    }

    /**
     * ¿Es este lanzamiento el segundo toque? Lo decide quien invoca, no la técnica: así funciona igual
     * cuando la lanza otra (Copia de Nen), que está preparada con su propio id.
     */
    protected static boolean isSecondTap() {
        return SECOND_TAP.get();
    }

    /** Como {@link #markPrimed()}, pero recordando a quién se enganchó para el segundo toque. */
    protected static void markPrimed(net.minecraft.world.entity.LivingEntity target) {
        PRIMED.set(Boolean.TRUE);
        PRIMED_TARGET.set(target);
    }

    /** Objetivo marcado en {@link #markPrimed(net.minecraft.world.entity.LivingEntity)}, o null. Consume la marca. */
    public static net.minecraft.world.entity.LivingEntity consumePrimedTarget() {
        net.minecraft.world.entity.LivingEntity t = PRIMED_TARGET.get();
        PRIMED_TARGET.remove();
        return t;
    }

    /** Cada tick mientras la técnica espera el segundo toque. {@code target} puede ser null. */
    public void onArmedTick(ServerPlayer player, INenCapability cap, net.minecraft.world.entity.LivingEntity target) {}

    /** El invocador, tras {@link #execute}: ¿quedó la técnica armada (sin cooldown)? Consume la marca. */
    public static boolean consumePrimed() {
        boolean v = PRIMED.get();
        PRIMED.set(Boolean.FALSE);
        return v;
    }

    /** Aplica el cooldown de una técnica a la capability (con multiplicadores de maestría y mejoras). */
    public static void applyCooldown(INenCapability cap, HatsuTechnique tech) {
        if (tech.cooldownTicks() <= 0) return;
        int mastery = HatsuMastery.level(cap, tech.id());
        int cd = Math.max(1, Math.round(tech.cooldownTicks()
                * HatsuMastery.cooldownMult(mastery)
                * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.cooldownMult(cap, tech.id())));
        cap.setHatsuCooldown(tech.id(), cd);
    }

    /** La técnica no sale: se dice por qué, no gasta aura y no se recarga. */
    protected static boolean fail(ServerPlayer player, String why, Object... args) {
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("hatsu.myhunterxh.fail." + why, args), true);
        return false;
    }

    // ── Casteo cargado (Fase 2) ──────────────────────────────────────────────
    // Por defecto las tecnicas son instantaneas (maxChargeTicks = 0). Una tecnica
    // cargable sobreescribe maxChargeTicks() (>0) y executeCharged() para escalar su
    // efecto con la fraccion de carga. Mantener pulsada la tecla carga; al soltar se lanza.

    /** Ticks maximos de carga (0 = no cargable, instantanea). */
    public int maxChargeTicks() { return 0; }

    /** True si la tecnica admite mantener pulsado para cargar. */
    public boolean isChargeable() { return maxChargeTicks() > 0; }

    /**
     * Ejecuta la tecnica con una fraccion de carga (0..1). Por defecto ignora la carga y
     * delega en {@link #execute}. Las tecnicas cargables la sobreescriben para escalar.
     */
    public boolean executeCharged(ServerPlayer player, INenCapability cap, float chargePct) {
        return execute(player, cap);
    }

    /** Coste de aura final segun la carga: mas carga, mas aura (config). */
    public float chargedCostFor(NenType playerType, float chargePct) {
        float mult = NenConfig.COMMON.hatsuChargeCostMult.get().floatValue();
        return costFor(playerType) * (1.0F + Math.max(0.0F, chargePct) * mult);
    }

    // ── Modo de casteo (adaptacion de Iron's Spells, ver HatsuCastMode) ───────
    // Por defecto el modo se deriva de la carga: cargable -> CHARGE, si no INSTANT. Las tecnicas
    // canalizadas o con tiempo de conjuro sobreescriben castMode() y los hooks correspondientes.

    /** Modo de casteo de la tecnica. Por defecto CHARGE si es cargable, si no INSTANT. */
    public HatsuCastMode castMode() {
        return isChargeable() ? HatsuCastMode.CHARGE : HatsuCastMode.INSTANT;
    }

    // ── CHANNELED (canalizada) ───────────────────────────────────────────────

    /**
     * Tope de seguridad de ticks que puede durar la canalizacion (0 = sin tope, dura mientras se
     * mantenga pulsada y haya aura). Solo se usa cuando {@link #castMode()} es CHANNELED.
     */
    public int maxChannelTicks() { return 0; }

    /** Aura consumida por tick mientras se canaliza. Por defecto una fraccion del coste (config). */
    public float channelCostPerTick(NenType playerType) {
        float frac = NenConfig.COMMON.hatsuChannelCostMult.get().floatValue();
        return costFor(playerType) * frac;
    }

    /**
     * Aplica el efecto de la canalizacion en un tick. {@code elapsed} son los ticks ya canalizados.
     * Devolver false detiene la canalizacion (p.ej. ya no hay objetivo). Por defecto delega en
     * {@link #execute} cada tick.
     */
    public boolean onChannelTick(ServerPlayer player, INenCapability cap, int elapsed) {
        return execute(player, cap);
    }

    /** Se llama al terminar la canalizacion (soltar, sin aura o tope). {@code total} ticks canalizados. */
    public void onChannelEnd(ServerPlayer player, INenCapability cap, int total) { }

    // ── CAST_TIME (tiempo de conjuro) ─────────────────────────────────────────

    /** Ticks que tarda en completarse el conjuro. Solo se usa cuando {@link #castMode()} es CAST_TIME. */
    public int castTimeTicks() { return 0; }

    /** Se llama cada tick durante el tiempo de conjuro (para efectos de "preparacion"/wind-up). */
    public void onCastTick(ServerPlayer player, INenCapability cap, int elapsed) { }

    /**
     * Escala un valor de dano base por el multiplicador global de Hatsu de {@link NenConfig}.
     * Todas las tecnicas pasan su dano por aqui para ser "mas destructivas" sin hardcodear.
     * Aplica ademas el bonus de maestria del cast en curso (ver {@link #beginCast}).
     */
    protected static float scaled(float baseDamage) {
        return baseDamage * NenConfig.COMMON.hatsuDamageMultiplier.get().floatValue() * castDamageMult;
    }

    /** Como {@link #scaled} pero ademas multiplica por la carga (config charge_damage_mult). */
    protected static float scaledCharged(float baseDamage, float chargePct) {
        float mult = NenConfig.COMMON.hatsuChargeDamageMult.get().floatValue();
        return scaled(baseDamage) * (1.0F + Math.max(0.0F, chargePct) * mult);
    }

    // ── Contexto de maestria del cast en curso ───────────────────────────────
    // El servidor procesa los casts secuencialmente en su hilo principal, asi que un
    // multiplicador estatico fijado justo antes de execute() y restaurado despues es
    // seguro (no hay reentrada ni concurrencia entre casts). Lo lee {@link #scaled}.
    private static float castDamageMult = 1.0F;
    private static boolean casting;
    private static String castId = "";

    /** Fija el multiplicador de dano por maestria para el cast inmediato. */
    public static void beginCast(float damageMult) { beginCast(damageMult, ""); }

    public static void beginCast(float damageMult, String id) {
        castDamageMult = damageMult;
        casting = true;
        castId = id;
    }

    /** Id de la tecnica que esta haciendo dano ahora mismo, o "" si no es de una en concreto. */
    public static String casting() { return casting ? castId : ""; }

    /** True mientras se ejecuta una tecnica: su dano no es un golpe cuerpo a cuerpo. */
    public static boolean isCasting() { return casting; }

    /** El daño de un Hatsu que sigue en marcha (un proyectil que llega, una zona que quema) tampoco es un golpe cuerpo a cuerpo. */
    public static void asHatsu(Runnable strike) { asHatsu("", strike); }

    /** Lo mismo, sabiendo de qué técnica viene. */
    public static void asHatsu(String id, Runnable strike) {
        boolean before = casting;
        String beforeId = castId;
        casting = true;
        castId = id;
        try {
            strike.run();
        } finally {
            casting = before;
            castId = beforeId;
        }
    }

    /** Lo que multiplica el daño de una técnica suya: maestría, mejoras del Árbol y cantidad de aura. */
    public static float powerOf(INenCapability cap, HatsuTechnique tech) {
        return HatsuMastery.damageMult(HatsuMastery.level(cap, tech.id()))
                * com.myhunterxh.hatsu.umbrella.HatsuUpgrades.damageMult(cap, tech.id()) * auraScale(cap.getMaxAura());
    }

    /** Restaura el multiplicador de dano a 1.0 tras el cast (usar en finally). */
    public static void endCast() {
        castDamageMult = 1.0F;
        casting = false;
    }

    /**
     * Factor de dano por cantidad de aura: a mas aura maxima, mas pega el Hatsu (un usuario con
     * mucho Nen canaliza mas por golpe). ~0.93 con 100 de aura, 1.2 con 300, ~1.5 con 525, cap 1.6.
     * Se multiplica dentro del {@code damageMult} de {@link #beginCast}.
     */
    public static float auraScale(float maxAura) {
        return Math.min(1.6F, 0.8F + 0.4F * (maxAura / 300.0F));
    }
}
