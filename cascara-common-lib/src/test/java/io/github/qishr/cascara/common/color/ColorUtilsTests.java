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
}
