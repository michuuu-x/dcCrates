package pl.dcplugins.crates.util;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;

/**
 * Rozwiązuje nazwę dźwięku z configu na obiekt {@link Sound} przez {@link Registry#SOUNDS}
 * zamiast przestarzałego (oznaczonego do usunięcia) {@code Sound.valueOf(String)}.
 * <p>
 * Akceptuje zarówno nowy format klucza rejestru (np. {@code entity.player.levelup} lub
 * {@code minecraft:entity.player.levelup}), jak i stary format nazwy enum
 * (np. {@code ENTITY_PLAYER_LEVELUP}) używany we wcześniejszych wersjach config.yml -
 * dzięki temu istniejące configi administratorów nie przestają działać.
 */
public final class SoundUtil {

    private SoundUtil() {
    }

    public static Sound resolve(String raw, Sound fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        // Stary styl nazw enum (SCREAMING_SNAKE_CASE) odpowiadał kluczowi rejestru
        // z podkreślnikami zamienionymi na kropki i małymi literami, np.
        // "ENTITY_PLAYER_LEVELUP" -> "entity.player.levelup".
        String normalized = raw.trim().toLowerCase().replace('_', '.');
        String fullKey = normalized.contains(":") ? normalized : "minecraft:" + normalized;

        NamespacedKey key = NamespacedKey.fromString(fullKey);
        if (key != null) {
            Sound sound = Registry.SOUNDS.get(key);
            if (sound != null) {
                return sound;
            }
        }
        return fallback;
    }
}
