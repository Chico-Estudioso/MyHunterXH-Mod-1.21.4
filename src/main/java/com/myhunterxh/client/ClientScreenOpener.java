package com.myhunterxh.client;

import com.myhunterxh.client.screen.ExamQuizScreen;
import com.myhunterxh.client.screen.HunterCardScreen;
import com.myhunterxh.client.screen.MafiaMissionScreen;
import com.myhunterxh.client.screen.MissionBoardScreen;
import com.myhunterxh.client.screen.NenGuideScreen;
import com.myhunterxh.client.screen.NenRevealScreen;
import com.myhunterxh.client.screen.ShopScreen;
import com.myhunterxh.client.screen.TrainingScreen;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.exam.QuestionBank;
import com.myhunterxh.nen.NenType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Punto de entrada de cliente para abrir las pantallas del mod. Aislado en el paquete
 * cliente para que el codigo comun no cargue clases de cliente en el servidor dedicado.
 */
public final class ClientScreenOpener {

    private ClientScreenOpener() {}

    public static void openReveal(NenType type) {
        Minecraft.getInstance().setScreen(new NenRevealScreen(type));
    }

    /** Abre el libro guia del Nen (GUI propia). */
    public static void openGuide(NenType type) {
        Minecraft.getInstance().setScreen(new NenGuideScreen(type));
    }

    /** Abre el menu de entrenamiento del mentor con el id de entidad indicado. */
    public static void openTraining(int mentorId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(mentorId);
        if (entity instanceof NenMentor mentor) {
            mc.setScreen(new TrainingScreen(mentor));
        }
    }

    /** Abre la pantalla del tablón de misiones. */
    public static void openMissionBoard() {
        openContract(new MissionBoardScreen());
    }

