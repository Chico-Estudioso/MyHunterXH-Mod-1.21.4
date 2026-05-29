package com.myhunterxh.events;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModEntities;
import com.myhunterxh.entity.CandidateEntity;
import com.myhunterxh.entity.ExaminerEntity;
import com.myhunterxh.entity.MentorEntity;
import com.myhunterxh.entity.NeteroEntity;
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
        for (Supplier<EntityType<MentorEntity>> mentor : ModEntities.mentorTypes()) {
            event.put(mentor.get(), MentorEntity.createAttributes().build());
        }
    }
}
