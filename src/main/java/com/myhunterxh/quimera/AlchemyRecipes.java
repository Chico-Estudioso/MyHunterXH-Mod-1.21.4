package com.myhunterxh.quimera;

import com.myhunterxh.common.registry.ModItems;
import com.myhunterxh.company.Huntmaster;
import com.myhunterxh.hunt.Grade;
import com.myhunterxh.hunt.PartKind;
import com.myhunterxh.hunt.Trick;
import com.myhunterxh.items.HuntGrade;
import com.myhunterxh.nen.NenType;
import com.myhunterxh.nen.capability.INenCapability;
import com.myhunterxh.prestige.Pouch;
import com.myhunterxh.story.underworld.UnderworldStory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Registro y utilidades de las recetas de la Mesa de Alquimia. Las recetas se resuelven leyendo el
 * inventario y el zurrón del jugador (sin BlockEntity): se comprueban los ingredientes, se consumen y se entrega
 * la salida.
 *
 * <p>Primera tanda: (1) vial de aura máxima, (2) álbum de cromos (Card Book), (3) Manzana de Nen.
 */
public final class AlchemyRecipes {

    private static final List<AlchemyRecipe> RECIPES = new ArrayList<>();
    private static final String WORKSHOP_FORMULA = "gacha_token";

    /** Acepta cualquier vial de aura (de cualquier tipo). */
    public static final Predicate<ItemStack> ANY_AURA_VIAL = s -> s.is(ModItems.AURA_VIAL.get());

    private AlchemyRecipes() {}

    public static void init() {
        if (!RECIPES.isEmpty()) return;

        // (1) Vial de Aura Máxima: sube tu aura máxima hasta un tope.
        RECIPES.add(new AlchemyRecipe("aura_max_vial", AlchemyRecipe.Group.ESENCIAS,
                List.of(
                        new AlchemyRecipe.Ingredient(ANY_AURA_VIAL, ModItems.AURA_VIAL.get(), 2),
                        AlchemyRecipe.Ingredient.of(ModItems.RAW_NEN_CRYSTAL.get(), 1),
                        AlchemyRecipe.Ingredient.of(ModItems.NEN_GEM.get(), 1)),
                () -> new ItemStack(ModItems.AURA_MAX_VIAL.get())));

        // (2) Álbum de cromos (Card Book).
        RECIPES.add(new AlchemyRecipe("card_book", AlchemyRecipe.Group.ESENCIAS,
                List.of(
                        new AlchemyRecipe.Ingredient(ANY_AURA_VIAL, ModItems.AURA_VIAL.get(), 1),
                        AlchemyRecipe.Ingredient.of(ModItems.RAW_NEN_CRYSTAL.get(), 2),
                        AlchemyRecipe.Ingredient.of(Items.BOOK, 1)),
                () -> new ItemStack(ModItems.CARD_BOOK.get())));

        // (3) Manzana de Nen: vial de aura (cualquier tipo) + cristal de Nen + manzana.
        RECIPES.add(new AlchemyRecipe("nen_apple", AlchemyRecipe.Group.ESENCIAS,
                List.of(
                        new AlchemyRecipe.Ingredient(ANY_AURA_VIAL, ModItems.AURA_VIAL.get(), 1),
                        AlchemyRecipe.Ingredient.of(ModItems.RAW_NEN_CRYSTAL.get(), 1),
                        AlchemyRecipe.Ingredient.of(Items.APPLE, 1)),
                () -> new ItemStack(ModItems.NEN_APPLE.get())));

        // (4) Mau Quimera: la Ciencia Quimera destila tu instinto y desbloquea el Mau QUIMERA (el
        //     "default mejorado") de TU tipo. No entrega un ítem: el desbloqueo se resuelve aparte en
        //     CraftAlchemyPacket. La salida de aquí es solo la etiqueta que se ve en la mesa.
        RECIPES.add(new AlchemyRecipe("quimera_mau", AlchemyRecipe.Group.ESENCIAS,
                List.of(
                        AlchemyRecipe.Ingredient.of(ModItems.AURA_MAX_VIAL.get(), 3),
                        AlchemyRecipe.Ingredient.of(ModItems.NEN_GEM.get(), 2),
                        AlchemyRecipe.Ingredient.of(ModItems.RAW_NEN_CRYSTAL.get(), 1)),
                () -> new ItemStack(ModItems.AURA_CORE.get())));

        // (5) Fórmula del taller (arco 2, capítulo 7): destilar aura hasta sacar una Ficha de Gacha.
        RECIPES.add(new AlchemyRecipe(WORKSHOP_FORMULA, AlchemyRecipe.Group.ESENCIAS,
                List.of(
                        AlchemyRecipe.Ingredient.of(ModItems.BLOOD_VIAL.get(), 2),
                        new AlchemyRecipe.Ingredient(ANY_AURA_VIAL, ModItems.AURA_VIAL.get(), 2),
                        AlchemyRecipe.Ingredient.of(ModItems.REFINED_NEN_CRYSTAL.get(), 1)),
                () -> new ItemStack(ModItems.GACHA_TOKEN.get())));

        // Preparados: algo básico y un vial de aura.
        prep(Prep.ARROZ, ModItems.BASE_RICE.get(), 4);
        prep(Prep.PAN, ModItems.AURA_WHEAT.get(), 4);
        prep(Prep.TE, ModItems.JASMINE_CRYSTAL.get(), 1);
        prep(Prep.LENTE, ModItems.SILVER_DISC.get(), 1);
        prep(Prep.GOMINOLA, ModItems.QUETELIN_CUBE.get(), 1);

        // Lo que enseña Mauro: con piezas de caza corrientes, un Cebo o un vial.
        RECIPES.add(new AlchemyRecipe("beast_bait", AlchemyRecipe.Group.PREPARADOS, List.of(
                pieces(Grade.D, Grade.C, 2), AlchemyRecipe.Ingredient.of(Items.WHEAT, 1)), () -> new ItemStack(ModItems.BEAST_BAIT.get(), 2)));
        RECIPES.add(new AlchemyRecipe("beast_vial", AlchemyRecipe.Group.PREPARADOS, List.of(
                pieces(Grade.C, Grade.B, 3), AlchemyRecipe.Ingredient.of(Items.GLASS_BOTTLE, 1)), () -> new ItemStack(ModItems.AURA_VIAL.get())));

        // Vendas de ligamento: la seda de un tipo y dos Vendas de Nen.
        for (NenType type : NenType.hexagon()) {
            Prep wrap = Prep.wrap(type);
            RECIPES.add(new AlchemyRecipe(wrap.id, AlchemyRecipe.Group.VENDAS, List.of(
                    AlchemyRecipe.Ingredient.of(Essences.silk(type), 1),
                    AlchemyRecipe.Ingredient.of(ModItems.NEN_BANDAGES.get(), 2)),
                    () -> new ItemStack(wrap.item())));
        }
    }

