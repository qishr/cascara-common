package io.github.qishr.cascara.common.color;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

// ./gradlew :cascara-common-lib:test --tests "*ConvertHsbaToRgbaTests*"

public class HsbaToRgbaConversionTests {

    //
    // Primary colors
    //

    @Test
    void test_hsbToRgb_black() {
        HsbaColor hsb = new HsbaColor(0, 0, 0);
        RgbaColor rgb = new RgbaColor(0, 0, 0);
        assertEquals(rgb, ColorUtils.toRgbaColor(hsb));
    }

    @Test
    void test_hsbToRgb_red() {
        HsbaColor hsb = new HsbaColor(0, 1, 1);
        RgbaColor rgb = new RgbaColor(255, 0, 0);
        assertEquals(rgb, ColorUtils.toRgbaColor(hsb));
    }

    @Test
    void test_hsbToRgb_green() {
        HsbaColor hsb = new HsbaColor(120, 1, 1);
        RgbaColor rgb = new RgbaColor(0, 255, 0);
        assertEquals(rgb, ColorUtils.toRgbaColor(hsb));
    }

    @Test
    void test_hsbToRgb_blue() {
        HsbaColor hsb = new HsbaColor(240, 1, 1);
        RgbaColor rgb = new RgbaColor(0, 0, 255);
        assertEquals(rgb, ColorUtils.toRgbaColor(hsb));
    }
}
