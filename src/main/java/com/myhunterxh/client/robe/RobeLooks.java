package com.myhunterxh.client.robe;

import com.mojang.blaze3d.platform.NativeImage;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.render.Pixels;
import com.myhunterxh.client.screen.RobeScreen;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.network.RobeLookPacket;
import com.myhunterxh.robe.RobeCut;
import com.myhunterxh.robe.RobeDesign;
import com.myhunterxh.robe.RobeExtra;
import com.myhunterxh.robe.RobePattern;
import com.myhunterxh.robe.RobeState;
import com.myhunterxh.robe.Sticker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Las túnicas cosidas: una textura por jugador, que se vuelve a coser solo cuando cambia su dibujo. */
public final class RobeLooks {

    public static final ResourceLocation STICKERS = MyHunterXH.id("textures/gui/robe_stickers.png");

    private static final class Sewn {
        RobeDesign design;
        DynamicTexture texture;
        ResourceLocation id;
    }

    private static final Map<UUID, Sewn> SEWN = new HashMap<>();
    private static final Map<CompoundTag, Uniform> UNIFORMS = new HashMap<>();
    private static int sewnUniforms;
    private static int[][] art;
    /** Con el taller abierto, el propio jugador lleva lo que se está pintando, o nada. */
    private static boolean fitting;
    /** Mientras se pinta no se ve nada encima: si no, la armadura taparía justo lo que se está haciendo. */
    private static boolean bare;
    private static RobeDesign trying;

    private RobeLooks() {}

    public static void receive(RobeLookPacket look) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(look.entityId()) instanceof Player seen)) return;
        NenCapabilityProvider.get(seen).robe().load(look.look());
        if (look.open() && seen == mc.player) mc.setScreen(new RobeScreen());
    }

    /** Desde el taller: esta túnica puesta, o ninguna si es null, y con lo demás encima o sin ello. */
    public static void tryOn(RobeDesign design, boolean alone) {
        fitting = true;
        bare = alone;
        trying = design;
    }

    public static void stopTrying() {
        fitting = false;
        bare = false;
        trying = null;
    }

    /** ¿Se esconde esto? Lo que haya elegido o, en el taller, todo mientras se pinta. */
    static boolean hides(Player p, RobeExtra extra) {
        return bare && p == Minecraft.getInstance().player || NenCapabilityProvider.get(p).robe().hides(extra);
    }

    /** La túnica que lleva puesta, o null. */
    static RobeDesign worn(Player p) {
        if (fitting && p == Minecraft.getInstance().player) return trying;
        RobeState robe = NenCapabilityProvider.get(p).robe();
        return robe.isWorn() ? robe.design() : null;
    }

    static ResourceLocation texture(Player p, RobeDesign design) {
        Sewn s = SEWN.computeIfAbsent(p.getUUID(), id -> {
            Sewn fresh = new Sewn();
            fresh.texture = new DynamicTexture(new NativeImage(RobePattern.SIZE, RobePattern.SIZE, true));
            fresh.id = MyHunterXH.id("robe/" + id.toString().replace("-", ""));
            Minecraft.getInstance().getTextureManager().register(fresh.id, fresh.texture);
            return fresh;
        });
        if (s.design != design) {
            s.design = design;
            sew(s.texture, design);
        }
        return s.id;
    }

    /** Una túnica ya cosida para quien no es un jugador: la gente del clan. */
    record Uniform(DynamicTexture cloth, ResourceLocation id, RobeCut cut, boolean collar) {}

    /** La que dice ese dibujo, o null si no lleva. Todo el clan comparte la misma. */
    static Uniform uniform(CompoundTag tag) {
        if (tag.isEmpty()) return null;
        Uniform known = UNIFORMS.get(tag);
        if (known != null) return known;
        if (UNIFORMS.size() >= 8) dropUniforms(); // las de antes de repintarla
        RobeDesign design = RobeDesign.load(tag);
        DynamicTexture cloth = new DynamicTexture(new NativeImage(RobePattern.SIZE, RobePattern.SIZE, true));
        sew(cloth, design);
        Uniform made = new Uniform(cloth, MyHunterXH.id("robe/clan_" + sewnUniforms++), design.cut(), design.collar());
        Minecraft.getInstance().getTextureManager().register(made.id, cloth);
        UNIFORMS.put(tag.copy(), made);
        return made;
    }

    private static void dropUniforms() {
        UNIFORMS.values().forEach(u -> Minecraft.getInstance().getTextureManager().release(u.id));
        UNIFORMS.clear();
    }

    private static void sew(DynamicTexture cloth, RobeDesign design) {
        NativeImage image = cloth.getPixels();
        if (image == null) return;
        int[] pixels = RobePattern.sew(design, RobeLooks::art);
        for (int y = 0; y < RobePattern.SIZE; y++) for (int x = 0; x < RobePattern.SIZE; x++) Pixels.set(image, x, y, pixels[y * RobePattern.SIZE + x]);
        cloth.upload();
    }

    /** Los píxeles de una pegatina, en 0xAARRGGBB. */
    public static int[] art(Sticker sticker) {
        if (art == null) art = read();
        return art[sticker.ordinal()];
    }

    private static int[][] read() {
        int n = Sticker.values().length, size = Sticker.SIZE;
        int[][] out = new int[n][size * size];
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(STICKERS); NativeImage image = NativeImage.read(in)) {
            for (int i = 0; i < n; i++) {
                for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) out[i][y * size + x] = Pixels.get(image, i * size + x, y);
            }
        } catch (IOException | RuntimeException e) {
            MyHunterXH.LOGGER.error("No se pueden leer las pegatinas de {}", STICKERS, e);
        }
        return out;
    }

    /** Al recargar los recursos: puede haber otro dibujo de las pegatinas. */
    public static void reload() {
        art = null;
        SEWN.values().forEach(s -> s.design = null);
    }

    /** Al salir del mundo. */
    public static void clear() {
        stopTrying();
        SEWN.values().forEach(s -> Minecraft.getInstance().getTextureManager().release(s.id));
        SEWN.clear();
        dropUniforms();
    }
}
