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

import java.util.HashMap;
import java.util.Map;

import io.github.qishr.cascara.common.annotation.Nullable;

public enum Ansi256Color implements ColorPrimitive {

    // 0..15: Standard System Colors
    BLACK  ("Black"),
    MAROON ("Maroon"),
    GREEN  ("Green"),
    OLIVE  ("Olive"),
    NAVY   ("Navy"),
    PURPLE ("Purple"),
    TEAL   ("Teal"),
    SILVER ("Silver"),
    GREY   ("Grey"),
    RED    ("Red"),
    LIME   ("Lime"),
    YELLOW ("Yellow"),
    BLUE   ("Blue"),
    FUCHSIA("Fuchsia"),
    AQUA   ("Aqua"),
    WHITE  ("White"),

    // 16..231: 6x6x6 Color Cube (Official XTerm / X11 Names)
    GREY0               ("Grey 0"),
    NAVY_BLUE           ("Navy Blue"),
    DARK_BLUE           ("Dark Blue"),
    BLUE_3              ("Blue 3"),
    BLUE_3_A            ("Blue 3"),
    BLUE_1              ("Blue 1"),
    DARK_GREEN          ("Dark Green"),
    DEEP_SKY_BLUE_4     ("Deep Sky Blue 4"),
    DEEP_SKY_BLUE_4_A   ("Deep Sky Blue 4"),
    DEEP_SKY_BLUE_4_B   ("Deep Sky Blue 4"),
    DODGER_BLUE_3       ("Dodger Blue 3"),
    DODGER_BLUE_2       ("Dodger Blue 2"),
    GREEN_4             ("Green 4"),
    SPRING_GREEN_4      ("Spring Green 4"),
    TURQUOISE_4         ("Turquoise 4"),
    DEEP_SKY_BLUE_3     ("Deep Sky Blue 3"),

    // 32...
    DEEP_SKY_BLUE_3_A   ("Deep Sky Blue 3"),
    DODGER_BLUE_1       ("Dodger Blue 1"),
    GREEN_3             ("Green 3"),
    SPRING_GREEN_3      ("Spring Green 3"),
    DARK_CYAN           ("Dark Cyan"),
    LIGHT_SEA_GREEN     ("Light Sea Green"),
    DEEP_SKY_BLUE_2     ("Deep Sky Blue 2"),
    DEEP_SKY_BLUE_1     ("Deep Sky Blue 1"),
    GREEN_3_A           ("Green 3"),
    SPRING_GREEN_3_A    ("Spring Green 3"),
    SPRING_GREEN_2      ("Spring Green 2"),
    CYAN_3              ("Cyan 3"),
    DARK_TURQUOISE      ("Dark Turquoise"),
    TURQUOISE_2         ("Turquoise 2"),
    GREEN_1             ("Green 1"),
    SPRING_GREEN_1      ("Spring Green 1"),

    // 48...
    SPRING_GREEN_1_A    ("Spring Green 1"),
    MEDIUM_SPRING_GREEN ("Medium Spring Green"),
    CYAN_2              ("Cyan 2"),
    CYAN_1              ("Cyan 1"),
    DARK_RED            ("Dark Red"),
    DEEP_PINK_4         ("Deep Pink 4"),
    PURPLE_4            ("Purple 4"),
    PURPLE_4_A          ("Purple 4"),
    PURPLE_3            ("Purple 3"),
    BLUE_VIOLET         ("Blue Violet"),
    ORANGE_4            ("Orange 4"),
    GREY_37             ("Grey 37"),
    MEDIUM_PURPLE_4     ("Medium Purple 4"),
    SLATE_BLUE_3        ("Slate Blue 3"),
    SLATE_BLUE_3_A      ("Slate Blue 3"),
    ROYAL_BLUE_1        ("Royal Blue 1"),

    // 64...
    CHARTREUSE_4        ("Chartreuse 4"),
    DARK_SEA_GREEN_4    ("Dark Sea Green 4"),
    PALE_TURQUOISE_4    ("Pale Turquoise 4"),
    STEEL_BLUE          ("Steel Blue"),
    STEEL_BLUE_3        ("Steel Blue 3"),
    CORNFLOWER_BLUE     ("Cornflower Blue"),
    CHARTREUSE_3        ("Chartreuse 3"),
    DARK_SEA_GREEN_4_A  ("Dark Sea Green 4"),
    CADET_BLUE          ("Cadet Blue"),
    CADET_BLUE_A        ("Cadet Blue"),
    SKY_BLUE_3          ("Sky Blue 3"),
    STEEL_BLUE_1        ("Steel Blue 1"),
    CHARTREUSE_3_A      ("Chartreuse 3"),
    PALE_GREEN_3        ("Pale Green 3"),
    SEA_GREEN_3         ("Sea Green 3"),
    AQUAMARINE_3        ("Aquamarine 3"),

