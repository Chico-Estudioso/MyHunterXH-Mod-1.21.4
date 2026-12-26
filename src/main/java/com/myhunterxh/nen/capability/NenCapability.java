package com.myhunterxh.nen.capability;

import com.myhunterxh.dimension.island.IslandZone;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenTechnique;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Implementacion de los datos de Nen. Sirve como Data Attachment serializable de
 * NeoForge, compartida por jugadores y NPCs.
 */
public class NenCapability implements INenCapability, INBTSerializable<CompoundTag> {

    private NenType nenType = NenType.ENHANCER;
    private com.myhunterxh.nen.ElementAffinity elementAffinity = com.myhunterxh.nen.ElementAffinity.NONE;
    private boolean nenUnlocked = false;
    private boolean nenActivated = false;
    private NenTechnique activeTechnique = NenTechnique.NONE;
    private float currentAura = 0.0F;
    private float maxAura = 100.0F;
    private float bonusMaxAura = 0.0F;
    private String attunedTalisman = "";
    private String equippedRelic = "";
    private String equippedMau = ""; // id de la Mau equipada ("" = la de tu tipo por defecto)
    private int hunterXP = 0;
    private HunterRank hunterRank = HunterRank.NONE;
    private int hunterLevel = 1;
    private int hunterSpecialization = 0;
    private boolean examCompleted = false;
    private int examPhase = 0;
    private int collapseLockout = 0;
    private int renActiveTicks = 0;
    private int renRecordTicks = 0;
    private int sparCooldownTicks = 0;
    private int sparWins = 0;
    private int meditationXpTotal = 0;
    private int arenaFloor = 0;
    private final Set<String> completedAchievements = new HashSet<>();
    private int renCooldownTicks = 0;
    private boolean koArmed = false;
    private boolean hatsuTreeUnlocked = false;
    private int koCooldownTicks = 0;
    private boolean enActive = false;
    private int gyoActiveTicks = 0;
    private int gyoCooldownTicks = 0;
    private final Map<String, Integer> abilityUsage = new HashMap<>();
    private final Map<String, Integer> ownedCards = new HashMap<>();
    private final Set<String> learnedHatsu = new HashSet<>();
    private final Set<String> defeatedBosses = new HashSet<>();
    private final Set<String> unlockedUmbrellas = new HashSet<>();
    private final Set<String> unlockedMaus = new HashSet<>();
    private final Map<String, String> shuApps = new HashMap<>(); // categoria -> id de app de Shu elegida
    private final Map<String, Integer> shuMastery = new HashMap<>(); // categoria -> usos de Shu (maestria)
    private final Map<String, com.myhunterxh.hatsu.custom.CustomHatsuData> customHatsus = new HashMap<>(); // id custom -> definicion
    private int customHatsuSlots = 0; // huecos de Hatsu propio (0..3); 0 = Creador cerrado
    private final Set<String> learnedUpgrades = new HashSet<>();
    private final Set<String> completedTrust = new HashSet<>();
    private final com.myhunterxh.mentor.BondState bonds = new com.myhunterxh.mentor.BondState();
    private final Set<String> phoneContacts = new HashSet<>();
    private final Set<String> mentorContacts = new HashSet<>();
    private final Map<String, Integer> mentorLoyalty = new HashMap<>();
    private final Set<String> bestiaryDiscovered = new HashSet<>();
    /** Numero de ranuras de la barra de combate de Hatsu. */
    public static final int EQUIP_SLOTS = 8;
    private final java.util.List<String> equippedHatsus =
            new java.util.ArrayList<>(java.util.Collections.nCopies(EQUIP_SLOTS, ""));
    private final Map<String, Integer> hatsuCooldowns = new HashMap<>();
    private boolean defeatedMeruem = false;
    private int reputationAssociation = 0;
    private int reputationMafia = -50;
    private int reputationAnts = -100;
    private String missionType = "";
    private String missionTarget = "";
    private int missionRequired = 0;
    private int missionProgress = 0;
    private boolean missionGivesFragment = false;
    private int starFragments = 0;
    private int jenny = 0;
    private int missionsCompleted = 0;
    // --- Rol de cazador y prestigio por rol (Fase 6) ---
    private com.myhunterxh.nen.HunterRole hunterRole = com.myhunterxh.nen.HunterRole.NONE;
    private final Map<String, Integer> rolePrestige = new java.util.HashMap<>();
    private int outlawBounty = 0;
    private int nenXpSpent = 0;
    private final int[] attributeEffort = new int[com.myhunterxh.nen.HunterAttribute.COUNT];
    private final int[] attributeEffortToday = new int[com.myhunterxh.nen.HunterAttribute.COUNT];
    private final int[] attributePoints = new int[com.myhunterxh.nen.HunterAttribute.COUNT];
    private int attributePointsEarned = 0;
    private long attributeDay = -1;
    private long meditationDay = -1;
    private int meditationXpToday = 0;
    // --- Creacion de personaje (Fase 6) ---
    private com.myhunterxh.nen.HunterClan hunterClan = com.myhunterxh.nen.HunterClan.NONE;
    private NenType personalityLeaning = NenType.UNKNOWN;
    private boolean characterCreated = false;
    private int storyStage = 0;
    private String storyChapter = "";
    private int storyProgress = 0;
    private String storyChoice = "";
    private String islandAnswer = "";
    private final com.myhunterxh.nen.innate.InnateState innate = new com.myhunterxh.nen.innate.InnateState();
    private final com.myhunterxh.hunt.HuntState hunt = new com.myhunterxh.hunt.HuntState();
    private final com.myhunterxh.prestige.PrestigeState prestige = new com.myhunterxh.prestige.PrestigeState();
    private final com.myhunterxh.expedition.ExpeditionState expedition = new com.myhunterxh.expedition.ExpeditionState();
    private final com.myhunterxh.nameless.NamelessState nameless = new com.myhunterxh.nameless.NamelessState();
    private final com.myhunterxh.fusion.FusionState fusion = new com.myhunterxh.fusion.FusionState();
    private final com.myhunterxh.robe.RobeState robe = new com.myhunterxh.robe.RobeState();
    private final com.myhunterxh.nen.StarState stars = new com.myhunterxh.nen.StarState();
    private final com.myhunterxh.coliseum.ColiseumPass coliseum = new com.myhunterxh.coliseum.ColiseumPass();
    private final com.myhunterxh.happening.Talk talk = new com.myhunterxh.happening.Talk();
    private final com.myhunterxh.story.SpeechLog speech = new com.myhunterxh.story.SpeechLog();
    private int quickOff;
    /** Lo que le falta al ritmo lento para dar otro punto de experiencia. No se guarda. */
    private double xpRest;
    private final Map<String, Integer> trainingBest = new HashMap<>();
    private final Map<String, Long> trainingDay = new HashMap<>();

    @Override public NenType getNenType() { return nenType; }
    @Override public void setNenType(NenType type) { this.nenType = type == null ? NenType.ENHANCER : type; }

    @Override public com.myhunterxh.nen.ElementAffinity getElementAffinity() { return elementAffinity; }
    @Override public void setElementAffinity(com.myhunterxh.nen.ElementAffinity affinity) {
        this.elementAffinity = affinity == null ? com.myhunterxh.nen.ElementAffinity.NONE : affinity;
    }

