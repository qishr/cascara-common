package io.github.qishr.cascara.common.color;

import java.util.function.Function;

import io.github.qishr.cascara.common.type.ScalarPresentation;

public enum ColorPresentation implements ScalarPresentation<ColorPrimitive> {
    HEX (c -> ColorUtils.toRgbaHex(c)),
    RGBA(c -> ColorUtils.toRgbaColor(c).toString()),
    HSBA(c -> ColorUtils.toHsbaColor(c).toString());

    private Function<ColorPrimitive,String> conversion;

    private ColorPresentation(Function<ColorPrimitive,String> conversion) {
        this.conversion = conversion;
    }

    public String format(ColorPrimitive color) {
        return conversion.apply(color);
    }
}
