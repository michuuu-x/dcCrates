package pl.dcplugins.crates.gui;

import org.jetbrains.annotations.Nullable;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Ikona 3D głowy gracza ze skina (jak głowa w ekwipunku): kostka w rzucie izometrycznym - góra, przód i bok,
 * z nałożoną warstwą "czapki". Boki są przyciemnione jak cieniowanie bloków w Minecrafcie.
 */
public final class HeadIconRenderer {

    private static final int FACE = 8;
    private static final double COS = Math.cos(Math.toRadians(30));
    private static final double SIN = 0.5;
    /** Warstwa czapki jest o pół piksela skina większa z każdej strony. */
    private static final double HAT = FACE + 1.0;
    private static final float TOP_LIGHT = 1.0f;
    private static final float FRONT_LIGHT = 0.8f;
    private static final float SIDE_LIGHT = 0.6f;

    private HeadIconRenderer() {
    }

    /** Rozmiar ikony ostry także w ramce wygranej: duża ikona × skala okna × szczegółowość ikon 3D. */
    public static int iconSize(int scale, int blockModelDetail) {
        return RollLayout.BIG_ICON * scale * Math.max(1, blockModelDetail);
    }

    /** Ikona {@code size}×{@code size} albo {@code null}, gdy obraz nie jest skinem (64×64 lub 64×32). */
    public static @Nullable BufferedImage render(BufferedImage skin, int size) {
        if (skin.getWidth() != 64 || (skin.getHeight() != 64 && skin.getHeight() != 32)) return null;
        BufferedImage icon = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        // Kostka czapki ma wysokość 2 × HAT jednostek; skala tak, żeby zmieściła się w ikonie
        double unit = size / (2 * HAT);
        // Środek kostki w rzucie leży o jedną krawędź nad dolnym narożnikiem - obie kostki mają wspólny środek
        cube(g, skin, 0, size / 2.0, size - (HAT - FACE) * unit, FACE * unit);
        cube(g, skin, 32, size / 2.0, size, HAT * unit);
        g.dispose();
        return icon;
    }

    /**
     * Jedna kostka: {@code (x, bottom)} = najniższy, najbliższy narożnik; {@code side} = krawędź kostki w px ikony;
     * {@code u} = 0 głowa, 32 czapka (przesunięcie w skinie).
     */
    private static void cube(Graphics2D g, BufferedImage skin, int u, double x, double bottom, double side) {
        double px = side / FACE;
        double lx = -COS * px, ly = -SIN * px; // w lewo-w górę (przód)
        double rx = COS * px, ry = -SIN * px;  // w prawo-w górę (bok)
        double up = -px;                       // w górę
        // Przód (skin u+8,8): prawa krawędź tekstury przy narożniku
        face(g, shade(skin.getSubimage(u + 8, 8, FACE, FACE), FRONT_LIGHT),
                new AffineTransform(-lx, -ly, 0, -up, x + FACE * lx, bottom + FACE * up + FACE * ly));
        // Lewy bok postaci (skin u+16,8): lewa krawędź tekstury przy przodzie
        face(g, shade(skin.getSubimage(u + 16, 8, FACE, FACE), SIDE_LIGHT),
                new AffineTransform(rx, ry, 0, -up, x, bottom + FACE * up));
        // Góra (skin u+8,0): dolna krawędź tekstury przy górnej krawędzi przodu
        face(g, shade(skin.getSubimage(u + 8, 0, FACE, FACE), TOP_LIGHT),
                new AffineTransform(-lx, -ly, -rx, -ry,
                        x + FACE * (lx + rx), bottom + FACE * (up + ly + ry)));
    }

    private static void face(Graphics2D g, BufferedImage texture, AffineTransform transform) {
        g.drawImage(texture, transform, null);
    }

    /** Kopia tekstury z przyciemnieniem (przezroczystość zostaje). */
    private static BufferedImage shade(BufferedImage texture, float light) {
        BufferedImage out = new BufferedImage(texture.getWidth(), texture.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < texture.getHeight(); y++) {
            for (int x = 0; x < texture.getWidth(); x++) {
                int argb = texture.getRGB(x, y);
                int r = Math.round(((argb >> 16) & 0xFF) * light);
                int gr = Math.round(((argb >> 8) & 0xFF) * light);
                int b = Math.round((argb & 0xFF) * light);
                out.setRGB(x, y, (argb & 0xFF000000) | (r << 16) | (gr << 8) | b);
            }
        }
        return out;
    }
}
