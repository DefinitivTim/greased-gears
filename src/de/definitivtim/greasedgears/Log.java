// © 2026 DefinitivTim
package de.definitivtim.greasedgears;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Logs through the game logger so lines end up in latest.log. */
public final class Log {
    private static final Logger LOGGER = LoggerFactory.getLogger("GreasedGears");

    private Log() {}

    public static void info(String msg) {
        LOGGER.info(msg);
    }

    public static void warn(String msg) {
        LOGGER.warn(msg);
    }
}
