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

public enum Ansi16Color implements ColorPrimitive {

    BLACK  ("\u001B[30m", "\u001B[40m", "#000000"),
    RED    ("\u001B[31m", "\u001B[41m", "#C00004"),
    GREEN  ("\u001B[32m", "\u001B[42m", "#1BC702"),
    YELLOW ("\u001B[33m", "\u001B[43m", "#C3C508"),
    BLUE   ("\u001B[34m", "\u001B[44m", "#0E00E9"),
    MAGENTA("\u001B[35m", "\u001B[45m", "#BF00C1"),
    CYAN   ("\u001B[36m", "\u001B[46m", "#19C4C1"),
    WHITE  ("\u001B[37m", "\u001B[47m", "#DFDFDF"),

    BRIGHT_BLACK  ("\u001B[90m", "\u001B[100m", "#6C6C6C"),
    BRIGHT_RED    ("\u001B[91m", "\u001B[101m", "#FC0006"),
    BRIGHT_GREEN  ("\u001B[92m", "\u001B[102m", "#22FF06"),
    BRIGHT_YELLOW ("\u001B[93m", "\u001B[103m", "#FEFF09"),
    BRIGHT_BLUE   ("\u001B[94m", "\u001B[104m", "#493DFF"),
    BRIGHT_MAGENTA("\u001B[95m", "\u001B[105m", "#FB00FF"),
    BRIGHT_CYAN   ("\u001B[96m", "\u001B[106m", "#21FCFA"),
    BRIGHT_WHITE  ("\u001B[97m", "\u001B[107m", "#FFFFFF"),

    RESET("\u001B[39m", "\u001B[49m", null);

    private String foreground;
    private String background;
    private RgbaColor rgb;

    Ansi16Color(String foreground, String background, String hex) {
        this.foreground = foreground;
        this.background = background;
        if (hex != null) {
            this.rgb = ColorUtils.toColor(hex).toRgbaColor();
        }
    }

    public String foreground() {
        return foreground;
    }

    public String background() {
        return background;
    }

    @Override
    public RgbaColor toRgbaColor() {
        return rgb;
    }

    @Override
    public String toString() {
        return name();
    }

    public static Ansi16Color nearest(ColorPrimitive color) {
        RgbaColor rgba = color.toRgbaColor();
        Ansi16Color best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Ansi16Color ansi : Ansi16Color.values()) {
            if (ansi == Ansi16Color.RESET) {
                continue;
            }
            RgbaColor candidate = ansi.rgb;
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
