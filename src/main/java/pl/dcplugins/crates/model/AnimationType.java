package pl.dcplugins.crates.model;

public enum AnimationType {
    GUI,
    WORLD,
    /** Okno dialogowe z paskiem slotów przewijanym pod wskaźnikiem (wymaga paczki zasobów). */
    ROLL;

    public static AnimationType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return AnimationType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
