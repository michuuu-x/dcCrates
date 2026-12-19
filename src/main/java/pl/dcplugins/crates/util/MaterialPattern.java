package pl.dcplugins.crates.util;

import org.bukkit.Material;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Nazwa materiału z configu, także z gwiazdką ({@code *_LOG}, {@code *SHULKER_BOX}, {@code TEST_*}).
 * Wielkość liter i prefiks {@code minecraft:} nie mają znaczenia.
 */
public final class MaterialPattern {

    private final Pattern pattern;

    private MaterialPattern(Pattern pattern) {
        this.pattern = pattern;
    }

    public static MaterialPattern of(String raw) {
        StringBuilder regex = new StringBuilder();
        for (String part : normalize(raw).split("\\*", -1)) {
            if (!regex.isEmpty()) regex.append(".*");
            regex.append(Pattern.quote(part));
        }
        return new MaterialPattern(Pattern.compile(regex.toString()));
    }

    /** {@code minecraft:oak_log} / {@code oak_log} -> {@code OAK_LOG}. */
    public static String normalize(String raw) {
        String name = raw.trim().toUpperCase(Locale.ROOT);
        if (name.startsWith("MINECRAFT:")) name = name.substring("MINECRAFT:".length());
        return name;
    }

    public boolean matches(Material material) {
        return pattern.matcher(material.name()).matches();
    }
}
