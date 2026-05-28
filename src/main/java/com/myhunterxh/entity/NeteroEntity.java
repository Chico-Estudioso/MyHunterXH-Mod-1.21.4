package com.myhunterxh.entity;

import com.myhunterxh.MyHunterXH;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * NPC "Isaac Netero": aparece en la fase final del examen para entregar la Tarjeta de
 * Cazador. Su logica de entrega se conecta en el flujo del examen (punto 2).
 */
public class NeteroEntity extends AbstractNenNpc {

    private static final ResourceLocation TEXTURE =
            MyHunterXH.id("textures/entity/netero.png");

    public NeteroEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractNenNpc.createBaseAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    public ResourceLocation getTextureLocation() {
        return TEXTURE;
    }
}
