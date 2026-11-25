package io.github.qishr.cascara.common.color;

import io.github.qishr.cascara.common.exception.UnimplementedMethodException;

public enum Ansi256Color implements ColorPrimitive {
    BLACK("\u001b[38;5;0m", "\u001b[48;5;0m");

    private String foreground;
    private String background;

    Ansi256Color(String foreground, String background) {
        this.foreground = foreground;
        this.background = background;
    }

    public String foregroun() {
        return foreground;
    }

    public String background() {
        return background;
    }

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
