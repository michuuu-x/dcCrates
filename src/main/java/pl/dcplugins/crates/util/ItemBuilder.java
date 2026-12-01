package pl.dcplugins.crates.util;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ItemBuilder {

    private final ItemStack stack;
    private final ItemMeta meta;

    public ItemBuilder(Material material) {
        this.stack = new ItemStack(material);
        this.meta = stack.getItemMeta();
    }

    public ItemBuilder(ItemStack base) {
        this.stack = base.clone();
        this.meta = stack.getItemMeta();
    }

    public ItemBuilder name(String raw) {
        meta.displayName(TextUtil.itemName(raw));
        return this;
    }

    public ItemBuilder name(String raw, Map<String, String> placeholders) {
        meta.displayName(TextUtil.itemName(raw, placeholders));
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        if (lines == null) {
            return this;
        }
        List<Component> components = new ArrayList<>();
        for (String line : lines) {
            components.add(TextUtil.loreLine(line));
        }
        meta.lore(components);
        return this;
    }

    public ItemBuilder amount(int amount) {
        stack.setAmount(Math.max(1, amount));
        return this;
    }

    /**
     * Ogranicza maksymalny rozmiar stacka tego przedmiotu (np. do 1, żeby uczynić go
     * niestackowalnym). Przekazanie {@code null} przywraca domyślny limit materiału.
     */
    public ItemBuilder maxStackSize(Integer size) {
        meta.setMaxStackSize(size);
        return this;
    }

    public ItemBuilder glow(boolean glow) {
        if (glow) {
            meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        return this;
    }

    public ItemBuilder hideFlags() {
        meta.addItemFlags(ItemFlag.values());
        return this;
    }

    public <T, Z> ItemBuilder pdc(NamespacedKey key, PersistentDataType<T, Z> type, Z value) {
        meta.getPersistentDataContainer().set(key, type, value);
        return this;
    }

    public ItemStack build() {
        stack.setItemMeta(meta);
        return stack;
    }
}
