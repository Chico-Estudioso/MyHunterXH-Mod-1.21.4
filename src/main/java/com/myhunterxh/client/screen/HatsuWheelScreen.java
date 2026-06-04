package com.myhunterxh.client.screen;

import com.myhunterxh.client.ClientNenData;
import com.myhunterxh.client.NenKeyMappings;
import com.myhunterxh.client.ui.NenUI;
import com.myhunterxh.hatsu.HatsuRegistry;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.network.ActivateHatsuPacket;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Rueda radial de Hatsu: se abre manteniendo la tecla asignada (por defecto LALT). El
 * jugador mueve el raton hacia la tecnica deseada y la <b>activa al soltar la tecla</b>
 * (sin clic). Si suelta apuntando al centro, se cierra sin activar nada. ESC tambien cierra,
 * y un clic sigue funcionando como atajo alternativo.
 */
public class HatsuWheelScreen extends Screen {

    private static final int RADIUS = 85;
    private static final int NODE_R = 42;
    private final List<HatsuTechnique> learned = new ArrayList<>();
    private int hovered = -1;
    /** True una vez detectada la tecla mantenida; al dejar de estarlo, se activa. */
    private boolean keyWasDown = false;

    public HatsuWheelScreen() {
        super(Component.literal("Rueda Hatsu"));
        INenCapability cap = ClientNenData.localPlayer();
        if (cap != null) {
            for (String id : cap.getLearnedHatsu()) {
                HatsuTechnique tech = HatsuRegistry.get(id);
                if (tech != null) learned.add(tech);
            }
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        // Corrige el "cursor clavado al centro": al abrirse desde un tick de juego, el raton
        // puede seguir en modo capturado (GLFW DISABLED, estilo cámara FPS), lo que fija
        // mouseX/mouseY en el centro y arrastra el cursor de vuelta. Lo liberamos explícito
        // para poder apuntar a los sectores de la rueda.
        if (this.minecraft != null && this.minecraft.mouseHandler.isMouseGrabbed()) {
            this.minecraft.mouseHandler.releaseMouse();
        }
    }

    @Override
    public void tick() {
        // Radial menu: se activa al SOLTAR la tecla que abrio la rueda.
        boolean down = isWheelKeyDown();
        if (down) {
            keyWasDown = true;
        } else if (keyWasDown) {
            // Se solto la tecla: lanza la tecnica resaltada (o cierra si apunta al centro).
            activateAndClose(hovered);
        }
        // Si nunca se llego a detectar la tecla mantenida (tap muy rapido o bind a raton),
        // la rueda permanece abierta y se cierra con ESC o se activa con clic.
    }

    /** True si la tecla configurada para la rueda sigue fisicamente pulsada. */
    private boolean isWheelKeyDown() {
        InputConstants.Key key = NenKeyMappings.HATSU_WHEEL.getKey();
        if (key.getType() != InputConstants.Type.KEYSYM
                || key.getValue() == InputConstants.UNKNOWN.getValue()) {
            return false; // bind a raton/desconocido: sin deteccion de release (se usa clic)
        }
        long window = Minecraft.getInstance().getWindow().getWindow();
        return InputConstants.isKeyDown(window, key.getValue());
    }

    private void activateAndClose(int index) {
        if (index >= 0 && index < learned.size()) {
            HatsuTechnique tech = learned.get(index);
            INenCapability cap = ClientNenData.localPlayer();
            if (cap == null || cap.getHatsuCooldown(tech.id()) <= 0) {
                PacketDistributor.sendToServer(new ActivateHatsuPacket(tech.id()));
            }
        }
        onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && hovered >= 0) {
            activateAndClose(hovered);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int n = learned.size();

        hovered = -1;
        if (n > 0) {
            double dx = mouseX - cx;
            double dy = mouseY - cy;
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist > 20) {
                double ang = Math.atan2(dy, dx) + Math.PI / 2.0;
                ang = (ang % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
                int candidate = (int) Math.round(ang / (Math.PI * 2) * n) % n;
                // Verifica que el raton este cerca del nodo (dentro de NODE_R px)
                double angNode = (Math.PI * 2 * candidate / n) - Math.PI / 2.0;
                int px = cx + (int) (Math.cos(angNode) * RADIUS);
                int py = cy + (int) (Math.sin(angNode) * RADIUS);
                double nodeDist = Math.sqrt((mouseX - px) * (mouseX - px) + (mouseY - py) * (mouseY - py));
                if (nodeDist <= NODE_R || dist > 30) {
                    hovered = candidate;
                }
            }
        }

        // Fondo semitransparente
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xBB050508);

        INenCapability cap = ClientNenData.localPlayer();
        int typeColor = cap != null ? cap.getNenType().getColor() : 0xFFD23C;
        int[] grad = cap != null ? NenUI.auraGradient(cap.getNenType()) : new int[]{0xFFB86C0A, 0xFFFFE55C};

        // Anillo guia
        NenUI.ring(g, cx, cy, RADIUS, 1, NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x44));
        NenUI.ring(g, cx, cy, RADIUS + 1, 1, NenUI.withAlpha(typeColor, 0x22));

