package com.myhunterxh.mentor.lesson;

import com.myhunterxh.entity.AbstractNenNpc;
import com.myhunterxh.expedition.Districts.Answer;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.skills.SkillTree;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** <b>Posturas.</b> Poner la que pide antes de que se acabe el tiempo, cada vez con menos. Solo pide las que ya se dominan. */
public final class StanceLesson extends Lesson {

    private static final int ASKS = 10;
    private Answer asked;
    private int until, asks;

    StanceLesson(ServerPlayer player, AbstractNenNpc teacher) { super(player, teacher, LessonKind.POSTURAS); }

    /** Las posturas que ya sabe poner. */
    static List<Answer> known(INenCapability cap) {
        List<Answer> out = new ArrayList<>();
        if (SkillTree.TEN.isUnlocked(cap)) out.add(Answer.TEN);
        if (SkillTree.REN.isUnlocked(cap)) out.add(Answer.REN);
        if (SkillTree.ZETSU.isUnlocked(cap)) out.add(Answer.ZETSU);
        if (SkillTree.KEN.isUnlocked(cap)) out.add(Answer.KEN);
        if (SkillTree.RYU.isUnlocked(cap)) out.add(Answer.RYU);
        return out;
    }

    /** Lo que está pidiendo, o null. */
    public Answer asking() { return asked; }

    private void ask() {
        INenCapability cap = cap();
        List<Answer> can = new ArrayList<>(known(cap));
        can.removeIf(a -> a.isHeld(cap) || a == Answer.REN && cap.getRenCooldownTicks() > 0);
        if (can.isEmpty()) return;
        asked = can.get(random.nextInt(can.size()));
        until = ticks + 56 - asks * 3;
        asks++;
        teacher.triggerAnim("greet");
        sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.2F);
    }

    @Override
    protected void step() {
        face(player.position());
        if (asked == null) {
            if (asks < ASKS && ticks % 12 == 0) ask();
            else if (asks >= ASKS) ticks = length();
            return;
        }
        INenCapability cap = cap();
        if (asked.isHeld(cap)) {
            asked = null;
            point();
        } else if (ticks >= until) {
            asked = null;
            sound(SoundEvents.VILLAGER_NO, 1.0F);
        } else if (ticks % 4 == 0) {
            player.displayClientMessage(Component.translatable("lesson.myhunterxh.posturas.ask", asked.label(cap), "|".repeat(Math.max(1, (until - ticks) / 4))), true);
        }
    }
}
