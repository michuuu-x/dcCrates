package pl.dcplugins.crates.model;

/**
 * Kształt cząsteczek wokół bloku skrzynki (efekty skrzyni). {@code frames} - z ilu klatek składa się
 * jeden cykl animacji (klatka zmienia się co effects.particles.interval-ticks).
 */
public enum ParticleShape {
    /** Cztery punkty krążące wokół bloku. */
    RING(24),
    /** Dwie spirale wznoszące się wokół bloku. */
    HELIX(40),
    /** Jedna spirala wznosząca się z ogonem. */
    SPIRAL(50),
    /** Kula złożona z kolejnych okręgów. */
    SPHERE(10),
    /** Rozchodząca się fala przy ziemi. */
    PULSAR(20),
    /** Słup światła krążący wokół bloku. */
    BEACON(30),
    /** Lej - dwie spirale schodzące do bloku. */
    VORTEX(34),
    /** Obrys krawędzi bloku. */
    CUBE(10);

    private final int frames;

    ParticleShape(int frames) {
        this.frames = frames;
    }

    public int frames() {
        return frames;
    }

    public static ParticleShape fromString(String value) {
        if (value == null) return null;
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Następny kształt w kolejności (przełączanie w menu efektów). */
    public ParticleShape next() {
        ParticleShape[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    /** Poprzedni kształt w kolejności. */
    public ParticleShape previous() {
        ParticleShape[] all = values();
        return all[(ordinal() - 1 + all.length) % all.length];
    }
}
