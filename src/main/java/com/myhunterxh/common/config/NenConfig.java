package com.myhunterxh.common.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Toda la configuracion numerica del sistema de Nen. Ningun valor del sistema
 * debe estar hardcodeado: todo se lee desde aqui. Implementado con NeoForge Config.
 */
public final class NenConfig {

    public static final ModConfigSpec SPEC;
    public static final NenConfig COMMON;

    static {
        Pair<NenConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(NenConfig::new);
        COMMON = pair.getLeft();
        SPEC = pair.getRight();
    }

    // --- El Continente Oscuro (paquete expedition) ---
    public final ModConfigSpec.DoubleValue seedAura;
    public final ModConfigSpec.IntValue seedSeconds;
    public final ModConfigSpec.DoubleValue fruitAura;
    public final ModConfigSpec.IntValue fruitSeconds;
    public final ModConfigSpec.DoubleValue fruitRipen;
    public final ModConfigSpec.DoubleValue rootDamage;
    public final ModConfigSpec.IntValue rootEvery;
    public final ModConfigSpec.DoubleValue islandMemory;
    public final ModConfigSpec.DoubleValue airDamage;
    public final ModConfigSpec.IntValue[] pressureSeconds;
    public final ModConfigSpec.IntValue pressureRelief;
    public final ModConfigSpec.DoubleValue pressureDamage;
    public final ModConfigSpec.DoubleValue pressureAura;
    public final ModConfigSpec.IntValue[] sealSeconds;
    public final ModConfigSpec.IntValue[] trialSeconds;
    public final ModConfigSpec.DoubleValue[] trialDamage;
    public final ModConfigSpec.IntValue crustSeconds;
    public final ModConfigSpec.DoubleValue pulseShare;
    public final ModConfigSpec.IntValue callSeconds;
    public final ModConfigSpec.IntValue memoryReach;
    public final ModConfigSpec.IntValue memoryJenny;
    public final ModConfigSpec.IntValue districtXp;
    public final ModConfigSpec.IntValue districtJenny;

    // --- Prestigio (paquete prestige) ---
    public final ModConfigSpec.DoubleValue veinChance;
    public final ModConfigSpec.DoubleValue beltBelow;
    public final ModConfigSpec.DoubleValue beltAura;
    public final ModConfigSpec.IntValue beltSeconds;
    public final ModConfigSpec.IntValue forgeRepairSeconds;
    public final ModConfigSpec.IntValue beaconSeconds;
    public final ModConfigSpec.IntValue loadoutSeconds;
    public final ModConfigSpec.IntValue trackerRadius;
    public final ModConfigSpec.DoubleValue temperStep;
    public final ModConfigSpec.IntValue temperCost;

    // --- Caza (paquete hunt) ---
    public final ModConfigSpec.BooleanValue huntGames;
    public final ModConfigSpec.BooleanValue huntNeedsMark;
    public final ModConfigSpec.IntValue huntMarkLook, huntMarkSeconds, huntMarkMax, huntMarkHerd, huntKnifePreys;
    public final ModConfigSpec.IntValue huntBodySeconds;
    public final ModConfigSpec.IntValue huntMaxBodies;
    public final ModConfigSpec.IntValue huntStudiesPerReward;
    public final ModConfigSpec.DoubleValue huntSpoil;
    public final ModConfigSpec.DoubleValue huntWeaponClean;
    public final ModConfigSpec.DoubleValue huntSkinningSteady;
    /** XP, Jenny de una bolsa y reputación de una insignia, según la letra (de D a SS). */
    public final ModConfigSpec.IntValue[] huntXp;
    public final ModConfigSpec.IntValue[] huntJenny;
    public final ModConfigSpec.IntValue[] huntReputation;
    // Bestias alfa.
    public final ModConfigSpec.IntValue alphaMargin;
    public final ModConfigSpec.DoubleValue alphaHealth;
    public final ModConfigSpec.DoubleValue alphaHealthPerLevel;
    public final ModConfigSpec.DoubleValue alphaDamage;
    public final ModConfigSpec.DoubleValue alphaDamagePerLevel;
    public final ModConfigSpec.IntValue alphaRest;
    public final ModConfigSpec.IntValue alphaBackMinutes;
    public final ModConfigSpec.DoubleValue alphaXpPerLevel;
    // Equipo de caza: lo que da cada armadura entera en SS, y la parte que da cada letra.
    public final ModConfigSpec.DoubleValue huntBeastDamage;
    public final ModConfigSpec.DoubleValue huntScaleKnockback;
    public final ModConfigSpec.DoubleValue huntSilkSpeed;
    public final ModConfigSpec.DoubleValue huntSpecterAura;
    public final ModConfigSpec.DoubleValue[] huntGradeShare;
    // Instintos.
    public final ModConfigSpec.IntValue instinctEmberSeconds;
    public final ModConfigSpec.IntValue instinctEmberRecharge;
    public final ModConfigSpec.IntValue instinctTrailRadius;
    public final ModConfigSpec.DoubleValue instinctClaw;
    public final ModConfigSpec.DoubleValue instinctShell;
    public final ModConfigSpec.IntValue instinctTremorRadius;

    // --- Enemigos corrientes que crecen con el jugador (FoeGrowth) ---
    public final ModConfigSpec.DoubleValue foePerPlayerLevel;
    public final ModConfigSpec.IntValue foeAwakenLevel;
    public final ModConfigSpec.DoubleValue foeHealthGrowth;
    public final ModConfigSpec.DoubleValue foeDamagePerLevel;
    public final ModConfigSpec.IntValue foeIslandMargin;
    public final ModConfigSpec.DoubleValue foeXpPerLevel;
    public final ModConfigSpec.DoubleValue foeFuryEnhancer;
    public final ModConfigSpec.DoubleValue foeFuryTransmuter;
    public final ModConfigSpec.DoubleValue foeFurySpecialist;
    public final ModConfigSpec.DoubleValue foeBlast;

    // --- Regeneracion ---
    public final ModConfigSpec.IntValue regenRefillSeconds;
    public final ModConfigSpec.DoubleValue regenOutOfCombat;
    public final ModConfigSpec.DoubleValue regenZetsu;
    public final ModConfigSpec.DoubleValue regenAuraOff;

    // --- Ren (estado sostenido) ---
    public final ModConfigSpec.DoubleValue renBoostMultiplier;
    public final ModConfigSpec.IntValue renDurationTicks;
    public final ModConfigSpec.IntValue renCooldownTicks;
    public final ModConfigSpec.IntValue renCooldownMinTicks;
    public final ModConfigSpec.DoubleValue renCooldownPerHeld;
    public final ModConfigSpec.DoubleValue renStrikeMultiplier;
    public final ModConfigSpec.DoubleValue renDrainPerSecond;

    // --- XP por combate y dominio del aura (Fase 8) ---
    public final ModConfigSpec.DoubleValue xpNenDamagePerPoint;
    public final ModConfigSpec.IntValue xpNenDamageCap;
    public final ModConfigSpec.IntValue xpNenDamageRefillPerSecond;
    public final ModConfigSpec.IntValue xpSustainPerInterval;
    public final ModConfigSpec.IntValue xpSustainIntervalTicks;

    // --- Meditacion (Piedra de Meditacion) ---
    // ── Ciencia Quimera ──
    public final ModConfigSpec.IntValue prepSeconds;
    public final ModConfigSpec.IntValue wrapSeconds;
    public final ModConfigSpec.DoubleValue prepTraining;
    public final ModConfigSpec.DoubleValue prepEn;
    public final ModConfigSpec.IntValue prepShu;
    public final ModConfigSpec.DoubleValue prepMeditation;
    public final ModConfigSpec.DoubleValue awakeTime;
    public final ModConfigSpec.DoubleValue awakeDamage;

    public final ModConfigSpec.IntValue meditationIntervalTicks;
    public final ModConfigSpec.IntValue meditationXpPerInterval;
    public final ModConfigSpec.DoubleValue meditationAuraPerInterval;
    public final ModConfigSpec.IntValue meditationDailyXpCap;

    // --- Prueba de Ren (batir tu marca de Ren sostenido) ---
    public final ModConfigSpec.IntValue renTestMilestoneTicks;
    public final ModConfigSpec.IntValue renTestXpPerMilestone;
    public final ModConfigSpec.DoubleValue renTestAuraPerMilestone;

    // --- Ko (golpe concentrado) ---
    public final ModConfigSpec.IntValue koWindowTicks;
    public final ModConfigSpec.DoubleValue koRefund;
    /** Coste de Ko (fracción del aura MÁXIMA) escalado por tier — decisión táctica, no DPS sostenido. */
    public final ModConfigSpec.DoubleValue koCostPrincipiante;
    public final ModConfigSpec.DoubleValue koCostAvanzado;
    public final ModConfigSpec.DoubleValue koCostExperto;
    public final ModConfigSpec.DoubleValue koCostElite;
    public final ModConfigSpec.IntValue koCooldownTicks;
    // Multiplicadores de Ko por tier (dañoKo = 1×mult; el puño supera armas vanilla a tier alto)
    public final ModConfigSpec.DoubleValue koTierPrincipiante;
    public final ModConfigSpec.DoubleValue koTierAvanzado;
    public final ModConfigSpec.DoubleValue koTierExperto;
    public final ModConfigSpec.DoubleValue koTierElite;

    // --- Ken (defensa total) ---
    public final ModConfigSpec.DoubleValue kenCostPerSecond;

    // --- Ryu (redistribucion de aura: ataque + defensa equilibrados) ---
    public final ModConfigSpec.DoubleValue ryuStrikeMultiplier;
    public final ModConfigSpec.DoubleValue ryuDrainPerSecond;

    // --- Ten (el aura defensiva tambien refuerza levemente los golpes) ---
    public final ModConfigSpec.DoubleValue tenOffenseMultiplier;

    // --- Banco de Jenny (cajero: monedero <-> monedas fisicas) ---
    public final ModConfigSpec.IntValue bankCoinValue;

    // --- En (percepcion de aura) ---
    public final ModConfigSpec.DoubleValue enCostPerSecond;
    public final ModConfigSpec.IntValue enRadiusBase;
    public final ModConfigSpec.IntValue enRadiusMax;

    // --- Gyo (revelar auras ocultas) ---
    public final ModConfigSpec.IntValue gyoDurationTicks;
    public final ModConfigSpec.IntValue gyoCooldownTicks;
    public final ModConfigSpec.IntValue clashBeats, clashEvery, clashFast, clashWindow, clashBoss, clashStagger, clashRivalEvery, clashRivalWindup;
    public final ModConfigSpec.DoubleValue clashCharge, clashRest, clashLoss, clashRivalMult;
    public final ModConfigSpec.BooleanValue clashPlayers;
    // Un mundo que se mueve
    public final ModConfigSpec.BooleanValue squadOn, groundOn;
    public final ModConfigSpec.IntValue groundSee, groundLeash, groundFriend, groundFoe, groundGrace, groundAnger, groundFame;
    public final ModConfigSpec.DoubleValue groundToll, groundGift, groundBeastLevel, groundBeastPart;
    public final ModConfigSpec.IntValue squadCell, squadDays, squadSee, squadSlope, squadSight, squadSightZetsu, squadLeash, squadShout, squadClose, squadRanged, squadStay, auraGroupSee, auraGroupLeast;
    public final ModConfigSpec.DoubleValue squadChance, squadChiefHealth, squadChiefDamage, squadLedDamage, squadYield, squadWorthLow, squadWorthHigh, squadStolen;
    public final ModConfigSpec.BooleanValue happenOn;
    public final ModConfigSpec.IntValue happenEvery, happenLast, happenFrom, happenTo, happenSee, happenCaravanFoes, happenCaravanBlows, happenCaravanStay, happenRockOre;
    public final ModConfigSpec.DoubleValue happenPreyHealth, happenPreyDamage, happenWantedHealth, happenWantedDamage, happenWantedPay, happenCaravanPrice, talkDays, talkGood, talkBad, fleeRadius;
    public final ModConfigSpec.IntValue partySize, partyInviteSeconds, duelMaxSeconds;
    public final ModConfigSpec.DoubleValue partyReach, partyXpShare, partyJobMore, partyStoryReach, partyStoryTough, duelRadius;
    // Elementos
    public final ModConfigSpec.IntValue reactTicks, reactRest, reactShockTicks, reactFreezeTicks, reactSteamTicks, reactPlagueTicks;
    public final ModConfigSpec.DoubleValue reactRadius, reactBottle, reactShock, reactShockSelf, reactFreeze, reactSteam, reactFlare, reactShatter, reactBlast;
    public final ModConfigSpec.IntValue inWindowTicks, inRestTicks, inLostTicks, inPierceLevels, inPrickTicks, inPrickEarly, inTimelyTicks, inOpenTicks, inDoubleTicks;
    public final ModConfigSpec.DoubleValue inCost, inFoeChance, inFoeHit, inDoubleHealth;

    // --- Mau (触, instinto innato del tipo de Nen) ---
    public final ModConfigSpec.DoubleValue mauAuraCost;     // coste base (común); menor que cualquier Hatsu
    public final ModConfigSpec.IntValue mauCooldownTicks;   // cooldown base (común)
    // Balance por rareza: cuanto más potente (rara/épica), más coste y MÁS cooldown.
    public final ModConfigSpec.DoubleValue mauCooldownRareMult;
    public final ModConfigSpec.DoubleValue mauCooldownEpicMult;
    public final ModConfigSpec.DoubleValue mauAuraCostRareMult;
    public final ModConfigSpec.DoubleValue mauAuraCostEpicMult;
    // Efectos con enganche de combate (Puño certero / Manto elemental).
    public final ModConfigSpec.DoubleValue mauPunoCritMult;
    public final ModConfigSpec.DoubleValue mauPunoKnockback;
    public final ModConfigSpec.DoubleValue mauMantoDamage;

    // --- Impacto destructivo de Hatsus (efectos ambientales, NO tocan el dano) ---
    public final ModConfigSpec.BooleanValue impactBlockDamage;       // interruptor maestro (anti-griefing)
    public final ModConfigSpec.DoubleValue impactMaxBlockHardness;   // techo de dureza (respeta obsidiana/bedrock)
    public final ModConfigSpec.IntValue impactCraterRadius;          // crateres pequenos (Jajanken Rock, etc.)
    public final ModConfigSpec.IntValue impactExplosionRadius;       // explosiones grandes (Big Bang, Rose Bomb)
    public final ModConfigSpec.BooleanValue impactElementalTerrain;  // efectos elementales en terreno (Transmutador)

    // --- Efectos 3D (GeckoLib) — opcionales; con false solo se ven las particulas vanilla ---
    public final ModConfigSpec.BooleanValue enable3dModels;    // interruptor maestro
    public final ModConfigSpec.BooleanValue enable3dAura;      // aura de llama 3D del jugador
    public final ModConfigSpec.BooleanValue enable3dChargeOrb; // energía que se junta en la mano
    // Cartas del Libro
    private final java.util.Map<String, ModConfigSpec.IntValue> cardSeconds = new java.util.HashMap<>();
    public final ModConfigSpec.IntValue cardMagnetRadius;
    public final ModConfigSpec.IntValue cardInsightRadius;
    public final ModConfigSpec.DoubleValue cardRepair;
    public final ModConfigSpec.DoubleValue cardMirror;
    public final ModConfigSpec.DoubleValue cardPhoenix;
    public final ModConfigSpec.DoubleValue cardLesson;
    public final ModConfigSpec.IntValue cardBossLimit;
    public final ModConfigSpec.IntValue cardBossReward;
    private final java.util.Map<com.myhunterxh.card.CardRarity, ModConfigSpec.IntValue> cardRecharge =
            new java.util.EnumMap<>(com.myhunterxh.card.CardRarity.class);

    /** Segundos hasta poder repetir una carta de esta rareza. */
    public int cardRechargeSeconds(com.myhunterxh.card.CardRarity rarity) {
        return cardRecharge.get(rarity).get();
    }

    /** Segundos que dura lo que hace una carta. */
    public int cardSeconds(String cardId) {
        return cardSeconds.get(cardId).get();
    }

    // Jefes de Greed Island y Pórpora
    public final ModConfigSpec.BooleanValue bossCues;
    public final ModConfigSpec.DoubleValue bossWindup;
    public final ModConfigSpec.IntValue bossThinkTicks;
    public final ModConfigSpec.IntValue bossMinLevel;
    public final ModConfigSpec.DoubleValue bossGuard;
    public final ModConfigSpec.DoubleValue bossOpenGuard;
    public final ModConfigSpec.DoubleValue bossStaggerGuard;

    public final ModConfigSpec.BooleanValue singleRowHearts;
    public final ModConfigSpec.BooleanValue storyCalls;
    public final ModConfigSpec.BooleanValue castAnimations;    // postura del cuerpo al cargar y lanzar

    // Atributos del Cazador (Ficha)
    public final ModConfigSpec.IntValue attrTrainedMax;
    public final ModConfigSpec.IntValue attrPointsMax;
    public final ModConfigSpec.IntValue attrEffortCost;
    // Isla de Pórpora (arco 3). Los vectores van en el orden de IslandZone.
    public final ModConfigSpec.IntValue[] islandFoeLevel;
    public final ModConfigSpec.DoubleValue[] islandFoeHealth;
    public final ModConfigSpec.DoubleValue[] islandFoeDamage;
    public final ModConfigSpec.IntValue[] islandFoeJenny;
    public final ModConfigSpec.DoubleValue islandCardChance;
    public final ModConfigSpec.IntValue islandMaxFoes;
    public final ModConfigSpec.IntValue islandMaxFoesArea;
    public final ModConfigSpec.IntValue islandContractKills;
    public final ModConfigSpec.IntValue islandContractCrystals;
    public final ModConfigSpec.DoubleValue islandContractMult;
    public final ModConfigSpec.IntValue islandTravelCost;
    public final ModConfigSpec.IntValue[] trainEffort;
    public final ModConfigSpec.IntValue[] trainJenny;
    public final ModConfigSpec.DoubleValue trainJennyPerZone;
    public final ModConfigSpec.IntValue[] raceSeconds;
    public final ModConfigSpec.IntValue[] huntEchoes;
    public final ModConfigSpec.IntValue huntSeconds;
    public final ModConfigSpec.IntValue[] quarryRocks;
    public final ModConfigSpec.IntValue quarrySeconds;
    public final ModConfigSpec.DoubleValue quarryRockHealth;
    public final ModConfigSpec.DoubleValue quarryNoAura;
    public final ModConfigSpec.IntValue[] beachPosture;
    public final ModConfigSpec.IntValue beachSeconds;
    public final ModConfigSpec.DoubleValue beachHit;
    public final ModConfigSpec.IntValue[] swampAura;
    public final ModConfigSpec.IntValue swampSeconds;
    public final ModConfigSpec.DoubleValue swampDrain;
    public final ModConfigSpec.DoubleValue swampLampCost;
    public final ModConfigSpec.IntValue[] windSeconds;
    public final ModConfigSpec.IntValue windTotalSeconds;
    public final ModConfigSpec.DoubleValue windPush;

    public final ModConfigSpec.IntValue attrEffortDailyCap;
    public final ModConfigSpec.IntValue attrLevelsPerPoint;
    public final ModConfigSpec.IntValue attrTrainedPerPoint;
    public final ModConfigSpec.IntValue attrEffortHit;
    public final ModConfigSpec.IntValue attrEffortKo;
    public final ModConfigSpec.IntValue attrEffortSpar;
    public final ModConfigSpec.IntValue attrEffortGuard;
    public final ModConfigSpec.IntValue attrEffortArena;
    public final ModConfigSpec.IntValue attrEffortRun;
    public final ModConfigSpec.IntValue attrEffortDodge;
    public final ModConfigSpec.IntValue attrEffortRen;
    public final ModConfigSpec.DoubleValue attrEffortAuraSpent;
    public final ModConfigSpec.IntValue attrEffortHatsu;
    public final ModConfigSpec.IntValue attrEffortMeditation;
    public final ModConfigSpec.IntValue attrEffortPerceive;
    public final ModConfigSpec.IntValue attrEffortBestiary;
    public final ModConfigSpec.DoubleValue attrStrengthDamage;
    public final ModConfigSpec.DoubleValue attrEnduranceHealth;
    public final ModConfigSpec.DoubleValue attrEnduranceFloor;
    public final ModConfigSpec.DoubleValue attrAgilitySpeed;
    public final ModConfigSpec.DoubleValue attrAgilityAttackSpeed;
    public final ModConfigSpec.DoubleValue attrAuraMax;
    public final ModConfigSpec.DoubleValue attrControlCost;
    public final ModConfigSpec.DoubleValue attrControlRegen;
    public final ModConfigSpec.DoubleValue attrPerceptionRange;
    public final ModConfigSpec.IntValue attrTier1;
    public final ModConfigSpec.IntValue attrTier2;
    public final ModConfigSpec.IntValue attrTier3;
    public final ModConfigSpec.DoubleValue attrPunchPush;
    public final ModConfigSpec.DoubleValue attrKoCrackDamage;
    public final ModConfigSpec.DoubleValue attrKoCrackRadius;
    public final ModConfigSpec.DoubleValue attrFirstStrike;
    public final ModConfigSpec.DoubleValue attrSteady;
    public final ModConfigSpec.IntValue attrLastBreathTicks;
    public final ModConfigSpec.DoubleValue attrSafeFall;
    public final ModConfigSpec.BooleanValue attrDodgeEnabled;
    public final ModConfigSpec.DoubleValue attrDodgeSpeed;
    public final ModConfigSpec.IntValue attrDodgeWindow;
    public final ModConfigSpec.IntValue attrDodgeCooldown;
    public final ModConfigSpec.DoubleValue attrDodgeAura;
    public final ModConfigSpec.DoubleValue attrDodgeCrit;
    public final ModConfigSpec.IntValue attrDodgeCritTicks;
    public final ModConfigSpec.DoubleValue attrIdleRegen;
    public final ModConfigSpec.DoubleValue attrEnduranceFloorKen;
    public final ModConfigSpec.DoubleValue attrCollapseFactor;
    public final ModConfigSpec.IntValue attrCheapEvery;
    public final ModConfigSpec.DoubleValue attrCheapFactor;
    public final ModConfigSpec.DoubleValue attrBackAlertRadius;
    public final ModConfigSpec.DoubleValue cmpRefDamage;
    public final ModConfigSpec.DoubleValue cmpRefHealth;
    public final ModConfigSpec.DoubleValue cmpRefSpeedMin;
    public final ModConfigSpec.DoubleValue cmpRefSpeedMax;
    public final ModConfigSpec.DoubleValue cmpRefAura;
    public final ModConfigSpec.DoubleValue cmpAuraPerHatsu;
    public final ModConfigSpec.DoubleValue cmpRefCast;
    public final ModConfigSpec.DoubleValue cmpRefFollow;
    public final ModConfigSpec.DoubleValue cmpFoeHits;
    public final ModConfigSpec.DoubleValue cmpMyHits;
    public final ModConfigSpec.DoubleValue cmpEasy;
    public final ModConfigSpec.DoubleValue cmpGood;
    public final ModConfigSpec.DoubleValue cmpEven;
    public final ModConfigSpec.DoubleValue cmpHard;
    public final ModConfigSpec.IntValue cmpHiddenBelow;

