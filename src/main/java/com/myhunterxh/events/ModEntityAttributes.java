package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.common.registry.ModWorldNpcs;
import com.myhunterxh.entity.CandidateEntity;
import com.myhunterxh.entity.ExaminerEntity;
import com.myhunterxh.entity.MafiaBossEntity;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.NeteroEntity;
import com.myhunterxh.entity.WorldNpcEntity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

import java.util.function.Supplier;

/** Registro de los atributos de las entidades NPC (bus del mod). */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntityAttributes {

    private ModEntityAttributes() {}

    @SubscribeEvent
    public static void onAttributes(final EntityAttributeCreationEvent event) {
        event.put(ModEntities.EXAMINER.get(), ExaminerEntity.createAttributes().build());
        event.put(ModEntities.CANDIDATE.get(), CandidateEntity.createAttributes().build());
        event.put(ModEntities.NETERO.get(), NeteroEntity.createAttributes().build());
        event.put(ModEntities.NEN_BEAST.get(), com.myhunterxh.entity.NenBeastEntity.createAttributes().build());
        event.put(ModEntities.CLAN_MEMBER.get(), com.myhunterxh.entity.AbstractNenNpc.createBaseAttributes()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 96.0).build()); // el pueblo es grande, y de esto sale lo lejos que sabe ir
        event.put(ModEntities.SMOKE_SOLDIER.get(), com.myhunterxh.entity.SmokeSoldierEntity.createAttributes().build());
        ModEntities.ALPHAS.forEach((kind, type) -> event.put(type.get(), com.myhunterxh.hunt.alpha.AlphaEntity.createAttributes(kind).build()));
        for (Supplier<EntityType<MentorEntity>> mentor : ModEntities.mentorTypes()) {
            event.put(mentor.get(), MentorEntity.createAttributes().build());
        }
        for (Supplier<EntityType<WorldNpcEntity>> npc : ModWorldNpcs.npcTypes()) {
            event.put(npc.get(), WorldNpcEntity.createAttributes(ModWorldNpcs.npcDef(
                    net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                            .getKey(npc.get()).getPath())).build());
        }
        event.put(ModWorldNpcs.JEFE_MAFIOSO.get(), MafiaBossEntity.createAttributes().build());
    }
}
