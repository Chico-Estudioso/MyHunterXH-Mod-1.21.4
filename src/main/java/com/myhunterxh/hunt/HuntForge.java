package com.myhunterxh.hunt;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.config.NenConfig;
import com.myhunterxh.common.registry.ModBlocks;
import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.common.registry.ModSounds;
import com.myhunterxh.items.HuntArmorItem;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.items.HuntPartItem;
import com.myhunterxh.nen.capability.NenCapabilityProvider;
import com.myhunterxh.prestige.Mineral;
import com.myhunterxh.prestige.Pouch;
import com.myhunterxh.prestige.PrestigeTool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.ArmorItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * La forja de caza: qué se puede hacer con las piezas y cómo sale. El equipo hereda la letra más baja de lo que lleva dentro, y de
 * A en adelante pide además el trofeo de una alfa.
 */
public final class HuntForge {

    /** De cada letra (D a SS): defensa del conjunto entero, dureza por pieza y durabilidad. Como referencia, hierro 15, diamante 20 y 2. */
    private static final double[] DEFENSE = {10, 14, 17, 20, 21, 23};
    private static final double[] TOUGHNESS = {0, 0, 1, 2, 3, 3.5};
    private static final int[] DURABILITY = {12, 18, 26, 34, 42, 52};
    private static final int[] WEAPON_USES = {250, 450, 800, 1500, 2100, 2800};

    /** Los trofeos: cualquiera sirve. */
    public static final List<Supplier<Item>> TROPHIES = List.of(ModItems.FIRE_ROACH_LEG::get, ModItems.NIGHT_FRAGMENT::get, ModItems.WHITE_TIGER_CLAWS::get,
            ModItems.SILVERWHITE_HIDE::get, ModItems.LIGHT_FATE_THREAD::get, ModItems.STALKER_JAW::get, ModItems.CRAWLING_WORM_TOOTH::get);

    /**
     * Algo que se puede forjar.
     *
     * @param group nombre del conjunto, para agrupar en la pantalla
     */
    public record Recipe(String id, String group, Supplier<Item> result, PartKind main, int mainCount, PartKind extra, int extraCount) {

        public ItemStack preview(Grade grade) { return HuntForge.finish(new ItemStack(result.get()), grade); }
    }

    private static final List<Recipe> RECIPES = new ArrayList<>();

    private HuntForge() {}

    public static List<Recipe> recipes() {
        if (RECIPES.isEmpty()) {
            weapon("fang_dagger", PartKind.FANG, 3, PartKind.BONE, 1);
            weapon("claw_blade", PartKind.CLAW, 3, PartKind.HIDE, 1);
            weapon("horn_spear", PartKind.HORN, 2, PartKind.BONE, 2);
            for (HuntSet set : HuntSet.values()) {
                armor(set, ArmorItem.Type.HELMET, 2, 1);
                armor(set, ArmorItem.Type.CHESTPLATE, 4, 2);
                armor(set, ArmorItem.Type.LEGGINGS, 3, 2);
                armor(set, ArmorItem.Type.BOOTS, 2, 1);
            }
        }
        return RECIPES;
    }

    private static void weapon(String id, PartKind main, int n, PartKind extra, int m) {
        RECIPES.add(new Recipe(id, "huntset.myhunterxh.weapons", () -> ModItems.HUNT_WEAPONS.get(id).get(), main, n, extra, m));
    }

    private static void armor(HuntSet set, ArmorItem.Type type, int n, int m) {
        String id = set.id + "_" + type.getName();
        RECIPES.add(new Recipe(id, set.key(), () -> ModItems.HUNT_ARMOR.get(id).get(), set.main, n, set.extra, m));
    }

    public static Recipe byId(String id) {
        for (Recipe r : recipes()) if (r.id().equals(id)) return r;
        return null;
    }

