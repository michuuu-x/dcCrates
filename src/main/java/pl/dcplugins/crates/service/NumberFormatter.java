package pl.dcplugins.crates.service;

import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.NumberFormatSettings;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Jedyne miejsce zapisu liczb w GUI i wiadomościach (config.yml: number-formatting): tryb 0 to zapis z separatorami
 * według wzorca, tryb 1 to skrót (1K), tryb 2 to liczba surowa. Formaty nie są bezpieczne wątkowo, dlatego
 * metody są synchronizowane.
 */
public class NumberFormatter {

    private static final int SHORT_MAX_FRACTION_DIGITS = 2;
    /** Od tej wartości zapis skrócony dostaje skrót (1K); mniejsze liczby są zapisywane zwykle. */
    private static final double SHORT_THRESHOLD = 999.995;
    private static final int RAW_SCALE = 4;

    private final ConfigManager config;
    private NumberFormatSettings builtFor;
    private DecimalFormat decimal;
    private NumberFormat compact;
    private NumberFormat belowThreshold;

    public NumberFormatter(ConfigManager config) {
        this.config = config;
    }

    /** Liczba w zapisie wybranym w {@code number-formatting.mode}. */
    public synchronized String format(double value) {
        if (!Double.isFinite(value)) return String.valueOf(value);
        NumberFormatSettings settings = prepare();
        String text = switch (settings.mode()) {
            case NumberFormatSettings.MODE_FORMATTED -> decimal.format(value);
            case NumberFormatSettings.MODE_SHORT ->
                    Math.abs(value) < SHORT_THRESHOLD ? belowThreshold.format(value) : compact.format(value);
            default -> BigDecimal.valueOf(value).setScale(RAW_SCALE, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        };
        // Twarde spacje z formatów językowych (np. "1 tys.") zamieniamy na zwykłe
        return text.replace('\u00A0', ' ').replace('\u202F', ' ');
    }

    private NumberFormatSettings prepare() {
        NumberFormatSettings settings = config.getNumberFormatSettings();
        if (!settings.equals(builtFor)) {
            decimal = new DecimalFormat(settings.formattedPattern(), DecimalFormatSymbols.getInstance(Locale.ROOT));
            compact = NumberFormat.getCompactNumberInstance(settings.shortLocale(), NumberFormat.Style.SHORT);
            compact.setMaximumFractionDigits(SHORT_MAX_FRACTION_DIGITS);
            belowThreshold = NumberFormat.getNumberInstance(settings.shortLocale());
            belowThreshold.setMaximumFractionDigits(SHORT_MAX_FRACTION_DIGITS);
            belowThreshold.setGroupingUsed(false);
            builtFor = settings;
        }
        return settings;
    }
}