    // 80...
    MEDIUM_TURQUOISE    ("Medium Turquoise"),
    STEEL_BLUE_1_A      ("Steel Blue 1"),
    CHARTREUSE_2        ("Chartreuse 2"),
    SEA_GREEN_2         ("Sea Green 2"),
    SEA_GREEN_1         ("Sea Green 1"),
    SEA_GREEN_1_A       ("Sea Green 1"),
    AQUAMARINE_1        ("Aquamarine 1"),
    DARK_SLATE_GRAY_1   ("Dark Slate Gray 1"),
    DARK_RED_A          ("Dark Red"),
    DEEP_PINK_4_A       ("Deep Pink 4"),
    DARK_MAGENTA        ("Dark Magenta"),
    DARK_MAGENTA_A      ("Dark Magenta"),
    DARK_VIOLET         ("Dark Violet"),
    PURPLE_A            ("Purple"),
    ORANGE_4_A          ("Orange 4"),
    LIGHT_SALMON_4      ("Light Salmon 4"),

    // 96...
    PLUM_4              ("Plum 4"),
    MEDIUM_PURPLE_3     ("Medium Purple 3"),
    MEDIUM_PURPLE_3_A   ("Medium Purple 3"),
    SLATE_BLUE_1        ("Slate Blue 1"),
    YELLOW_4            ("Yellow 4"),
    WHEAT_4             ("Wheat 4"),
    GREY_53             ("Grey 53"),
    LIGHT_SLATE_GREY    ("Light Slate Grey"),
    MEDIUM_PURPLE       ("Medium Purple"),
    LIGHT_SLATE_BLUE    ("Light Slate Blue"),
    YELLOW_4_A          ("Yellow 4"),
    DARK_OLIVE_GREEN_3  ("Dark Olive Green 3"),
    DARK_SEA_GREEN      ("Dark Sea Green"),
    LIGHT_SKY_BLUE_3    ("Light Sky Blue 3"),
    LIGHT_SKY_BLUE_3_A  ("Light Sky Blue 3"),
    SKY_BLUE_2          ("Sky Blue 2"),

    // 112...
    CHARTREUSE_3_B      ("Chartreuse 3"),
    DARK_OLIVE_GREEN_3_A("Dark Olive Green 3"),
    PALE_GREEN_3_A      ("Pale Green 3"),
    DARK_SEA_GREEN_3    ("Dark Sea Green 3"),
    DARK_SLATE_GRAY_3   ("Dark Slate Gray 3"),
    SKY_BLUE_1          ("Sky Blue 1"),
    CHARTREUSE_1        ("Chartreuse 1"),
    LIGHT_GREEN         ("Light Green"),
    LIGHT_GREEN_A       ("Light Green"),
    PALE_GREEN_1        ("Pale Green 1"),
    AQUAMARINE_1_A      ("Aquamarine 1"),
    DARK_SLATE_GRAY_1_A ("Dark Slate Gray 1"),
    RED_3               ("Red 3"),
    DEEP_PINK_4_B       ("Deep Pink 4"),
    MEDIUM_VIOLET_RED   ("Medium Violet Red"),
    MAGENTA_3           ("Magenta 3"),

    // 128...
    DARK_VIOLET_A       ("Dark Violet"),
    PURPLE_B            ("Purple"),
    DARK_ORANGE_3       ("Dark Orange 3"),
    INDIAN_RED          ("Indian Red"),
    HOT_PINK_3          ("Hot Pink 3"),
    MEDIUM_ORCHID_3     ("Medium Orchid 3"),
    MEDIUM_ORCHID       ("Medium Orchid"),
    MEDIUM_PURPLE_2     ("Medium Purple 2"),
    DARK_GOLDENROD      ("Dark Goldenrod"),
    LIGHT_SALMON_3      ("Light Salmon 3"),
    ROSY_BROWN          ("Rosy Brown"),
    GREY_63             ("Grey 63"),
    MEDIUM_PURPLE_2_A   ("Medium Purple 2"),
    MEDIUM_PURPLE_1     ("Medium Purple 1"),
    GOLD_3              ("Gold 3"),
    DARK_KHAKI          ("Dark Khaki"),