    @Override public boolean isNenUnlocked() { return nenUnlocked; }
    @Override public void setNenUnlocked(boolean unlocked) { this.nenUnlocked = unlocked; }

    @Override public boolean isNenActivated() { return nenActivated; }
    @Override public void setNenActivated(boolean activated) { this.nenActivated = activated; }

    @Override public NenTechnique getActiveTechnique() { return activeTechnique; }
    @Override public void setActiveTechnique(NenTechnique technique) {
        this.activeTechnique = technique == null ? NenTechnique.NONE : technique;
    }

    @Override public float getCurrentAura() { return currentAura; }
    @Override public void setCurrentAura(float aura) { this.currentAura = Mth.clamp(aura, 0.0F, maxAura); }

    @Override public float getMaxAura() { return maxAura; }
    @Override public void setMaxAura(float maxAura) {
        this.maxAura = Math.max(0.0F, maxAura);
        if (currentAura > this.maxAura) currentAura = this.maxAura;
    }

    @Override public float getBonusMaxAura() { return bonusMaxAura; }
    @Override public void setBonusMaxAura(float bonus) { this.bonusMaxAura = Math.max(0.0F, bonus); }
    @Override public float addBonusMaxAura(float amount, float cap) {
        this.bonusMaxAura = Mth.clamp(this.bonusMaxAura + amount, 0.0F, cap);
        return this.bonusMaxAura;
    }

    @Override public String getAttunedTalisman() { return attunedTalisman; }
    @Override public void setAttunedTalisman(String talismanType) {
        this.attunedTalisman = talismanType == null ? "" : talismanType;
    }
    @Override public String getEquippedRelic() { return equippedRelic; }
    @Override public void setEquippedRelic(String bossId) {
        this.equippedRelic = bossId == null ? "" : bossId;
    }
    @Override public String getEquippedMau() { return equippedMau; }
    @Override public void setEquippedMau(String mauId) {
        this.equippedMau = mauId == null ? "" : mauId;
    }
    @Override public Set<String> getUnlockedMaus() { return unlockedMaus; }
    @Override public void unlockMau(String mauId) {
        if (mauId != null && !mauId.isEmpty()) unlockedMaus.add(mauId);
    }
    @Override public Map<String, String> getShuApps() { return shuApps; }
    @Override public String getShuApp(String category) { return shuApps.getOrDefault(category, ""); }
    @Override public void setShuApp(String category, String appId) {
        if (category == null || category.isEmpty()) return;
        if (appId == null || appId.isEmpty()) shuApps.remove(category);
        else shuApps.put(category, appId);
    }

    @Override public Map<String, Integer> getShuMastery() { return shuMastery; }
    @Override public int getShuMastery(String category) { return shuMastery.getOrDefault(category, 0); }
    @Override public int addShuMastery(String category, int amount) {
        if (category == null || category.isEmpty()) return 0;
        int v = shuMastery.getOrDefault(category, 0) + amount;
        shuMastery.put(category, v);
        return v;
    }

    @Override public Map<String, com.myhunterxh.hatsu.custom.CustomHatsuData> getCustomHatsus() { return customHatsus; }
    @Override public com.myhunterxh.hatsu.custom.CustomHatsuData getCustomHatsu(String id) { return customHatsus.get(id); }
    @Override public void setCustomHatsu(String id, com.myhunterxh.hatsu.custom.CustomHatsuData data) {
        if (id == null || id.isEmpty()) return;
        if (data == null) customHatsus.remove(id);
        else customHatsus.put(id, data);
    }
    @Override public int getCustomHatsuSlots() { return customHatsuSlots; }
    @Override public void setCustomHatsuSlots(int slots) { this.customHatsuSlots = Math.max(0, Math.min(3, slots)); }

    @Override public int getHunterXP() { return hunterXP; }
    @Override public void setHunterXP(int xp) { this.hunterXP = Math.max(0, xp); }
    /** Quien ha renacido recorre más deprisa el camino que ya se sabe. */
    @Override public int addHunterXP(int amount) {
        if (amount > 0 && innate.formerLevel() > hunterLevel) {
            amount = (int) Math.round(amount * com.myhunterxh.common.config.NenConfig.COMMON.rebirthXp.get());
        }
        com.myhunterxh.common.config.Pace pace = com.myhunterxh.common.config.Pace.current();
        if (amount > 0 && pace != com.myhunterxh.common.config.Pace.NORMAL) {
            double exact = amount * pace.xp + xpRest;
            amount = (int) exact;
            xpRest = exact - amount;
        }
        setHunterXP(this.hunterXP + amount);
        return amount;
    }

    @Override public HunterRank getHunterRank() { return hunterRank; }
    @Override public void setHunterRank(HunterRank rank) { this.hunterRank = rank == null ? HunterRank.NONE : rank; }

    @Override public int getHunterLevel() { return hunterLevel; }
    @Override public void setHunterLevel(int level) { this.hunterLevel = Mth.clamp(level, 1, 100); }

    @Override public int getHunterSpecialization() { return hunterSpecialization; }
    @Override public void setHunterSpecialization(int specialization) {
        this.hunterSpecialization = Mth.clamp(specialization, 0, 6);
    }

    @Override public boolean isExamCompleted() { return examCompleted; }
    @Override public void setExamCompleted(boolean completed) { this.examCompleted = completed; }

    @Override public int getExamPhase() { return examPhase; }
    @Override public void setExamPhase(int phase) { this.examPhase = Mth.clamp(phase, 0, 3); }

    @Override public int getCollapseLockout() { return collapseLockout; }
    @Override public void setCollapseLockout(int ticks) { this.collapseLockout = Math.max(0, ticks); }

    @Override public int getRenActiveTicks() { return renActiveTicks; }
    @Override public void setRenActiveTicks(int ticks) { this.renActiveTicks = Math.max(0, ticks); }
    @Override public int getRenRecordTicks() { return renRecordTicks; }
    @Override public void setRenRecordTicks(int ticks) { this.renRecordTicks = Math.max(0, ticks); }
    @Override public int getSparCooldownTicks() { return sparCooldownTicks; }
    @Override public void setSparCooldownTicks(int ticks) { this.sparCooldownTicks = Math.max(0, ticks); }
    @Override public int getSparWins() { return sparWins; }
    @Override public void addSparWins(int delta) { this.sparWins = Math.max(0, this.sparWins + delta); }
    @Override public void setSparWins(int value) { this.sparWins = Math.max(0, value); }
    @Override public int getMeditationXpTotal() { return meditationXpTotal; }
    @Override public void addMeditationXpTotal(int delta) { this.meditationXpTotal = Math.max(0, this.meditationXpTotal + delta); }
    @Override public void setMeditationXpTotal(int value) { this.meditationXpTotal = Math.max(0, value); }
    @Override public int getArenaFloor() { return arenaFloor; }
    @Override public void setArenaFloor(int floor) { this.arenaFloor = Math.max(0, floor); }
    @Override public void addArenaFloor(int delta) { this.arenaFloor = Math.max(0, this.arenaFloor + delta); }
    @Override public Set<String> getCompletedAchievements() { return completedAchievements; }
    @Override public boolean isAchievementCompleted(String id) { return completedAchievements.contains(id); }
    @Override public boolean addCompletedAchievement(String id) {
        return id != null && !id.isEmpty() && completedAchievements.add(id);
    }

