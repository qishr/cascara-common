package io.github.qishr.cascara.common.color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

public class RgbaTests {
    //
    // Equality
    //

    @Test
    void test_equality() {
        RgbaColor red = new RgbaColor(255, 0, 0);
        RgbaColor green = new RgbaColor(0, 255, 0);
        RgbaColor blue = new RgbaColor(0, 0, 255);

        assertNotEquals(red, green);
        assertNotEquals(red, blue);

        assertNotEquals(green, blue);
        assertNotEquals(green, red);

        assertNotEquals(blue, red);
        assertNotEquals(blue, green);

        assertEquals(red, red);
        assertEquals(green, green);
        assertEquals(blue, blue);
    }

    //
    // Pure Primary Color Integers
    //

    @Test
    void test_toString_int_black() {
        RgbaColor rgb = new RgbaColor(0, 0, 0);
        assertEquals("#000000", ColorUtils.toRgbHex(rgb));
    }

    @Test
    void test_toString_int_red() {
        RgbaColor rgb = new RgbaColor(255, 0, 0);
        assertEquals("#FF0000", ColorUtils.toRgbHex(rgb));
    }

    @Test
    void test_toString_int_green() {
        RgbaColor rgb = new RgbaColor(0, 255, 0);
        assertEquals("#00FF00", ColorUtils.toRgbHex(rgb));
    }

    @Test
    void test_toString_int_blue() {
        RgbaColor rgb = new RgbaColor(0, 0, 255);
        assertEquals("#0000FF", ColorUtils.toRgbHex(rgb));
    }

    //
    // Pure Primary Color Floats
    //

    @Test
    void test_toString_double_black() {
        RgbaColor color = new RgbaColor(0f, 0f, 0f);
        assertEquals("#000000", ColorUtils.toRgbHex(color));
    }

    @Test
    void test_toString_double_red() {
        RgbaColor color = new RgbaColor(1f, 0f, 0f);
        assertEquals("#FF0000", ColorUtils.toRgbHex(color));
    }

    @Test
    void test_toString_double_green() {
        RgbaColor color = new RgbaColor(0f, 1f, 0f);
        assertEquals("#00FF00", ColorUtils.toRgbHex(color));
    }

    @Test
    void test_toString_double_blue() {
        RgbaColor color = new RgbaColor(0f, 0f, 1f);
        assertEquals("#0000FF", ColorUtils.toRgbHex(color));
    }
}
