package com.myhunterxh.client;

import com.myhunterxh.MyHunterXH;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Lo del mod que solo existe en el cliente: el botón de Configuración de la lista de mods. */
@Mod(value = MyHunterXH.MOD_ID, dist = Dist.CLIENT)
public class MyHunterXHClient {

    public MyHunterXHClient(ModContainer container) { container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new); }
}
