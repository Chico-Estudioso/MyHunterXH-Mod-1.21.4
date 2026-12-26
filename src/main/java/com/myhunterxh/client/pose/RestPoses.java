package com.myhunterxh.client.pose;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.CastFocus;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.CastPosePacket.Phase;
import com.myhunterxh.prestige.Keepsake;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Las posturas de reposo del espejo: a quien se queda quieto un momento se le pone la que lleve. Cualquier cosa que haga se
 * la quita. Las animaciones están en {@code nen_rest.animation.json} y se abren con Blockbench.
 */
public final class RestPoses {

    private static final ResourceLocation FILE = MyHunterXH.id("player_animations/nen_rest.animation.json");
    /** Ticks quieto antes de ponerse cómodo, y lo que tarda en entrar y en salir. */
    private static final int WAIT = 50;
    private static final float IN = 14.0F, OUT = 4.0F;

    private static final Map<Integer, Still> STILL = new HashMap<>();
    private static Map<String, PoseClip> clips = Map.of();
    private static long ticks;

    private RestPoses() {}

    private static final class Still {
        int quiet;
        String id = "";
        float weight, before;
    }

    public static void reload(ResourceManager resources) {
        try (Reader in = resources.openAsReader(FILE)) {
            JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
            clips = PoseClip.parseAll(json);
        } catch (IOException | RuntimeException e) {
            MyHunterXH.LOGGER.error("No se puede leer {}", FILE, e);
            clips = Map.of();
        }
        for (Keepsake k : Keepsake.values()) {
            if (k.slot == Keepsake.Slot.REST && !clips.containsKey(k.id)) MyHunterXH.LOGGER.error("Falta la postura de reposo {} en player_animations", k.id);
        }
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            STILL.clear();
            return;
        }
        if (mc.isPaused()) return;
        ticks++;
        STILL.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        for (AbstractClientPlayer p : mc.level.players()) {
            Keepsake worn = NenCapabilityProvider.get(p).prestige().worn(Keepsake.Slot.REST);
            Still s = STILL.get(p.getId());
            if (s == null) {
                if (worn == null) continue;
                STILL.put(p.getId(), s = new Still());
            }
            s.quiet = worn != null && isCalm(p) ? s.quiet + 1 : 0;
            String want = s.quiet >= WAIT ? worn.id : "";
            s.before = s.weight;
            if (s.weight <= 0.0F) s.id = want;
            if (!want.isEmpty() && want.equals(s.id)) s.weight = Math.min(1.0F, s.weight + 1.0F / IN);
            else s.weight = Math.max(0.0F, s.weight - 1.0F / OUT);
        }
    }

    private static boolean isCalm(AbstractClientPlayer p) {
        return p.onGround() && p.walkAnimation.speed() < 0.02F && !p.swinging && !p.isUsingItem() && p.hurtTime == 0
                && !p.isCrouching() && !p.isPassenger() && !p.isSleeping() && !p.isSpectator() && p.isAlive();
    }

    /** La postura de reposo de {@code player} ahora mismo, o null. */
    static CastPoses.Frame frame(Player player, float partial) {
        Still s = STILL.get(player.getId());
        if (s == null || s.id.isEmpty()) return null;
        float w = Mth.lerp(partial, s.before, s.weight);
        return w <= 0.0F ? null : frame(s.id, w * w * (3 - 2 * w), ticks + partial);
    }

    /** Para enseñarla en una pantalla. */
    public static CastPoses.Frame sample(Keepsake pose, float age) { return frame(pose.id, 1.0F, age); }

    private static CastPoses.Frame frame(String id, float weight, float age) {
        PoseClip clip = clips.get(id);
        return clip == null ? null : new CastPoses.Frame(Phase.STOP, CastFocus.BODY, NenType.UNKNOWN, 0, clip.sample(age / 20.0F), null,
                weight, 0.0F, 0.0F, -1.0F, 0.0F, age);
    }
}
