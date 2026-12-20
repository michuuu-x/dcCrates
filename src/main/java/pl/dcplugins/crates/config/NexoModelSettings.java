package pl.dcplugins.crates.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Vector;

import java.util.Locale;

/**
 * Ustawienia modeli Nexo na skrzynkach (sekcja "nexo-model" w config.yml): przedmiot Nexo pokazywany
 * encją ItemDisplay nad blokiem skrzynki.
 *
 * @param offset             przesunięcie od środka dolnej ściany bloku, w blokach
 * @param scale              powiększenie przedmiotu
 * @param transform          sposób rysowania przedmiotu (jak w ramce, na głowie, na ziemi...)
 * @param viewRange          mnożnik zasięgu widzenia encji (1.0 = ok. 64 bloki)
 * @param checkIntervalTicks co ile ticków modele są stawiane w załadowanych chunkach
 * @param yawStep            o ile stopni SHIFT + klik w edytorze obraca model
 * @param hiddenBlock        blok skrzynki ustawiany, gdy jako "Materiał bloku" wybrano przedmiot Nexo
 */
public record NexoModelSettings(
        boolean enabled,
        Vector offset,
        float scale,
        ItemDisplay.ItemDisplayTransform transform,
        float viewRange,
        int checkIntervalTicks,
        int yawStep,
        Material hiddenBlock
) {

    public static NexoModelSettings from(ConfigurationSection section) {
        ConfigurationSection s = section != null ? section : new MemoryConfiguration();
        return new NexoModelSettings(
                s.getBoolean("enabled", true),
                new Vector(s.getDouble("offset.x", 0.0), s.getDouble("offset.y", 0.5), s.getDouble("offset.z", 0.0)),
                (float) Math.max(0.01, s.getDouble("scale", 1.0)),
                transform(s.getString("display-transform", "NONE")),
                (float) Math.max(0.01, s.getDouble("view-range", 1.0)),
                Math.max(1, s.getInt("check-interval-ticks", 20)),
                Math.max(1, s.getInt("yaw-step", 90)),
                hiddenBlock(s.getString("hidden-block", "BARRIER"))
        );
    }

    private static Material hiddenBlock(String raw) {
        Material material = Material.matchMaterial(raw.trim());
        return material != null && material.isBlock() ? material : Material.BARRIER;
    }

    private static ItemDisplay.ItemDisplayTransform transform(String raw) {
        try {
            return ItemDisplay.ItemDisplayTransform.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return ItemDisplay.ItemDisplayTransform.NONE;
        }
    }
}
