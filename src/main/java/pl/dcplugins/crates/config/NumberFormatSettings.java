package pl.dcplugins.crates.config;

import java.util.Locale;

/**
 * Zapis liczb w GUI i wiadomościach (config.yml: number-formatting).
 *
 * @param mode             {@link #MODE_FORMATTED}, {@link #MODE_SHORT} albo {@link #MODE_RAW}
 * @param formattedPattern wzorzec {@link java.text.DecimalFormat} dla trybu {@link #MODE_FORMATTED}
 * @param shortLocale      język skrótów dla trybu {@link #MODE_SHORT} (np. en_US: 1K)
 * @param currencySymbol   symbol waluty (dcCrates nie pokazuje cen, klucz jest dla spójności pluginów DcPlugins)
 */
public record NumberFormatSettings(int mode, String formattedPattern, Locale shortLocale, String currencySymbol) {

    /** Zapis z separatorami według wzorca, np. {@code 1,000.42}. */
    public static final int MODE_FORMATTED = 0;
    /** Zapis skrócony, np. {@code 1K}. */
    public static final int MODE_SHORT = 1;
    /** Zapis surowy, np. {@code 1000.4242}. */
    public static final int MODE_RAW = 2;
}
