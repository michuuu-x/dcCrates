package pl.dcplugins.crates.service;

import org.bukkit.util.Vector;
import pl.dcplugins.crates.model.ParticleShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometria kształtów cząsteczek: punkty jednej klatki animacji, względem środka spodu bloku skrzynki.
 * {@code size} skaluje kształt (effects.particles.size w config.yml).
 */
final class ParticleShapeRenderer {

    private static final double TWO_PI = Math.PI * 2;

    private ParticleShapeRenderer() {
    }

    static List<Vector> points(ParticleShape shape, int step, double size) {
        List<Vector> points = new ArrayList<>();
        int frames = shape.frames();
        double progress = (double) step / frames;
        switch (shape) {
            case RING -> {
                for (int i = 0; i < 4; i++) {
                    double angle = TWO_PI * progress + i * Math.PI / 2;
                    points.add(circle(angle, 0.8 * size, 0.5));
                }
            }
            case HELIX -> {
                double angle = TWO_PI * 2 * progress;
                double y = 2.0 * size * progress;
                points.add(circle(angle, 0.75 * size, y));
                points.add(circle(angle + Math.PI, 0.75 * size, y));
            }
            case SPIRAL -> {
                // punkt wznoszący się po spirali z krótkim ogonem
                for (int tail = 0; tail < 5; tail++) {
                    int s = step - tail * 2;
                    if (s < 0) break;
                    double p = (double) s / frames;
                    points.add(circle(TWO_PI * 3 * p, 0.9 * size, 2.2 * size * p));
                }
            }
            case SPHERE -> {
                // okręgi od dołu do góry kuli, jeden na klatkę
                double latitude = -Math.PI / 2 + Math.PI * (step + 0.5) / frames;
                double radius = Math.cos(latitude) * size;
                double y = 0.5 + Math.sin(latitude) * size;
                int count = Math.max(4, (int) Math.round(12 * Math.cos(latitude)));
                for (int i = 0; i < count; i++) {
                    points.add(circle(TWO_PI * i / count, radius, y));
                }
            }
            case PULSAR -> {
                double radius = (0.3 + 1.2 * progress) * size;
                int count = 8 + (int) Math.round(16 * progress);
                for (int i = 0; i < count; i++) {
                    points.add(circle(TWO_PI * i / count, radius, 0.05));
                }
            }
            case BEACON -> {
                double angle = TWO_PI * 2 * progress;
                double top = 2.5 * size * progress;
                for (int i = 0; i < 6; i++) {
                    double y = top - i * 0.25 * size;
                    if (y < 0) break;
                    points.add(circle(angle, 0.55 * size, y));
                }
            }
            case VORTEX -> {
                // lej: od szerokiego u góry do wąskiego przy bloku
                double radius = (1.5 - 1.2 * progress) * size;
                double y = (3.0 - 2.5 * progress) * size;
                double angle = TWO_PI * 2 * progress;
                points.add(circle(angle, radius, y));
                points.add(circle(angle + Math.PI, radius, y));
            }
            case CUBE -> {
                if (step == 0) cubeEdges(points, 0.55 * size);
            }
        }
        return points;
    }

    /** Punkt na okręgu wokół osi bloku. */
    private static Vector circle(double angle, double radius, double y) {
        return new Vector(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    /** Krawędzie sześcianu o połowie boku {@code half} (dół na wysokości 0). */
    private static void cubeEdges(List<Vector> points, double half) {
        double height = half * 2;
        int perEdge = 5;
        for (int i = 0; i <= perEdge; i++) {
            double t = -half + 2 * half * i / perEdge;
            double h = height * i / perEdge;
            for (double y : new double[]{0, height}) {
                points.add(new Vector(t, y, -half));
                points.add(new Vector(t, y, half));
                points.add(new Vector(-half, y, t));
                points.add(new Vector(half, y, t));
            }
            points.add(new Vector(-half, h, -half));
            points.add(new Vector(half, h, -half));
            points.add(new Vector(-half, h, half));
            points.add(new Vector(half, h, half));
        }
    }
}
