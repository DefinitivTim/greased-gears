// © 2026 DefinitivTim
package de.definitivtim.greasedgears.fzzy;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.scope.Scopes;

/**
 * Switch subtleEffectsConfigTickCache (client, default on), 0.11.1, reworked in 0.11.2.
 *
 * Subtle Effects reads its conditional config values (Fzzy Config ValidatedCondition: walk the conditions with a new
 * iterator, then map the stored value or call the fallback) at about 30 places: spawners in the client tick, but also
 * particles, entity tickers and render hooks inside the frame. 0.11.1 only covered the firefly and biome particle
 * spawners in the tick, so about half of the calls stayed.
 *
 * 0.11.2 caches at the value object itself. Only the ValidatedConditions built by Subtle Effects' ModConfigs are marked
 * (SubtleEffectsConditionMarkMixin); conditions of other mods are never cached. A marked value keeps its last answer
 * together with the span it was computed in; inside the same span (a game frame or a client tick, on the client thread)
 * the answer is reused. Config screens, config syncs and mod state changes happen between spans, so a change is seen in
 * the next span. Other threads always ask Fzzy directly.
 */
public final class ConditionCache {
    private ConditionCache() {}

    private static int checkedSpan = -1;
    private static boolean active;

    /** Counters for the debug test, not used by the game. */
    static int hits, misses;

    /** Added to Fzzy's ValidatedCondition by FzzyConditionCacheMixin. */
    public interface Holder {
        boolean greasedgears$marked();

        void greasedgears$mark();

        int greasedgears$span();

        Object greasedgears$value();

        void greasedgears$store(int span, Object value);
    }

    /** Marks a condition built by Subtle Effects. */
    public static Object mark(Object condition) {
        if (condition instanceof Holder) {
            ((Holder) condition).greasedgears$mark();
        }
        return condition;
    }

    /** The current span if caching is allowed here and now, else -1. */
    private static int span() {
        if (!Scopes.inSpanOnClientThread()) {
            return -1;
        }
        int span = Scopes.spanId;
        if (span != checkedSpan) {
            checkedSpan = span;
            boolean on;
            try {
                on = HookStatus.fzzyConditionComplete && PerfConfig.subtleEffectsConfigTickCache();
            } catch (Throwable t) {
                on = false;
            }
            active = on;
        }
        return active ? span : -1;
    }

    /** Head of ValidatedCondition.get(): true if the holder has an answer for this span. */
    public static boolean has(Holder h) {
        if (!h.greasedgears$marked()) {
            return false;
        }
        int span = span();
        if (span >= 0 && h.greasedgears$span() == span) {
            hits++;
            return true;
        }
        return false;
    }

    /** Return of ValidatedCondition.get(): remembers the answer for this span. */
    public static void store(Holder h, Object value) {
        if (!h.greasedgears$marked()) {
            return;
        }
        int span = span();
        if (span >= 0 && h.greasedgears$span() != span) {
            misses++;
            h.greasedgears$store(span, value);
        }
    }
}
