package pl.dcplugins.crates.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.IconsConfig;
import pl.dcplugins.crates.config.PackSettings;
import pl.dcplugins.crates.config.RollMenuConfig;
import pl.dcplugins.crates.gui.DialogAtlas;
import pl.dcplugins.crates.gui.HeadIconRenderer;
import pl.dcplugins.crates.gui.IconAtlas;
import pl.dcplugins.crates.gui.NameFont;
import pl.dcplugins.crates.gui.RollCanvas;
import pl.dcplugins.crates.gui.RollView;
import pl.dcplugins.crates.integration.NexoTextureReader;
import pl.dcplugins.crates.util.PluginLogger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.zip.ZipOutputStream;

/**
 * Paczka zasobów okna animacji ROLL (config.yml: resource-pack): pack.mcmeta, czcionka z teksturami okna,
 * czcionki ikon przedmiotów i cyfr. Zip jest deterministyczny (stała kolejność i daty wpisów), więc ten sam
 * config daje ten sam SHA-1. Opcjonalnie kopiowany do innego pluginu (np. Nexo).
 * <p>
 * Trzyma też atlasy, z których rysuje okno ({@link #canvas()}), żeby rysunek zawsze pasował do paczki.
 */
public class ResourcePackService {

    private static final String SHA1_SUFFIX = ".sha1";
    private static final String TEMP_SUFFIX = ".tmp";
    private static final long FIXED_ENTRY_TIME = 315532800000L;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    /** Przycisk z żółtym trójkątem w rogu okna dialogowego — podmieniany na przezroczysty (20×20 jak w kliencie). */
    private static final List<String> WARNING_BUTTON_SPRITES = List.of(
            "assets/minecraft/textures/gui/sprites/dialog/warning_button.png",
            "assets/minecraft/textures/gui/sprites/dialog/warning_button_disabled.png",
            "assets/minecraft/textures/gui/sprites/dialog/warning_button_highlighted.png");
    private static final int WARNING_BUTTON_SIZE = 20;

    /** @param cloneTarget plik kopii albo {@code null}; @param cloneError powód nieudanej kopii albo {@code null} */
    public record ExportResult(Path file, String sha1, int icons, @Nullable String cloneTarget,
                               @Nullable String cloneError) {
    }

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final IconsConfig iconsConfig;
    private final RollMenuConfig rollMenu;
    private final NexoTextureReader nexoTextures;
    private final HeadIconService headIcons;
    private final PluginLogger logger;
    private final Path serverFolder;
    private final Object buildLock = new Object();
    private volatile RollCanvas.Atlases atlases;

    private record BuildInput(PackSettings settings, int scale, int opacityTop, int opacityBottom, int blockModelDetail,
                              Function<Material, String> texture, int nameScale, boolean nexoItems,
                              IconAtlas.CountScales counts, Map<String, pl.dcplugins.crates.util.HeadSkins.HeadRef> heads) {
    }

    public ResourcePackService(JavaPlugin plugin, ConfigManager config, IconsConfig iconsConfig, RollMenuConfig rollMenu,
                               NexoTextureReader nexoTextures, HeadIconService headIcons,
                               PluginLogger logger) {
        this.headIcons = headIcons;
        this.plugin = plugin;
        this.nexoTextures = nexoTextures;
        this.config = config;
        this.iconsConfig = iconsConfig;
        this.rollMenu = rollMenu;
        this.logger = logger;
        Path dataFolder = plugin.getDataFolder().toPath().toAbsolutePath().normalize();
        this.serverFolder = dataFolder.getParent().getParent();
        String namespace = config.getPackSettings().namespace();
        int scale = rollMenu.scale();
        this.atlases = new RollCanvas.Atlases(DialogAtlas.build(namespace, RollCanvas.textureSpecs(loader(), scale, rollMenu.rarityOpacity(true), rollMenu.rarityOpacity(false))),
                IconAtlas.empty(namespace, scale, countScales()), scale);
    }

    /** Atlasy okna ROLL odpowiadające ostatnio zbudowanej paczce. */
    public RollCanvas.Atlases canvas() {
        return atlases;
    }

    /**
     * Przy starcie serwera: buduje atlasy i zip od razu, na głównym wątku. Paczka musi być gotowa (i skopiowana,
     * np. do Nexo), zanim inne pluginy złożą swoją paczkę po starcie - inaczej gracze dostaliby starą wersję,
     * w której te same znaki to inne tekstury.
     */
    public void buildOnStartup() {
        BuildInput input = input();
        synchronized (buildLock) {
            buildAndExport(input, false);
        }
    }

    /**
     * Po {@code /crates reload}: to samo w tle (render ikon 3D trwa kilka sekund), do końca budowania okno ROLL
     * używa poprzednich atlasów.
     */
    public void rebuild() {
        BuildInput input = input();
        runAsync(() -> buildAndExport(input, false));
    }

