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

import io.github.qishr.cascara.common.i18n.LocalizableMessage;

public enum ColorMessage implements LocalizableMessage {
    UNSUPPORTED_COLOR_CLASS("COLOR-101", "Unsupported color class"),

    INVALID_COLOR_FORMAT("COLO-201", "Invalid color format: {0}"),
    INVALID_RGBA_FORMAT("COLOR-202", "Invalid RGBa format: {0}"),
    INVALID_Hsba_FORMAT("COLOR-203", "Invalid Hsba format: {0}"),

    INVALID_RED("COLOR-301", "Integer value for red must be in the range 0 to 255 but was {0}"),
    INVALID_GREEN("COLOR-302", "Integer value for green must be in the range 0 to 255 but was {0}"),
    INVALID_BLUE("COLOR-303", "Integer value for blue must be in the range 0 to 255 but was {0}"),
    INVALID_SATURATION("COLOR-304", "Value for saturation must be in the range 0.0 to 1.0 but was {0}"),
    INVALID_BRIGHTNESS("COLOR-305", "Value for brightness must be in the range 0.0 to 1.0 but was {0}");

    private final String code;
    private final String format;

    ColorMessage(String code, String format) {
        this.code = code;
        this.format = format;
    }

    @Override public String getCode() { return code; }
    @Override public String getFormat() { return format; }
}