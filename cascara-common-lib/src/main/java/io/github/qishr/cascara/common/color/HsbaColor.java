// # License & Terms
//
// This file is part of **Cascara**.
//
// **Cascara** is free software: you can redistribute it and/or modify
// it under the terms of the GNU General Public License as published by
// the Free Software Foundation, either version 3 of the License, or
// (at your option) any later version.
//
// This program is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
// GNU General Public License for more details.
//
// You should have received a copy of the GNU General Public License
// along with this program. If not, see <https://www.gnu.org/licenses/>.
//
// ---
//
// ## Special Runtime Exception
//
// As a special exception, the copyright holders of this library give you
// permission to link this library with independent modules to produce an
// executable, regardless of the license terms of these independent modules,
// and to copy and distribute the resulting executable under terms of your
// choice, provided that you also meet, for each linked independent module,
// the terms and conditions of the license of that module.
//
// An independent module is a module which is not derived from or based on
// this library. If you modify this library, you may extend this exception
// to your version of the library, but you are not obligated to do so. If
// you do not wish to do so, delete this exception statement from your
// version.

package io.github.qishr.cascara.common.color;

import java.util.Objects;

import io.github.qishr.cascara.common.util.Duplicable;
import io.github.qishr.cascara.common.util.StringUtils;

public final class HsbaColor implements ColorPrimitive, Duplicable<HsbaColor> {
    double hue;
    double saturation;
    double brightness;
    double alpha;

    public HsbaColor(double hue, double saturation, double brightness) {
        this(hue, saturation, brightness, 1);
    }

    public HsbaColor(double hue, double saturation, double brightness, double alpha) {
        validate(saturation, brightness);
        this.hue = hue;
        this.saturation = saturation;
        this.brightness = brightness;
        this.alpha = alpha;
    }

    public double getHue() { return hue; }
    public double getSaturation() { return saturation; }
    public double getBrightness() { return brightness; }

    public double getAlpha() { return alpha; }

    public HsbaColor setHue(double hue) {
        this.hue = hue;
        return this;
    }

    public HsbaColor setSaturation(double saturation) {
        this.saturation = saturation;
        return this;
    }

    public HsbaColor setBrightness(double brightness) {
        this.brightness = Math.min(1.0, brightness);
        return this;
    }

    public HsbaColor setAlpha(double alpha) {
        this.alpha = alpha;
        return this;
    }

    @Override
    public HsbaColor duplicate() {
        return new HsbaColor(hue, saturation, brightness, alpha);
    }

    @Override
    public RgbaColor toRgbaColor() {
        // normalize the hue
        double normalizedHue = ((hue % 360) + 360) % 360;
        hue = normalizedHue/360;

        double r = 0, g = 0, b = 0;
        if (saturation == 0) {
            r = g = b = brightness;
        } else {
            double h = (hue - Math.floor(hue)) * 6.0;
            double f = h - Math.floor(h);
            double p = brightness * (1.0 - saturation);
            double q = brightness * (1.0 - saturation * f);
            double t = brightness * (1.0 - (saturation * (1.0 - f)));
            switch ((int) h) {
                case 0:
                    r = brightness;
                    g = t;
                    b = p;
                    break;
                case 1:
                    r = q;
                    g = brightness;
                    b = p;
                    break;
                case 2:
                    r = p;
                    g = brightness;
                    b = t;
                    break;
                case 3:
                    r = p;
                    g = q;
                    b = brightness;
                    break;
                case 4:
                    r = t;
                    g = p;
                    b = brightness;
                    break;
                case 5:
                    r = brightness;
                    g = p;
                    b = q;
                    break;
            }
        }
        return new RgbaColor(r, g, b, alpha);
    }

    //
    //
    //

    public boolean equals(Object other) {
        return other instanceof HsbaColor that &&
            Objects.equals(this.hue, that.hue) &&
            Objects.equals(this.saturation, that.saturation) &&
            Objects.equals(this.brightness, that.brightness) &&
            Objects.equals(this.alpha, that.alpha);
    }

    public int hashCode() {
        return (int)((255 + 255 + 255 + 255 * hue) +
               (255 + 255 + 255 *saturation) +
               (255 + 255 * brightness) +
               (255 * alpha));
    }

    public String toString() {
        return String.format(
            "hsba(%s, %s, %s, %s)",
            StringUtils.fromDouble(hue, 3),
            StringUtils.fromDouble(saturation, 3),
            StringUtils.fromDouble(brightness, 3),
            StringUtils.fromDouble(alpha, 3)
        );
    }

    //
    //
    //

    private static void validate(double saturation, double brightness) {
        if (saturation < 0.0 || saturation > 1.0) {
            throw new IllegalArgumentException("Color.hsb's saturation parameter (" + saturation + ") expects values 0.0-1.0");
        }
        if (brightness < 0.0 || brightness > 1.0) {
            throw new IllegalArgumentException("Color.hsb's brightness parameter (" + brightness + ") expects values 0.0-1.0");
        }
    }
}
