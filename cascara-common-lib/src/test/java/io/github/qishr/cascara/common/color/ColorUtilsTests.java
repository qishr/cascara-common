package io.github.qishr.cascara.common.color;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class ColorUtilsTests {
    @Test
    void test_rgbaToColor_withInts() {
        RgbaColor color = ColorUtils.toColor("rgba(255,0,255,1.0)").toRgbaColor();
        assertEquals(255, color.getRed());
        assertEquals(0, color.getGreen());
        assertEquals(255, color.getBlue());
        assertEquals(1.0, color.getAlpha());
    }

    @Test
    void test_rgbaToColor_withFloats() {
        RgbaColor color = ColorUtils.toColor("rgba(1.0,0.0,1.0,1.0)").toRgbaColor();
        assertEquals(255, color.getRed());
        assertEquals(0, color.getGreen());
        assertEquals(255, color.getBlue());
        assertEquals(1.0, color.getAlpha());
    }

    @Test
    void test_rgbaToColor_mixedTypes_intFirst() {
        RgbaColor color = ColorUtils.toColor("rgba(1,0,1.0,1)").toRgbaColor();
        assertEquals(255, color.getRed());
        assertEquals(0, color.getGreen());
        assertEquals(255, color.getBlue());
        assertEquals(1.0, color.getAlpha());
    }

    @Test
    void test_rgbaToColor_mixedTypes_floatFirst() {
        RgbaColor color = ColorUtils.toColor("rgba(1.0,0,1,1)").toRgbaColor();
        assertEquals(255, color.getRed());
        assertEquals(0, color.getGreen());
        assertEquals(255, color.getBlue());
        assertEquals(1.0, color.getAlpha());
    }

    @Test
    void test_brightness() {
        RgbaColor color = Ansi256Color.HONEYDEW_2.toRgbaColor();

        color = ColorUtils.darken(color);
        assertEquals(188, color.getRed());
        assertEquals(223, color.getGreen());
        assertEquals(188, color.getBlue());

        color = ColorUtils.brighten(color);
        assertEquals(211, color.getRed());
        assertEquals(250, color.getGreen());
        assertEquals(211, color.getBlue());
    }

    @Test
    void test_saturation() {
        RgbaColor color = Ansi256Color.HONEYDEW_2.toRgbaColor();

        color = ColorUtils.desaturate(color);
        assertEquals(225, color.getRed());
        assertEquals(255, color.getGreen());
        assertEquals(225, color.getBlue());

        color = ColorUtils.saturate(color);
        assertEquals(217, color.getRed());
        assertEquals(255, color.getGreen());
        assertEquals(217, color.getBlue());
    }

    @Test
    void test_lerp() {
        Ansi256Color left = Ansi256Color.HONEYDEW_2;
        Ansi256Color right = Ansi256Color.PLUM_3;

        RgbaColor color = ColorUtils.lerp(left, right, 0.25);
        assertEquals(215, color.getRed());
        assertEquals(225, color.getGreen());
        assertEquals(215, color.getBlue());

        color = ColorUtils.lerp(left, right, 0.5);
        assertEquals(215, color.getRed());
        assertEquals(195, color.getGreen());
        assertEquals(215, color.getBlue());

        color = ColorUtils.lerp(left, right, 0.75);
        assertEquals(215, color.getRed());
        assertEquals(165, color.getGreen());
        assertEquals(215, color.getBlue());
    }
}