    private static void prep(Prep prep, Item basic, int count) {
        RECIPES.add(new AlchemyRecipe(prep.id, AlchemyRecipe.Group.PREPARADOS, List.of(
                AlchemyRecipe.Ingredient.of(basic, count),
                new AlchemyRecipe.Ingredient(ANY_AURA_VIAL, ModItems.AURA_VIAL.get(), 1)),
                () -> new ItemStack(prep.item())));
    }

    /** Piezas de bestia entre esas dos letras. Las mejores no entran: que nadie gaste una S sin querer. */
    private static AlchemyRecipe.Ingredient pieces(Grade from, Grade to, int count) {
        return new AlchemyRecipe.Ingredient(s -> Huntmaster.buys(s) && HuntGrade.of(s).atLeast(from) && to.atLeast(HuntGrade.of(s)),
                ModItems.HUNT_PARTS.get(PartKind.HIDE).get(), count, Component.translatable("screen.myhunterxh.alchemy_table.pieces", from.name(), to.name()));
    }

    /** El truco de Mauro que la enseña, o null. */
    public static Trick trickOf(AlchemyRecipe recipe) {
        return switch (recipe.id()) {
            case "beast_bait" -> Trick.CEBO;
            case "beast_vial" -> Trick.DESTILAR;
            default -> null;
        };
    }

    /** ¿Conoce el jugador esta receta? Todas menos la del taller, que se gana en la historia, y las que enseña Mauro. */
    public static boolean isKnown(INenCapability cap, AlchemyRecipe recipe) {
        if (trickOf(recipe) != null) return cap.hunt().knows(trickOf(recipe));
        return !recipe.id().equals(WORKSHOP_FORMULA) || UnderworldStory.knowsWorkshopFormula(cap);
    }

    public static List<AlchemyRecipe> all() {
        init();
        return RECIPES;
    }

    public static AlchemyRecipe byId(String id) {
        init();
        for (AlchemyRecipe r : RECIPES) if (r.id().equals(id)) return r;
        return null;
    }

    // ── Matcher sobre el inventario del jugador ─────────────────────────────────

    public static int count(Player p, Predicate<ItemStack> match) { return Pouch.count(p, match); }

    /** True si el jugador tiene todos los ingredientes de la receta. */
    public static boolean hasIngredients(Player p, AlchemyRecipe recipe) {
        for (AlchemyRecipe.Ingredient ing : recipe.ingredients()) {
            if (count(p, ing.match()) < ing.count()) return false;
        }
        return true;
    }

    /** Consume los ingredientes del inventario (asume que hasIngredients es true). */
    public static void consume(Player p, AlchemyRecipe recipe) {
        for (AlchemyRecipe.Ingredient ing : recipe.ingredients()) {
            int need = ing.count();
            for (Grade grade : Grade.values()) need = Pouch.spend(p, s -> ing.match().test(s) && HuntGrade.of(s) == grade, need); // de las piezas, primero las peores
            Pouch.spend(p, ing.match(), need);
        }
    }
}
