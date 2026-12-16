package xyz.duckycash.ssk;

import java.util.Locale;

/** Supported horizontal distributions for random spawn candidates. */
enum SpawnShape {
    CIRCLE,
    SQUARE;

    static SpawnShape from(String value) {
        if (value == null) return CIRCLE;
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return CIRCLE;
        }
    }
}
