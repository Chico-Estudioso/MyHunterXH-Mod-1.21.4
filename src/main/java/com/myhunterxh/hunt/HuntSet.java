package com.myhunterxh.hunt;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.Map;

/** Las cuatro armaduras de caza: con qué se hacen y cuál es su punto fuerte. */
public enum HuntSet {
    BEAST("beast", PartKind.HIDE, PartKind.CLAW, 0xC88C50),
    SCALE("scale", PartKind.SCALE, PartKind.SHELL, 0x5AAA96),
    SILK("silk", PartKind.SILK, PartKind.FEATHER, 0xDCDCF0),
    SPECTER("specter", PartKind.CORE, PartKind.RESIDUE, 0xA078F0);

    public final String id;
    public final PartKind main, extra;
    public final int color;

    HuntSet(String id, PartKind main, PartKind extra, int color) {
        this.id = id;
        this.main = main;
        this.extra = extra;
        this.color = color;
    }

    /** Solo para el aspecto, el sonido y con qué se repara: los números los pone la forja. */
    public ArmorMaterial material() {
        return new ArmorMaterial(15, Map.of(ArmorType.HELMET, 1, ArmorType.CHESTPLATE, 1, ArmorType.LEGGINGS, 1, ArmorType.BOOTS, 1, ArmorType.BODY, 1),
                15, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F, TagKey.create(Registries.ITEM, MyHunterXH.id("hunt_repair_" + id)),
                ResourceKey.create(EquipmentAssets.ROOT_ID, MyHunterXH.id(id)));
    }

    /** Lo que suma una pieza de esa letra a su punto fuerte: con las cuatro en SS, todo lo que da el conjunto. */
    public double bonus(Grade grade) {
        if (grade == null) return 0;
        NenConfig c = NenConfig.COMMON;
        double full = switch (this) {
            case BEAST -> c.huntBeastDamage.get();
            case SCALE -> c.huntScaleKnockback.get();
            case SILK -> c.huntSilkSpeed.get();
            case SPECTER -> c.huntSpecterAura.get();
        };
        return full / 4 * c.huntGradeShare[grade.ordinal()].get();
    }

    public double auraBonus(Grade grade) { return this == SPECTER ? bonus(grade) : 0; }

    public String key() { return "huntset.myhunterxh." + id; }
}
