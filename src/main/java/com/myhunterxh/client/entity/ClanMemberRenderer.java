package com.myhunterxh.client.entity;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.robe.UniformLayer;
import com.myhunterxh.entity.ClanMemberEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

/** La gente del clan: el modelo de todos, con su cara. */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public class ClanMemberRenderer extends GeoEntityRenderer<ClanMemberEntity> {

    public ClanMemberRenderer(EntityRendererProvider.Context context) {
        super(context, new NenNpcModel<>() {
            @Override
            public ResourceLocation getTextureResource(ClanMemberEntity e, GeoRenderer<ClanMemberEntity> renderer) { return MemberSkins.texture(e.seed(), e.job()); }
        });
        this.shadowRadius = 0.4F;
        addRenderLayer(new UniformLayer(this));
    }

    @SubscribeEvent
    public static void onLeave(final ClientPlayerNetworkEvent.LoggingOut event) { MemberSkins.clear(); }
}
