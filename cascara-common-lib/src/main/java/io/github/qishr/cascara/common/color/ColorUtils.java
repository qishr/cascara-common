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

import java.util.List;
import java.util.Locale;

import io.github.qishr.cascara.common.diagnostic.message.GenericMessage;
import io.github.qishr.cascara.common.i18n.exception.LocalizableRuntimeException;
import io.github.qishr.cascara.common.text.StringUtils;

public class ColorUtils {
    private static final double BRIGHTNESS_STEP = 0.125;
    private static final double SATURATION_STEP = 0.25;
    private static final String RESET = "\u001B[0m";

    private ColorUtils() {
        // No public constructor
    }

    //
    // Convert color class to other color class
    //

    public static HsbaColor toHsbaColor(ColorPrimitive color) {
        RgbaColor rgba = color.toRgbaColor();
        return toHsbaColor(rgba.red, rgba.green, rgba.blue, rgba.getAlpha());
    }

    public static HslaColor toHslaColor(ColorPrimitive color) {
        RgbaColor rgba = color.toRgbaColor();
        return toHslaColor(rgba.red, rgba.green, rgba.blue, rgba.getAlpha());
    }

    public static RgbaColor toRgbaColor(ColorPrimitive color) {
        return color.toRgbaColor();
    }

    public static Ansi16Color toAnsi16Color(ColorPrimitive color) {
        return Ansi16Color.nearest(color.toRgbaColor());
    }

    public static Ansi256Color toAnsi256Color(ColorPrimitive color) {
        return Ansi256Color.nearest(color.toRgbaColor());
    }

    //
    // Convert to String
    //

    public static String toRgbHex(ColorPrimitive color) {
        RgbaColor rgba = color.toRgbaColor();
        return String.format(
            "#%02X%02X%02X",
            (int) (rgba.getRed()),
            (int) (rgba.getGreen()),
            (int) (rgba.getBlue())
        );
    }

    public static String toRgbaHex(ColorPrimitive color) {
        RgbaColor rgba = color.toRgbaColor();
        if (rgba.alpha * 255 > 254.5) {
            return toRgbHex(rgba);
        }
        String hex = String.format(
            "#%02X%02X%02X%02X",
            (int) (rgba.getRed()),
            (int) (rgba.getGreen()),
            (int) (rgba.getBlue()),
            (int) (rgba.getAlpha() * 255)
        );
        return hex;
    }