    // --- Hatsu (tecnicas aprendidas de mentores) ---
    public final ModConfigSpec.DoubleValue hatsuDamageMultiplier; // sube el dano de TODAS las Hatsu
    public final ModConfigSpec.IntValue hatsuTwoStepWindowTicks; // tiempo para el segundo toque
    public final ModConfigSpec.DoubleValue hatsuTwoStepLeash;    // distancia a la que se suelta el objetivo
    public final ModConfigSpec.DoubleValue hatsuBossControl;
    public final ModConfigSpec.DoubleValue hatsuSilencedGuard;
    public final ModConfigSpec.DoubleValue hatsuAnalyzedBonus;

    // --- Mentores (combate y recompensa) ---
    public final ModConfigSpec.DoubleValue mentorBaseMaxHealth;
    public final ModConfigSpec.DoubleValue mentorMaxHealthPerRank;
    public final ModConfigSpec.DoubleValue mentorBaseAttackDamage;
    public final ModConfigSpec.DoubleValue mentorAttackPerRank;
    public final ModConfigSpec.DoubleValue mentorBaseMovementSpeed;
    public final ModConfigSpec.DoubleValue mentorSpeedPerRank;
    public final ModConfigSpec.DoubleValue mentorHealthPerPlayerLevel;
    public final ModConfigSpec.DoubleValue mentorAttackPerPlayerLevel;
    public final ModConfigSpec.DoubleValue mentorSpeedPerPlayerLevel;
    public final ModConfigSpec.IntValue mentorHatsuIntervalTicks;
    public final ModConfigSpec.DoubleValue mentorHatsuDamageFactor;
    public final ModConfigSpec.IntValue mentorHatsuRadius;

    // --- Sparring (duelo no letal con mentores) ---
    public final ModConfigSpec.DoubleValue sparKoHealthFraction;
    public final ModConfigSpec.IntValue sparWinXp;
    public final ModConfigSpec.IntValue sparXpPerSecond;
    public final ModConfigSpec.IntValue sparMaxEnduranceXp;
    public final ModConfigSpec.DoubleValue sparMaxRangeBlocks;
    public final ModConfigSpec.IntValue sparMaxDurationTicks;
    public final ModConfigSpec.IntValue sparCooldownTicks;
    public final ModConfigSpec.DoubleValue xpMentorMultiplier;

    // --- Coliseo del Cielo (Heavens Arena) ---
    public final ModConfigSpec.IntValue arenaMaxFloor;
    public final ModConfigSpec.IntValue arenaTier2Floor;
    public final ModConfigSpec.IntValue arenaNenFloor;
    public final ModConfigSpec.IntValue[] masteryUses;
    public final ModConfigSpec.DoubleValue masteryDamage, masteryCost, masteryCooldown, masteryReach;
    public final ModConfigSpec.IntValue masteryFree;
    public final ModConfigSpec.DoubleValue trialYield;
    public final ModConfigSpec.DoubleValue arenaHpBase, arenaDmgBase, arenaKnockback;
    public final ModConfigSpec.IntValue arenaPatience;
    public final ModConfigSpec.DoubleValue arenaHpPerFloor;
    public final ModConfigSpec.DoubleValue arenaDmgPerFloor;
    public final ModConfigSpec.IntValue arenaJennyBase;
    public final ModConfigSpec.IntValue arenaJennyPerFloor;
    public final ModConfigSpec.IntValue arenaXpBase;
    public final ModConfigSpec.IntValue arenaXpPerFloor;
    public final ModConfigSpec.IntValue arenaCooldownTicks;
    public final ModConfigSpec.IntValue arenaDistance, arenaTripSeconds, arenaTripPerWin;
    public final ModConfigSpec.DoubleValue arenaLoserHealth;

    // --- Combate ---
    public final ModConfigSpec.IntValue npcNenPowerMax;
    public final ModConfigSpec.DoubleValue combatDamageNoNen;
    public final ModConfigSpec.DoubleValue combatDamageTen;
    public final ModConfigSpec.DoubleValue combatDamageKen;
    public final ModConfigSpec.DoubleValue combatDamageAuraOnly;
    // Resistencia de TEN por tier (reducción de daño entrante, 0–1)
    public final ModConfigSpec.DoubleValue tenResistPrincipiante;
    public final ModConfigSpec.DoubleValue tenResistAvanzado;
    public final ModConfigSpec.DoubleValue tenResistExperto;
    public final ModConfigSpec.DoubleValue tenResistElite;
    // Resistencia de KEN/REN por tier (reducción de daño entrante, 0–1)
    public final ModConfigSpec.DoubleValue kenResistPrincipiante;
    public final ModConfigSpec.DoubleValue kenResistAvanzado;
    public final ModConfigSpec.DoubleValue kenResistExperto;
    public final ModConfigSpec.DoubleValue kenResistElite;

    // --- Colapso de aura ---
    public final ModConfigSpec.IntValue collapseWeaknessDuration;
    public final ModConfigSpec.IntValue collapseSlownessDuration;
    public final ModConfigSpec.IntValue collapseLockoutDuration;

    // --- Items impregnados ---
    public final ModConfigSpec.DoubleValue imbueAuraCost;
    public final ModConfigSpec.IntValue imbueDurationTicks;
    public final ModConfigSpec.IntValue imbueRenewTicks;
    public final ModConfigSpec.IntValue imbuePosthumousMinutes;
    // Factor de canalización de Ko según lo que llevas en la mano (0–1)
    public final ModConfigSpec.DoubleValue channelingFactorImbued;  // arma vanilla imbuida
    public final ModConfigSpec.DoubleValue channelingFactorVanilla; // arma vanilla sin imbue

    // --- Presencia abrumadora ---
    public final ModConfigSpec.IntValue presenceRangeBlocks;
    public final ModConfigSpec.IntValue presenceLevelDifferenceThreshold;

    // --- Transmision de aura ---
    public final ModConfigSpec.DoubleValue auraTransferPerSecond;
    public final ModConfigSpec.DoubleValue auraTransferFloor;

    // --- Examen ---
    public final ModConfigSpec.IntValue examQuizQuestions;
    public final ModConfigSpec.IntValue examQuizMinCorrect;
    public final ModConfigSpec.IntValue examQuizSecondsPerQuestion;
    public final ModConfigSpec.IntValue examRetryMinutes;
    public final ModConfigSpec.IntValue examArenaSurviveSeconds;
    public final ModConfigSpec.IntValue examCraftingSeconds;
    public final ModConfigSpec.IntValue examFinalDuelSeconds;
    // Balance de la Arena de Resistencia (oleadas + stats de los aspirantes por oleada).
    public final ModConfigSpec.IntValue examArenaWaves;
    public final ModConfigSpec.IntValue examArenaBaseMobsPerWave;
    public final ModConfigSpec.DoubleValue examMobBaseHealth;
    public final ModConfigSpec.DoubleValue examMobHealthPerWave;
    public final ModConfigSpec.DoubleValue examMobBaseAttack;
    public final ModConfigSpec.DoubleValue examMobAttackPerWave;

    // --- Teléfono de Cazador (Fase 10.4) ---
    public final ModConfigSpec.IntValue phoneNeteroLevel;
    public final ModConfigSpec.IntValue phoneNeteroStoryStage;
    // Arco 2: las mafias y el talisman
    public final ModConfigSpec.IntValue storyJobs;
    public final ModConfigSpec.IntValue storyXpPerChapter;
    public final ModConfigSpec.IntValue storyJennyPerChapter;
    public final ModConfigSpec.IntValue storyFinalJenny;
    public final ModConfigSpec.DoubleValue storyRadius;
    public final ModConfigSpec.IntValue storyFleeSeconds;
    public final ModConfigSpec.IntValue storyMaxSeconds;
    public final ModConfigSpec.IntValue storyRetrySeconds;
    public final ModConfigSpec.DoubleValue caravanHealth;
    public final ModConfigSpec.DoubleValue caravanTaken;
    public final ModConfigSpec.IntValue caravanRestSeconds;
    public final ModConfigSpec.DoubleValue caravanRestHeal;
    public final ModConfigSpec.IntValue workshopSeconds;
    public final ModConfigSpec.IntValue workshopMachines;
    public final ModConfigSpec.DoubleValue workshopHeal;
    public final ModConfigSpec.DoubleValue workshopTaken;
    public final ModConfigSpec.IntValue auctionDeposit;
    public final ModConfigSpec.DoubleValue nodesTaken;
    public final ModConfigSpec.DoubleValue nodesOpenDealt;
    public final ModConfigSpec.DoubleValue heartPhaseAt;
    public final ModConfigSpec.DoubleValue heartPhaseHeal;
    public final ModConfigSpec.IntValue heartOpenSeconds;
    public final ModConfigSpec.IntValue heartClosedSeconds;
    public final ModConfigSpec.DoubleValue heartOpenTaken;
    public final ModConfigSpec.DoubleValue heartOpenDealt;
    public final ModConfigSpec.DoubleValue heartClosedTaken;
    public final ModConfigSpec.IntValue endingRep;
    public final ModConfigSpec.DoubleValue endingAssocXp;
    public final ModConfigSpec.DoubleValue endingFamilyJenny;
    // Arco 4: el Primero, el renacer y las habilidades natas
    public final ModConfigSpec.IntValue firstPatienceSeconds;
    public final ModConfigSpec.IntValue firstPatienceHits;
    public final ModConfigSpec.IntValue firstRestSeconds;
    public final ModConfigSpec.DoubleValue rebirthXp;
    public final ModConfigSpec.DoubleValue rebirthJenny;
    public final ModConfigSpec.BooleanValue rebirthGearLimit;
    public final ModConfigSpec.DoubleValue oathFragile;
    public final ModConfigSpec.DoubleValue oathSlowAura;
    public final ModConfigSpec.DoubleValue oathEdge;
    public final ModConfigSpec.IntValue devourSeconds;
    public final ModConfigSpec.IntValue elementSeconds;
    public final ModConfigSpec.DoubleValue elementRadius;
    public final ModConfigSpec.IntValue pulsePeriod;
    public final ModConfigSpec.IntValue pulseOpenSeconds;
    public final ModConfigSpec.IntValue pulseSeconds;
    public final ModConfigSpec.IntValue eyesSeconds;
    public final ModConfigSpec.DoubleValue eyesMost;
    public final ModConfigSpec.IntValue thiefSeconds;
    public final ModConfigSpec.IntValue thiefStealSeconds;
    public final ModConfigSpec.DoubleValue thiefRange;
    public final ModConfigSpec.IntValue threadSeconds;
    public final ModConfigSpec.DoubleValue threadAura;
    public final ModConfigSpec.DoubleValue threadCatch;
    public final ModConfigSpec.IntValue shadowSeconds;
    private final java.util.Map<String, ModConfigSpec.DoubleValue[]> innateDials = new java.util.HashMap<>();
    // Ojo de Aura
    public final ModConfigSpec.IntValue eyeOpenSeconds;
    public final ModConfigSpec.DoubleValue eyeAura;
    public final ModConfigSpec.DoubleValue eyeCost;
    public final ModConfigSpec.IntValue eyeClosedSeconds;
    public final ModConfigSpec.IntValue eyeRestSeconds;
    public final ModConfigSpec.DoubleValue eyeUnsealedAura;
    public final ModConfigSpec.IntValue eyeUnsealedClosedSeconds;
    public final ModConfigSpec.IntValue visitSeconds;
    public final ModConfigSpec.IntValue gpsWaitSeconds;
    public final ModConfigSpec.IntValue gpsSearchRadiusChunks;

    // --- El Sin Nombre ---
    // Fusión con una bestia de Nen
    public final ModConfigSpec.IntValue fusionSeconds;
    public final ModConfigSpec.IntValue fusionLongSeconds;
    public final ModConfigSpec.IntValue fusionWait;
    public final ModConfigSpec.IntValue fusionHarmony;
    public final ModConfigSpec.IntValue fusionPowerHarmony;
    public final ModConfigSpec.IntValue fusionThirdHarmony;
    public final ModConfigSpec.IntValue fusionFinishHarmony;
    public final ModConfigSpec.DoubleValue fusionDamage;
    public final ModConfigSpec.DoubleValue fusionRest;
    public final ModConfigSpec.DoubleValue fusionBossShare;
    public final ModConfigSpec.DoubleValue fusionSeparateHealth;
    public final ModConfigSpec.DoubleValue fusionCut;
    public final ModConfigSpec.IntValue fusionRushWind;
    public final ModConfigSpec.IntValue fusionRushTicks;
    public final ModConfigSpec.DoubleValue fusionRushRest;
    public final ModConfigSpec.IntValue fusionClashTicks;
    public final ModConfigSpec.IntValue fusionClashBeat;
    public final ModConfigSpec.IntValue fusionClashBoss;
    public final ModConfigSpec.IntValue fusionStopTicks;
    public final ModConfigSpec.DoubleValue fusionStopCap;
    public final ModConfigSpec.IntValue fusionRewindTicks;
    public final ModConfigSpec.IntValue fusionAilmentTicks;
    public final ModConfigSpec.DoubleValue fusionExposed;
    public final ModConfigSpec.BooleanValue fusionScreen;
    public final ModConfigSpec.IntValue namelessRebirths;
    public final ModConfigSpec.IntValue namelessLevel;
    public final ModConfigSpec.DoubleValue echoHealth;
    public final ModConfigSpec.DoubleValue echoAttack;
    public final ModConfigSpec.DoubleValue echoHealthGrowth;
    public final ModConfigSpec.DoubleValue echoAttackGrowth;
    public final ModConfigSpec.IntValue echoAttackCap;
    public final ModConfigSpec.DoubleValue echoFury;
    public final ModConfigSpec.DoubleValue riftAlphaHealth;
    public final ModConfigSpec.DoubleValue riftAlphaAttack;
    public final ModConfigSpec.DoubleValue riftBossHealth;
    public final ModConfigSpec.DoubleValue riftBossAttack;
    public final ModConfigSpec.IntValue echoSeconds;
    public final ModConfigSpec.IntValue echoMost;
    public final ModConfigSpec.DoubleValue ashMult;
    public final ModConfigSpec.IntValue rowAsh;
    public final ModConfigSpec.IntValue rowMedal;
    public final ModConfigSpec.DoubleValue rowRest;
    public final ModConfigSpec.DoubleValue rowHealth;
    public final ModConfigSpec.DoubleValue rowAttack;
    public final ModConfigSpec.DoubleValue rowClimb;
    public final ModConfigSpec.IntValue rowGoldSeconds;
    public final ModConfigSpec.IntValue rowSilverSeconds;

    // --- Tu clan ---
    public final ModConfigSpec.IntValue clanRebirths;
    public final ModConfigSpec.IntValue huntmasterDay;
    public final ModConfigSpec.IntValue[] huntmasterPays;
    public final ModConfigSpec.DoubleValue huntmasterLodge;
    public final ModConfigSpec.EnumValue<Pace> pace;
    public final ModConfigSpec.BooleanValue starTrials;
    public final ModConfigSpec.IntValue trialTricks, trialSpecies2, trialSpecies3, trialHardLevel, trialUses2, trialUses3, trialFloor2, trialFloor3, trialFloorAgain;
    public final ModConfigSpec.IntValue clanCost;
    public final ModConfigSpec.DoubleValue clanGoods;
    public final ModConfigSpec.DoubleValue escortShareLeast, escortShareMost, escortAura;
    public final ModConfigSpec.IntValue escortBlowsLeast, escortBlowsMost, escortKnack, escortRest, escortHurtDays, escortLearnFoes, escortLearnDaily;
    public final ModConfigSpec.DoubleValue clanPay;
    public final ModConfigSpec.DoubleValue clanBuildRate;

    // --- Instructores: vínculo, lecciones y ramas ---
    public final ModConfigSpec.IntValue[] bondLevels;
    public final ModConfigSpec.DoubleValue bondAura;
    public final ModConfigSpec.DoubleValue bondCooldown;
    public final ModConfigSpec.IntValue[] bondLesson;
    public final ModConfigSpec.IntValue bondDuelWin;
    public final ModConfigSpec.IntValue bondDuelLose;
    public final ModConfigSpec.IntValue[] bondGift;
    public final ModConfigSpec.IntValue bondFavourite;
    public final ModConfigSpec.IntValue bondSilk;
    public final ModConfigSpec.IntValue bondTrial;
    public final ModConfigSpec.IntValue bondBranch;
    public final ModConfigSpec.IntValue branchBond;
    public final ModConfigSpec.IntValue branchUses;
    public final ModConfigSpec.IntValue trialPrice;
    public final ModConfigSpec.IntValue lessonSeconds;
    public final ModConfigSpec.DoubleValue[] lessonXp;
    public final ModConfigSpec.IntValue lessonsWithXp;
    public final ModConfigSpec.IntValue[] lessonEffort;
    /** Marcas de cada lección, en el orden de {@code LessonKind}. */
    public final ModConfigSpec.IntValue[][] lessonMarks;

    // --- XP de cazador ---
    public final ModConfigSpec.IntValue xpKillNoNen;
    public final ModConfigSpec.IntValue xpKillNen;
    public final ModConfigSpec.IntValue xpKillRen;
    public final ModConfigSpec.IntValue xpDungeon;
    public final ModConfigSpec.IntValue xpPvpWin;
    public final ModConfigSpec.IntValue xpAbsorbOrb;
    public final ModConfigSpec.IntValue xpHatsuUse;

    // --- Progresion por nivel (escalado encima de los valores base existentes) ---
    public final ModConfigSpec.DoubleValue progressionNenDamagePerLevel;
    public final ModConfigSpec.DoubleValue progressionNenDamageMax;
    public final ModConfigSpec.DoubleValue progressionMaxAuraBase;
    public final ModConfigSpec.DoubleValue progressionMaxAuraPerLevel;

    // --- Roles de cazador (prestigio y bonus) ---
    public final ModConfigSpec.IntValue roleMedicRegenBaseTicks;
    public final ModConfigSpec.IntValue roleMedicRegenTicksPerPrestige;
    public final ModConfigSpec.IntValue rolePrestigePerContract;
    public final ModConfigSpec.IntValue rolePrestigePerKill;

    // --- Forajido: recompensa por su cabeza (bounty) ---
    public final ModConfigSpec.IntValue outlawBountyPerHostile;
    public final ModConfigSpec.IntValue outlawBountyPerVillager;
    public final ModConfigSpec.IntValue outlawBountyPerPlayer;
    public final ModConfigSpec.IntValue outlawBountyMax;
    public final ModConfigSpec.IntValue outlawBountyDecayPer10s;
    public final ModConfigSpec.DoubleValue outlawBountyDamagePerPoint;
    public final ModConfigSpec.DoubleValue outlawBountyDamageMax;
    public final ModConfigSpec.DoubleValue outlawBountySpeedPerPoint;
    public final ModConfigSpec.DoubleValue outlawBountySpeedMax;

    // --- Clanes: pasivas tematicas ---
    public final ModConfigSpec.DoubleValue clanFreecsFallReduction;
    public final ModConfigSpec.DoubleValue clanZoldyckPoisonReduction;
    public final ModConfigSpec.DoubleValue clanKruegerRageThreshold;
    public final ModConfigSpec.DoubleValue clanKruegerRageBonus;
    public final ModConfigSpec.DoubleValue clanLucilferAuraStealFraction;
    public final ModConfigSpec.IntValue clanHuiGuoRouJennyPerKill;
    public final ModConfigSpec.DoubleValue clanNeteroAuraRegenBonus;
    public final ModConfigSpec.DoubleValue clanParistonXpBonus;
    public final ModConfigSpec.IntValue clanBiscuitHealTicks;
    public final ModConfigSpec.IntValue clanNostradeForesightRadius;

    // --- Bestia/familiar de Nen ---
    public final ModConfigSpec.DoubleValue beastBaseHealth;
    public final ModConfigSpec.DoubleValue beastHealthPerLevel;
    public final ModConfigSpec.DoubleValue beastBaseDamage;
    public final ModConfigSpec.DoubleValue beastDamagePerLevel;
    public final ModConfigSpec.DoubleValue beastAuraCost;
    public final ModConfigSpec.DoubleValue beastUpkeepPerSecond;

    // --- Clanes (bonus de atributo de inicio) ---
    public final ModConfigSpec.DoubleValue clanHealthBonus;
    public final ModConfigSpec.DoubleValue clanSpeedBonus;
    public final ModConfigSpec.DoubleValue clanAttackBonus;
    public final ModConfigSpec.DoubleValue clanArmorBonus;
    public final ModConfigSpec.DoubleValue clanAttackSpeedBonus;
    public final ModConfigSpec.DoubleValue clanKnockbackBonus;
    public final ModConfigSpec.DoubleValue clanReachBonus;
    public final ModConfigSpec.DoubleValue clanLuckBonus;

    // --- Misiones (recompensas y umbrales) ---
    public final ModConfigSpec.IntValue missionXpBase;
    public final ModConfigSpec.IntValue missionXpPerTier;
    public final ModConfigSpec.IntValue missionRepBase;
    public final ModConfigSpec.IntValue missionRepPerTier;
    public final ModConfigSpec.IntValue missionJennyBase;
    public final ModConfigSpec.IntValue missionJennyPerTier;
    public final ModConfigSpec.IntValue missionGoldBase;
    public final ModConfigSpec.IntValue missionGoldPerTier;
    public final ModConfigSpec.IntValue missionBonusItemsBase;
    public final ModConfigSpec.IntValue missionBonusItemsPerTier;
    public final ModConfigSpec.IntValue missionJennyItemBase;
    public final ModConfigSpec.IntValue missionJennyItemPerTier;
    public final ModConfigSpec.IntValue missionEliteXpBase;
    public final ModConfigSpec.IntValue missionEliteXpPerTier;
    public final ModConfigSpec.IntValue missionEliteRepBase;
    public final ModConfigSpec.IntValue missionEliteRepPerTier;
    public final ModConfigSpec.IntValue missionEliteJennyBase;
    public final ModConfigSpec.IntValue missionEliteJennyPerTier;
    public final ModConfigSpec.IntValue missionFragmentsPerStar;
    public final ModConfigSpec.DoubleValue missionStarBonus;
    public final ModConfigSpec.DoubleValue missionStarBonusTrials;
    public final ModConfigSpec.IntValue missionStarBonusXp;
    public final ModConfigSpec.IntValue missionRestSeconds;
    public final ModConfigSpec.IntValue missionEliteRepRequirement;
    public final ModConfigSpec.IntValue missionEliteRepRequirementHigh;
    public final ModConfigSpec.IntValue missionEliteChanceOneIn;
    public final ModConfigSpec.IntValue mafiaRepThresholdMid;
    public final ModConfigSpec.IntValue mafiaRepThresholdHigh;
    public final ModConfigSpec.IntValue mafiaGoldBase;
    public final ModConfigSpec.IntValue mafiaGoldPerBonus;
    public final ModConfigSpec.IntValue mafiaRepReward;
    public final ModConfigSpec.IntValue mafiaRepRewardPerBonus;
    public final ModConfigSpec.IntValue mafiaJennyBase;
    public final ModConfigSpec.IntValue mafiaJennyPerBonus;
    public final ModConfigSpec.IntValue mafiaJennyItemBase;
    public final ModConfigSpec.IntValue mafiaJennyItemPerBonus;

