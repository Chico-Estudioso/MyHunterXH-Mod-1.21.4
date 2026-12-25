package com.myhunterxh.quimera;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Receta de la Mesa de Alquimia (Ciencia Quimera), de <b>ranuras temáticas fijas</b>: una lista de
 * ingredientes (cada uno un predicado sobre el ItemStack + un item de muestra para la UI + una
 * cantidad) y una salida. Diseñada para ampliarse a recetas complejas (hasta 3 viales + 3
 * ingredientes + 3 cristales, con cantidades altas).
 */
public record AlchemyRecipe(String id, Group group, List<Ingredient> ingredients, Supplier<ItemStack> output) {

    /** Las pestañas de la Mesa. */
    public enum Group { ESENCIAS, PREPARADOS, VENDAS }


    /** Un ingrediente temático: qué acepta, qué mostrar y cuánto hace falta. */
    public record Ingredient(Predicate<ItemStack> match, Item display, int count, Component name) {

        /** Con el nombre del objeto que lo enseña. */
        public Ingredient(Predicate<ItemStack> match, Item display, int count) { this(match, display, count, null); }

        public Component label() { return name != null ? name : new ItemStack(display).getHoverName(); }

        /** Ingrediente de un item concreto. */
        public static Ingredient of(Item item, int count) {
            return new Ingredient(s -> s.is(item), item, count);
        }
    }

    /** Salida fresca de la receta (nuevo stack cada vez). */
    public ItemStack outputStack() {
        return output.get();
    }
}
