package pl.dcplugins.crates.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

public final class Keys {

    public NamespacedKey keyId;
    public NamespacedKey guiAction;
    public NamespacedKey guiValue;

    public Keys(Plugin plugin) {
        this.keyId = new NamespacedKey(plugin, "crate_key_id");
        this.guiAction = new NamespacedKey(plugin, "gui_action");
        this.guiValue = new NamespacedKey(plugin, "gui_value");
    }
}
