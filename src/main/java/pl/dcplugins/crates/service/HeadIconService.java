package pl.dcplugins.crates.service;

import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.gui.HeadIconRenderer;
import pl.dcplugins.crates.gui.IconAtlas;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.util.HeadSkins;
import pl.dcplugins.crates.util.PluginLogger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Ikony głów graczy (także głów z innych pluginów, np. minionów) do atlasu animacji ROLL. Zwykła głowa nie ma
 * tekstury w plikach gry - klient rysuje ją ze skina, więc plugin pobiera skin z serwerów Minecrafta
 * (tylko {@code textures.minecraft.net}), trzyma go w {@code cache/heads/} i rysuje z niego ikonę 3D.
 * Głowa z samą nazwą / UUID dostaje skin z profilu uzupełnionego przez Mojang.
 */
public class HeadIconService {

    private static final String SKIN_HOST = "textures.minecraft.net";
    private static final String CACHE_FOLDER = "cache/heads";
    private static final String PNG = ".png";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final CrateService crateService;
    private final PluginLogger logger;
    private final Path cacheFolder;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER).build();

    public HeadIconService(JavaPlugin plugin, CrateService crateService, PluginLogger logger) {
        this.crateService = crateService;
        this.logger = logger;
        this.cacheFolder = plugin.getDataFolder().toPath().resolve(CACHE_FOLDER);
    }

    /** Głowy z nagród wszystkich skrzynek, po kluczu ikony (czytane na głównym wątku). */
    public Map<String, HeadSkins.HeadRef> collectHeads() {
        Map<String, HeadSkins.HeadRef> heads = new LinkedHashMap<>();
        for (Crate crate : crateService.getAll().values()) {
            for (CrateReward reward : crate.getRewards()) {
                HeadSkins.HeadRef head = HeadSkins.of(reward.getDisplayItem());
                if (head != null) {
                    heads.putIfAbsent(head.key(), head);
                } else if (reward.getDisplayItem().getType() == org.bukkit.Material.PLAYER_HEAD) {
                    logger.warn("Nagroda " + reward.getId() + " (skrzynka " + crate.getId()
                            + ") to głowa bez profilu gracza - brak ikony w animacji ROLL");
                }
            }
        }
        return heads;
    }

    /** Ikony pod kluczem głowy; skiny pobierane równolegle (wątek budowania paczki). */
    public Map<String, IconAtlas.ExtraIcon> icons(Map<String, HeadSkins.HeadRef> heads, int size) {
        Map<String, CompletableFuture<byte[]>> skins = new LinkedHashMap<>();
        Map<String, String> urls = new LinkedHashMap<>();
        heads.forEach((key, head) -> {
            String url = head.url() != null ? head.url() : completedUrl(head.profile());
            if (url == null) {
                logger.warn("Głowa " + key + " nie ma skina w profilu (Mojang nie zwrócił tekstury) - brak ikony");
                return;
            }
            if (!allowed(url)) {
                logger.warn("Skin głowy " + key + " nie jest z " + SKIN_HOST + " (" + url + ") - pominięty");
                return;
            }
            urls.put(key, url);
            skins.put(key, skin(url));
        });
        Map<String, IconAtlas.ExtraIcon> icons = new LinkedHashMap<>();
        skins.forEach((key, future) -> {
            String url = urls.get(key);
            BufferedImage icon = render(url, await(url, future), size);
            if (icon != null) icons.put(key, new IconAtlas.ExtraIcon("head_" + HeadSkins.textureId(url), icon));
        });
        logger.info("Ikony głów w paczce ROLL: " + icons.size() + "/" + heads.size());
        return icons;
    }

    /** Skin profilu z samą nazwą / UUID - uzupełniany przez Mojang (blokująco, poza głównym wątkiem). */
    private @Nullable String completedUrl(@Nullable PlayerProfile profile) {
        if (profile == null) return null;
        try {
            return CompletableFuture.supplyAsync(() -> profile.complete(true) ? HeadSkins.skinUrl(profile) : null)
                    .get(TIMEOUT.toSeconds() * 2, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.warn("Nie udało się pobrać profilu głowy " + profile.getName() + ": " + e.getMessage());
            return null;
        }
    }

    /** Skin z cache albo pobrany (i zapisany do cache). */
    private CompletableFuture<byte[]> skin(String url) {
        Path cached = cacheFolder.resolve(HeadSkins.textureId(url) + PNG);
        if (Files.isRegularFile(cached)) {
            try {
                return CompletableFuture.completedFuture(Files.readAllBytes(cached));
            } catch (IOException e) {
                logger.debug("Nie udało się odczytać skina z cache " + cached + ": " + e.getMessage());
            }
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT).GET().build();
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).thenApply(response -> {
            if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
            byte[] body = response.body();
            try {
                Files.createDirectories(cacheFolder);
                Files.write(cached, body);
            } catch (IOException e) {
                logger.debug("Nie udało się zapisać skina do cache: " + e.getMessage());
            }
            return body;
        });
    }

    private @Nullable byte[] await(String url, CompletableFuture<byte[]> future) {
        try {
            return future.get(TIMEOUT.toSeconds() * 2, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.warn("Nie udało się pobrać skina głowy " + url + ": " + e.getMessage());
            return null;
        }
    }

    private @Nullable BufferedImage render(String url, @Nullable byte[] png, int size) {
        if (png == null) return null;
        try {
            BufferedImage skin = ImageIO.read(new ByteArrayInputStream(png));
            BufferedImage icon = skin == null ? null : HeadIconRenderer.render(skin, size);
            if (icon == null) logger.warn("Skin głowy " + url + " nie jest obrazem skina 64x64 / 64x32");
            return icon;
        } catch (IOException e) {
            logger.warn("Nie udało się odczytać skina głowy " + url + ": " + e.getMessage());
            return null;
        }
    }

    /** Tylko skiny z serwerów Minecrafta - adres pochodzi z przedmiotu, więc nie łączymy się z dowolnym hostem. */
    private static boolean allowed(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            return SKIN_HOST.equalsIgnoreCase(uri.getHost())
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Klucz ikony głowy w atlasie albo {@code null}, gdy przedmiot nie jest głową z profilem. */
    public static @Nullable String iconKey(ItemStack item) {
        HeadSkins.HeadRef head = HeadSkins.of(item);
        return head == null ? null : head.key();
    }
}
