package com.myhunterxh.client.render;

import com.mojang.blaze3d.platform.NativeImage;

/** Los colores del mod van en 0xAARRGGBB y las imágenes de Minecraft guardan el rojo y el azul al revés: aquí se cambian. */
public final class Pixels {

    private Pixels() {}

    public static void set(NativeImage image, int x, int y, int argb) { image.setPixelRGBA(x, y, swap(argb)); }

    public static int get(NativeImage image, int x, int y) { return swap(image.getPixelRGBA(x, y)); }

    private static int swap(int c) { return c & 0xFF00FF00 | c >> 16 & 0xFF | (c & 0xFF) << 16; }
}
