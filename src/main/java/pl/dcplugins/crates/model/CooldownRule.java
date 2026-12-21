package pl.dcplugins.crates.model;

import java.util.Locale;

/**
 * Cooldown nagrody albo skrzynki. W plikach skrzynek zapisywany jednym słowem:
 * {@code none} (brak), {@code daily} (do następnego resetu dziennego, {@code cooldowns.daily-reset-time}
 * w config.yml) albo liczba sekund (np. {@code 3600}).
 *
 * @param seconds czas cooldownu w trybie {@link Mode#CUSTOM}
 */
public record CooldownRule(Mode mode, long seconds) {

    public enum Mode {
        NONE,
        CUSTOM,
        DAILY
    }

    public static final CooldownRule NONE = new CooldownRule(Mode.NONE, 0);
    public static final CooldownRule DAILY = new CooldownRule(Mode.DAILY, 0);
    private static final String DAILY_WORD = "daily";

    public static CooldownRule custom(long seconds) {
        return seconds > 0 ? new CooldownRule(Mode.CUSTOM, seconds) : NONE;
    }

    /** Wartość z pliku skrzynki; nieznany tekst = brak cooldownu. */
    public static CooldownRule parse(String raw) {
        if (raw == null || raw.isBlank()) return NONE;
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (value.equals(DAILY_WORD)) return DAILY;
        try {
            return custom(Long.parseLong(value));
        } catch (NumberFormatException e) {
            return NONE;
        }
    }

    public String serialize() {
        return switch (mode) {
            case NONE -> "none";
            case DAILY -> DAILY_WORD;
            case CUSTOM -> String.valueOf(seconds);
        };
    }

    public boolean isActive() {
        return mode != Mode.NONE;
    }
}