    // --- Reputacion (umbrales de comportamiento y rango social) ---
    public final ModConfigSpec.IntValue repAssocNoAggroExp;
    public final ModConfigSpec.IntValue repAssocNoAggroElite;
    public final ModConfigSpec.IntValue repMafiaIgnoreBasic;
    public final ModConfigSpec.IntValue repMafiaIgnoreGuards;
    public final ModConfigSpec.IntValue repMafiaMissionsUnlock;
    public final ModConfigSpec.IntValue repStandingRecognized;
    public final ModConfigSpec.IntValue repStandingRespected;
    public final ModConfigSpec.IntValue repStandingLegend;

    // --- Spawn de NPCs (ligado a rango y reputacion) ---
    public final ModConfigSpec.IntValue spawnHomeRadius, spawnClanRadius;
    public final ModConfigSpec.IntValue spawnCheckRadius;
    public final ModConfigSpec.IntValue spawnNotoriousThreshold;
    public final ModConfigSpec.IntValue spawnRespectedThreshold;
    public final ModConfigSpec.IntValue spawnMafiaAllyThreshold;

    // --- Items de Nen (mena/gema y derivados, Fase 8) ---
    public final ModConfigSpec.IntValue auraCoreCooldownTicks;
    public final ModConfigSpec.DoubleValue essenceAuraBonus;
    public final ModConfigSpec.DoubleValue essenceAuraBonusCap;

    // --- Revelado de la mena de Nen con En/Gyo (a traves de bloques) ---
    public final ModConfigSpec.IntValue oreRevealRadius;

    // --- Casteo cargado de Hatsu (mantener para mas aura/dano) ---
    public final ModConfigSpec.IntValue hatsuChargeMaxTicks;
    public final ModConfigSpec.DoubleValue hatsuChargeCostMult;
    public final ModConfigSpec.DoubleValue hatsuChargeDamageMult;
    public final ModConfigSpec.DoubleValue hatsuChannelCostMult;
    public final ModConfigSpec.DoubleValue customChannelCostMult;
    public final ModConfigSpec.IntValue hatsuChannelMaxTicks;
    public final ModConfigSpec.IntValue hatsuCastTimeTicks;
    public final ModConfigSpec.IntValue customChannelPulse;
    public final ModConfigSpec.DoubleValue customCastTimeDamage;
    public final ModConfigSpec.DoubleValue customChannelDamage;
    public final ModConfigSpec.BooleanValue vow;
    public final ModConfigSpec.DoubleValue vowStrength;

    // --- Talismanes de Nen (bonus por tipo, escalado por afinidad) ---
    public final ModConfigSpec.DoubleValue talHealth;
    public final ModConfigSpec.DoubleValue talDamage;
    public final ModConfigSpec.DoubleValue talSpeed;
    public final ModConfigSpec.DoubleValue talAttackSpeed;
    public final ModConfigSpec.DoubleValue talArmor;
    public final ModConfigSpec.DoubleValue talKnockback;
    public final ModConfigSpec.DoubleValue talToughness;
    public final ModConfigSpec.DoubleValue talLuck;
    public final ModConfigSpec.DoubleValue talReach;
    public final ModConfigSpec.DoubleValue talismanMaxAura;

