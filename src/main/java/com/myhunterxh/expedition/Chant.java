package com.myhunterxh.expedition;

import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.expedition.Districts.Answer;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.nen.skills.SkillTree;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Una serie de técnicas que alguien enseña, una detrás de otra, y hay que devolver en el mismo orden. La usan las puertas de la Segunda
 * Muralla ({@link WallCall}) y la nana de Nana ({@link BreathEncounter}).
 */
final class Chant {

    /** Las que entran en una serie: las cuatro primeras posturas. */
    static final List<Answer> NOTES = List.of(Answer.TEN, Answer.REN, Answer.ZETSU, Answer.KEN);
    /** Cada una con su color y su tono, para poder aprendérselas también de oído. */
    private static final int[] COLORS = {0x7FD0FF, 0xFF8A3C, 0xB8B0C8, 0xFFD84A};
    private static final float[] PITCHES = {1.0F, 1.5F, 0.6F, 0.8F};
    /** Recarga que como mucho le queda al Ren mientras se contesta. */
    private static final int EASE = 20;

    enum Reply { WAIT, RIGHT, WRONG, DONE }

    private final List<Answer> notes;
    private int index;
    /** La que ya llevaba puesta: hasta que no la cambie, no ha contestado nada. */
    private Answer before;

    private Chant(List<Answer> notes) { this.notes = notes; }

    /** Una serie nueva. Nunca pide dos veces seguidas la misma. */
    static Chant of(int length, RandomSource random) {
        List<Answer> notes = new ArrayList<>();
        while (notes.size() < length) {
            Answer next = NOTES.get(random.nextInt(NOTES.size()));
            if (notes.isEmpty() || notes.getLast() != next) notes.add(next);
        }
        return new Chant(List.copyOf(notes));
    }

    /** ¿Las sabe ya todas? */
    static boolean isKnown(INenCapability cap) {
        return SkillTree.TEN.isUnlocked(cap) && SkillTree.REN.isUnlocked(cap) && SkillTree.ZETSU.isUnlocked(cap) && SkillTree.KEN.isUnlocked(cap);
    }

    /** Lo que lleva puesto, si es una de las cuatro; si no, null. */
    static Answer heldBy(INenCapability cap) { return NOTES.stream().filter(n -> n.isHeld(cap)).findFirst().orElse(null); }

    int size() { return notes.size(); }
    int given() { return index; }
    Answer note(int i) { return notes.get(i); }
    /** La que toca ahora, o null si ya las ha dicho todas. */
    Answer next() { return index < notes.size() ? notes.get(index) : null; }

    /** Le toca contestar. */
    void begin(INenCapability cap) {
        Answer now = heldBy(cap);
        index = 0;
        before = now == notes.getFirst() ? null : now;
    }

    /** Lo que lleva puesto en este momento. */
    Reply hear(INenCapability cap) {
        Answer now = heldBy(cap);
        if (now == null || now == before) return Reply.WAIT;
        if (now != notes.get(index)) return Reply.WRONG;
        before = now;
        return ++index == notes.size() ? Reply.DONE : Reply.RIGHT;
    }

    /** Enseña una: su nombre en grande, cuál es de cuántas, y su tono. */
    void show(ServerPlayer p, int i) {
        Answer note = notes.get(i);
        StringBuilder dots = new StringBuilder();
        for (int k = 0; k < notes.size(); k++) dots.append(k == i ? "◆ " : "◇ ");
        Expedition.flash(p, note.label(NenCapabilityProvider.get(p)).copy().withColor(COLORS[NOTES.indexOf(note)]), Component.literal(dots.toString().trim()));
        sound(p, note);
    }

    /** El tono de la que acaba de contestar bien. */
    void echo(ServerPlayer p) {
        if (index > 0) sound(p, notes.get(index - 1));
    }

    private static void sound(ServerPlayer p, Answer note) {
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("block.note_block.bell"), SoundSource.PLAYERS, 1.4F, PITCHES[NOTES.indexOf(note)]);
    }

    static void ease(INenCapability cap) {
        if (cap.getRenCooldownTicks() > EASE) cap.setRenCooldownTicks(EASE);
    }
}
