package com.myhunterxh.hunt;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.entity.CarcassEntity;
import com.myhunterxh.hunt.alpha.AlphaKind;
import com.myhunterxh.hunt.game.Recording;
import com.myhunterxh.items.HuntKnifeItem;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.HunterRole;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.innate.GearLimit;
import com.myhunterxh.nen.system.HunterAttributes;
import com.myhunterxh.nen.system.NenProgression;
import com.myhunterxh.nen.system.RoleAttributes;
import com.myhunterxh.nen.system.StarTrials;
import com.myhunterxh.network.HarvestResultPacket;
import com.myhunterxh.network.HuntSyncPacket;
import com.myhunterxh.network.OpenHarvestPacket;
import com.myhunterxh.shu.ShuApp;
import com.myhunterxh.shu.ShuCategory;
import com.myhunterxh.shu.ShuEffects;
import com.myhunterxh.shu.ShuMastery;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.stream.IntStream;

/** El despiece visto desde el servidor: quién puede, qué nota saca cada parte y qué se lleva. */
public final class Harvest {

    /** Lo que se usa para cortar: el objeto, en qué mano y lo que ensancha las zonas buenas. */
    public record Tool(ItemStack stack, EquipmentSlot slot, double steady) {}

    private static final double REACH = 8.0;
    /** La nota de cada parte si los minijuegos están apagados. */
    private static final int NO_GAME = 50;

    private Harvest() {}