    // 144...
    NAVAJO_WHITE_3      ("Navajo White 3"),
    GREY_69             ("Grey 69"),
    LIGHT_STEEL_BLUE    ("Light Steel Blue"),
    LIGHT_STEEL_BLUE_A  ("Light Steel Blue"),
    YELLOW_3            ("Yellow 3"),
    DARK_OLIVE_GREEN_3_B("Dark Olive Green 3"),
    DARK_SEA_GREEN_3_A  ("Dark Sea Green 3"),
    DARK_SEA_GREEN_2    ("Dark Sea Green 2"),
    LIGHT_CYAN_3        ("Light Cyan 3"),
    LIGHT_SKY_BLUE_1    ("Light Sky Blue 1"),
    GREEN_YELLOW        ("Green Yellow"),
    DARK_OLIVE_GREEN_2  ("Dark Olive Green 2"),
    PALE_GREEN_1_A      ("Pale Green 1"),
    DARK_SEA_GREEN_1    ("Dark Sea Green 1"),
    DARK_SEA_GREEN_1_A  ("Dark Sea Green 1"),
    PALE_TURQUOISE_1    ("Pale Turquoise 1"),

    // 160...
    RED_3_A             ("Red 3"),
    DEEP_PINK_3         ("Deep Pink 3"),
    DEEP_PINK_3_A       ("Deep Pink 3"),
    MAGENTA_3_A         ("Magenta 3"),
    MAGENTA_3_B         ("Magenta 3"),
    MAGENTA_2           ("Magenta 2"),
    DARK_ORANGE_3_A     ("Dark Orange 3"),
    INDIAN_RED_A        ("Indian Red"),
    HOT_PINK_3_A        ("Hot Pink 3"),
    HOT_PINK_2          ("Hot Pink 2"),
    ORCHID              ("Orchid"),
    MEDIUM_ORCHID_1     ("Medium Orchid 1"),
    ORANGE_3            ("Orange 3"),
    LIGHT_SALMON_3_A    ("Light Salmon 3"),
    LIGHT_PINK_3        ("Light Pink 3"),
    PINK_3              ("Pink 3"),

    // 176...
    PLUM_3              ("Plum 3"),
    VIOLET              ("Violet"),
    GOLD_3_A            ("Gold 3"),
    LIGHT_GOLDENROD_3   ("Light Goldenrod 3"),
    TAN                 ("Tan"),
    MISTY_ROSE_3        ("Misty Rose 3"),
    THISTLE_3           ("Thistle 3"),
    PLUM_2              ("Plum 2"),
    YELLOW_3_A          ("Yellow 3"),
    KHAKI_3             ("Khaki 3"),
    LIGHT_GOLDENROD_2   ("Light Goldenrod 2"),
    LIGHT_GRAY          ("Light Gray"),
    LIGHT_STEEL_BLUE_1  ("Light Steel Blue 1"),
    MISTY_ROSE_1        ("Misty Rose 1"),
    YELLOW_2            ("Yellow 2"),
    DARK_OLIVE_GREEN_1  ("Dark Olive Green 1"),

    // 192...
    DARK_OLIVE_GREEN_1_A("Dark Olive Green 1"),
    DARK_SEA_GREEN_1_B  ("Dark Sea Green 1"),
    HONEYDEW_2          ("Honeydew 2"),
    LIGHT_CYAN_1        ("Light Cyan 1"),
    RED_1               ("Red 1"),
    DEEP_PINK_2         ("Deep Pink 2"),
    DEEP_PINK_1         ("Deep Pink 1"),
    DEEP_PINK_1_A       ("Deep Pink 1"),
    MAGENTA_1           ("Magenta 1"),
    MAGENTA_1_A         ("Magenta 1"),
    ORANGE_RED_1        ("Orange Red 1"),
    INDIAN_RED_1        ("Indian Red 1"),
    INDIAN_RED_1_A      ("Indian Red 1"),
    HOT_PINK            ("Hot Pink"),
    HOT_PINK_A          ("Hot Pink"),
    MEDIUM_ORCHID_1_A   ("Medium Orchid 1"),

    // 208...
    DARK_ORANGE         ("Dark Orange"),
    SALMON_1            ("Salmon 1"),
    LIGHT_CORAL         ("Light Coral"),
    PALE_VIOLET_RED_1   ("Pale Violet Red 1"),
    ORCHID_2            ("Orchid 2"),
    ORCHID_1            ("Orchid 1"),
    ORANGE_1            ("Orange 1"),
    SANDY_BROWN         ("Sandy Brown"),
    LIGHT_SALMON_1      ("Light Salmon 1"),
    LIGHT_PINK_1        ("Light Pink 1"),
    PINK_1              ("Pink 1"),
    PLUM_1              ("Plum 1"),
    GOLD_1              ("Gold 1"),
    LIGHT_GOLDENROD_2_A ("Light Goldenrod 2"),
    LIGHT_GOLDENROD_2_B ("Light Goldenrod 2"),
    NAVAJO_WHITE_1      ("Navajo White 1"),

