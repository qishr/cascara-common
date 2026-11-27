package io.github.qishr.cascara.common.color;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class HsbaTests {
    //
    // Pure Primary Color
    //

    @Test
    void test_toString_black() {
        HsbaColor hsb = new HsbaColor(0, 0, 0);
        assertEquals("#000000", ColorUtils.toRgbHex(hsb));
    }

    @Test
    void test_toString_red() {
        HsbaColor hsb = new HsbaColor(0, 1, 1);
        assertEquals("#FF0000", ColorUtils.toRgbHex(hsb));
    }

    @Test
    void test_toString_green() {
        HsbaColor hsb = new HsbaColor(120f, 1, 1);
        assertEquals("#00FF00", ColorUtils.toRgbHex(hsb));
    }

    @Test
    void test_toString_blue() {
        HsbaColor hsb = new HsbaColor(240f, 1, 1);
        assertEquals("#0000FF", ColorUtils.toRgbHex(hsb));
    }
}
