package com.myhunterxh.compat.jei;

import com.myhunterxh.MyHunterXH;
import com.myhunterxh.common.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

/**
 * Plugin de JEI para MyHunterXH. Las recetas del mod son todas de tipos vanilla
 * (crafteo, fundicion, cortado), asi que JEI ya las muestra solo. Aqui anadimos
 * paginas de informacion (pestana "i") para los coleccionables sin receta, explicando
 * que son y como obtenerlos. Solo se carga en cliente (JEI descubre @JeiPlugin alli).
 */
@JeiPlugin
public class JeiCompatPlugin implements IModPlugin {

    private static final ResourceLocation ID = MyHunterXH.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        info(registration, ModItems.AURA_GEM.get(), "aura_gem");
        info(registration, ModItems.STAR_FRAGMENT.get(), "star_fragment");
        info(registration, ModItems.CONJURE_BLUEPRINT.get(), "conjure_blueprint");
        info(registration, ModItems.PHANTOM_BROOCH.get(), "phantom_brooch");
        info(registration, ModItems.HUNTER_LICENSE_GOLD.get(), "hunter_license_gold");
        info(registration, ModItems.NEN_GEM.get(), "nen_gem");
        info(registration, ModItems.NEN_DICE.get(), "nen_dice");
        info(registration, ModItems.AURA_VIAL.get(), "aura_vial");
        info(registration, ModItems.NEN_BANDAGES.get(), "nen_bandages");
        info(registration, ModItems.CHAIN_JAIL_LINK.get(), "chain_jail_link");
        info(registration, ModItems.NEN_IMBUED_TOKEN.get(), "nen_imbued_token");
    }

    /** Registra la pagina de informacion de un item con su clave de traduccion. */
    private static void info(IRecipeRegistration registration, ItemLike item, String key) {
        registration.addIngredientInfo(item,
                Component.translatable("jei.myhunterxh." + key + ".info"));
    }
}
