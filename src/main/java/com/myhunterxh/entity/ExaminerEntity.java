package com.myhunterxh.entity;

import com.myhunterxh.MyHunterXH;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * NPC Examinador de la Asociacion de Cazadores. Inicia el examen al interactuar con el.
 * El flujo del examen se conecta en {@code mobInteract} (punto 2).
 */
public class ExaminerEntity extends AbstractNenNpc {

    private static final ResourceLocation TEXTURE =
            MyHunterXH.id("textures/entity/examiner.png");

    public ExaminerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractNenNpc.createBaseAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    public ResourceLocation getTextureLocation() {
        return TEXTURE;
    }
}
