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


package io.github.qishr.cascara.common.type.cascara;

import java.lang.reflect.Type;

import io.github.qishr.cascara.common.color.Ansi16Color;
import io.github.qishr.cascara.common.color.Ansi256Color;
import io.github.qishr.cascara.common.color.ColorPresentation;
import io.github.qishr.cascara.common.color.ColorPrimitive;
import io.github.qishr.cascara.common.color.ColorUtils;
import io.github.qishr.cascara.common.color.HsbaColor;
import io.github.qishr.cascara.common.color.RgbaColor;
import io.github.qishr.cascara.common.diagnostic.report.Reporter;
import io.github.qishr.cascara.common.type.AbstractPresentationDescriptor;
import io.github.qishr.cascara.common.type.PrimitiveType;

public class ColorPrimitiveDescriptor extends AbstractPresentationDescriptor<ColorPrimitive,ColorPresentation> {
    public ColorPrimitiveDescriptor() {
        super(ColorPrimitive.class, PrimitiveType.STRING, "color", ColorPresentation.class);
    }

    @Override
    public ColorPrimitive toJvmType(String text, Type jvmType) {
        ColorPrimitive color = ColorUtils.toColor(text);
        if (jvmType instanceof Class<?> colorClass) {
            if (colorClass == RgbaColor.class) {
                return ColorUtils.toRgbaColor(color);
            } else if (colorClass == HsbaColor.class) {
                return ColorUtils.toHsbaColor(color);
            } else if (colorClass == Ansi16Color.class) {
                return ColorUtils.toAnsi16Color(color);
            } else if (colorClass == Ansi256Color.class) {
                return ColorUtils.toAnsi256Color(color);
            }
        }
        return color;
    }

    @Override
    public String toPrimitive(ColorPrimitive jvmInstance, Type jvmType, ColorPresentation presentation) {
        if (jvmInstance == null) {
            return null;
        }
        if (presentation != null) {
            return presentation.format(jvmInstance);
        }
        return ColorUtils.toRgbaHex(jvmInstance);
    }

    @Override
    public boolean validate(String text, Reporter collector) {
        try {
            ColorUtils.toColor(text);
            return true;
        } catch (IllegalArgumentException | NullPointerException e) {
            formatError(text, collector);
            return false;
        }
    }
}
