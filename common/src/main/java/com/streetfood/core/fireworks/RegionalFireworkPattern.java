package com.streetfood.core.fireworks;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** An addon-defined planar burst. Coordinates are normalized and are used as spark velocities. */
public record RegionalFireworkPattern(String translationKey, String shapeTranslationKey,
        Optional<ResourceLocation> starModel, List<Point> points) {
    public static final int MAX_POINTS = 80;

    public RegionalFireworkPattern {
        if (translationKey.isBlank()) {
            throw new IllegalArgumentException("A regional firework needs an item translation key");
        }
        if (shapeTranslationKey.isBlank()) {
            throw new IllegalArgumentException("A regional firework needs a shape translation key");
        }
        Objects.requireNonNull(starModel);
        points = List.copyOf(points);
        if (points.isEmpty() || points.size() > MAX_POINTS) {
            throw new IllegalArgumentException("A regional firework needs 1–" + MAX_POINTS + " points");
        }
    }

    public static final class Point {
        private final double x;
        private final double y;
        private final IntList color;

        public Point(double x, double y, int rgb) {
            if (!Double.isFinite(x) || !Double.isFinite(y) || Math.abs(x) > 1 || Math.abs(y) > 1
                    || rgb < 0 || rgb > 0xffffff) {
                throw new IllegalArgumentException("Expected normalized coordinates and a 24-bit RGB color");
            }
            this.x = x;
            this.y = y;
            this.color = IntList.of(rgb);
        }

        public double x() { return x; }
        public double y() { return y; }
        public IntList color() { return color; }
    }
}