    @Override public int getRenCooldownTicks() { return renCooldownTicks; }
    @Override public void setRenCooldownTicks(int ticks) { this.renCooldownTicks = Math.max(0, ticks); }

    @Override public boolean isKoArmed() { return koArmed; }
    @Override public void setKoArmed(boolean armed) { this.koArmed = armed; }

    private float koRefund;
    @Override public float getKoRefund() { return koRefund; }
    @Override public void setKoRefund(float aura) { this.koRefund = Math.max(0.0F, aura); }
    @Override public boolean isHatsuTreeUnlocked() { return hatsuTreeUnlocked; }
    @Override public void setHatsuTreeUnlocked(boolean v) { this.hatsuTreeUnlocked = v; }

    @Override public int getKoCooldownTicks() { return koCooldownTicks; }
    @Override public void setKoCooldownTicks(int ticks) { this.koCooldownTicks = Math.max(0, ticks); }

    @Override public boolean isEnActive() { return enActive; }
    @Override public void setEnActive(boolean active) { this.enActive = active; }

    @Override public int getGyoActiveTicks() { return gyoActiveTicks; }
    @Override public void setGyoActiveTicks(int ticks) { this.gyoActiveTicks = Math.max(0, ticks); }

    @Override public int getGyoCooldownTicks() { return gyoCooldownTicks; }
    @Override public void setGyoCooldownTicks(int ticks) { this.gyoCooldownTicks = Math.max(0, ticks); }

    @Override public Map<String, Integer> getAbilityUsage() { return abilityUsage; }
    @Override public int getAbilityUsage(String abilityId) { return abilityUsage.getOrDefault(abilityId, 0); }
    @Override public void incrementAbilityUsage(String abilityId) {
        abilityUsage.merge(abilityId, 1, Integer::sum);
        // Para las pruebas de estrella solo cuenta lo que se lanza peleando.
        if (stars.isEnrolled() && com.myhunterxh.hatsu.custom.CustomHatsuCast.isInCombat(this)) stars.practise(abilityId, 1);
    }
    @Override public Map<String, Integer> getOwnedCards() { return ownedCards; }
    @Override public int getCardCount(String cardId) { return ownedCards.getOrDefault(cardId, 0); }
    @Override public void addCard(String cardId, int count) {
        if (cardId != null && !cardId.isEmpty() && count > 0) ownedCards.merge(cardId, count, Integer::sum);
    }
    @Override public boolean consumeCard(String cardId, int count) {
        int have = getCardCount(cardId);
        if (count <= 0 || have < count) return false;
        if (have == count) ownedCards.remove(cardId); else ownedCards.put(cardId, have - count);
        return true;
    }

    @Override public java.util.List<String> getEquippedHatsus() { return equippedHatsus; }
    @Override public void setEquippedHatsus(java.util.List<String> ids) {
        for (int i = 0; i < EQUIP_SLOTS; i++) {
            String id = (ids != null && i < ids.size() && ids.get(i) != null) ? ids.get(i) : "";
            equippedHatsus.set(i, id);
        }
    }

    @Override public Set<String> getLearnedHatsu() { return learnedHatsu; }
    @Override public boolean hasLearnedHatsu(String id) { return learnedHatsu.contains(id); }
    @Override public void learnHatsu(String id) { if (id != null && !id.isEmpty()) learnedHatsu.add(id); }
    @Override public Set<String> getDefeatedBosses() { return defeatedBosses; }
    @Override public boolean hasDefeatedBoss(String id) { return defeatedBosses.contains(id); }
    @Override public void markBossDefeated(String id) { if (id != null && !id.isEmpty()) defeatedBosses.add(id); }

    @Override public Set<String> getUnlockedUmbrellas() { return unlockedUmbrellas; }
    @Override public boolean hasUnlockedUmbrella(String umbrellaId) { return unlockedUmbrellas.contains(umbrellaId); }
    @Override public void unlockUmbrella(String umbrellaId) { if (umbrellaId != null && !umbrellaId.isEmpty()) unlockedUmbrellas.add(umbrellaId); }

    @Override public Set<String> getLearnedUpgrades() { return learnedUpgrades; }
    @Override public boolean hasLearnedUpgrade(String upgradeId) { return learnedUpgrades.contains(upgradeId); }
    @Override public void addLearnedUpgrade(String upgradeId) { if (upgradeId != null && !upgradeId.isEmpty()) learnedUpgrades.add(upgradeId); }

    @Override public Set<String> getCompletedTrust() { return completedTrust; }
    @Override public boolean hasCompletedTrust(String key) { return completedTrust.contains(key); }
    @Override public void addCompletedTrust(String key) { if (key != null && !key.isEmpty()) completedTrust.add(key); }
    @Override public com.myhunterxh.mentor.BondState bonds() { return bonds; }

    @Override public Set<String> getPhoneContacts() { return phoneContacts; }
    @Override public void addPhoneContact(String uuid) { if (uuid != null && !uuid.isEmpty()) phoneContacts.add(uuid); }

    @Override public Set<String> getMentorContacts() { return mentorContacts; }
    @Override public void addMentorContact(String mentorId) { if (mentorId != null && !mentorId.isEmpty()) mentorContacts.add(mentorId); }

    @Override public Set<String> getBestiaryDiscovered() { return bestiaryDiscovered; }
    @Override public boolean discoverBestiary(String id) {
        return id != null && !id.isEmpty() && bestiaryDiscovered.add(id);
    }

    @Override public int getMentorLoyalty(String mentorId) { return mentorLoyalty.getOrDefault(mentorId, 0); }
    @Override public void addMentorLoyalty(String mentorId, int amount) {
        if (mentorId != null && !mentorId.isEmpty()) mentorLoyalty.merge(mentorId, amount, Integer::sum);
    }

    private String lastHatsu = "";
    @Override public String getLastHatsu() { return lastHatsu; }
    @Override public void setLastHatsu(String id) { this.lastHatsu = id == null ? "" : id; }

    // Estado transitorio de "en espera" (dos tiempos): no se guarda ni se sincroniza.
    private String primedHatsu = "";
    private int primedUntilTick = 0;
    @Override public String getPrimedHatsu() { return primedHatsu; }
    @Override public void setPrimedHatsu(String id) { this.primedHatsu = id == null ? "" : id; }
    @Override public int getPrimedUntilTick() { return primedUntilTick; }
    @Override public void setPrimedUntilTick(int tick) { this.primedUntilTick = tick; }
    private java.util.UUID primedTarget = null;
    @Override public java.util.UUID getPrimedTarget() { return primedTarget; }
    @Override public void setPrimedTarget(java.util.UUID target) { this.primedTarget = target; }

