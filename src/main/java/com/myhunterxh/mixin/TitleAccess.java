package com.myhunterxh.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Los dos textos del cartel grande, que Minecraft no deja leer. Los mira {@link com.myhunterxh.client.hud.TitleFit}. */
@Mixin(Gui.class)
public interface TitleAccess {

    @Accessor("title")
    Component myhunterxh$title();

    @Accessor("subtitle")
    Component myhunterxh$subtitle();
}
