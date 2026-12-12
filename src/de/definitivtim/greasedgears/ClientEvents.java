// © 2026 DefinitivTim
package de.definitivtim.greasedgears;

import de.definitivtim.greasedgears.flush.GenericFlushGuard;
import de.definitivtim.greasedgears.scope.Scopes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only event listeners of 0.11.1, kept in a class of their own so the server never loads a client event class.
 * All listeners only open and close spans, they change no event.
 */
final class ClientEvents {
    private ClientEvents() {}

    static void register() {
        try {
            // Highest and lowest priority: the window spans the handlers of (nearly) all other mods.
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, RenderLevelStageEvent.class, e -> GenericFlushGuard.stageStart(e.getStage()));
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, RenderLevelStageEvent.class, e -> GenericFlushGuard.stageEnd());
        } catch (Throwable t) {
            Log.info("[Greased Gears] render stage listeners could not be registered, genericFlushGuard stays off: " + t);
        }
        try {
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ClientTickEvent.Pre.class, e -> Scopes.tickStart());
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ClientTickEvent.Post.class, e -> Scopes.tickEnd());
        } catch (Throwable t) {
            Log.info("[Greased Gears] client tick listeners could not be registered, subtleEffectsConfigTickCache stays off: " + t);
        }
    }
}