    /** Para qué sirve una parte, para su letrero. */
    public static List<Component> usesOf(PartKind kind) {
        List<Component> out = new ArrayList<>();
        for (HuntSet set : HuntSet.values()) if (set.main == kind || set.extra == kind) out.add(Component.translatable(set.key()));
        for (Recipe r : recipes()) {
            if (r.group().endsWith("weapons") && (r.main() == kind || r.extra() == kind)) out.add(r.result().get().getName(new ItemStack(r.result().get())));
        }
        return out;
    }

    // ── Con qué se cuenta ────────────────────────────────────

    /** Piezas de esa parte que tiene, de esa letra o mejores. Cuenta lo del Zurrón de ecos. */
    public static int count(Player p, PartKind kind, Grade atLeast) { return Pouch.count(p, Pouch.parts(kind, atLeast)); }

    public static boolean needsTrophy(Grade grade) { return grade.atLeast(Grade.A); }

    public static boolean isTrophy(ItemStack stack) { return TROPHIES.stream().anyMatch(t -> stack.is(t.get())); }

    public static int trophies(Player p) { return Pouch.count(p, HuntForge::isTrophy); }

    public static boolean canMake(Player p, Recipe r, Grade grade) {
        return p.isCreative() || count(p, r.main(), grade) >= r.mainCount() && count(p, r.extra(), grade) >= r.extraCount()
                && (!needsTrophy(grade) || trophies(p) > 0);
    }

    // ── Forjar ─────────────────────────────────────────────

    /** {@code order} es "receta:letra". */
    public static void make(ServerPlayer p, String order) {
        int cut = order.lastIndexOf(':');
        if (cut < 0) return;
        Recipe r = byId(order.substring(0, cut));
        Grade grade = null;
        for (Grade g : Grade.values()) if (g.name().equals(order.substring(cut + 1))) grade = g;
        if (r == null || grade == null || !nearForge(p) || !canMake(p, r, grade)) return;
        if (!p.isCreative()) {
            spend(p, r.main(), r.mainCount(), grade);
            spend(p, r.extra(), r.extraCount(), grade);
            if (needsTrophy(grade)) Pouch.spend(p, HuntForge::isTrophy, 1);
        }
        Harvest.give(p, r.preview(grade));
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("block.smithing_table.use"), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Gasta primero las peores que valgan: las buenas se quedan para otra cosa. */
    public static void spend(Player p, PartKind kind, int count, Grade atLeast) {
        for (int g = atLeast.ordinal(); g < Grade.values().length && count > 0; g++) {
            Grade one = Grade.of(g);
            count = Pouch.spend(p, s -> HuntGrade.of(s) == one && Pouch.parts(kind, one).test(s), count);
        }
    }

    /** Tiene una forja cerca, o la lleva en el Bolsillo del vacío. */
    private static boolean nearForge(ServerPlayer p) {
        if (NenCapabilityProvider.get(p).prestige().owns(PrestigeTool.BOLSILLO)) return true;
        for (BlockPos pos : BlockPos.betweenClosed(p.blockPosition().offset(-6, -4, -6), p.blockPosition().offset(6, 5, 6))) {
            if (p.level().getBlockState(pos).is(ModBlocks.NEN_FORGE.get())) return true;
        }
        return false;
    }

    // ── Temple ─────────────────────────────────────────

    /** El mineral que pide el siguiente grado de una pieza, o null si ya no admite más. */
    public static Mineral nextTemper(ItemStack stack) {
        return isGear(stack) ? Mineral.of(HuntGrade.temper(stack) + 1) : null;
    }

    public static boolean isGear(ItemStack stack) { return HuntGrade.of(stack) != null && !(stack.getItem() instanceof HuntPartItem); }

    public static boolean canTemper(Player p, ItemStack stack) {
        Mineral m = nextTemper(stack);
        return m != null && (p.isCreative() || Pouch.count(p, s -> s.is(m.item())) >= NenConfig.COMMON.temperCost.get());
    }

    /** Sube un grado la pieza que hay en ese hueco del inventario. */
    public static void temper(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= p.getInventory().getContainerSize() || !nearForge(p)) return;
        ItemStack stack = p.getInventory().getItem(slot);
        if (!canTemper(p, stack)) return;
        Mineral m = nextTemper(stack);
        if (!p.isCreative()) Pouch.spend(p, s -> s.is(m.item()), NenConfig.COMMON.temperCost.get());
        temperTo(stack, m.prestige);
        p.getInventory().setChanged();
        p.level().playSound(null, p.blockPosition(), ModSounds.vanilla("block.smithing_table.use"), SoundSource.PLAYERS, 1.0F, 0.8F + m.prestige * 0.12F);
    }