    private NenConfig(ModConfigSpec.Builder b) {
        b.comment("MyHunterXH - configuracion del sistema de Nen").push("regen");
        regenRefillSeconds = b.comment("Segundos que tarda el aura en llenarse desde cero, en Ten y peleando")
                .defineInRange("refill_seconds", 240, 1, 100000);
        regenOutOfCombat = b.comment("Cuanto mas rapido vuelve el aura fuera de combate (10 s sin dar ni recibir)")
                .defineInRange("out_of_combat", 3.0, 0.0, 100.0);
        regenZetsu = b.comment("Cuanto mas rapido vuelve el aura en Zetsu")
                .defineInRange("zetsu", 2.0, 0.0, 100.0);
        regenAuraOff = b.comment("Parte de la regeneracion que conservas con el aura apagada")
                .defineInRange("aura_off", 0.5, 0.0, 10.0);
        b.pop();

        b.push("ren");
        renBoostMultiplier = b.comment("Multiplicador del pool de aura maximo mientras Ren esta activo")
                .defineInRange("boost_multiplier", 1.5, 1.0, 10.0);
        renDurationTicks = b.comment(
                "Tope de seguridad de sostenimiento del Ren en ticks (normalmente se agota antes el aura)")
                .defineInRange("duration_ticks", 1200, 1, 72000);
        renCooldownTicks = b.comment("Recarga maxima del Ren en ticks tras soltarlo (60s = 1200)")
                .defineInRange("cooldown_ticks", 1200, 0, 72000);
        renCooldownMinTicks = b.comment("Recarga minima del Ren, aunque lo sueltes enseguida (10s = 200)")
                .defineInRange("cooldown_min_ticks", 200, 0, 72000);
        renCooldownPerHeld = b.comment("Recarga por cada tick aguantado, hasta cooldown_ticks")
                .defineInRange("cooldown_per_held", 1.5, 0.0, 100.0);
        renStrikeMultiplier = b.comment("Multiplicador de dano de los golpes en Ren")
                .defineInRange("strike_multiplier", 1.6, 1.0, 10.0);
        renDrainPerSecond = b.comment("Aura drenada por segundo mientras el Ren esta sostenido")
                .defineInRange("drain_per_second", 4.0, 0.0, 1000.0);
        b.pop();

        b.comment("Prueba de Ren: bate tu marca de Ren sostenido para ganar premios por hito superado")
                .push("ren_test");
        renTestMilestoneTicks = b.comment("Ticks de Ren sostenido por hito de la Prueba de Ren (100 = 5s)")
                .defineInRange("milestone_ticks", 100, 20, 72000);
        renTestXpPerMilestone = b.comment("XP de Cazador por cada nuevo hito de Ren superado")
                .defineInRange("xp_per_milestone", 15, 0, 1000000);
        renTestAuraPerMilestone = b.comment(
                "Aura maxima permanente por cada nuevo hito de Ren (comparte tope con las Esencias)")
                .defineInRange("aura_per_milestone", 2.0, 0.0, 100000.0);
        b.pop();

        b.comment("XP de Cazador por combate con Nen y por mantener tecnicas de aura")
                .push("xp_combat");
        xpNenDamagePerPoint = b.comment("XP de Cazador por punto de dano infligido canalizando Nen")
                .defineInRange("nen_damage_per_point", 0.5, 0.0, 100.0);
        xpNenDamageCap = b.comment(
                "Tope del presupuesto de XP por dano de Nen (reserva que se gasta y se rellena)")
                .defineInRange("nen_damage_cap", 40, 0, 100000);
        xpNenDamageRefillPerSecond = b.comment("XP de presupuesto por dano que se rellena cada segundo")
                .defineInRange("nen_damage_refill_per_second", 2, 0, 100000);
        xpSustainPerInterval = b.comment("XP de Cazador por intervalo manteniendo Ren/Ken/En")
                .defineInRange("sustain_per_interval", 1, 0, 100000);
        xpSustainIntervalTicks = b.comment("Intervalo (ticks) entre premios de XP por mantener tecnicas (100 = 5s)")
                .defineInRange("sustain_interval_ticks", 100, 20, 12000);
        b.pop();

        b.comment("Ciencia Quimera: lo que hacen los preparados y las vendas, y las Calamidades despiertas").push("quimera");
        prepSeconds = b.comment("Lo que dura un preparado").defineInRange("prep_seconds", 300, 1, 36000);
        wrapSeconds = b.comment("Lo que dura una venda de ligamento").defineInRange("wrap_seconds", 180, 1, 36000);
        prepTraining = b.comment("Pan de Aura: esfuerzo de mas al entrenar atributos. El tope diario no cambia").defineInRange("bread_training", 0.25, 0.0, 10.0);
        prepEn = b.comment("Lente de plata: lo que llega de mas el En").defineInRange("lens_en", 0.5, 0.0, 10.0);
        prepShu = b.comment("Gominola de Quetelin: usos de Shu que cuenta cada uno").defineInRange("gum_shu", 2, 1, 100);
        prepMeditation = b.comment("Te de jazmin: por cuanto se multiplica lo que da meditar").defineInRange("tea_meditation", 2.0, 1.0, 100.0);
        awakeTime = b.comment("Calamidad despierta: por cuanto se multiplica lo que hay que aguantar").defineInRange("awake_time", 1.4, 1.0, 10.0);
        awakeDamage = b.comment("Calamidad despierta: por cuanto se multiplica lo que quita").defineInRange("awake_damage", 1.35, 1.0, 10.0);
        b.pop();

        b.comment("Meditacion sobre la Piedra de Meditacion (agachado y quieto): regen de aura y XP")
                .push("meditation");
        meditationIntervalTicks = b.comment("Intervalo (ticks) entre tics de meditacion (40 = 2s)")
                .defineInRange("interval_ticks", 40, 20, 12000);
        meditationXpPerInterval = b.comment("XP de Cazador por tic de meditacion")
                .defineInRange("xp_per_interval", 2, 0, 100000);
        meditationAuraPerInterval = b.comment("Aura regenerada por tic de meditacion")
                .defineInRange("aura_per_interval", 6.0, 0.0, 100000.0);
        meditationDailyXpCap = b.comment("Tope de XP de meditacion por dia de juego (anti-AFK)")
                .defineInRange("daily_xp_cap", 300, 0, 1000000);
        b.pop();

        b.push("ko");
        koWindowTicks = b.comment("Ticks que aguanta armado el golpe de Ko antes de deshacerse (200 = 10s)")
                .defineInRange("window_ticks", 200, 1, 72000);
        koRefund = b.comment("Parte del coste que vuelve si el Ko se deshace sin pegar")
                .defineInRange("refund", 0.5, 0.0, 1.0);
        koCostPrincipiante = b.comment("Coste de Ko: fraccion del aura MAXIMA en tier Principiante (0-1)")
                .defineInRange("cost_principiante", 0.40, 0.0, 1.0);
        koCostAvanzado = b.comment("Coste de Ko: fraccion del aura MAXIMA en tier Avanzado (0-1)")
                .defineInRange("cost_avanzado", 0.45, 0.0, 1.0);
        koCostExperto = b.comment("Coste de Ko: fraccion del aura MAXIMA en tier Experto (0-1)")
                .defineInRange("cost_experto", 0.50, 0.0, 1.0);
        koCostElite = b.comment("Coste de Ko: fraccion del aura MAXIMA en tier Elite (0-1)")
                .defineInRange("cost_elite", 0.60, 0.0, 1.0);
        koCooldownTicks = b.comment("Cooldown del Ko en ticks (20s = 400)")
                .defineInRange("cooldown_ticks", 400, 0, 72000);
        koTierPrincipiante = b.comment("Multiplicador Ko tier Principiante (lvl 0-4, ~hierro)")
                .defineInRange("tier_principiante", 6.0, 1.0, 1000.0);
        koTierAvanzado = b.comment("Multiplicador Ko tier Avanzado (lvl 5-14, ~netherita)")
                .defineInRange("tier_avanzado", 12.0, 1.0, 1000.0);
        koTierExperto = b.comment("Multiplicador Ko tier Experto (lvl 15-29, sobrehumano)")
                .defineInRange("tier_experto", 20.0, 1.0, 1000.0);
        koTierElite = b.comment("Multiplicador Ko tier Elite (lvl 30+, nivel Meruem)")
                .defineInRange("tier_elite", 40.0, 1.0, 1000.0);
        b.pop();

        b.push("ken");
        kenCostPerSecond = b.comment("Aura drenada por segundo mientras Ken esta activo")
                .defineInRange("drain_per_second", 1.0, 0.0, 100.0);
        b.pop();

        b.comment("Ryu: redistribucion del aura en tiempo real (entre Ren y Ken)")
                .push("ryu");
        ryuStrikeMultiplier = b.comment("Multiplicador de dano de los golpes en Ryu (entre Ten y Ren)")
                .defineInRange("strike_multiplier", 1.4, 1.0, 10.0);
        ryuDrainPerSecond = b.comment("Aura drenada por segundo mientras Ryu esta activo")
                .defineInRange("drain_per_second", 1.5, 0.0, 1000.0);
        b.pop();

        b.comment("Ten: el aura defensiva tambien refuerza levemente los golpes en aura-vs-aura")
                .push("ten");
        tenOffenseMultiplier = b.comment(
                "Multiplicador de dano de los golpes con Ten activo (menor que Ryu/Ren)")
                .defineInRange("offense_multiplier", 1.2, 1.0, 10.0);
        b.pop();

        b.comment("Banco de Jenny: cajero que convierte el monedero en monedas fisicas y al reves")
                .push("bank");
        bankCoinValue = b.comment("Valor en Jenny de cada moneda fisica (item jenny)")
                .defineInRange("coin_value", 100, 1, 1000000);
        b.pop();

        b.push("en");
        enCostPerSecond = b.comment("Coste de mantener En (aura/segundo, mayor que Ten)")
                .defineInRange("cost_per_second", 0.25, 0.0, 100.0);
        enRadiusBase = b.comment("Radio base de percepcion de En en bloques")
                .defineInRange("radius_base", 16, 1, 256);
        enRadiusMax = b.comment("Radio maximo de En al nivel 100 en bloques")
                .defineInRange("radius_max", 32, 1, 256);
        b.pop();

        b.push("gyo");
        gyoDurationTicks = b.comment("Duracion de Gyo en ticks (8s = 160)")
                .defineInRange("duration_ticks", 160, 1, 72000);
        gyoCooldownTicks = b.comment("Cooldown de Gyo en ticks (10s = 200)")
                .defineInRange("cooldown_ticks", 200, 0, 72000);
        b.pop();

        b.comment("In: esconder el aura, y lo que se nota cuando la esconden otros").push("in");
        inWindowTicks = b.comment("Ticks para lanzar un Hatsu escondido despues de prepararlo").defineInRange("window_ticks", 200, 20, 72000);
        inRestTicks = b.comment("Recarga despues de lanzarlo, en ticks").defineInRange("rest_ticks", 400, 0, 72000);
        inCost = b.comment("Aura de mas que cuesta el Hatsu escondido (0.3 = un 30 % mas)").defineInRange("extra_cost", 0.30, 0.0, 10.0);
        inLostTicks = b.comment("Ticks que un enemigo se queda buscando de donde le ha venido").defineInRange("lost_ticks", 60, 0, 72000);
        inPierceLevels = b.comment("Niveles de ventaja con los que un enemigo con el aura encendida ve lo escondido").defineInRange("pierce_levels", 10, 1, 1000);
        inPrickTicks = b.comment("Ticks desde la punzada hasta el golpe escondido de un enemigo").defineInRange("prick_ticks", 40, 10, 200);
        inPrickEarly = b.comment("Ticks de mas para reaccionar con la Percepcion al maximo").defineInRange("prick_perception", 10, 0, 200);
        inTimelyTicks = b.comment("Ticks desde la punzada en los que encender el Gyo deja abierto a quien engana").defineInRange("timely_ticks", 20, 0, 200);
        inOpenTicks = b.comment("Ticks que se queda abierto").defineInRange("open_ticks", 30, 0, 200);
        inFoeChance = b.comment("Probabilidad de que los enemigos que saben esconder su aura lo hagan, en cada tecnica").defineInRange("foe_chance", 0.34, 0.0, 1.0);
        inFoeHit = b.comment("Dano de su golpe escondido, en partes de su ataque").defineInRange("foe_hit", 1.0, 0.0, 10.0);
        inDoubleHealth = b.comment("Vida del doble que dejan Manipulador y Especialista al lanzar escondido").defineInRange("double_health", 20.0, 1.0, 100000.0);
        inDoubleTicks = b.comment("Ticks que dura el doble").defineInRange("double_ticks", 80, 1, 72000);
        b.pop();

        b.comment("Grupo: jugar con amigos, y el duelo entre dos personas").push("party");
        partySize = b.comment("Personas en un grupo, como mucho").defineInRange("size", 4, 2, 16);
        partyInviteSeconds = b.comment("Segundos que dura una invitacion a un grupo o a un duelo").defineInRange("invite_seconds", 120, 5, 3600);
        partyReach = b.comment("Bloques hasta los que se reparten la experiencia y los encargos").defineInRange("reach", 48.0, 0.0, 1000.0);
        partyXpShare = b.comment("Parte de la experiencia de quien vence que les toca a los demas que esten cerca (0 = nada)").defineInRange("xp_share", 0.35, 0.0, 1.0);
        partyJobMore = b.comment("Al compartir un encargo, lo que pide de mas por cada persona que lo recibe").defineInRange("job_more", 0.5, 0.0, 10.0);
        partyStoryReach = b.comment("Bloques a los que hay que estar para entrar en el combate de historia de alguien del grupo").defineInRange("story_reach", 32.0, 0.0, 200.0);
        partyStoryTough = b.comment("Lo que aguantan de mas los enemigos de la historia por cada persona que acompana").defineInRange("story_toughness", 0.6, 0.0, 10.0);
        duelRadius = b.comment("Radio del circulo de un duelo, en bloques").defineInRange("duel_radius", 24.0, 4.0, 200.0);
        duelMaxSeconds = b.comment("Segundos que dura un duelo antes de quedar en tablas").defineInRange("duel_max_seconds", 300, 10, 3600);
        b.pop();

        b.comment("Campamentos: grupos de enemigos acampados por el mundo, y el aura de un grupo que se ve con el Gyo").push("squads");
        squadOn = b.comment("Si hay campamentos. Apagado, todavia se pueden poner con /hxh escuadron").define("enabled", true);
        squadCell = b.comment("El mundo va en cuadros de estos bloques: en cada uno puede haber un campamento").defineInRange("cell_blocks", 320, 128, 4096);
        squadChance = b.comment("De cuantos cuadros hay uno (0.55 = algo mas de la mitad)").defineInRange("chance", 0.55, 0.0, 1.0);
        squadDays = b.comment("Dias de Minecraft que tardan en moverse a otro sitio").defineInRange("move_days", 3, 1, 1000);
        squadSee = b.comment("Bloques a los que hay que acercarse para que se monte").defineInRange("appear_blocks", 96, 32, 192);
        squadSlope = b.comment("Desnivel que aguanta el sitio, en bloques").defineInRange("slope", 3, 0, 16);
        squadSight = b.comment("Bloques a los que te ven si te tienen delante. Con la alarma dada, el doble").defineInRange("sight", 20, 1, 64);
        squadSightZetsu = b.comment("Lo mismo si vas en Zetsu").defineInRange("sight_zetsu", 6, 0, 64);
        squadLeash = b.comment("Bloques a los que dejan de perseguirte, contando desde su hoguera").defineInRange("leash", 56, 8, 128);
        squadShout = b.comment("Ticks que tarda en avisar a los demas quien te ve").defineInRange("shout_ticks", 40, 0, 1200);
        squadClose = b.comment("Cuantos te atacan de cerca a la vez. Los demas rodean y esperan").defineInRange("close_at_once", 3, 1, 32);
        squadRanged = b.comment("Cuantos te atacan de lejos a la vez").defineInRange("ranged_at_once", 2, 0, 32);
        squadChiefHealth = b.comment("Quien manda una compania: vida, en veces la de uno corriente").defineInRange("chief_health", 2.0, 0.01, 100.0);
        squadChiefDamage = b.comment("Quien manda: golpe, en veces el de uno corriente").defineInRange("chief_damage", 1.2, 0.0, 100.0);
        squadLedDamage = b.comment("Lo que pegan los suyos mientras siga en pie").defineInRange("led_damage", 1.15, 0.0, 100.0);
        squadYield = b.comment("Sin quien los mande, se rinde quien tenga menos vida que esto (0.5 = la mitad)").defineInRange("yield_below", 0.5, 0.0, 1.0);
        squadStay = b.comment("Segundos que se queda el campamento despues de ganarlo").defineInRange("stay_seconds", 600, 10, 7200);
        squadWorthLow = b.comment("Botin si el grupo era Pan comido, en veces el de uno Renido").defineInRange("spoils_easy", 0.4, 0.0, 100.0);
        squadWorthHigh = b.comment("Botin si era Huye").defineInRange("spoils_deadly", 1.6, 0.0, 100.0);
        squadStolen = b.comment("Parte del botin si vacias el cofre sin haberlos vencido").defineInRange("spoils_stolen", 0.5, 0.0, 1.0);
        auraGroupSee = b.comment("Gyo: bloques a los que se ve el aura de un grupo").defineInRange("group_aura_blocks", 96, 0, 192);
        auraGroupLeast = b.comment("Gyo: cuantos tienen que estar juntos para que cuenten como un grupo").defineInRange("group_aura_least", 3, 2, 64);
        b.pop();

        b.comment("Sitios grandes: el puente, la fortaleza, el cuartel y el bosque de bestias. Cada cuanto cambian de manos lo dice squads.move_days").push("grounds");
        groundOn = b.comment("Si hay alguien dentro. Apagado, los edificios salen vacios").define("enabled", true);
        groundSee = b.comment("Bloques, desde su borde, a los que hay que acercarse para que esten").defineInRange("appear_blocks", 56, 16, 128);
        groundLeash = b.comment("Bloques, desde su borde, a los que dejan de perseguirte").defineInRange("leash", 40, 0, 128);
        groundFriend = b.comment("Reputacion con la que eres de los suyos").defineInRange("friend_reputation", 50, -1000, 1000);
        groundFoe = b.comment("Reputacion con la que van a por ti nada mas verte").defineInRange("foe_reputation", -20, -1000, 1000);
        groundToll = b.comment("Lo que piden por pasar, en partes de lo que paga un encargo de caza").defineInRange("toll", 0.3, 0.0, 100.0);
        groundGrace = b.comment("Segundos que te dan para salir si te ven dentro sin haber pagado").defineInRange("grace_seconds", 6, 1, 600);
        groundAnger = b.comment("Reputacion que pierdes con ellos al ponerte en su contra").defineInRange("betray_reputation", 10, 0, 1000);
        groundFame = b.comment("Reputacion que ganas con los de enfrente al echarlos").defineInRange("win_reputation", 10, 0, 1000);
        groundGift = b.comment("Lo que te dan si eres de los suyos, en partes del botin de un destacamento").defineInRange("gift", 0.5, 0.0, 100.0);
        groundBeastLevel = b.comment("Bosque de bestias: nivel de las corrientes, en partes del tuyo").defineInRange("beast_level", 0.6, 0.0, 10.0);
        groundBeastPart = b.comment("Bosque de bestias: vida y golpe de las corrientes, en partes de los de una presa enorme").defineInRange("beast_part", 0.35, 0.01, 10.0);
        b.pop();

        b.comment("Un mundo que se mueve: sucesos cerca de ti, lo que se dice de ti y la gente que huye de las peleas").push("happenings");
        happenOn = b.comment("Si pasa algo de vez en cuando. Apagado, todavia se puede con /hxh suceso").define("enabled", true);
        happenEvery = b.comment("Minutos en la superficie entre dos sucesos").defineInRange("every_minutes", 40, 1, 10000);
        happenLast = b.comment("Minutos que dura cada uno").defineInRange("last_minutes", 15, 1, 1000);
        happenFrom = b.comment("Bloques a los que sale, como poco").defineInRange("from_blocks", 120, 16, 2000);
        happenTo = b.comment("Bloques a los que sale, como mucho").defineInRange("to_blocks", 240, 16, 4000);
        happenSee = b.comment("Bloques a los que hay que acercarse para que aparezca lo que haya").defineInRange("appear_blocks", 48, 8, 128);
        happenPreyHealth = b.comment("Presa enorme: vida, en partes de la de una alfa de tu nivel").defineInRange("prey_health", 0.7, 0.01, 100.0);
        happenPreyDamage = b.comment("Presa enorme: golpe, en partes del de una alfa de tu nivel").defineInRange("prey_damage", 0.6, 0.0, 100.0);
        happenWantedHealth = b.comment("Se busca: vida, en veces la de uno corriente").defineInRange("wanted_health", 2.0, 0.01, 100.0);
        happenWantedDamage = b.comment("Se busca: golpe, en veces el de uno corriente").defineInRange("wanted_damage", 1.15, 0.0, 100.0);
        happenWantedPay = b.comment("Se busca: lo que paga, en encargos de caza").defineInRange("wanted_pay", 1.5, 0.0, 100.0);
        happenCaravanFoes = b.comment("Caravana: cuantos la asaltan").defineInRange("caravan_foes", 3, 1, 16);
        happenCaravanBlows = b.comment("Caravana: golpes que aguanta quien la lleva").defineInRange("caravan_blows", 40, 1, 10000);
        happenCaravanStay = b.comment("Caravana: segundos que se queda despues de salvarla").defineInRange("caravan_stay_seconds", 180, 1, 7200);
        happenCaravanPrice = b.comment("Caravana: a cuanto te vende si la salvas (0.5 = a mitad de precio)").defineInRange("caravan_price", 0.5, 0.0, 1.0);
        happenRockOre = b.comment("Roca del cielo: bloques de mena").defineInRange("rock_ore", 10, 1, 60);
        talkDays = b.comment("Dias de Minecraft que se habla de lo que has hecho").defineInRange("talk_days", 3.0, 0.0, 1000.0);
        talkGood = b.comment("Rebaja en las tiendas si se habla bien de ti (0.1 = 10%)").defineInRange("good_discount", 0.10, 0.0, 1.0);
        talkBad = b.comment("Lo que suben los precios si se habla mal").defineInRange("bad_surcharge", 0.25, 0.0, 10.0);
        fleeRadius = b.comment("Bloques a los que la gente que no pelea huye de los golpes (0 = nunca)").defineInRange("flee_radius", 12.0, 0.0, 64.0);
        b.pop();

        b.comment("Choque: dos Hatsus cargados que se cruzan se traban y se decide a ritmo").push("clash");
        clashCharge = b.comment("Carga minima para chocar (0.5 = la mitad)").defineInRange("charge", 0.5, 0.0, 1.0);
        clashWindow = b.comment("Ticks antes de que caiga un ataque de jefe en los que se le puede chocar").defineInRange("window_ticks", 16, 1, 200);
        clashBeats = b.comment("Compases de un choque").defineInRange("beats", 5, 1, 12);
        clashEvery = b.comment("Ticks entre dos compases").defineInRange("beat_ticks", 12, 7, 60);
        clashFast = b.comment("Ticks entre dos compases contra quien va deprisa: un jefe herido o a maximo poder, o un maestro").defineInRange("fast_beat_ticks", 10, 7, 60);
        clashBoss = b.comment("Compases que acierta un jefe. En su ultima fase o a maximo poder, uno mas").defineInRange("boss_beats", 3, 0, 12);
        clashStagger = b.comment("Ticks que se queda abierto quien pierde contra un jugador").defineInRange("stagger_ticks", 45, 0, 1200);
        clashLoss = b.comment("Parte del dano del ataque que se lleva el jugador si pierde").defineInRange("loss", 0.5, 0.0, 10.0);
        clashRest = b.comment("Segundos entre dos choques del mismo jugador").defineInRange("rest_seconds", 20.0, 0.0, 3600.0);
        clashRivalEvery = b.comment("Uno de cada cuantos Hatsus lo carga un instructor enfadado o un rival del Coliseo").defineInRange("rival_every", 3, 1, 1000);
        clashRivalWindup = b.comment("Ticks que lo carga").defineInRange("rival_windup_ticks", 36, 7, 1200);
        clashRivalMult = b.comment("Lo que pega el que carga, en partes del normal").defineInRange("rival_mult", 1.5, 0.0, 100.0);
        clashPlayers = b.comment("Si dos jugadores que se miran pueden chocar, donde se pueda pelear entre jugadores").define("players", true);
        b.pop();

        b.comment("Elementos: dos que casan sobre el mismo enemigo saltan juntos. Los danos son como el dano base de un Hatsu").push("elements");
        reactTicks = b.comment("Ticks que alguien se queda mojado, ardiendo, helado o envenenado").defineInRange("state_ticks", 120, 1, 72000);
        reactRest = b.comment("Ticks entre dos combinaciones sobre el mismo enemigo").defineInRange("rest_ticks", 80, 0, 72000);
        reactRadius = b.comment("Hasta donde llegan las que alcanzan a los de alrededor").defineInRange("radius", 5.0, 0.0, 32.0);
        reactBottle = b.comment("Hasta donde moja una botella de agua arrojadiza").defineInRange("bottle_radius", 3.0, 0.0, 16.0);
        reactShock = b.comment("Descarga: dano a los de alrededor").defineInRange("shock", 5.0, 0.0, 1000.0);
        reactShockSelf = b.comment("Descarga: parte que se lleva quien estaba mojado").defineInRange("shock_self", 0.5, 0.0, 10.0);
        reactShockTicks = b.comment("Descarga: ticks clavado").defineInRange("shock_ticks", 20, 0, 1200);
        reactFreeze = b.comment("Tempano: dano").defineInRange("freeze", 2.0, 0.0, 1000.0);
        reactFreezeTicks = b.comment("Tempano: ticks clavado").defineInRange("freeze_ticks", 50, 0, 1200);
        reactSteam = b.comment("Vapor: dano").defineInRange("steam", 2.0, 0.0, 1000.0);
        reactSteamTicks = b.comment("Vapor: ticks ciegos").defineInRange("steam_ticks", 60, 0, 1200);
        reactFlare = b.comment("Llamarada: dano a cada uno").defineInRange("flare", 3.0, 0.0, 1000.0);
        reactShatter = b.comment("Quiebra: dano").defineInRange("shatter", 7.0, 0.0, 1000.0);
        reactBlast = b.comment("Estallido: dano a cada uno").defineInRange("blast", 5.0, 0.0, 1000.0);
        reactPlagueTicks = b.comment("Contagio: ticks de veneno II").defineInRange("plague_ticks", 100, 0, 72000);
        b.pop();

        b.push("mau");
        mauAuraCost = b.comment("Coste de aura base (común) de una Mau (debe ser menor que cualquier Hatsu)")
                .defineInRange("aura_cost", 4.0, 0.0, 1000.0);
        mauCooldownTicks = b.comment("Cooldown base (común) de Mau en ticks (6s = 120)")
                .defineInRange("cooldown_ticks", 120, 0, 72000);
        mauCooldownRareMult = b.comment("Multiplicador de cooldown para Maus RARAS (más cheto -> más cooldown)")
                .defineInRange("cooldown_rare_mult", 1.6, 1.0, 20.0);
        mauCooldownEpicMult = b.comment("Multiplicador de cooldown para Maus ÉPICAS")
                .defineInRange("cooldown_epic_mult", 2.6, 1.0, 40.0);
        mauAuraCostRareMult = b.comment("Multiplicador de coste de aura para Maus RARAS")
                .defineInRange("aura_cost_rare_mult", 1.4, 1.0, 10.0);
        mauAuraCostEpicMult = b.comment("Multiplicador de coste de aura para Maus ÉPICAS")
                .defineInRange("aura_cost_epic_mult", 2.0, 1.0, 10.0);
        mauPunoCritMult = b.comment("Puño certero: multiplicador de daño de tus golpes a puño durante la ventana")
                .defineInRange("puno_crit_mult", 1.5, 1.0, 5.0);
        mauPunoKnockback = b.comment("Puño certero: empuje horizontal extra de tus golpes")
                .defineInRange("puno_knockback", 0.6, 0.0, 5.0);
        mauMantoDamage = b.comment("Manto elemental: daño de represalia al atacante al ser golpeado")
                .defineInRange("manto_damage", 3.0, 0.0, 100.0);
        b.pop();

        b.push("impact");
        impactBlockDamage = b.comment("Permite que los Hatsus de impacto rompan/alteren bloques (anti-griefing si false)")
                .define("block_damage", true);
        impactMaxBlockHardness = b.comment("Dureza maxima de bloque destruible por impacto (respeta obsidiana/bedrock)")
                .defineInRange("max_block_hardness", 5.0, 0.0, 1000.0);
        impactCraterRadius = b.comment("Radio (bloques) de los crateres pequenos de impacto fisico")
                .defineInRange("crater_radius", 2, 0, 16);
        impactExplosionRadius = b.comment("Radio (bloques) de los crateres de las grandes explosiones")
                .defineInRange("explosion_radius", 3, 0, 32);
        impactElementalTerrain = b.comment("Permite efectos elementales en el terreno de los Hatsus del Transmutador")
                .define("elemental_terrain", true);
        b.pop();

        b.push("hatsu");
        hatsuDamageMultiplier = b.comment("Multiplicador global del dano de TODAS las tecnicas Hatsu (mas destructivas)")
                .defineInRange("damage_multiplier", 1.75, 0.1, 100.0);
        hatsuTwoStepWindowTicks = b.comment("Tecnicas de dos toques: ticks para dar el segundo toque (200 = 10s)")
                .defineInRange("two_step_window_ticks", 200, 20, 1200);
        hatsuTwoStepLeash = b.comment("Tecnicas de dos toques: distancia en bloques a la que se suelta el objetivo")
                .defineInRange("two_step_leash", 40.0, 4.0, 128.0);
        hatsuBossControl = b.comment("Parte de lo que dura contra un jefe un Hatsu que lo deja clavado (0 = nada)")
                .defineInRange("boss_control", 0.33, 0.0, 1.0);
        hatsuSilencedGuard = b.comment("Parte de su defensa de aura que conserva quien tiene el Nen cortado por un Hatsu")
                .defineInRange("silenced_guard", 0.5, 0.0, 1.0);
        hatsuAnalyzedBonus = b.comment("Dano extra de los jugadores a quien han leido con Lectura de Aura (0.25 = 25%)")
                .defineInRange("analyzed_bonus", 0.25, 0.0, 10.0);
        b.pop();

        b.push("mentor");
        mentorBaseMaxHealth = b.comment("Vida base de un mentor (antes de sumar por rango)")
                .defineInRange("base_max_health", 100.0, 1.0, 10000.0);
        mentorMaxHealthPerRank = b.comment("Vida extra por rango del mentor (PRINCIPIANTE 0, AVANZADO 1, MAESTRO 2)")
                .defineInRange("max_health_per_rank", 80.0, 0.0, 10000.0);
        mentorBaseAttackDamage = b.comment("Dano de ataque base de un mentor (antes de sumar por rango)")
                .defineInRange("base_attack_damage", 12.0, 0.0, 10000.0);
        mentorAttackPerRank = b.comment("Dano de ataque extra por rango del mentor")
                .defineInRange("attack_per_rank", 6.0, 0.0, 10000.0);
        mentorBaseMovementSpeed = b.comment("Velocidad de movimiento base de un mentor (vanilla ~0.25)")
                .defineInRange("base_movement_speed", 0.3, 0.0, 2.0);
        mentorSpeedPerRank = b.comment("Velocidad de movimiento extra por rango del mentor")
                .defineInRange("speed_per_rank", 0.02, 0.0, 1.0);
        mentorHealthPerPlayerLevel = b.comment("Vida extra del mentor por nivel de Cazador del jugador que lo enfrenta")
                .defineInRange("health_per_player_level", 5.0, 0.0, 1000.0);
        mentorAttackPerPlayerLevel = b.comment("Dano extra del mentor por nivel de Cazador del jugador")
                .defineInRange("attack_per_player_level", 0.5, 0.0, 1000.0);
        mentorSpeedPerPlayerLevel = b.comment("Velocidad extra del mentor por nivel de Cazador del jugador")
                .defineInRange("speed_per_player_level", 0.001, 0.0, 1.0);
        mentorHatsuIntervalTicks = b.comment("Cada cuantos ticks un mentor en combate desata una Hatsu (60 = 3s)")
                .defineInRange("hatsu_interval_ticks", 60, 10, 72000);
        mentorHatsuDamageFactor = b.comment("Dano de la Hatsu del mentor como factor de su dano de ataque")
                .defineInRange("hatsu_damage_factor", 1.5, 0.0, 100.0);
        mentorHatsuRadius = b.comment("Radio (bloques) del area afectada por la Hatsu del mentor")
                .defineInRange("hatsu_radius", 6, 1, 64);
        xpMentorMultiplier = b.comment("Multiplicador de XP de cazador al vencer a un jefe (escala ademas con su rango)")
                .defineInRange("xp_multiplier", 40.0, 1.0, 100000.0);
        b.pop();

        b.comment("Sparring: duelo no letal con un mentor (se pide al hablar con el). Nadie muere; gana quien deje KO al otro")
                .push("spar");
        sparKoHealthFraction = b.comment("Fraccion de vida maxima a la que un combatiente queda KO (0-1)")
                .defineInRange("ko_health_fraction", 0.15, 0.01, 0.9);
        sparWinXp = b.comment("XP de Cazador base por ganar el sparring (escala con el rango del mentor)")
                .defineInRange("win_xp", 40, 0, 1000000);
        sparXpPerSecond = b.comment("XP de Cazador por segundo aguantado en el sparring (resistencia)")
                .defineInRange("xp_per_second", 1, 0, 100000);
        sparMaxEnduranceXp = b.comment("Tope de XP de resistencia por sparring")
                .defineInRange("max_endurance_xp", 60, 0, 1000000);
        sparMaxRangeBlocks = b.comment("Distancia (bloques) a la que el sparring se cancela si te alejas")
                .defineInRange("max_range_blocks", 24.0, 4.0, 256.0);
        sparMaxDurationTicks = b.comment("Duracion maxima del sparring en ticks antes de terminar por tiempo (6000 = 5min)")
                .defineInRange("max_duration_ticks", 6000, 100, 72000);
        sparCooldownTicks = b.comment("Cooldown entre sparrings en ticks tras terminar uno (1200 = 1 min)")
                .defineInRange("cooldown_ticks", 1200, 0, 72000);
        b.pop();

        b.comment("La maestria de cada Hatsu, de 0 a 5 segun las veces que se usa").push("hatsu_mastery");
        masteryUses = ints(b, "uses", "Usos para llegar a cada nivel", 1, 1000000, 40, 120, 300, 700, 1500);
        masteryDamage = b.comment("Dano de mas por cada nivel").defineInRange("damage_per_level", 0.03, 0.0, 1.0);
        masteryCost = b.comment("Aura de menos por cada nivel").defineInRange("cost_per_level", 0.04, 0.0, 0.2);
        masteryCooldown = b.comment("Recarga de menos por cada nivel").defineInRange("cooldown_per_level", 0.06, 0.0, 0.2);
        masteryReach = b.comment("A nivel 3: cuanto mas lejos llega y cuanto mas duran las mejoras que te pone").defineInRange("reach", 0.25, 0.0, 2.0);
        masteryFree = b.comment("A nivel 5: segundos entre una vez que sale sin gastar aura y la siguiente. 0 = nunca").defineInRange("free_seconds", 60, 0, 3600);
        b.pop();

        b.comment("Coliseo del Cielo: combates por pisos contra retadores. Ganar sube de piso y paga Jenny")
                .push("arena");
        arenaMaxFloor = b.comment("Piso maximo del Coliseo (canon: 251)")
                .defineInRange("max_floor", 251, 1, 1000);
        arenaTier2Floor = b.comment("Piso a partir del cual aparecen retadores de rango Avanzado")
                .defineInRange("tier2_floor", 10, 1, 1000);
        arenaNenFloor = b.comment("Piso de Nen: a partir de aqui los retadores son Maestros que usan "
                + "Hatsu y se exige ser Cazador para competir (canon: 200)")
                .defineInRange("nen_floor", 200, 1, 1000);
        arenaHpBase = b.comment("Vida de un rival del Coliseo respecto a la de un duelo de entrenamiento")
                .defineInRange("hp_base", 2.0, 0.1, 100.0);
        arenaDmgBase = b.comment("Golpe de un rival del Coliseo respecto al de un duelo de entrenamiento")
                .defineInRange("dmg_base", 0.3, 0.0, 100.0);
        arenaKnockback = b.comment("Cuanto aguanta los empujones un rival del Coliseo (0-1). Sin esto, con la espada no llega ni a acercarse")
                .defineInRange("knockback_resist", 0.7, 0.0, 1.0);
        arenaPatience = b.comment("Ticks sin acertar un golpe tras los que un rival del Coliseo aguanta los empujones y entra").defineInRange("patience_ticks", 50, 1, 72000);
        arenaHpPerFloor = b.comment("Multiplicador extra de vida del retador por piso (0.04 = +4%/piso)")
                .defineInRange("hp_per_floor", 0.04, 0.0, 1.0);
        arenaDmgPerFloor = b.comment("Multiplicador extra de dano del retador por piso (0.03 = +3%/piso)")
                .defineInRange("dmg_per_floor", 0.03, 0.0, 1.0);
        arenaJennyBase = b.comment("Jenny base por ganar un combate de arena")
                .defineInRange("jenny_base", 50, 0, 1000000);
        arenaJennyPerFloor = b.comment("Jenny adicional por piso alcanzado")
                .defineInRange("jenny_per_floor", 25, 0, 1000000);
        arenaXpBase = b.comment("XP de Cazador base por ganar un combate de arena")
                .defineInRange("xp_base", 20, 0, 1000000);
        arenaXpPerFloor = b.comment("XP de Cazador adicional por piso alcanzado")
                .defineInRange("xp_per_floor", 1, 0, 1000000);
        arenaCooldownTicks = b.comment("Cooldown entre combates de arena en ticks (200 = 10s)")
                .defineInRange("cooldown_ticks", 200, 0, 72000);
        arenaDistance = b.comment("A cuantos bloques del punto de aparicion se levanta el Coliseo. Solo cuenta antes de que exista")
                .defineInRange("distance", 1200, 200, 20000);
        arenaTripSeconds = b.comment("Segundos entre un viaje rapido al Coliseo y otro")
                .defineInRange("trip_seconds", 1200, 0, 86400);
        arenaTripPerWin = b.comment("Segundos de esa espera que quita cada victoria seguida")
                .defineInRange("trip_seconds_per_win", 300, 0, 86400);
        arenaLoserHealth = b.comment("Parte de la vida con la que se sale tras perder un combate")
                .defineInRange("loser_health", 0.5, 0.0, 1.0);
        b.pop();

        b.comment("A que ritmo se juega (tambien: Mods > MyHunterXH > Configuracion, o /hxh ritmo)").push("pace");
        pace = b.comment("LENTO: 0,7 de experiencia y pruebas mas largas. NORMAL. RAPIDO: 1,6 de experiencia y pruebas a la mitad")
                .defineEnum("speed", Pace.NORMAL);
        b.pop();

        b.comment("Las pruebas de estrella: lo que piden la segunda y la tercera ademas de experiencia").push("star_trials");
        starTrials = b.comment("Con false, las estrellas solo piden experiencia").define("enabled", true);
        trialYield = b.comment("Por cada esta parte de experiencia que sobre, se perdona una de las cosas que falten (el clan, nunca). 0 = no se perdona nada")
                .defineInRange("yield", 0.25, 0.0, 100.0);
        trialSpecies2 = b.comment("Segunda estrella: especies distintas que hay que cazar").defineInRange("species_two", 5, 1, 1000);
        trialUses2 = b.comment("Segunda estrella: usos en combate de cada tecnica del instructor").defineInRange("uses_two", 40, 1, 100000);
        trialFloor2 = b.comment("Segunda estrella: piso del Coliseo").defineInRange("floor_two", 5, 1, 1000);
        trialTricks = b.comment("Tercera estrella: trucos que hay que aprender de Mauro").defineInRange("tricks_three", 4, 1, 8);
        trialSpecies3 = b.comment("Tercera estrella: especies distintas que hay que cazar").defineInRange("species_three", 10, 1, 1000);
        trialUses3 = b.comment("Tercera estrella: usos en combate de cada tecnica del instructor").defineInRange("uses_three", 80, 1, 100000);
        trialFloor3 = b.comment("Tercera estrella: piso del Coliseo").defineInRange("floor_three", 15, 1, 1000);
        trialHardLevel = b.comment("Segunda vida: nivel minimo de la presa que hay que cazar").defineInRange("again_prey_level", 25, 1, 1000);
        trialFloorAgain = b.comment("Segunda vida: piso del Coliseo").defineInRange("again_floor", 20, 1, 1000);
        b.pop();

        b.push("combat");
        npcNenPowerMax = b.comment("Potencia maxima de las tecnicas de los NPC con Nen: cuanto duran y cuanto frenan o protegen")
                .defineInRange("npc_nen_power_max", 1, 0, 4);
        combatDamageNoNen = b.comment("Multiplicador de dano a objetivo sin Nen")
                .defineInRange("damage_no_nen", 2.5, 0.0, 100.0);
        combatDamageTen = b.comment("Multiplicador de dano a objetivo con Ten o Ren activo")
                .defineInRange("damage_ten", 1.5, 0.0, 100.0);
        combatDamageKen = b.comment("Multiplicador de dano a objetivo con Ken activo (Ryu queda entre este y el de Ten)")
                .defineInRange("damage_ken", 1.0, 0.0, 100.0);
        combatDamageAuraOnly = b.comment("Multiplicador de dano a objetivo con aura activa sin tecnica")
                .defineInRange("damage_aura_only", 1.8, 0.0, 100.0);
        tenResistPrincipiante = b.comment("Resistencia TEN tier Principiante (0-1)")
                .defineInRange("ten_resist_principiante", 0.30, 0.0, 1.0);
        tenResistAvanzado = b.comment("Resistencia TEN tier Avanzado (0-1)")
                .defineInRange("ten_resist_avanzado", 0.55, 0.0, 1.0);
        tenResistExperto = b.comment("Resistencia TEN tier Experto (0-1)")
                .defineInRange("ten_resist_experto", 0.75, 0.0, 1.0);
        tenResistElite = b.comment("Resistencia TEN tier Elite (0-1)")
                .defineInRange("ten_resist_elite", 0.90, 0.0, 1.0);
        kenResistPrincipiante = b.comment("Resistencia KEN tier Principiante (0-1)")
                .defineInRange("ken_resist_principiante", 0.50, 0.0, 1.0);
        kenResistAvanzado = b.comment("Resistencia KEN tier Avanzado (0-1)")
                .defineInRange("ken_resist_avanzado", 0.75, 0.0, 1.0);
        kenResistExperto = b.comment("Resistencia KEN tier Experto (0-1)")
                .defineInRange("ken_resist_experto", 0.90, 0.0, 1.0);
        kenResistElite = b.comment("Resistencia KEN tier Elite (0-1)")
                .defineInRange("ken_resist_elite", 0.97, 0.0, 1.0);
        b.pop();

        b.push("collapse");
        collapseWeaknessDuration = b.comment("Duracion de Weakness III en ticks (30s = 600)")
                .defineInRange("weakness_duration", 600, 0, 72000);
        collapseSlownessDuration = b.comment("Duracion de Slowness II en ticks")
                .defineInRange("slowness_duration", 600, 0, 72000);
        collapseLockoutDuration = b.comment("Bloqueo de activacion de Nen en ticks (45s = 900)")
                .defineInRange("lockout_duration", 900, 0, 72000);
        b.pop();

        b.push("imbue");
        imbueAuraCost = b.comment("Coste de aura al impregnar un item")
                .defineInRange("aura_cost", 15.0, 0.0, 1000.0);
        imbueDurationTicks = b.comment("Duracion del aura en el item en ticks (10s = 200)")
                .defineInRange("duration_ticks", 200, 0, 72000);
        imbueRenewTicks = b.comment("Ticks que tienen que quedarle como mucho para poder renovarla: con mas, el clic hace lo de siempre")
                .defineInRange("renew_ticks", 60, 0, 72000);
        imbuePosthumousMinutes = b.comment("Minutos reales que el item mantiene el aura tras la muerte")
                .defineInRange("posthumous_minutes", 10, 0, 1440);
        channelingFactorImbued = b.comment("Factor de canalización Ko con arma vanilla imbuida (mano vacía = 1.0)")
                .defineInRange("channeling_factor_imbued", 0.7, 0.0, 1.0);
        channelingFactorVanilla = b.comment("Factor de canalización Ko con arma vanilla sin imbue (casi nulo)")
                .defineInRange("channeling_factor_vanilla", 0.25, 0.0, 1.0);
        b.pop();

        b.push("presence");
        presenceRangeBlocks = b.comment("Radio (bloques) de la presencia abrumadora del Ren")
                .defineInRange("range_blocks", 20, 0, 256);
        presenceLevelDifferenceThreshold = b.comment("Diferencia de nivel para sentir la presencia")
                .defineInRange("level_difference_threshold", 30, 0, 1000);
        b.pop();

        b.push("transfer");
        auraTransferPerSecond = b.comment("Aura transferida por segundo entre jugadores")
                .defineInRange("per_second", 10.0, 0.0, 1000.0);
        auraTransferFloor = b.comment("El emisor no puede bajar de este valor al transferir")
                .defineInRange("floor", 20.0, 0.0, 1000.0);
        b.pop();

        b.push("exam");
        examQuizQuestions = b.defineInRange("quiz_questions", 10, 1, 50);
        examQuizMinCorrect = b.defineInRange("quiz_min_correct", 7, 1, 50);
        examQuizSecondsPerQuestion = b.defineInRange("quiz_seconds_per_question", 60, 5, 600);
        examRetryMinutes = b.defineInRange("retry_minutes", 10, 0, 1440);
        examArenaSurviveSeconds = b.defineInRange("arena_survive_seconds", 180, 10, 3600);
        examCraftingSeconds = b.defineInRange("crafting_seconds", 300, 10, 3600);
        examFinalDuelSeconds = b.comment("Duracion maxima del duelo final contra Netero (resistir = aprobar)")
                .defineInRange("final_duel_seconds", 90, 10, 3600);
        b.comment("Arena de Resistencia: nº de oleadas y stats de los aspirantes (escala por oleada).",
                        "Dificultad media: superable con equipo hierro/diamante y esfuerzo, no imposible.")
                .push("arena");
        examArenaWaves = b.defineInRange("waves", 4, 1, 10);
        examArenaBaseMobsPerWave = b.comment("Enemigos por oleada = base + nº de oleada (oleada 1 = base+1).")
                .defineInRange("base_mobs_per_wave", 2, 0, 20);
        examMobBaseHealth = b.defineInRange("mob_base_health", 14.0, 1.0, 200.0);
        examMobHealthPerWave = b.defineInRange("mob_health_per_wave", 4.0, 0.0, 100.0);
        examMobBaseAttack = b.defineInRange("mob_base_attack", 2.5, 0.0, 100.0);
        examMobAttackPerWave = b.defineInRange("mob_attack_per_wave", 1.0, 0.0, 50.0);
        b.pop();
        b.pop();

        b.push("xp");
        xpKillNoNen = b.defineInRange("kill_no_nen", 1, 0, 100000);
        xpKillNen = b.defineInRange("kill_nen", 3, 0, 100000);
        xpKillRen = b.defineInRange("kill_ren", 5, 0, 100000);
        xpDungeon = b.defineInRange("dungeon", 50, 0, 100000);
        xpPvpWin = b.defineInRange("pvp_win", 20, 0, 100000);
        xpAbsorbOrb = b.defineInRange("absorb_orb", 8, 0, 100000);
        xpHatsuUse = b.defineInRange("hatsu_use", 2, 0, 100000);
        b.pop();

        b.comment("Recompensas y umbrales del sistema de misiones (t = tier de rango sobre Cazador)")
                .push("missions");
        missionXpBase = b.comment("XP de cazador base por mision normal completada").defineInRange("xp_base", 50, 0, 100000);
        missionXpPerTier = b.comment("XP extra por tier de rango").defineInRange("xp_per_tier", 75, 0, 100000);
        missionRepBase = b.comment("Reputacion Asociacion base por mision normal").defineInRange("rep_base", 10, 0, 100000);
        missionRepPerTier = b.defineInRange("rep_per_tier", 5, 0, 100000);
        missionJennyBase = b.comment("Jenny base por mision normal").defineInRange("jenny_base", 500, 0, 1000000);
        missionJennyPerTier = b.defineInRange("jenny_per_tier", 750, 0, 1000000);
        missionGoldBase = b.comment("Lingotes de oro de recompensa (base)").defineInRange("gold_base", 3, 0, 64);
        missionGoldPerTier = b.defineInRange("gold_per_tier", 2, 0, 64);
        missionBonusItemsBase = b.comment("Items extra hierro/diamante (base)").defineInRange("bonus_items_base", 1, 0, 64);
        missionBonusItemsPerTier = b.defineInRange("bonus_items_per_tier", 1, 0, 64);
        missionJennyItemBase = b.comment("Monedas Jenny (item) de recompensa (base)").defineInRange("jenny_item_base", 5, 0, 64);
        missionJennyItemPerTier = b.defineInRange("jenny_item_per_tier", 5, 0, 64);
        missionEliteXpBase = b.comment("XP base por mision de elite").defineInRange("elite_xp_base", 300, 0, 100000);
        missionEliteXpPerTier = b.defineInRange("elite_xp_per_tier", 150, 0, 100000);
        missionEliteRepBase = b.defineInRange("elite_rep_base", 25, 0, 100000);
        missionEliteRepPerTier = b.defineInRange("elite_rep_per_tier", 10, 0, 100000);
        missionEliteJennyBase = b.defineInRange("elite_jenny_base", 2000, 0, 1000000);
        missionEliteJennyPerTier = b.defineInRange("elite_jenny_per_tier", 1500, 0, 1000000);
        missionFragmentsPerStar = b.comment("Fragmentos de estrella para ganar una estrella de Cazador").defineInRange("fragments_per_star", 5, 1, 100);
        missionStarBonus = b.comment("XP extra al reunir una estrella: parte de lo que separa tu rango del siguiente")
                .defineInRange("star_bonus", 0.25, 0.0, 10.0);
        missionStarBonusTrials = b.comment("Lo mismo, cuando la siguiente estrella tiene prueba")
                .defineInRange("star_bonus_trials", 0.10, 0.0, 10.0);
        missionStarBonusXp = b.comment("Tope de la XP extra al reunir una estrella").defineInRange("star_bonus_xp", 2000, 0, 100000);
        missionRestSeconds = b.comment("Lo que tarda en volver a salir un encargo de los que se hacen sin pelear (entrega y exploracion)")
                .defineInRange("rest_seconds", 600, 0, 72000);
        missionEliteRepRequirement = b.comment("Rep. Asociacion minima para misiones de elite").defineInRange("elite_rep_requirement", 100, 0, 100000);
        missionEliteRepRequirementHigh = b.comment("Rep. Asociacion para el objetivo de elite mas duro (guardia_real)").defineInRange("elite_rep_requirement_high", 200, 0, 100000);
        missionEliteChanceOneIn = b.comment("Probabilidad (1 entre N) de mision de elite al pedir una aleatoria").defineInRange("elite_chance_one_in", 10, 1, 1000);
        mafiaRepThresholdMid = b.comment("Rep. Mafia para objetivos de mafia intermedios").defineInRange("mafia_rep_threshold_mid", 100, 0, 100000);
        mafiaRepThresholdHigh = b.comment("Rep. Mafia para los objetivos de mafia mas duros").defineInRange("mafia_rep_threshold_high", 150, 0, 100000);
        mafiaGoldBase = b.defineInRange("mafia_gold_base", 8, 0, 64);
        mafiaGoldPerBonus = b.defineInRange("mafia_gold_per_bonus", 4, 0, 64);
        mafiaRepReward = b.defineInRange("mafia_rep_reward", 15, 0, 100000);
        mafiaRepRewardPerBonus = b.defineInRange("mafia_rep_reward_per_bonus", 5, 0, 100000);
        mafiaJennyBase = b.defineInRange("mafia_jenny_base", 800, 0, 1000000);
        mafiaJennyPerBonus = b.defineInRange("mafia_jenny_per_bonus", 600, 0, 1000000);
        mafiaJennyItemBase = b.defineInRange("mafia_jenny_item_base", 8, 0, 64);
        mafiaJennyItemPerBonus = b.defineInRange("mafia_jenny_item_per_bonus", 4, 0, 64);
        b.pop();

        b.comment("Umbrales de reputacion: comportamiento de NPCs y rango social del jugador")
                .push("reputation");
        repAssocNoAggroExp = b.comment("Rep. Asociacion para que cazadores experimentados no ataquen").defineInRange("assoc_no_aggro_exp", 50, 0, 100000);
        repAssocNoAggroElite = b.comment("Rep. Asociacion para que cazadores elite no ataquen").defineInRange("assoc_no_aggro_elite", 100, 0, 100000);
        repMafiaIgnoreBasic = b.comment("Rep. Mafia para que matones/armados ignoren al jugador").defineInRange("mafia_ignore_basic", 0, -100000, 100000);
        repMafiaIgnoreGuards = b.comment("Rep. Mafia para que los guardias de la mafia ignoren al jugador").defineInRange("mafia_ignore_guards", 100, -100000, 100000);
        repMafiaMissionsUnlock = b.comment("Rep. Mafia para que el Jefe Mafioso ofrezca trabajos en vez de atacar").defineInRange("mafia_missions_unlock", 50, -100000, 100000);
        repStandingRecognized = b.comment("Rep. Asociacion para el rango social 'Reconocido'").defineInRange("standing_recognized", 25, 0, 100000);
        repStandingRespected = b.comment("Rep. Asociacion para el rango social 'Respetado'").defineInRange("standing_respected", 75, 0, 100000);
        repStandingLegend = b.comment("Rep. Asociacion para el rango social 'Leyenda'").defineInRange("standing_legend", 150, 0, 100000);
        b.pop();

        b.comment("Aparicion de NPCs: gate por rango del jugador cercano, modulado por reputacion")
                .push("spawn");
        spawnCheckRadius = b.comment("Radio (bloques) para buscar un jugador valido al decidir un spawn de NPC").defineInRange("check_radius", 96, 16, 256);
        spawnHomeRadius = b.comment("Ningun enemigo aparece a menos de estos bloques de la cama de alguien conectado. 0 = da igual").defineInRange("home_radius", 24, 0, 128);
        spawnClanRadius = b.comment("Ni a menos de estos bloques del Estandarte de un clan. 0 = da igual").defineInRange("clan_radius", 64, 0, 256);
        spawnNotoriousThreshold = b.comment("Rep. Asociacion <= este valor: los criminales con Nen te buscan (spawnean a un tier por debajo de tu rango)").defineInRange("notorious_threshold", -50, -100000, 100000);
        spawnRespectedThreshold = b.comment("Rep. Asociacion >= este valor: los criminales con Nen te evitan (exigen un tier mas de tu rango)").defineInRange("respected_threshold", 75, 0, 100000);
        spawnMafiaAllyThreshold = b.comment("Rep. Mafia >= este valor: los mafiosos no aparecen cerca de ti (territorio aliado)").defineInRange("mafia_ally_threshold", 100, 0, 100000);
        b.pop();

        b.comment("Escalado de combate por nivel de Cazador. Se aplica ENCIMA de los valores base "
                + "existentes (dano vanilla, tier de Ko/Ten/Ken); no los reemplaza.")
                .push("progression");
        progressionNenDamagePerLevel = b.comment(
                "Bonus de dano de Nen por nivel de Cazador (fraccion: 0.02 = +2% por nivel). "
                + "Solo afecta a golpes que canalizan Nen (Ko, Ren, arma imbuida).")
                .defineInRange("nen_damage_per_level", 0.02, 0.0, 10.0);
        progressionNenDamageMax = b.comment(
                "Tope del bonus acumulado de dano de Nen por nivel (2.0 = hasta +200% a nivel alto)")
                .defineInRange("nen_damage_max", 2.0, 0.0, 100.0);
        progressionMaxAuraBase = b.comment(
                "Aura maxima base a nivel 1 (curva continua: base + (nivel-1) * por_nivel)")
                .defineInRange("max_aura_base", 100.0, 1.0, 100000.0);
        progressionMaxAuraPerLevel = b.comment(
                "Aura maxima extra por nivel de Cazador (pendiente de la curva continua; "
                + "4.3 lleva ~100 en nivel 1 a ~525 en nivel 100)")
                .defineInRange("max_aura_per_level", 4.3, 0.0, 1000.0);
        b.pop();

        b.comment("Roles de cazador (trabajos extra): prestigio y sus bonus")
                .push("role");
        roleMedicRegenBaseTicks = b.comment(
                "Medico: intervalo base (ticks) entre puntos de regeneracion pasiva a prestigio 1")
                .defineInRange("medic_regen_base_ticks", 200, 20, 12000);
        roleMedicRegenTicksPerPrestige = b.comment(
                "Medico: ticks que se restan al intervalo de regeneracion por cada punto de prestigio")
                .defineInRange("medic_regen_ticks_per_prestige", 8, 0, 1000);
        rolePrestigePerContract = b.comment(
                "Prestigio del rol activo ganado al completar un contrato afin al rol")
                .defineInRange("prestige_per_contract", 1, 0, 1000);
        rolePrestigePerKill = b.comment(
                "Prestigio del rol activo ganado por accion de combate afin (p.ej. Outlaw al matar jugador/NPC hostil)")
                .defineInRange("prestige_per_kill", 1, 0, 1000);
        b.pop();

        b.comment("Forajido (Outlaw): recompensa por su cabeza (bounty volatil que sube al matar y decae)")
                .push("outlaw_bounty");
        outlawBountyPerHostile = b.comment("Recompensa ganada al matar un NPC hostil")
                .defineInRange("per_hostile", 5, 0, 100000);
        outlawBountyPerVillager = b.comment("Recompensa ganada al matar un aldeano/NPC pacifico")
                .defineInRange("per_villager", 25, 0, 100000);
        outlawBountyPerPlayer = b.comment("Recompensa ganada al matar a otro jugador")
                .defineInRange("per_player", 100, 0, 100000);
        outlawBountyMax = b.comment("Tope de recompensa acumulada")
                .defineInRange("max", 1000, 0, 1000000);
        outlawBountyDecayPer10s = b.comment("Recompensa que decae (se enfria) cada 10 segundos sin matar")
                .defineInRange("decay_per_10s", 2, 0, 100000);
        outlawBountyDamagePerPoint = b.comment(
                "Dano de ataque extra (ADD_VALUE) por punto de recompensa")
                .defineInRange("damage_per_point", 0.004, 0.0, 100.0);
        outlawBountyDamageMax = b.comment("Tope del dano de ataque extra por recompensa")
                .defineInRange("damage_max", 4.0, 0.0, 1000.0);
        outlawBountySpeedPerPoint = b.comment(
                "Velocidad de movimiento extra (fraccion ADD_MULTIPLIED_BASE) por punto de recompensa")
                .defineInRange("speed_per_point", 0.0003, 0.0, 10.0);
        outlawBountySpeedMax = b.comment("Tope de la velocidad extra por recompensa")
                .defineInRange("speed_max", 0.3, 0.0, 10.0);
        b.pop();

        b.comment("Clanes: parametros de las pasivas tematicas")
                .push("clan_passive");
        clanFreecsFallReduction = b.comment("Freecs: fraccion de dano por caida reducida (0-1)")
                .defineInRange("freecs_fall_reduction", 0.8, 0.0, 1.0);
        clanZoldyckPoisonReduction = b.comment("Zoldyck: fraccion de dano por veneno/marchitamiento/magia reducida (0-1)")
                .defineInRange("zoldyck_poison_reduction", 1.0, 0.0, 1.0);
        clanKruegerRageThreshold = b.comment("Krueger: fraccion de vida por debajo de la cual se activa la furia (0-1)")
                .defineInRange("krueger_rage_threshold", 0.5, 0.0, 1.0);
        clanKruegerRageBonus = b.comment("Krueger: multiplicador de dano cuerpo a cuerpo durante la furia (0.3 = +30%)")
                .defineInRange("krueger_rage_bonus", 0.35, 0.0, 10.0);
        clanLucilferAuraStealFraction = b.comment("Lucilfer: fraccion del dano de Nen robada como aura del objetivo")
                .defineInRange("lucilfer_aura_steal", 0.5, 0.0, 10.0);
        clanHuiGuoRouJennyPerKill = b.comment("Hui Guo Rou: Jenny extra ganado al matar")
                .defineInRange("hui_guo_rou_jenny_per_kill", 6, 0, 100000);
        clanNeteroAuraRegenBonus = b.comment("Netero: regeneracion de aura extra (fraccion sumada al ritmo base, 0.5 = +50%)")
                .defineInRange("netero_aura_regen_bonus", 0.5, 0.0, 10.0);
        clanParistonXpBonus = b.comment("Pariston: XP de Cazador extra al matar (0.5 = +50%)")
                .defineInRange("pariston_xp_bonus", 0.5, 0.0, 10.0);
        clanBiscuitHealTicks = b.comment("Biscuit: intervalo (ticks) entre puntos de curacion pasiva fuera de combate")
                .defineInRange("biscuit_heal_ticks", 120, 20, 12000);
        clanNostradeForesightRadius = b.comment("Nostrade: radio (bloques) en el que se resaltan los hostiles cercanos")
                .defineInRange("nostrade_foresight_radius", 16, 0, 128);
        b.pop();

        b.comment("Clanes/apellidos: bonus de atributo base de inicio (creacion de personaje)")
                .push("clan");
        clanHealthBonus = b.comment("Zoldyck: vida maxima extra (ADD_VALUE, 2 = +1 corazon)")
                .defineInRange("health_bonus", 6.0, 0.0, 100.0);
        clanSpeedBonus = b.comment("Freecs: velocidad de movimiento (fraccion ADD_MULTIPLIED_BASE)")
                .defineInRange("speed_bonus", 0.08, 0.0, 10.0);
        clanAttackBonus = b.comment("Krueger: dano de ataque extra (ADD_VALUE)")
                .defineInRange("attack_bonus", 1.5, 0.0, 100.0);
        clanArmorBonus = b.comment("Hui Guo Rou: armadura extra (ADD_VALUE)")
                .defineInRange("armor_bonus", 3.0, 0.0, 100.0);
        clanAttackSpeedBonus = b.comment("Netero: velocidad de ataque (fraccion ADD_MULTIPLIED_BASE)")
                .defineInRange("attack_speed_bonus", 0.25, 0.0, 10.0);
        clanKnockbackBonus = b.comment("Biscuit: resistencia al empuje (0-1, ADD_VALUE)")
                .defineInRange("knockback_bonus", 0.3, 0.0, 1.0);
        clanReachBonus = b.comment("Lucilfer: alcance de interaccion de bloque (ADD_VALUE)")
                .defineInRange("reach_bonus", 1.0, 0.0, 10.0);
        clanLuckBonus = b.comment("Nostrade/Pariston: suerte/botin (ADD_VALUE)")
                .defineInRange("luck_bonus", 2.0, 0.0, 100.0);
        b.pop();

        b.comment("Bestia/familiar de Nen (conjurado por el jugador)")
                .push("beast");
        beastBaseHealth = b.comment("Vida base de la bestia a nivel 1 de Cazador")
                .defineInRange("base_health", 16.0, 1.0, 1000.0);
        beastHealthPerLevel = b.comment("Vida extra de la bestia por nivel de Cazador del dueno")
                .defineInRange("health_per_level", 1.2, 0.0, 100.0);
        beastBaseDamage = b.comment("Dano base de ataque de la bestia a nivel 1")
                .defineInRange("base_damage", 4.0, 0.0, 1000.0);
        beastDamagePerLevel = b.comment("Dano extra de la bestia por nivel de Cazador del dueno")
                .defineInRange("damage_per_level", 0.15, 0.0, 100.0);
        beastAuraCost = b.comment("Aura que cuesta conjurar la bestia")
                .defineInRange("aura_cost", 30.0, 0.0, 100000.0);
        beastUpkeepPerSecond = b.comment(
                "Aura drenada por segundo mientras la bestia esta activa (0 = sin mantenimiento). "
                + "Si el dueno se queda sin aura, la bestia se disipa.")
                .defineInRange("upkeep_per_second", 2.0, 0.0, 100000.0);
        b.pop();

        b.comment("Items derivados de la mena de Nen (Gema -> Nucleo de Aura, Esencia)")
                .push("nen_items");
        auraCoreCooldownTicks = b.comment(
                "Cooldown del Nucleo de Aura tras consumirlo (ticks; 2400 = 2 min). "
                + "Recarga por completo el aura del usuario.")
                .defineInRange("aura_core_cooldown_ticks", 2400, 0, 720000);
        essenceAuraBonus = b.comment("Aura maxima permanente que otorga cada Esencia de Nen")
                .defineInRange("essence_aura_bonus", 10.0, 0.0, 10000.0);
        essenceAuraBonusCap = b.comment("Tope de aura maxima permanente acumulable con Esencias de Nen")
                .defineInRange("essence_aura_bonus_cap", 100.0, 0.0, 100000.0);
        b.pop();

        b.comment("Revelado de la mena de Nen a traves de los bloques con En o Gyo activos")
                .push("ore_reveal");
        oreRevealRadius = b.comment("Radio (bloques) en el que se resalta la mena de Nen con En/Gyo")
                .defineInRange("radius", 20, 1, 64);
        b.pop();

        b.comment("Casteo cargado de Hatsu: mantener la tecla carga la tecnica (mas aura y dano)")
                .push("hatsu_charge");
        hatsuChargeMaxTicks = b.comment("Ticks para carga maxima de una tecnica cargable (40 = 2s)")
                .defineInRange("max_ticks", 40, 1, 600);
        hatsuChargeCostMult = b.comment("A carga maxima el coste de aura se multiplica por (1 + este valor)")
                .defineInRange("cost_mult", 2.0, 0.0, 100.0);
        hatsuChargeDamageMult = b.comment("A carga maxima el dano se multiplica por (1 + este valor)")
                .defineInRange("damage_mult", 2.0, 0.0, 100.0);
        b.pop();

        b.comment("Casteo de Hatsu canalizado/con tiempo de conjuro (modos CHANNELED y CAST_TIME)")
                .push("hatsu_cast");
        hatsuChannelCostMult = b.comment("Aura por tick al canalizar = coste de la tecnica x este valor (0.05 = su coste cada segundo)")
                .defineInRange("channel_cost_mult", 0.05, 0.0, 100.0);
        customChannelCostMult = b.comment("Lo mismo para los Hatsus propios")
                .defineInRange("custom_channel_cost_mult", 0.05, 0.0, 100.0);
        hatsuChannelMaxTicks = b.comment("Tope de seguridad de ticks de canalizacion (200 = 10s)")
                .defineInRange("channel_max_ticks", 200, 1, 6000);
        customChannelPulse = b.comment("Hatsu propio canalizado: ticks entre un golpe y el siguiente (10 = medio segundo)")
                .defineInRange("custom_channel_pulse_ticks", 10, 1, 200);
        customCastTimeDamage = b.comment("Daño de un Hatsu propio de conjuro respecto a uno al instante: tarda, pero aprovecha mejor el aura.")
                .defineInRange("custom_cast_time_damage", 2.0, 1.0, 10.0);
        customChannelDamage = b.comment("Lo que pega cada pulso de un Hatsu propio canalizado, respecto a uno al instante")
                .defineInRange("custom_channel_damage", 0.25, 0.0, 10.0);
        hatsuCastTimeTicks = b.comment("Ticks por defecto del tiempo de conjuro de una tecnica CAST_TIME (30 = 1.5s)")
                .defineInRange("cast_time_ticks", 30, 1, 600);
        b.pop();

        b.comment("Talismanes de Nen: bonus base de cada tipo (se escala por afinidad: mismo "
                + "tipo 100%, adyacente ~67%, dos pasos ~33%, opuesto 0%)")
                .push("talisman");
        talHealth = b.comment("Potenciador: vida maxima extra (ADD_VALUE; 2 = 1 corazon)")
                .defineInRange("enhancer_health", 6.0, 0.0, 1000.0);
        talDamage = b.comment("Potenciador: dano de ataque extra (ADD_VALUE)")
                .defineInRange("enhancer_damage", 2.0, 0.0, 1000.0);
        talSpeed = b.comment("Transmutador: velocidad de movimiento (fraccion ADD_MULTIPLIED_BASE)")
                .defineInRange("transmuter_speed", 0.12, 0.0, 10.0);
        talAttackSpeed = b.comment("Transmutador: velocidad de ataque (fraccion ADD_MULTIPLIED_BASE)")
                .defineInRange("transmuter_attack_speed", 0.20, 0.0, 10.0);
        talReach = b.comment("Emisor: alcance de interaccion (bloques, ADD_VALUE)")
                .defineInRange("emitter_reach", 1.5, 0.0, 64.0);
        talArmor = b.comment("Conjurador: armadura extra (ADD_VALUE)")
                .defineInRange("conjurer_armor", 6.0, 0.0, 1000.0);
        talKnockback = b.comment("Conjurador: resistencia al empuje (0-1, ADD_VALUE)")
                .defineInRange("conjurer_knockback", 0.4, 0.0, 1.0);
        talToughness = b.comment("Manipulador: dureza de armadura extra (ADD_VALUE)")
                .defineInRange("manipulator_toughness", 6.0, 0.0, 1000.0);
        talLuck = b.comment("Manipulador: suerte/botin extra (ADD_VALUE)")
                .defineInRange("manipulator_luck", 3.0, 0.0, 100.0);
        talismanMaxAura = b.comment("Aura maxima extra que aporta cualquier talisman (escalada por afinidad)")
                .defineInRange("max_aura_bonus", 30.0, 0.0, 100000.0);
        b.pop();

        b.comment("Teléfono de Cazador: desbloqueo de contactos, duelos y cooldowns del GPS.")
                .push("phone");
        phoneNeteroLevel = b.comment("Nivel de Cazador con el que Gon te pasa el numero de Netero.")
                .defineInRange("netero_level", 10, 1, 100);
        phoneNeteroStoryStage = b.defineInRange("netero_story_stage", 4, 0, 100);
        visitSeconds = b.comment("Segundos que se queda un instructor al que has llamado. No se va en mitad de una leccion o de un duelo.")
                .defineInRange("visit_seconds", 300, 30, 36000);
        gpsWaitSeconds = b.comment("Segundos entre dos busquedas del GPS. La cama no espera.")
                .defineInRange("gps_wait_seconds", 60, 0, 100000);
        gpsSearchRadiusChunks = b.defineInRange("gps_search_radius_chunks", 100, 1, 1000);
        b.pop();

        b.comment("Instructores: el vinculo va de 0 a 100. Lo que se puede hacer con cada uno, una vez al dia.")
                .push("bond");
        bondLevels = ints(b, "level", "Vinculo para ser Conocido, Alumno, Discipulo y Companero.", 1, 100, 10, 25, 50, 80);
        bondAura = b.comment("Discipulo: cuanto menos cuestan sus tecnicas (0.1 = 10%).").defineInRange("aura_discount", 0.10, 0.0, 0.9);
        bondCooldown = b.comment("Companero: cuanto antes se recargan sus tecnicas.").defineInRange("cooldown_discount", 0.10, 0.0, 0.9);
        bondLesson = ints(b, "lesson", "Vinculo por una leccion de bronce, plata y oro.", 0, 100, 4, 6, 8);
        bondDuelWin = b.comment("Vinculo por ganarle un duelo.").defineInRange("duel_win", 5, 0, 100);
        bondDuelLose = b.comment("Vinculo por perderlo.").defineInRange("duel_lose", 2, 0, 100);
        bondGift = ints(b, "gift", "Vinculo por regalar oro, esmeralda, diamante y netherita.", 0, 100, 1, 2, 3, 6);
        bondFavourite = b.comment("Vinculo por regalarle lo que mas le gusta.").defineInRange("gift_favourite", 5, 0, 100);
        bondSilk = b.comment("Vinculo por regalarle una seda de su tipo.").defineInRange("gift_silk", 4, 0, 100);
        bondTrial = b.comment("Vinculo por pasar su prueba.").defineInRange("trial", 10, 0, 100);
        bondBranch = b.comment("Vinculo por aprender una rama suya.").defineInRange("branch", 5, 0, 100);
        branchBond = b.comment("Vinculo que pide cada rama, por su profundidad.").defineInRange("branch_need", 15, 0, 100);
        branchUses = b.comment("Usos de la tecnica anterior que pide cada rama, por su profundidad.").defineInRange("branch_uses", 20, 0, 100000);
        trialPrice = b.comment("Jenny que cobra Illumi por su prueba.").defineInRange("trial_price", 5000, 0, 100000000);
        b.push("lesson");
        lessonSeconds = b.comment("Lo que dura una leccion.").defineInRange("seconds", 30, 5, 600);
        lessonXp = doubles(b, "xp", "Parte de la experiencia que pide tu nivel, por marca.", 0.03, 0.05, 0.08);
        lessonsWithXp = b.comment("Lecciones al dia que dan experiencia, contandolas todas.").defineInRange("with_xp_per_day", 2, 0, 100);
        lessonEffort = ints(b, "effort", "Esfuerzo del atributo, por marca. Cuenta para el tope diario.", 0, 100000, 30, 50, 80);
        lessonMarks = new ModConfigSpec.IntValue[][] {
                ints(b, "marks_golpes", "Golpes: golpes acertados.", 1, 1000, 16, 25, 34),
                ints(b, "marks_aguante", "Aguante: segundos dentro del circulo.", 1, 1000, 20, 25, 29),
                ints(b, "marks_pilla", "Pilla: veces que se le toca.", 1, 1000, 6, 10, 15),
                ints(b, "marks_posturas", "Posturas: aciertos de diez.", 1, 1000, 6, 8, 10),
                ints(b, "marks_descarga", "Descarga: marcas reventadas.", 1, 1000, 9, 14, 20),
                ints(b, "marks_sombras", "Sombras: aciertos de ocho.", 1, 1000, 4, 6, 8),
                ints(b, "marks_oculto", "Lo que no ves: bolas que no te dan.", 1, 1000, 8, 12, 16)};
        b.pop();
        b.pop();

        b.comment("Atributos del Cazador: Fuerza, Resistencia, Agilidad, Aura, Control y Percepcion.")
                .push("attributes");
        b.comment("Entrenar: esfuerzo que da cada cosa. Subir el punto n cuesta n * effort_cost.").push("train");
        attrTrainedMax = b.comment("Tope de lo que se sube entrenando en cada atributo.")
                .defineInRange("trained_max", 60, 0, 100);
        attrPointsMax = b.comment("Tope de puntos repartidos en cada atributo.")
                .defineInRange("points_max", 40, 0, 100);
        attrEffortCost = b.comment("Coste base: pasar de n-1 a n entrenado cuesta n veces esto.")
                .defineInRange("effort_cost", 4, 1, 10000);
        attrEffortDailyCap = b.comment("Esfuerzo maximo por atributo y dia de juego (anti-farmeo).")
                .defineInRange("daily_cap", 240, 1, 1000000);
        attrLevelsPerPoint = b.comment("Niveles de Cazador por cada punto para repartir.")
                .defineInRange("levels_per_point", 2, 1, 100);
        attrTrainedPerPoint = b.comment("Entrenado necesario en un atributo por cada punto para repartir.")
                .defineInRange("trained_per_point", 10, 1, 100);
        attrEffortHit = b.comment("Fuerza: golpe cargado a puno con el aura encendida.")
                .defineInRange("fist_hit", 1, 0, 1000);
        attrEffortKo = b.comment("Fuerza: golpe de Ko.")
                .defineInRange("ko_hit", 6, 0, 1000);
        attrEffortSpar = b.comment("Fuerza: ganar un sparring.")
                .defineInRange("spar_win", 40, 0, 1000);
        attrEffortGuard = b.comment("Resistencia: recibir un golpe con Ten, Ken, Ren o Ryu.")
                .defineInRange("guarded_hit", 3, 0, 1000);
        attrEffortArena = b.comment("Resistencia: ganar en el Coliseo.")
                .defineInRange("arena_win", 40, 0, 1000);
        attrEffortRun = b.comment("Agilidad: segundo corriendo con el aura encendida.")
                .defineInRange("run_second", 1, 0, 1000);
        attrEffortDodge = b.comment("Agilidad: esquivar un golpe.")
                .defineInRange("dodge", 4, 0, 1000);
        attrEffortRen = b.comment("Aura: segundo aguantando Ren.")
                .defineInRange("ren_second", 1, 0, 1000);
        attrEffortAuraSpent = b.comment("Aura: esfuerzo por punto de aura gastado en un Hatsu.")
                .defineInRange("aura_spent", 0.1, 0.0, 100.0);
        attrEffortHatsu = b.comment("Control: lanzar un Hatsu.")
                .defineInRange("hatsu", 4, 0, 1000);
        attrEffortMeditation = b.comment("Control: cada intervalo de meditacion.")
                .defineInRange("meditation", 2, 0, 1000);
        attrEffortPerceive = b.comment("Percepcion: segundo con En o Gyo.")
                .defineInRange("perceive_second", 1, 0, 1000);
        attrEffortBestiary = b.comment("Percepcion: descubrir una ficha del Bestiario.")
                .defineInRange("bestiary", 25, 0, 1000);
        b.pop();
        b.comment("Lo que da cada atributo al llegar a 100. Por debajo es proporcional.").push("effect");
        attrStrengthDamage = b.comment("Fuerza: dano cuerpo a cuerpo y Ko.")
                .defineInRange("strength_damage", 0.3, 0.0, 10.0);
        attrEnduranceHealth = b.comment("Resistencia: vida maxima.")
                .defineInRange("endurance_health", 10.0, 0.0, 1000.0);
        attrEnduranceFloor = b.comment("Resistencia: parte de la defensa de Ten/Ken que aprovechas con 0 (con 100, toda). Solo jugadores.")
                .defineInRange("endurance_aura_floor", 0.55, 0.0, 1.0);
        attrEnduranceFloorKen = b.comment("Resistencia: lo mismo en Ken (Ryu queda en medio).")
                .defineInRange("endurance_floor_ken", 0.75, 0.0, 1.0);
        attrAgilitySpeed = b.comment("Agilidad: velocidad al moverte.")
                .defineInRange("agility_speed", 0.2, 0.0, 10.0);
        attrAgilityAttackSpeed = b.comment("Agilidad: velocidad al golpear.")
                .defineInRange("agility_attack_speed", 0.15, 0.0, 10.0);
        attrAuraMax = b.comment("Aura: aura maxima.")
                .defineInRange("aura_max", 0.3, 0.0, 10.0);
        attrControlCost = b.comment("Control: rebaja del coste de las tecnicas.")
                .defineInRange("control_cost", 0.2, 0.0, 0.95);
        attrControlRegen = b.comment("Control: regeneracion de aura.")
                .defineInRange("control_regen", 0.3, 0.0, 10.0);
        attrPerceptionRange = b.comment("Percepcion: radio de En y duracion de Gyo.")
                .defineInRange("perception_range", 0.5, 0.0, 10.0);
        b.pop();
        b.comment("Mini bonificaciones a 30, 60 y 90.").push("bonus");
        attrTier1 = b.comment("Valor del primer tramo.")
                .defineInRange("tier_1", 30, 1, 100);
        attrTier2 = b.comment("Valor del segundo tramo.")
                .defineInRange("tier_2", 60, 1, 100);
        attrTier3 = b.comment("Valor del tercer tramo.")
                .defineInRange("tier_3", 90, 1, 100);
        attrPunchPush = b.comment("Fuerza 30: empuje extra de los punos.")
                .defineInRange("punch_push", 0.35, 0.0, 10.0);
        attrKoCrackDamage = b.comment("Fuerza 60: dano alrededor cuando el Ko agrieta el suelo.")
                .defineInRange("ko_crack_damage", 4.0, 0.0, 1000.0);
        attrKoCrackRadius = b.comment("Fuerza 60: radio de ese dano.")
                .defineInRange("ko_crack_radius", 3.0, 0.0, 32.0);
        attrFirstStrike = b.comment("Fuerza 90: parte de un Ko que pega el primer golpe del combate.")
                .defineInRange("first_strike", 0.5, 0.0, 1.0);
        attrSteady = b.comment("Resistencia 30: resistencia al retroceso.")
                .defineInRange("knockback_resistance", 0.2, 0.0, 1.0);
        attrLastBreathTicks = b.comment("Resistencia 60: recarga de sobrevivir a un golpe mortal.")
                .defineInRange("last_breath_cooldown_ticks", 12000, 20, 1728000);
        attrSafeFall = b.comment("Agilidad 30: bloques extra de caida sin dano.")
                .defineInRange("safe_fall_blocks", 3.0, 0.0, 1000.0);
        attrDodgeEnabled = b.comment("Agilidad 60: esquiva con doble toque lateral o atras. Con false no se activa.")
                .define("dodge_double_tap", true);
        attrDodgeSpeed = b.comment("Impulso de la esquiva.")
                .defineInRange("dodge_speed", 0.9, 0.0, 5.0);
        attrDodgeWindow = b.comment("Ticks en los que un golpe falla.")
                .defineInRange("dodge_window_ticks", 8, 1, 100);
        attrDodgeCooldown = b.comment("Recarga de la esquiva.")
                .defineInRange("dodge_cooldown_ticks", 40, 1, 72000);
        attrDodgeAura = b.comment("Aura que cuesta esquivar.")
                .defineInRange("dodge_aura_cost", 6.0, 0.0, 1000.0);
        attrDodgeCrit = b.comment("Agilidad 90: multiplicador del golpe tras esquivar.")
                .defineInRange("dodge_crit", 1.5, 1.0, 100.0);
        attrDodgeCritTicks = b.comment("Agilidad 90: ticks para dar ese golpe.")
                .defineInRange("dodge_crit_ticks", 40, 1, 72000);
        attrIdleRegen = b.comment("Aura 30: parte de la regeneracion que conservas con el aura apagada.")
                .defineInRange("idle_regen_factor", 1.0, 0.0, 10.0);
        attrCollapseFactor = b.comment("Aura 60: duracion del colapso.")
                .defineInRange("collapse_factor", 0.5, 0.0, 1.0);
        attrCheapEvery = b.comment("Control 60: una de cada tantas tecnicas sale rebajada.")
                .defineInRange("cheap_technique_every", 5, 2, 1000);
        attrCheapFactor = b.comment("Control 60: coste de esa tecnica.")
                .defineInRange("cheap_technique_factor", 0.5, 0.0, 1.0);
        attrBackAlertRadius = b.comment("Percepcion 90: distancia a la que avisa de quien te ataca por la espalda.")
                .defineInRange("back_alert_radius", 10.0, 1.0, 64.0);
        b.pop();
        b.comment("Comparacion con el enemigo. Los ref_ son el valor que cuenta como 100 en el hexagono del rival.").push("compare");
        cmpRefDamage = b.comment("Dano por golpe (con su escala de Nen).")
                .defineInRange("ref_damage", 32.0, 1.0, 100000.0);
        cmpRefHealth = b.comment("Vida contando lo que frena su aura.")
                .defineInRange("ref_effective_health", 1500.0, 1.0, 1000000.0);
        cmpRefSpeedMin = b.comment("Velocidad que cuenta como 0.")
                .defineInRange("ref_speed_min", 0.2, 0.0, 10.0);
        cmpRefSpeedMax = b.comment("Velocidad que cuenta como 100.")
                .defineInRange("ref_speed_max", 0.8, 0.01, 10.0);
        cmpRefAura = b.comment("Aura maxima.")
                .defineInRange("ref_aura", 680.0, 1.0, 100000.0);
        cmpAuraPerHatsu = b.comment("Los mentores no gastan aura: su Aura sale del dano de su Hatsu por esto.")
                .defineInRange("aura_per_hatsu_damage", 4.0, 0.0, 1000.0);
        cmpRefCast = b.comment("Ticks entre tecnicas que cuentan como 100 de Control.")
                .defineInRange("ref_cast_ticks", 30.0, 1.0, 72000.0);
        cmpRefFollow = b.comment("Distancia a la que te detecta.")
                .defineInRange("ref_follow", 64.0, 1.0, 2048.0);
        cmpFoeHits = b.comment("Golpes por segundo que se le suponen al rival.")
                .defineInRange("foe_hits_per_second", 1.0, 0.0, 20.0);
        cmpMyHits = b.comment("Golpes por segundo que se te suponen a ti.")
                .defineInRange("player_hits_per_second", 1.5, 0.0, 20.0);
        cmpEasy = b.comment("(tiempo en matarlo / tiempo en que te mata) por debajo de esto: Pan comido.")
                .defineInRange("easy_below", 0.25, 0.0, 1000.0);
        cmpGood = b.comment("Por debajo de esto: Favorable.")
                .defineInRange("good_below", 0.75, 0.0, 1000.0);
        cmpEven = b.comment("Por debajo de esto: Renido.")
                .defineInRange("even_below", 2.0, 0.0, 1000.0);
        cmpHard = b.comment("Por debajo de esto: Peligroso. Por encima: Huye.")
                .defineInRange("hard_below", 6.0, 0.0, 1000.0);
        cmpHiddenBelow = b.comment("Con menos Percepcion que esto no lees todos sus vertices.")
                .defineInRange("hidden_below", 60, 0, 100);
        b.pop();
        b.pop();

        b.comment("Arco 2 de la historia: las mafias y el talisman.").push("underworld");
        storyJobs = b.comment("Capitulo 2: encargos (de la mafia o de la Asociacion) para hacerte un nombre.")
                .defineInRange("jobs_needed", 3, 0, 1000);
        storyXpPerChapter = b.comment("XP de Cazador al cerrar el capitulo n: n por esto.")
                .defineInRange("xp_per_chapter", 40, 0, 100000);
        storyJennyPerChapter = b.comment("Jenny al cerrar el capitulo n: n por esto.")
                .defineInRange("jenny_per_chapter", 250, 0, 1000000);
        storyFinalJenny = b.comment("Jenny extra al acabar el arco.")
                .defineInRange("final_jenny", 5000, 0, 10000000);
        storyRadius = b.comment("Distancia a la que se considera que has huido de un combate de historia.")
                .defineInRange("encounter_radius", 48.0, 16.0, 256.0);
        storyFleeSeconds = b.comment("Segundos para volver antes de perder el combate.")
                .defineInRange("flee_seconds", 6, 1, 600);
        storyMaxSeconds = b.comment("Duracion maxima de un combate de historia.")
                .defineInRange("max_seconds", 600, 30, 7200);
        storyRetrySeconds = b.comment("Espera antes de repetir un combate de historia perdido al volver a entrar en su lugar.")
                .defineInRange("retry_seconds", 20, 0, 3600);
        caravanHealth = b.comment("Capitulo 5: vida del carretero.")
                .defineInRange("caravan_health", 100.0, 1.0, 100000.0);
        caravanTaken = b.comment("Capitulo 5: parte del dano que recibe el carretero.")
                .defineInRange("caravan_damage_taken", 0.35, 0.0, 10.0);
        caravanRestSeconds = b.comment("Capitulo 5: descanso entre oleadas.")
                .defineInRange("caravan_rest_seconds", 8, 1, 600);
        caravanRestHeal = b.comment("Capitulo 5: vida que recupera el carretero en cada descanso (0-1).")
                .defineInRange("caravan_rest_heal", 0.3, 0.0, 1.0);
        workshopSeconds = b.comment("Capitulo 7: tiempo para romper las maquinas.")
                .defineInRange("workshop_seconds", 120, 10, 3600);
        workshopMachines = b.comment("Capitulo 7: maquinas de extraccion.")
                .defineInRange("workshop_machines", 4, 1, 8);
        workshopHeal = b.comment("Capitulo 7: vida que recupera el Sangrador por segundo con maquinas en pie (0-1).")
                .defineInRange("workshop_heal", 0.04, 0.0, 1.0);
        workshopTaken = b.comment("Capitulo 7: parte del dano que recibe el Sangrador con maquinas en pie.")
                .defineInRange("workshop_damage_taken", 0.35, 0.0, 10.0);
        auctionDeposit = b.comment("Capitulo 8: fianza para pujar. A cambio, la casa pelea contigo.")
                .defineInRange("auction_deposit", 1000, 0, 1000000);
        nodesTaken = b.comment("Capitulo 9: parte del dano que reciben los enemigos hasta que abres los nodos.")
                .defineInRange("nodes_damage_taken", 0.08, 0.0, 10.0);
        nodesOpenDealt = b.comment("Capitulo 9: multiplicador de tu dano con los nodos abiertos.")
                .defineInRange("nodes_open_damage", 2.0, 0.0, 100.0);
        heartPhaseAt = b.comment("Capitulo 10: vida a la que el Corazon usa el talisman (0-1).")
                .defineInRange("heart_phase_two_at", 0.45, 0.05, 0.95);
        heartPhaseHeal = b.comment("Capitulo 10: vida con la que empieza su segunda fase (0-1).")
                .defineInRange("heart_phase_two_health", 0.75, 0.05, 1.0);
        heartOpenSeconds = b.comment("Capitulo 10: segundos con los nodos abiertos.")
                .defineInRange("heart_open_seconds", 10, 1, 600);
        heartClosedSeconds = b.comment("Capitulo 10: segundos con los nodos cerrados. Es el momento de pegarle.")
                .defineInRange("heart_closed_seconds", 8, 1, 600);
        heartOpenTaken = b.comment("Capitulo 10: parte del dano que recibe con los nodos abiertos.")
                .defineInRange("heart_open_damage_taken", 0.35, 0.0, 10.0);
        heartOpenDealt = b.comment("Capitulo 10: multiplicador de su dano con los nodos abiertos.")
                .defineInRange("heart_open_damage", 1.3, 0.0, 100.0);
        heartClosedTaken = b.comment("Capitulo 10: multiplicador del dano que recibe con los nodos cerrados.")
                .defineInRange("heart_closed_damage_taken", 1.6, 0.0, 100.0);
        endingRep = b.comment("Final: reputacion que ganas con el bando al que entregas el talisman.")
                .defineInRange("ending_reputation", 100, 0, 100000);
        endingAssocXp = b.comment("Final Asociacion: multiplicador de la XP de los contratos.")
                .defineInRange("ending_association_contract_xp", 1.25, 1.0, 100.0);
        endingFamilyJenny = b.comment("Final familias: multiplicador del Jenny de encargos y contratos.")
                .defineInRange("ending_families_contract_jenny", 1.5, 1.0, 100.0);
        b.comment("Ojo de Aura: el talisman que abre los nodos del cuerpo.").push("aura_eye");
        eyeOpenSeconds = b.comment("Segundos con los nodos abiertos.")
                .defineInRange("open_seconds", 20, 1, 3600);
        eyeAura = b.comment("Multiplicador del aura maxima con los nodos abiertos.")
                .defineInRange("open_aura", 1.5, 1.0, 100.0);
        eyeCost = b.comment("Multiplicador del coste de las tecnicas con los nodos abiertos.")
                .defineInRange("open_cost", 0.5, 0.0, 10.0);
        eyeClosedSeconds = b.comment("Segundos sin regenerar aura al cerrarse los nodos.")
                .defineInRange("closed_seconds", 40, 0, 3600);
        eyeRestSeconds = b.comment("Segundos de reposo, contados desde que recuperas la regeneracion.")
                .defineInRange("rest_seconds", 300, 0, 86400);
        eyeUnsealedAura = b.comment("Sin sellar (final propio): multiplicador del aura maxima.")
                .defineInRange("unsealed_aura", 2.0, 1.0, 100.0);
        eyeUnsealedClosedSeconds = b.comment("Sin sellar (final propio): segundos sin regenerar.")
                .defineInRange("unsealed_closed_seconds", 60, 0, 3600);
        b.pop();
        b.pop();

        b.comment("Arco 4: el Palacio, el renacer y las habilidades natas.").push("rebirth");
        firstPatienceSeconds = b.comment("Segundos que el Primero se queda sentado dejandose pegar.")
                .defineInRange("first_patience_seconds", 30, 1, 600);
        firstPatienceHits = b.comment("Golpes con los que se levanta antes.")
                .defineInRange("first_patience_hits", 12, 1, 1000);
        firstRestSeconds = b.comment("Segundos que te deja para curarte despues de cada golpe.")
                .defineInRange("first_rest_seconds", 7, 0, 600);
        rebirthXp = b.comment("Multiplicador de la XP de Cazador hasta volver al nivel que tenias.")
                .defineInRange("xp_until_former_level", 2.0, 1.0, 100.0);
        rebirthJenny = b.comment("Parte del Jenny que conservas.")
                .defineInRange("jenny_kept", 0.5, 0.0, 1.0);
        rebirthGearLimit = b.comment("Quien ha renacido necesita rango para usar reliquias, viales y objetos potentes del mod.")
                .define("gear_needs_rank", true);
        b.push("oaths");
        oathFragile = b.comment("Cuerpo fragil: parte de la vida maxima que pierdes.")
                .defineInRange("fragile_health", 0.2, 0.0, 0.95);
        oathSlowAura = b.comment("Aura lenta: parte de la regeneracion que pierdes.")
                .defineInRange("slow_aura", 0.25, 0.0, 1.0);
        oathEdge = b.comment("Al limite: la habilidad solo responde por debajo de esta parte de la vida.")
                .defineInRange("edge_health", 0.5, 0.0, 1.0);
        b.pop();
        devourSeconds = b.comment("Devorador: recarga entre usos de la tecnica devorada.")
                .defineInRange("devour_seconds", 20, 0, 3600);
        elementSeconds = b.comment("Senor del elemento: recarga del estallido.")
                .defineInRange("element_seconds", 30, 0, 3600);
        elementRadius = b.comment("Senor del elemento: radio del estallido.")
                .defineInRange("element_radius", 5.0, 1.0, 32.0);
        pulsePeriod = b.comment("Pulso perfecto: ticks entre latidos.")
                .defineInRange("pulse_period", 40, 10, 400);
        pulseOpenSeconds = b.comment("Pulso perfecto: segundos en los que todos los latidos cuentan.")
                .defineInRange("pulse_open_seconds", 6, 1, 600);
        pulseSeconds = b.comment("Pulso perfecto: recarga de lo anterior.")
                .defineInRange("pulse_seconds", 90, 0, 3600);
        eyesSeconds = b.comment("Ojos encendidos: recarga.")
                .defineInRange("eyes_seconds", 120, 0, 3600);
        eyesMost = b.comment("Ojos encendidos: parte de la vida maxima que se puede llegar a gastar en un dia.")
                .defineInRange("eyes_most", 0.5, 0.0, 0.95);
        thiefSeconds = b.comment("Mano ladrona: recarga minima de la tecnica robada. Si la suya es mas larga, manda la suya.")
                .defineInRange("thief_seconds", 20, 0, 3600);
        thiefStealSeconds = b.comment("Mano ladrona: segundos hasta poder usar lo que se acaba de robar.")
                .defineInRange("thief_steal_seconds", 3, 0, 3600);
        thiefRange = b.comment("Mano ladrona: a cuantos bloques llega la mano.")
                .defineInRange("thief_range", 5.0, 1.0, 32.0);
        threadSeconds = b.comment("Hilo de vida: recarga de la cura.")
                .defineInRange("thread_seconds", 40, 0, 3600);
        threadAura = b.comment("Hilo de vida: parte del aura maxima que cuesta coser.")
                .defineInRange("thread_aura", 0.12, 0.0, 1.0);
        threadCatch = b.comment("Hilo de vida: parte de la vida con la que se levanta quien iba a caer.")
                .defineInRange("thread_catch", 0.3, 0.01, 1.0);
        shadowSeconds = b.comment("Sangre de asesino: recarga de la sombra.")
                .defineInRange("shadow_seconds", 60, 0, 3600);
        b.comment("Diales de cada habilidad. Valor en el nivel n (0 a 3) = base + n * step.").push("dials");
        for (com.myhunterxh.nen.innate.InnateAbility ability : com.myhunterxh.nen.innate.InnateAbility.values()) {
            b.push(ability.id());
            for (int i = 0; i < com.myhunterxh.nen.innate.InnateAbility.DIALS; i++) {
                com.myhunterxh.nen.innate.InnateAbility.Dial dial = ability.dial(i);
                innateDials.put(ability.id() + i, new ModConfigSpec.DoubleValue[]{
                        b.defineInRange(dial.id() + "_base", dial.base(), 0.0, 10000.0),
                        b.defineInRange(dial.id() + "_step", dial.step(), -10000.0, 10000.0)});
            }
            b.pop();
        }
        b.pop();
        b.pop();

        b.comment("Isla de Porpora (arco 3). Las listas _1 a _6 van por zona: pradera, bosque, sierra, costa, pantano y altiplano.")
                .push("island");
        b.push("foes");
        islandFoeLevel = ints(b, "level", "Nivel de Cazador de los enemigos.", 1, 100, 30, 34, 38, 42, 46, 50);
        islandFoeHealth = doubles(b, "health", "Multiplicador de su vida.", 0.6, 0.7, 0.8, 0.9, 1.0, 1.1);
        islandFoeDamage = doubles(b, "damage", "Multiplicador de su dano.", 0.45, 0.5, 0.55, 0.62, 0.7, 0.8);
        islandFoeJenny = ints(b, "jenny", "Jenny al vencer a uno.", 0, 1000000, 40, 60, 85, 115, 150, 200);
        islandCardChance = b.comment("Probabilidad de que suelte la carta de su zona.")
                .defineInRange("card_chance", 0.04, 0.0, 1.0);
        islandMaxFoes = b.comment("No aparecen mas si ya hay estos cerca (48 bloques).")
                .defineInRange("max_nearby", 4, 0, 200);
        islandMaxFoesArea = b.comment("Ni si ya hay estos en la zona (128 bloques).")
                .defineInRange("max_area", 16, 0, 1000);
        b.pop();
        b.push("economy");
        islandContractKills = b.comment("Enemigos que pide un contrato de caza aceptado en la isla.")
                .defineInRange("contract_kills", 6, 1, 100);
        islandContractCrystals = b.comment("Cristales de Nen en bruto que pide una entrega aceptada en la isla.")
                .defineInRange("contract_crystals", 12, 1, 64);
        islandContractMult = b.comment("Multiplicador de XP y Jenny de esos contratos.")
                .defineInRange("contract_reward", 1.25, 0.0, 100.0);
        islandTravelCost = b.comment("Jenny por viajar desde una poblacion a otro lugar de la isla.")
                .defineInRange("travel_cost", 200, 0, 1000000);
        b.pop();
        b.comment("Entrenamientos. Los valores _1, _2 y _3 son bronce, plata y oro.").push("training");
        trainEffort = ints(b, "effort", "Esfuerzo del atributo. No cuenta para el tope diario.", 0, 100000, 50, 100, 150);
        trainJenny = ints(b, "jenny", "Jenny del premio.", 0, 1000000, 200, 400, 700);
        trainJennyPerZone = b.comment("Jenny extra por cada zona mas alla de la primera.")
                .defineInRange("jenny_per_zone", 0.25, 0.0, 10.0);
        raceSeconds = ints(b, "race_seconds", "Carrera: segundos para cada premio.", 1, 3600, 90, 72, 58);
        huntEchoes = ints(b, "hunt_echoes", "Caceria: ecos encontrados.", 1, 100, 4, 6, 8);
        huntSeconds = b.defineInRange("hunt_time", 100, 5, 3600);
        quarryRocks = ints(b, "quarry_rocks", "Cantera: rocas rotas.", 1, 1000, 6, 9, 12);
        quarrySeconds = b.defineInRange("quarry_time", 60, 5, 3600);
        quarryRockHealth = b.comment("Cantera: golpes con todo el brazo y con aura que aguanta una roca.")
                .defineInRange("quarry_rock_health", 14.0, 1.0, 1000.0);
        quarryNoAura = b.comment("Cantera: lo que vale un golpe sin Ren ni Ryu.")
                .defineInRange("quarry_no_aura", 0.35, 0.0, 1.0);
        beachPosture = ints(b, "beach_posture", "Playa: aguante que te queda al final (%).", 1, 100, 1, 35, 65);
        beachSeconds = b.defineInRange("beach_time", 60, 5, 3600);
        beachHit = b.comment("Playa: aguante que quita un balonazo sin Ten ni Resistencia (%).")
                .defineInRange("beach_hit", 20.0, 0.0, 100.0);
        swampAura = ints(b, "swamp_aura", "Cienaga: aura que te queda al encender el ultimo farol (%).", 1, 100, 1, 25, 45);
        swampSeconds = b.defineInRange("swamp_time", 120, 5, 3600);
        swampDrain = b.comment("Cienaga: aura que se escapa por segundo (%).")
                .defineInRange("swamp_drain", 1.0, 0.0, 100.0);
        swampLampCost = b.comment("Cienaga: aura que cuesta encender un farol (%).")
                .defineInRange("swamp_lamp", 6.0, 0.0, 100.0);
        windSeconds = ints(b, "wind_seconds", "Corriente: segundos dentro del circulo con Ren.", 1, 3600, 12, 20, 27);
        windTotalSeconds = b.defineInRange("wind_time", 40, 5, 3600);
        windPush = b.comment("Corriente: fuerza del viento.")
                .defineInRange("wind_push", 0.075, 0.0, 5.0);
        b.pop();
        b.pop();

        b.comment("Los enemigos corrientes suben de nivel con quien se enfrenta a ellos, mucho mas despacio que el").push("foe_growth");
        foePerPlayerLevel = b.comment("Niveles que suben por cada nivel del jugador, desde que empiezan a salir (0 = no crecen)")
                .defineInRange("per_player_level", 0.2, 0.0, 1.0);
        foeAwakenLevel = b.comment("Nivel al que despiertan el Nen los que empezaron sin el")
                .defineInRange("awaken_level", 12, 1, 101);
        foeHealthGrowth = b.comment("Cuanto aguantan segun su nivel: nivel elevado a este numero. Sube deprisa al principio y luego casi nada",
                        "(0.4 = a nivel 21 aguantan 3,4 veces lo que a nivel 1). Subirlo hace que ni a nivel 100 caigan de un golpe")
                .defineInRange("health_growth", 0.4, 0.0, 3.0);
        foeDamagePerLevel = b.comment("Cuanto mas pegan por nivel, aparte de lo que ya anade el Nen")
                .defineInRange("damage_per_level", 0.15, 0.0, 10.0);
        foeIslandMargin = b.comment("Porpora: niveles que hay que sacarle a una zona para que sus enemigos empiecen a crecer")
                .defineInRange("island_margin", 20, 0, 100);
        foeXpPerLevel = b.comment("XP de Cazador extra al vencer a un enemigo del mod, por cada nivel suyo")
                .defineInRange("xp_per_level", 0.5, 0.0, 100.0);
        b.comment("Cuanto sube su golpe cuando usan su tecnica (1.0 = el doble)").push("fury");
        foeFuryEnhancer = b.defineInRange("enhancer", 1.0, 0.0, 10.0);
        foeFuryTransmuter = b.defineInRange("transmuter", 0.8, 0.0, 10.0);
        foeFurySpecialist = b.defineInRange("specialist", 1.0, 0.0, 10.0);
        b.pop();
        foeBlast = b.comment("Dano de la explosion de un Emisor, en partes de su golpe").defineInRange("emitter_blast", 1.0, 0.0, 10.0);
        b.pop();

        b.comment("Cartas del Libro: cuanto duran y cuanto hacen").push("cards");
        b.comment("Segundos que dura cada carta").push("seconds");
        Object[][] seconds = {{"ward", 60}, {"mirror", 10}, {"lesson", 300}, {"insight", 20}, {"beast_guardian", 60},
                {"beast_phoenix", 300}, {"cosmetic_petals", 60}, {"cosmetic_crown", 180}};
        for (Object[] s : seconds) cardSeconds.put((String) s[0], b.defineInRange((String) s[0], (int) s[1], 1, 3600));
        b.pop();
        cardMagnetRadius = b.comment("Bloques a los que llega el Iman").defineInRange("magnet_radius", 24, 1, 64);
        cardInsightRadius = b.comment("Bloques a los que llega la Mirada de Cazador").defineInRange("insight_radius", 40, 1, 128);
        cardRepair = b.comment("Parte de la durabilidad que devuelven las Manos de Herrero").defineInRange("repair", 0.5, 0.0, 1.0);
        cardMirror = b.comment("Parte del dano que devuelve el Espejo").defineInRange("mirror", 0.4, 0.0, 5.0);
        cardPhoenix = b.comment("Parte de la vida con la que te levanta el Fenix").defineInRange("phoenix_health", 0.5, 0.05, 1.0);
        cardLesson = b.comment("Por cuanto se multiplica la experiencia de Cazador con la Leccion").defineInRange("lesson_xp", 1.5, 1.0, 10.0);
        cardBossLimit = b.comment("Cartas que se pueden usar en un combate con un jefe").defineInRange("per_boss_fight", 2, 0, 20);
        cardBossReward = b.comment("Cartas que da vencer a un jefe").defineInRange("boss_reward", 2, 0, 10);
        b.comment("Segundos desde que se usa una carta hasta poder repetir la misma, segun su rareza").push("recharge");
        int[] recharge = {15, 60, 120, 180, 300, 480, 720, 900, 1200};
        for (com.myhunterxh.card.CardRarity r : com.myhunterxh.card.CardRarity.values()) {
            cardRecharge.put(r, b.defineInRange(r.name().toLowerCase(java.util.Locale.ROOT), recharge[r.ordinal()], 0, 72000));
        }
        b.pop();
        b.pop();

        b.comment("El Continente Oscuro: la semilla, el aire, la presion de cada distrito, los sellos y las guaridas").push("expedition");
        vow = b.comment("El tercer acto empieza con un voto: hasta comer el fruto, solo la habilidad nata y tres Hatsus del Creador").define("vow", true);
        vowStrength = b.comment("Lo que se multiplica el dano de un Hatsu propio mientras dura el voto").defineInRange("vow_strength", 1.3, 1.0, 10.0);
        seedAura = b.comment("Parte del aura maxima que cuesta regar el brote").defineInRange("seed_aura", 0.15, 0.0, 1.0);
        seedSeconds = b.comment("Segundos entre un riego y otro").defineInRange("seed_seconds", 20, 0, 3600);
        fruitAura = b.comment("Parte del aura maxima que devuelve un fruto cuando ya respiras").defineInRange("fruit_aura", 0.35, 0.0, 1.0);
        fruitSeconds = b.comment("Segundos entre un fruto y otro").defineInRange("fruit_seconds", 60, 0, 3600);
        fruitRipen = b.comment("Probabilidad de que un fruto cogido vuelva a madurar en cada tick aleatorio").defineInRange("fruit_ripen", 0.12, 0.0, 1.0);
        rootDamage = b.comment("Arco de la semilla: vida maxima que quita una raiz del Corazon Escarlata").defineInRange("root_damage", 0.12, 0.0, 1.0);
        rootEvery = b.comment("Arco de la semilla: ticks entre una raiz y otra").defineInRange("root_every", 90, 40, 1200);
        islandMemory = b.comment("Porpora te recuerda: vida y dano de mas de sus enemigos y jefes por cada vez que has renacido")
                .defineInRange("island_memory", 0.10, 0.0, 5.0);
        airDamage = b.comment("Vida maxima que quita cada segundo el aire del Continente sin haber comido el fruto").defineInRange("air_damage", 0.10, 0.0, 1.0);
        pressureSeconds = ints(b, "pressure_seconds", "Segundos que tarda la presion en llenarse sin lo que la aguanta, del primer distrito al noveno",
                5, 3600, 120, 105, 95, 85, 75, 65, 60, 55, 50);
        pressureRelief = b.comment("Segundos que tarda la presion en vaciarse con la tecnica puesta").defineInRange("pressure_relief", 12, 1, 600);
        pressureDamage = b.comment("Vida maxima que quita la presion cada segundo cuando esta llena").defineInRange("pressure_damage", 0.04, 0.0, 1.0);
        pressureAura = b.comment("Aura maxima que quita la presion cada segundo cuando esta llena").defineInRange("pressure_aura", 0.05, 0.0, 1.0);
        sealSeconds = ints(b, "seal_seconds", "Segundos que hay que aguantar junto a un sello, del primer distrito al sexto", 1, 600, 10, 12, 14, 16, 18, 20);
        trialSeconds = ints(b, "trial_seconds", "Segundos que dura cada guarida: Brion, Hellbell, Ai, Pap, Zobae, Tizne, Numa y Nana", 10, 900, 70, 75, 80, 85, 95, 85, 90, 100);
        trialDamage = doubles(b, "trial_damage", "Vida maxima que quita un golpe entero de cada guarida, antes de tu defensa", 0.30, 0.34, 0.38, 0.42, 0.46, 0.44, 0.46, 0.48);
        crustSeconds = b.comment("Las Fraguas: segundos con la misma postura hasta que la ceniza se hace costra").defineInRange("crust_seconds", 14, 1, 600);
        pulseShare = b.comment("La Tierra Viva: parte de la presion que sube al moverse en un latido, y que baja al quedarse quieto").defineInRange("pulse_share", 0.34, 0.0, 1.0);
        callSeconds = b.comment("Puertas de la Segunda Muralla: segundos para contestar cada tecnica").defineInRange("call_seconds", 8, 1, 120);
        memoryReach = b.comment("A cuantos bloques se nota un recuerdo").defineInRange("memory_reach", 130, 16, 512);
        memoryJenny = b.comment("Jenny por encontrar los siete recuerdos de un distrito").defineInRange("memory_jenny", 5000, 0, 1_000_000);
        districtXp = b.comment("XP de Cazador por liberar el primer distrito; cada uno da esto por su numero").defineInRange("district_xp", 2500, 0, 1_000_000);
        districtJenny = b.comment("Jenny por liberar el primer distrito; cada uno da esto por su numero").defineInRange("district_jenny", 400, 0, 1_000_000);
        b.pop();

        b.comment("Los minerales de cada prestigio, el Equipo del Cazador y el temple").push("prestige");
        veinChance = b.comment("Probabilidad de que un trozo de mundo (16x16) tenga una veta del mineral que le toca")
                .defineInRange("vein_chance", 0.5, 0.0, 1.0);
        beltBelow = b.comment("Faja de viales: bebe cuando el aura baja de esta parte").defineInRange("belt_below", 0.20, 0.0, 1.0);
        beltAura = b.comment("Faja de viales: parte del aura maxima que devuelve un vial cargado").defineInRange("belt_aura", 0.25, 0.0, 1.0);
        beltSeconds = b.comment("Faja de viales: segundos entre un vial y otro").defineInRange("belt_seconds", 45, 1, 3600);
        forgeRepairSeconds = b.comment("Fragua de bolsillo: segundos por cada punto de durabilidad que repara").defineInRange("repair_seconds", 6, 1, 3600);
        beaconSeconds = b.comment("Baliza de eco: segundos entre un viaje y otro").defineInRange("beacon_seconds", 300, 0, 86400);
        loadoutSeconds = b.comment("Memoria de combate: segundos entre un cambio de barra y otro").defineInRange("loadout_seconds", 5, 0, 3600);
        trackerRadius = b.comment("Ojo rastreador: a cuantos bloques encuentra una presa sin estudiar").defineInRange("tracker_radius", 48, 8, 128);
        temperStep = b.comment("Temple: lo que mejora una pieza con cada grado").defineInRange("temper_step", 0.05, 0.0, 1.0);
        temperCost = b.comment("Temple: minerales que cuesta cada grado").defineInRange("temper_cost", 2, 1, 64);
        b.pop();

        b.comment("La caza: el cuerpo de la presa, los minijuegos y lo que se gana").push("hunt");
        huntGames = b.comment("Minijuegos para sacar cada parte. Con false, cada parte sale a media nota sin jugar")
                .define("minigames", true);
        huntNeedsMark = b.comment("Los animales y monstruos corrientes solo dejan su cuerpo si alguien los ha marcado antes")
                .define("common_prey_needs_mark", true);
        huntMarkLook = b.comment("Marca de caza: ticks que hay que mirar a la presa con Gyo hasta que se cierra el circulo").defineInRange("mark_look_ticks", 40, 1, 200);
        huntMarkSeconds = b.comment("Marca de caza: segundos que dura").defineInRange("mark_seconds", 600, 10, 86400);
        huntMarkMax = b.comment("Marca de caza: cuantas presas puede tener marcadas alguien a la vez").defineInRange("mark_max", 6, 1, 64);
        huntMarkHerd = b.comment("Marca de manada: a cuantos bloques de la primera se marcan las de su especie").defineInRange("mark_herd_radius", 16, 1, 64);
        huntKnifePreys = b.comment("Presas que aguanta un cuchillo de caza mientras no se tiene el Gyo. Con el, se gasta un uso por parte")
                .defineInRange("knife_preys_without_gyo", 4, 1, 100);
        huntBodySeconds = b.comment("Segundos que dura el cuerpo de una presa").defineInRange("body_seconds", 240, 10, 3600);
        huntMaxBodies = b.comment("Cuerpos que puede haber juntos (a 24 bloques). Con el sitio lleno se va el que menos vale").defineInRange("max_bodies", 12, 1, 200);
        huntSpoil = b.comment("Cuanta nota se pierde si toda la vida se le ha quitado de la forma que estropea esa parte")
                .defineInRange("spoil", 0.6, 0.0, 1.0);
        huntWeaponClean = b.comment("Parte del dano de un arma de caza que no estropea nada").defineInRange("weapon_clean", 0.6, 0.0, 1.0);
        huntSkinningSteady = b.comment("Lo que ensancha las zonas buenas el hacha con la aplicacion Despellejar")
                .defineInRange("skinning_steady", 0.2, 0.0, 1.0);
        huntStudiesPerReward = b.comment("Especies corrientes que hay que estudiar por cada punto. Las alfas y los colosos valen uno cada una")
                .defineInRange("studies_per_reward", 3, 1, 100);
        huntXp = ints(b, "part_xp", "XP de Cazador por una pieza de esa letra (de D a SS).", 0, 100000, 2, 4, 8, 16, 30, 50);
        huntJenny = ints(b, "pouch_jenny", "Jenny de una bolsa, segun la letra (de D a SS).", 0, 1000000, 20, 50, 120, 250, 500, 900);
        huntReputation = ints(b, "badge_reputation", "Reputacion por entregar una insignia, segun la letra (de D a SS).", 0, 1000, 1, 2, 4, 7, 10, 15);
        b.comment("Las seis bestias alfa de Porpora").push("alphas");
        alphaMargin = b.comment("Niveles por debajo del tuyo que tiene una alfa, sin bajar nunca del de su zona")
                .defineInRange("level_margin", 10, 0, 100);
        alphaHealth = b.comment("Vida de partida").defineInRange("health", 45.0, 1.0, 100000.0);
        alphaHealthPerLevel = b.comment("Vida por nivel").defineInRange("health_per_level", 1.05, 0.0, 1000.0);
        alphaDamage = b.comment("Golpe de partida").defineInRange("damage", 10.0, 0.0, 1000.0);
        alphaDamagePerLevel = b.comment("Golpe por nivel").defineInRange("damage_per_level", 0.14, 0.0, 100.0);
        alphaRest = b.comment("Ticks entre dos golpes (dos tercios por debajo de media vida)").defineInRange("rest_ticks", 26, 4, 400);
        alphaBackMinutes = b.comment("Minutos de juego hasta que vuelve una alfa vencida").defineInRange("back_minutes", 20, 0, 10000);
        alphaXpPerLevel = b.comment("XP de Cazador al vencer a una, por nivel suyo").defineInRange("xp_per_level", 1.5, 0.0, 1000.0);
        b.pop();
        b.comment("Lo que da cada armadura de caza entera, con las cuatro piezas en SS").push("gear");
        huntBeastDamage = b.comment("Fiera: dano de los golpes").defineInRange("beast_damage", 0.16, 0.0, 5.0);
        huntScaleKnockback = b.comment("Escama: resistencia al empuje").defineInRange("scale_knockback", 0.6, 0.0, 1.0);
        huntSilkSpeed = b.comment("Seda: velocidad").defineInRange("silk_speed", 0.16, 0.0, 5.0);
        huntSpecterAura = b.comment("Espectro: aura maxima").defineInRange("specter_aura", 0.20, 0.0, 5.0);
        huntGradeShare = doubles(b, "grade_share", "Parte de eso que da una letra (de D a SS).", 0.15, 0.30, 0.45, 0.65, 0.82, 1.0);
        b.pop();
        b.comment("Instintos de las bestias alfa").push("instincts");
        instinctEmberSeconds = b.comment("Ascua: segundos sin que el fuego te haga dano").defineInRange("ember_seconds", 8, 1, 600);
        instinctEmberRecharge = b.comment("Ascua: segundos hasta que vuelve a protegerte").defineInRange("ember_recharge", 45, 0, 3600);
        instinctTrailRadius = b.comment("Rastro: bloques a los que ves a quien tu has herido").defineInRange("trail_radius", 32, 1, 128);
        instinctClaw = b.comment("Zarpa: dano extra del primer golpe a quien no te ha visto").defineInRange("claw_bonus", 0.35, 0.0, 10.0);
        instinctShell = b.comment("Caparazon: parte del dano de un proyectil que paras agachado").defineInRange("shell_guard", 0.4, 0.0, 1.0);
        instinctTremorRadius = b.comment("Temblor: bloques a los que notas lo que se mueve, agachado").defineInRange("tremor_radius", 20, 1, 64);
        b.pop();
        b.pop();

        b.comment("Jefes de Greed Island y Porpora: aura, ritmo y avisos").push("boss_fight");
        bossCues = b.comment("Pinta en el suelo donde va a caer cada golpe de un jefe")
                .define("ground_cues", true);
        bossWindup = b.comment("Cuanto duran los avisos: 1.0 = normal, mas alto = mas tiempo para esquivar")
                .defineInRange("windup_multiplier", 1.0, 0.5, 3.0);
        bossThinkTicks = b.comment("Ticks que un jefe se lo piensa entre dos ataques (menos en fases altas y en Porpora)")
                .defineInRange("think_ticks", 24, 4, 200);
        bossMinLevel = b.comment("Nivel minimo de un jefe; si el tuyo es mayor, usa el tuyo")
                .defineInRange("min_level", 20, 20, 100);
        bossGuard = b.comment("Parte del dano que para su aura mientras pelea")
                .defineInRange("aura_guard", 0.80, 0.0, 0.99);
        bossOpenGuard = b.comment("Parte del dano que para justo despues de fallar o acabar un ataque")
                .defineInRange("open_guard", 0.70, 0.0, 0.99);
        bossStaggerGuard = b.comment("Parte del dano que para aturdido")
                .defineInRange("stagger_guard", 0.50, 0.0, 0.99);
        b.pop();

        b.comment("El clan que funda quien juega (el linaje va en «clan»).").push("own_clan");
        clanRebirths = b.comment("Veces que hay que haber renacido para fundarlo.").defineInRange("rebirths", 0, 0, 100);
        clanCost = b.comment("Jenny que cuesta fundarlo.").defineInRange("cost", 4_000, 0, 100_000_000);
        huntmasterPays = ints(b, "huntmaster_pays", "Lo que paga Mauro por una pieza de caza, segun la letra (de D a SS).", 0, 1000000, 8, 25, 70, 200, 500, 1200);
        huntmasterLodge = b.comment("Lo que sube ese precio con cada nivel del Pabellon de Caza.").defineInRange("huntmaster_per_lodge", 0.15, 0.0, 10.0);
        huntmasterDay = b.comment("Piezas que compra Mauro en un dia del clan.").defineInRange("huntmaster_per_day", 20, 0, 10000);
        escortShareLeast = b.comment("Quien va contigo: parte de lo que pegas tu que pega, sin entrenar.").defineInRange("escort_share_least", 0.10, 0.0, 1.0);
        escortShareMost = b.comment("La misma parte con los seis atributos a 100.").defineInRange("escort_share_most", 0.25, 0.0, 1.0);
        escortBlowsLeast = b.comment("Golpes que aguanta sin entrenar.").defineInRange("escort_blows_least", 8, 1, 1000);
        escortBlowsMost = b.comment("Golpes que aguanta con los seis atributos a 100.").defineInRange("escort_blows_most", 20, 1, 1000);
        escortKnack = b.comment("Ticks entre una vez y otra que hace lo suyo, segun su tipo.").defineInRange("escort_knack", 240, 20, 72000);
        escortAura = b.comment("Parte del aura maxima que devuelve alguien Especialista.").defineInRange("escort_aura", 0.05, 0.0, 1.0);
        escortRest = b.comment("Segundos sin pelear que tarda en recuperarse de un golpe.").defineInRange("escort_rest", 2, 1, 3600);
        escortHurtDays = b.comment("Dias del clan que descansa si no puede mas.").defineInRange("escort_hurt_days", 1, 0, 100);
        escortLearnFoes = b.comment("Enemigos que tienen que caer a su lado para que suba un punto.").defineInRange("escort_learn_foes", 12, 1, 100000);
        escortLearnDaily = b.comment("Puntos que puede subir asi en un dia del clan.").defineInRange("escort_learn_daily", 3, 0, 100);
        clanGoods = b.comment("Multiplica lo que producen los oficios.").defineInRange("goods_mult", 1.0, 0.0, 100.0);
        clanPay = b.comment("Multiplica los Jenny de encargos y expediciones.").defineInRange("pay_mult", 1.0, 0.0, 100.0);
        clanBuildRate = b.comment("Bloques por segundo que pone un constructor normal.").defineInRange("build_rate", 2.0, 0.1, 1000.0);
        b.pop();

        b.comment("Fundirse con una bestia de Nen").push("fusion");
        fusionSeconds = b.comment("Segundos que dura con poca armonia.").defineInRange("seconds", 30, 1, 3600);
        fusionLongSeconds = b.comment("Segundos que dura desde «third_harmony».").defineInRange("long_seconds", 60, 1, 3600);
        fusionWait = b.comment("Segundos de espera al separarse.").defineInRange("wait_seconds", 300, 0, 86400);
        fusionHarmony = b.comment("Armonia que hace falta para fundirse.").defineInRange("harmony", 40, 0, 100);
        fusionPowerHarmony = b.comment("Armonia que abre el poder de la pareja.").defineInRange("power_harmony", 60, 0, 100);
        fusionThirdHarmony = b.comment("Armonia que abre el tercer ataque y la fusion larga.").defineInRange("third_harmony", 80, 0, 100);
        fusionFinishHarmony = b.comment("Armonia que abre el remate.").defineInRange("finish_harmony", 100, 0, 100);
        fusionDamage = b.comment("Multiplica todo el dano de la fusion.").defineInRange("damage", 1.35, 0.0, 100.0);
        fusionRest = b.comment("Multiplica todas las recargas de la fusion.").defineInRange("recharge", 1.0, 0.0, 100.0);
        fusionBossShare = b.comment("Parte de lo que dura contra un jefe lo que para, mueve de sitio, desarma o deja un estado.").defineInRange("boss_share", 0.33, 0.0, 1.0);
        fusionSeparateHealth = b.comment("Parte de la vida con la que se sigue si te tumban fundido.").defineInRange("separate_health", 0.25, 0.0, 1.0);
        fusionCut = b.comment("Rafaga: parte de tu vida que tiene que quitar un golpe para cortarla.").defineInRange("rush_cut", 0.10, 0.0, 1.0);
        fusionRushWind = b.comment("Rafaga: ticks de arranque.").defineInRange("rush_windup_ticks", 10, 0, 200);
        fusionRushTicks = b.comment("Rafaga: ticks de golpes.").defineInRange("rush_ticks", 30, 2, 400);
        fusionRushRest = b.comment("Rafaga: segundos de recarga.").defineInRange("rush_seconds", 5.0, 0.0, 600.0);
        fusionClashTicks = b.comment("Choque de rafagas: ticks que dura.").defineInRange("clash_ticks", 60, 10, 600);
        fusionClashBeat = b.comment("Choque de rafagas: ticks entre dos compases.").defineInRange("clash_beat_ticks", 12, 6, 100);
        fusionClashBoss = b.comment("Choque de rafagas: compases que acierta un jefe.").defineInRange("clash_boss_beats", 3, 0, 100);
        fusionStopTicks = b.comment("Remate del Pegaso: ticks que se para el tiempo.").defineInRange("stop_ticks", 60, 1, 600);
        fusionStopCap = b.comment("Remate del Pegaso: parte de la vida que puede quitar como mucho lo pegado con el tiempo parado.").defineInRange("stop_cap", 0.30, 0.0, 1.0);
        fusionRewindTicks = b.comment("Un paso atras: ticks que se vuelve.").defineInRange("rewind_ticks", 60, 1, 600);
        fusionAilmentTicks = b.comment("Ticks que duran los estados que dejan sus ataques.").defineInRange("ailment_ticks", 160, 1, 6000);
        fusionExposed = b.comment("Al descubierto: cuanto mas duele todo por cada nivel.").defineInRange("exposed", 0.15, 0.0, 10.0);
        b.pop();

        b.comment("El Sin Nombre: los ecos, la ceniza y la Fila de jefes").push("nameless");
        namelessRebirths = b.comment("Veces que hay que haber renacido para que el Primero de la Brujula sin Norte.").defineInRange("rebirths", 3, 0, 100);
        namelessLevel = b.comment("Nivel que hace falta para entrar.").defineInRange("min_level", 100, 1, 100);
        echoHealth = b.comment("Vida de un eco corriente en la llegada.").defineInRange("echo_health", 40.0, 1.0, 1000.0);
        echoAttack = b.comment("Golpe de un eco corriente en la llegada.").defineInRange("echo_attack", 8.0, 0.0, 1000.0);
        echoHealthGrowth = b.comment("Vida de mas por cada hondura (0.11 = +11 %).").defineInRange("echo_health_per_depth", 0.11, 0.0, 10.0);
        echoAttackGrowth = b.comment("Golpe de mas por cada hondura.").defineInRange("echo_attack_per_depth", 0.05, 0.0, 10.0);
        echoAttackCap = b.comment("Hondura desde la que su golpe deja de crecer.").defineInRange("echo_attack_cap", 30, 0, 10000);
        echoFury = b.comment("Parte que le queda a un eco de la furia con la que pegan mas los de su tipo (0.5 = la mitad).").defineInRange("echo_fury", 0.5, 0.0, 10.0);
        riftAlphaHealth = b.comment("Grieta de caceria: vida de mas de la alfa por cada hondura.").defineInRange("rift_alpha_health_per_depth", 0.10, 0.0, 10.0);
        riftAlphaAttack = b.comment("Grieta de caceria: golpe de mas de la alfa por cada hondura.").defineInRange("rift_alpha_attack_per_depth", 0.02, 0.0, 10.0);
        riftBossHealth = b.comment("Grieta del recuerdo: vida de mas del jefe por cada hondura.").defineInRange("rift_boss_health_per_depth", 0.10, 0.0, 10.0);
        riftBossAttack = b.comment("Grieta del recuerdo: golpe de mas del jefe por cada hondura.").defineInRange("rift_boss_attack_per_depth", 0.03, 0.0, 10.0);
        echoSeconds = b.comment("Segundos, de media, entre un grupo de ecos y otro.").defineInRange("echo_seconds", 24, 1, 3600);
        echoMost = b.comment("Ecos que puede haber a la vez cerca de un jugador.").defineInRange("echo_most", 8, 0, 100);
        ashMult = b.comment("Multiplica toda la ceniza que se gana.").defineInRange("ash_mult", 1.0, 0.0, 100.0);
        b.comment("La Fila: los siete jefes seguidos").push("row");
        rowAsh = b.comment("Ceniza por cada jefe.").defineInRange("ash", 18, 0, 100000);
        rowMedal = b.comment("Ceniza por mejorar de medalla, por cada escalon.").defineInRange("medal_ash", 40, 0, 100000);
        rowRest = b.comment("Parte de la vida que se recupera entre dos jefes.").defineInRange("rest", 0.34, 0.0, 1.0);
        rowHealth = b.comment("Vida de los jefes, comparada con la de su carta a maximo poder.").defineInRange("health", 0.80, 0.01, 100.0);
        rowAttack = b.comment("Golpe de los jefes, comparado con el de su carta a maximo poder.").defineInRange("attack", 1.0, 0.0, 100.0);
        rowClimb = b.comment("Sin fin: lo que crece cada jefe sobre el anterior.").defineInRange("climb", 0.12, 0.0, 10.0);
        rowGoldSeconds = b.comment("Segundos para el oro.").defineInRange("gold_seconds", 480, 1, 100000);
        rowSilverSeconds = b.comment("Segundos para la plata.").defineInRange("silver_seconds", 720, 1, 100000);
        b.pop();
        b.pop();

        b.comment("Efectos 3D (GeckoLib) — opcionales. Con false solo se ven las particulas vanilla (modo purista).")
                .push("visuals_3d");
        enable3dModels = b.comment("Interruptor MAESTRO de los efectos 3D (auras, orbe de carga...).")
                .define("enable_3d_models", true);
        enable3dAura = b.comment("Aura de llama 3D del jugador (Ten/Ken/Ryu/Ren).")
                .define("enable_3d_aura", true);
        enable3dChargeOrb = b.comment("Orbe de aura 3D que crece en la mano al cargar/canalizar.")
                .define("enable_3d_charge_orb", true);
        castAnimations = b.comment("El cuerpo adopta una postura al cargar y lanzar tecnicas (tercera y primera persona).")
                .define("cast_animations", true);
        singleRowHearts = b.comment("Con mas de diez corazones, una sola fila que cambia de color cada diez.")
                .define("single_row_hearts", true);
        storyCalls = b.comment("Quien te habla en la historia sale en 3D a la derecha y, si no esta contigo, te llama. Si no, por el chat.")
                .define("story_calls", true);
        fusionScreen = b.comment("Efectos de pantalla de la fusion: el mundo en gris con el tiempo parado, la imagen que ondula y el aire que se dobla.")
                .define("fusion_screen_effects", true);
        b.pop();
    }

