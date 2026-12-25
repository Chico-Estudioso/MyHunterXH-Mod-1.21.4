package com.myhunterxh.client;

import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.PrestigeActionPacket;
import com.myhunterxh.prestige.PrestigeTool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** El segundo salto de las Botas ingrávidas: saltar otra vez en el aire, una vez hasta volver a tocar suelo. */
final class BootsInput {

    /** Un salto normal sube 0,42. */
    private static final double UP = 0.52;
    private static final double FORWARD = 1.15;

    private static boolean ready, wasDown, wasInAir;

    private BootsInput() {}

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        boolean down = mc.screen == null && mc.options.keyJump.isDown();
        boolean inAir = !p.onGround() && !p.isInWater() && !p.isInLava() && !p.onClimbable() && !p.isPassenger();
        if (!inAir) ready = true;
        else if (down && !wasDown && wasInAir && ready && canJump(p)) {
            ready = false;
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x * FORWARD, UP, v.z * FORWARD);
            p.resetFallDistance();
            PacketDistributor.sendToServer(new PrestigeActionPacket(PrestigeActionPacket.Kind.JUMP, ""));
        }
        wasDown = down;
        wasInAir = inAir;
    }

    /** Con élitros, saltar en el aire es echar a volar; y en creativo, también. */
    private static boolean canJump(LocalPlayer p) {
        INenCapability cap = ClientNenData.localPlayer();
        return cap != null && !cap.fusion().isFused() && cap.prestige().uses(PrestigeTool.BOTAS) && !p.getAbilities().mayfly && !p.isFallFlying() && !p.isSpectator()
                && !p.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER);
    }
}