    public static String toAnsiTrueColor(ColorPrimitive foreground, ColorPrimitive background) {
        if (foreground == null && background == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("\u001B[");
        if (foreground != null) {
            RgbaColor fg = ColorUtils.toRgbaColor(foreground);
            sb.append(String.format("38;2;%d;%d;%d", fg.getRed(), fg.getGreen(), fg.getBlue()));
        }
        if (background != null) {
            if (foreground != null) {
                sb.append(";");
            }
            RgbaColor bg = ColorUtils.toRgbaColor(background);
            sb.append(String.format("48;2;%d;%d;%d", bg.getRed(), bg.getGreen(), bg.getBlue()));
        }
        sb.append("m");
        return sb.toString();
    }

    public static String toAnsiForeground(ColorPrimitive color) {
        if (color == null) {
            return "";
        }
        if (color instanceof Ansi16Color ansi) {
            return ansi.foreground();
        } else if (color instanceof Ansi256Color ansi) {
            return ansi.foreground();
        } else {
            RgbaColor rgba = ColorUtils.toRgbaColor(color);
            return String.format("\u001B[38;2;%d;%d;%dm", rgba.getRed(), rgba.getGreen(), rgba.getBlue());
        }
    }

    public static String toAnsiBackground(ColorPrimitive color) {
        if (color == null) {
            return "";
        }
        if (color instanceof Ansi16Color ansi) {
            return ansi.background();
        } else if (color instanceof Ansi256Color ansi) {
            return ansi.background();
        } else {
            RgbaColor rgba = ColorUtils.toRgbaColor(color);
            return String.format("\u001B[48;2;%d;%d;%dm", rgba.getRed(), rgba.getGreen(), rgba.getBlue());
        }
    }

    //
    // Convert String to color
    //

    public static ColorPrimitive toColor(String colorString) {
        if (colorString == null) {
            throw new LocalizableRuntimeException(GenericMessage.UNEXPECTED_NULL_VALUE, "ColorUtils", "toColor");
        }
        if (colorString.isEmpty()) {
            throw new LocalizableRuntimeException(ColorMessage.INVALID_COLOR_FORMAT, colorString);
        }
        colorString = colorString.toLowerCase(Locale.ROOT);
        ColorPrimitive color = null;
        if (colorString.startsWith("#") || colorString.startsWith("0x")) {
            color = parseHex(colorString);
        } else if (colorString.startsWith("rgba(")) {
            color = toRgbaColor(StringUtils.parseNumberList(stripCloseParen(colorString.substring(5))));
        } else if (colorString.startsWith("rgb(")) {
            color = toRgbaColor(StringUtils.parseNumberList(stripCloseParen(colorString.substring(4))));
        } else if (colorString.startsWith("hsba(")) {
            color = toHsbaColor(StringUtils.parseNumberList(stripCloseParen(colorString.substring(5))));
        } else if (colorString.startsWith("hsl(")) {
            color = toHsbaColor(StringUtils.parseNumberList(stripCloseParen(colorString.substring(4))));
        }
        if (color == null) {
            throw new ColorException(ColorMessage.INVALID_COLOR_FORMAT, colorString);
        }
        return color;
    }

    //
    // Convert numeric components to color
    //

    public static RgbaColor toRgbaColor(List<Number> components) {
        if (components.size() < 3) {
            return null;
        } else {
            if (components.get(0) instanceof Double ||
                components.get(1) instanceof Double ||
                components.get(2) instanceof Double)
            {
                double red = components.get(0).doubleValue();
                double green = components.get(1).doubleValue();
                double blue = components.get(2).doubleValue();
                double alpha = components.size() > 3
                    ? components.get(3).doubleValue()
                    : 1;
                return new RgbaColor(red, green, blue, alpha);
            } else {
                int red = components.get(0).intValue();
                int green = components.get(1).intValue();
                int blue = components.get(2).intValue();
                double alpha = components.size() > 3
                    ? components.get(3).doubleValue()
                    : 1;
                return new RgbaColor(red, green, blue, alpha);
            }
        }
    }

    public static HsbaColor toHsbaColor(List<Number> components) {
        if (components.size() < 3) {
            return null;
        } else {
            double hue = components.get(0).doubleValue();
            double saturation = components.get(1).doubleValue();
            double brightness = components.get(2).doubleValue();
            double alpha = components.size() > 3
                ? components.get(3).doubleValue()
                : 1;
            return new HsbaColor(hue, saturation, brightness, alpha);
        }
    }

    public static HsbaColor toHsbaColor(int red, int green, int blue, double alpha) {
        double r = red / 255.0;
        double g = green / 255.0;
        double b = blue / 255.0;
        double hue, saturation, brightness;

        double cmax = (r > g) ? r : g;
        if (b > cmax) cmax = b;
        double cmin = (r < g) ? r : g;
        if (b < cmin) cmin = b;

        brightness = cmax;
        if (cmax != 0)
            saturation = (cmax - cmin) / cmax;
        else
            saturation = 0;

        if (saturation == 0) {
            hue = 0;
        } else {
            double redc = (cmax - r) / (cmax - cmin);
            double greenc = (cmax - g) / (cmax - cmin);
            double bluec = (cmax - b) / (cmax - cmin);
            if (r == cmax)
                hue = bluec - greenc;
            else if (g == cmax)
                hue = 2.0 + redc - bluec;
            else
                hue = 4.0 + greenc - redc;
            hue = hue / 6.0;
            if (hue < 0)
                hue = hue + 1.0;
        }
        return new HsbaColor(hue * 360, saturation, brightness, alpha);
    }

    public static HslaColor toHslaColor(int red, int green, int blue, double alpha) {
        double r = red / 255.0;
        double g = green / 255.0;
        double b = blue / 255.0;
        double a = alpha;

        double max = Math.max(r, Math.max(g, b));
        double min = Math.min(r, Math.min(g, b));
        double delta = max - min;

        double lightness = (max + min) / 2.0;

        double saturation;
        if (delta == 0.0) {
            saturation = 0.0;
        } else {
            saturation = delta / (1.0 - Math.abs(2.0 * lightness - 1.0));
        }

        double hue;
        if (delta == 0.0) {
            hue = 0.0;
        } else if (max == r) {
            hue = 60.0 * (((g - b) / delta) % 6.0);
        } else if (max == g) {
            hue = 60.0 * (((b - r) / delta) + 2.0);
        } else {
            hue = 60.0 * (((r - g) / delta) + 4.0);
        }

        if (hue < 0.0) {
            hue += 360.0;
        }
        if (hue >= 360.0) {
            hue -= 360.0;
        }

        return new HslaColor(hue, saturation, lightness, a);
    }

    //
    //
    //

    /// Gets the relative luminance of an RGB color, this is useful in determining the contrast ratio
    /// between two colors.
    /// @param color The color.
    /// @see https://www.w3.org/TR/WCAG20/#relativeluminancedef
    public static double relativeLuminance(RgbaColor color) {
        double rs = color.red / 255.0;
        double gs = color.green / 255.0;
        double bs = color.blue / 255.0;
        double rr = rs <= 0.03928 ? rs / 12.92 : Math.pow((rs + 0.055) / 1.055, 2.4);
        double rg = gs <= 0.03928 ? gs / 12.92 : Math.pow((gs + 0.055) / 1.055, 2.4);
        double rb = bs <= 0.03928 ? bs / 12.92 : Math.pow((bs + 0.055) / 1.055, 2.4);
        return rr * 0.2126 + rg * 0.7152 + rb * 0.0722;
    }

    public static double contrastRatio(double luminance1, double luminance2) {
        if (luminance1 < luminance2) {
            return (luminance2 + 0.05) / (luminance1 + 0.05);
        }
        return (luminance1 + 0.05) / (luminance2 + 0.05);
    }

    //
    // Adjust
    //

    /// RGB interpolation
    public static RgbaColor lerp(ColorPrimitive a, ColorPrimitive b, double t) {
        RgbaColor x = a.toRgbaColor();
        RgbaColor y = b.toRgbaColor();
        t = Math.clamp(t, 0, 1);
        double red = lerp(x.getRed() / 255.0, y.getRed() / 255.0, t);
        double blue = lerp(x.getBlue() / 255.0, y.getBlue() / 255.0, t);
        double green = lerp(x.getGreen() / 255.0, y.getGreen() / 255.0, t);
        double alpha = lerp(x.getAlpha(), y.getAlpha(), t);
        RgbaColor color = new RgbaColor(red, green, blue, alpha);
        return color;
    }

    /// Hue interpolation
    public static HsbaColor lerp(HsbaColor a, HsbaColor b, double t) {
        double dh;
        if (b.hue > a.hue && b.hue - a.hue > 180) {
            dh = b.hue - (a.hue + 360);
        } else if (b.hue < a.hue && a.hue - b.hue > 180) {
            dh = b.hue + 360 - a.hue;
        } else {
            dh = b.hue - a.hue;
        }
        double hue = a.hue + t * dh;
        double sat = lerp(a.saturation, b.saturation, t);
        double bri = lerp(a.brightness, b.brightness, t);
        double alp = lerp(a.alpha, b.alpha, t);
        HsbaColor color = new HsbaColor(hue, sat, bri, alp);
        return color;
    }

    public static RgbaColor brighten(ColorPrimitive color) {
        return deriveColor(color.toRgbaColor(), 0, 1.0, 1.0 + BRIGHTNESS_STEP, 1.0);
    }

    public static HsbaColor brighten(HsbaColor color) {
        return deriveColor(color, 0, 1.0, 1.0 + BRIGHTNESS_STEP, 1.0);
    }

    public static RgbaColor darken(ColorPrimitive color) {
        return deriveColor(color.toRgbaColor(), 0, 1.0, 1.0 - BRIGHTNESS_STEP, 1.0);
    }

    public static HsbaColor darken(HsbaColor color) {
        return deriveColor(color, 0, 1.0, 1.0 - BRIGHTNESS_STEP, 1.0);
    }

    public static RgbaColor saturate(ColorPrimitive color) {
        return deriveColor(color.toRgbaColor(), 0, 1.0 + SATURATION_STEP, 1.0, 1.0);
    }

    public static HsbaColor saturate(HsbaColor color) {
        return deriveColor(color, 0, 1.0 + SATURATION_STEP, 1.0, 1.0);
    }

    public static RgbaColor desaturate(RgbaColor color) {
        return deriveColor(color, 0, 1.0 - SATURATION_STEP, 1.0, 1.0);
    }

    public static HsbaColor desaturate(HsbaColor color) {
        return deriveColor(color, 0, 1.0 - SATURATION_STEP, 1.0, 1.0);
    }

    public static RgbaColor deriveColor(RgbaColor color, double hueShift, double saturationFactor,
        double brightnessFactor, double opacityFactor) {

        HsbaColor hsba = ColorUtils.toHsbaColor(color);

        /* Allow brightness increase of black color */
        double b = hsba.brightness;
        if (b == 0 && brightnessFactor > 1.0) {
            b = 0.05;
        }

        double h = (((hsba.hue + hueShift) % 360) + 360) % 360;
        double s = Math.max(Math.min(hsba.saturation * saturationFactor, 1.0), 0.0);
        b = Math.max(Math.min(b * brightnessFactor, 1.0), 0.0);
        double a = Math.max(Math.min(hsba.alpha * opacityFactor, 1.0), 0.0);

        HsbaColor hsbaResult = new HsbaColor(h, s, b, a);
        return hsbaResult.toRgbaColor();
    }

    public static HsbaColor deriveColor(HsbaColor color, double hueShift, double saturationFactor, double brightnessFactor, double opacityFactor) {
        double h = (((color.hue + hueShift) % 360) + 360) % 360;
        double s = Math.max(Math.min(color.saturation * saturationFactor, 1.0), 0.0);
        double b = Math.max(Math.min(color.brightness * brightnessFactor, 1.0), 0.0);
        double a = Math.max(Math.min(color.alpha * opacityFactor, 1.0), 0.0);
        return new HsbaColor(h, s, b, a);
    }

    //
    //
    //

    public static void copy(ColorPrimitive from, ColorPrimitive to) {
        if (from instanceof HsbaColor fromHsba &&  to instanceof HsbaColor toHsba) {
            toHsba.hue = fromHsba.hue;
            toHsba.saturation = fromHsba.saturation;
            toHsba.brightness = fromHsba.brightness;
            toHsba.alpha = fromHsba.alpha;
        } else {
            if (to instanceof RgbaColor toRgba) {
                RgbaColor fromRgba = from.toRgbaColor();
                toRgba.red = fromRgba.red;
                toRgba.green = fromRgba.green;
                toRgba.blue = fromRgba.blue;
                toRgba.alpha = fromRgba.alpha;
            } else if (to instanceof HsbaColor toHsba) {
                HsbaColor fromHsba = toHsbaColor(from);
                toHsba.hue = fromHsba.hue;
                toHsba.saturation = fromHsba.saturation;
                toHsba.brightness = fromHsba.brightness;
                toHsba.alpha = fromHsba.alpha;
            }
        }
    }

    public static String toAnsiString(ColorPrimitive color) {
        String foreground = ColorUtils.toAnsiForeground(color);
        String background = ColorUtils.toAnsiBackground(color);
        return background + "  " + RESET + " " + foreground + color + RESET;
    }

    //
    // Private Helpers
    //

    private static RgbaColor parseHex(String color) {
        if (color.startsWith("#")) {
            color = color.substring(1);
        } else if (color.startsWith("0x")) {
            color = color.substring(2);
        }

        int len = color.length();
        double alpha = 1;

        try {
            int r;
            int g;
            int b;
            int a;

            if (len == 3) {
                r = Integer.parseInt(color.substring(0, 1), 16);
                g = Integer.parseInt(color.substring(1, 2), 16);
                b = Integer.parseInt(color.substring(2, 3), 16);
                return new RgbaColor(r / 15.0, g / 15.0, b / 15.0, alpha);
            } else if (len == 4) {
                r = Integer.parseInt(color.substring(0, 1), 16);
                g = Integer.parseInt(color.substring(1, 2), 16);
                b = Integer.parseInt(color.substring(2, 3), 16);
                a = Integer.parseInt(color.substring(3, 4), 16);
                return new RgbaColor(r / 15.0, g / 15.0, b / 15.0,
                        alpha * a / 15.0);
            } else if (len == 6) {
                r = Integer.parseInt(color.substring(0, 2), 16);
                g = Integer.parseInt(color.substring(2, 4), 16);
                b = Integer.parseInt(color.substring(4, 6), 16);
                return new RgbaColor(r, g, b, alpha);
            } else if (len == 8) {
                r = Integer.parseInt(color.substring(0, 2), 16);
                g = Integer.parseInt(color.substring(2, 4), 16);
                b = Integer.parseInt(color.substring(4, 6), 16);
                a = Integer.parseInt(color.substring(6, 8), 16);
                return new RgbaColor(r, g, b, alpha * a / 255.0);
            }
        } catch (NumberFormatException nfe) {}

        throw new IllegalArgumentException("Invalid color specification");
    }

    private static double lerp(double a, double b, double t) {
        return a + t * (b - a);
    }

    private static String stripCloseParen(String string) {
        int pos = string.indexOf(")");
        if (pos > -1) {
            return string.substring(0, pos - 1);
        }
        return string;
    }
}
