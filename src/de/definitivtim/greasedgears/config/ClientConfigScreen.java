// © 2026 DefinitivTim
package de.definitivtim.greasedgears.config;

import java.util.function.Supplier;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client only: adds the Config button in the mod list, using the config screen that ships with NeoForge. */
public final class ClientConfigScreen {
    private ClientConfigScreen() {}

    public static void register(ModContainer container) {
        Supplier<IConfigScreenFactory> factory = () -> (mod, parent) -> new ConfigurationScreen(mod, parent);
        container.registerExtensionPoint(IConfigScreenFactory.class, factory);
    }
}
