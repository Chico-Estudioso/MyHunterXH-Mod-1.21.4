package com.myhunterxh.nen.skills;

import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/** Avisa cuando el nivel abre una técnica de aura: antes nadie te decía que ya podías usarla, ni con qué tecla. */
public final class SkillNews {

    /** Las que tienen tecla, en el orden en que se abren. */
    private static final List<SkillTree> TAUGHT = List.of(SkillTree.TEN, SkillTree.REN, SkillTree.GYO, SkillTree.ZETSU,
            SkillTree.IN, SkillTree.KEN, SkillTree.KO, SkillTree.EN, SkillTree.RYU);
    private static final String SEEN = "myhunterxh_skill_level";

    private SkillNews() {}

    /** Una vez por segundo. El nivel ya avisado se guarda con el jugador. */
    public static void check(ServerPlayer player, INenCapability cap) {
        var data = player.getPersistentData().getCompound(ServerPlayer.PERSISTED_NBT_TAG);
        int seen = data.getInt(SEEN), level = cap.getHunterLevel();
        if (level == seen) return;
        data.putInt(SEEN, level);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, data);
        if (level < seen) return;
        List<SkillTree> fresh = TAUGHT.stream()
                .filter(s -> s.getRequiredLevel() > seen && s.isUnlocked(cap)).toList();
        if (fresh.isEmpty()) return;
        if (fresh.size() <= 2) {
            for (SkillTree s : fresh) {
                player.sendSystemMessage(Component.translatable("skill.myhunterxh.unlocked",
                        Component.translatable(s.nameKey()), Component.keybind("key.myhunterxh." + s.getSerialName()),
                        Component.translatable(s.nameKey() + ".what")));
            }
        } else { // partida ya empezada o salto de nivel: una sola línea
            MutableComponent all = Component.empty();
            for (SkillTree s : fresh) {
                if (s != fresh.getFirst()) all.append(", ");
                all.append(Component.translatable(s.nameKey())).append(" (")
                        .append(Component.keybind("key.myhunterxh." + s.getSerialName())).append(")");
            }
            player.sendSystemMessage(Component.translatable("skill.myhunterxh.unlocked_many", all));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.5F);
    }
}