    /** Lo que vale el dial {@code i} de una habilidad nata en ese nivel. */
    public double innateDial(com.myhunterxh.nen.innate.InnateAbility ability, int i, int level) {
        ModConfigSpec.DoubleValue[] v = innateDials.get(ability.id() + i);
        return Math.max(0.0, v[0].get() + level * v[1].get());
    }

    /** Un número por posición: {@code name_1}, {@code name_2}... */
    private static ModConfigSpec.IntValue[] ints(ModConfigSpec.Builder b, String name, String comment, int min, int max, int... values) {
        ModConfigSpec.IntValue[] out = new ModConfigSpec.IntValue[values.length];
        for (int i = 0; i < values.length; i++) {
            if (i == 0) b.comment(comment);
            out[i] = b.defineInRange(name + "_" + (i + 1), values[i], min, max);
        }
        return out;
    }

    private static ModConfigSpec.DoubleValue[] doubles(ModConfigSpec.Builder b, String name, String comment, double... values) {
        ModConfigSpec.DoubleValue[] out = new ModConfigSpec.DoubleValue[values.length];
        for (int i = 0; i < values.length; i++) {
            if (i == 0) b.comment(comment);
            out[i] = b.defineInRange(name + "_" + (i + 1), values[i], 0.0, 100.0);
        }
        return out;
    }
}
