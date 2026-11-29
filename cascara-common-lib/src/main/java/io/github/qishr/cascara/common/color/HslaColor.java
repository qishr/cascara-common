package io.github.qishr.cascara.common.color;

import java.util.Objects;

import io.github.qishr.cascara.common.text.StringUtils;
import io.github.qishr.cascara.common.util.Duplicable;

public class HslaColor implements  ColorPrimitive, Duplicable<HslaColor> {
    double hue;
    double saturation;
    double lightness;
    double alpha;

    public HslaColor(double hue, double saturation, double lightness, double alpha) {
        this.hue = hue;
        this.saturation = saturation;
        this.lightness = lightness;
        this.alpha = alpha;
    }

    public double getHue() { return hue; }
    public double getSaturation() { return saturation; }
    public double getLightness() { return lightness; }
    public double getAlpha() { return alpha; }

    public HslaColor setHue(double hue) {
        this.hue = hue;
        return this;
    }

    public HslaColor setSaturation(double saturation) {
        this.saturation = Math.min(1.0, saturation);
        return this;
    }

    public HslaColor setLightness(double lightness) {
        this.lightness = Math.min(1.0, lightness);
        return this;
    }

    public HslaColor setAlpha(double alpha) {
        this.alpha = alpha;
        return this;
    }

    @Override
    public HslaColor duplicate() {
        return new HslaColor(hue, saturation, lightness, alpha);
    }

    public RgbaColor toRgbaColor() {
        double h = hue % 360.0;
        if (h < 0.0) {
            h += 360.0;
        }
        double s = clamp01(saturation);
        double l = clamp01(lightness);
        double a = clamp01(alpha);

        double c = (1.0 - Math.abs(2.0 * l - 1.0)) * s;
        double hPrime = h / 60.0;
        double x = c * (1.0 - Math.abs((hPrime % 2.0) - 1.0));

        double r1;
        double g1;
        double b1;

        if (hPrime < 1.0) {
            r1 = c;
            g1 = x;
            b1 = 0.0;
        } else if (hPrime < 2.0) {
            r1 = x;
            g1 = c;
            b1 = 0.0;
        } else if (hPrime < 3.0) {
            r1 = 0.0;
            g1 = c;
            b1 = x;
        } else if (hPrime < 4.0) {
            r1 = 0.0;
            g1 = x;
            b1 = c;
        } else if (hPrime < 5.0) {
            r1 = x;
            g1 = 0.0;
            b1 = c;
        } else {
            r1 = c;
            g1 = 0.0;
            b1 = x;
        }

        double m = l - c / 2.0;
        double r = clamp01(r1 + m);
        double g = clamp01(g1 + m);
        double b = clamp01(b1 + m);

        return new RgbaColor(r, g, b, a);
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    //
    //
    //

    public boolean equals(Object other) {
        return other instanceof HslaColor that &&
            Objects.equals(this.hue, that.hue) &&
            Objects.equals(this.saturation, that.saturation) &&
            Objects.equals(this.lightness, that.lightness) &&
            Objects.equals(this.alpha, that.alpha);
    }

    public int hashCode() {
        return (int)((255 + 255 + 255 + 255 * hue) +
               (255 + 255 + 255 *saturation) +
               (255 + 255 * lightness) +
               (255 * alpha));
    }

    public String toString() {
        return String.format(
            "hsla(%s, %s, %s, %s)",
            StringUtils.fromDouble(hue, 3),
            StringUtils.fromDouble(saturation, 3),
            StringUtils.fromDouble(lightness, 3),
            StringUtils.fromDouble(alpha, 3)
        );
    }
}
