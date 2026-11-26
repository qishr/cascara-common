package io.github.qishr.cascara.common.color;

import io.github.qishr.cascara.common.exception.UnimplementedMethodException;

public enum Ansi256Color implements ColorPrimitive {
    BLACK("\u001b[38;5;0m", "\u001b[48;5;0m", "#000000");

    private String foreground;
    private String background;
    private String hex;

    Ansi256Color(String foreground, String background, String hex) {
        this.foreground = foreground;
        this.background = background;
        this.hex = hex;
    }

    public String foreground() {
        return foreground;
    }

    public String background() {
        return background;
    }

    public String hex() {
        return hex;
    }

    // public Ansi16Color toAnsi16Color() {
    //     HsbaColor color = ColorUtils.toHsbaColor(hex);
    //     // TODO: Find ansi16 color with hue closest to color.hue
    // }

    @Override
    public String toString() {
        return name();
    }

    @Override
    public double getAlpha() {
        return 1;
    }

    @Override
    public ColorPrimitive setAlpha(double alpha) {
        throw new UnimplementedMethodException();
    }
}
