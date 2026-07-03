package com.myhunterxh.hatsu.custom;

import com.myhunterxh.hatsu.HatsuCastMode;
import com.myhunterxh.hatsu.NenZone;
import com.myhunterxh.nen.NenType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Base64;

/**
 * Definición serializable de un Hatsu creado por el jugador. Es puramente datos: los efectos elegidos
 * (uno o varios) más un juego de parámetros ajustables (daño, alcance, radio, velocidad, duración…),
 * el tipo de Nen, el modo de casteo, coste/enfriamiento y color de acento. Se guarda en la capability
 * (NBT), se sincroniza al cliente y se puede <b>exportar/importar</b> como texto compartible (Base64).
 */
public record CustomHatsuData(
        String name,
        NenType type,
        HatsuCastMode castMode,
        List<CustomEffect> effects,
        float damage,
        double range,
        double radius,
        float speed,
        int durationTicks,
        int pierce,
        int jumps,
        boolean homing,
        float lifesteal,
        double pullStrength,
        int craterRadius,
        NenZone.Kind zoneKind,
        float baseCost,
        int cooldownTicks,
        int accentColor,
        List<Counterpart> counterparts,
        AnimStyle animStyle,
        double knockback,
        int multishot,
        float selfHeal,
        boolean selfBuff,
        double beamAngle,
        double chainRange) {

    /** Definición inicial por defecto para una técnica nueva del tipo dado (un proyectil sencillo). */
    public static CustomHatsuData defaultFor(NenType type) {
        return new CustomHatsuData(
                "Hatsu propio", type, HatsuCastMode.INSTANT,
                new ArrayList<>(List.of(CustomEffect.PROJECTILE)),
                6.0F,    // damage
                24.0,    // range
                3.0,     // radius
                1.4F,    // speed
                80,      // durationTicks
                0,       // pierce
                0,       // jumps
                false,   // homing
                0.0F,    // lifesteal
                0.6,     // pullStrength
                0,       // craterRadius
                NenZone.Kind.FIRE,
                20.0F,   // baseCost
                60,      // cooldownTicks
                type.getColor(),
                new ArrayList<>(),
                AnimStyle.SPIRAL,
                0.0, 0, 0.0F, false,
                22.0, 6.0);
    }

    public CompoundTag toNbt() {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putString("type", type.getSerialName());
        t.putString("castMode", castMode.name());
        ListTag fx = new ListTag();
        for (CustomEffect e : effects) fx.add(StringTag.valueOf(e.key()));
        t.put("effects", fx);
        t.putFloat("damage", damage);
        t.putDouble("range", range);
        t.putDouble("radius", radius);
        t.putFloat("speed", speed);
        t.putInt("duration", durationTicks);
        t.putInt("pierce", pierce);
        t.putInt("jumps", jumps);
        t.putBoolean("homing", homing);
        t.putFloat("lifesteal", lifesteal);
        t.putDouble("pullStrength", pullStrength);
        t.putInt("craterRadius", craterRadius);
        t.putString("zoneKind", zoneKind.name());
        t.putFloat("baseCost", baseCost);
        t.putInt("cooldown", cooldownTicks);
        t.putInt("accent", accentColor);
        ListTag cps = new ListTag();
        for (Counterpart c : counterparts) cps.add(StringTag.valueOf(c.key()));
        t.put("counterparts", cps);
        t.putString("anim", animStyle.key());
        t.putDouble("knockback", knockback);
        t.putInt("multishot", multishot);
        t.putFloat("selfHeal", selfHeal);
        t.putBoolean("selfBuff", selfBuff);
        t.putDouble("beamAngle", beamAngle);
        t.putDouble("chainRange", chainRange);
        return t;
    }

    public static CustomHatsuData fromNbt(CompoundTag t) {
        NenType type = NenType.byName(t.getString("type"));
        List<CustomEffect> fx = new ArrayList<>();
        ListTag fxTag = t.getList("effects", Tag.TAG_STRING);
        for (int i = 0; i < fxTag.size(); i++) {
            CustomEffect e = CustomEffect.byKey(fxTag.getString(i));
            if (e != null) fx.add(e);
        }
        if (fx.isEmpty()) fx.add(CustomEffect.PROJECTILE);
        List<Counterpart> cps = new ArrayList<>();
        ListTag cpTag = t.getList("counterparts", Tag.TAG_STRING);
        for (int i = 0; i < cpTag.size(); i++) {
            Counterpart c = Counterpart.byKey(cpTag.getString(i));
            if (c != null) cps.add(c);
        }
        return new CustomHatsuData(
                t.getString("name"),
                type,
                enumOr(HatsuCastMode.class, t.getString("castMode"), HatsuCastMode.INSTANT),
                fx,
                t.getFloat("damage"),
                t.getDouble("range"),
                t.getDouble("radius"),
                t.getFloat("speed"),
                t.getInt("duration"),
                t.getInt("pierce"),
                t.getInt("jumps"),
                t.getBoolean("homing"),
                t.getFloat("lifesteal"),
                t.getDouble("pullStrength"),
                t.getInt("craterRadius"),
                enumOr(NenZone.Kind.class, t.getString("zoneKind"), NenZone.Kind.FIRE),
                t.getFloat("baseCost"),
                t.getInt("cooldown"),
                t.getInt("accent"),
                cps,
                AnimStyle.byKey(t.getString("anim")),
                t.getDouble("knockback"),
                t.getInt("multishot"),
                t.getFloat("selfHeal"),
                t.getBoolean("selfBuff"),
                t.contains("beamAngle") ? t.getDouble("beamAngle") : 22.0,
                t.contains("chainRange") ? t.getDouble("chainRange") : 6.0);
    }

    /** Código compartible (Base64 del NBT en formato texto SNBT). */
    public String export() {
        String snbt = toNbt().toString();
        return Base64.getEncoder().encodeToString(snbt.getBytes(StandardCharsets.UTF_8));
    }

    /** Reconstruye una definición desde un código exportado, o {@code null} si no es válido. */
    public static CustomHatsuData importFrom(String code) {
        try {
            String snbt = new String(Base64.getDecoder().decode(code.trim()), StandardCharsets.UTF_8);
            return fromNbt(TagParser.parseTag(snbt));
        } catch (Exception e) {
            return null;
        }
    }

    private static <E extends Enum<E>> E enumOr(Class<E> cls, String name, E fallback) {
        try {
            return Enum.valueOf(cls, name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
