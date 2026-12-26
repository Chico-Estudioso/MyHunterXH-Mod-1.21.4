package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Paquete servidor -> cliente: replica el estado de Nen de una entidad en el cliente
 * para HUD, particulas y percepcion (Gyo). El cliente solo lee estos datos.
 */
public record SyncNenDataPacket(
        int entityId,
        String nenType,
        String elementAffinity,
        boolean nenUnlocked,
        boolean nenActivated,
        String activeTechnique,
        float currentAura,
        float maxAura,
        int hunterXP,
        String hunterRank,
        int hunterLevel,
        int hunterSpecialization,
        boolean examCompleted,
        int examPhase,
        int collapseLockout,
        int renActiveTicks,
        int renCooldownTicks,
        boolean enActive,
        int gyoActiveTicks,
        int gyoCooldownTicks,
        List<String> learnedHatsu,
        Map<String, Integer> hatsuCooldowns,
        boolean defeatedMeruem,
        int reputationAssociation,
        int reputationMafia,
        int reputationAnts,
        int jenny,
        int starFragments,
        int missionsCompleted,
        String missionType,
        String missionTarget,
        int missionRequired,
        int missionProgress,
        boolean missionGivesFragment,
        String hunterRole,
        int activeRolePrestige,
        List<String> equippedHatsus,
        int nenXpSpent,
        int renRecordTicks,
        int meditationXpToday,
        int sparCooldownTicks,
        int sparWins,
        int meditationXpTotal,
        int arenaFloor,
        List<String> completedAchievements,
        Map<String, Integer> abilityUsage,
        List<String> unlockedUmbrellas,
        List<String> completedTrust,
        List<String> defeatedBosses,
        List<String> mentorContacts,
        net.minecraft.nbt.CompoundTag bonds,
        List<String> learnedUpgrades,
        Map<String, Integer> ownedCards,
        boolean hatsuTreeUnlocked,
        boolean characterCreated,
        String equippedMau,
        List<String> unlockedMaus,
        List<Integer> attributes,
        int storyStage,
        String storyChapter,
        int storyProgress,
        String storyChoice,
        net.minecraft.nbt.CompoundTag innate,
        Map<String, Integer> mentorLoyalty,
        String auraTint,
        net.minecraft.nbt.CompoundTag stars,
        net.minecraft.nbt.CompoundTag coliseum,
        net.minecraft.nbt.CompoundTag talk,
        int quickOff
) implements CustomPacketPayload {

    public static final Type<SyncNenDataPacket> TYPE =
            new Type<>(MyHunterXH.id("sync_nen_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncNenDataPacket> CODEC =
            StreamCodec.of(SyncNenDataPacket::encode, SyncNenDataPacket::decode);

    public static SyncNenDataPacket of(int entityId, INenCapability cap) {
        return new SyncNenDataPacket(
                entityId,
                cap.getNenType().getSerialName(),
                cap.getElementAffinity().getSerialName(),
                cap.isNenUnlocked(),
                cap.isNenActivated(),
                cap.getActiveTechnique().getSerialName(),
                cap.getCurrentAura(),
                cap.getMaxAura(),
                cap.getHunterXP(),
                cap.getHunterRank().getSerialName(),
                cap.getHunterLevel(),
                cap.getHunterSpecialization(),
                cap.isExamCompleted(),
                cap.getExamPhase(),
                cap.getCollapseLockout(),
                cap.getRenActiveTicks(),
                cap.getRenCooldownTicks(),
                cap.isEnActive(),
                cap.getGyoActiveTicks(),
                cap.getGyoCooldownTicks(),
                new ArrayList<>(cap.getLearnedHatsu()),
                new HashMap<>(cap.getHatsuCooldowns()),
                cap.isDefeatedMeruem(),
                cap.getReputationAssociation(),
                cap.getReputationMafia(),
                cap.getReputationAnts(),
                cap.getJenny(),
                cap.getStarFragments(),
                cap.getMissionsCompleted(),
                cap.getMissionType(),
                cap.getMissionTarget(),
                cap.getMissionRequired(),
                cap.getMissionProgress(),
                cap.isMissionGivesFragment(),
                cap.getHunterRole().getSerialName(),
                cap.getActiveRolePrestige(),
                new ArrayList<>(cap.getEquippedHatsus()),
                cap.getNenXpSpent(),
                cap.getRenRecordTicks(),
                cap.getMeditationXpToday(),
                cap.getSparCooldownTicks(),
                cap.getSparWins(),
                cap.getMeditationXpTotal(),
                cap.getArenaFloor(),
                new ArrayList<>(cap.getCompletedAchievements()),
                new HashMap<>(cap.getAbilityUsage()),
                new ArrayList<>(cap.getUnlockedUmbrellas()),
                new ArrayList<>(cap.getCompletedTrust()),
                new ArrayList<>(cap.getDefeatedBosses()),
                new ArrayList<>(cap.getMentorContacts()),
                cap.bonds().save(),
                new ArrayList<>(cap.getLearnedUpgrades()),
                new HashMap<>(cap.getOwnedCards()),
                cap.isHatsuTreeUnlocked(),
                cap.isCharacterCreated(),
                cap.getEquippedMau(),
                new ArrayList<>(cap.getUnlockedMaus()),
                com.myhunterxh.nen.system.HunterAttributes.pack(cap),
                cap.getStoryStage(),
                cap.getStoryChapter(),
                cap.getStoryProgress(),
                cap.getStoryChoice(),
                cap.innate().save(),
                loyalties(cap),
                cap.nameless().tint(),
                cap.stars().save(),
                cap.coliseum().save(),
                cap.talk().save(),
                cap.getQuickOff());
    }

    /** Aplica los campos recibidos sobre una capability del lado cliente. */
    public void applyTo(INenCapability cap) {
        cap.setNenType(NenType.byName(nenType));
        cap.setElementAffinity(com.myhunterxh.nen.ElementAffinity.byName(elementAffinity));
        cap.setNenUnlocked(nenUnlocked);
        cap.setNenActivated(nenActivated);
        cap.setActiveTechnique(NenTechnique.byName(activeTechnique));
        cap.setMaxAura(maxAura);
        cap.setCurrentAura(currentAura);
        cap.setHunterXP(hunterXP);
        cap.setHunterRank(HunterRank.byName(hunterRank));
        cap.setHunterLevel(hunterLevel);
        cap.setHunterSpecialization(hunterSpecialization);
        cap.setExamCompleted(examCompleted);
        cap.setExamPhase(examPhase);
        cap.setCollapseLockout(collapseLockout);
        cap.setRenActiveTicks(renActiveTicks);
        cap.setRenCooldownTicks(renCooldownTicks);
        cap.setEnActive(enActive);
        cap.setGyoActiveTicks(gyoActiveTicks);
        cap.setGyoCooldownTicks(gyoCooldownTicks);
        cap.getLearnedHatsu().clear();
        cap.getLearnedHatsu().addAll(learnedHatsu);
        cap.getHatsuCooldowns().clear();
        cap.getHatsuCooldowns().putAll(hatsuCooldowns);
        cap.setEquippedHatsus(equippedHatsus);
        cap.setDefeatedMeruem(defeatedMeruem);
        cap.setReputationAssociation(reputationAssociation);
        cap.setReputationMafia(reputationMafia);
        cap.setReputationAnts(reputationAnts);
        cap.setJenny(jenny);
        cap.setStarFragments(starFragments);
        cap.setMissionsCompleted(missionsCompleted);
        cap.setMissionType(missionType);
        cap.setMissionTarget(missionTarget);
        cap.setMissionRequired(missionRequired);
        cap.setMissionProgress(missionProgress);
        cap.setMissionGivesFragment(missionGivesFragment);
        com.myhunterxh.nen.HunterRole role = com.myhunterxh.nen.HunterRole.byName(hunterRole);
        cap.setHunterRole(role);
        cap.setRolePrestige(role, activeRolePrestige);
        cap.setNenXpSpent(nenXpSpent);
        cap.setRenRecordTicks(renRecordTicks);
        cap.setMeditationXpToday(meditationXpToday);
        cap.setSparCooldownTicks(sparCooldownTicks);
        cap.setSparWins(sparWins);
        cap.setMeditationXpTotal(meditationXpTotal);
        cap.setArenaFloor(arenaFloor);
        cap.getCompletedAchievements().clear();
        cap.getCompletedAchievements().addAll(completedAchievements);
        cap.getAbilityUsage().clear();
        cap.getAbilityUsage().putAll(abilityUsage);
        cap.getUnlockedUmbrellas().clear();
        cap.getUnlockedUmbrellas().addAll(unlockedUmbrellas);
        cap.getCompletedTrust().clear();
        cap.getCompletedTrust().addAll(completedTrust);
        cap.getDefeatedBosses().clear();
        cap.getDefeatedBosses().addAll(defeatedBosses);
        cap.getMentorContacts().clear();
        cap.getMentorContacts().addAll(mentorContacts);
        cap.bonds().load(bonds);
        cap.getLearnedUpgrades().clear();
        cap.getLearnedUpgrades().addAll(learnedUpgrades);
        cap.getOwnedCards().clear();
        cap.getOwnedCards().putAll(ownedCards);
        cap.setHatsuTreeUnlocked(hatsuTreeUnlocked);
        cap.setCharacterCreated(characterCreated);
        cap.setEquippedMau(equippedMau);
        cap.getUnlockedMaus().clear();
        cap.getUnlockedMaus().addAll(unlockedMaus);
        com.myhunterxh.nen.system.HunterAttributes.unpack(cap, attributes);
        cap.setStoryStage(storyStage);
        cap.setStoryChapter(storyChapter);
        cap.setStoryProgress(storyProgress);
        cap.setStoryChoice(storyChoice);
        cap.innate().load(innate);
        cap.nameless().setTint(auraTint);
        cap.stars().load(stars);
        cap.coliseum().load(coliseum);
        cap.talk().load(talk);
        cap.setQuickOff(quickOff);
        mentorLoyalty.forEach((id, points) -> cap.addMentorLoyalty(id, points - cap.getMentorLoyalty(id)));
    }

    /** La lealtad con cada mentor de paraguas: el árbol la necesita para decir qué falta. */
    private static Map<String, Integer> loyalties(INenCapability cap) {
        Map<String, Integer> out = new HashMap<>();
        for (var t : com.myhunterxh.mentor.Teacher.values()) out.put(t.id, cap.getMentorLoyalty(t.id));
        return out;
    }

    private static void encode(RegistryFriendlyByteBuf buf, SyncNenDataPacket p) {
        buf.writeVarInt(p.entityId);
        buf.writeUtf(p.nenType);
        buf.writeUtf(p.elementAffinity);
        buf.writeBoolean(p.nenUnlocked);
        buf.writeBoolean(p.nenActivated);
        buf.writeUtf(p.activeTechnique);
        buf.writeFloat(p.currentAura);
        buf.writeFloat(p.maxAura);
        buf.writeVarInt(p.hunterXP);
        buf.writeUtf(p.hunterRank);
        buf.writeVarInt(p.hunterLevel);
        buf.writeVarInt(p.hunterSpecialization);
        buf.writeBoolean(p.examCompleted);
        buf.writeVarInt(p.examPhase);
        buf.writeVarInt(p.collapseLockout);
        buf.writeVarInt(p.renActiveTicks);
        buf.writeVarInt(p.renCooldownTicks);
        buf.writeBoolean(p.enActive);
        buf.writeVarInt(p.gyoActiveTicks);
        buf.writeVarInt(p.gyoCooldownTicks);
        buf.writeVarInt(p.learnedHatsu.size());
        for (String id : p.learnedHatsu) {
            buf.writeUtf(id);
        }
        buf.writeVarInt(p.hatsuCooldowns.size());
        for (Map.Entry<String, Integer> e : p.hatsuCooldowns.entrySet()) {
            buf.writeUtf(e.getKey());
            buf.writeVarInt(e.getValue());
        }
        buf.writeBoolean(p.defeatedMeruem);
        buf.writeVarInt(p.reputationAssociation);
        buf.writeVarInt(p.reputationMafia);
        buf.writeVarInt(p.reputationAnts);
        buf.writeVarInt(p.jenny);
        buf.writeVarInt(p.starFragments);
        buf.writeVarInt(p.missionsCompleted);
        buf.writeUtf(p.missionType);
        buf.writeUtf(p.missionTarget);
        buf.writeVarInt(p.missionRequired);
        buf.writeVarInt(p.missionProgress);
        buf.writeBoolean(p.missionGivesFragment);
        buf.writeUtf(p.hunterRole);
        buf.writeVarInt(p.activeRolePrestige);
        buf.writeVarInt(p.equippedHatsus.size());
        for (String id : p.equippedHatsus) {
            buf.writeUtf(id);
        }
        buf.writeVarInt(p.nenXpSpent);
        buf.writeVarInt(p.renRecordTicks);
        buf.writeVarInt(p.meditationXpToday);
        buf.writeVarInt(p.sparCooldownTicks);
        buf.writeVarInt(p.sparWins);
        buf.writeVarInt(p.meditationXpTotal);
        buf.writeVarInt(p.arenaFloor);
        buf.writeVarInt(p.completedAchievements.size());
        for (String id : p.completedAchievements) {
            buf.writeUtf(id);
        }
        buf.writeVarInt(p.abilityUsage.size());
        for (Map.Entry<String, Integer> e : p.abilityUsage.entrySet()) {
            buf.writeUtf(e.getKey());
            buf.writeVarInt(e.getValue());
        }
        buf.writeVarInt(p.unlockedUmbrellas.size());
        for (String id : p.unlockedUmbrellas) {
            buf.writeUtf(id);
        }
        buf.writeVarInt(p.completedTrust.size());
        for (String id : p.completedTrust) {
            buf.writeUtf(id);
        }
        buf.writeCollection(p.defeatedBosses, net.minecraft.network.FriendlyByteBuf::writeUtf);
        buf.writeCollection(p.mentorContacts, net.minecraft.network.FriendlyByteBuf::writeUtf);
        buf.writeNbt(p.bonds);
        buf.writeVarInt(p.learnedUpgrades.size());
        for (String id : p.learnedUpgrades) {
            buf.writeUtf(id);
        }
        buf.writeVarInt(p.ownedCards.size());
        for (Map.Entry<String, Integer> e : p.ownedCards.entrySet()) {
            buf.writeUtf(e.getKey());
            buf.writeVarInt(e.getValue());
        }
        buf.writeBoolean(p.hatsuTreeUnlocked);
        buf.writeBoolean(p.characterCreated);
        buf.writeUtf(p.equippedMau);
        buf.writeVarInt(p.unlockedMaus.size());
        for (String id : p.unlockedMaus) {
            buf.writeUtf(id);
        }
        buf.writeVarInt(p.attributes.size());
        for (int v : p.attributes) {
            buf.writeVarInt(v);
        }
        buf.writeVarInt(p.storyStage);
        buf.writeUtf(p.storyChapter);
        buf.writeVarInt(p.storyProgress);
        buf.writeUtf(p.storyChoice);
        buf.writeNbt(p.innate);
        buf.writeVarInt(p.mentorLoyalty.size());
        for (Map.Entry<String, Integer> e : p.mentorLoyalty.entrySet()) {
            buf.writeUtf(e.getKey());
            buf.writeVarInt(e.getValue());
        }
        buf.writeUtf(p.auraTint);
        buf.writeNbt(p.stars);
        buf.writeNbt(p.coliseum);
        buf.writeNbt(p.talk);
        buf.writeVarInt(p.quickOff);
    }

    private static SyncNenDataPacket decode(RegistryFriendlyByteBuf buf) {
        return new SyncNenDataPacket(
                buf.readVarInt(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                readStringList(buf),
                readStringIntMap(buf),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readUtf(),
                buf.readVarInt(),
                readStringList(buf),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                readStringList(buf),
                readStringIntMap(buf),
                readStringList(buf),
                readStringList(buf),
                readStringList(buf),
                readStringList(buf),
                buf.readNbt(),
                readStringList(buf),
                readStringIntMap(buf),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(),
                readStringList(buf),
                readIntList(buf),
                buf.readVarInt(),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readUtf(),
                buf.readNbt(),
                readStringIntMap(buf),
                buf.readUtf(),
                buf.readNbt(),
                buf.readNbt(),
                buf.readNbt(),
                buf.readVarInt());
    }

    private static List<Integer> readIntList(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<Integer> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(buf.readVarInt());
        }
        return list;
    }

    private static List<String> readStringList(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<String> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(buf.readUtf());
        }
        return list;
    }

    private static Map<String, Integer> readStringIntMap(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        Map<String, Integer> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String key = buf.readUtf();
            map.put(key, buf.readVarInt());
        }
        return map;
    }

    /** Manejador en cliente (solo se ejecuta en el lado cliente). */
    public static void handleClient(SyncNenDataPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientNenData.apply(payload));
    }

    @Override
    public Type<SyncNenDataPacket> type() {
        return TYPE;
    }
}
