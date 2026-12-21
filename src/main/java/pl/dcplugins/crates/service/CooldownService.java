package pl.dcplugins.crates.service;

import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.model.CooldownRule;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;

/**
 * Liczenie pozostałego czasu cooldownów (nagród i skrzynek) oraz jego zapis tekstem z messages.yml
 * ({@code time.*}, np. "1h 5m 3s"). Tryb DAILY kończy się o godzinie {@code cooldowns.daily-reset-time}.
 */
public class CooldownService {

    private static final long MILLIS = 1000L;
    private static final long MINUTE = 60;
    private static final long HOUR = 60 * MINUTE;
    private static final long DAY = 24 * HOUR;

    private final ConfigManager config;
    private final MessagesManager messages;
    private final NumberFormatter numbers;

    public CooldownService(ConfigManager config, MessagesManager messages, NumberFormatter numbers) {
        this.config = config;
        this.messages = messages;
        this.numbers = numbers;
    }

    /** Ile sekund zostało do końca cooldownu po zdarzeniu z czasu {@code lastMillis} (0 = brak cooldownu). */
    public long remainingSeconds(CooldownRule rule, long lastMillis) {
        if (rule == null || !rule.isActive() || lastMillis <= 0) return 0;
        long now = System.currentTimeMillis();
        long endMillis = switch (rule.mode()) {
            case CUSTOM -> lastMillis + rule.seconds() * MILLIS;
            case DAILY -> nextDailyReset(lastMillis);
            case NONE -> 0;
        };
        return Math.max(0, (endMillis - now + MILLIS - 1) / MILLIS);
    }

    /** Pierwszy reset dzienny po chwili {@code fromMillis}. */
    private long nextDailyReset(long fromMillis) {
        ZoneId zone = config.getCooldownZone();
        LocalTime resetTime = config.getDailyResetTime();
        ZonedDateTime from = Instant.ofEpochMilli(fromMillis).atZone(zone);
        ZonedDateTime reset = from.toLocalDate().atTime(resetTime).atZone(zone);
        if (!reset.isAfter(from)) reset = reset.plusDays(1);
        return reset.toInstant().toEpochMilli();
    }

    /** Czas w formie "1d 2h 3m 4s" (części z messages.yml, zera pomijane). */
    public String format(long seconds) {
        long left = Math.max(0, seconds);
        StringBuilder text = new StringBuilder();
        append(text, "time.days", left / DAY);
        append(text, "time.hours", left % DAY / HOUR);
        append(text, "time.minutes", left % HOUR / MINUTE);
        append(text, "time.seconds", left % MINUTE);
        if (text.isEmpty()) {
            append(text, "time.seconds", 0, true);
        }
        return text.toString();
    }

    /** Opis zasady cooldownu dla edytora: brak / codziennie / czas. */
    public String describe(CooldownRule rule) {
        return switch (rule.mode()) {
            case NONE -> messages.raw("editor.cooldown-none");
            case DAILY -> messages.raw("editor.cooldown-daily");
            case CUSTOM -> format(rule.seconds());
        };
    }

    private void append(StringBuilder text, String path, long value) {
        append(text, path, value, false);
    }

    private void append(StringBuilder text, String path, long value, boolean force) {
        if (value <= 0 && !force) return;
        if (!text.isEmpty()) text.append(messages.raw("time.separator"));
        text.append(messages.raw(path).replace("<value>", numbers.format(value)));
    }

    /** Placeholdery {@code <time>} i {@code <seconds>} dla komunikatów o cooldownie. */
    public Map<String, String> placeholders(long seconds) {
        return Map.of("time", format(seconds), "seconds", numbers.format(seconds));
    }
}
