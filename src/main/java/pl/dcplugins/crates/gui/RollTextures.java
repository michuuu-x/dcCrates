package pl.dcplugins.crates.gui;

import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Tekstury okna ROLL - tekstury Minecrafta wbudowane w plugin ({@value IconAtlas#RESOURCE_ROOT}):
 * <ul>
 *     <li>komórka paska - wycinek paska szybkiego wyboru (hud/hotbar.png), komórki obok siebie dają ciągły pasek,</li>
 *     <li>wskaźnik - ramka wybranego slotu (hud/hotbar_selection.png),</li>
 *     <li>końcówki paska - ramka osiągnięcia (advancements/task_frame_unobtained.png),</li>
 *     <li>ramka wygranej - wybrany slot paska (komórka pod wskaźnikiem) powiększony 3×.</li>
 * </ul>
 * Tło rzadkości to biel z gradientem przezroczystości: klient mnoży kolor znaku przez kolor tekstu, więc kolor
 * rzadkości jest nadawany przy rysowaniu, a nie w paczce - zmiana kolorów nie wymaga nowej paczki.
 * <p>
 * Gdy w pluginie brakuje tekstury Minecrafta, jej miejsce zajmuje prosty zastępnik o tym samym rozmiarze.
 */
final class RollTextures {

    static final String CELL = "cell";
    static final String MARKER = "marker";
    static final String PANEL = "panel";
    static final String FRAME = "frame";
    static final String RARITY = "rarity";
    static final String RARITY_BIG = "rarity_big";

    private static final String HOTBAR_TEXTURE = "gui/sprites/hud/hotbar.png";
    private static final String MARKER_TEXTURE = "gui/sprites/hud/hotbar_selection.png";
    private static final String PANEL_TEXTURE = "gui/sprites/advancements/task_frame_unobtained.png";
    /** Pierwsza komórka hotbar.png zaczyna się od x=2 (x=0 to czarny obrys, x=1 jasny brzeg całego paska). */
    private static final int HOTBAR_FIRST_CELL = 2;

    private static final int WHITE = 0xFFFFFFFF;
    private static final int OUTLINE = 0xFF000000;
    private static final int LIGHT = 0xFF939393;
    private static final int DARK = 0xFF040404;
    private static final int INSIDE = 0xFF272727;
    private static final int PANEL_FILL = 0xFFC6C6C6;
    private static final int PANEL_SHADE = 0xFF555555;

    private RollTextures() {
    }

    /**
     * @param scale         powiększenie okna: każdy piksel tekstury to kwadrat {@code scale}×{@code scale}
     * @param opacityTop    krycie tła rzadkości u góry slotu, 0-100 %
     * @param opacityBottom krycie tła rzadkości u dołu slotu, 0-100 %
     */
    static List<DialogAtlas.Spec> specs(ClassLoader loader, int scale, int opacityTop, int opacityBottom) {
        BufferedImage hotbar = load(loader, HOTBAR_TEXTURE);
        BufferedImage marker = load(loader, MARKER_TEXTURE);
        BufferedImage panel = load(loader, PANEL_TEXTURE);
        BufferedImage cell = cell(hotbar);
        BufferedImage selection = marker != null ? marker : fallbackMarker();
        BufferedImage rarity = rarityFill(opacityTop, opacityBottom);
        return List.of(
                scaled(CELL, cell, RollLayout.CELL_OFFSET, scale),
                scaled(RARITY, rarity, RollLayout.CELL_OFFSET + RollLayout.SLOT_INSIDE_Y, scale),
                scaled(PANEL, panel != null ? panel : fallbackPanel(), RollLayout.PANEL_OFFSET, scale),
                scaled(MARKER, selection, RollLayout.MARKER_OFFSET, scale),
                scaled(FRAME, upscale(frame(cell, selection), RollLayout.FRAME_SCALE), 0, scale),
                scaled(RARITY_BIG, upscale(rarity, RollLayout.FRAME_SCALE), RollLayout.FRAME_INSIDE, scale));
    }

    private static DialogAtlas.Spec scaled(String id, BufferedImage source, int offset, int scale) {
        return new DialogAtlas.Spec(id, upscale(source, scale), offset * scale);
    }

    /** Powiększenie bez wygładzania (ostre piksele jak w grze). */
    static BufferedImage upscale(BufferedImage source, int scale) {
        if (scale == 1) return source;
        BufferedImage image = image(source.getWidth() * scale, source.getHeight() * scale);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setRGB(x, y, source.getRGB(x / scale, y / scale));
            }
        }
        return image;
    }

    /** Jedna komórka paska szybkiego wyboru: wycinek hotbar.png szeroki na odstęp slotów. */
    private static BufferedImage cell(@Nullable BufferedImage hotbar) {
        int width = RollLayout.CELL_WIDTH;
        int height = RollLayout.CELL_HEIGHT;
        if (hotbar != null && hotbar.getWidth() >= HOTBAR_FIRST_CELL + width && hotbar.getHeight() >= height) {
            BufferedImage image = image(width, height);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) image.setRGB(x, y, hotbar.getRGB(HOTBAR_FIRST_CELL + x, y));
            }
            return image;
        }
        return fallbackCell();
    }

    /**
     * Tło rzadkości we wnętrzu slotu: biel z kryciem rosnącym od {@code top} % u góry do {@code bottom} % u dołu,
     * barwiona kolorem rzadkości przy rysowaniu.
     */
    private static BufferedImage rarityFill(int top, int bottom) {
        int size = RollLayout.SLOT_INSIDE;
        BufferedImage image = image(size, size);
        for (int y = 0; y < size; y++) {
            float percent = top + (bottom - top) * y / (float) Math.max(1, size - 1);
            // Całkiem przezroczysty piksel klient pomija przy liczeniu szerokości znaku - zostaje minimalne krycie
            int alpha = Math.max(1, Math.round(Math.clamp(percent, 0, 100) * 255 / 100f));
            for (int x = 0; x < size; x++) image.setRGB(x, y, (alpha << 24) | 0xFFFFFF);
        }
        return image;
    }

    /**
     * Ramka wygranej w skali 1: slot komórki paska pod wskaźnikiem, jak wybrany slot w grze (wskaźnik zaczyna się
     * 1 px przed ikoną komórki, więc slot leży w jego dziurze). Powiększana o {@link RollLayout#FRAME_SCALE}.
     */
    private static BufferedImage frame(BufferedImage cell, BufferedImage marker) {
        BufferedImage image = image(RollLayout.MARKER_WIDTH, RollLayout.FRAME_BASE_HEIGHT);
        Graphics2D graphics = image.createGraphics();
        // Ikona komórki zaczyna się od (ICON_INSET, 3), a dziura wskaźnika od (MARKER_HOLE, MARKER_HOLE)
        int cellX = RollLayout.MARKER_HOLE - RollLayout.ICON_INSET;
        int cellY = RollLayout.MARKER_HOLE - (RollLayout.ICON_OFFSET - RollLayout.CELL_OFFSET);
        graphics.drawImage(cell, cellX, cellY, null);
        graphics.drawImage(marker, 0, 0, null);
        graphics.dispose();
        // Dolna ciemna linia: kopia górnej linii wskaźnika (zamyka ramkę jak w grze pasek pod wskaźnikiem)
        int bottom = RollLayout.FRAME_BASE_HEIGHT - 1;
        for (int x = 0; x < RollLayout.MARKER_WIDTH && x < marker.getWidth(); x++) {
            image.setRGB(x, bottom, marker.getRGB(x, 0));
        }
        return image;
    }

    /** Zastępnik komórki paska: czarny obrys góra/dół, ciemny slot z jasną krawędzią z prawej i u dołu. */
    private static BufferedImage fallbackCell() {
        BufferedImage image = image(RollLayout.CELL_WIDTH, RollLayout.CELL_HEIGHT);
        for (int y = 0; y < RollLayout.CELL_HEIGHT; y++) {
            for (int x = 0; x < RollLayout.CELL_WIDTH; x++) {
                int color;
                if (y == 0 || y == RollLayout.CELL_HEIGHT - 1) color = OUTLINE;
                else if (x == 1 && y >= 3 && y <= 19 || y == 3 && x >= 1 && x <= 17) color = DARK;
                else if (x == 17 && y >= 3 && y <= 19 || y == 19 && x >= 1 && x <= 17) color = LIGHT;
                else if (x > 1 && x < 17 && y > 3 && y < 19) color = INSIDE;
                else color = LIGHT;
                image.setRGB(x, y, color);
            }
        }
        return image;
    }

    /** Zastępnik końcówki paska: jasny kwadrat z obrysem i cieniem. */
    private static BufferedImage fallbackPanel() {
        int size = RollLayout.PANEL_WIDTH;
        BufferedImage image = image(size, RollLayout.PANEL_HEIGHT);
        for (int y = 0; y < RollLayout.PANEL_HEIGHT; y++) {
            for (int x = 0; x < size; x++) {
                boolean border = x == 0 || y == 0 || x == size - 1 || y == RollLayout.PANEL_HEIGHT - 1;
                boolean shade = x == size - 2 || y == RollLayout.PANEL_HEIGHT - 2;
                boolean light = x == 1 || y == 1;
                image.setRGB(x, y, border ? OUTLINE : light ? WHITE : shade ? PANEL_SHADE : PANEL_FILL);
            }
        }
        return image;
    }

    /** Zastępnik ramki wybranego slotu: pierścień 4 px z pustym środkiem 16x16. */
    private static BufferedImage fallbackMarker() {
        BufferedImage image = image(RollLayout.MARKER_WIDTH, RollLayout.MARKER_HEIGHT);
        int hole = RollLayout.MARKER_HOLE;
        for (int y = 0; y < RollLayout.MARKER_HEIGHT; y++) {
            for (int x = 0; x < RollLayout.MARKER_WIDTH; x++) {
                boolean inside = x >= hole && x < hole + RollLayout.ICON && y >= hole && y < hole + RollLayout.ICON;
                if (inside) continue;
                boolean outline = x == 0 || y == 0 || x == RollLayout.MARKER_WIDTH - 1 || y == RollLayout.MARKER_HEIGHT - 1
                        || x == hole - 1 || y == hole - 1 || x == hole + RollLayout.ICON || y == hole + RollLayout.ICON;
                image.setRGB(x, y, outline ? OUTLINE : WHITE);
            }
        }
        return image;
    }

    private static @Nullable BufferedImage load(ClassLoader loader, String path) {
        try (InputStream in = loader.getResourceAsStream(IconAtlas.RESOURCE_ROOT + path)) {
            if (in == null) return null;
            BufferedImage source = ImageIO.read(in);
            if (source == null) return null;
            // Kopia w ARGB: tekstury z paletą/szarością mają inne getRGB przy zapisie do paczki
            BufferedImage image = image(source.getWidth(), source.getHeight());
            image.getGraphics().drawImage(source, 0, 0, null);
            return image;
        } catch (IOException e) {
            return null;
        }
    }

    private static BufferedImage image(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    }
}
