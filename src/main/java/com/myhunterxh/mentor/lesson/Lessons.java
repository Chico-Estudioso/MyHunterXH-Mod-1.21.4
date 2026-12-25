package com.myhunterxh.mentor.lesson;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.NenMentor;
import com.myhunterxh.mentor.Bonds;
import com.myhunterxh.mentor.BondState;
import com.myhunterxh.mentor.Teacher;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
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
        if (no == null && !Lesson.hasRoom(p.serverLevel(), mentor)) no = Component.translatable("lesson.myhunterxh.no_room");
        if (no != null) {
            p.displayClientMessage(no, true);
            return false;
        }
        if (ACTIVE.containsKey(p.getUUID()) || mentor.isBusy()) return false;
        Lesson lesson = t.lesson.create(p, mentor);
        mentor.setLesson(lesson);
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
                Teacher t = Teacher.of(lesson.teacher);
                if (t != null) Bonds.lessonDone(p, t, lesson.grade());
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) { ACTIVE.clear(); }
}