    // Ventanas transitorias de Maus con enganche de combate (no se guardan ni se sincronizan).
    private int punoCerteroUntilTick = 0;
    private int mantoUntilTick = 0;
    @Override public int getPunoCerteroUntilTick() { return punoCerteroUntilTick; }
    @Override public void setPunoCerteroUntilTick(int tick) { this.punoCerteroUntilTick = tick; }
    @Override public int getMantoUntilTick() { return mantoUntilTick; }
    @Override public void setMantoUntilTick(int tick) { this.mantoUntilTick = tick; }

    @Override public Map<String, Integer> getHatsuCooldowns() { return hatsuCooldowns; }
    @Override public int getHatsuCooldown(String id) { return hatsuCooldowns.getOrDefault(id, 0); }
    @Override public void setHatsuCooldown(String id, int ticks) {
        if (ticks <= 0) hatsuCooldowns.remove(id);
        else hatsuCooldowns.put(id, ticks);
    }

    // Estado de casteo en curso (transitorio: ni NBT ni sync; el servidor lo procesa cada tick).
    private String castingHatsu = "";
    private int castProgress = 0;
    @Override public String getCastingHatsu() { return castingHatsu; }
    @Override public void setCastingHatsu(String id) { this.castingHatsu = id == null ? "" : id; }
    @Override public int getCastProgress() { return castProgress; }
    @Override public void setCastProgress(int ticks) { this.castProgress = Math.max(0, ticks); }

    @Override public boolean isDefeatedMeruem() { return defeatedMeruem; }
    @Override public void setDefeatedMeruem(boolean defeated) { this.defeatedMeruem = defeated; }

    @Override public int getReputationAssociation() { return reputationAssociation; }
    @Override public void setReputationAssociation(int value) { this.reputationAssociation = value; }
    @Override public void addReputationAssociation(int delta) { this.reputationAssociation += delta; }

    @Override public int getReputationMafia() { return reputationMafia; }
    @Override public void setReputationMafia(int value) { this.reputationMafia = value; }
    @Override public void addReputationMafia(int delta) { this.reputationMafia += delta; }

    @Override public int getReputationAnts() { return reputationAnts; }
    @Override public void setReputationAnts(int value) { this.reputationAnts = value; }
    @Override public void addReputationAnts(int delta) { this.reputationAnts += delta; }

    @Override public String getMissionType() { return missionType; }
    @Override public void setMissionType(String type) { this.missionType = type == null ? "" : type; }
    @Override public String getMissionTarget() { return missionTarget; }
    @Override public void setMissionTarget(String target) { this.missionTarget = target == null ? "" : target; }
    @Override public int getMissionRequired() { return missionRequired; }
    @Override public void setMissionRequired(int n) { this.missionRequired = n; }
    @Override public int getMissionProgress() { return missionProgress; }
    @Override public void setMissionProgress(int n) { this.missionProgress = n; }
    @Override public boolean isMissionGivesFragment() { return missionGivesFragment; }
    @Override public void setMissionGivesFragment(boolean b) { this.missionGivesFragment = b; }
    @Override public boolean hasMission() { return missionType != null && !missionType.isEmpty(); }

    @Override public int getStarFragments() { return starFragments; }
    @Override public void setStarFragments(int n) { this.starFragments = Math.max(0, n); }
    @Override public void addStarFragments(int delta) { this.starFragments = Math.max(0, starFragments + delta); }

    @Override public int getJenny() { return jenny; }
    @Override public void setJenny(int amount) { this.jenny = Math.max(0, amount); }
    @Override public void addJenny(int delta) { this.jenny = Math.max(0, jenny + delta); }

    @Override public int getMissionsCompleted() { return missionsCompleted; }
    @Override public void setMissionsCompleted(int n) { this.missionsCompleted = Math.max(0, n); }
    @Override public void addMissionsCompleted(int delta) { this.missionsCompleted = Math.max(0, missionsCompleted + delta); }

    @Override public com.myhunterxh.nen.HunterRole getHunterRole() { return hunterRole; }
    @Override public void setHunterRole(com.myhunterxh.nen.HunterRole role) {
        this.hunterRole = role == null ? com.myhunterxh.nen.HunterRole.NONE : role;
    }
    @Override public int getRolePrestige(com.myhunterxh.nen.HunterRole role) {
        return role == null ? 0 : rolePrestige.getOrDefault(role.getSerialName(), 0);
    }
    @Override public void setRolePrestige(com.myhunterxh.nen.HunterRole role, int value) {
        if (role == null || role == com.myhunterxh.nen.HunterRole.NONE) return;
        rolePrestige.put(role.getSerialName(), Math.max(0, value));
    }
    @Override public void addRolePrestige(com.myhunterxh.nen.HunterRole role, int delta) {
        setRolePrestige(role, getRolePrestige(role) + delta);
    }
    @Override public int getActiveRolePrestige() { return getRolePrestige(hunterRole); }

    @Override public int getOutlawBounty() { return outlawBounty; }
    @Override public void setOutlawBounty(int value) { this.outlawBounty = Math.max(0, value); }
    @Override public void addOutlawBounty(int delta) { setOutlawBounty(this.outlawBounty + delta); }

    @Override public int getNenXpSpent() { return nenXpSpent; }
    @Override public void setNenXpSpent(int value) { this.nenXpSpent = Math.max(0, value); }
    @Override public void addNenXpSpent(int delta) { setNenXpSpent(this.nenXpSpent + delta); }

    @Override public long getMeditationDay() { return meditationDay; }
    @Override public void setMeditationDay(long day) { this.meditationDay = day; }
    @Override public int getMeditationXpToday() { return meditationXpToday; }
    @Override public void setMeditationXpToday(int value) { this.meditationXpToday = Math.max(0, value); }
    @Override public void addMeditationXpToday(int delta) { setMeditationXpToday(this.meditationXpToday + delta); }

    @Override public com.myhunterxh.nen.HunterClan getHunterClan() { return hunterClan; }
    @Override public void setHunterClan(com.myhunterxh.nen.HunterClan clan) {
        this.hunterClan = clan == null ? com.myhunterxh.nen.HunterClan.NONE : clan;
    }
    @Override public NenType getPersonalityLeaning() { return personalityLeaning; }
    @Override public void setPersonalityLeaning(NenType type) {
        this.personalityLeaning = type == null ? NenType.UNKNOWN : type;
    }
    @Override public boolean isCharacterCreated() { return characterCreated; }
    @Override public void setCharacterCreated(boolean created) { this.characterCreated = created; }
    @Override public int getStoryStage() { return storyStage; }
    @Override public void setStoryStage(int stage) { this.storyStage = Math.max(0, stage); }
    @Override public String getStoryChapter() { return storyChapter; }
    @Override public void setStoryChapter(String chapter) { this.storyChapter = chapter == null ? "" : chapter; }
    @Override public int getStoryProgress() { return storyProgress; }
    @Override public void setStoryProgress(int value) { this.storyProgress = Math.max(0, value); }
    @Override public String getStoryChoice() { return storyChoice; }
    @Override public void setStoryChoice(String choice) { this.storyChoice = choice == null ? "" : choice; }

