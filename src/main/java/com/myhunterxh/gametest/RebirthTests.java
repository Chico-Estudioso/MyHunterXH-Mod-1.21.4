package com.myhunterxh.gametest;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.hatsu.custom.CustomHatsuCast;
import com.myhunterxh.hatsu.custom.CustomHatsuData;
import com.myhunterxh.hatsu.custom.CustomHatsuTechnique;
import com.myhunterxh.hatsu.custom.HatsuLookup;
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
import com.myhunterxh.network.SyncNenDataPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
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
        if (Innate.costMult(p, cap) != 1.0F || Innate.boost(p, cap).onBeat()) helper.fail("Sin habilidad nata algo cambia");

        cap.innate().setRebirths(1);
        cap.innate().setBuild(build(InnateAbility.ELEMENTO, 2, 0, 0, InnateOath.FRAGIL, InnateOath.MANOS_VACIAS));
        HunterAttributes.apply(p, cap);
        near(helper, "Cuerpo frágil", p.getMaxHealth(), health * (1 - NenConfig.COMMON.oathFragile.get().floatValue()));
        near(helper, "Dominio", Innate.costMult(p, cap), 1 - (float) NenConfig.COMMON.innateDial(InnateAbility.ELEMENTO, 0, 2) / 100);
        p.getInventory().setItem(p.getInventory().selected, new ItemStack(Items.STICK));
        if (Innate.costMult(p, cap) != 1.0F || Innate.blocked(p, cap) == null) helper.fail("Manos vacías no pide las manos vacías");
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
            Innate.Boost beat = Innate.boost(p, cap);
            if (!beat.onBeat() || beat.cost() != 0.0F || beat.damage() <= 1.0F) helper.fail("En el latido no sale gratis: " + beat);
            Innate.afterCast(p, cap, beat);
            if (Innate.boost(p, cap).onBeat()) helper.fail("El Pulso no descansa después de un latido");
            Innate.use(p);
            if (!Innate.boost(p, cap).onBeat()) helper.fail("La tecla no abre todos los latidos");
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