    /** El cuchillo que lleva en la mano, o el hacha con Despellejar. Null si no tiene con qué. */
    public static Tool tool(Player p) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = p.getItemInHand(hand);
            if (held.getItem() instanceof HuntKnifeItem knife && GearLimit.missing(p, held) == null) {
                return new Tool(held, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, knife.steady() + trained(p));
            }
        }
        ItemStack axe = p.getMainHandItem();
        return ShuEffects.has(p, axe, ShuApp.SKINNING)
                ? new Tool(axe, EquipmentSlot.MAINHAND, NenConfig.COMMON.huntSkinningSteady.get() + trained(p)) : null;
    }

    private static double trained(Player p) { return Trick.has(p, Trick.PULSO) ? Trick.STEADY : 0; }

    public static boolean carriesKnife(Player p) {
        return tool(p) != null || p.getInventory().hasAnyMatching(s -> s.getItem() instanceof HuntKnifeItem);
    }

    public static void open(ServerPlayer p, CarcassEntity body) {
        Prey prey = body.prey();
        if (prey == null) return;
        if (!body.belongsTo(p)) {
            p.displayClientMessage(Component.translatable("hunt.myhunterxh.not_yours"), true);
            return;
        }
        Tool tool = tool(p);
        if (tool == null) {
            p.displayClientMessage(Component.translatable("hunt.myhunterxh.no_knife"), true);
            return;
        }
        body.setSteady(tool.steady());
        PacketDistributor.sendToPlayer(p, new OpenHarvestPacket(body.getId(), prey.id(), body.preyLevel(), body.wounds(), body.unseen(),
                body.results(), body.seed(), tool.steady(), tool.stack().copyWithCount(1), body.secondsLeft(), NenConfig.COMMON.huntGames.get(),
                Trick.spoil(p, NenConfig.COMMON.huntSpoil.get())));
    }

    /** La semilla de cada minijuego: la misma en los dos lados. */
    public static long seedOf(long body, int part) { return body + 7919L * part; }

    /** Saca una parte con la partida que ha jugado. Cada una se intenta una sola vez. */
    public static void take(ServerPlayer p, int entityId, int part, int[] samples) {
        if (!(p.level().getEntity(entityId) instanceof CarcassEntity body) || !body.isReady() || !body.belongsTo(p)) return;
        Prey prey = body.prey();
        if (prey == null || part < 0 || part >= prey.parts().size() || body.results()[part] != CarcassEntity.UNTOUCHED
                || p.distanceToSqr(body) > REACH * REACH) return;
        Tool tool = tool(p);
        if (tool == null) return;
        PartKind kind = prey.parts().get(part);
        int score = NenConfig.COMMON.huntGames.get()
                ? Recording.replay(kind.game.start(seedOf(body.seed(), part), body.preyLevel(), body.steady()), samples) : NO_GAME;
        Grade grade = Grade.ceiling(body.preyLevel()).with(note(kind, score, body.wounds(), body.unseen(), Trick.spoil(p, NenConfig.COMMON.huntSpoil.get())));
        if (grade == null && Trick.has(p, Trick.TODO) && body.salvage()) grade = Grade.D;
        body.settle(part, grade);
        if (tool.stack().getItem() instanceof HuntKnifeItem) tool.stack().hurtAndBreak(1, p, tool.slot());
        else ShuMastery.record(p, ShuCategory.AXE);

        int jenny = 0;
        boolean better = false, studied = false;
        if (grade != null) {
            INenCapability cap = NenCapabilityProvider.get(p);
            jenny = reward(p, cap, prey, kind, grade);
            StarTrials.hunted(cap, prey.id(), grade);
            feats(cap.hunt(), body, prey, grade);
            boolean before = cap.hunt().isStudied(prey);
            better = cap.hunt().record(prey.id(), kind, grade);
            studied = !before && cap.hunt().isStudied(prey);
            if (studied) study(p, cap, prey);
            cap.addHunterXP(NenConfig.COMMON.huntXp[grade.ordinal()].get());
            NenProgression.recalculate(cap);
            NenCapabilityProvider.sync(p);
            HuntSyncPacket.send(p); // también cambian las cuentas de los trucos
        }
        p.level().playSound(null, body.blockPosition(), ModSounds.vanilla(grade == null ? "entity.item.break" : "entity.item.pickup"),
                SoundSource.PLAYERS, 0.8F, grade == null ? 0.7F : 1.0F);
        PacketDistributor.sendToPlayer(p, new HarvestResultPacket(part, score, grade == null ? CarcassEntity.LOST : grade.ordinal(), jenny, better, studied));
    }

    /** Apunta lo que cuenta para los trucos de Mauro. Lo que se mira del cuerpo entero, solo con la última parte. */
    private static void feats(HuntState s, CarcassEntity body, Prey prey, Grade grade) {
        if (grade.atLeast(Grade.C)) s.did(Trick.Feat.GOOD);
        if (grade.atLeast(Grade.B)) s.did(Trick.Feat.FINE);
        int[] now = body.results();
        if (IntStream.of(now).filter(r -> r >= 0).count() == 1) { // la primera que sale de este cuerpo
            if (body.unseen()) s.did(Trick.Feat.SURPRISE);
            if (prey.kind() == Prey.Kind.ALPHA) s.did(Trick.Feat.ALPHA);
        }
        if (IntStream.of(now).allMatch(r -> r >= 0)) s.did(Trick.Feat.CLEAN);
    }

    /** De 0 a 1: el pulso, menos lo que se estropeó al vencerla. */
    public static double note(PartKind kind, int score, float[] wounds, boolean unseen, double spoil) {
        return score / 100.0 * (1.0 - spoil * kind.spoiled(wounds, unseen));
    }

    /** Entrega la pieza. La bolsa de una persona se abre ahí mismo: devuelve el Jenny que llevaba. */
    private static int reward(ServerPlayer p, INenCapability cap, Prey prey, PartKind kind, Grade grade) {
        if (kind == PartKind.POUCH) {
            int jenny = NenConfig.COMMON.huntJenny[grade.ordinal()].get();
            cap.addJenny(jenny);
            return jenny;
        }
        boolean twice = prey.kind() != Prey.Kind.PERSON && cap.hunt().knows(Trick.DOBLE) && p.getRandom().nextInt(Trick.TWICE) == 0;
        give(p, HuntPartItem.create(kind, prey.id(), grade, twice ? 2 : 1));
        AlphaKind alpha = prey.alpha();
        if (alpha != null && kind == alpha.trophyPart && grade.atLeast(Grade.B)) {
            for (String id : alpha.trophies) give(p, new ItemStack(BuiltInRegistries.ITEM.getValue(com.myhunterxh.MyHunterXH.id(id))));
        }
        return 0;
    }

    static void give(ServerPlayer p, ItemStack stack) { com.myhunterxh.prestige.Pouch.give(p, stack); }

    /** Estudio completo: puntos, prestigio y, si es una alfa, su instinto. */
    private static void study(ServerPlayer p, INenCapability cap, Prey prey) {
        p.sendSystemMessage(Component.translatable("hunt.myhunterxh.studied", prey.name()).withStyle(ChatFormatting.GOLD));
        Instinct instinct = prey.instinct();
        if (instinct != null) {
            p.sendSystemMessage(Component.translatable("hunt.myhunterxh.instinct_learned", Component.translatable(instinct.key()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            if (cap.hunt().worn().size() < HuntState.slots(cap.innate().rebirths())) cap.hunt().toggle(instinct, HuntState.slots(cap.innate().rebirths()));
        }
        int each = NenConfig.COMMON.huntStudiesPerReward.get();
        // Las corrientes dan premio de tres en tres: solo en la que cierra el grupo.
        if ((prey.big() || cap.hunt().studied(false) % each == 0) && cap.getHunterRole() != HunterRole.NONE) {
            cap.addRolePrestige(cap.getHunterRole(), 1);
            RoleAttributes.apply(p, cap);
        }
        HunterAttributes.refreshPoints(p, cap);
    }

    /** Pone o quita un instinto desde el cuaderno. */
    public static void toggleInstinct(ServerPlayer p, String id) {
        Instinct i = Instinct.byId(id);
        if (i == null) return;
        INenCapability cap = NenCapabilityProvider.get(p);
        cap.hunt().toggle(i, HuntState.slots(cap.innate().rebirths()));
        HuntSyncPacket.send(p);
    }

    /** Entrega una insignia: a la Asociación si era de un criminal, o al hampa si era de un Cazador. */
    public static int turnInBadge(ServerPlayer p, String preyId, Grade grade) {
        INenCapability cap = NenCapabilityProvider.get(p);
        int rep = NenConfig.COMMON.huntReputation[grade.ordinal()].get();
        if (isHunter(preyId)) cap.addReputationMafia(rep);
        else cap.addReputationAssociation(rep);
        NenCapabilityProvider.sync(p);
        return rep;
    }

    public static boolean isHunter(String preyId) {
        return preyId.contains(":cazador_") && !preyId.endsWith("renegado");
    }

    /** Objeto que representa una parte en las pantallas. */
    public static ItemStack icon(PartKind kind) {
        return new ItemStack(kind == PartKind.POUCH ? ModItems.JENNY.get() : ModItems.HUNT_PARTS.get(kind).get());
    }
}
