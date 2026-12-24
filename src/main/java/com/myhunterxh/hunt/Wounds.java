package com.myhunterxh.hunt;

import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.hatsu.HatsuTechnique;
import com.myhunterxh.items.HuntWeaponItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;

import java.util.Map;
import java.util.UUID;

/** Con qué se le va quitando la vida a una presa. Se apunta en la propia criatura mientras dura la pelea. */
public final class Wounds {

    private static final String KEY = "HuntWounds";

    /** Hatsus que no hieren solo con aura. */
    private static final Map<String, Wound> TECHNIQUES = Map.ofEntries(
            Map.entry("jajanken_rock", Wound.BLUNT), Map.entry("big_bang_impact", Wound.BLUNT), Map.entry("nen_punch_ranged", Wound.BLUNT),
            Map.entry("nen_roar", Wound.BLUNT), Map.entry("deme_chan", Wound.BLUNT), Map.entry("bungee_gum", Wound.BLUNT),
            Map.entry("bungee_pull", Wound.BLUNT), Map.entry("gravity_well", Wound.BLUNT), Map.entry("terpsichora", Wound.BLUNT),
            Map.entry("jajanken_scissors", Wound.BLADE), Map.entry("ripper_cyclotron", Wound.BLADE), Map.entry("puppeteer_dance", Wound.BLADE),
            Map.entry("pin_needle", Wound.POINT), Map.entry("needle_curse", Wound.POINT), Map.entry("hypnotic_needle", Wound.POINT),
            Map.entry("blood_lance", Wound.POINT), Map.entry("nen_chain", Wound.POINT), Map.entry("judgment_chain", Wound.POINT),
            Map.entry("flame_field", Wound.FIRE), Map.entry("rose_bomb", Wound.FIRE), Map.entry("chain_lightning", Wound.FIRE),
            Map.entry("lightning_palm", Wound.FIRE), Map.entry("electric_dash", Wound.FIRE));

    private Wounds() {}

    public static boolean isOpen(LivingEntity prey) { return prey.getPersistentData().contains(KEY); }

    /** Empieza la caza: quién la abre y si la presa no lo vio venir. */
    public static void open(LivingEntity prey, ServerPlayer hunter, boolean unseen) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("hunter", hunter.getUUID());
        tag.putBoolean("unseen", unseen);
        prey.getPersistentData().put(KEY, tag);
    }

    public static void add(LivingEntity prey, DamageSource source, float amount) {
        CompoundTag tag = prey.getPersistentData().getCompound(KEY);
        Wound kind = kindOf(source);
        float clean = isCleanWeapon(source) ? amount * NenConfig.COMMON.huntWeaponClean.get().floatValue() : 0.0F;
        put(tag, kind, amount - clean);
        put(tag, Wound.CLEAN, clean);
        prey.getPersistentData().put(KEY, tag);
    }

    private static void put(CompoundTag tag, Wound kind, float amount) {
        if (amount > 0) tag.putFloat(kind.id, tag.getFloat(kind.id) + amount);
    }

    public static float[] of(LivingEntity prey) {
        CompoundTag tag = prey.getPersistentData().getCompound(KEY);
        float[] out = new float[Wound.COUNT];
        for (Wound w : Wound.values()) out[w.ordinal()] = tag.getFloat(w.id);
        return out;
    }

    public static boolean unseen(LivingEntity prey) { return prey.getPersistentData().getCompound(KEY).getBoolean("unseen"); }

    public static UUID hunter(LivingEntity prey) {
        CompoundTag tag = prey.getPersistentData().getCompound(KEY);
        return tag.hasUUID("hunter") ? tag.getUUID("hunter") : null;
    }

    private static boolean isCleanWeapon(DamageSource source) {
        return !HatsuTechnique.isCasting() && source.getEntity() == source.getDirectEntity()
                && source.getEntity() instanceof LivingEntity e && e.getMainHandItem().getItem() instanceof HuntWeaponItem;
    }

    /** Qué clase de herida hace ese daño. */
    public static Wound kindOf(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_LIGHTNING)) return Wound.FIRE;
        if (HatsuTechnique.isCasting()) return TECHNIQUES.getOrDefault(HatsuTechnique.casting(), Wound.AURA);
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return Wound.POINT;
        if (source.getEntity() instanceof LivingEntity e && source.getDirectEntity() == e) {
            ItemStack held = e.getMainHandItem();
            if (held.getItem() instanceof HuntWeaponItem w) return w.wound();
            if (held.getItem() instanceof MaceItem) return Wound.BLUNT;
            if (held.getItem() instanceof TridentItem) return Wound.POINT;
            return held.is(ItemTags.SWORDS) || held.is(ItemTags.AXES) ? Wound.BLADE : Wound.BLUNT;
        }
        return source.is(DamageTypeTags.WITCH_RESISTANT_TO) ? Wound.AURA : Wound.BLUNT;
    }
}
