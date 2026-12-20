package pl.dcplugins.crates.config;

import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import pl.dcplugins.crates.model.ParticleShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ustawienia efektów skrzyń z sekcji "effects" w config.yml: cząsteczki wokół bloku
 * i krążące nagrody (ItemDisplay).
 */
public record EffectsSettings(
        double playerDistance,
        int particleIntervalTicks,
        Particle defaultParticle,
        ParticleShape defaultShape,
        double particleSize,
        double particleSpeed,
        List<Particle> particleTypes,
        int rewardsDefaultCount,
        int rewardsMaxCount,
        double rewardsHeight,
        double rewardsRadius,
        float rewardsScale,
        double orbitSpeed,
        double bobHeight,
        int rewardsUpdateTicks,
        int swapSeconds,
        int swapTicks,
        int swapStaggerTicks,
        double rewardsVisibilityDistance
) {

    /** Odległość widzenia encji przy viewRange = 1.0 (vanilla). */
    private static final double VANILLA_VIEW_DISTANCE = 64.0;

    public static EffectsSettings from(ConfigurationSection section) {
        ConfigurationSection s = section != null ? section : new MemoryConfiguration();
        List<Particle> types = new ArrayList<>();
        for (String name : s.getStringList("particles.types")) {
            Particle particle = parseParticle(name);
            if (particle != null && !types.contains(particle)) types.add(particle);
        }
        Particle defaultParticle = parseParticle(s.getString("particles.default-particle", "END_ROD"));
        if (defaultParticle == null) defaultParticle = Particle.END_ROD;
        if (types.isEmpty()) types.add(defaultParticle);
        ParticleShape shape = ParticleShape.fromString(s.getString("particles.default-shape", "HELIX"));

        return new EffectsSettings(
                Math.max(1, s.getDouble("player-distance", 32)),
                Math.max(1, s.getInt("particles.interval-ticks", 2)),
                defaultParticle,
                shape == null ? ParticleShape.HELIX : shape,
                Math.max(0.1, s.getDouble("particles.size", 1.0)),
                Math.max(0, s.getDouble("particles.speed", 0.0)),
                List.copyOf(types),
                Math.max(1, s.getInt("rewards.default-count", 4)),
                Math.max(1, s.getInt("rewards.max-count", 8)),
                s.getDouble("rewards.height", 1.4),
                s.getDouble("rewards.radius", 0.7),
                (float) Math.max(0.05, s.getDouble("rewards.scale", 0.4)),
                s.getDouble("rewards.orbit-speed", 2.0),
                s.getDouble("rewards.bob-height", 0.08),
                Math.max(1, s.getInt("rewards.update-ticks", 2)),
                Math.max(1, s.getInt("rewards.swap-seconds", 6)),
                Math.max(1, s.getInt("rewards.swap-ticks", 8)),
                Math.max(0, s.getInt("rewards.swap-stagger-ticks", 4)),
                Math.max(1, s.getDouble("rewards.visibility-distance", 24)));
    }

    /** Cząsteczka po nazwie; {@code null}, gdy nie istnieje albo wymaga dodatkowych danych (np. DUST). */
    public static Particle parseParticle(String name) {
        if (name == null) return null;
        try {
            Particle particle = Particle.valueOf(name.trim().toUpperCase(Locale.ROOT));
            return particle.getDataType() == Void.class ? particle : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Mnożnik {@link org.bukkit.entity.Display#setViewRange(float)} dla visibility-distance w blokach. */
    public float rewardsViewRange() {
        return (float) (rewardsVisibilityDistance / VANILLA_VIEW_DISTANCE);
    }
}
