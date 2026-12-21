package pl.dcplugins.crates.util;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.Nullable;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

/**
 * Skin głowy gracza zapisany w przedmiocie (także głowy z innych pluginów, np. minionów): adres tekstury
 * z profilu i klucz ikony w atlasie ROLL. Głowa z samą nazwą / UUID (bez tekstury) ma klucz z nazwy / UUID,
 * a skin uzupełnia się przy budowaniu paczki.
 */
public final class HeadSkins {

    /** Przedrostek klucza ikony głowy w atlasie ikon paczki. */
    public static final String ICON_PREFIX = "head:";
    private static final String TEXTURES_PROPERTY = "textures";

    /**
     * Głowa w nagrodzie: {@code key} - klucz ikony; {@code url} - adres skina albo {@code null}, gdy trzeba go
     * uzupełnić z {@code profile} (sama nazwa / UUID).
     */
    public record HeadRef(String key, @Nullable String url, @Nullable PlayerProfile profile) {
    }

    private HeadSkins() {
    }

    /** Głowa gracza z profilem albo {@code null} (inny przedmiot, głowa bez profilu). */
    public static @Nullable HeadRef of(@Nullable ItemStack item) {
        PlayerProfile profile = profile(item);
        if (profile == null) return null;
        String url = skinUrl(profile);
        if (url != null) return new HeadRef(ICON_PREFIX + textureId(url), url, null);
        if (profile.getId() != null) return new HeadRef(ICON_PREFIX + "u" + safe(profile.getId().toString()), null, profile.clone());
        if (profile.getName() != null && !profile.getName().isBlank()) {
            return new HeadRef(ICON_PREFIX + "n" + safe(profile.getName()), null, profile.clone());
        }
        return null;
    }

    /** Adres skina z profilu (tekstury albo właściwość "textures") albo {@code null}. */
    public static @Nullable String skinUrl(PlayerProfile profile) {
        URL skin = profile.getTextures().getSkin();
        if (skin != null) return skin.toString();
        for (ProfileProperty property : profile.getProperties()) {
            if (TEXTURES_PROPERTY.equals(property.getName())) return fromProperty(property.getValue());
        }
        return null;
    }

    /** Ostatni człon adresu (hash tekstury), tylko znaki bezpieczne w nazwie pliku. */
    public static String textureId(String skinUrl) {
        return safe(skinUrl.substring(skinUrl.lastIndexOf('/') + 1));
    }

    private static @Nullable PlayerProfile profile(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.PLAYER_HEAD) return null;
        ItemMeta meta = item.getItemMeta();
        return meta instanceof SkullMeta skull ? skull.getPlayerProfile() : null;
    }

    private static String safe(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
    }

    /** Wartość "textures" to base64 z JSON-em {"textures":{"SKIN":{"url":"..."}}}. */
    private static @Nullable String fromProperty(String value) {
        try {
            String json = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
            JsonObject textures = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures");
            if (textures == null || !textures.has("SKIN")) return null;
            return textures.getAsJsonObject("SKIN").get("url").getAsString();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
