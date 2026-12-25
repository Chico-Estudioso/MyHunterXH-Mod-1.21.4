package com.myhunterxh.client.fusion;

import com.mojang.blaze3d.platform.InputConstants;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.NenCombatBar;
import com.myhunterxh.fusion.Fusions;
import com.myhunterxh.fusion.Pair;
import com.myhunterxh.network.FusionActionPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Lo que se pulsa fundido: 1–5 los ataques, 6 agarrar, clic los golpes (mantenido, la ráfaga), clic derecho el golpe pesado y saltar en
 * el aire el movimiento de la pareja. Con la barra de objetos a la vista, los botones hacen lo de siempre.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class FusionInput {

    /** Ticks con el clic apretado antes de que cuente como ráfaga. */
    private static final int RUSH_HOLD = 6;
    /** Lo más que se corre por el aire sin pisar. Por encima de 80, el servidor cree que alguien vuela. */
    private static final int AIR_RUN = 60;

    private static final boolean[] DOWN = new boolean[Pair.SLOTS];
    private static int strikeFor, airFor;
    private static boolean rushing, heavy, jumpWas, airWas, clinging;

    private FusionInput() {}

    @SubscribeEvent
    public static void onTick(final ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        ClientFusion.tick(mc);
        boolean on = isOn(mc);
        for (int i = 0; i < Pair.SLOTS; i++) {
            KeyMapping key = mc.options.keyHotbarSlots[i];
            boolean down = on && isDown(mc, key);
            if (down != DOWN[i]) send(i, down);
            DOWN[i] = down;
        }
        if (on) for (KeyMapping key : mc.options.keyHotbarSlots) while (key.consumeClick()) { /* que no cambie de objeto */ }

        // Clic: al apretar, un golpe; si se queda apretado, la ráfaga.
        if (on && mc.options.keyAttack.isDown()) {
            if (strikeFor++ == 0) send(Fusions.STRIKE, true);
            else if (strikeFor == RUSH_HOLD) send(Fusions.RUSH, rushing = true);
        } else {
            if (rushing) send(Fusions.RUSH, rushing = false);
            strikeFor = 0;
        }
        boolean charges = on && mc.options.keyUse.isDown();
        if (charges != heavy) send(Fusions.HEAVY, heavy = charges);
        if (mc.player != null) move(mc, mc.player);
    }

    /** ¿Manda ahora la barra de la pareja? */
    public static boolean isOn(Minecraft mc) {
        return mc.player != null && mc.screen == null && mc.player.isAlive() && ClientFusion.isFused() && NenCombatBar.isActive();
    }

    private static void send(int what, boolean down) {
        if (Minecraft.getInstance().getConnection() != null) PacketDistributor.sendToServer(new FusionActionPacket(what, down));
    }

    /** La tecla de verdad: el juego ya no mira la suya, porque se la hemos quitado para que no cambie de objeto. */
    private static boolean isDown(Minecraft mc, KeyMapping key) {
        InputConstants.Key k = key.getKey();
        return k.getType() == InputConstants.Type.KEYSYM && k.getValue() != InputConstants.UNKNOWN.getValue() && InputConstants.isKeyDown(mc.getWindow().getWindow(), k.getValue());
    }

    /** Fundido, los dos botones del ratón son de la pareja: ni pegan con el arma ni usan lo que haya en la mano. */
    @SubscribeEvent
    public static void onClick(final InputEvent.InteractionKeyMappingTriggered event) {
        if (!isOn(Minecraft.getInstance()) || event.isPickBlock()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    // ── Moverse ───────────────────────────────────────────────────────────────

    private static void move(Minecraft mc, LocalPlayer p) {
        boolean jump = mc.screen == null && mc.options.keyJump.isDown();
        boolean air = !p.onGround() && !p.isInWater() && !p.isInLava() && !p.onClimbable() && !p.isPassenger() && !p.isFallFlying() && !p.getAbilities().flying && !p.isSpectator();
        Pair pair = ClientFusion.pair();
        if (pair != null && ClientFusion.isFused()) {
            if (air && airWas && jump && !jumpWas) send(Fusions.LEAP, true);
            if (!air) airFor = 0;
            boolean holds = air && airWas && jump;
            switch (pair) {
                case FENIX -> { if (holds) glide(p); }
                case KUKULKAN -> { if (holds && airFor < AIR_RUN) run(p); }
                case KRAKEN -> cling(p, holds);
                default -> {}
            }
        } else {
            clinging = false;
        }
        jumpWas = jump;
        airWas = air;
    }

    /** Fénix: cae despacio y avanza. */
    private static void glide(LocalPlayer p) {
        Vec3 v = p.getDeltaMovement(), way = p.getLookAngle();
        if (v.y > -0.08) return;
        p.setDeltaMovement(v.x * 0.92 + way.x * 0.05, -0.08, v.z * 0.92 + way.z * 0.05);
        p.resetFallDistance();
    }

    /** Kukulkán: en línea recta, sin bajar. */
    private static void run(LocalPlayer p) {
        Vec3 way = Vec3.directionFromRotation(0, p.getYRot());
        if (airFor++ == 0 && p.getDeltaMovement().y > 0.1) { // primero acaba de subir
            airFor = 0;
            return;
        }
        p.setDeltaMovement(way.x * 0.42, 0, way.z * 0.42);
        p.resetFallDistance();
    }

    /** Kraken: se queda pegado a una pared o a un techo, trepa hacia donde mira y se suelta de un salto. */
    private static void cling(LocalPlayer p, boolean holds) {
        boolean wall = !p.level().noCollision(p, p.getBoundingBox().inflate(0.12, 0.06, 0.12));
        if (holds && wall) {
            clinging = true;
            Vec3 way = p.getLookAngle();
            boolean climbs = Minecraft.getInstance().options.keyUp.isDown();
            p.setDeltaMovement(climbs ? way.x * 0.12 : 0, climbs ? way.y * 0.24 : 0, climbs ? way.z * 0.12 : 0);
            p.resetFallDistance();
            return;
        }
        if (clinging && !holds) {
            Vec3 way = p.getLookAngle();
            p.setDeltaMovement(way.x * 0.85, 0.45 + Math.max(0, way.y) * 0.5, way.z * 0.85);
        }
        clinging = false;
    }
}
