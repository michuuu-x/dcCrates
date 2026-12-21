package pl.dcplugins.crates.model;

/**
 * Poziom rzadkości nagrody (np. Common, Rare, Legendary) - definiowany w rarities.yml.
 * Pole {@code weight} służy do systemu "Rarity Weights": gdy włączony, losowanie odbywa
 * się dwuetapowo - najpierw wybierana jest rzadkość proporcjonalnie do jej wagi (spośród
 * rzadkości reprezentowanych w puli nagród danej skrzynki), a dopiero potem konkretna
 * nagroda w obrębie tej rzadkości (na podstawie jej indywidualnej szansy).
 */
public class Rarity {

    private final String id;
    private String displayName;
    private boolean glow;
    private double weight;
    /** Kolor tła slotu w animacji ROLL (hex, np. "#3b9dff") albo {@code null} = kolor domyślny z menus/roll.yml. */
    private String color;

    public Rarity(String id, String displayName, boolean glow, double weight, String color) {
        this.id = id;
        this.displayName = displayName;
        this.glow = glow;
        this.weight = weight;
        this.color = color;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color == null || color.isBlank() ? null : color;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isGlow() {
        return glow;
    }

    public void setGlow(boolean glow) {
        this.glow = glow;
    }

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }
}

