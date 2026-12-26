package com.myhunterxh.network;

import com.myhunterxh.MyHunterXH;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registro de todos los payloads de red del mod. */
public final class NenPacketHandler {

    private static final String PROTOCOL_VERSION = "1";

    private NenPacketHandler() {}

    public static void register(final RegisterPayloadHandlersEvent event) {
        Wire registrar = new Wire(event.registrar(MyHunterXH.MOD_ID).versioned(PROTOCOL_VERSION));

        registrar.playToClient(
                SyncNenDataPacket.TYPE,
                SyncNenDataPacket.CODEC,
                SyncNenDataPacket::handleClient);

        registrar.playToClient(ClanViewPacket.TYPE, ClanViewPacket.CODEC, ClanViewPacket::handleClient);
        registrar.playToServer(ClanActionPacket.TYPE, ClanActionPacket.CODEC, ClanActionPacket::handleServer);
        registrar.playToClient(HuntSyncPacket.TYPE, HuntSyncPacket.CODEC, HuntSyncPacket::handleClient);
        registrar.playToClient(OpenHarvestPacket.TYPE, OpenHarvestPacket.CODEC, OpenHarvestPacket::handleClient);
        registrar.playToClient(HarvestResultPacket.TYPE, HarvestResultPacket.CODEC, HarvestResultPacket::handleClient);
        registrar.playToServer(HarvestPartPacket.TYPE, HarvestPartPacket.CODEC, HarvestPartPacket::handleServer);
        registrar.playToClient(PrestigeSyncPacket.TYPE, PrestigeSyncPacket.CODEC, PrestigeSyncPacket::handleClient);
        registrar.playToClient(ExpeditionSyncPacket.TYPE, ExpeditionSyncPacket.CODEC, ExpeditionSyncPacket::handleClient);
        registrar.playToClient(NamelessSyncPacket.TYPE, NamelessSyncPacket.CODEC, NamelessSyncPacket::handleClient);
        registrar.playToClient(FusionSyncPacket.TYPE, FusionSyncPacket.CODEC, FusionSyncPacket::handleClient);
        registrar.playToClient(FusionFxPacket.TYPE, FusionFxPacket.CODEC, FusionFxPacket::handleClient);
        registrar.playToServer(FusionActionPacket.TYPE, FusionActionPacket.CODEC, FusionActionPacket::handleServer);
        registrar.playToClient(AuraLookPacket.TYPE, AuraLookPacket.CODEC, AuraLookPacket::handleClient);
        registrar.playToClient(RobeLookPacket.TYPE, RobeLookPacket.CODEC, RobeLookPacket::handleClient);
        registrar.playToServer(SaveRobePacket.TYPE, SaveRobePacket.CODEC, SaveRobePacket::handleServer);
        registrar.playToServer(NamelessActionPacket.TYPE, NamelessActionPacket.CODEC, NamelessActionPacket::handleServer);
        registrar.playToClient(PressurePacket.TYPE, PressurePacket.CODEC, PressurePacket::handleClient);
        registrar.playToClient(OpenContinentMapPacket.TYPE, OpenContinentMapPacket.CODEC, OpenContinentMapPacket::handleClient);
        registrar.playToServer(ContinentMapActionPacket.TYPE, ContinentMapActionPacket.CODEC, ContinentMapActionPacket::handleServer);
        registrar.playToClient(OpenColiseumPacket.TYPE, OpenColiseumPacket.CODEC, OpenColiseumPacket::handleClient);
        registrar.playToClient(OpenOfferingPacket.TYPE, OpenOfferingPacket.CODEC, OpenOfferingPacket::handleClient);
        registrar.playToClient(TrackerPacket.TYPE, TrackerPacket.CODEC, TrackerPacket::handleClient);
        registrar.playToServer(PrestigeActionPacket.TYPE, PrestigeActionPacket.CODEC, PrestigeActionPacket::handleServer);
        registrar.playToServer(HuntActionPacket.TYPE, HuntActionPacket.CODEC, HuntActionPacket::handleServer);
        registrar.playToClient(ReactionPacket.TYPE, ReactionPacket.CODEC, ReactionPacket::handleClient);
        registrar.playToClient(HeraldPacket.TYPE, HeraldPacket.CODEC, HeraldPacket::handleClient);
        registrar.playToClient(BossCuePacket.TYPE, BossCuePacket.CODEC, BossCuePacket::handleClient);
        registrar.playToClient(ClashPacket.TYPE, ClashPacket.CODEC, ClashPacket::handleClient);
        registrar.playToClient(PreyMarkPacket.TYPE, PreyMarkPacket.CODEC, PreyMarkPacket::handleClient);
        registrar.playToClient(HappeningPacket.TYPE, HappeningPacket.CODEC, HappeningPacket::handleClient);
        registrar.playToClient(OpenGroundPacket.TYPE, OpenGroundPacket.CODEC, OpenGroundPacket::handleClient);
        registrar.playToServer(GroundActionPacket.TYPE, GroundActionPacket.CODEC, GroundActionPacket::handleServer);
        registrar.playToClient(GroupAuraPacket.TYPE, GroupAuraPacket.CODEC, GroupAuraPacket::handleClient);
        registrar.playToClient(PartyPacket.TYPE, PartyPacket.CODEC, PartyPacket::handleClient);
        registrar.playToServer(ClashBeatPacket.TYPE, ClashBeatPacket.CODEC, ClashBeatPacket::handleServer);
        registrar.playToClient(PrickPacket.TYPE, PrickPacket.CODEC, PrickPacket::handleClient);
        registrar.playToClient(SpeechPacket.TYPE, SpeechPacket.CODEC, SpeechPacket::handleClient);
        registrar.playToClient(SpeechLogPacket.TYPE, SpeechLogPacket.CODEC, SpeechLogPacket::handleClient);
        registrar.playToClient(WatchersPacket.TYPE, WatchersPacket.CODEC, WatchersPacket::handleClient);
        registrar.playToClient(WindPacket.TYPE, WindPacket.CODEC, WindPacket::handleClient);
        registrar.playToClient(RebornPacket.TYPE, RebornPacket.CODEC, RebornPacket::handleClient);
        registrar.playToServer(InnateChoicePacket.TYPE, InnateChoicePacket.CODEC, InnateChoicePacket::handleServer);
        registrar.playToServer(InnateUsePacket.TYPE, InnateUsePacket.CODEC, InnateUsePacket::handleServer);
        registrar.playToClient(OpenIslandMapPacket.TYPE, OpenIslandMapPacket.CODEC, OpenIslandMapPacket::handleClient);
        registrar.playToServer(IslandMapActionPacket.TYPE, IslandMapActionPacket.CODEC, IslandMapActionPacket::handleServer);

        registrar.playToServer(
                NenTechniquePacket.TYPE,
                NenTechniquePacket.CODEC,
                NenTechniquePacket::handleServer);

        registrar.playToClient(
                OpenCardBookPacket.TYPE,
                OpenCardBookPacket.CODEC,
                OpenCardBookPacket::handleClient);

        registrar.playToServer(
                UseCardPacket.TYPE,
                UseCardPacket.CODEC,
                UseCardPacket::handleServer);

        registrar.playToClient(
                OpenExamQuizPacket.TYPE,
                OpenExamQuizPacket.CODEC,
                OpenExamQuizPacket::handleClient);

        registrar.playToClient(
                OpenNenRevealPacket.TYPE,
                OpenNenRevealPacket.CODEC,
                OpenNenRevealPacket::handleClient);

        registrar.playToServer(
                SubmitExamAnswersPacket.TYPE,
                SubmitExamAnswersPacket.CODEC,
                SubmitExamAnswersPacket::handleServer);

        registrar.playToClient(
                OpenTrainingPacket.TYPE,
                OpenTrainingPacket.CODEC,
                OpenTrainingPacket::handleClient);

        registrar.playToServer(
                ActivateHatsuPacket.TYPE,
                ActivateHatsuPacket.CODEC,
                ActivateHatsuPacket::handleServer);

        registrar.playToServer(
                SetLoadoutPacket.TYPE,
                SetLoadoutPacket.CODEC,
                SetLoadoutPacket::handleServer);

        registrar.playToServer(
                ChargedHatsuPacket.TYPE,
                ChargedHatsuPacket.CODEC,
                ChargedHatsuPacket::handleServer);

        registrar.playToServer(
                StartCastPacket.TYPE,
                StartCastPacket.CODEC,
                StartCastPacket::handleServer);

        registrar.playToServer(
                StopCastPacket.TYPE,
                StopCastPacket.CODEC,
                StopCastPacket::handleServer);

        registrar.playToServer(
                ActivateMauPacket.TYPE,
                ActivateMauPacket.CODEC,
                ActivateMauPacket::handleServer);

        registrar.playToServer(
                SelectMauPacket.TYPE,
                SelectMauPacket.CODEC,
                SelectMauPacket::handleServer);
        registrar.playToServer(SpeechNextPacket.TYPE, SpeechNextPacket.CODEC, SpeechNextPacket::handleServer);
        registrar.playToServer(QuickUsePacket.TYPE, QuickUsePacket.CODEC, QuickUsePacket::handleServer);

        registrar.playToServer(
                CraftAlchemyPacket.TYPE,
                CraftAlchemyPacket.CODEC,
                CraftAlchemyPacket::handleServer);

        registrar.playToClient(
                OpenGachaPacket.TYPE,
                OpenGachaPacket.CODEC,
                OpenGachaPacket::handleClient);
        registrar.playToServer(
                GachaRollPacket.TYPE,
                GachaRollPacket.CODEC,
                GachaRollPacket::handleServer);
        registrar.playToClient(
                GachaResultPacket.TYPE,
                GachaResultPacket.CODEC,
                GachaResultPacket::handleClient);

        // Técnicas de dos toques: aviso de "preparada" para el HUD.
        registrar.playToClient(
                HatsuArmedPacket.TYPE,
                HatsuArmedPacket.CODEC,
                HatsuArmedPacket::handleClient);

        registrar.playToServer(
                SelectShuAppPacket.TYPE,
                SelectShuAppPacket.CODEC,
                SelectShuAppPacket::handleServer);

        registrar.playToServer(
                SaveCustomHatsuPacket.TYPE,
                SaveCustomHatsuPacket.CODEC,
                SaveCustomHatsuPacket::handleServer);

        registrar.playToClient(
                SyncCustomHatsusPacket.TYPE,
                SyncCustomHatsusPacket.CODEC,
                SyncCustomHatsusPacket::handleClient);

        registrar.playToClient(
                OpenMissionBoardPacket.TYPE,
                OpenMissionBoardPacket.CODEC,
                OpenMissionBoardPacket::handleClient);

        registrar.playToClient(
                OpenAlchemyTablePacket.TYPE,
                OpenAlchemyTablePacket.CODEC,
                OpenAlchemyTablePacket::handleClient);

        registrar.playToServer(
                MissionActionPacket.TYPE,
                MissionActionPacket.CODEC,
                MissionActionPacket::handleServer);

        registrar.playToServer(
                StoryChoicePacket.TYPE,
                StoryChoicePacket.CODEC,
                StoryChoicePacket::handleServer);

        registrar.playToClient(
                OpenShopPacket.TYPE,
                OpenShopPacket.CODEC,
                OpenShopPacket::handleClient);

        registrar.playToServer(
                BuyItemPacket.TYPE,
                BuyItemPacket.CODEC,
                BuyItemPacket::handleServer);

        registrar.playToClient(
                OpenMafiaMissionPacket.TYPE,
                OpenMafiaMissionPacket.CODEC,
                OpenMafiaMissionPacket::handleClient);

        registrar.playToServer(
                MafiaActionPacket.TYPE,
                MafiaActionPacket.CODEC,
                MafiaActionPacket::handleServer);

        registrar.playToServer(
                SelectRolePacket.TYPE,
                SelectRolePacket.CODEC,
                SelectRolePacket::handleServer);

        registrar.playToClient(
                OpenHunterComputerPacket.TYPE,
                OpenHunterComputerPacket.CODEC,
                OpenHunterComputerPacket::handleClient);

        registrar.playToServer(
                HunterComputerActionPacket.TYPE,
                HunterComputerActionPacket.CODEC,
                HunterComputerActionPacket::handleServer);

        registrar.playToClient(
                OpenCharacterCreationPacket.TYPE,
                OpenCharacterCreationPacket.CODEC,
                OpenCharacterCreationPacket::handleClient);

        registrar.playToServer(
                SubmitCharacterPacket.TYPE,
                SubmitCharacterPacket.CODEC,
                SubmitCharacterPacket::handleServer);

        registrar.playToServer(
                NenBeastPacket.TYPE,
                NenBeastPacket.CODEC,
                NenBeastPacket::handleServer);

        registrar.playToClient(
                OpenBankPacket.TYPE,
                OpenBankPacket.CODEC,
                OpenBankPacket::handleClient);

        registrar.playToServer(
                BankActionPacket.TYPE,
                BankActionPacket.CODEC,
                BankActionPacket::handleServer);

        registrar.playToServer(
                SellItemPacket.TYPE,
                SellItemPacket.CODEC,
                SellItemPacket::handleServer);

        // --- Rework de aprendizaje de Hatsus (Hatsus-paraguas) ---
        registrar.playToServer(
                MentorActionPacket.TYPE,
                MentorActionPacket.CODEC,
                MentorActionPacket::handleServer);

        registrar.playToClient(
                EpicUnlockPacket.TYPE,
                EpicUnlockPacket.CODEC,
                EpicUnlockPacket::handleClient);

        registrar.playToServer(
                LearnUmbrellaNodePacket.TYPE,
                LearnUmbrellaNodePacket.CODEC,
                LearnUmbrellaNodePacket::handleServer);

        registrar.playToServer(
                BuyUpgradePacket.TYPE,
                BuyUpgradePacket.CODEC,
                BuyUpgradePacket::handleServer);

        // --- Teléfono de Cazador (Fase 10.4) ---
        registrar.playToClient(
                OpenHunterPhonePacket.TYPE,
                OpenHunterPhonePacket.CODEC,
                OpenHunterPhonePacket::handleClient);

        registrar.playToServer(
                PhoneActionPacket.TYPE,
                PhoneActionPacket.CODEC,
                PhoneActionPacket::handleServer);

        // Atributos del Cazador: repartir puntos y esquivar; fichas de rivales.
        registrar.playToServer(
                AttributeActionPacket.TYPE,
                AttributeActionPacket.CODEC,
                AttributeActionPacket::handleServer);
        registrar.playToClient(
                RivalSheetsPacket.TYPE,
                RivalSheetsPacket.CODEC,
                RivalSheetsPacket::handleClient);

        // Postura del cuerpo al cargar, sostener y soltar energía.
        registrar.playToServer(
                StartChargePacket.TYPE,
                StartChargePacket.CODEC,
                StartChargePacket::handleServer);
        registrar.playToClient(
                CastPosePacket.TYPE,
                CastPosePacket.CODEC,
                CastPosePacket::handleClient);

        // Preguntas de la historia (arco 2).
        registrar.playToClient(
                OpenStoryChoicePacket.TYPE,
                OpenStoryChoicePacket.CODEC,
                OpenStoryChoicePacket::handleClient);
        registrar.playToServer(
                StoryAnswerPacket.TYPE,
                StoryAnswerPacket.CODEC,
                StoryAnswerPacket::handleServer);

        registrar.playToClient(
                GpsTargetPacket.TYPE,
                GpsTargetPacket.CODEC,
                GpsTargetPacket::handleClient);
    }
}