        // Disco central con orbe de aura
        if (cap != null) {
            float auraPct = cap.getMaxAura() > 0 ? cap.getCurrentAura() / cap.getMaxAura() : 0f;
            NenUI.orbGauge(g, cx, cy, 18, auraPct, grad, 0xCC080810);
            NenUI.ring(g, cx, cy, 19, 1, NenUI.GOLD_DARK);
        } else {
            NenUI.disc(g, cx, cy, 18, 0xCC080810);
            NenUI.ring(g, cx, cy, 19, 1, NenUI.GOLD_DARK);
        }
        g.drawCenteredString(this.font, "HATSU", cx, cy - 3, NenUI.GOLD);

        // Instrucción
        g.drawCenteredString(this.font, Component.literal("§7Suelta la tecla para activar  |  ESC para cancelar"),
                cx, cy + 24, 0xFF888899);

        if (n == 0) {
            g.drawCenteredString(this.font,
                    Component.literal("Sin técnicas Hatsu aprendidas"), cx, cy + 40, 0xFF888899);
            return;
        }

        for (int i = 0; i < n; i++) {
            HatsuTechnique tech = learned.get(i);
            double ang = (Math.PI * 2 * i / n) - Math.PI / 2.0;
            int px = cx + (int) (Math.cos(ang) * RADIUS);
            int py = cy + (int) (Math.sin(ang) * RADIUS);
            int cd = cap != null ? cap.getHatsuCooldown(tech.id()) : 0;

            boolean isHov = (i == hovered);
            boolean onCd  = cd > 0;

            // Nodo de fondo
            int nodeBg = isHov
                    ? NenUI.withAlpha(typeColor, 0xCC)
                    : (onCd ? 0xBB1A1A22 : 0xBB151520);
            NenUI.disc(g, px, py, NODE_R / 2 - 1, nodeBg);
            NenUI.ring(g, px, py, NODE_R / 2, 1,
                    isHov ? NenUI.GOLD : (onCd ? 0xFF444466 : NenUI.withAlpha(NenUI.GOLD_DARK & 0xFFFFFF, 0x88)));

            if (isHov) {
                NenUI.glow(g, px, py, NODE_R / 2, typeColor, 30, 3);
                // Indicador de selección (se activa al soltar la tecla)
                g.drawCenteredString(this.font, Component.literal("▶ Soltar ◀"), px, py + 14, NenUI.GOLD);
            }

            // Barrido de cooldown
            if (onCd && cap != null) {
                int maxCd = 100;
                float cdFrac = Math.min(1f, cd / (float) maxCd);
                NenUI.arc(g, px, py, NODE_R / 2, 2, 0f, cdFrac, 0xCC888888);
            }

            int nameColor = isHov ? 0xFFFFFFFF : (onCd ? 0xFF666688 : 0xFFCCCCDD);
            String name = net.minecraft.locale.Language.getInstance()
                    .getOrDefault("hatsu.myhunterxh." + tech.id(), tech.id());
            if (font.width(name) > NODE_R * 2 - 4) {
                name = font.plainSubstrByWidth(name, NODE_R * 2 - 4) + "…";
            }
            g.drawCenteredString(this.font, Component.literal(name), px, py - 8, nameColor);
            String sub = onCd ? ("CD " + ((cd + 19) / 20) + "s") : ((int) tech.baseNenCost() + " aura");
            g.drawCenteredString(this.font, Component.literal(sub), px, py + 2,
                    isHov ? NenUI.GOLD : 0xFF888899);
        }
    }
}
