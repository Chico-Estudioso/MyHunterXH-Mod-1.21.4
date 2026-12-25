package com.myhunterxh.client.robe;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.pose.CastPoses;
import com.myhunterxh.robe.RobeCut;
import com.myhunterxh.robe.RobeDesign;
import com.myhunterxh.robe.RobeExtra;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ElytraItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lo que un jugador lleva y no se dibuja: la armadura que ha pedido esconder, la segunda capa de la skin bajo la túnica y lo que tuviera en
 * las manos mientras carga una técnica. Se apunta justo antes de dibujarlo y se borra justo después: fuera de ahí, el jugador es el de siempre.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class Veil {

    private static final Set<EquipmentSlot> SLOTS = EnumSet.noneOf(EquipmentSlot.class);
    private static final Set<PlayerModelPart> PARTS = EnumSet.noneOf(PlayerModelPart.class);

    /** A quién se está dibujando, o null. */
    private static Player drawn;

    private Veil() {}

    public static boolean hides(Player who, EquipmentSlot slot) { return who == drawn && SLOTS.contains(slot); }

    public static boolean hides(Player who, PlayerModelPart part) { return who == drawn && PARTS.contains(part); }

    /** El último en enterarse: si otro mod cancela el dibujo, no se apunta nada que luego nadie borre. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDraw(final RenderPlayerEvent.Pre event) {
        drawn = null;
        SLOTS.clear();
        PARTS.clear();
        if (!(event.getEntity() instanceof AbstractClientPlayer p)) return;

        if (RobeLooks.hides(p, RobeExtra.HELMET)) SLOTS.add(EquipmentSlot.HEAD);
        boolean wings = p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ElytraItem;
        // Planeando, los élitros se ven siempre: si no, quien lo mira no sabe qué está pasando.
        if (wings ? RobeLooks.hides(p, RobeExtra.CAPE) && !p.isFallFlying() : RobeLooks.hides(p, RobeExtra.CHEST)) SLOTS.add(EquipmentSlot.CHEST);
        if (RobeLooks.hides(p, RobeExtra.LEGS)) SLOTS.add(EquipmentSlot.LEGS);
        if (RobeLooks.hides(p, RobeExtra.BOOTS)) SLOTS.add(EquipmentSlot.FEET);
        if (RobeLooks.hides(p, RobeExtra.CAPE)) PARTS.add(PlayerModelPart.CAPE);

        RobeDesign design = RobeLooks.worn(p);
        if (design != null) {
            // La segunda capa de la skin asomaría por debajo de la tela. El pelo se queda, salvo con la capucha cerrada.
            PARTS.addAll(EnumSet.of(PlayerModelPart.JACKET, PlayerModelPart.LEFT_SLEEVE, PlayerModelPart.RIGHT_SLEEVE,
                    PlayerModelPart.LEFT_PANTS_LEG, PlayerModelPart.RIGHT_PANTS_LEG));
            if (design.cut() == RobeCut.EYES) PARTS.add(PlayerModelPart.HAT);
        }

        CastPoses.Frame f = CastPoses.frame(p, event.getPartialTick());
        if (f != null && f.bodyPose() != null) { // la energía va en las manos: lo que llevara no se ve mientras tanto
            SLOTS.add(EquipmentSlot.MAINHAND);
            SLOTS.add(EquipmentSlot.OFFHAND);
        }
        if (!SLOTS.isEmpty() || !PARTS.isEmpty()) drawn = p;
    }

    @SubscribeEvent
    public static void onDrawn(final RenderPlayerEvent.Post event) { drawn = null; }

    @SubscribeEvent
    public static void onTick(final ClientTickEvent.Pre event) { drawn = null; }
}
