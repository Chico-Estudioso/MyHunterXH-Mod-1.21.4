package com.myhunterxh.common.registry;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.NenCapability;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * Registro de la "capability" de Nen como Data Attachment de NeoForge 1.21.1.
 * Se serializa a NBT y se copia tras la muerte para conservar el progreso del Nen.
 */
public final class ModCapabilities {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MyHunterXH.MOD_ID);

    public static final Supplier<AttachmentType<NenCapability>> NEN =
            ATTACHMENT_TYPES.register("nen", () -> AttachmentType
                    .serializable(NenCapability::new)
                    .copyOnDeath()
                    .build());

    /** Minerales con los que ya se ha sembrado cada trozo de mundo, un bit por mineral. Se guarda con el trozo. */
    public static final Supplier<AttachmentType<Integer>> SEEDED = ATTACHMENT_TYPES.register("seeded_minerals",
            () -> AttachmentType.builder(() -> 0).serialize(com.mojang.serialization.Codec.INT).build());

    private ModCapabilities() {}

    public static void register(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }
}
