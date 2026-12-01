package pl.dcplugins.crates.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Wspólne narzędzia do budowania komponentów tekstowych.
 * Zasada: <italic:false> dla nazw/lore itemów jest zawsze wymuszane tutaj w kodzie,
 * NIGDY w plikach konfiguracyjnych.
 */
public final class TextUtil {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private TextUtil() {
    }

    public static Component parse(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        return MM.deserialize(raw);
    }

    public static Component parse(String raw, TagResolver... resolvers) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        return MM.deserialize(raw, resolvers);
    }

    public static Component parse(String raw, Map<String, String> placeholders) {
        TagResolver.Builder builder = TagResolver.builder();
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            builder.resolver(Placeholder.parsed(entry.getKey(), entry.getValue()));
        }
        return parse(raw, builder.build());
    }

    /**
     * Nazwa itemu MUSI zawsze mieć wymuszone italic:false wprost w Javie.
     */
    public static Component itemName(String raw) {
        return parse(raw).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    }

    public static Component itemName(String raw, Map<String, String> placeholders) {
        return parse(raw, placeholders).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    }

    /**
     * Linia lore MUSI zawsze mieć wymuszone italic:false wprost w Javie.
     */
    public static Component loreLine(String raw) {
        return parse(raw).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    }

    public static Map<String, String> placeholders() {
        return new LinkedHashMap<>();
    }
}
