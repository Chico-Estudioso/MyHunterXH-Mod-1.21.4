package com.myhunterxh.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.myhunterxh.MyHunterXH;
import com.myhunterxh.client.fusion.ClientFusion;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.nen.system.HeartRow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Con más de diez corazones, una sola fila que cambia de color en vez de varias. Ocupa el sitio de los de Minecraft y respeta todo
 * lo que hacen: el parpadeo al recibir un golpe, el veneno, el frío, la ola de regeneración y el modo extremo.
 */
@EventBusSubscriber(modid = MyHunterXH.MOD_ID, value = Dist.CLIENT)
public final class HeartOverlay {

    /** Entero, medio y el brillo, en blanco: el color se lo pone la capa. */
    private static final ResourceLocation TINTED = MyHunterXH.id("textures/gui/heart_layers.png");
    private static final int SIZE = 9, STEP = 8, ROW = 10;
    private static final RandomSource RANDOM = RandomSource.create();

    // Lo que había antes del último golpe, que se queda parpadeando un momento.
    private static int last, shown;
    private static long lastAt, blinkUntil;

    private HeartOverlay() {}

    // De los últimos: si otro mod ya dibuja los suyos, los suyos valen.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHealth(final RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.PLAYER_HEALTH) || !NenConfig.COMMON.singleRowHearts.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer() || !(mc.getCameraEntity() instanceof Player p)) return;
        if (!HeartRow.needed(p.getMaxHealth())) return;
        event.setCanceled(true);
        draw(event.getGuiGraphics(), mc, p);
    }

    private static void draw(GuiGraphics g, Minecraft mc, Player p) {
        Gui gui = mc.gui;
        int tick = gui.getGuiTicks(), health = Mth.ceil(p.getHealth()), extra = Mth.ceil(p.getAbsorptionAmount());
        boolean blink = remember(p, health, tick);
        int x0 = g.guiWidth() / 2 - 91, y0 = g.guiHeight() - gui.leftHeight;
        gui.leftHeight += extra > 0 ? ROW * 2 : ROW;

        String hard = p.level().getLevelData().isHardcore() ? "hardcore_" : "";
        String state = p.hasEffect(MobEffects.POISON) ? "poisoned_" : p.hasEffect(MobEffects.WITHER) ? "withered_" : p.isFullyFrozen() ? "frozen_" : "";
        int wave = p.hasEffect(MobEffects.REGENERATION) ? tick % (HeartRow.HEARTS + 15) : -1;
        RANDOM.setSeed(tick * 312871L);
        RenderSystem.enableBlend();
        for (int i = 0; i < HeartRow.HEARTS; i++) {
            int x = x0 + i * STEP, y = y0 - (i == wave ? 2 : 0) + (health + extra <= 4 ? RANDOM.nextInt(2) : 0);
            sprite(g, "container_" + hard + (blink ? "blinking" : ""), x, y);
            if (blink && shown > health) cell(g, HeartRow.at(shown, i), i, x, y, state, hard, true);
            cell(g, HeartRow.at(health, i), i, x, y, state, hard, false);
        }
        for (int i = 0; i * 2 < Math.min(extra, HeartRow.PER_LAYER); i++) {
            sprite(g, "container_" + hard, x0 + i * STEP, y0 - ROW);
            sprite(g, (state.equals("withered_") ? state : "absorbing_") + hard + (i * 2 + 1 == extra ? "half" : "full"), x0 + i * STEP, y0 - ROW);
        }
        if (!ClientFusion.isFused()) number(g, mc, health, Mth.ceil(p.getMaxHealth()), extra, y0);
        RenderSystem.disableBlend();
    }

    /** Igual que Minecraft: tras un golpe, la vida que había parpadea un segundo. */
    private static boolean remember(Player p, int health, int tick) {
        long now = net.minecraft.Util.getMillis();
        if (blinkUntil - tick > 20) blinkUntil = 0; // otra partida
        boolean blink = blinkUntil > tick && (blinkUntil - tick) / 3 % 2 == 1;
        if (health != last && p.invulnerableTime > 0) {
            lastAt = now;
            blinkUntil = tick + (health < last ? 20 : 10);
        }
        if (now - lastAt > 1000) {
            shown = health;
            lastAt = now;
        }
        last = health;
        return blink;
    }

    private static void cell(GuiGraphics g, HeartRow.Cell c, int i, int x, int y, String state, String hard, boolean pale) {
        if (c.under() >= 0 && (c.over() < 0 || c.half())) heart(g, c.under(), false, i, x, y, state, hard, pale);
        if (c.over() >= 0) heart(g, c.over(), c.half(), i, x, y, state, hard, pale);
    }

    private static void heart(GuiGraphics g, int layer, boolean half, int i, int x, int y, String state, String hard, boolean pale) {
        if (layer == 0) {
            sprite(g, state + hard + (half ? "half" : "full") + (pale ? "_blinking" : ""), x, y);
            return;
        }
        int color = HeartRow.color(layer, i);
        color = switch (state) {
            case "poisoned_" -> HeartRow.mix(color, 0x8E9A1C, 0.7F);
            case "withered_" -> HeartRow.mix(color, 0x2A2A2A, 0.8F);
            case "frozen_" -> HeartRow.mix(color, 0x9FE4FF, 0.7F);
            default -> color;
        };
        if (pale) color = HeartRow.mix(color, 0xFFFFFF, 0.6F);
        NenUI.image(g, TINTED, x, y, SIZE, SIZE, half ? SIZE : 0, 0, SIZE, SIZE, SIZE * 3, SIZE, 0xFF000000 | color);
        NenUI.image(g, TINTED, x, y, SIZE, SIZE, SIZE * 2, 0, SIZE, SIZE, SIZE * 3, SIZE, 0xFFFFFFFF);
        RenderSystem.enableBlend();
    }

    private static void sprite(GuiGraphics g, String name, int x, int y) {
        // «container_» y «hardcore_» se juntan con lo que venga detrás, o con nada.
        g.blitSprite(ResourceLocation.withDefaultNamespace("hud/heart/" + (name.endsWith("_") ? name.substring(0, name.length() - 1) : name)), x, y, SIZE, SIZE);
    }

    /** Cuánta queda, entre los corazones y la comida y por encima del nivel: a la izquierda está el medallón de aura. */
    private static void number(GuiGraphics g, Minecraft mc, int health, int max, int extra, int y) {
        String text = health + "/" + max + (extra > HeartRow.PER_LAYER ? "+" + extra : "");
        int color = HeartRow.mix(HeartRow.color(HeartRow.layer(health), 0), 0xFFFFFF, 0.45F);
        g.pose().pushPose();
        g.pose().translate(g.guiWidth() / 2.0F, y - 2, 0);
        g.pose().scale(0.5F, 0.5F, 1.0F);
        g.drawString(mc.font, text, -mc.font.width(text) / 2, 0, 0xFF000000 | color, true);
        g.pose().popPose();
    }
}
