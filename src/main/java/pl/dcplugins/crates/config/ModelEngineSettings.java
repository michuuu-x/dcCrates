package pl.dcplugins.crates.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.util.Vector;

/**
 * Ustawienia modeli ModelEngine na skrzynkach z sekcji "modelengine" w config.yml.
 * Pusta nazwa animacji oznacza, że dana animacja nie jest odtwarzana.
 *
 * @param offset przesunięcie modelu od środka dolnej ściany bloku skrzynki, w blokach
 */
public record ModelEngineSettings(
        boolean enabled,
        Vector offset,
        String idleAnimation,
        String openAnimation,
        double animationSpeed,
        double lerpIn,
        double lerpOut,
        int renderRadius,
        boolean clickOpens,
        int yawStep
) {

    /** Te same ustawienia z animacjami nadpisanymi przez skrzynkę ({@code null} = zostaje z config.yml). */
    public ModelEngineSettings withAnimations(String idle, String open) {
        return new ModelEngineSettings(enabled, offset, idle != null ? idle : idleAnimation,
                open != null ? open : openAnimation, animationSpeed, lerpIn, lerpOut, renderRadius, clickOpens, yawStep);
    }

    public static ModelEngineSettings from(ConfigurationSection section) {
        ConfigurationSection s = section != null ? section : new MemoryConfiguration();
        return new ModelEngineSettings(
                s.getBoolean("enabled", true),
                new Vector(s.getDouble("offset.x", 0.0), s.getDouble("offset.y", 0.0), s.getDouble("offset.z", 0.0)),
                s.getString("idle-animation", "idle").trim(),
                s.getString("open-animation", "open").trim(),
                Math.max(0.01, s.getDouble("animation-speed", 1.0)),
                Math.max(0.0, s.getDouble("lerp-in", 0.2)),
                Math.max(0.0, s.getDouble("lerp-out", 0.2)),
                Math.max(1, s.getInt("render-radius", 48)),
                s.getBoolean("click-opens", true),
                Math.max(1, s.getInt("yaw-step", 90))
        );
    }
}
