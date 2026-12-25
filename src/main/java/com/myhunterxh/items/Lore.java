package com.myhunterxh.items;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.List;

/** Descripciones de objeto partidas en líneas cortas: Minecraft solo las parte cuando ya no caben en la pantalla. */
public final class Lore {

    private static final int WIDTH = 44;

    private Lore() {}

    public static void add(List<Component> tooltip, Component text) {
        Style style = text.getStyle();
        String carry = "";
        StringBuilder line = new StringBuilder();
        for (String word : text.getString().split(" ")) {
            if (visible(line) > 0 && visible(line) + 1 + visible(word) > WIDTH) {
                tooltip.add(Component.literal(line.toString()).withStyle(style));
                carry = codes(carry + line);
                line = new StringBuilder(carry);
            } else if (visible(line) > 0) line.append(' ');
            line.append(word);
        }
        tooltip.add(Component.literal(line.toString()).withStyle(style));
    }

    private static int visible(CharSequence s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '§') i++;
            else n++;
        }
        return n;
    }

    /** Los códigos de color que siguen puestos al acabar. */
    private static String codes(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i + 1 < s.length(); i++) {
            if (s.charAt(i) != '§') continue;
            char c = Character.toLowerCase(s.charAt(++i));
            if ("0123456789abcdefr".indexOf(c) >= 0) out.setLength(0);
            if (c != 'r') out.append('§').append(c);
        }
        return out.toString();
    }
}
