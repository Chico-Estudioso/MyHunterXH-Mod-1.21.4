package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.expedition.Vow;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.custom.CustomHatsuCast;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.hatsu.custom.HatsuCreatorUnlock;
import com.myhunterxh.hatsu.custom.HatsuLookup;
import com.myhunterxh.items.NenImbuedItem;
import com.myhunterxh.nen.ElementAffinity;
import com.myhunterxh.nen.HunterAttribute;
import com.myhunterxh.nen.HunterClan;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.GearLimit;
import com.myhunterxh.nen.innate.Innate;
import com.myhunterxh.nen.innate.InnateAbility;
import com.myhunterxh.nen.innate.InnateBuild;
import com.myhunterxh.nen.innate.InnateOath;
import com.myhunterxh.nen.innate.InnateState;
import com.myhunterxh.nen.innate.Rebirth;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.technique.ZetsuHandler;
import com.myhunterxh.network.PrestigeActionPacket;
import com.myhunterxh.network.SyncNenDataPacket;
import com.myhunterxh.prestige.Keepsake;
import com.myhunterxh.prestige.Keepsakes;
import com.myhunterxh.prestige.PrestigeGear;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuCategory;
import com.myhunterxh.shu.ShuEffects;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.List;
import java.util.Set;

/** Pruebas del renacer y de las habilidades natas (arco 4). */
@GameTestHolder(MyHunterXH.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RebirthTests {

    private static final String FLOOR = "test_floor";

    private RebirthTests() {}

    private static InnateBuild build(InnateAbility ability, int a, int b, int c, InnateOath... oaths) {
        return new InnateBuild(ability, new int[]{a, b, c}, Set.of(oaths),
                ability == InnateAbility.ELEMENTO ? ElementAffinity.HIELO : ElementAffinity.NONE);
    }

    /** La tabla: lo que se queda, lo que se pierde y el Hatsu propio que sobrevive dormido. */
    @GameTest(template = FLOOR)
    public static void rebirthFollowsTheTable(GameTestHelper helper) {
        NenCapability cap = new NenCapability();
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.EMITTER);
        cap.setCharacterCreated(true);
        cap.setHunterClan(HunterClan.values()[1]);
        cap.setHunterXP(NenProgression.xpForLevel(70));
        NenProgression.recalculate(cap);
        cap.setJenny(901);
        cap.setAttributePoints(HunterAttribute.FUERZA, 20);
        cap.learnHatsu("nen_ball");
        cap.learnHatsu(HatsuLookup.slotId(2));
        cap.setCustomHatsu(HatsuLookup.slotId(1), CustomHatsuData.defaultFor(NenType.EMITTER));
        cap.setCustomHatsu(HatsuLookup.slotId(2), CustomHatsuData.defaultFor(NenType.CONJURER));
        cap.incrementAbilityUsage(HatsuLookup.slotId(2));
        cap.getBestiaryDiscovered().add("meruem");
        cap.getCompletedAchievements().add("prueba");
        cap.addCard("boss_illumi", 1);
        cap.markBossDefeated("illumi");
        cap.addMentorContact("gon");
        cap.addReputationMafia(40);
        cap.setIslandAnswer("nada");
        cap.setStoryChapter("fin");

        var registries = helper.getLevel().registryAccess();
        CompoundTag before = cap.serializeNBT(registries);
        for (String key : Rebirth.kept()) {
            if (!before.contains(key)) helper.fail("Se quiere conservar «" + key + "», que no existe entre los datos del jugador");
        }
        String survivor = Rebirth.survivor(cap, "");
        if (!survivor.equals(HatsuLookup.slotId(2))) helper.fail("No sobrevive el Hatsu propio más usado: " + survivor);
        NenCapability after = new NenCapability();
        after.deserializeNBT(registries, Rebirth.reborn(before, survivor, 0.5, registries));

        if (!after.isNenUnlocked() || !after.isCharacterCreated() || after.getNenType() != NenType.EMITTER
                || after.getHunterClan() != cap.getHunterClan()) helper.fail("Se pierde quién es");
        if (!after.getBestiaryDiscovered().contains("meruem") || !after.getCompletedAchievements().contains("prueba")
                || after.getOwnedCards().isEmpty()) helper.fail("Se pierde el Bestiario, un logro o una carta");
        if (com.myhunterxh.story.underworld.UnderworldChapter.of(after) != com.myhunterxh.story.underworld.UnderworldChapter.ENCARGO || !after.getIslandAnswer().isEmpty()) {
            helper.fail("La historia no vuelve a empezar por las mafias: " + after.getStoryChapter() + ", " + after.getIslandAnswer());
        }
        if (after.getJenny() != 450) helper.fail("Jenny después de renacer: " + after.getJenny());
        if (after.getHunterXP() != 0 || after.getHunterLevel() != 1) helper.fail("Se conserva el nivel");
        if (after.getAttributePoints(HunterAttribute.FUERZA) != 0) helper.fail("Se conservan los atributos");
        int freshMafia = new NenCapability().getReputationMafia(); // la mafia no empieza en cero: de entrada te miran mal
        if (!after.getDefeatedBosses().isEmpty() || !after.getMentorContacts().isEmpty() || after.getReputationMafia() != freshMafia) {
            helper.fail("Se conservan jefes " + after.getDefeatedBosses() + ", mentores " + after.getMentorContacts()
                    + " o reputación " + after.getReputationMafia());
        }
        String slot = HatsuLookup.slotId(0);
        if (!after.getLearnedHatsu().equals(Set.of(slot)) || !after.getCustomHatsus().keySet().equals(Set.of(slot))
                || after.getCustomHatsu(slot).type() != NenType.CONJURER || !after.innate().dormantHatsu().equals(slot)) {
            helper.fail("No queda solo el Hatsu propio, dormido: " + after.getLearnedHatsu());
        }
        if (after.innate().rebirths() != 1 || after.innate().formerLevel() != 70 || !after.innate().mustChoose()) {
            helper.fail("No queda apuntado que ha renacido");
        }
        // Sin ningún Hatsu propio no sobrevive nada, y no debe fallar.
        NenCapability bare = new NenCapability();
        CompoundTag none = Rebirth.reborn(new NenCapability().serializeNBT(registries), Rebirth.survivor(bare, ""), 0.5, registries);
        bare.deserializeNBT(registries, none);
        if (!bare.innate().dormantHatsu().isEmpty() || !bare.getLearnedHatsu().isEmpty()) helper.fail("Aparece un Hatsu de la nada");
        helper.succeed();
    }

    /** El tercer acto empieza con un voto: solo lo propio, los tres huecos abiertos, y una sola vez. Se cumple con el fruto. */
    @GameTest(template = FLOOR)
    public static void thirdActStartsWithAVow(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        String slot = HatsuLookup.slotId(0);
        NenCapability cap = new NenCapability();
        cap.setCustomHatsu(slot, CustomHatsuData.defaultFor(NenType.EMITTER));
        cap.learnHatsu(slot);
        for (int times = 1; times <= 3; times++) {
            NenCapability after = new NenCapability();
            after.deserializeNBT(registries, Rebirth.reborn(cap.serializeNBT(registries), slot, 0.5, registries));
            boolean vow = times == 2;
            if (after.innate().rebirths() != times || after.expedition().vow().isSworn() != vow) {
                helper.fail("Al renacer por vez " + times + " el voto es " + after.expedition().vow());
            }
            if (Vow.sleeps(after, HatsuRegistry.get("nen_ball")) != vow || Vow.sleeps(after, HatsuLookup.resolve(after, slot))) {
                helper.fail("Con el voto duerme lo que no toca");
            }
            if (after.innate().dormantHatsu().isEmpty() != vow) helper.fail("En la vuelta " + times + " el Hatsu propio dormido es «" + after.innate().dormantHatsu() + "»");
            if (vow && HatsuCreatorUnlock.slotsFor(after) != 3) helper.fail("Con el voto el Creador tiene " + HatsuCreatorUnlock.slotsFor(after) + " huecos");
            if (vow) after.expedition().setVow(Vow.KEPT);
            cap = after;
        }
        if (!cap.expedition().vow().isKept() || HatsuCreatorUnlock.slotsFor(cap) != 3) helper.fail("Cumplir el voto no se recuerda en la siguiente vida");

        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        INenCapability own = NenCapabilityProvider.get(p);
        own.setNenUnlocked(true);
        own.expedition().setVow(Vow.SWORN);
        com.myhunterxh.expedition.BreathSeed.eat(p);
        if (!own.expedition().vow().isKept() || !own.nameless().owns(com.myhunterxh.nameless.Honor.PALABRA.id)
                || com.myhunterxh.hatsu.custom.Craft.of(own).gift() <= 0) helper.fail("Comer el fruto no cumple el voto");
        p.server.getPlayerList().remove(p);
        helper.succeed();
    }

    /** La cuenta de puntos, y que sobreviva al guardado, a la muerte y a la red. */
    @GameTest(template = FLOOR)
    public static void innatePointsAddUp(GameTestHelper helper) {
        valid(helper, build(InnateAbility.DEVORADOR, 2, 1, 0), true);
        valid(helper, build(InnateAbility.DEVORADOR, 3, 0, 0), false);
        valid(helper, build(InnateAbility.PULSO, 3, 1, 0, InnateOath.AURA_LENTA), true);
        valid(helper, build(InnateAbility.PULSO, 1, 1, 1, InnateOath.FRAGIL, InnateOath.SIN_ZETSU, InnateOath.AURA_LENTA), false);
        valid(helper, new InnateBuild(InnateAbility.PULSO, new int[]{-3, 0, 0}, Set.of(), ElementAffinity.NONE), false);
        valid(helper, new InnateBuild(InnateAbility.PULSO, new int[]{70_000, 0, 0}, Set.of(), ElementAffinity.NONE), false);
        valid(helper, new InnateBuild(InnateAbility.PULSO, new int[0], Set.of(), ElementAffinity.NONE), false);
        valid(helper, new InnateBuild(null, new int[3], Set.of(), ElementAffinity.NONE), false);
        valid(helper, new InnateBuild(InnateAbility.ELEMENTO, new int[3], Set.of(), ElementAffinity.NONE), false);
        valid(helper, InnateState.loadBuild(new CompoundTag()), false);

        NenCapability cap = new NenCapability();
        InnateState state = cap.innate();
        state.setRebirths(2);
        state.setFormerLevel(48);
        state.setDormantHatsu("custom:0");
        state.setDevoured("nen_ball", 3);
        state.setStolen("nen_wave");
        state.setBurn(18, 4, 90_000);
        state.see(InnateState.SEEN_DOOR);
        state.setBuild(build(InnateAbility.ELEMENTO, 2, 2, 1, InnateOath.FRAGIL, InnateOath.MANOS_VACIAS));
        CompoundTag want = state.save();
        var registries = helper.getLevel().registryAccess();

        NenCapability loaded = new NenCapability();
        loaded.deserializeNBT(registries, cap.serializeNBT(registries));
        NenCapability copied = new NenCapability();
        copied.copyFrom(cap);
        NenCapability synced = new NenCapability();
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries, ConnectionType.NEOFORGE);
        SyncNenDataPacket.CODEC.encode(buf, SyncNenDataPacket.of(1, cap));
        SyncNenDataPacket.CODEC.decode(buf).applyTo(synced);
        for (NenCapability each : List.of(loaded, copied, synced)) {
            if (!each.innate().save().equals(want)) helper.fail("Se pierde la habilidad nata: " + want + " -> " + each.innate().save());
        }
        copied.innate().setDevoured("", 0);
        if (!state.save().equals(want)) helper.fail("La copia al morir comparte datos con el original");
        helper.succeed();
    }

    private static void valid(GameTestHelper helper, InnateBuild build, boolean want) {
        if (build.isValid(0) != want) helper.fail(build + (want ? " no se acepta" : " se acepta"));
    }

    private static void near(GameTestHelper helper, String what, float got, float want) {
        if (Math.abs(got - want) > 0.01F) helper.fail(what + ": " + got + ", se esperaba " + want);
    }

    /** Lo que hace cada habilidad y cada contraparte. */
    @GameTest(template = FLOOR)
    public static void innateRulesApply(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setHunterXP(NenProgression.xpForLevel(30));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        HunterAttributes.apply(p, cap);
        float health = p.getMaxHealth();
        HatsuTechnique ball = HatsuRegistry.get("nen_ball");
        if (Innate.costMult(p, cap, ball) != 1.0F || Innate.boost(p, cap, ball).onBeat()) helper.fail("Sin habilidad nata algo cambia");

        cap.innate().setRebirths(1);
        cap.innate().setBuild(build(InnateAbility.ELEMENTO, 2, 0, 0, InnateOath.FRAGIL, InnateOath.MANOS_VACIAS));
        HunterAttributes.apply(p, cap);
        near(helper, "Cuerpo frágil", p.getMaxHealth(), health * (1 - NenConfig.COMMON.oathFragile.get().floatValue()));
        near(helper, "Dominio", Innate.costMult(p, cap, ball), 1 - (float) NenConfig.COMMON.innateDial(InnateAbility.ELEMENTO, 0, 2) / 100);
        p.getInventory().setItem(p.getInventory().selected, new ItemStack(Items.STICK));
        if (Innate.costMult(p, cap, ball) != 1.0F || Innate.blocked(p, cap) == null) helper.fail("Manos vacías no pide las manos vacías");
        p.getInventory().clearContent();

        cap.innate().setBuild(build(InnateAbility.PULSO, 0, 1, 0, InnateOath.SIN_ZETSU));
        HunterAttributes.apply(p, cap);
        near(helper, "Al quitar Cuerpo frágil", p.getMaxHealth(), health);
        if (ZetsuHandler.activate(p, cap)) helper.fail("Sin Zetsu deja entrar en Zetsu");
        String slot = HatsuLookup.slotId(0);
        cap.setCustomHatsu(slot, CustomHatsuData.defaultFor(NenType.ENHANCER));
        if (HatsuLookup.resolve(cap, slot) instanceof CustomHatsuTechnique own) {
            if (CustomHatsuCast.canCast(p, cap, own) != null) helper.fail("Un Hatsu propio despierto no se deja lanzar");
            cap.innate().setDormantHatsu(slot);
            if (CustomHatsuCast.canCast(p, cap, own) == null) helper.fail("El Hatsu dormido se deja lanzar");
        } else helper.fail("No se encuentra el Hatsu propio");
        int period = NenConfig.COMMON.pulsePeriod.get();
        if (Innate.beatDistance(period * 7L) != 0 || Innate.beatDistance(period * 7L - 2) != 2
                || Innate.beatDistance(period * 7L + period / 2) != period / 2) helper.fail("El compás del Pulso no cuadra");
        long wait = Math.floorMod(-helper.getLevel().getGameTime(), (long) period);
        helper.runAfterDelay(wait, () -> {
            Innate.Boost beat = Innate.boost(p, cap, ball);
            if (!beat.onBeat() || beat.cost() != 0.0F || beat.damage() <= 1.0F) helper.fail("En el latido no sale gratis: " + beat);
            Innate.afterCast(p, cap, beat);
            if (Innate.boost(p, cap, ball).onBeat()) helper.fail("El Pulso no descansa después de un latido");
            Innate.use(p);
            if (!Innate.boost(p, cap, ball).onBeat()) helper.fail("La tecla no abre todos los latidos");
            helper.getLevel().getServer().getPlayerList().remove(p);
            helper.succeed();
        });
    }

    /** La tecla del Devorador lanza lo guardado y gasta un uso. */
    @GameTest(template = FLOOR)
    public static void devouredTechniqueIsSpent(GameTestHelper helper) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.EMITTER);
        cap.setHunterXP(NenProgression.xpForLevel(40));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        cap.innate().setRebirths(1);
        cap.innate().setBuild(build(InnateAbility.DEVORADOR, 0, 1, 0));
        Innate.use(p);
        if (cap.getHatsuCooldown(Innate.COOLDOWN) > 0) helper.fail("Sin nada devorado gasta la recarga");
        cap.innate().setDevoured("nen_ball", 2);
        Innate.use(p);
        if (cap.innate().devouredUses() != 1 || cap.getCurrentAura() >= cap.getMaxAura()) {
            helper.fail("No lanza lo devorado: " + cap.innate().devouredUses() + " usos");
        }
        Innate.use(p);
        if (cap.innate().devouredUses() != 1) helper.fail("Se salta la recarga");
        cap.getHatsuCooldowns().clear();
        Innate.use(p);
        if (!cap.innate().devoured().isEmpty()) helper.fail("Quedan usos de más");
        if (HatsuTechnique.isCasting()) helper.fail("Se queda lanzando");
        helper.getLevel().getServer().getPlayerList().remove(p);
        helper.succeed();
    }

    /** Quien ya renació, con esa habilidad y el aura llena. */
    private static ServerPlayer reborn(GameTestHelper helper, InnateBuild build, int rebirths) {
        ServerPlayer p = MockPlayers.connect(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        p.setGameMode(GameType.SURVIVAL);
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.setNenUnlocked(true);
        cap.setNenType(NenType.ENHANCER);
        cap.setHunterXP(NenProgression.xpForLevel(40));
        NenProgression.recalculate(cap);
        cap.setCurrentAura(cap.getMaxAura());
        cap.innate().setRebirths(rebirths);
        cap.innate().setBuild(build);
        HunterAttributes.apply(p, cap);
        return p;
    }

    private static void leave(GameTestHelper helper, ServerPlayer p) { helper.getLevel().getServer().getPlayerList().remove(p); }

    /** Ojos encendidos: lo ajeno cuesta como lo propio y pega más; la vida máxima se gasta, con tope, y vuelve al amanecer. */
    @GameTest(template = FLOOR)
    public static void scarletEyesBurnUntilDawn(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, build(InnateAbility.OJOS, 0, 1, 0), 1);
        INenCapability cap = NenCapabilityProvider.get(p);
        HatsuTechnique ball = HatsuRegistry.get("nen_ball"), own = HatsuRegistry.get("aura_burst");
        float health = p.getMaxHealth(), foreign = cap.getNenType().costMultiplier(ball.type());
        if (foreign <= 1.0F || own.type() != cap.getNenType()) helper.fail("La prueba no compara tipos distintos");
        near(helper, "Apagados no cambian nada", Innate.costMult(p, cap, ball) * Innate.damageMult(p, cap, ball), 1);
        Innate.use(p);
        near(helper, "Lo ajeno cuesta como lo propio", foreign * Innate.costMult(p, cap, ball), 1);
        near(helper, "Filo", Innate.boost(p, cap, ball).damage(), 1 + (float) Innate.value(cap, 1) / 100);
        near(helper, "Lo propio no cambia", Innate.costMult(p, cap, own) * Innate.damageMult(p, cap, own), 1);
        double burn = Innate.value(cap, 2) / 100, most = NenConfig.COMMON.eyesMost.get();
        near(helper, "Vida gastada", p.getMaxHealth(), health * (float) (1 - burn));
        for (int i = 0; i < 6; i++) {
            cap.getHatsuCooldowns().clear();
            Innate.use(p);
        }
        near(helper, "Vida gastada como mucho", p.getMaxHealth(), health * (float) (1 - most));
        if (Innate.tickSecond(p, cap)) helper.fail("La vida vuelve sin que amanezca");
        cap.innate().setBurn(cap.innate().burn(), cap.innate().burnDay() - 1, 0);
        if (!Innate.tickSecond(p, cap)) helper.fail("Amanece y no pasa nada");
        near(helper, "Al amanecer", p.getMaxHealth(), health);
        leave(helper, p);
        helper.succeed();
    }

    /** Mano ladrona: solo a un rival de Nen malherido, y lo robado se queda hasta robar otra cosa. */
    @GameTest(template = FLOOR)
    public static void thiefKeepsWhatItTakes(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, build(InnateAbility.LADRONA, 0, 0, 0), 1);
        INenCapability cap = NenCapabilityProvider.get(p);
        Zombie foe = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 2, 5.0));
        foe.setHealth(1.0F);
        helper.runAfterDelay(2, () -> {
            Innate.use(p);
            if (!cap.innate().stolen().isEmpty()) helper.fail("Le roba una técnica a quien no tiene Nen");
            INenCapability theirs = NenCapabilityProvider.get(foe);
            theirs.setNenUnlocked(true);
            theirs.setNenType(NenType.EMITTER);
            foe.setHealth(foe.getMaxHealth());
            Innate.use(p);
            if (!cap.innate().stolen().isEmpty() || cap.getHatsuCooldown(Innate.COOLDOWN) > 0) helper.fail("Roba a quien está entero");
            foe.setHealth(foe.getMaxHealth() * (float) Innate.value(cap, 0) / 100 - 0.1F);
            Innate.use(p);
            HatsuTechnique tech = HatsuRegistry.get(cap.innate().stolen());
            if (tech == null || tech.type() != NenType.EMITTER) helper.fail("No roba una técnica suya: «" + cap.innate().stolen() + "»");
            Innate.use(p);
            if (cap.getCurrentAura() < cap.getMaxAura()) helper.fail("La lanza nada más robarla");
            // Con una fija, que la que toque puede no salir sin objetivo.
            cap.innate().setStolen("nen_ball");
            HatsuTechnique ball = HatsuRegistry.get("nen_ball");
            for (int i = 0; i < 2; i++) {
                cap.getHatsuCooldowns().clear();
                cap.setCurrentAura(cap.getMaxAura());
                Innate.use(p);
                near(helper, "Lo que cuesta lo robado", cap.getMaxAura() - cap.getCurrentAura(), ball.realCost(cap) * (float) Innate.value(cap, 1) / 100);
            }
            if (cap.getHatsuCooldown(Innate.COOLDOWN) < Math.max(NenConfig.COMMON.thiefSeconds.get() * 20, ball.cooldownTicks())) helper.fail("Se recarga antes de tiempo");
            if (!cap.innate().stolen().equals("nen_ball")) helper.fail("Lo robado se gasta");
            leave(helper, p);
            helper.succeed();
        });
    }

    /** Hilo de vida: cura a los suyos y a nadie más, y sujeta una vez a quien cae. */
    @GameTest(template = FLOOR)
    public static void threadHoldsTheFallen(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, build(InnateAbility.HILO, 1, 0, 0), 1);
        INenCapability cap = NenCapabilityProvider.get(p);
        Wolf pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new Vec3(4.5, 2, 2.5));
        Zombie foe = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 2, 5.0));
        pet.tame(p);
        helper.runAfterDelay(2, () -> {
            Innate.use(p);
            if (cap.getHatsuCooldown(Innate.COOLDOWN) > 0) helper.fail("Cose sin heridas");
            for (LivingEntity e : List.of(p, pet, foe)) e.setHealth(2.0F);
            Innate.use(p);
            float part = (float) Innate.value(cap, 0) / 100;
            near(helper, "Se cura", p.getHealth(), 2 + p.getMaxHealth() * part);
            near(helper, "Cura al lobo", pet.getHealth(), 2 + pet.getMaxHealth() * part);
            near(helper, "No cura al enemigo", foe.getHealth(), 2);
            ServerLevel level = helper.getLevel();
            foe.hurtServer(level, p.damageSources().generic(), 1000);
            if (foe.isAlive() || cap.getHatsuCooldown(Innate.KNOT) > 0) helper.fail("El nudo sujeta a un enemigo");
            pet.hurtServer(level, p.damageSources().generic(), 1000);
            if (!pet.isAlive() || cap.getHatsuCooldown(Innate.KNOT) == 0) helper.fail("El nudo no sujeta al lobo");
            pet.invulnerableTime = 0;
            pet.removeAllEffects();
            pet.hurtServer(level, p.damageSources().generic(), 1000);
            if (pet.isAlive()) helper.fail("El nudo sujeta dos veces seguidas");
            leave(helper, p);
            helper.succeed();
        });
    }

    /** Sangre de asesino: lo que no le hace nada, lo que le dura menos y el golpe que nadie ve venir. */
    @GameTest(template = FLOOR)
    public static void assassinStrikesUnseen(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, build(InnateAbility.SANGRE, 1, 1, 0), 1);
        INenCapability cap = NenCapabilityProvider.get(p);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200));
        if (p.hasEffect(MobEffects.POISON)) helper.fail("El veneno le hace algo");
        MobEffectInstance weak = p.getEffect(MobEffects.WEAKNESS), good = p.getEffect(MobEffects.DAMAGE_RESISTANCE);
        int want = (int) (200 * (1 - Innate.value(cap, 1) / 100));
        if (weak == null || Math.abs(weak.getDuration() - want) > 1) helper.fail("La Debilidad le dura " + (weak == null ? "nada" : weak.getDuration()) + ", y no " + want);
        if (good == null || good.getDuration() < 199) helper.fail("Lo bueno también le dura menos");
        // Por el evento: a un jugador recién conectado no se le puede herir, y la prueba no diría nada.
        if (!NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(p, new DamageContainer(p.damageSources().lightningBolt(), 5))).isCanceled()) helper.fail("Un rayo le hace daño");
        if (NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(p, new DamageContainer(p.damageSources().inFire(), 5))).isCanceled()) helper.fail("El fuego no le hace daño");

        Zombie foe = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 2, 5.0));
        float more = 1 + (float) Innate.value(cap, 0) / 100;
        near(helper, "Sin que le vea", Innate.opening(p, cap, foe), more);
        foe.setTarget(p);
        near(helper, "Viéndole venir", Innate.opening(p, cap, foe), 1);
        Innate.use(p);
        if (foe.getTarget() == p) helper.fail("La sombra no le quita de encima al que le perseguía");
        foe.setTarget(p);
        near(helper, "Desde la sombra", Innate.opening(p, cap, foe), more);
        leave(helper, p);
        helper.succeed();
    }

    /** El espejo: cada renacer deja lo suyo una vez, y no se puede llevar lo que aún no toca. */
    @GameTest(template = FLOOR)
    public static void rebirthsLeaveKeepsakes(GameTestHelper helper) {
        ServerPlayer p = reborn(helper, build(InnateAbility.PULSO, 1, 1, 0), 3);
        INenCapability cap = NenCapabilityProvider.get(p);
        Keepsakes.tickSecond(p, cap);
        if (cap.prestige().gifts() != 3 || !cap.nameless().owns(Keepsake.VOLVIO.id) || cap.nameless().owns(Keepsake.CINCO_VIDAS.id)) helper.fail("No se entrega lo que toca");
        for (Keepsake k : Keepsake.values()) {
            PrestigeGear.act(p, PrestigeActionPacket.Kind.WEAR, k.id);
            if (k.isWorn(cap) != (k.rebirths <= 3)) helper.fail(k + ": " + (k.isWorn(cap) ? "se lleva sin haber renacido bastante" : "no se puede llevar"));
        }
        if (Keepsake.ESPALDA.isWorn(cap)) helper.fail("Se llevan dos posturas a la vez");
        PrestigeGear.act(p, PrestigeActionPacket.Kind.WEAR, Keepsake.SUELO.id);
        if (Keepsake.SUELO.isWorn(cap)) helper.fail("Lo puesto no se puede quitar");

        // El segundo uso de Shu, en las herramientas y no en las armas.
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE), sword = new ItemStack(Items.IRON_SWORD);
        for (ItemStack s : List.of(pick, sword)) NenImbuedItem.imbuePermanent(s, NenType.ENHANCER);
        cap.setShuApp(ShuCategory.PICKAXE.key(), ShuApp.VEIN.id());
        cap.setShuApp(ShuCategory.PICKAXE.secondKey(), ShuApp.FORTUNE_PLUS.id());
        cap.setShuApp(ShuCategory.SWORD.key(), ShuApp.BLEED.id());
        cap.setShuApp(ShuCategory.SWORD.secondKey(), ShuApp.LIFESTEAL.id());
        if (ShuEffects.all(p, pick).size() != 1) helper.fail("El segundo uso llega antes del cuarto renacer");
        cap.innate().setRebirths(4);
        if (!ShuEffects.has(p, pick, ShuApp.VEIN) || !ShuEffects.has(p, pick, ShuApp.FORTUNE_PLUS)) helper.fail("El pico no lleva los dos usos");
        if (ShuEffects.all(p, sword).size() != 1) helper.fail("Una espada lleva dos usos");
        leave(helper, p);
        helper.succeed();
    }

    /** De vuelta arriba: el Hatsu dormido, la experiencia más rápida y los objetos que piden rango. */
    @GameTest(template = FLOOR)
    public static void climbingBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        INenCapability cap = NenCapabilityProvider.get(player);
        cap.setNenUnlocked(true);
        String slot = HatsuLookup.slotId(0);
        cap.setCustomHatsu(slot, CustomHatsuData.defaultFor(NenType.ENHANCER));
        ItemStack talisman = new ItemStack(ModItems.TALISMAN_ENHANCER.get()), apple = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
        if (GearLimit.missing(player, talisman) != null) helper.fail("El límite de equipo afecta a quien no ha renacido");

        cap.innate().setRebirths(1);
        cap.innate().setFormerLevel(50);
        cap.setHunterXP(0);
        NenProgression.recalculate(cap);
        cap.addHunterXP(10);
        if (cap.getHunterXP() != (int) Math.round(10 * NenConfig.COMMON.rebirthXp.get())) helper.fail("No aprende más deprisa: " + cap.getHunterXP());
        if (GearLimit.missing(player, talisman) != HunterRank.STAR_2) helper.fail("Recién renacido puede usar un talismán");
        if (GearLimit.missing(player, apple) != null) helper.fail("Se limita un objeto de Minecraft");

        cap.setHunterXP(NenProgression.xpForLevel(50));
        NenProgression.recalculate(cap);
        int now = cap.getHunterXP();
        cap.addHunterXP(10);
        if (cap.getHunterXP() != now + 10) helper.fail("Sigue aprendiendo más deprisa por encima de su nivel de antes");
        if (GearLimit.missing(player, talisman) != null) helper.fail("Con rango de sobra no deja usar un talismán");
        helper.succeed();
    }
}
