package com.myhunterxh.mentor.lesson;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.company.Dojo;
import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.entity.ClanMemberEntity;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.BondState;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.skills.SkillTree;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Las lecciones en marcha, como mucho una por jugador. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID)
public final class Lessons {

    private static final Map<UUID, Lesson> ACTIVE = new HashMap<>();

    private Lessons() {}

    public static Lesson of(ServerPlayer p) { return ACTIVE.get(p.getUUID()); }

    /** Empieza la lección de ese instructor. False si no puede, y le dice por qué. */
    public static boolean start(ServerPlayer p, NenMentor mentor, Teacher t) {
        INenCapability cap = NenCapabilityProvider.get(p);
        Component no = Bonds.refusal(p, cap, t);
        if (no == null && !Bonds.left(p, cap, t, BondState.Daily.LESSON)) no = Component.translatable("lesson.myhunterxh.tomorrow");
        if (no == null && t.lesson == LessonKind.POSTURAS && StanceLesson.known(cap).size() < 2) no = Component.translatable("lesson.myhunterxh.no_stances");
        if (no == null && t.lesson == LessonKind.OCULTO && !SkillTree.GYO.isUnlocked(cap)) no = Component.translatable("lesson.myhunterxh.no_gyo", SkillTree.GYO.getRequiredLevel());
        if (no == null && !Lesson.hasRoom(p.serverLevel(), mentor)) no = Component.translatable("lesson.myhunterxh.no_room");
        if (no != null) {
            p.displayClientMessage(no, true);
            return false;
        }
        return begin(p, mentor, t.lesson);
    }

    /** Una clase que das tú a alguien del clan: la misma lección, y de cómo te salga aprende quien tienes delante. */
    public static boolean teach(ServerPlayer p, ClanMemberEntity pupil, LessonKind kind) {
        Component no = null;
        if (kind == LessonKind.POSTURAS && StanceLesson.known(NenCapabilityProvider.get(p)).size() < 2) no = Component.translatable("lesson.myhunterxh.no_stances");
        else if (!Lesson.hasRoom(p.serverLevel(), pupil)) no = Component.translatable("lesson.myhunterxh.no_room");
        if (no != null) {
            p.displayClientMessage(no, true);
            return false;
        }
        return begin(p, pupil, kind);
    }

    private static boolean begin(ServerPlayer p, AbstractNenNpc other, LessonKind kind) {
        if (ACTIVE.containsKey(p.getUUID()) || ((Coach) other).isBusy()) return false;
        Lesson lesson = kind.create(p, other);
        ((Coach) other).setLesson(lesson);
        ACTIVE.put(p.getUUID(), lesson);
        return true;
    }

    public static void cancel(ServerPlayer p) {
        Lesson lesson = ACTIVE.remove(p.getUUID());
        if (lesson != null) lesson.close();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (Lesson lesson : List.copyOf(ACTIVE.values())) {
            ServerPlayer p = lesson.player;
            if (lesson.lost()) {
                cancel(p);
                if (!p.hasDisconnected()) p.displayClientMessage(Component.translatable("lesson.myhunterxh.left"), true);
            } else if (lesson.tick()) {
                cancel(p);
                if (lesson.teacher instanceof ClanMemberEntity pupil) {
                    Dojo.taught(p, pupil.memberId(), lesson.kind, lesson.grade());
                    continue;
                }
                Teacher t = Teacher.of(lesson.teacher);
                if (t != null) Bonds.lessonDone(p, t, lesson.grade());
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) { ACTIVE.clear(); }
}
