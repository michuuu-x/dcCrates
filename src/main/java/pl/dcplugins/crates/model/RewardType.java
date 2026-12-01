package pl.dcplugins.crates.model;

public enum RewardType {
    ITEM,
    COMMAND;

    public static RewardType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return ITEM;
        }
        try {
            return RewardType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return ITEM;
        }
    }
}
