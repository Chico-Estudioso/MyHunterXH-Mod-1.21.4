package com.myhunterxh.story.underworld;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.story.StoryEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

/** Un combate del bajo mundo. Quien acompañe y vaya por el mismo capítulo también lo termina. */
abstract class UnderworldEncounter extends StoryEncounter {

    private final UnderworldChapter chapter;

    UnderworldEncounter(ServerPlayer p, BlockPos center, UnderworldChapter chapter, String title, BossEvent.BossBarColor color) {
        super(p, center, title, color);
        this.chapter = chapter;
    }

    @Override
    protected boolean shares(ServerPlayer guest) {
        INenCapability cap = NenCapabilityProvider.get(guest);
        return UnderworldChapter.of(cap) == chapter && chapter.rankReached(cap);
    }
}