    @Override public com.myhunterxh.nen.innate.InnateState innate() { return innate; }
    @Override public com.myhunterxh.hunt.HuntState hunt() { return hunt; }
    @Override public com.myhunterxh.prestige.PrestigeState prestige() { return prestige; }
    @Override public com.myhunterxh.expedition.ExpeditionState expedition() { return expedition; }
    @Override public com.myhunterxh.robe.RobeState robe() { return robe; }
    @Override public com.myhunterxh.nen.StarState stars() { return stars; }
    @Override public com.myhunterxh.coliseum.ColiseumPass coliseum() { return coliseum; }
    @Override public com.myhunterxh.happening.Talk talk() { return talk; }
    @Override public com.myhunterxh.story.SpeechLog speech() { return speech; }
    @Override public int getQuickOff() { return quickOff; }
    @Override public void setQuickOff(int bits) { quickOff = bits; }
    @Override public com.myhunterxh.nameless.NamelessState nameless() { return nameless; }
    @Override public com.myhunterxh.fusion.FusionState fusion() { return fusion; }

    @Override public String getIslandAnswer() { return islandAnswer; }
    @Override public void setIslandAnswer(String answer) { this.islandAnswer = answer == null ? "" : answer; }

    @Override public int getTrainingBest(String zone) { return trainingBest.getOrDefault(zone, 0); }
    @Override public void setTrainingBest(String zone, int grade) { trainingBest.put(zone, grade); }

    @Override public long getTrainingDay(String zone) { return trainingDay.getOrDefault(zone, -1L); }
    @Override public void setTrainingDay(String zone, long day) { trainingDay.put(zone, day); }

    @Override public int getAttributeEffort(com.myhunterxh.nen.HunterAttribute a) { return attributeEffort[a.ordinal()]; }
    @Override public void setAttributeEffort(com.myhunterxh.nen.HunterAttribute a, int v) { attributeEffort[a.ordinal()] = Math.max(0, v); }
    @Override public int getAttributeEffortToday(com.myhunterxh.nen.HunterAttribute a) { return attributeEffortToday[a.ordinal()]; }
    @Override public void setAttributeEffortToday(com.myhunterxh.nen.HunterAttribute a, int v) { attributeEffortToday[a.ordinal()] = Math.max(0, v); }
    @Override public long getAttributeDay() { return attributeDay; }
    @Override public void setAttributeDay(long day) { this.attributeDay = day; }
    @Override public int getAttributePoints(com.myhunterxh.nen.HunterAttribute a) { return attributePoints[a.ordinal()]; }
    @Override public void setAttributePoints(com.myhunterxh.nen.HunterAttribute a, int v) { attributePoints[a.ordinal()] = Math.max(0, v); }
    @Override public int getAttributePointsEarned() { return attributePointsEarned; }
    @Override public void setAttributePointsEarned(int value) { this.attributePointsEarned = Math.max(0, value); }

    @Override
    public float addAura(float amount) {
        setCurrentAura(this.currentAura + amount);
        return this.currentAura;
    }

    @Override
    public boolean consumeAura(float amount, boolean allowNegative) {
        if (amount <= 0) return true;
        if (!allowNegative && currentAura < amount) return false;
        setCurrentAura(this.currentAura - amount);
        return true;
    }

