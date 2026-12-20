package pl.dcplugins.crates.model;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Definicja klucza do skrzynki (item, np. purple_dye jak na screenshotach).
 * Klucz "wirtualny" ({@code virtual}) nie jest fizycznym przedmiotem w ekwipunku,
 * tylko licznikiem przechowywanym w bazie danych per gracz - zapobiega to
 * tradowaniu/duplikacji kluczy między graczami.
 */
public class CrateKey {

    private final String id;
    /** Materiał klucza; przy kluczu z Nexo - materiał zapasowy, gdy Nexo nie działa. */
    private Material material;
    private String nexoId;
    /** Własna nazwa klucza; null = key-template.name z config.yml. */
    private String displayName;
    /** Własne lore klucza; null = key-template.lore z config.yml. */
    private List<String> lore;
    private boolean glow;
    private String linkedCrateId;
    private boolean virtual = false;
    private boolean stackable = true;

    public CrateKey(String id, Material material, String displayName, List<String> lore, boolean glow, String linkedCrateId) {
        this.id = id;
        this.material = material;
        this.displayName = displayName;
        this.lore = lore == null ? null : new ArrayList<>(lore);
        this.glow = glow;
        this.linkedCrateId = linkedCrateId;
    }

    public String getId() {
        return id;
    }

    public Material getMaterial() {
        return material;
    }

    public void setMaterial(Material material) {
        this.material = material;
    }

    /** Id przedmiotu Nexo, którego wygląd ma klucz ({@code material: nexo:<id>}), albo {@code null}. */
    public String getNexoId() {
        return nexoId;
    }

    public void setNexoId(String nexoId) {
        this.nexoId = nexoId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public List<String> getLore() {
        return lore;
    }

    public void setLore(List<String> lore) {
        this.lore = lore;
    }

    public boolean isGlow() {
        return glow;
    }

    public void setGlow(boolean glow) {
        this.glow = glow;
    }

    public String getLinkedCrateId() {
        return linkedCrateId;
    }

    public void setLinkedCrateId(String linkedCrateId) {
        this.linkedCrateId = linkedCrateId;
    }

    public boolean isVirtual() {
        return virtual;
    }

    public void setVirtual(boolean virtual) {
        this.virtual = virtual;
    }

    public boolean isStackable() {
        return stackable;
    }

    public void setStackable(boolean stackable) {
        this.stackable = stackable;
    }
}
