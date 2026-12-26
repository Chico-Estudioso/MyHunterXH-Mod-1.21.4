package com.myhunterxh.phone;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.HunterRank;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.Speech;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/**
 * Llamar a Netero. Primero te encarga el arco de las mafias. Después abre cada rango de instructores: te presenta al primero del
 * siguiente cuando alguno del anterior te tiene por discípulo.
 */
public final class NeteroStory {

    private NeteroStory() {}

    public static void call(ServerPlayer sp) {
        INenCapability cap = NenCapabilityProvider.get(sp);
        if (cap.getStoryStage() < NenConfig.COMMON.phoneNeteroStoryStage.get() || cap.getNenType() == NenType.UNKNOWN) {
            say(sp, "not_yet");
            return;
        }
        if (cap.getStoryStage() < UnderworldStory.START_STAGE) {
            if (cap.getHunterRank().ordinal() < HunterRank.STAR_1.ordinal()) {
                say(sp, "forge", HunterRank.STAR_1.getDisplayName());
                return;
            }
            say(sp, "job_1");
            say(sp, "job_2");
            cap.setStoryStage(UnderworldStory.START_STAGE);
            NenCapabilityProvider.sync(sp);
            sp.sendSystemMessage(Component.translatable("phone.myhunterxh.new_contact", PhoneContacts.Contact.CORREDOR.label()));
            return;
        }
        for (MentorRank rank : MentorRank.values()) {
            if (Bonds.known(cap, rank).anyMatch(t -> t.gate != Teacher.Gate.BOSS)) continue; // ya tiene por dónde empezar
            Component name = Component.translatable(rank.getTranslationKey());
            if (!rank.canTrain(cap.getHunterRank())) {
                say(sp, "rank", name, rank.getMinHunterRank().getDisplayName());
                return;
            }
            if (rank != MentorRank.PRINCIPIANTE) {
                MentorRank before = MentorRank.values()[rank.ordinal() - 1];
                if (Bonds.known(cap, before).noneMatch(t -> Bonds.is(cap, t, Bonds.Level.DISCIPULO))) {
                    int best = Bonds.known(cap, before).mapToInt(t -> Bonds.points(cap, t)).max().orElse(0);
                    say(sp, "bond", Bonds.Level.DISCIPULO.label(), best, Bonds.Level.DISCIPULO.need());
                    return;
                }
            }
            Teacher t = Bonds.next(cap, rank);
            if (t == null) continue;
            // Si quien más sabe de su tipo está en la isla, que lo sepa: es la razón de que le presente a otro.
            Arrays.stream(Teacher.values()).filter(o -> o.rank() == rank && o.type() == cap.getNenType() && o.gate == Teacher.Gate.BOSS
                    && !Bonds.knows(cap, o)).findFirst().ifPresent(o -> say(sp, "on_island"));
            say(sp, "present", t.display(), t.where());
            Bonds.meet(sp, cap, t);
            NenCapabilityProvider.sync(sp);
            return;
        }
        say(sp, "all");
    }

    private static void say(ServerPlayer sp, String key, Object... args) {
        Speech.tell(sp, Component.translatable("phone.myhunterxh.netero", Component.translatable("phone.myhunterxh.netero." + key, args)));
    }
}
