package com.myhunterxh.nen;

import com.myhunterxh.nen.capability.INenCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Lo que hace el Nen al agacharse y hacer clic derecho. Es un gesto que usan muchos mods: cada uno se puede apagar. Apagado no se
 * escucha, y ya está: la recarga la lleva el servidor y corre igual, así que apagarlo y encenderlo no la salta.
 */
public enum QuickUse {
    /** Con las manos vacías. */
    MAU("mau"),
    /** Con un arma o una herramienta en la mano. */
    SHU("shu");

    public final String id;

    QuickUse(String id) { this.id = id; }

    public boolean isOff(INenCapability cap) { return (cap.getQuickOff() >> ordinal() & 1) != 0; }

    public void set(INenCapability cap, boolean off) {
        int bit = 1 << ordinal();
        cap.setQuickOff(off ? cap.getQuickOff() | bit : cap.getQuickOff() & ~bit);
    }

    /** Lo que se dice al cambiarlo. */
    public MutableComponent told(boolean off) { return Component.translatable("quick.myhunterxh." + id + (off ? ".off" : ".on")); }
}
