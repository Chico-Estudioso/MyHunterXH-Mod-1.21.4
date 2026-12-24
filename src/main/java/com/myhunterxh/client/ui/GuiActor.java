package com.myhunterxh.client.ui;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.entity.AbstractNenNpc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;

/**
 * Un personaje del mod en 3D dentro de una pantalla. Crea la entidad solo en el cliente, la guarda mientras no
 * cambie de personaje y la mantiene animada.
 */
public final class GuiActor {

    private String id = "";
    private LivingEntity entity;
    private boolean failed;
    private AbstractNenNpc.Posture posture = AbstractNenNpc.Posture.NONE;

    /** Se enseña en esa postura. */
    public GuiActor posed(AbstractNenNpc.Posture value) {
        posture = value;
        return this;
    }

    /** Lo dibuja mirando al ratón, ajustado a la caja. Sin espacio de nombres, es del mod. False si no se puede (pinta tú otra cosa). */
    public boolean render(GuiGraphics g, String entityId, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
        return render(g, entityId, x1, y1, x2, y2, mouseX, mouseY, 0);
    }

    /** {@code spare}: lo que puede salirse por arriba y por abajo sin que se recorte (cuernos, orejas). El tamaño es el de la caja. */
    public boolean render(GuiGraphics g, String entityId, int x1, int y1, int x2, int y2, int mouseX, int mouseY, int spare) {
        LivingEntity shown = get(entityId);
        return shown != null && NenUI.entityModel(g, x1, y1, x2, y2, mouseX, mouseY, shown, spare);
    }

    private LivingEntity get(String wanted) {
        Minecraft mc = Minecraft.getInstance();
        if (!wanted.equals(id)) {
            id = wanted;
            entity = null;
            failed = false;
        }
        if (entity == null && !failed && mc.level != null) {
            try {
                if (BuiltInRegistries.ENTITY_TYPE.getValue(
                        id.indexOf(':') < 0 ? MyHunterXH.id(id) : ResourceLocation.parse(id))
                        .create(mc.level, EntitySpawnReason.LOAD) instanceof LivingEntity living) entity = living;
                if (entity instanceof AbstractNenNpc npc) {
                    npc.setPosture(posture);
                    if (posture == AbstractNenNpc.Posture.NONE) npc.triggerAnim("attack"); // se presenta con un golpe
                }
            } catch (RuntimeException e) {
                MyHunterXH.LOGGER.warn("No se puede mostrar en 3D a {}", id, e);
            }
            failed = entity == null;
        }
        // No está en el mundo, así que nadie le hace avanzar el tiempo: sin esto se queda congelado.
        if (entity != null && mc.player != null) entity.tickCount = mc.player.tickCount;
        return entity;
    }
}