    @Override
    public void copyFrom(INenCapability other) {
        this.nenType = other.getNenType();
        this.elementAffinity = other.getElementAffinity();
        this.nenUnlocked = other.isNenUnlocked();
        this.nenActivated = other.isNenActivated();
        this.activeTechnique = other.getActiveTechnique();
        this.currentAura = other.getCurrentAura();
        this.maxAura = other.getMaxAura();
        this.bonusMaxAura = other.getBonusMaxAura();
        this.attunedTalisman = other.getAttunedTalisman();
        this.equippedRelic = other.getEquippedRelic();
        this.equippedMau = other.getEquippedMau();
        this.hunterXP = other.getHunterXP();
        this.hunterRank = other.getHunterRank();
        this.hunterLevel = other.getHunterLevel();
        this.hunterSpecialization = other.getHunterSpecialization();
        this.examCompleted = other.isExamCompleted();
        this.examPhase = other.getExamPhase();
        this.collapseLockout = other.getCollapseLockout();
        this.renActiveTicks = other.getRenActiveTicks();
        this.renRecordTicks = other.getRenRecordTicks();
        this.sparCooldownTicks = other.getSparCooldownTicks();
        this.sparWins = other.getSparWins();
        this.meditationXpTotal = other.getMeditationXpTotal();
        this.arenaFloor = other.getArenaFloor();
        this.completedAchievements.clear();
        this.completedAchievements.addAll(other.getCompletedAchievements());
        this.renCooldownTicks = other.getRenCooldownTicks();
        this.koArmed = other.isKoArmed();
        this.hatsuTreeUnlocked = other.isHatsuTreeUnlocked();
        this.koCooldownTicks = other.getKoCooldownTicks();
        this.enActive = other.isEnActive();
        this.gyoActiveTicks = other.getGyoActiveTicks();
        this.gyoCooldownTicks = other.getGyoCooldownTicks();
        this.abilityUsage.clear();
        this.abilityUsage.putAll(other.getAbilityUsage());
        this.ownedCards.clear();
        this.ownedCards.putAll(other.getOwnedCards());
        this.learnedHatsu.clear();
        this.learnedHatsu.addAll(other.getLearnedHatsu());
        this.defeatedBosses.clear();
        this.defeatedBosses.addAll(other.getDefeatedBosses());
        this.unlockedUmbrellas.clear();
        this.unlockedUmbrellas.addAll(other.getUnlockedUmbrellas());
        this.unlockedMaus.clear();
        this.unlockedMaus.addAll(other.getUnlockedMaus());
        this.shuApps.clear();
        this.shuApps.putAll(other.getShuApps());
        this.shuMastery.clear();
        this.shuMastery.putAll(other.getShuMastery());
        this.customHatsus.clear();
        this.customHatsus.putAll(other.getCustomHatsus());
        this.customHatsuSlots = other.getCustomHatsuSlots();
        this.learnedUpgrades.clear();
        this.learnedUpgrades.addAll(other.getLearnedUpgrades());
        this.completedTrust.clear();
        this.completedTrust.addAll(other.getCompletedTrust());
        this.bonds.load(other.bonds().save());
        this.phoneContacts.clear();
        this.phoneContacts.addAll(other.getPhoneContacts());
        this.mentorContacts.clear();
        this.mentorContacts.addAll(other.getMentorContacts());
        this.bestiaryDiscovered.clear();
        this.bestiaryDiscovered.addAll(other.getBestiaryDiscovered());
        this.mentorLoyalty.clear();
        for (com.myhunterxh.mentor.Teacher t : com.myhunterxh.mentor.Teacher.values()) {
            int l = other.getMentorLoyalty(t.id);
            if (l != 0) this.mentorLoyalty.put(t.id, l);
        }
        this.setEquippedHatsus(other.getEquippedHatsus());
        this.hatsuCooldowns.clear();
        this.hatsuCooldowns.putAll(other.getHatsuCooldowns());
        this.defeatedMeruem = other.isDefeatedMeruem();
        this.reputationAssociation = other.getReputationAssociation();
        this.reputationMafia = other.getReputationMafia();
        this.reputationAnts = other.getReputationAnts();
        this.missionType = other.getMissionType();
        this.missionTarget = other.getMissionTarget();
        this.missionRequired = other.getMissionRequired();
        this.missionProgress = other.getMissionProgress();
        this.missionGivesFragment = other.isMissionGivesFragment();
        this.starFragments = other.getStarFragments();
        this.jenny = other.getJenny();
        this.missionsCompleted = other.getMissionsCompleted();
        this.hunterRole = other.getHunterRole();
        this.rolePrestige.clear();
        for (com.myhunterxh.nen.HunterRole r : com.myhunterxh.nen.HunterRole.values()) {
            int p = other.getRolePrestige(r);
            if (p > 0) this.rolePrestige.put(r.getSerialName(), p);
        }
        this.outlawBounty = other.getOutlawBounty();
        this.nenXpSpent = other.getNenXpSpent();
        this.meditationDay = other.getMeditationDay();
        this.meditationXpToday = other.getMeditationXpToday();
        this.hunterClan = other.getHunterClan();
        this.personalityLeaning = other.getPersonalityLeaning();
        this.characterCreated = other.isCharacterCreated();
        this.storyStage = other.getStoryStage();
        this.storyChapter = other.getStoryChapter();
        this.storyProgress = other.getStoryProgress();
        this.storyChoice = other.getStoryChoice();
        this.islandAnswer = other.getIslandAnswer();
        this.innate.load(other.innate().save());
        this.hunt.load(other.hunt().save());
        this.prestige.copyFrom(other.prestige());
        this.expedition.copyFrom(other.expedition());
        this.nameless.copyFrom(other.nameless());
        this.fusion.copyFrom(other.fusion());
        this.robe.copyFrom(other.robe());
        this.stars.copyFrom(other.stars());
        this.coliseum.copyFrom(other.coliseum());
        this.talk.copyFrom(other.talk());
        this.speech.copyFrom(other.speech());
        this.quickOff = other.getQuickOff();
        for (IslandZone zone : IslandZone.sectors()) {
            this.trainingBest.put(zone.id, other.getTrainingBest(zone.id));
            this.trainingDay.put(zone.id, other.getTrainingDay(zone.id));
        }
        for (com.myhunterxh.nen.HunterAttribute a : com.myhunterxh.nen.HunterAttribute.values()) {
            setAttributeEffort(a, other.getAttributeEffort(a));
            setAttributeEffortToday(a, other.getAttributeEffortToday(a));
            setAttributePoints(a, other.getAttributePoints(a));
        }
        this.attributePointsEarned = other.getAttributePointsEarned();
        this.attributeDay = other.getAttributeDay();
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putString("nenType", nenType.getSerialName());
        tag.putString("elementAffinity", elementAffinity.getSerialName());
        tag.putBoolean("nenUnlocked", nenUnlocked);
        tag.putBoolean("nenActivated", nenActivated);
        tag.putString("activeTechnique", activeTechnique.getSerialName());
        tag.putFloat("currentAura", currentAura);
        tag.putFloat("maxAura", maxAura);
        tag.putFloat("bonusMaxAura", bonusMaxAura);
        tag.putString("attunedTalisman", attunedTalisman);
        tag.putString("equippedRelic", equippedRelic);
        tag.putString("equippedMau", equippedMau);
        tag.putInt("hunterXP", hunterXP);
        tag.putString("hunterRank", hunterRank.getSerialName());
        tag.putInt("hunterLevel", hunterLevel);
        tag.putInt("hunterSpecialization", hunterSpecialization);
        tag.putBoolean("examCompleted", examCompleted);
        tag.putInt("examPhase", examPhase);
        tag.putInt("collapseLockout", collapseLockout);
        tag.putInt("renActiveTicks", renActiveTicks);
        tag.putInt("renRecordTicks", renRecordTicks);
        tag.putInt("sparCooldownTicks", sparCooldownTicks);
        tag.putInt("sparWins", sparWins);
        tag.putInt("meditationXpTotal", meditationXpTotal);
        tag.putInt("arenaFloor", arenaFloor);
        ListTag achievements = new ListTag();
        for (String id : completedAchievements) {
            achievements.add(StringTag.valueOf(id));
        }
        tag.put("completedAchievements", achievements);
        tag.putInt("renCooldownTicks", renCooldownTicks);
        tag.putBoolean("koArmed", koArmed);
        tag.putBoolean("hatsuTreeUnlocked", hatsuTreeUnlocked);
        tag.putInt("koCooldownTicks", koCooldownTicks);
        tag.putBoolean("enActive", enActive);
        tag.putInt("gyoActiveTicks", gyoActiveTicks);
        tag.putInt("gyoCooldownTicks", gyoCooldownTicks);

        CompoundTag usage = new CompoundTag();
        abilityUsage.forEach(usage::putInt);
        tag.put("abilityUsage", usage);

        CompoundTag cards = new CompoundTag();
        ownedCards.forEach(cards::putInt);
        tag.put("ownedCards", cards);

        ListTag hatsu = new ListTag();
        for (String id : learnedHatsu) {
            hatsu.add(StringTag.valueOf(id));
        }
        tag.put("learnedHatsu", hatsu);

        ListTag bosses = new ListTag();
        for (String id : defeatedBosses) {
            bosses.add(StringTag.valueOf(id));
        }
        tag.put("defeatedBosses", bosses);

        ListTag umbrellas = new ListTag();
        for (String id : unlockedUmbrellas) {
            umbrellas.add(StringTag.valueOf(id));
        }
        tag.put("unlockedUmbrellas", umbrellas);

        ListTag maus = new ListTag();
        for (String id : unlockedMaus) {
            maus.add(StringTag.valueOf(id));
        }
        tag.put("unlockedMaus", maus);

        CompoundTag shuAppsTag = new CompoundTag();
        shuApps.forEach(shuAppsTag::putString);
        tag.put("shuApps", shuAppsTag);

        CompoundTag shuMasteryTag = new CompoundTag();
        shuMastery.forEach(shuMasteryTag::putInt);
        tag.put("shuMastery", shuMasteryTag);

        CompoundTag customHatsusTag = new CompoundTag();
        customHatsus.forEach((id, data) -> customHatsusTag.put(id, data.toNbt()));
        tag.put("customHatsus", customHatsusTag);
        tag.putInt("customHatsuSlots", customHatsuSlots);

        ListTag upgrades = new ListTag();
        for (String id : learnedUpgrades) {
            upgrades.add(StringTag.valueOf(id));
        }
        tag.put("learnedUpgrades", upgrades);

        ListTag trustDone = new ListTag();
        for (String id : completedTrust) {
            trustDone.add(StringTag.valueOf(id));
        }
        tag.put("completedTrust", trustDone);
        tag.put("bonds", bonds.save());

        ListTag contacts = new ListTag();
        for (String id : phoneContacts) {
            contacts.add(StringTag.valueOf(id));
        }
        tag.put("phoneContacts", contacts);

        ListTag mentors = new ListTag();
        for (String id : mentorContacts) {
            mentors.add(StringTag.valueOf(id));
        }
        tag.put("mentorContacts", mentors);

        ListTag bestiary = new ListTag();
        for (String id : bestiaryDiscovered) {
            bestiary.add(StringTag.valueOf(id));
        }
        tag.put("bestiaryDiscovered", bestiary);

        ListTag equipped = new ListTag();
        for (String id : equippedHatsus) {
            equipped.add(StringTag.valueOf(id));
        }
        tag.put("equippedHatsus", equipped);

        CompoundTag cooldowns = new CompoundTag();
        hatsuCooldowns.forEach(cooldowns::putInt);
        tag.put("hatsuCooldowns", cooldowns);
        CompoundTag loyalty = new CompoundTag();
        mentorLoyalty.forEach(loyalty::putInt);
        tag.put("mentorLoyalty", loyalty);
        tag.putBoolean("defeatedMeruem", defeatedMeruem);
        tag.putInt("reputationAssociation", reputationAssociation);
        tag.putInt("reputationMafia", reputationMafia);
        tag.putInt("reputationAnts", reputationAnts);
        tag.putString("missionType", missionType);
        tag.putString("missionTarget", missionTarget);
        tag.putInt("missionRequired", missionRequired);
        tag.putInt("missionProgress", missionProgress);
        tag.putBoolean("missionGivesFragment", missionGivesFragment);
        tag.putInt("starFragments", starFragments);
        tag.putInt("jenny", jenny);
        tag.putInt("missionsCompleted", missionsCompleted);
        tag.putString("hunterRole", hunterRole.getSerialName());
        CompoundTag roles = new CompoundTag();
        rolePrestige.forEach(roles::putInt);
        tag.put("rolePrestige", roles);
        tag.putInt("outlawBounty", outlawBounty);
        tag.putInt("nenXpSpent", nenXpSpent);
        tag.putLong("meditationDay", meditationDay);
        tag.putInt("meditationXpToday", meditationXpToday);
        tag.putString("hunterClan", hunterClan.getSerialName());
        tag.putString("personalityLeaning", personalityLeaning.getSerialName());
        tag.putBoolean("characterCreated", characterCreated);
        tag.putInt("storyStage", storyStage);
        tag.putString("storyChapter", storyChapter);
        tag.putInt("storyProgress", storyProgress);
        tag.putString("storyChoice", storyChoice);
        tag.putString("islandAnswer", islandAnswer);
        tag.put("innate", innate.save());
        tag.put("hunt", hunt.save());
        tag.put("prestige", prestige.save(provider));
        tag.put("expedition", expedition.save());
        tag.put("nameless", nameless.save());
        tag.put("fusion", fusion.save());
        tag.put("robe", robe.save());
        tag.put("stars", stars.save());
        tag.put("coliseum", coliseum.save());
        tag.put("talk", talk.save());
        tag.put("speech", speech.save());
        tag.putInt("quickOff", quickOff);
        CompoundTag training = new CompoundTag();
        for (IslandZone zone : IslandZone.sectors()) {
            if (getTrainingBest(zone.id) > 0) training.putInt(zone.id, getTrainingBest(zone.id));
            if (getTrainingDay(zone.id) >= 0) training.putLong(zone.id + "_day", getTrainingDay(zone.id));
        }
        tag.put("islandTraining", training);
        CompoundTag attributes = new CompoundTag();
        for (com.myhunterxh.nen.HunterAttribute a : com.myhunterxh.nen.HunterAttribute.values()) {
            // Por nombre, no por posición: así se puede reordenar el enum sin romper partidas.
            attributes.putIntArray(a.getSerialName(), new int[]{
                    getAttributeEffort(a), getAttributePoints(a), getAttributeEffortToday(a)});
        }
        tag.put("attributes", attributes);
        tag.putInt("attributePointsEarned", attributePointsEarned);
        tag.putLong("attributeDay", attributeDay);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        nenType = NenType.byName(tag.getString("nenType"));
        elementAffinity = com.myhunterxh.nen.ElementAffinity.byName(tag.getString("elementAffinity"));
        nenUnlocked = tag.getBoolean("nenUnlocked");
        nenActivated = tag.getBoolean("nenActivated");
        activeTechnique = NenTechnique.byName(tag.getString("activeTechnique"));
        maxAura = tag.getFloat("maxAura");
        if (maxAura <= 0) maxAura = 100.0F;
        bonusMaxAura = Math.max(0.0F, tag.getFloat("bonusMaxAura"));
        attunedTalisman = tag.getString("attunedTalisman");
        equippedRelic = tag.getString("equippedRelic");
        equippedMau = tag.getString("equippedMau");
        currentAura = Mth.clamp(tag.getFloat("currentAura"), 0.0F, maxAura);
        hunterXP = tag.getInt("hunterXP");
        hunterRank = HunterRank.byName(tag.getString("hunterRank"));
        hunterLevel = Mth.clamp(tag.getInt("hunterLevel"), 1, 100);
        hunterSpecialization = Mth.clamp(tag.getInt("hunterSpecialization"), 0, 6);
        examCompleted = tag.getBoolean("examCompleted");
        examPhase = Mth.clamp(tag.getInt("examPhase"), 0, 3);
        collapseLockout = Math.max(0, tag.getInt("collapseLockout"));
        renActiveTicks = Math.max(0, tag.getInt("renActiveTicks"));
        renRecordTicks = Math.max(0, tag.getInt("renRecordTicks"));
        sparCooldownTicks = Math.max(0, tag.getInt("sparCooldownTicks"));
        sparWins = Math.max(0, tag.getInt("sparWins"));
        meditationXpTotal = Math.max(0, tag.getInt("meditationXpTotal"));
        arenaFloor = Math.max(0, tag.getInt("arenaFloor"));
        completedAchievements.clear();
        ListTag achievements = tag.getList("completedAchievements", Tag.TAG_STRING);
        for (int i = 0; i < achievements.size(); i++) {
            completedAchievements.add(achievements.getString(i));
        }
        renCooldownTicks = Math.max(0, tag.getInt("renCooldownTicks"));
        koArmed = tag.getBoolean("koArmed");
        hatsuTreeUnlocked = tag.getBoolean("hatsuTreeUnlocked");
        koCooldownTicks = Math.max(0, tag.getInt("koCooldownTicks"));
        enActive = tag.getBoolean("enActive");
        gyoActiveTicks = Math.max(0, tag.getInt("gyoActiveTicks"));
        gyoCooldownTicks = Math.max(0, tag.getInt("gyoCooldownTicks"));

        abilityUsage.clear();
        CompoundTag usage = tag.getCompound("abilityUsage");
        for (String key : usage.getAllKeys()) {
            abilityUsage.put(key, usage.getInt(key));
        }

        ownedCards.clear();
        CompoundTag cards = tag.getCompound("ownedCards");
        for (String key : cards.getAllKeys()) {
            ownedCards.put(key, cards.getInt(key));
        }

        unlockedUmbrellas.clear();
        ListTag umbrellasTag = tag.getList("unlockedUmbrellas", Tag.TAG_STRING);
        for (int i = 0; i < umbrellasTag.size(); i++) {
            unlockedUmbrellas.add(umbrellasTag.getString(i));
        }

        unlockedMaus.clear();
        ListTag mausTag = tag.getList("unlockedMaus", Tag.TAG_STRING);
        for (int i = 0; i < mausTag.size(); i++) {
            unlockedMaus.add(mausTag.getString(i));
        }

        shuApps.clear();
        CompoundTag shuAppsTag = tag.getCompound("shuApps");
        for (String k : shuAppsTag.getAllKeys()) shuApps.put(k, shuAppsTag.getString(k));

        shuMastery.clear();
        CompoundTag shuMasteryTag = tag.getCompound("shuMastery");
        for (String k : shuMasteryTag.getAllKeys()) shuMastery.put(k, shuMasteryTag.getInt(k));

        customHatsus.clear();
        CompoundTag customHatsusTag = tag.getCompound("customHatsus");
        for (String k : customHatsusTag.getAllKeys()) {
            customHatsus.put(k, com.myhunterxh.hatsu.custom.CustomHatsuData.fromNbt(customHatsusTag.getCompound(k)));
        }
        customHatsuSlots = Math.max(0, Math.min(3, tag.getInt("customHatsuSlots")));

        learnedUpgrades.clear();
        ListTag upgradesTag = tag.getList("learnedUpgrades", Tag.TAG_STRING);
        for (int i = 0; i < upgradesTag.size(); i++) {
            learnedUpgrades.add(upgradesTag.getString(i));
        }

        completedTrust.clear();
        ListTag trustTag = tag.getList("completedTrust", Tag.TAG_STRING);
        for (int i = 0; i < trustTag.size(); i++) {
            completedTrust.add(trustTag.getString(i));
        }
        bonds.load(tag.getCompound("bonds"));

        learnedHatsu.clear();
        ListTag hatsu = tag.getList("learnedHatsu", Tag.TAG_STRING);
        for (int i = 0; i < hatsu.size(); i++) {
            learnedHatsu.add(hatsu.getString(i));
        }

        defeatedBosses.clear();
        ListTag bosses = tag.getList("defeatedBosses", Tag.TAG_STRING);
        for (int i = 0; i < bosses.size(); i++) {
            defeatedBosses.add(bosses.getString(i));
        }

        phoneContacts.clear();
        ListTag contacts = tag.getList("phoneContacts", Tag.TAG_STRING);
        for (int i = 0; i < contacts.size(); i++) {
            phoneContacts.add(contacts.getString(i));
        }

        mentorContacts.clear();
        ListTag mentors = tag.getList("mentorContacts", Tag.TAG_STRING);
        for (int i = 0; i < mentors.size(); i++) {
            mentorContacts.add(mentors.getString(i));
        }

        bestiaryDiscovered.clear();
        ListTag bestiary = tag.getList("bestiaryDiscovered", Tag.TAG_STRING);
        for (int i = 0; i < bestiary.size(); i++) {
            bestiaryDiscovered.add(bestiary.getString(i));
        }

        ListTag equipped = tag.getList("equippedHatsus", Tag.TAG_STRING);
        for (int i = 0; i < EQUIP_SLOTS; i++) {
            equippedHatsus.set(i, i < equipped.size() ? equipped.getString(i) : "");
        }

        hatsuCooldowns.clear();
        CompoundTag cooldowns = tag.getCompound("hatsuCooldowns");
        for (String key : cooldowns.getAllKeys()) {
            hatsuCooldowns.put(key, cooldowns.getInt(key));
        }
        mentorLoyalty.clear();
        CompoundTag loyalty = tag.getCompound("mentorLoyalty");
        for (String key : loyalty.getAllKeys()) {
            mentorLoyalty.put(key, loyalty.getInt(key));
        }
        defeatedMeruem = tag.getBoolean("defeatedMeruem");
        if (tag.contains("reputationAssociation")) {
            reputationAssociation = tag.getInt("reputationAssociation");
            reputationMafia = tag.getInt("reputationMafia");
            reputationAnts = tag.getInt("reputationAnts");
        }
        missionType = tag.getString("missionType");
        missionTarget = tag.getString("missionTarget");
        missionRequired = tag.getInt("missionRequired");
        missionProgress = tag.getInt("missionProgress");
        missionGivesFragment = tag.getBoolean("missionGivesFragment");
        starFragments = Math.max(0, tag.getInt("starFragments"));
        jenny = Math.max(0, tag.getInt("jenny"));
        missionsCompleted = Math.max(0, tag.getInt("missionsCompleted"));
        hunterRole = com.myhunterxh.nen.HunterRole.byName(tag.getString("hunterRole"));
        rolePrestige.clear();
        CompoundTag roles = tag.getCompound("rolePrestige");
        for (String key : roles.getAllKeys()) {
            rolePrestige.put(key, roles.getInt(key));
        }
        outlawBounty = Math.max(0, tag.getInt("outlawBounty"));
        nenXpSpent = Math.max(0, tag.getInt("nenXpSpent"));
        meditationDay = tag.contains("meditationDay") ? tag.getLong("meditationDay") : -1;
        meditationXpToday = Math.max(0, tag.getInt("meditationXpToday"));
        hunterClan = com.myhunterxh.nen.HunterClan.byName(tag.getString("hunterClan"));
        personalityLeaning = NenType.byName(tag.getString("personalityLeaning"));
        characterCreated = tag.getBoolean("characterCreated");
        storyStage = tag.getInt("storyStage");
        storyChapter = tag.getString("storyChapter");
        storyProgress = Math.max(0, tag.getInt("storyProgress"));
        storyChoice = tag.getString("storyChoice");
        islandAnswer = tag.getString("islandAnswer");
        innate.load(tag.getCompound("innate"));
        hunt.load(tag.getCompound("hunt"));
        prestige.load(tag.getCompound("prestige"), provider);
        expedition.load(tag.getCompound("expedition"));
        nameless.load(tag.getCompound("nameless"));
        fusion.load(tag.getCompound("fusion"));
        robe.load(tag.getCompound("robe"));
        stars.load(tag.getCompound("stars"));
        coliseum.load(tag.getCompound("coliseum"));
        talk.load(tag.getCompound("talk"));
        speech.load(tag.getCompound("speech"));
        quickOff = tag.getInt("quickOff");
        CompoundTag training = tag.getCompound("islandTraining");
        trainingBest.clear();
        trainingDay.clear();
        for (IslandZone zone : IslandZone.sectors()) {
            if (training.contains(zone.id)) trainingBest.put(zone.id, training.getInt(zone.id));
            if (training.contains(zone.id + "_day")) trainingDay.put(zone.id, training.getLong(zone.id + "_day"));
        }
        CompoundTag attributes = tag.getCompound("attributes");
        for (com.myhunterxh.nen.HunterAttribute a : com.myhunterxh.nen.HunterAttribute.values()) {
            int[] v = attributes.getIntArray(a.getSerialName());
            setAttributeEffort(a, v.length > 0 ? v[0] : 0);
            setAttributePoints(a, v.length > 1 ? v[1] : 0);
            setAttributeEffortToday(a, v.length > 2 ? v[2] : 0);
        }
        attributePointsEarned = Math.max(0, tag.getInt("attributePointsEarned"));
        attributeDay = tag.contains("attributeDay") ? tag.getLong("attributeDay") : -1;
    }
}