    /** Buduje atlasy i — gdy {@code build-on-start} jest włączone albo {@code force} — zip paczki. */
    private void buildAndExport(BuildInput input, boolean force) {
        try {
            RollCanvas.Atlases built = build(input);
            atlases = built;
            if (!force && !input.settings().buildOnStart()) return;
            ExportResult result = export(input.settings(), built.dialog(), built.icons(), input.nameScale());
            logger.info("Zbudowano paczkę zasobów " + result.file() + " (ikon: " + result.icons()
                    + ", SHA-1: " + result.sha1() + ")");
            if (result.cloneError() != null) {
                logger.warn("Nie udało się skopiować paczki do " + result.cloneTarget() + ": " + result.cloneError());
            } else if (result.cloneTarget() != null) {
                logger.info("Skopiowano paczkę do " + result.cloneTarget()
                        + " - przeładuj paczkę w tym pluginie, żeby gracze dostali nową wersję");
            }
        } catch (IOException | RuntimeException e) {
            logger.warn("Nie udało się zbudować paczki zasobów: " + e.getMessage());
        }
    }

    /** Budowanie na żądanie (komenda /crates pack) w tle; wynik albo błąd wraca na główny wątek. */
    public void exportAsync(Consumer<ExportResult> onDone, Consumer<Exception> onError) {
        BuildInput input = input();
        runAsync(() -> {
            try {
                RollCanvas.Atlases built = build(input);
                atlases = built;
                ExportResult result = export(input.settings(), built.dialog(), built.icons(), input.nameScale());
                sync(() -> onDone.accept(result));
            } catch (IOException | RuntimeException e) {
                sync(() -> onError.accept(e));
            }
        });
    }

    /** Ustawienia odczytane na głównym wątku, zanim budowanie przejdzie w tło. */
    private BuildInput input() {
        return new BuildInput(config.getPackSettings(), rollMenu.scale(), rollMenu.rarityOpacity(true), rollMenu.rarityOpacity(false),
                iconsConfig.blockModelDetail(), iconsConfig::texture, rollMenu.rewardNameScale(), iconsConfig.nexoItems(),
                countScales(), iconsConfig.playerHeads() ? headIcons.collectHeads() : Map.of());
    }

    /** Wielkość liczby sztuk w slocie paska i w ramce wygranej (z menus/roll.yml). */
    private IconAtlas.CountScales countScales() {
        return new IconAtlas.CountScales(rollMenu.stripCountScale(), rollMenu.frameCountScale());
    }

    /** Atlasy w skali z menus/roll.yml (skala jest zapisana w czcionkach paczki). */
    private RollCanvas.Atlases build(BuildInput input) throws IOException {
        String namespace = input.settings().namespace();
        DialogAtlas dialog = DialogAtlas.build(namespace, RollCanvas.textureSpecs(loader(), input.scale(), input.opacityTop(), input.opacityBottom()));
        IconAtlas icons = IconAtlas.build(namespace, input.texture(), input.blockModelDetail(), loader(), input.scale(),
                input.counts(), extraIcons(input), input.nexoItems() ? nexoTextures.assetsFolder() : null);
        return new RollCanvas.Atlases(dialog, icons, input.scale());
    }

    /** Ikony spoza Minecrafta: przedmioty Nexo i głowy graczy ze skinem (np. głowy minionów z innych pluginów). */
    private Map<String, IconAtlas.ExtraIcon> extraIcons(BuildInput input) {
        Map<String, IconAtlas.ExtraIcon> icons = new LinkedHashMap<>();
        if (input.nexoItems()) icons.putAll(nexoIcons());
        if (!input.heads().isEmpty()) {
            icons.putAll(headIcons.icons(input.heads(),
                    HeadIconRenderer.iconSize(input.scale(), input.blockModelDetail())));
        }
        return icons;
    }

    /**
     * Ikony przedmiotów Nexo z plików Nexo (płaskie tekstury i modele 3D), pod kluczem
     * {@link pl.dcplugins.crates.gui.RollView#nexoIconKey}.
     */
    private Map<String, IconAtlas.ExtraIcon> nexoIcons() {
        try {
            Map<String, IconAtlas.ExtraIcon> icons = new LinkedHashMap<>();
            nexoTextures.read().forEach((id, texture) -> icons.put(RollView.nexoIconKey(id), texture.model()
                    ? IconAtlas.ExtraIcon.model(texture.key())
                    : new IconAtlas.ExtraIcon(texture.key(), texture.image())));
            logger.debug("Ikony przedmiotów Nexo w paczce: " + icons.size());
            return icons;
        } catch (IOException | RuntimeException e) {
            logger.warn("Nie udało się wczytać tekstur przedmiotów Nexo: " + e.getMessage());
            return Map.of();
        }
    }

    /** Jedno budowanie naraz (reload w trakcie budowania czeka na jego koniec). */
    private void runAsync(Runnable task) {
        plugin.getServer().getAsyncScheduler().runNow(plugin, scheduled -> {
            synchronized (buildLock) {
                task.run();
            }
        });
    }

    private void sync(Runnable task) {
        if (plugin.isEnabled()) plugin.getServer().getGlobalRegionScheduler().execute(plugin, task);
    }

    private ClassLoader loader() {
        return plugin.getClass().getClassLoader();
    }