    /** Deja la pieza en ese grado. */
    public static ItemStack temperTo(ItemStack stack, int temper) {
        HuntGrade.setTemper(stack, temper);
        return finish(stack, HuntGrade.of(stack));
    }

    /** Lo que multiplica el temple todo lo que da una pieza. */
    public static double temperPower(int temper) { return 1 + NenConfig.COMMON.temperStep.get() * temper; }

    // ── Cómo sale ─────────────────────────────────────────────

    /** Le pone su letra y todo lo que da. */
    public static ItemStack finish(ItemStack stack, Grade grade) {
        HuntGrade.set(stack, grade);
        int g = grade.ordinal(), temper = HuntGrade.temper(stack);
        double more = temperPower(temper);
        ItemAttributeModifiers.Builder mods = ItemAttributeModifiers.builder();
        if (stack.getItem() instanceof HuntArmorItem armor) {
            EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(armor.armorType().getSlot());
            String at = armor.armorType().getName();
            add(mods, Attributes.ARMOR, "armor_" + at, DEFENSE[g] * share(armor.armorType()) * more, AttributeModifier.Operation.ADD_VALUE, slot);
            add(mods, Attributes.ARMOR_TOUGHNESS, "tough_" + at, TOUGHNESS[g] * more, AttributeModifier.Operation.ADD_VALUE, slot);
            double bonus = armor.set().bonus(grade) * more;
            switch (armor.set()) {
                case BEAST -> add(mods, Attributes.ATTACK_DAMAGE, "beast_" + at, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, slot);
                case SCALE -> add(mods, Attributes.KNOCKBACK_RESISTANCE, "scale_" + at, bonus, AttributeModifier.Operation.ADD_VALUE, slot);
                case SILK -> add(mods, Attributes.MOVEMENT_SPEED, "silk_" + at, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, slot);
                case SPECTER -> { } // el aura máxima no es un atributo de Minecraft: la suma HuntGear
            }
            stack.set(DataComponents.MAX_DAMAGE, (int) Math.round(armor.armorType().getDurability(DURABILITY[g]) * more));
        } else {
            ModItems.HuntWeapon w = ModItems.HuntWeapon.of(stack.getItem());
            if (w == null) return stack;
            mods.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, w.damage()[g] * more - 1, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
            mods.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, w.speed() - 4, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
            add(mods, Attributes.ENTITY_INTERACTION_RANGE, "hunt_reach", w.reach(), AttributeModifier.Operation.ADD_VALUE, EquipmentSlotGroup.MAINHAND);
            stack.set(DataComponents.MAX_DAMAGE, (int) Math.round(WEAPON_USES[g] * more));
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, mods.build());
        return stack;
    }

    /** Parte de la defensa del conjunto que pone cada pieza, como en las armaduras de Minecraft. */
    private static double share(ArmorItem.Type type) {
        return switch (type) {
            case CHESTPLATE -> 0.40;
            case LEGGINGS -> 0.30;
            default -> 0.15;
        };
    }

    private static void add(ItemAttributeModifiers.Builder mods, Holder<Attribute> attribute, String id, double value,
                            AttributeModifier.Operation op, EquipmentSlotGroup slot) {
        if (value == 0) return;
        ResourceLocation key = MyHunterXH.id("hunt_" + id);
        mods.add(attribute, new AttributeModifier(key, value, op), slot);
    }
}
