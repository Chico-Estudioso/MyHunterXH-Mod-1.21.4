package com.myhunterxh.quimera;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.hatsu.MentorRank;
import com.myhunterxh.nen.NenType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** Las sedas (una por tipo) y las estatuas de esencia (una por tipo y rango). */
public final class Essences {

    private Essences() {}

    public static Item silk(NenType type) { return item("ligament_silk_" + type.getSerialName()); }

    public static Item statue(NenType type, MentorRank rank) {
        return item("essence_statue_" + type.getSerialName() + switch (rank) {
            case PRINCIPIANTE -> "";
            case AVANZADO -> "_advanced";
            case MAESTRO -> "_master";
        });
    }

    private static Item item(String id) { return BuiltInRegistries.ITEM.getValue(MyHunterXH.id(id)); }

    /** ¿Lleva encima la estatua de ese tipo y rango? Vale por los usos que pide la técnica anterior de la rama. */
    public static boolean carriesStatue(Player p, NenType type, MentorRank rank) { return p.getInventory().countItem(statue(type, rank)) > 0; }

    // ── Lo que dicen ──────────────────────────────────────────────────────────

    private static Component name(NenType type) { return Component.translatable("nen.myhunterxh.type." + type.getSerialName()); }

    public static Component silkText(NenType type) { return Component.translatable("quimera.myhunterxh.silk", name(type)); }

    public static Component statueText(NenType type, MentorRank rank) {
        return Component.translatable("quimera.myhunterxh.statue", name(type), Component.translatable("quimera.myhunterxh.rank." + rank.name().toLowerCase(java.util.Locale.ROOT)));
    }

    public static Component breathText(String calamity) { return Component.translatable("quimera.myhunterxh.breath", Component.translatable("calamity.myhunterxh." + calamity)); }
}