    /** Tras cada botón el servidor vuelve a pedir la pantalla: si ya está abierta, se pone al día sola y no se cierra. */
    private static void openContract(net.minecraft.client.gui.screens.Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null || mc.screen.getClass() != screen.getClass()) mc.setScreen(screen);
    }

    /** Abre la pantalla de trabajos del Jefe Mafioso. */
    public static void openMafiaMission() {
        openContract(new MafiaMissionScreen());
    }

    /** Abre una pregunta de la historia, con quien habla en 3D. */
    public static void openStoryChoice(com.myhunterxh.network.OpenStoryChoicePacket question) {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.StoryChoiceScreen(question));
    }

    /** El renacer: primero lo que se va y después la elección de habilidad nata. */
    public static void openReborn(com.myhunterxh.network.RebornPacket lost) {
        Minecraft.getInstance().setScreen(lost.hexagon().length == 0 ? new com.myhunterxh.client.screen.InnateCreatorScreen()
                : new com.myhunterxh.client.screen.ZeroScreen(lost));
    }

    /** Abre el mapa de la isla de Pórpora. */
    public static void openIslandMap(com.myhunterxh.network.OpenIslandMapPacket data) {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.IslandMapScreen(data));
    }

    /** Abre el mapa del Continente. */
    public static void openContinentMap(com.myhunterxh.network.OpenContinentMapPacket data) {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.ContinentMapScreen(data));
    }

    /** Abre el despiece de una presa. */
    public static void openHarvest(com.myhunterxh.network.OpenHarvestPacket data) {
        if (com.myhunterxh.hunt.PreyBook.byId(data.prey()) != null) Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.HarvestScreen(data));
    }

    /** Cómo ha salido la parte que se acaba de jugar. */
    public static void harvestResult(com.myhunterxh.network.HarvestResultPacket result) {
        if (Minecraft.getInstance().screen instanceof com.myhunterxh.client.screen.HarvestScreen screen) screen.result(result);
    }

    /** Abre el cuaderno de caza. */
    public static void openHuntBook() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.HuntBookScreen());
    }

    /** Abre la ofrenda al Primero. */
    public static void openOffering() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.OfferingScreen());
    }

    /** Lo que manda el servidor de tu clan: abrirlo, ponerlo al día, fundarlo o quitar la pantalla de en medio. */
    public static void clan(com.myhunterxh.network.ClanViewPacket data) {
        Minecraft mc = Minecraft.getInstance();
        switch (data.mode()) {
            case OPEN -> mc.setScreen(data.focus().equals(com.myhunterxh.company.Huntmaster.FOCUS)
                    ? new com.myhunterxh.client.screen.HuntmasterScreen(com.myhunterxh.company.Clan.load(data.clan())) : new com.myhunterxh.client.screen.ClanScreen(com.myhunterxh.company.Clan.load(data.clan()), data.focus()));
            case FOUND -> mc.setScreen(new com.myhunterxh.client.screen.ClanNameScreen(data.at(), data.note()));
            case SHUT -> mc.setScreen(null);
            case REFRESH -> {
                if (mc.screen instanceof com.myhunterxh.client.screen.ClanScreen open) open.update(com.myhunterxh.company.Clan.load(data.clan()), data.note());
                else if (mc.screen instanceof com.myhunterxh.client.screen.ClanFlagScreen open && open.follows()) open.update(com.myhunterxh.company.Clan.load(data.clan()), data.note());
                else if (mc.screen instanceof com.myhunterxh.client.screen.HuntmasterScreen open) open.update(com.myhunterxh.company.Clan.load(data.clan()), data.note());
                else if (mc.player != null && !data.note().getString().isEmpty()) mc.player.displayClientMessage(data.note(), true);
            }
        }
    }

    /** El mostrador del Coliseo. */
    public static void openColiseum() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.ColiseumScreen());
    }

    /** Abre la forja de caza. */
    public static void openForge() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.ForgeScreen());
    }

    /** Abre la pantalla detallada de la Tarjeta de Cazador. */
    public static void openHunterCard() {
        Minecraft.getInstance().setScreen(new HunterCardScreen());
    }

    /** Abre la pantalla de Logros de Nen. */
    public static void openAchievements() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.AchievementsScreen());
    }

    /** Abre la GUI del Gacha de Nen. */
    public static void openGacha() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.GachaScreen());
    }

    /** Abre la pantalla de eleccion de rol (trabajo extra). */
    public static void openRoleSelect() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.RoleSelectScreen());
    }

    /** Abre la pantalla del Ordenador de Cazador (contratos). */
    public static void openHunterComputer() {
        openContract(new com.myhunterxh.client.screen.HunterComputerScreen());
    }

    /** Abre el Libro de cartas. */
    public static void openCardBook() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.CardBookScreen());
    }

    /** Abre la interfaz de creación de personaje (test, clan, resumen). */
    public static void openCharacterCreation() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.CharacterCreationScreen());
    }

    /** Abre la pantalla de tienda del NPC indicado. */
    public static void openShop(String vendorId) {
        Minecraft.getInstance().setScreen(new ShopScreen(vendorId));
    }

    /** La Brújula sin Norte o, entre dos jefes de la Fila, los favores. Si ya está abierta, se queda como está. */
    public static void openNameless(String which) {
        if (which.equals("compass")) Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.NamelessScreen());
        else if (which.equals("favor")) Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.FavorScreen());
    }

    /** Abre la GUI del Banco de Jenny (cajero). */
    public static void openBank() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.BankScreen());
    }

    /** Abre la interfaz de la Mesa de Alquimia (Ciencia Quimera). */
    /** Quien guarda un sitio grande. */
    public static void openGround(com.myhunterxh.network.OpenGroundPacket said) { Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.GroundScreen(said)); }

    public static void openAlchemyTable() {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.AlchemyTableScreen());
    }

    /** Abre el Teléfono de Cazador con contactos desbloqueados, de jugador y bestiario. */
    public static void openPhone(String unlockedContacts, String playerContacts, String bestiary, String story) {
        Minecraft.getInstance().setScreen(new com.myhunterxh.client.screen.HunterPhoneScreen(
                unlockedContacts, playerContacts, bestiary, story));
    }

    /** Abre el test resolviendo los indices del banco a sus preguntas. */
    public static void openQuiz(List<Integer> questionIds) {
        List<QuestionBank.Question> questions = new ArrayList<>(questionIds.size());
        for (int id : questionIds) {
            if (id >= 0 && id < QuestionBank.size()) {
                questions.add(QuestionBank.get(id));
            }
        }
        Minecraft.getInstance().setScreen(new ExamQuizScreen(questionIds, questions));
    }
}