    private ExportResult export(PackSettings settings, DialogAtlas dialog, IconAtlas icons, int nameScale) throws IOException {
        Map<String, byte[]> files = files(settings, dialog, icons, nameScale);
        Path folder = resolve(settings.zipFolder());
        Path zip = writeZip(folder, settings.zipFileName(), files);
        String sha1 = sha1(Files.readAllBytes(zip));
        Files.writeString(folder.resolve(settings.zipFileName() + SHA1_SUFFIX), sha1, StandardCharsets.UTF_8);
        return cloneZip(settings, zip, sha1, icons.glyphs().size());
    }

    private Map<String, byte[]> files(PackSettings settings, DialogAtlas dialog, IconAtlas icons, int nameScale) throws IOException {
        Map<String, byte[]> files = new TreeMap<>();
        String assets = "assets/" + settings.namespace() + "/";

        JsonObject pack = new JsonObject();
        pack.addProperty("description", settings.description());
        pack.addProperty("min_format", settings.minFormat());
        pack.addProperty("max_format", settings.maxFormat());
        JsonObject meta = new JsonObject();
        meta.add("pack", pack);
        files.put("pack.mcmeta", json(meta));

        if (settings.hideWarningButton()) {
            byte[] transparent = png(new BufferedImage(WARNING_BUTTON_SIZE, WARNING_BUTTON_SIZE, BufferedImage.TYPE_INT_ARGB));
            for (String sprite : WARNING_BUTTON_SPRITES) files.put(sprite, transparent);
        }

        files.put(assets + "font/" + dialog.font().value() + ".json", json(dialog.fontJson()));
        for (DialogAtlas.Sprite sprite : dialog.sprites()) {
            files.put(assets + "textures/" + DialogAtlas.TEXTURE_FOLDER + sprite.id() + ".png", png(sprite.image()));
        }

        files.put(assets + "font/" + icons.iconFont().value() + ".json", json(icons.iconFontJson(false)));
        files.put(assets + "font/" + icons.bigIconFont().value() + ".json", json(icons.iconFontJson(true)));
        for (IconAtlas.Glyph glyph : icons.glyphs()) {
            files.put(assets + "textures/" + IconAtlas.iconFile(glyph, false), glyph.small().png());
            if (glyph.big() != null) files.put(assets + "textures/" + IconAtlas.iconFile(glyph, true), glyph.big().png());
        }
        if (icons.ascii() != null) {
            files.put(assets + "font/" + icons.countFont().value() + ".json", json(icons.countFontJson(false)));
            files.put(assets + "font/" + icons.bigCountFont().value() + ".json", json(icons.countFontJson(true)));
            files.put(assets + "textures/" + IconAtlas.ASCII_FILE, png(icons.ascii()));
            // Nazwy pod ramkami: znaki ASCII z kopii ascii.png, więc wyśrodkowanie zgadza się z każdą czcionką klienta
            files.put(assets + "font/" + icons.textFont().value() + ".json",
                    json(NameFont.json(loader(), 1, icons.nameAsciiProvider(1))));
        }
        // Powiększona czcionka nazwy nagrody nad paskiem (znaki spoza ASCII z tekstur klienta)
        if (nameScale > 1) {
            files.put(assets + "font/" + icons.nameFont().value() + ".json",
                    json(NameFont.json(loader(), nameScale, icons.nameAsciiProvider(nameScale))));
        }
        return files;
    }

    /** Pakuje paczkę przez plik tymczasowy, więc nikt nie odczyta niepełnego zipa. */
    private static Path writeZip(Path folder, String fileName, Map<String, byte[]> files) throws IOException {
        Files.createDirectories(folder);
        Path target = folder.resolve(fileName);
        Path temp = folder.resolve(fileName + TEMP_SUFFIX);
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temp))) {
            for (Map.Entry<String, byte[]> entry : files.entrySet()) {
                ZipEntry zipEntry = new ZipEntry(entry.getKey());
                zipEntry.setTime(FIXED_ENTRY_TIME);
                zip.putNextEntry(zipEntry);
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    private ExportResult cloneZip(PackSettings settings, Path zip, String sha1, int icons) {
        if (!settings.cloneOnBuild() || settings.clonePath().isEmpty()) {
            return new ExportResult(zip, sha1, icons, null, null);
        }
        Path target = null;
        try {
            Path folder = resolve(settings.clonePath());
            target = folder.resolve(zip.getFileName());
            Files.createDirectories(folder);
            Path temp = folder.resolve(zip.getFileName() + TEMP_SUFFIX);
            Files.copy(zip, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            String where = target != null ? target.toString() : settings.clonePath();
            return new ExportResult(zip, sha1, icons, where, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return new ExportResult(zip, sha1, icons, target.toString(), null);
    }

    /** Ścieżka z configu względem folderu serwera (albo bezwzględna); "\" działa także na Linuksie. */
    private Path resolve(String setting) {
        return serverFolder.resolve(setting.replace('\\', '/')).toAbsolutePath().normalize();
    }

    private static byte[] json(JsonObject object) {
        return GSON.toJson(object).getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static String sha1(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
