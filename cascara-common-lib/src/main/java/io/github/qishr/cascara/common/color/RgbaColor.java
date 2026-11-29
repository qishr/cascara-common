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

public final class RgbaColor implements ColorPrimitive, Duplicable<RgbaColor> {
    int red;
    int green;
    int blue;
    double alpha;

    public RgbaColor(int red, int green, int blue) {
        this(red, green, blue, 1.0);
    }

    public RgbaColor(int red, int green, int blue, double alpha) {
        validate(red, green, blue);
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
    }

    public RgbaColor(double red, double green, double blue) {
        this(red, green, blue, 1.0);
    }

    public RgbaColor(double red, double green, double blue, double alpha) {
        this((int)(red * 255), (int)(green * 255), (int)(blue * 255), alpha);
    }

    public int getRed() { return red; }
    public int getGreen() { return green; }
    public int getBlue() { return blue; }

    public double getAlpha() { return alpha; }

    public RgbaColor setRed(int red) {
        this.red = red;
        return this;
    }

    public RgbaColor setGreen(int green) {
        this.green = green;
        return this;
    }

    public RgbaColor setBlue(int blue) {
        this.blue = blue;
        return this;
    }

    public RgbaColor setAlpha(double alpha) {
        this.alpha = alpha;
        return this;
    }

    @Override
    public RgbaColor duplicate() {
        return new RgbaColor(red, green, blue, alpha);
    }

    @Override
    public RgbaColor toRgbaColor() {
        return this;
    }

    //
    //
    //

    public boolean equals(Object other) {
        return other instanceof RgbaColor that &&
            Objects.equals(this.red, that.red) &&
            Objects.equals(this.green, that.green) &&
            Objects.equals(this.blue, that.blue) &&
            Objects.equals(this.alpha, that.alpha);
    }

    public int hashCode() {
        return (int)((255 + 255 + 255 +  red) +
               (255 + 255 +  green) +
               (255 +  blue) +
               (alpha));
    }

    public String toString() {
        return String.format(
            "rgba(%d, %d, %d, %s)",
            red, green, blue,
            StringUtils.fromDouble(alpha, 3)
        );
    }

    //
    //
    //

    private static void validate(int red, int green, int blue) {
        if (red < 0 || red > 255) {
            throw new ColorException(ColorMessage.INVALID_RED, red);
        }
        if (green < 0 || green > 255) {
            throw new ColorException(ColorMessage.INVALID_GREEN, green);
        }
        if (blue < 0 || blue > 255) {
            throw new ColorException(ColorMessage.INVALID_BLUE, blue);
        }
    }
}
