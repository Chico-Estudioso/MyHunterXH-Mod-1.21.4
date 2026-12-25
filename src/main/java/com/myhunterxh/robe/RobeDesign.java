package com.myhunterxh.robe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** Una túnica pintada. No cambia: quien la edita es {@link RobeDraft}. */
public final class RobeDesign {

    /** Una pegatina puesta: su esquina, en píxeles de {@link RobeZone#BODY}. Puede dar la vuelta por el costado. */
    public record Placed(Sticker sticker, int x, int y) {}

    public static final RobeDesign BLANK = new RobeDesign(new byte[RobeZone.TOTAL], RobeCut.FACE, true, List.of());

    private final byte[] pixels;
    private final RobeCut cut;
    private final boolean collar;
    private final List<Placed> stickers;

    /** Se queda con {@code pixels}: quien llama no lo vuelve a tocar. */
    RobeDesign(byte[] pixels, RobeCut cut, boolean collar, List<Placed> stickers) {
        this.pixels = pixels;
        this.cut = cut;
        this.collar = collar;
        this.stickers = List.copyOf(stickers);
    }

    /** No se toca: es el original. */
    public byte[] pixels() { return pixels; }
    public RobeCut cut() { return cut; }
    public boolean collar() { return collar; }
    public List<Placed> stickers() { return stickers; }

    /** La misma, solo con las pegatinas que están en {@code owned}, sin repetir y sin pasarse del tope. */
    public RobeDesign only(Collection<Sticker> owned) {
        List<Placed> kept = new ArrayList<>();
        for (Placed p : stickers) {
            if (kept.size() < Sticker.MAX && owned.contains(p.sticker()) && kept.stream().noneMatch(k -> k.sticker() == p.sticker())) kept.add(p);
        }
        return kept.equals(stickers) ? this : new RobeDesign(pixels, cut, collar, kept);
    }

    // ── Guardar y mandar ──────────────────────────────────────────────────────

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putByteArray("pixels", pack(pixels));
        tag.putString("cut", cut.name());
        tag.putBoolean("collar", collar);
        ListTag list = new ListTag();
        for (Placed p : stickers) {
            CompoundTag one = new CompoundTag();
            one.putString("id", p.sticker().id());
            one.putByte("x", (byte) p.x());
            one.putByte("y", (byte) p.y());
            list.add(one);
        }
        tag.put("stickers", list);
        return tag;
    }

    /** Lo que no tenga sentido se cae: esto también lee lo que manda un cliente. */
    public static RobeDesign load(CompoundTag tag) {
        if (!tag.contains("pixels", Tag.TAG_BYTE_ARRAY)) return BLANK;
        byte[] pixels = unpack(tag.getByteArray("pixels"));
        List<Placed> stickers = new ArrayList<>();
        ListTag list = tag.getList("stickers", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(Sticker.MAX, list.size()); i++) {
            CompoundTag one = list.getCompound(i);
            Sticker sticker = Sticker.byId(one.getString("id"));
            if (sticker != null) stickers.add(place(sticker, one.getByte("x"), one.getByte("y")));
        }
        return new RobeDesign(pixels, RobeCut.byName(tag.getString("cut")), tag.getBoolean("collar"), stickers);
    }

    static Placed place(Sticker sticker, int x, int y) {
        return new Placed(sticker, Math.floorMod(x, RobeZone.BODY.w), Math.clamp(y, 0, RobeZone.BODY.h - Sticker.SIZE));
    }

    private static byte[] pack(byte[] raw) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(raw);
            deflater.finish();
            byte[] out = new byte[raw.length + 64];
            return Arrays.copyOf(out, deflater.deflate(out));
        } finally {
            deflater.end();
        }
    }

    private static byte[] unpack(byte[] packed) {
        byte[] out = new byte[RobeZone.TOTAL];
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(packed);
            if (inflater.inflate(out) != out.length) return new byte[RobeZone.TOTAL]; // de otra medida: en blanco
        } catch (DataFormatException e) {
            return new byte[RobeZone.TOTAL];
        } finally {
            inflater.end();
        }
        for (int i = 0; i < out.length; i++) if (out[i] < 0 || out[i] > RobePalette.COUNT) out[i] = 0;
        return out;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RobeDesign d && cut == d.cut && collar == d.collar && stickers.equals(d.stickers) && Arrays.equals(pixels, d.pixels);
    }

    @Override
    public int hashCode() { return Arrays.hashCode(pixels) * 31 + stickers.hashCode(); }
}
