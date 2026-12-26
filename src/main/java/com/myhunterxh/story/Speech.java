package com.myhunterxh.story;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.SpeechPacket;
import com.myhunterxh.phone.Visits;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Alguien de la historia te dice algo. Si está delante, habla; si tiene número y no está, suena el Teléfono. Lo enseña {@code client/speech} y queda
 * guardado en {@link SpeechLog}.
 */
public final class Speech {

    /** Lo que suena antes de que se oiga a quien llama. */
    public static final int RING = 24;
    /** De quien está así de cerca se dice que está delante. */
    public static final double NEAR = 24;
    /** Lo que tiene que pasar desde la última frase para que la siguiente sea otra conversación. */
    private static final int PAUSE = 80;
    private static final int MIN = 30, MAX = 200;

    /** Hasta cuándo se le está hablando a cada uno, en ticks del servidor. */
    private static final Map<UUID, Integer> UNTIL = new HashMap<>();

    private Speech() {}

    /** Ticks que se tarda en leer una línea. */
    public static int readingTicks(String line) {
        return Math.max(MIN, Math.min(MAX, 16 + line.replaceAll("§.", "").length()));
    }

    public static int tell(ServerPlayer p, String line) { return tell(p, Component.literal(line)); }

    /** La línea, con el nombre delante. Devuelve lo que hay que esperar antes de decir otra. */
    public static int tell(ServerPlayer p, Component line) { return tell(p, Speaker.of(line.getString()), line); }

    public static int tell(ServerPlayer p, Speaker who, Component line) {
        int now = p.server.getTickCount(), until = UNTIL.getOrDefault(p.getUUID(), 0);
        boolean call = isCall(p, who), ring = call && now > until + PAUSE;
        int wait = readingTicks(Speaker.words(line.getString())) + (ring ? RING : 0);
        UNTIL.put(p.getUUID(), Math.max(now, until) + wait);
        NenCapabilityProvider.get(p).speech().add(who, line, call, p.registryAccess());
        PacketDistributor.sendToPlayer(p, new SpeechPacket(who.name(), who.color(), who.face(), who.kind().ordinal(), call, ring, line));
        return wait;
    }

    /** ¿Tiene que llamarle? Con el Teléfono en el bolsillo, cobertura y sin tenerlo delante. */
    public static boolean isCall(ServerPlayer p, Speaker who) {
        INenCapability cap = NenCapabilityProvider.get(p);
        return who.phone() && cap.isNenUnlocked() && Visits.hasSignal(p.level()) && !isNear(p, who);
    }

    private static boolean isNear(ServerPlayer p, Speaker who) {
        if (who.face().isEmpty()) return false;
        ResourceLocation id = MyHunterXH.id(who.face());
        return !p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(NEAR),
                e -> e.isAlive() && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).equals(id)).isEmpty();
    }

    /** Quien escucha ya ha leído la frase: que venga la siguiente. */
    public static void hurry(ServerPlayer p) {
        UNTIL.computeIfPresent(p.getUUID(), (id, until) -> Math.min(until, p.server.getTickCount()));
        StoryDialogue.hurry(p);
        IntroSequence.hurry(p);
    }

    static void forget(ServerPlayer p) { UNTIL.remove(p.getUUID()); }

    static void forgetAll() { UNTIL.clear(); }
}
