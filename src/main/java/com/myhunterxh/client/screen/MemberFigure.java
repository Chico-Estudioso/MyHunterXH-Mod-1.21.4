package com.myhunterxh.client.screen;

import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.company.Member;
import com.myhunterxh.entity.ClanMemberEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Alguien del clan, en 3D dentro de una pantalla. Cada pantalla tiene el suyo y guarda las figuras que ya ha hecho. */
final class MemberFigure {

    private final Map<UUID, ClanMemberEntity> made = new HashMap<>();

    void render(GuiGraphics g, Member m, CompoundTag robe, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        ClanMemberEntity e = made.computeIfAbsent(m.id, id -> ModEntities.CLAN_MEMBER.get().create(mc.level, EntitySpawnReason.LOAD));
        if (e == null) return;
        e.dress(m);
        e.wear(robe);
        e.tickCount = mc.player.tickCount;
        NenUI.entityModel(g, x1, y1, x2, y2, mouseX, mouseY, e);
    }
}
