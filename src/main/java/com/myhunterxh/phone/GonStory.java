package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryGuide;
import com.myhunterxh.story.underworld.UnderworldChapter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Llamar a Gon. Contesta según por dónde vayas: te pasa el número de tu primer instructor, luego el de un segundo y, cuando estás
 * preparado, el de Netero. Lo que toca en cada momento lo dice {@link StoryGuide}.
 */
public final class GonStory {

    private GonStory() {}

    /** Nivel con el que te pasa el número de Netero. */
    public static int neteroReadyLevel() { return NenConfig.COMMON.phoneNeteroLevel.get(); }

    public static void call(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (!cap.isNenUnlocked() || cap.getNenType() == NenType.UNKNOWN) {
            say(sp, "type");
            return;
        }
        int netero = NenConfig.COMMON.phoneNeteroStoryStage.get();
        if (cap.getStoryStage() >= netero) {
            chat(sp, cap);
            return;
        }
        if (cap.getLearnedHatsu().isEmpty()) {
            if (cap.getStoryStage() < 1) {
                say(sp, "xp_1");
                say(sp, "xp_2");
                say(sp, "xp_3");
            }
            advance(sp, cap, 1);
            present(sp, cap, "first");
            return;
        }
        if (cap.getMissionsCompleted() == 0) {
            say(sp, "mission_1");
            say(sp, "mission_2");
            advance(sp, cap, 2);
            return;
        }
        if (cap.getHunterLevel() < neteroReadyLevel()) {
            if (cap.getStoryStage() < 3) {
                advance(sp, cap, 3);
                present(sp, cap, "second");
            }
            say(sp, "keep_going", neteroReadyLevel(), cap.getHunterLevel());
            return;
        }
        say(sp, "netero");
        advance(sp, cap, netero);
        sp.sendSystemMessage(Component.translatable("phone.myhunterxh.new_contact", PhoneContacts.Contact.NETERO.label()));
    }

    /** Le pasa el número del instructor principiante que más le conviene. Con el primero basta uno; el segundo es para entrenar más. */
    private static void present(ServerPlayer sp, INenCapability cap, String key) {
        Teacher known = Bonds.known(cap, MentorRank.PRINCIPIANTE).findFirst().orElse(null);
        Teacher t = key.equals("first") && known != null ? known : Bonds.next(cap, MentorRank.PRINCIPIANTE);
        if (t == null) return;
        if (t == Teacher.GON) say(sp, "myself");
        else say(sp, key, t.display(), Component.translatable(t.type().getTranslationKey()));
        Bonds.meet(sp, cap, t);
        NenCapabilityProvider.sync(sp);
    }

    /** Con Netero ya presentado, Gon sigue pendiente de ti: comenta por dónde vas y recuerda qué toca. */
    private static void chat(ServerPlayer sp, INenCapability cap) {
        StoryGuide.Step step = StoryGuide.current(cap);
        String now = step.key();
        if (now.startsWith("a1_")) say(sp, "chat_exam");
        else if (now.startsWith("a2_")) say(sp, UnderworldChapter.reached(cap, UnderworldChapter.VENA) ? "chat_talisman" : "chat_harbour");
        else if (now.startsWith("a5_")) say(sp, "chat_continent");
        else if (now.startsWith("a6_")) say(sp, "chat_wall");
        else if (cap.innate().isReborn()) say(sp, "chat_reborn");
        else if (now.startsWith("a4_")) say(sp, "chat_palace");
        else say(sp, "chat_island");
        sp.sendSystemMessage(Component.translatable("phone.myhunterxh.gon.next", step.text()));
    }

    private static void say(ServerPlayer sp, String key, Object... args) {
        sp.sendSystemMessage(Component.translatable("phone.myhunterxh.gon", Component.translatable("phone.myhunterxh.gon." + key, args)));
    }

    private static void advance(ServerPlayer sp, INenCapability cap, int stage) {
        if (cap.getStoryStage() >= stage) return;
        cap.setStoryStage(stage);
        NenCapabilityProvider.sync(sp);
    }
}