    // 234...
    MISTY_ROSE_1_A      ("Misty Rose 1"),
    THISTLE_1           ("Thistle 1"),
    YELLOW_1            ("Yellow 1"),
    LIGHT_GOLDENROD_1   ("Light Goldenrod 1"),
    KHAKI_1             ("Khaki 1"),
    WHEAT_1             ("Wheat 1"),
    CORNSILK_1          ("Cornsilk 1"),
    GREY_100            ("Grey 100"),

    // 232..255: 24-step Grayscale Ramp (8% .. 98% Lightness)
    GREY_3 ("Grey 3%"),   GREY_7("Grey 7%"),    GREY_11("Grey 11%"),  GREY_15("Grey 15%"),
    GREY_19("Grey 19%"),  GREY_23("Grey 23%"),  GREY_27("Grey 27%"),  GREY_31("Grey 31%"),
    GREY_35("Grey 35%"),  GREY_38("Grey 38%"),  GREY_42("Grey 42%"),  GREY_46("Grey 46%"),
    GREY_50("Grey 50%"),  GREY_54("Grey 54%"),  GREY_58("Grey 58%"),  GREY_62("Grey 62%"),
    GREY_66("Grey 66%"),  GREY_70("Grey 70%"),  GREY_74("Grey 74%"),  GREY_78("Grey 78%"),
    GREY_82("Grey 82%"),  GREY_86("Grey 86%"),  GREY_90("Grey 90%"),  GREY_94("Grey 94%");

    private final String colorName;
    private final String foreground;
    private final String background;
    private final RgbaColor rgba;
    private static Map<String,Ansi256Color> byName; // = new HashMap<>();

    Ansi256Color(String colorName) {
        this.colorName = colorName;
        int code = this.ordinal();
        this.foreground = "\u001B[38;5;" + code + "m";
        this.background = "\u001B[48;5;" + code + "m";
        this.rgba = calculateRgb(code);
        map(colorName);
    }

    private void map(String colorName) {
        if (byName == null) {
            byName = new HashMap<>();
        }
        byName.put(colorName.toUpperCase(), this);
    }

    public String foreground() {
        return foreground;
    }

    public String background() {
        return background;
    }

    @Override
    public RgbaColor toRgbaColor() {
        return rgba;
    }

    @Override
    public String toString() {
        return colorName;
    }

    @Nullable
    public static Ansi256Color fromString(String name) {
        Ansi256Color color = byName.get(name.toUpperCase());
        if (color != null) {
            return color;
        }
        try {
            return valueOf(name.toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static Ansi256Color of(int code) {
        if (code < 0 || code >= values().length) {
            throw new IllegalArgumentException("Invalid ANSI 256 color code: " + code);
        }
        return values()[code];
    }

    private static RgbaColor calculateRgb(int code) {
        if (code < 16) {
            return Ansi16Color.values()[code].toRgbaColor();
        }

        if (code <= 231) {
            int offset = code - 16;
            int rStep = offset / 36;
            int gStep = (offset % 36) / 6;
            int bStep = offset % 6;

            int r = (rStep == 0) ? 0 : 55 + rStep * 40;
            int g = (gStep == 0) ? 0 : 55 + gStep * 40;
            int b = (bStep == 0) ? 0 : 55 + bStep * 40;

            return new RgbaColor(r, g, b, 1.0);
        }

        int gray = 8 + (code - 232) * 10;
        return new RgbaColor(gray, gray, gray, 1.0);
    }

    public static Ansi256Color nearest(ColorPrimitive color) {
        RgbaColor rgba = color.toRgbaColor();
        Ansi256Color best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Ansi256Color ansi : Ansi256Color.values()) {
            RgbaColor candidate = ansi.toRgbaColor();
            double distance =
                Math.pow(rgba.getRed()   - candidate.getRed(),   2) +
                Math.pow(rgba.getGreen() - candidate.getGreen(), 2) +
                Math.pow(rgba.getBlue()  - candidate.getBlue(),  2);

            if (distance < bestDistance) {
                bestDistance = distance;
                best = ansi;
            }
        }
        return best;
    }
}